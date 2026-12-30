// 	Read CSV rows and convert strings into transaction objects
package io.github.emillyowino.feewise;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class TransactionLoader {
    public List<Transaction> load(String filename) throws IOException {
        InputStream input = TransactionLoader.class.getResourceAsStream("/transactions/" + filename);
        if (input == null) throw new IOException("CSV File " + filename + " doesn't exist");
        InputStreamReader reader = new InputStreamReader(input, StandardCharsets.UTF_8);
        List<Transaction> list = new ArrayList<>(); 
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
                LocalDate date = LocalDate.parse(lineArray[0].trim());
                String recipient = lineArray[1].trim();
                TransactionType transactionType = TransactionType.valueOf(lineArray[2].trim());
                int amount = Integer.parseInt(lineArray[3].trim());
                
                Transaction transaction = new Transaction(date, recipient, transactionType, amount);

                list.add(transaction);
                readLine = br.readLine();
            }
        }
        return list;
    }

}