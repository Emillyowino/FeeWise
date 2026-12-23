package io.github.emillyowino.feewise;

import java.util.List;
import java.util.Map;
import java.io.IOException;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class TariffLoaderTest {
    @Test
    void shouldLoadSafaricomTariffs() throws IOException {
        // Arrange - create the loader object
        TariffLoader loader = new TariffLoader();
        // Act - call load and store its return value
        Map<TransactionType, List<TariffBand>> map = loader.load("safaricom.csv");
        // Assert - check the results
        assertEquals(5, map.size());
        assertEquals(15, map.get(TransactionType.SEND_MONEY).size());
    }
}