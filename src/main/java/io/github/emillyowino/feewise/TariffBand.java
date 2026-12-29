// Defines the pricing rule for a particular transaction type
// Determines whether an amount belongs to a range

package io.github.emillyowino.feewise;

public class TariffBand {
    private final TransactionType transactionType;
    private final int max;
    private final int min;
    private final int fee;

    public TariffBand(TransactionType transactionType, int min, int max, int fee) {
        if (transactionType == null) throw new IllegalArgumentException("Invalid: Transaction Type cannot be null");
        if (min > max) throw new IllegalArgumentException("Invalid: Maximum amount cannot be less than minimum amount");
        if (min < 0) throw new IllegalArgumentException("Invalid: Minimum amount cannot be negative");          
        if (fee < 0) throw new IllegalArgumentException("Invalid: Transaction fee cannot be negative");
        this.transactionType = transactionType;
        this.max = max;
        this.min = min;
        this.fee = fee;
    }

    // Does this amount belong to this range?
    public boolean contains(int amount) {
        return (amount >= min && amount <= max);
    }

    public TransactionType getTransactionType() {
        return transactionType;
    }

    public int getMin() {
        return min;
    }

    public int getMax() {
        return max;
    }

    public int getFee() {
        return fee;
    }

}