// Optimized production algorithm

package io.github.emillyowino.feewise;

import java.util.ArrayList;
import java.util.List;

public class PaymentOptimizer {
    private final int amount;
    private final int maximumTransfers;
    private final int effortCost;
    private final int[][] dpArray;
    private final int[][] choice; // to backtrack so as to reconstruct transfers 
    private boolean computed; // tracking if PaymentOptimizer() (DP) has been computed before running reconstructPlan()
    private final List<TariffBand> tariffBands; 

    public PaymentOptimizer(FeeCalculator calculator, int amount, int maximumTransfers, int effortCost) { // we create this once per optimization request 
        if (amount < 0) throw new IllegalArgumentException("Amount cannot be negative");
        if (maximumTransfers < 1) throw new IllegalArgumentException("Maximum transfers must be at least 1");
        if (effortCost < 0) throw new IllegalArgumentException("Effort cost cannot be negative");

        TransactionType transaction = TransactionType.SEND_MONEY;
        this.amount = amount;
        this.maximumTransfers = maximumTransfers;
        this.effortCost = effortCost;
        this.dpArray = new int[amount + 1][maximumTransfers + 1]; // we create the matrices once per optimizer object
        this.choice = new int[amount + 1][maximumTransfers + 1];
        this.computed = false;
        this.tariffBands = calculator.getTariffBands(TransactionType.SEND_MONEY);

        for (int i = 1; i < amount + 1; i++) {
            dpArray[i][0] = Integer.MAX_VALUE; // (CASE: Impossible - can't send a given amount )
            dpArray[i][1] = calculator.calculateFee(transaction, i); // (CASE: i == j) calculating the fee of a given amount
            choice[i][1] = i;
        }       
    }

    public int calculateMinimumCost() {
        if (computed) return dpArray[amount][maximumTransfers]; // In case calculateMinimumCost() is called twice - don't wanna repeat the expensive computation
        // i = amount we are solving for
        // k = maximum transfers available
        // j = amount we choose to send in the first transfer
        // i - j = remaining amount  
        // k  - 1 = remaining transfer allowance

        // recurring min from j = 1 to j = i - 1

        for (int k = 2; k < maximumTransfers + 1; k++) {
            for (int i = 1; i < amount + 1; i++) {
                int min = dpArray[i][1];
                choice[i][k] = i;
                for (TariffBand band : tariffBands) {
                    if (band.getMin() >= i) break; // eliminating impossible bands - too large for a split
                    int j = Math.min(i - 1, band.getMax()); // selecting the optimal candidate within each band - to minimize the remaining amount 
                    int feePlus = band.getFee() + dpArray[i - j][k - 1] + effortCost;
                    if (min > feePlus) { // Updating min & the corresponding first transfer amount
                        min = feePlus;
                        choice[i][k] = j;
                    }
                }
                dpArray[i][k] = min;
            }
        }
        computed = true; 
        return dpArray[amount][maximumTransfers];
    }

    public List<Integer> reconstructPlan() {
        if (!computed) calculateMinimumCost(); // computation hasn't happened, so we compute the minimum cost 

        List<Integer> transfers = new ArrayList<>(); // Stores the payment breakdown
        int remainingAmount = amount; // Money remaining to send
        int remainingTransfers = maximumTransfers; // Transfers still available

        while (remainingAmount != 0) {
            int currentChoice = choice[remainingAmount][remainingTransfers]; // Retrieve current choice: amount selected at the current state
            transfers.add(currentChoice); // Add choice to list
            remainingAmount -= currentChoice; // Update remaining amount
            remainingTransfers -= 1; // Update remaining transfers
        }
        return transfers;
    }
}