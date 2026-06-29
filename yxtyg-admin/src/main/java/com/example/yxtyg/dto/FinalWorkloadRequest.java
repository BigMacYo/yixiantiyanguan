package com.example.yxtyg.dto;

import java.math.BigDecimal;
import lombok.Data;

/** Request body for product managers submitting final work effort. */
@Data
public class FinalWorkloadRequest {
    private BigDecimal finalWorkload;
}
