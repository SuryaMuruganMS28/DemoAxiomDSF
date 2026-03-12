package com.example.studentapi.business.service;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.File;

@Configuration
public class StartupCleaner {

    @Bean
    ApplicationRunner cleaner() {
        return args -> {

            System.out.println("------ SYSTEM RESET ------");

            // Delete and recreate workspaces folder (blank)
            deleteFolder(new File("workspaces"));
            new File("workspaces").mkdirs();

            // DB is already blank via ddl-auto: create-drop
            // Just ensure data directory exists for SQLite
            new File("data").mkdirs();

            System.out.println("Old workspaces removed. DB reset via create-drop.");
        };
    }

    private void deleteFolder(File folder) {

        if (!folder.exists()) return;

        File[] files = folder.listFiles();

        if (files != null) {
            for (File file : files) {

                if (file.isDirectory()) {
                    deleteFolder(file);
                } else {
                    file.delete();
                }
            }
        }

        folder.delete();
    }
}
