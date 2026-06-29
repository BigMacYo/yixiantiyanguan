package com.example.yxtyg.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.yxtyg.domain.DemandStatus;
import com.example.yxtyg.domain.RoleType;
import com.example.yxtyg.domain.WorkloadDemand;
import com.example.yxtyg.dto.DashboardSummary;
import com.example.yxtyg.mapper.WorkloadDemandMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/** Builds dashboard metrics and writes a tiny Redis freshness marker. */
@Service
public class DashboardService {
    private static final String LAST_REFRESH_KEY = "yxtyg:dashboard:last-refresh";

    private final WorkloadDemandMapper workloadDemandMapper;
    private final StringRedisTemplate stringRedisTemplate;

    /**
     * Creates the dashboard service.
     *
     * @param workloadDemandMapper demand mapper
     * @param stringRedisTemplate Redis template
     */
    public DashboardService(
            WorkloadDemandMapper workloadDemandMapper,
            StringRedisTemplate stringRedisTemplate) {
        this.workloadDemandMapper = workloadDemandMapper;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    /**
     * Builds metrics visible to the current role.
     *
     * @param role current role
     * @param userId current user id
     * @return aggregated metrics
     */
    public DashboardSummary summary(String role, Long userId) {
        List<WorkloadDemand> demands = workloadDemandMapper.selectList(visibleWrapper(role, userId));
        DashboardSummary summary = new DashboardSummary();
        summary.getByStatus().put(DemandStatus.PENDING, 0L);
        summary.getByStatus().put(DemandStatus.FILLED, 0L);
        summary.getByStatus().put(DemandStatus.APPROVED, 0L);
        for (WorkloadDemand demand : demands) {
            summary.setTotalCount(summary.getTotalCount() + 1);
            accumulate(summary, demand);
        }
        summary.setPendingCount(summary.getByStatus().get(DemandStatus.PENDING));
        summary.setFilledCount(summary.getByStatus().get(DemandStatus.FILLED));
        summary.setApprovedCount(summary.getByStatus().get(DemandStatus.APPROVED));
        stringRedisTemplate.opsForValue().set(LAST_REFRESH_KEY, LocalDateTime.now().toString());
        return summary;
    }

    private LambdaQueryWrapper<WorkloadDemand> visibleWrapper(String role, Long userId) {
        LambdaQueryWrapper<WorkloadDemand> wrapper = new LambdaQueryWrapper<>();
        if (RoleType.PRODUCT_MANAGER.equals(role)) {
            wrapper.eq(WorkloadDemand::getProductManagerId, userId);
        }
        return wrapper;
    }

    private void accumulate(DashboardSummary summary, WorkloadDemand demand) {
        String status = demand.getStatus();
        summary.getByStatus().put(status, summary.getByStatus().getOrDefault(status, 0L) + 1);
        summary.setTotalInitialWorkload(summary.getTotalInitialWorkload().add(nullToZero(demand.getInitialWorkload())));
        summary.setTotalFinalWorkload(summary.getTotalFinalWorkload().add(nullToZero(demand.getFinalWorkload())));
        summary.setTotalReductionWorkload(summary.getTotalReductionWorkload().add(nullToZero(demand.getReductionWorkload())));
    }

    private BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
