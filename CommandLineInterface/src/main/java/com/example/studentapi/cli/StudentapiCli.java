package com.example.studentapi.cli;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.IOException;

/**
 * Main entry point for the Student API Command Line Interface.
 * Provides an interactive REPL that sends HTTP requests to the backend REST API.
 */
public class StudentapiCli {

    private static final String BANNER =
            "\n" +
            "╔══════════════════════════════════════════════════════╗\n" +
            "║           STUDENT API - Command Line Interface       ║\n" +
            "╠══════════════════════════════════════════════════════╣\n" +
            "║  Type 'help' to see all available commands           ║\n" +
            "║  Type 'exit' to quit                                 ║\n" +
            "╚══════════════════════════════════════════════════════╝\n";

    private final CommandRouter router;

    public StudentapiCli(String baseUrl) {
        ApiClient apiClient = new ApiClient(baseUrl);
        this.router = new CommandRouter(apiClient);
    }

    public void run() {
        System.out.println(BANNER);

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(System.in))) {
            String line;
            while (true) {
                System.out.print("\nstudentapi> ");
                System.out.flush();
                line = reader.readLine();

                if (line == null) {
                    break;
                }

                line = line.trim();

                if (line.isEmpty()) {
                    continue;
                }

                if (line.equalsIgnoreCase("exit") || line.equalsIgnoreCase("quit")) {
                    System.out.println("Goodbye!");
                    break;
                }

                router.execute(line);
            }
        } catch (IOException e) {
            System.err.println("Error reading input: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        String baseUrl = "http://localhost:8080";

        // Allow override via command-line argument
        if (args.length > 0) {
            baseUrl = args[0];
        }

        // Allow override via environment variable
        String envUrl = System.getenv("STUDENTAPI_URL");
        if (envUrl != null && !envUrl.isBlank()) {
            baseUrl = envUrl;
        }

        new StudentapiCli(baseUrl).run();
    }
}
