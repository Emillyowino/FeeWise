package io.github.emillyowino.feewise;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class PaymentOptimizerTest {
    // Creating tariff map object
    private static final TariffBand tariffBand1 = new TariffBand(TransactionType.SEND_MONEY, 1, 49, 0);
    private static final TariffBand tariffBand2 = new TariffBand(TransactionType.SEND_MONEY, 50, 100, 0);
    private static final TariffBand tariffBand3 = new TariffBand(TransactionType.SEND_MONEY, 101, 500, 7);
    private static final TariffBand tariffBand4 = new TariffBand(TransactionType.SEND_MONEY, 501, 1000, 13);
    private static final List<TariffBand> sendMoneyBands = List.of(
        tariffBand1,
        tariffBand2,
        tariffBand3,
        tariffBand4
    );
    private static final Map<TransactionType, List<TariffBand>> tariffMap = Map.of(
        TransactionType.SEND_MONEY, sendMoneyBands
    );
    private static final FeeCalculator calculator = new FeeCalculator(tariffMap);
    @ParameterizedTest
    // amount, K (maximum transfers), lambda (effort cost), Expected
    @CsvSource({
        "0, 3, 2, 0", // Base Case
        "1, 1, 3, 0", // Smallest positive amount
        "100, 5, 3, 0", // Free tariff Boundary
        "101, 1, 3, 7", // Splitting prohibited
        "101, 2, 3, 3", // Splitting beneficial
        "150, 2, 7, 7", // Equal-cost alternatives
        "150, 2, 10, 7", // Effort outweighs savings
        "250, 2, 3, 7",
        "250, 3, 3, 6",
        "500, 5, 0, 0",
        "500, 5, 3, 7",
        "501, 2, 3, 10", // Crossing a tariff boundary
        "1000, 1, 0, 13", // Maximum supported test amount
        "250, 3, 2147483647, 7" // testing if we prevent Integer overflow when optimizing
    })
    void shouldOptimizeCorrectFee(int amount, int maximumTransfers, int effortCost, int expected) {
        PaymentOptimizer optimizer = new PaymentOptimizer(calculator, amount, maximumTransfers, effortCost);
        assertEquals(expected, optimizer.calculateMinimumCost(amount));
    } 

    @ParameterizedTest
    // A (amount), K (maximum transfers), lambda (effort cost)
    @CsvSource({
        "-250, 2, 3", // Negative amounts
        "250, 3, -3", // Negative effort costs
        "500, 0, 2", // Zero maximum transfers
        "500, -1, 3" // Negative maximum transfers
    })
    void shouldRejectInvalidArguments(int amount, int maximumTransfers, int effortCost) {
        assertThrows(IllegalArgumentException.class, () -> {
            new PaymentOptimizer(calculator, amount, maximumTransfers, effortCost);
        });
    } 

    // Testing PaymentOptimizerTest.java - reconstructPlan()
    @ParameterizedTest
    // amount, K (maximum transfers), lambda (effort cost), Expected
    @CsvSource({
        "0, 3, 2, 0", // Base Case
        "1, 1, 3, 0", // Smallest positive amount
        "100, 5, 3, 0", // Free tariff Boundary
        "101, 1, 3, 7", // Splitting prohibited
        "101, 2, 3, 3", // Splitting beneficial
        "150, 2, 7, 7", // Equal-cost alternatives
        "150, 2, 10, 7", // Effort outweighs savings
        "250, 2, 3, 7",
        "250, 3, 3, 6",
        "500, 5, 0, 0",
        "500, 5, 3, 7",
        "501, 2, 3, 10", // Crossing a tariff boundary
        "1000, 1, 0, 13" // Maximum supported test amount
    })
    void shouldReconstructCorrectTransfers(int amount, int maximumTransfers, int effortCost, int expected) {
        PaymentOptimizer optimizer = new PaymentOptimizer(calculator, amount, maximumTransfers, effortCost);
        List<Integer> list = optimizer.reconstructPlan(amount);
        int sumOfTransfers = 0;
        int numberOfTransfers = list.size();

        if (amount == 0) {
            assertEquals(0, list.size()); // Zero amount => Empty list
        }
       
        int combinedCosts = 0; // to assert that Actual fees + effort costs == Calculated minimum cost
        for (int transfer : list) {
            assertTrue(!(transfer < 1 || transfer > 1000)); // Individual transfers are strictly positive and supported
            sumOfTransfers += transfer;
            combinedCosts += calculator.calculateFee(TransactionType.SEND_MONEY, transfer);
        }
        combinedCosts += (effortCost * Math.max(0, (numberOfTransfers - 1))); // to cover the zero amount case where list is empty

        assertTrue(numberOfTransfers <= maximumTransfers); // Number of transfers is at most K
        assertEquals(amount, sumOfTransfers); // Sum of transfers == Original amount
        assertEquals(expected, optimizer.calculateMinimumCost(amount)); // Expected cost equals the calculated minimum cost
        assertEquals(expected, combinedCosts); // Expected cost equals the reconstructed combined cost
    } 

    // Compares both implementations (ORIGINAL optimizer and OPTIMIZED optimizer versions)
    @Test
    void shouldMatchBaselineOptimizer() {
        int[] effortArray = new int[] {0, 1, 3, 10};
        for (int amount = 0; amount <= 1000; amount++) { 
            for (int maxTransfers = 1; maxTransfers <= 5; maxTransfers++) { 
                for (int effort : effortArray) {
                    BaselinePaymentOptimizer baselineOptimizer = new BaselinePaymentOptimizer(calculator, amount, maxTransfers, effort);
                    PaymentOptimizer paymentOptimizer = new PaymentOptimizer(calculator, amount, maxTransfers, effort);
                    assertEquals(baselineOptimizer.calculateMinimumCost(), paymentOptimizer.calculateMinimumCost(amount), "Baseline optimizer not equal to Payment optimizer for amount:" + amount + " , maximum transfers: " + maxTransfers + " , effort cost: " + effort);
                }
            }
        }
    }

    // Testing DP reuse (verifying that a single optimizer produces correct results when queried for different amounts in an arbitrary order)
    private final PaymentOptimizer paymentOptimizer = new PaymentOptimizer(calculator, 500, 3, 3);
    @Test
    void shouldReuseOptimizerAcrossDifferentAmounts() {
        assertEquals(3, paymentOptimizer.calculateMinimumCost(150));
        assertEquals(7, paymentOptimizer.calculateMinimumCost(500));
        assertEquals(6, paymentOptimizer.calculateMinimumCost(250));
        List<Integer> transfers = paymentOptimizer.reconstructPlan(250);
        int sumOfTransfers = 0;
        for (Integer transfer : transfers) {
            sumOfTransfers += transfer;
        }
        assertEquals(250, sumOfTransfers);
        assertEquals(0, paymentOptimizer.calculateMinimumCost(100));
        assertEquals(0, paymentOptimizer.calculateMinimumCost(0));
        assertEquals(3, paymentOptimizer.calculateMinimumCost(150));
    }

    @Test
    void shouldRejectNegativeRequestedAmount() {
        paymentOptimizer.calculateMinimumCost(150);
        assertThrows(IllegalArgumentException.class, () -> {
            paymentOptimizer.calculateMinimumCost(-1);
        });
    }

    @Test
    void shouldRejectAmountExceedingMaximum() {
        paymentOptimizer.calculateMinimumCost(150);
        assertThrows(IllegalArgumentException.class, () -> {
            paymentOptimizer.reconstructPlan(501);
        });
    }

}