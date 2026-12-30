// Collects the inputs and handles errors and displays results

package io.github.emillyowino.feewise;

import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.io.IOException;

public class Main{
    // main() : Initializes the application and the display menu
    public static void main(String[] args) throws IOException {  
        final TariffLoader loader = new TariffLoader();
        Map<TransactionType, List<TariffBand>> tariffMap = loader.load("safaricom.csv");
        final FeeCalculator calculator = new FeeCalculator(tariffMap);
        Scanner scanner = new Scanner(System.in);
        System.out.println("Welcome to FeeWise");
        analyzeSinglePayment(scanner, calculator);
        scanner.close();
    }

    // analyzeSinglePayment() : interactive optimizer
    private static void analyzeSinglePayment(Scanner scanner, FeeCalculator calculator) {
        // Reading transaction type 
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
        // Reading and validating amount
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
        // ORIGINAL PAYMENT
        int totalDeduction = fee + amount;
        System.out.println("\n========== ORIGINAL PAYMENT ==========");
        System.out.printf("%-22s %s%n", "Transaction type:", transaction);
        System.out.printf("%-22s KES %,d%n", "Amount:", amount);
        System.out.printf("%-22s KES %,d%n", "Transaction fee:", fee);
        System.out.printf("%-22s KES %,d%n", "Total deduction:", totalDeduction);
      
        
        if (transaction == TransactionType.SEND_MONEY) {
            // Collect optimization parameters
            int effortCost = readInteger(scanner, "Enter the effort cost: ", 0, 1000);
            int maximumTransfers = readInteger(scanner, "Enter maximum transfers (1-10): ", 1, 10);
            // Initialize optimizer
            PaymentOptimizer paymentOptimizer = new PaymentOptimizer(calculator, amount, maximumTransfers, effortCost);
            // Calculate and display results
            // SIMULATED PLAN
            int combinedCost = paymentOptimizer.calculateMinimumCost();
            List<Integer> transfers = paymentOptimizer.reconstructPlan(); // payment breakdown
            int numberOfTransfers = transfers.size();
            int totalEffortCost = (Math.max(0, numberOfTransfers - 1) * effortCost);
            int transactionFees = combinedCost -  totalEffortCost;
            // SAVINGS
            int monetarySavings = fee - transactionFees;
            int netBenefit = fee - combinedCost;
            // Displaying results
            System.out.println("\n========== SIMULATED PLAN ==========");
            System.out.printf("%-22s %s%n", "Payment breakdown:", transfers);
            System.out.printf("%-22s %d%n", "Number of transfers:", numberOfTransfers);
            System.out.printf("%-22s KES %,d%n", "Transaction fees:", transactionFees);
            System.out.printf("%-22s KES %,d%n", "Total effort cost:", totalEffortCost);
            System.out.printf("%-22s KES %,d%n", "Combined cost:", combinedCost);

            System.out.println("\n========== SAVINGS ==========");
            System.out.printf("%-22s KES %,d%n", "Monetary savings:", monetarySavings);
            System.out.printf("%-22s KES %,d%n", "Net benefit:", netBenefit);

            if (numberOfTransfers == 1) {
                System.out.println("\nYour original payment is already optimal under your selected preferences.");
            } else {
                System.out.printf("%nEstimated monetary savings: KES %,d across %d transfers.%n",
                        monetarySavings, numberOfTransfers);
            }

            System.out.println("\nSimulation only. No transactions have been executed.");
            System.out.println("====================================");
        }      
    }

    // Input validation helper function
    private static int readInteger(Scanner scanner, String prompt, int minimum, int maximum) {
        int value = 0;
        while (true) {
            System.out.print(prompt);
            if (scanner.hasNextInt()) {
                value = scanner.nextInt();
                scanner.nextLine();
                if (value < minimum || value > maximum) {
                    System.out.println("Please enter a valid number.");
                } else return value; // valid input
            } else {
                System.out.println("Please enter a whole number.");
                scanner.nextLine();
            }
        }
    }

    // Loads transaction CSV and generate reports
    private static void analyzeMonthlyTransactions() {

    }

}