/* 
The Monthly Analyzer coordinates between TransactionLoader (this gives us a list of Transaction),
FeeCalculator (this calculates original fees for each transaction), PaymentOptimizer (this calculates optimized payment plans),
and MonthlyReport (this stores our aggregated results)
We group transactions by month and return a Map<YearMonth, MonthlyReport> 
The number of monthly reports generated depends on the nuber of months provided by the user
I use a TreeMap since I need the chronological ordering of the months for the user display in the dashboard
*/
package io.github.emillyowino.feewise;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class MonthlyAnalyzer {
    // From Main.java
    private final FeeCalculator calculator;
    private final int maximumTransfers;
    private final int effortCost;

    // MonthlyAnalyzer constructor
    public MonthlyAnalyzer(FeeCalculator calculator, int maximumTransfers, int effortCost) { 
        this.calculator = calculator;
        this.maximumTransfers = maximumTransfers;
        this.effortCost = effortCost;
    }

    // Grouping transactions by month
    private Map<YearMonth, List<Transaction>> groupByMonth(List<Transaction> transactions) {
        Map<YearMonth, List<Transaction>> map = new TreeMap<>();
        for (Transaction transaction : transactions) {
            YearMonth month = YearMonth.from(transaction.date());
            map.computeIfAbsent(month, k -> new ArrayList<>()).add(transaction);
        }
        return  map;
    }

    private Map<YearMonth, MonthlyReport> generateReports(Map<YearMonth, List<Transaction>> monthlyTransactions, PaymentOptimizer optimizer) {
        Map<YearMonth, MonthlyReport> map = new TreeMap<>();
        // Looping through each month
        for (Map.Entry<YearMonth, List<Transaction>> entry : monthlyTransactions.entrySet()) {
            YearMonth month = entry.getKey();
            List<Transaction> list = entry.getValue(); // list of transactions for each month
            // Initializing monthly totals
            int transactionCount = list.size();
            long totalTransactionValue = 0;
            long originalFees = 0;
            long optimizedFees = 0; 
            long totalEffortCost = 0;   
            // Looping through each transaction
            for (Transaction transaction : list) {
                int amount = transaction.amount();
                TransactionType transactionType = transaction.transactionType();

                totalTransactionValue += amount;
                int fee = calculator.calculateFee(transaction.transactionType(), amount);
                originalFees += fee;
                if (transactionType == TransactionType.SEND_MONEY) { // We optimize payment for SEND_MONEY (It's the only operation our optimizer currently works on)
                    int additionalTransfers = Math.max(0, optimizer.reconstructPlan(amount).size() - 1);
                    long individualEffortCost = (long) effortCost * additionalTransfers; // depends on the number of transfers of an individual transaction and the effortcost the user enters in Main.java
                    optimizedFees += optimizer.calculateMinimumCost(amount) -  individualEffortCost; // (Combined cost - Individual effort cost)
                    totalEffortCost += individualEffortCost;
                } else {
                    optimizedFees += fee; // Retaining original fee
                }               
            }
            MonthlyReport report = new MonthlyReport(month, transactionCount, totalTransactionValue, originalFees, optimizedFees, totalEffortCost);
            map.put(month, report);
        }
        return  map;
    }

    public Map<YearMonth, MonthlyReport> analyze(List<Transaction> transactions) {
        // We want one optimizer shared across all months with the same preferences
        int maximumAmount = 0; // maximum for SEND_MONEY transactions 
        for (Transaction transaction : transactions) {
            if (transaction.transactionType() == TransactionType.SEND_MONEY) {
                maximumAmount = Math.max(maximumAmount, transaction.amount());
            }
        }
        PaymentOptimizer optimizer = null;
        if (maximumAmount > 0) { 
            // We only initialize the optimizer if the dataset(payments the user made) contains SEND_MONEY transactions
            optimizer = new PaymentOptimizer(calculator, maximumAmount, maximumTransfers, effortCost);
        }
        Map<YearMonth, List<Transaction>> monthlyGrouping = groupByMonth(transactions);
        return generateReports(monthlyGrouping, optimizer);
    }
}



