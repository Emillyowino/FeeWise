// Collects the inputs and handles errors and displays results

package io.github.emillyowino.feewise;

import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.io.IOException;
import java.time.YearMonth;

public class Main{
    // main() : Initializes the application and the display menu
    public static void main(String[] args) throws IOException {  
        final TariffLoader loader = new TariffLoader();
        Map<TransactionType, List<TariffBand>> tariffMap = loader.load("safaricom.csv");
        final FeeCalculator calculator = new FeeCalculator(tariffMap);
        Scanner scanner = new Scanner(System.in);
        // Displaying the MENU
        System.out.println("\n========== FEEWISE ==========");

        boolean running = true;
        while(running) {
            System.out.println("1. Analyze a single payment");
            System.out.println("2. Analyze monthly transactions");
            System.out.println("3. Exit");
            int selection = readInteger(scanner, "Select an option: (1-3): ", 1, 3);
            switch (selection) {
                case 1:
                    analyzeSinglePayment(scanner, calculator);
                    break;
                case 2:
                    analyzeMonthlyTransactions(scanner, calculator);
                    break;
                case 3:
                    System.out.println("Thank you for using FeeWise!");
                    running = false;
                    break;
            }
        }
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
            int combinedCost = paymentOptimizer.calculateMinimumCost(amount);
            List<Integer> transfers = paymentOptimizer.reconstructPlan(amount); // payment breakdown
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
    private static void analyzeMonthlyTransactions(Scanner scanner, FeeCalculator calculator) throws IOException {
        TransactionLoader transactionLoader = new TransactionLoader();
        List<Transaction> transactions = transactionLoader.load("student.csv");
        // Reading user preferences
        int effortCost = readInteger(scanner, "Enter the effort cost: ", 0, 1000);
        int maximumTransfers = readInteger(scanner, "Enter maximum transfers (1-10): ", 1, 10);
        // Analyzer object 
        MonthlyAnalyzer analyzer = new MonthlyAnalyzer(calculator, maximumTransfers, effortCost);
        Map<YearMonth, MonthlyReport> reports = analyzer.analyze(transactions);

        if (reports.isEmpty()) {
            System.out.println("No transactions found.");
            return;
        }

        for (MonthlyReport report : reports.values()) {
            System.out.println("\n========== MONTHLY REPORT ==========");
            System.out.printf("%-28s %s%n", "Month:", report.month());
            System.out.printf("%-28s %,d%n", "Transactions:", report.transactionCount());
            System.out.printf("%-28s KES %,d%n", "Total transaction value:", report.totalTransactionValue());

            System.out.println("\n---------- FEE ANALYSIS ----------");
            System.out.printf("%-28s KES %,d%n", "Original fees:", report.originalFees());
            System.out.printf("%-28s KES %,d%n", "Optimized fees:", report.optimizedFees());
            System.out.printf("%-28s KES %,d%n", "Total effort cost:", report.totalEffortCost());

            System.out.println("\n---------- SAVINGS ----------");
            System.out.printf("%-28s KES %,d%n", "Monetary savings:", report.monetarySavings());
            System.out.printf("%-28s KES %,d%n", "Net benefit:", report.netBenefit());
            System.out.printf("%-28s KES %,d%n", "Projected annual savings:", report.projectedAnnualSavings());

            System.out.println("\nAnnual projection assumes similar monthly spending.");
            System.out.println("Simulation only. No transactions have been executed.");
            System.out.println("====================================\n");
        }
    }
}