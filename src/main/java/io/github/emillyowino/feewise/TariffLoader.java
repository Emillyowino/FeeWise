// Opens the CSV, converts each line into a TarrifBand Object
//It loads and validates the tarrif data

package io.github.emillyowino.feewise;

import java.util.List;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class TariffLoader { // we create the TariffLoader once at startup
    // we create the Tarriff map once at startup 
    public Map<TransactionType, List<TariffBand>> load(String filename) throws IOException {
        InputStream input = TariffLoader.class.getResourceAsStream("/tariffs/" + filename);
        if (input == null) throw new IOException("CSV File " + filename + " doesn't exist");
        InputStreamReader reader = new InputStreamReader(input, StandardCharsets.UTF_8);
        Map<TransactionType, List<TariffBand>> map = new HashMap<>();  
        try (BufferedReader br = new BufferedReader(reader)) {
            br.readLine(); // consuming the header of the CSV
            String readLine = br.readLine();
            while (readLine != null) {
                if (readLine.isBlank()) {
                    readLine = br.readLine();
                    continue;
                }
                String[] lineArray = readLine.split(",", -1);
                if (lineArray.length != 4) throw new IllegalArgumentException("Incorrect CSV entry");
                TransactionType transactionType = TransactionType.valueOf(lineArray[0].trim());
                int min = Integer.parseInt(lineArray[1].trim());
                int max = Integer.parseInt(lineArray[2].trim());
                int fee = Integer.parseInt(lineArray[3].trim());

                TariffBand band = new TariffBand(transactionType, min, max, fee);
                map.computeIfAbsent(transactionType, k -> new ArrayList<>()).add(band);
                readLine = br.readLine();
            }
        }
        for (List<TariffBand> bands : map.values()) {
            // sorting tariffBands
            bands.sort(Comparator.comparingInt(TariffBand::getMin));
            for (int i = 0; i < bands.size() - 1; i++) {
                // checking overlapping bands
                TariffBand current = bands.get(i);
                TariffBand next = bands.get(i + 1);
                if (current.getMax() >= next.getMin()) {
                    throw new IllegalArgumentException("Overlapping tariff bands in " + filename + " for " + 
                        current.getTransactionType() +
                        " [" + current.getMin() + ", " + current.getMax() + "] and " +
                        "[" + next.getMin() + ", " + next.getMax() + "]"
                    );
                }
            }
        }
        return map;
    }
   
}

