package io.github.emillyowino.feewise;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

public class FeeCalculatorTest {
    // Creating tariff map object
    private static final TariffBand tariffBand1 = new TariffBand(TransactionType.SEND_MONEY, 1, 100, 0);
    private static final TariffBand tariffBand2 = new TariffBand(TransactionType.SEND_MONEY, 101, 500, 7);
    private static final TariffBand tariffBand3 = new TariffBand(TransactionType.SEND_MONEY, 501, 1000, 13);
    private static final TariffBand tariffBand4 = new TariffBand(TransactionType.WITHDRAW_AGENT, 50, 100, 11);
    private static final List<TariffBand> sendMoneyBands = List.of(
        tariffBand1,
        tariffBand2,
        tariffBand3
    );
    private static final List<TariffBand> withdrawAgentBands = List.of(tariffBand4);
    private static final Map<TransactionType, List<TariffBand>> tariffMap = Map.of(
        TransactionType.SEND_MONEY, sendMoneyBands,
        TransactionType.WITHDRAW_AGENT, withdrawAgentBands
    );
    private static final FeeCalculator calculator = new FeeCalculator(tariffMap);
    @ParameterizedTest
    @CsvSource({
        "SEND_MONEY, 1, 0",
        "SEND_MONEY, 60, 0",
        "SEND_MONEY, 99, 0",
        "SEND_MONEY, 100, 0",
        "SEND_MONEY, 101, 7",
        "SEND_MONEY, 200, 7",
        "SEND_MONEY, 500, 7",
        "SEND_MONEY, 501, 13",
        "SEND_MONEY, 504, 13",
        "SEND_MONEY, 1000, 13",
        "WITHDRAW_AGENT, 60, 11"
    })
    void shouldCalculateCorrectFee(TransactionType transaction, int amount, int expected) {
        assertEquals(expected, calculator.calculateFee(transaction, amount));
    } 

    @ParameterizedTest
    @CsvSource({
        "SEND_MONEY, -1",
        "SEND_MONEY, 0",
        "SEND_MONEY, 1001",
        "WITHDRAW_AGENT, 49",
        "WITHDRAW_ATM, 200"
    })
    void shouldRejectInvalidArguments(TransactionType transaction, int amount) {
        assertThrows(IllegalArgumentException.class, () -> {
            calculator.calculateFee(transaction, amount);
        });
    } 


    private static final Map<TransactionType, List<TariffBand>> emptyTariffMap = Map.of();
    @Test
    void shouldRejectEmptyTariffMap() {
        assertThrows(IllegalArgumentException.class, () -> {
            new FeeCalculator(emptyTariffMap);
        });
    }
    
    @Test
    void shouldRejectNullTransactionType() {
        assertThrows(NullPointerException.class, () -> {
            calculator.calculateFee(null, 100);
        });
    }

    private static final Map<TransactionType, List<TariffBand>> nullTariffMap = null;
    @Test
    void shouldRejectNullTariffMap() {
        assertThrows(NullPointerException.class, () -> {
            new FeeCalculator(nullTariffMap);
        });
    }
}