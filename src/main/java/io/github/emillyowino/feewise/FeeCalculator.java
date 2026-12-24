package io.github.emillyowino.feewise;

import java.util.List;
import java.util.Map;

public class FeeCalculator {
    private final Map<TransactionType, List<TariffBand>> tariffMap;
    
    public FeeCalculator(Map<TransactionType, List<TariffBand>> tariffMap) {
        if (tariffMap == null) throw new NullPointerException("Tarrif Map not initialized");
        if (tariffMap.isEmpty()) throw new IllegalArgumentException("Tariff map cannot be null or empty");
        this.tariffMap = tariffMap;

    }

    public int calculateFee(TransactionType transaction, int amount) {
        if (amount < 0) throw new IllegalArgumentException("Unsupported amount");
        if (transaction == null) throw new NullPointerException("Transaction type not entered");
        List<TariffBand> list = tariffMap.get(transaction);
        if (list == null) throw new IllegalArgumentException("Unsupported transaction type");
        // Using binary search to find the tariffBand for a specific amount the user enters
        int hi = list.size() - 1;
        int lo = 0;
        int mid;
        while (lo <= hi) {
            mid = lo + (hi - lo) / 2;
            TariffBand midBand = list.get(mid);
            if (midBand.contains(amount)) {
                return midBand.getFee();
            } else if (amount > midBand.getMax()) {
                lo = mid + 1;
            } else {
                hi = mid - 1;
            }
        }

        throw new IllegalArgumentException("Invalid request for the transaction " + transaction + " for the amount " + amount);        
    }
}