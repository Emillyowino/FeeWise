package io.github.emillyowino.feewise;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class MonthlyAnalyzerTest {
     // Creating tariff map object
    private static final TariffBand tariffBand1 = new TariffBand(TransactionType.SEND_MONEY, 1, 49, 0);
    private static final TariffBand tariffBand2 = new TariffBand(TransactionType.SEND_MONEY, 50, 100, 0);
    private static final TariffBand tariffBand3 = new TariffBand(TransactionType.SEND_MONEY, 101, 500, 7);
    private static final TariffBand tariffBand4 = new TariffBand(TransactionType.WITHDRAW_AGENT, 501, 1000, 29);
    private static final TariffBand tariffBand5= new TariffBand(TransactionType.BUY_GOODS, 1, 250000, 0);
    private static final List<TariffBand> sendMoneyBands = List.of(
        tariffBand1,
        tariffBand2,
        tariffBand3
    );
    private static final List<TariffBand> withdrawAgentBands = List.of(
        tariffBand4
    );
    private static final List<TariffBand> buyGoodsBands = List.of(
        tariffBand5
    );
    private static final Map<TransactionType, List<TariffBand>> tariffMap = Map.of(
        TransactionType.SEND_MONEY, sendMoneyBands,
        TransactionType.WITHDRAW_AGENT, withdrawAgentBands,
        TransactionType.BUY_GOODS, buyGoodsBands
    );

    private static final FeeCalculator calculator = new FeeCalculator(tariffMap);
    private static final int maximumTransfers = 3;
    private static final int effortCost = 3;
    // ARRANGE
    // Creating Transaction objects
    private static final Transaction transaction1 = new Transaction(LocalDate.of(2026, 12, 1), "Matatu", TransactionType.SEND_MONEY, 150);
    private static final Transaction transaction2 = new Transaction(LocalDate.of(2026, 12, 2), "Friend", TransactionType.SEND_MONEY, 250);
    private static final Transaction transaction3 = new Transaction(LocalDate.of(2026, 12, 3), "Agent", TransactionType.WITHDRAW_AGENT, 1000);
    private static final Transaction transaction4 = new Transaction(LocalDate.of(2026, 12, 4), "Supermarket", TransactionType.BUY_GOODS, 800);
    private static final Transaction transaction5 = new Transaction(LocalDate.of(2026, 1, 1), "Lunch", TransactionType.SEND_MONEY, 500);
    // Stroring the Transaction objects in List<Transaction>
    private static final List<Transaction> transaction = List.of(
        transaction1,
        transaction2,
        transaction3,
        transaction4,
        transaction5
    );
    // Initializing the MonthlyAnalyzer
    MonthlyAnalyzer analyzer = new MonthlyAnalyzer(calculator, maximumTransfers, effortCost);
    // ACT
    Map<YearMonth, MonthlyReport> map = analyzer.analyze(transaction);
    // ASSERT
    @Test
    void shouldReturnCorrectReportDecember() {
        // Verifying that the map contains two monthly reports
        assertEquals(2, map.size());
        // Retrieving December's report
        MonthlyReport decemberReport = map.get(YearMonth.of(2026, 12));
        // Verifying its eight expected values
        assertEquals(4, decemberReport.transactionCount());
        assertEquals(2200, decemberReport.totalTransactionValue());
        assertEquals(43, decemberReport.originalFees());
        assertEquals(29, decemberReport.optimizedFees());
        assertEquals(9, decemberReport.totalEffortCost());
        assertEquals(14, decemberReport.monetarySavings());
        assertEquals(5, decemberReport.netBenefit());
        assertEquals(168, decemberReport.projectedAnnualSavings());
    } 

    @Test
    void shouldReturnCorrectReportJanuary() {
        // Verifying that the map contains two monthly reports
        assertEquals(2, map.size());
        // Retrieving January's report
        MonthlyReport januaryReport = map.get(YearMonth.of(2026, 1));
        // Verifying its eight expected values
        assertEquals(1, januaryReport.transactionCount());
        assertEquals(500, januaryReport.totalTransactionValue());
        assertEquals(7, januaryReport.originalFees());
        assertEquals(7, januaryReport.optimizedFees());
        assertEquals(0, januaryReport.totalEffortCost());
        assertEquals(0, januaryReport.monetarySavings());
        assertEquals(0, januaryReport.netBenefit());
        assertEquals(0, januaryReport.projectedAnnualSavings());
    } 

    // Verifying chronological order
    @Test
    void shouldBeChronological() { 
        List<YearMonth> expected = List.of(
            YearMonth.of(2026, 1),
            YearMonth.of(2026, 12)
        );
        List<YearMonth> actual = List.copyOf(map.keySet());
        assertEquals(expected, actual);
    }
}