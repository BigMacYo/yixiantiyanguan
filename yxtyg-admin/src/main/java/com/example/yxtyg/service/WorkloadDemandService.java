package com.example.yxtyg.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.yxtyg.domain.DemandStatus;
import com.example.yxtyg.domain.ReminderRecord;
import com.example.yxtyg.domain.RoleType;
import com.example.yxtyg.domain.UserAccount;
import com.example.yxtyg.domain.WorkloadDemand;
import com.example.yxtyg.dto.ImportResult;
import com.example.yxtyg.dto.WorkloadDemandRequest;
import com.example.yxtyg.mapper.ReminderRecordMapper;
import com.example.yxtyg.mapper.WorkloadDemandMapper;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

/** Coordinates demand management, Excel files, and reminder audit records. */
@Service
public class WorkloadDemandService {
    private static final String DASHBOARD_REFRESH_KEY = "yxtyg:dashboard:last-refresh";

    private final WorkloadDemandMapper workloadDemandMapper;
    private final ReminderRecordMapper reminderRecordMapper;
    private final UserAccountService userAccountService;
    private final BigDecimal unitPrice;
    private final StringRedisTemplate stringRedisTemplate;

    /**
     * Creates the demand service.
     *
     * @param workloadDemandMapper demand mapper
     * @param reminderRecordMapper reminder mapper
     * @param userAccountService user service
     * @param unitPrice configured price per person-day
     * @param stringRedisTemplate Redis template
     */
    public WorkloadDemandService(
            WorkloadDemandMapper workloadDemandMapper,
            ReminderRecordMapper reminderRecordMapper,
            UserAccountService userAccountService,
            @Value("${yxtyg.unit-price}") BigDecimal unitPrice,
            StringRedisTemplate stringRedisTemplate) {
        this.workloadDemandMapper = workloadDemandMapper;
        this.reminderRecordMapper = reminderRecordMapper;
        this.userAccountService = userAccountService;
        this.unitPrice = unitPrice;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    /**
     * Lists visible demands for the current role.
     *
     * @param role current role
     * @param userId current user id
     * @param status optional status filter
     * @param productManagerName optional PM filter
     * @param businessSystem optional system filter
     * @return demand rows
     */
    public List<WorkloadDemand> list(
            String role,
            Long userId,
            String status,
            String productManagerName,
            String businessSystem) {
        LambdaQueryWrapper<WorkloadDemand> wrapper = visibleWrapper(role, userId);
        if (StringUtils.hasText(status)) {
            wrapper.eq(WorkloadDemand::getStatus, status);
        }
        if (StringUtils.hasText(productManagerName)) {
            wrapper.like(WorkloadDemand::getProductManagerName, productManagerName);
        }
        if (StringUtils.hasText(businessSystem)) {
            wrapper.like(WorkloadDemand::getBusinessSystem, businessSystem);
        }
        return workloadDemandMapper.selectList(wrapper.orderByDesc(WorkloadDemand::getId));
    }

    /**
     * Creates a demand as development or system administrator.
     *
     * @param request demand request
     * @param role current role
     * @return created demand
     */
    @Transactional
    public WorkloadDemand create(WorkloadDemandRequest request, String role) {
        requireAdmin(role);
        WorkloadDemand demand = buildDemand(request, null);
        demand.setStatus(DemandStatus.PENDING);
        demand.setReminderCount(0);
        workloadDemandMapper.insert(demand);
        touchDashboard();
        return demand;
    }

    /**
     * Updates a demand as development or system administrator.
     *
     * @param id demand id
     * @param request demand request
     * @param role current role
     * @return updated demand
     */
    @Transactional
    public WorkloadDemand update(Long id, WorkloadDemandRequest request, String role) {
        requireAdmin(role);
        WorkloadDemand existing = requireDemand(id);
        WorkloadDemand updated = buildDemand(request, existing);
        workloadDemandMapper.updateById(updated);
        touchDashboard();
        return updated;
    }

    /**
     * Deletes a demand as development or system administrator.
     *
     * @param id demand id
     * @param role current role
     */
    @Transactional
    public void delete(Long id, String role) {
        requireAdmin(role);
        workloadDemandMapper.deleteById(id);
        touchDashboard();
    }

    /**
     * Submits final workload and moves the demand to FILLED.
     *
     * @param id demand id
     * @param finalWorkload final workload
     * @param userId current user id
     * @param role current role
     * @return updated demand
     */
    @Transactional
    public WorkloadDemand submitFinal(Long id, BigDecimal finalWorkload, Long userId, String role) {
        WorkloadDemand demand = requireDemand(id);
        if (RoleType.PRODUCT_MANAGER.equals(role) && !demand.getProductManagerId().equals(userId)) {
            throw new BusinessException("产品经理只能填写本人负责的需求");
        }
        demand.setFinalWorkload(finalWorkload);
        demand.setReductionWorkload(
                WorkloadAmountCalculator.calculateReduction(demand.getInitialWorkload(), finalWorkload));
        demand.setStatus(DemandStatus.FILLED);
        workloadDemandMapper.updateById(demand);
        touchDashboard();
        return demand;
    }

    /**
     * Approves a filled demand.
     *
     * @param id demand id
     * @param role current role
     * @return approved demand
     */
    @Transactional
    public WorkloadDemand approve(Long id, String role) {
        requireAdmin(role);
        WorkloadDemand demand = requireDemand(id);
        if (demand.getFinalWorkload() == null) {
            throw new BusinessException("未填写最终核定工作量，不能核定");
        }
        demand.setStatus(DemandStatus.APPROVED);
        workloadDemandMapper.updateById(demand);
        touchDashboard();
        return demand;
    }

    /**
     * Creates a reminder audit record for a pending demand.
     *
     * @param id demand id
     * @param operatorId current operator id
     * @param role current role
     * @return reminder record
     */
    @Transactional
    public ReminderRecord remind(Long id, Long operatorId, String role) {
        requireAdmin(role);
        UserAccount operator = userAccountService.requireUser(operatorId);
        WorkloadDemand demand = requireDemand(id);
        ReminderRecord record = new ReminderRecord();
        record.setDemandId(demand.getId());
        record.setProductManagerId(demand.getProductManagerId());
        record.setProductManagerName(demand.getProductManagerName());
        record.setOperatorName(operator.getDisplayName());
        record.setMessage("请尽快填写需求《" + demand.getRequirementName() + "》的最终核定工作量");
        reminderRecordMapper.insert(record);
        demand.setReminderCount(demand.getReminderCount() + 1);
        workloadDemandMapper.updateById(demand);
        return record;
    }

    /**
     * Lists reminder records.
     *
     * @return reminder records ordered by id descending
     */
    public List<ReminderRecord> reminders() {
        return reminderRecordMapper.selectList(new LambdaQueryWrapper<ReminderRecord>()
                .orderByDesc(ReminderRecord::getId));
    }

    /**
     * Imports demands from the standard Excel template.
     *
     * @param file uploaded Excel file
     * @param role current role
     * @return import result
     */
    @Transactional
    public ImportResult importExcel(MultipartFile file, String role) throws IOException {
        requireAdmin(role);
        if (file == null || file.isEmpty()) {
            throw new BusinessException("导入文件不能为空");
        }
        ImportResult result = new ImportResult();
        List<WorkloadDemand> demands = readDemands(file, result);
        if (result.getErrors().isEmpty()) {
            for (WorkloadDemand demand : demands) {
                workloadDemandMapper.insert(demand);
                result.setImportedCount(result.getImportedCount() + 1);
            }
            touchDashboard();
        }
        return result;
    }

    /**
     * Writes the import template workbook.
     *
     * @param outputStream response output stream
     * @throws IOException when writing fails
     */
    public void writeTemplate(OutputStream outputStream) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("需求导入模板");
            createHeader(sheet.createRow(0));
            Row sample = sheet.createRow(1);
            sample.createCell(0).setCellValue("示例需求名称");
            sample.createCell(1).setCellValue("这里填写需求描述");
            sample.createCell(2).setCellValue("pm_zhang");
            sample.createCell(3).setCellValue("工单平台");
            sample.createCell(4).setCellValue(5.5);
            autosize(sheet);
            workbook.write(outputStream);
        }
    }

    /**
     * Writes demand export workbook.
     *
     * @param demands demand rows
     * @param outputStream response output stream
     * @throws IOException when writing fails
     */
    public void writeExport(List<WorkloadDemand> demands, OutputStream outputStream) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("核算结果");
            Row header = sheet.createRow(0);
            String[] titles = {"ID", "需求名称", "产品经理", "归属系统", "初核工作量", "初核金额",
                    "最终工作量", "核减工作量", "状态", "催办次数"};
            for (int i = 0; i < titles.length; i++) {
                header.createCell(i).setCellValue(titles[i]);
            }
            for (int i = 0; i < demands.size(); i++) {
                fillExportRow(sheet.createRow(i + 1), demands.get(i));
            }
            autosize(sheet);
            workbook.write(outputStream);
        }
    }

    private WorkloadDemand buildDemand(WorkloadDemandRequest request, WorkloadDemand target) {
        validateRequest(request);
        UserAccount manager = userAccountService.requireProductManager(request.getProductManagerId());
        WorkloadDemand demand = target == null ? new WorkloadDemand() : target;
        demand.setRequirementName(request.getRequirementName());
        demand.setRequirementDescription(request.getRequirementDescription());
        demand.setProductManagerId(manager.getId());
        demand.setProductManagerName(manager.getDisplayName());
        demand.setBusinessSystem(request.getBusinessSystem());
        demand.setInitialWorkload(request.getInitialWorkload());
        demand.setInitialAmount(WorkloadAmountCalculator.calculateInitialAmount(request.getInitialWorkload(), unitPrice));
        if (demand.getStatus() == null) {
            demand.setStatus(DemandStatus.PENDING);
        }
        if (demand.getReminderCount() == null) {
            demand.setReminderCount(0);
        }
        return demand;
    }

    private List<WorkloadDemand> readDemands(MultipartFile file, ImportResult result) throws IOException {
        List<WorkloadDemand> demands = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null || isBlankRow(row, formatter)) {
                    continue;
                }
                WorkloadDemand demand = parseRow(row, rowIndex + 1, formatter, result);
                if (demand != null) {
                    demands.add(demand);
                }
            }
        }
        return demands;
    }

    private WorkloadDemand parseRow(Row row, int displayRow, DataFormatter formatter, ImportResult result) {
        String name = cellText(row.getCell(0), formatter);
        String description = cellText(row.getCell(1), formatter);
        String managerText = cellText(row.getCell(2), formatter);
        String businessSystem = cellText(row.getCell(3), formatter);
        String workloadText = cellText(row.getCell(4), formatter);
        if (!StringUtils.hasText(name) || !StringUtils.hasText(managerText) || !StringUtils.hasText(workloadText)) {
            result.addError("第" + displayRow + "行：需求名称、产品经理、初核工作量不能为空");
            return null;
        }
        UserAccount manager = userAccountService.findProductManager(managerText);
        if (manager == null) {
            result.addError("第" + displayRow + "行：产品经理不存在：" + managerText);
            return null;
        }
        BigDecimal workload = parseDecimal(workloadText, displayRow, result);
        if (workload == null) {
            return null;
        }
        WorkloadDemand demand = new WorkloadDemand();
        demand.setRequirementName(name);
        demand.setRequirementDescription(description);
        demand.setProductManagerId(manager.getId());
        demand.setProductManagerName(manager.getDisplayName());
        demand.setBusinessSystem(businessSystem);
        demand.setInitialWorkload(workload);
        demand.setInitialAmount(WorkloadAmountCalculator.calculateInitialAmount(workload, unitPrice));
        demand.setStatus(DemandStatus.PENDING);
        demand.setReminderCount(0);
        return demand;
    }

    private BigDecimal parseDecimal(String text, int displayRow, ImportResult result) {
        try {
            BigDecimal value = new BigDecimal(text);
            if (value.signum() < 0) {
                result.addError("第" + displayRow + "行：初核工作量不能为负数");
                return null;
            }
            return value;
        } catch (NumberFormatException exception) {
            result.addError("第" + displayRow + "行：初核工作量不是数字：" + text);
            return null;
        }
    }

    private void validateRequest(WorkloadDemandRequest request) {
        if (request == null || !StringUtils.hasText(request.getRequirementName())) {
            throw new BusinessException("需求名称不能为空");
        }
        if (request.getProductManagerId() == null) {
            throw new BusinessException("产品经理不能为空");
        }
        if (!StringUtils.hasText(request.getBusinessSystem())) {
            throw new BusinessException("归属系统不能为空");
        }
        if (request.getInitialWorkload() == null || request.getInitialWorkload().signum() < 0) {
            throw new BusinessException("初核工作量不能为空且不能为负数");
        }
    }

    private LambdaQueryWrapper<WorkloadDemand> visibleWrapper(String role, Long userId) {
        LambdaQueryWrapper<WorkloadDemand> wrapper = new LambdaQueryWrapper<>();
        if (RoleType.PRODUCT_MANAGER.equals(role)) {
            wrapper.eq(WorkloadDemand::getProductManagerId, userId);
        }
        return wrapper;
    }

    private WorkloadDemand requireDemand(Long id) {
        WorkloadDemand demand = workloadDemandMapper.selectById(id);
        if (demand == null) {
            throw new BusinessException("需求不存在：" + id);
        }
        return demand;
    }

    private void requireAdmin(String role) {
        if (!RoleType.DEV_ADMIN.equals(role) && !RoleType.SYS_ADMIN.equals(role)) {
            throw new BusinessException("当前角色无管理员权限");
        }
    }

    private void touchDashboard() {
        stringRedisTemplate.delete(DASHBOARD_REFRESH_KEY);
    }

    private boolean isBlankRow(Row row, DataFormatter formatter) {
        for (int i = 0; i <= 4; i++) {
            if (StringUtils.hasText(cellText(row.getCell(i), formatter))) {
                return false;
            }
        }
        return true;
    }

    private String cellText(Cell cell, DataFormatter formatter) {
        return cell == null ? "" : formatter.formatCellValue(cell).trim();
    }

    private void createHeader(Row row) {
        String[] titles = {"需求名称", "需求描述", "产品经理用户名或姓名", "归属系统", "初核工作量(人天)"};
        for (int i = 0; i < titles.length; i++) {
            row.createCell(i).setCellValue(titles[i]);
        }
    }

    private void fillExportRow(Row row, WorkloadDemand demand) {
        row.createCell(0).setCellValue(demand.getId());
        row.createCell(1).setCellValue(demand.getRequirementName());
        row.createCell(2).setCellValue(demand.getProductManagerName());
        row.createCell(3).setCellValue(demand.getBusinessSystem());
        row.createCell(4).setCellValue(numberText(demand.getInitialWorkload()));
        row.createCell(5).setCellValue(numberText(demand.getInitialAmount()));
        row.createCell(6).setCellValue(numberText(demand.getFinalWorkload()));
        row.createCell(7).setCellValue(numberText(demand.getReductionWorkload()));
        row.createCell(8).setCellValue(demand.getStatus());
        row.createCell(9).setCellValue(demand.getReminderCount());
    }

    private String numberText(BigDecimal value) {
        return value == null ? "" : value.toPlainString();
    }

    private void autosize(Sheet sheet) {
        for (int i = 0; i < 10; i++) {
            sheet.autoSizeColumn(i);
        }
    }
}
