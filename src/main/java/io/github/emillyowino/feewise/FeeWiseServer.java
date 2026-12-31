// Handles browser requests
package io.github.emillyowino.feewise;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import com.google.gson.Gson;
import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.net.URLDecoder;
import java.util.HashMap;
import java.util.ArrayList;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.Map;

public class FeeWiseServer {

    private static final int PORT = 8080; // 8080 - Port through which the browser communicates
    private static final Gson gson = new Gson();
    public static void main(String[] args) throws IOException {
        // Initialize the tariff engine once
        TariffLoader loader = new TariffLoader();
        Map<TransactionType, List<TariffBand>> tariffMap = loader.load("safaricom.csv");
        FeeCalculator calculator = new FeeCalculator(tariffMap);

        // Create a local HTTP server - HttpServer (Listens for incoming HTTP requests)
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", PORT), 0);

        // Register frontend routes
        server.createContext("/", exchange -> serveFile(exchange, "/web/index.html", "text/html"));
        server.createContext("/style.css", exchange -> serveFile(exchange, "/web/style.css", "text/css"));
        server.createContext("/app.js", exchange -> serveFile(exchange, "/web/app.js", "text/javascript"));

        server.createContext("/api/analyze", exchange -> handleAnalysis(exchange, calculator));
        server.createContext("/api/optimize", exchange -> handleOptimization(exchange, calculator));
        // Start the server
        server.start();

        System.out.println("FeeWise server is running.");
        System.out.println("Open http://127.0.0.1:" + PORT);
    }

    // Helper method to validate maxTransfers & effortCost for handleAnalysis() & handleOptimization()
    // the record...allows a single method to return both values (maxTransfers & effortCost) together
    private record Preferences(int maxTransfers, int effortCost) {}
    // Parse and validate preferences
    private static Preferences parsePreferences(Map<String, String> parameters) {
        // Extract maximum transfers and effort cost
        // Validate user preferences
        // Non-numeric Inputs validation
        int maxTransfers;
        int effortCost;
        try {
            maxTransfers = Integer.parseInt(parameters.getOrDefault("maxTransfers", "3"));
            effortCost = Integer.parseInt(parameters.getOrDefault("effortCost", "3"));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
            "Maximum transfers and effort cost must be whole numbers.", e
            );
        }
        // Range validation
        if (maxTransfers < 1 || maxTransfers > 10) {
            throw new IllegalArgumentException(
            "Maximum transfers must be between 1 and 10."
            );
        }
        if (effortCost < 0 || effortCost > 1000) {
             throw new IllegalArgumentException(
            "Effort cost must be between 0 and 1000."
            );
        }
        return new Preferences(maxTransfers, effortCost);
    }

    // Reads a resource and sends its contents to the browser
    // HttpExchange => Represents an HTTP request and response
    // InputStream => Reads our resource files
    // OutputStream => Sends content to the browser
    private static void serveFile(HttpExchange exchange, String resourcePath, String contentType) throws IOException {
        try (InputStream input = FeeWiseServer.class.getResourceAsStream(resourcePath)) {
            if (input == null) {
                exchange.sendResponseHeaders(404, -1); // 404 - Resource unavailable
                exchange.close();
                return;
            }

            byte[] content = input.readAllBytes();

            exchange.getResponseHeaders().set("Content-Type", contentType + "; charset=UTF-8");
            exchange.sendResponseHeaders(200, content.length); // 200 - 	Successful HTTP response

            try (OutputStream output = exchange.getResponseBody()) {
                output.write(content);
            }
        }
    }

    // Extracts URL parameters
    private static Map<String, String> parseQuery(String query) {
        Map<String, String> parameters = new HashMap<>();

        if (query == null || query.isBlank()) {
            return parameters;
        }

        for (String pair : query.split("&")) {
            String[] parts = pair.split("=", 2);

            if (parts.length == 2) {
                String key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
                String value = URLDecoder.decode(parts[1], StandardCharsets.UTF_8);

                parameters.put(key, value);
            }
        }

        return parameters;
    }

    // Serializes and transmit results
    private static void sendJson(HttpExchange exchange, int statusCode, Object data) throws IOException {
        String json = gson.toJson(data);
        byte[] response = json.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, response.length);

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(response);
        }
    }

    // Coordinates monthly analysis and HTTP responses
    private static void handleAnalysis(HttpExchange exchange, FeeCalculator calculator) throws IOException {
        Map<String, String> parameters = parseQuery(exchange.getRequestURI().getRawQuery());
        String profile = parameters.getOrDefault("profile", "student");

        // Extract maximum transfers and effort cost
        // Validate user preferences
        // Non-numeric Inputs validation & Range validation
        Preferences preferences;
        try {
            preferences = parsePreferences(parameters);
        } catch (IllegalArgumentException e) {
            sendJson(exchange, 400, Map.of("error", e.getMessage()));
            return;
        }
        int maxTransfers = preferences.maxTransfers();
        int effortCost = preferences.effortCost();
        // Select a supported CSV profile
        String filename = switch (profile) {
            case "student" -> "student.csv";
            case "business" -> "business.csv";
            case "professional" -> "professional.csv";
            default -> null;
        };
        if (filename == null) {
            sendJson(exchange, 400, Map.of("error", "Unsupported transaction profile."));
            return;
        }
        // Load transactions, Instantiate MonthlyAnalyzer & Generate monthly reports
        // Validating incase one of our CSV files is missing or malformed (server-side problem)
        Map<YearMonth, MonthlyReport> reports;
        try {
            TransactionLoader transactionLoader = new TransactionLoader();
            List<Transaction> transactions = transactionLoader.load(filename);
            MonthlyAnalyzer analyzer = new MonthlyAnalyzer(calculator, maxTransfers, effortCost);
            reports = analyzer.analyze(transactions);
        } catch (IOException | IllegalArgumentException | java.time.DateTimeException e) {
            e.printStackTrace();
            sendJson(exchange, 500, Map.of(
                "error", "Unable to process transaction data."
            ));
            return;
        }       
        // Send JSON response
        List<Map<String, Object>> response = new ArrayList<>();

        for (MonthlyReport report : reports.values()) {
            Map<String, Object> month = new HashMap<>();

            month.put("month", report.month().toString());
            month.put("transactionCount", report.transactionCount());
            month.put("totalTransactionValue", report.totalTransactionValue());
            month.put("originalFees", report.originalFees());
            month.put("optimizedFees", report.optimizedFees());
            month.put("totalEffortCost", report.totalEffortCost());
            month.put("monetarySavings", report.monetarySavings());
            month.put("netBenefit", report.netBenefit());
            month.put("projectedAnnualSavings", report.projectedAnnualSavings());

            response.add(month);
        }
        sendJson(exchange, 200, response);
    }

    // Coordinates individual optimization and HTTP responses
    private static void handleOptimization(HttpExchange exchange, FeeCalculator calculator) throws IOException {
        // Extracting query parameters
        Map<String, String> parameters = parseQuery(exchange.getRequestURI().getRawQuery());
        
        // Extract maximum transfers and effort cost
        // Validate user preferences
        // Non-numeric Inputs validation & Range validation
        Preferences preferences;
        try {
            preferences = parsePreferences(parameters);
        } catch (IllegalArgumentException e) {
            sendJson(exchange, 400, Map.of("error", e.getMessage()));
            return;
        }
        int maxTransfers = preferences.maxTransfers();
        int effortCost = preferences.effortCost();
        
        // Extract and validate amount
        int amount;
        try {
            amount = Integer.parseInt(parameters.get("amount"));
        } catch (NumberFormatException e) {
            sendJson(exchange, 400, Map.of(
            "error", "Amount is required and must be a whole number."
            ));
            return;
        }
        // Range validation
        if (amount < 1 || amount > 250000) {
            sendJson(exchange, 400, Map.of(
                "error", "Amount must be between 1 and 250000."
            ));
            return;
        }
        
        // Calculating the original SEND_MONEY fee
        // Validating in case the tariff table doesn't support the requested amount
        int originalSendMoneyFee;
        try {
            originalSendMoneyFee =
                calculator.calculateFee(TransactionType.SEND_MONEY, amount);
        } catch (IllegalArgumentException e) {
            sendJson(exchange, 400, Map.of(
                "error", "Amount unsupported by the current tariff."
            ));
            return;
        }
        // Instantiating PaymentOptimizer
        PaymentOptimizer optimizer = new PaymentOptimizer(calculator, amount, maxTransfers, effortCost);
        // Calculating minimum cost and reconstructing the plan
        int optimizedCost = optimizer.calculateMinimumCost(amount);
        List<Integer> transactions = optimizer.reconstructPlan(amount);
        // Calculate savings and effort costs
        int additionalTransfers = Math.max(0, transactions.size() - 1);
        int totalEffortCost = effortCost * additionalTransfers;

        int optimizedFees = optimizedCost - totalEffortCost;
        int monetarySavings = originalSendMoneyFee - optimizedFees;
        int netBenefit = originalSendMoneyFee - optimizedCost;
        // Returning JSON
        Map<String, Object> response = new HashMap<>();

        response.put("amount", amount);
        response.put("originalFee", originalSendMoneyFee);
        response.put("transfers", transactions);
        response.put("numberOfTransfers", transactions.size());
        response.put("optimizedFees", optimizedFees);
        response.put("totalEffortCost", totalEffortCost);
        response.put("combinedCost", optimizedCost);
        response.put("monetarySavings", monetarySavings);
        response.put("netBenefit", netBenefit);

        sendJson(exchange, 200, response);
    }
}
