// Optimized production algorithm

package io.github.emillyowino.feewise;

import java.util.ArrayList;
import java.util.List;

public class PaymentOptimizer {
    private final int maximumAmount; // Maximum amount covered by the optimizer (Largest payment supported by this optimizer)
    private final int maximumTransfers; // Maximum number of permitted transfers
    private final int effortCost; // Additional cost per extra transfer
    private final int[][] dpArray; // Minimum costs for each amount and transfer allowance
    private final int[][] choice; // to backtrack so as to reconstruct transfers - First transfer selected for each optimal subproblem
    private boolean computed; // tracking if PaymentOptimizer() (DP tables) has been computed/populated before running reconstructPlan()
    private final List<TariffBand> tariffBands; 

    public PaymentOptimizer(FeeCalculator calculator, int maximumAmount, int maximumTransfers, int effortCost) { // we create this once per optimization request 
        if (maximumAmount < 0) throw new IllegalArgumentException("Maximum amount cannot be negative");
        if (maximumTransfers < 1) throw new IllegalArgumentException("Maximum transfers must be at least 1");
        if (effortCost < 0) throw new IllegalArgumentException("Effort cost cannot be negative");

        TransactionType transaction = TransactionType.SEND_MONEY;
        this.maximumAmount = maximumAmount;
        this.maximumTransfers = maximumTransfers;
        this.effortCost = effortCost;
        this.dpArray = new int[maximumAmount + 1][maximumTransfers + 1]; // we create the matrices once per optimizer object
        this.choice = new int[maximumAmount + 1][maximumTransfers + 1];
        this.computed = false;
        this.tariffBands = calculator.getTariffBands(TransactionType.SEND_MONEY);

        // Base Cases
        for (int i = 1; i < maximumAmount + 1; i++) {
            dpArray[i][0] = Integer.MAX_VALUE; // (CASE: Impossible - can't send a given maximum amount ) - Sending a positive amount with zero transfers is impossible
            // With one transfer, the entire amount must be sent directly
            dpArray[i][1] = calculator.calculateFee(transaction, i); // (CASE: i == j) calculating the fee of a given maximum amount
            choice[i][1] = i;
        }       
    }

    // DP METHOD
    // PARAMETER: requestedAmount - Individual payment being queried
    // Computes the DP tables once and reuses them for subsequent queries.

    // Time: O(K * A * B) preprocessing, O(1) per subsequent cost query
    // Space: O(K * A)
    // A = maximum amount, K = maximum transfers, B = number of tariff bands
    public int calculateMinimumCost(int requestedAmount) { // we have this parameter so we can reuse the dp for various amounts if we have same maximum transfers and effort cost parameters rather than reconstrcuting the dpArray matrix each time (we just look for the maximum amount user enters and use it to construct our optimizer)
        if (requestedAmount < 0 || requestedAmount > maximumAmount) {
            throw new IllegalArgumentException("Requested amount outside optimizer range");
        }
        // Enabling caching - preventing repeated computation
        if (computed) return dpArray[requestedAmount][maximumTransfers]; // In case calculateMinimumCost() is called twice - don't wanna repeat the expensive computation
        // i = payment amount we are solving for
        // k = maximum transfers available
        // j = amount we choose to send in the first transfer
        // i - j = remaining amount  
        // k  - 1 = remaining transfer allowance

        // WHY DOES THIS WORK? (Improvement from the Baseline algorithm)
        // Within a tariff band, every transfer has the same fee.
        // For contiguous, nondecreasing tariffs starting at 1,
        // the optimal remaining cost is nondecreasing with amount.
        // Therefore, only the largest valid first transfer in each band
        // needs to be considered.
        for (int k = 2; k < maximumTransfers + 1; k++) {
            for (int i = 1; i < maximumAmount + 1; i++) {
                int min = dpArray[i][1];
                choice[i][k] = i;
                for (TariffBand band : tariffBands) {
                    if (band.getMin() >= i) break; // eliminating impossible bands - too large for a split
                    int j = Math.min(i - 1, band.getMax()); // selecting the optimal candidate within each band - to minimize the remaining maximum amount 
                    long feePlus = (long) band.getFee() + dpArray[i - j][k - 1] + effortCost; // preventing integer overflow incase user instantiates PaymentOptimizer directly with an extreme effort cost
                    if (min > feePlus) { // Updating min & the corresponding first transfer amount
                        min = (int) feePlus;
                        choice[i][k] = j;
                    }
                }
                dpArray[i][k] = min;
            }
        }
        computed = true; 
        return dpArray[requestedAmount][maximumTransfers];
    }

    // Reconstructs an optimal payment plan by following stored decisions.
    // Time: O(K) after preprocessing.
    public List<Integer> reconstructPlan(int requestedAmount) {
        calculateMinimumCost(requestedAmount); // computation hasn't happened, so we compute the minimum cost 

        List<Integer> transfers = new ArrayList<>(); // Stores the payment breakdown
        int remainingAmount = requestedAmount; // Money remaining to send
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