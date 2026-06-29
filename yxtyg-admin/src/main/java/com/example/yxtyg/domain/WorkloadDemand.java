package com.example.yxtyg.domain;

import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/** Work effort verification demand managed by product and development admins. */
@Data
@TableName("workload_demand")
public class WorkloadDemand {
    private Long id;
    private String requirementName;
    private String requirementDescription;
    private Long productManagerId;
    private String productManagerName;
    private String businessSystem;
    private BigDecimal initialWorkload;
    private BigDecimal initialAmount;
    private BigDecimal finalWorkload;
    private BigDecimal reductionWorkload;
    private String status;
    private Integer reminderCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
