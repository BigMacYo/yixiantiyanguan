package com.example.yxtyg.dto;

import java.math.BigDecimal;
import lombok.Data;

/** Request body for creating or editing a demand record. */
@Data
public class WorkloadDemandRequest {
    private String requirementName;
    private String requirementDescription;
    private Long productManagerId;
    private String businessSystem;
    private BigDecimal initialWorkload;
}
