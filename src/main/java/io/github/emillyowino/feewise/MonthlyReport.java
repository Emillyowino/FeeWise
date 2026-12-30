// For our Monthly Analyzer - stores our monthly aggregated results 
package io.github.emillyowino.feewise;

import java.time.YearMonth;

// Each record represents an aggregate monthly report
public record MonthlyReport(YearMonth month, int transactionCount, long totalTransactionValue, long originalFees, long optimizedFees, long totalEffortCost) {
    public MonthlyReport {
        // Validation
        if (month == null) throw new IllegalArgumentException("Month cannot be null");
        if (transactionCount < 0) throw new IllegalArgumentException("Transaction count cannot be negative");
        if (totalTransactionValue < 0) throw new IllegalArgumentException("Total transaction value cannot be negative");
        if (originalFees < 0) throw new IllegalArgumentException("Original fees cannot be negative");
        if (optimizedFees < 0) throw new IllegalArgumentException("Optimized fees cannot be negative");
        if (totalEffortCost < 0) throw new IllegalArgumentException("Total effort cost cannot be negative");
    }
    public long monetarySavings() {
        return originalFees - optimizedFees;
    }

    public long netBenefit() {
        return monetarySavings() - totalEffortCost;
    }

    public long projectedAnnualSavings() { // Monthly savings multiplied by 12, assuming similar spending across the months of a year
        return monetarySavings() * 12;
    }
}