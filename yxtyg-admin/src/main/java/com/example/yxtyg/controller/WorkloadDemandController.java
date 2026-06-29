package com.example.yxtyg.controller;

import com.example.yxtyg.domain.ReminderRecord;
import com.example.yxtyg.domain.WorkloadDemand;
import com.example.yxtyg.dto.ApiResponse;
import com.example.yxtyg.dto.FinalWorkloadRequest;
import com.example.yxtyg.dto.ImportResult;
import com.example.yxtyg.dto.WorkloadDemandRequest;
import com.example.yxtyg.service.WorkloadDemandService;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Demand management API covering CRUD, Excel files, PM filling, and reminders. */
@RestController
@RequestMapping("/api/demands")
public class WorkloadDemandController {
    private final WorkloadDemandService workloadDemandService;

    /**
     * Creates the demand controller.
     *
     * @param workloadDemandService demand service
     */
    public WorkloadDemandController(WorkloadDemandService workloadDemandService) {
        this.workloadDemandService = workloadDemandService;
    }

    /**
     * Lists demands visible to the current user.
     *
     * @param userId current user id
     * @param role current role
     * @param status optional status
     * @param productManagerName optional product manager name
     * @param businessSystem optional business system
     * @return visible demand list
     */
    @GetMapping
    public ApiResponse<List<WorkloadDemand>> list(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-Role") String role,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String productManagerName,
            @RequestParam(required = false) String businessSystem) {
        return ApiResponse.ok(workloadDemandService.list(role, userId, status, productManagerName, businessSystem));
    }

    /**
     * Creates a demand.
     *
     * @param role current role
     * @param request demand request
     * @return created demand
     */
    @PostMapping
    public ApiResponse<WorkloadDemand> create(
            @RequestHeader("X-Role") String role,
            @RequestBody WorkloadDemandRequest request) {
        return ApiResponse.ok(workloadDemandService.create(request, role));
    }

    /**
     * Updates a demand.
     *
     * @param id demand id
     * @param role current role
     * @param request demand request
     * @return updated demand
     */
    @PutMapping("/{id}")
    public ApiResponse<WorkloadDemand> update(
            @PathVariable Long id,
            @RequestHeader("X-Role") String role,
            @RequestBody WorkloadDemandRequest request) {
        return ApiResponse.ok(workloadDemandService.update(id, request, role));
    }

    /**
     * Deletes a demand.
     *
     * @param id demand id
     * @param role current role
     * @return empty success response
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id, @RequestHeader("X-Role") String role) {
        workloadDemandService.delete(id, role);
        return ApiResponse.ok(null);
    }

    /**
     * Submits final workload.
     *
     * @param id demand id
     * @param userId current user id
     * @param role current role
     * @param request final workload payload
     * @return updated demand
     */
    @PostMapping("/{id}/final")
    public ApiResponse<WorkloadDemand> submitFinal(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-Role") String role,
            @RequestBody FinalWorkloadRequest request) {
        return ApiResponse.ok(workloadDemandService.submitFinal(
                id, request.getFinalWorkload(), userId, role));
    }

    /**
     * Approves a filled demand.
     *
     * @param id demand id
     * @param role current role
     * @return approved demand
     */
    @PostMapping("/{id}/approve")
    public ApiResponse<WorkloadDemand> approve(@PathVariable Long id, @RequestHeader("X-Role") String role) {
        return ApiResponse.ok(workloadDemandService.approve(id, role));
    }

    /**
     * Creates one reminder record.
     *
     * @param id demand id
     * @param userId current operator id
     * @param role current role
     * @return reminder record
     */
    @PostMapping("/{id}/remind")
    public ApiResponse<ReminderRecord> remind(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-Role") String role) {
        return ApiResponse.ok(workloadDemandService.remind(id, userId, role));
    }

    /**
     * Lists reminder records.
     *
     * @return reminder records
     */
    @GetMapping("/reminders")
    public ApiResponse<List<ReminderRecord>> reminders() {
        return ApiResponse.ok(workloadDemandService.reminders());
    }

    /**
     * Downloads Excel import template.
     *
     * @param response servlet response
     * @throws IOException when writing fails
     */
    @GetMapping("/template")
    public void downloadTemplate(HttpServletResponse response) throws IOException {
        prepareWorkbookResponse(response, "需求导入模板.xlsx");
        workloadDemandService.writeTemplate(response.getOutputStream());
    }

    /**
     * Imports demands from Excel.
     *
     * @param file uploaded workbook
     * @param role current role
     * @return import result
     * @throws IOException when reading fails
     */
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<ImportResult> importExcel(
            @RequestParam("file") MultipartFile file,
            @RequestHeader("X-Role") String role) throws IOException {
        return ApiResponse.ok(workloadDemandService.importExcel(file, role));
    }

    /**
     * Exports visible demand rows.
     *
     * @param userId current user id
     * @param role current role
     * @param response servlet response
     * @throws IOException when writing fails
     */
    @GetMapping("/export")
    public void exportExcel(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-Role") String role,
            HttpServletResponse response) throws IOException {
        prepareWorkbookResponse(response, "核算结果.xlsx");
        List<WorkloadDemand> demands = workloadDemandService.list(role, userId, null, null, null);
        workloadDemandService.writeExport(demands, response.getOutputStream());
    }

    private void prepareWorkbookResponse(HttpServletResponse response, String filename) {
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encoded);
    }
}
