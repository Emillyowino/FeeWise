// Collects the inputs and handles errors and displays results

package io.github.emillyowino.feewise;

import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.io.IOException;

public class Main{
    public static void main(String[] args) throws IOException {  
        final TariffLoader loader = new TariffLoader();
        Map<TransactionType, List<TariffBand>> tariffMap = loader.load("safaricom.csv");
        final FeeCalculator calculator = new FeeCalculator(tariffMap);
        Scanner scanner = new Scanner(System.in);
        System.out.println("Welcome to FeeWise");

        TransactionType transaction;
        while (true) {
            System.out.print("Enter the transaction type: ");    
            try {
                transaction = TransactionType.valueOf(scanner.nextLine().trim().toUpperCase());
                break;
            } catch (IllegalArgumentException e) {
                System.out.println("Invalid transaction type!");
            }          
        }

        int amount = 0;
        int fee = 0;
        while (true) {
            System.out.print("Enter the amount: ");
            if (scanner.hasNextInt()) {
                amount = scanner.nextInt();
                scanner.nextLine();
                try {
                    fee = calculator.calculateFee(transaction, amount);
                    break;
                } catch (IllegalArgumentException e) {
                    System.out.println("Amount unsupported for " + transaction.toString() + ".");
                } 

            }  else {
                System.out.println("Please enter a whole number.");
                scanner.nextLine();
            }

        }

        
        int totalDeduction = fee + amount;
        System.out.println("Transaction fee: KES " + fee);
        System.out.println("Total deduction: KES " + totalDeduction);
        scanner.close();
    }
}