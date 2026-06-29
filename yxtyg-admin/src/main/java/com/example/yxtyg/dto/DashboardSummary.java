package com.example.yxtyg.dto;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.Data;

/** Aggregated dashboard metrics displayed by the Vue home page. */
@Data
public class DashboardSummary {
    private long totalCount;
    private long pendingCount;
    private long filledCount;
    private long approvedCount;
    private BigDecimal totalInitialWorkload = BigDecimal.ZERO;
    private BigDecimal totalFinalWorkload = BigDecimal.ZERO;
    private BigDecimal totalReductionWorkload = BigDecimal.ZERO;
    private Map<String, Long> byStatus = new LinkedHashMap<>();
}
