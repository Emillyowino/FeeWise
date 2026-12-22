package io.github.emillyowino.feewise;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;


public class TariffBandTest {
    private final TariffBand tariffBand = new TariffBand(TransactionType.SEND_MONEY, 101, 500, 7);

    @ParameterizedTest
    @CsvSource({
        "101, true",
        "500, true",
        "100, false",
        "501, false",
        "200, true",
        "-101, false"
    })
    void testContains(int amount, boolean expected) {
        assertEquals(expected, tariffBand.contains(amount));
    } 

    private TariffBand tariffBand1;
    @ParameterizedTest
    @CsvSource({
        ", 101, 500, 7",
        "SEND_MONEY, -1, 500, 7",
        "SEND_MONEY, 501, 500, 7",
        "SEND_MONEY, 101, 500, -7"
    })
    void shouldRejectInvalidArguments(TransactionType type, int min, int max, int fee) {
        assertThrows(IllegalArgumentException.class, () -> {
            tariffBand1 = new TariffBand(type, min, max, fee);
        });
    }

}