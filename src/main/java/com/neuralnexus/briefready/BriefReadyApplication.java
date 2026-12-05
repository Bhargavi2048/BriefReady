package com.neuralnexus.briefready;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@SpringBootApplication
@ConfigurationPropertiesScan
public class BriefReadyApplication {

    public static void main(String[] args) {
        loadDotEnvIfPresent();
        SpringApplication.run(BriefReadyApplication.class, args);
    }

    private static void loadDotEnvIfPresent() {
        List<Path> candidates = List.of(
                Path.of(".env"),
                Path.of("briefready", ".env")
        );
        for (Path path : candidates) {
            if (!Files.isRegularFile(path)) {
                continue;
            }
            try {
                for (String rawLine : Files.readAllLines(path)) {
                    String line = rawLine.trim();
                    if (line.isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    int eq = line.indexOf('=');
                    if (eq <= 0) {
                        continue;
                    }
                    String key = line.substring(0, eq).trim();
                    String val = line.substring(eq + 1).trim();
                    if ((val.startsWith("\"") && val.endsWith("\"")) || (val.startsWith("'") && val.endsWith("'"))) {
                        val = val.substring(1, val.length() - 1);
                    }
                    if (!val.isEmpty() && System.getenv(key) == null && System.getProperty(key) == null) {
                        System.setProperty(key, val);
                    }
                }
                break;
            } catch (IOException ignored) {
                // Ignore unreadable .env and fall back to environment variables
            }
        }
    }
}
