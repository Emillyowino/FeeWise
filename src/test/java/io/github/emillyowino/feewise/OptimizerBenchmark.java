// We use this to to measure the actual performance improvement of our algorithm
// Original DP => O(KA²), Tariff-band optimized DP => O(KAB), Cached cost lookup => O(1)
// We use: Measured runs of 10, Warm-up runs of 5
package io.github.emillyowino.feewise;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class OptimizerBenchmark {
    private static volatile int sink; // To prevent JVM from optimize away/discarding the unused result computations
    // We give it its own main so the benchmarking runs independently of our JUnit tests
    public static void main(String[] args) throws IOException {  
        final TariffLoader loader = new TariffLoader();
        final Map<TransactionType, List<TariffBand>> tariffMap = loader.load("safaricom.csv");
        final FeeCalculator calculator = new FeeCalculator(tariffMap);
        final int[] amounts = {500, 1000, 2500, 5000, 10000};
        final int maximumTransfers = 5;
        final int effortCost = 3;
        final int warmupRuns = 5;
        final int measuredRuns = 10;

        System.out.println("\n================ FEEWISE PERFORMANCE BENCHMARK ================");
        System.out.printf("Maximum transfers: %d | Effort cost: %d%n", maximumTransfers, effortCost);
        System.out.printf("Warm-up runs: %d | Measured runs: %d%n%n", warmupRuns, measuredRuns);
        System.out.printf("%-12s %15s %15s %12s %18s%n","Amount (KES)", "Baseline (ms)", "Optimized (ms)", "Speedup", "Cached (ns/query)");
        System.out.println("-".repeat(76));

        // Benchmarking baseline vs optimized DP
        for (int amount : amounts) {
            // Ensuring we don't report performance improvements for an amount where both (optimized and baseline) algorithms disagree
            BaselinePaymentOptimizer baselineOptimizer = new BaselinePaymentOptimizer(calculator, amount, maximumTransfers, effortCost);
            PaymentOptimizer optimizedOptimizer = new PaymentOptimizer(calculator, amount, maximumTransfers, effortCost);
            int baselineCost = baselineOptimizer.calculateMinimumCost();
            int optimizedCost = optimizedOptimizer.calculateMinimumCost(amount);
            if (baselineCost != optimizedCost) {
                throw new IllegalStateException(
                    "Optimizer mismatch for amount " + amount +
                    ". Baseline: " + baselineCost +
                    ", Optimized: " + optimizedCost
                );
            }
            
            long[] baselineTimings = benchmarkBaseline(calculator, amount, maximumTransfers, effortCost, warmupRuns, measuredRuns);
            long[] optimizedTimings = benchmarkOptimized(calculator, amount, maximumTransfers, effortCost, warmupRuns, measuredRuns);
            long[] cachedTimings = benchmarkCachedLookup(calculator, amount, maximumTransfers, effortCost, warmupRuns, measuredRuns);

            double baselineMs = median(baselineTimings) / 1_000_000.0;
            double optimizedMs = median(optimizedTimings) / 1_000_000.0;
            double cachedNs = median(cachedTimings) / 100_000.0;

            double speedup = baselineMs / optimizedMs;

            System.out.printf("%,12d %15.4f %15.4f %11.2fx %18.4f%n", amount, baselineMs, optimizedMs, speedup, cachedNs);
        }
    }

    // Measures the original DP
    private static long[] benchmarkBaseline(FeeCalculator calculator, int amount, int maximumTransfers, int effortCost, int warmupRuns, int measuredRuns) {
        // timings stores the individual execution times, we use it to calculate the median afterward
        long[] timings = new long[measuredRuns];
        for (int i = 0; i < warmupRuns; i++) {
            BaselinePaymentOptimizer optimizer = new BaselinePaymentOptimizer(calculator, amount, maximumTransfers, effortCost);
            sink = optimizer.calculateMinimumCost();
        }
        for (int i = 0; i < measuredRuns; i++) {
            long start = System.nanoTime();
            BaselinePaymentOptimizer optimizer = new BaselinePaymentOptimizer(calculator, amount, maximumTransfers, effortCost);
            int result = optimizer.calculateMinimumCost();
            long elapsed = System.nanoTime() - start;
            sink = result;
            timings[i] = elapsed;
        }
        return timings;
    }

    // Measures the optimized DP
    private static long[] benchmarkOptimized(FeeCalculator calculator, int amount, int maximumTransfers, int effortCost, int warmupRuns, int measuredRuns) {
         // timings stores the individual execution times, we use it to calculate the median afterward
        long[] timings = new long[measuredRuns];
        for (int i = 0; i < warmupRuns; i++) {
            PaymentOptimizer optimizer = new PaymentOptimizer(calculator, amount, maximumTransfers, effortCost);
            sink = optimizer.calculateMinimumCost(amount);
        }
        for (int i = 0; i < measuredRuns; i++) {
            long start = System.nanoTime();
            PaymentOptimizer optimizer = new PaymentOptimizer(calculator, amount, maximumTransfers, effortCost);
            int result = optimizer.calculateMinimumCost(amount);
            long elapsed = System.nanoTime() - start;
            sink = result;
            timings[i] = elapsed;
        }
        return timings;
    }

    // Measures repeated cached queries
    private static long[] benchmarkCachedLookup(FeeCalculator calculator, int amount, int maximumTransfers, int effortCost, int warmupRuns, int measuredRuns) {
        PaymentOptimizer optimizer = new PaymentOptimizer(calculator, amount, maximumTransfers, effortCost);
        optimizer.calculateMinimumCost(amount);

        long[] timings = new long[measuredRuns];
        for (int i = 0; i < warmupRuns; i++) {
            int sum = 0;
            for (int j = 0; j < 100_000; j++) {
                sum += optimizer.calculateMinimumCost(j % (amount + 1));
            }
            sink = sum;
        }

        for (int i = 0; i < measuredRuns; i++) {
            int sum = 0;
            long start = System.nanoTime();
            for (int j = 0; j < 100000; j++) {
                int result = optimizer.calculateMinimumCost(j % (amount + 1));
                sum += result;
            }
            long elapsed = (System.nanoTime() - start); 
            sink = sum;
            timings[i] = elapsed;
        }
        return timings;
    }

    // Calculates the median execution time
    private static double median(long[] timings) {
        Arrays.sort(timings);
        int middleIndex = timings.length / 2;
        if ((timings.length % 2) != 0) { // odd length
            return timings[middleIndex];
        }
        return (timings[middleIndex - 1] + (double) timings[middleIndex]) / 2.0;
    }
}