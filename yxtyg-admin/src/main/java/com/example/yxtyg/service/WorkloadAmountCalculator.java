package com.example.yxtyg.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Calculates workload and amount values for demand verification. */
public final class WorkloadAmountCalculator {
    private WorkloadAmountCalculator() {
    }

    /**
     * Calculates reduction workload as initial workload minus final workload.
     *
     * @param initialWorkload product manager's initial work effort, in person-days
     * @param finalWorkload product manager's final verified work effort, in person-days
     * @return reduction workload with two decimal places
     */
    public static BigDecimal calculateReduction(BigDecimal initialWorkload, BigDecimal finalWorkload) {
        if (initialWorkload == null || finalWorkload == null) {
            throw new IllegalArgumentException("initialWorkload and finalWorkload are required");
        }
        if (initialWorkload.signum() < 0 || finalWorkload.signum() < 0) {
            throw new IllegalArgumentException("workload values cannot be negative");
        }
        return initialWorkload.subtract(finalWorkload).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Calculates initial amount by multiplying workload with unit price.
     *
     * @param workload work effort in person-days
     * @param unitPrice price per person-day
     * @return amount in yuan with two decimal places
     */
    public static BigDecimal calculateInitialAmount(BigDecimal workload, BigDecimal unitPrice) {
        if (workload == null || unitPrice == null) {
            throw new IllegalArgumentException("workload and unitPrice are required");
        }
        return workload.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);
    }
}
