// Transaction ensures an individual transaction contains sensible data - we use it in the MonthlyAnalyzer
package io.github.emillyowino.feewise;

import java.time.LocalDate;

// each transaction entry (in CSV) becomes one Java object - represents an individual payment
public record Transaction(LocalDate date, String recipient, TransactionType transactionType, int amount) {
    public Transaction {
        if (date == null) throw new IllegalArgumentException("Date cannot be null");
        if (recipient == null) throw new IllegalArgumentException("Recipient cannot be null");
        if (recipient.isBlank()) throw new IllegalArgumentException("Recipient cannot be blank");
        if (transactionType == null) throw new IllegalArgumentException("Transaction type cannot be null");
        if (amount <= 0) throw new IllegalArgumentException("Amount must be greater than zero");
    }
}



