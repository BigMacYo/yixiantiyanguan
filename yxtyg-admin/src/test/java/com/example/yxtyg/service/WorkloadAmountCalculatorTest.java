package com.example.yxtyg.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class WorkloadAmountCalculatorTest {

    @Test
    void calculatesReductionWorkloadWithTwoDecimalPrecision() {
        BigDecimal reduction = WorkloadAmountCalculator.calculateReduction(
                new BigDecimal("12.50"),
                new BigDecimal("9.25"));

        assertEquals(new BigDecimal("3.25"), reduction);
    }

    @Test
    void rejectsMissingWorkloadValues() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> WorkloadAmountCalculator.calculateReduction(null, new BigDecimal("2")));

        assertEquals("initialWorkload and finalWorkload are required", exception.getMessage());
    }
}
