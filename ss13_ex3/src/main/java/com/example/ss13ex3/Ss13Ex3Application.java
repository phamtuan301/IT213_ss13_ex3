package com.example.ss13ex3;

import com.example.ss13ex3.dto.ArchiveRequest;
import com.example.ss13ex3.dto.ArchiveResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Main Spring Boot Application
 * Demonstrates Custom Tool and MCP Server integration
 */
@Slf4j
@SpringBootApplication
public class Ss13Ex3Application {

    private static final String TEST_LOG_DIR = "C:/data/logistics/logs";
    private static final String ARCHIVE_DIR = "C:/data/logistics/archives";

    public static void main(String[] args) {
        SpringApplication.run(Ss13Ex3Application.class, args);
    }

    /**
     * CommandLineRunner to test the custom archive tool on startup
     * Creates sample log files, archives them, and logs the results
     */
    @Bean
    public CommandLineRunner testArchiveTool(
            java.util.function.Function<ArchiveRequest, ArchiveResponse> archiveOldLogsTool) {
        return args -> {
            log.info("========================================");
            log.info("Starting Custom Archive Tool Test");
            log.info("========================================");

            try {
                // Create test directories
                Path logDirPath = Paths.get(TEST_LOG_DIR);
                Path archiveDirPath = Paths.get(ARCHIVE_DIR);

                if (!Files.exists(logDirPath)) {
                    Files.createDirectories(logDirPath);
                    log.info("Created test log directory: {}", TEST_LOG_DIR);
                }

                if (!Files.exists(archiveDirPath)) {
                    Files.createDirectories(archiveDirPath);
                    log.info("Created archive directory: {}", ARCHIVE_DIR);
                }

                // Create sample log files
                createSampleLogFiles(logDirPath, 5);
                log.info("Created 5 sample log files for testing");

                // Test the archive tool
                ArchiveRequest request = new ArchiveRequest();
                request.setLogDirectoryPath(TEST_LOG_DIR);
                request.setArchiveZipName("old_logs_archive_" + System.currentTimeMillis());

                log.info("Invoking archiveOldLogsTool with request: {}", request);
                ArchiveResponse response = archiveOldLogsTool.apply(request);

                log.info("Archive Tool Response:");
                log.info("  Status: {}", response.getStatus());
                log.info("  Archive Path: {}", response.getArchiveFilePath());
                log.info("  Files Archived: {}", response.getFilesArchivedCount());
                log.info("  Space Freed: {} bytes ({:.2f} MB)", 
                        response.getFreedSpaceBytes(),
                        response.getFreedSpaceBytes() / (1024.0 * 1024.0));
                log.info("  Message: {}", response.getMessage());

                // Verify the archive was created
                if (response.getStatus().equals("SUCCESS")) {
                    Path archivePath = Paths.get(response.getArchiveFilePath());
                    if (Files.exists(archivePath)) {
                        long archiveSize = Files.size(archivePath);
                        log.info("Archive file verified. Size: {} bytes", archiveSize);
                    } else {
                        log.warn("Archive file not found at expected path");
                    }
                }

                log.info("========================================");
                log.info("Custom Archive Tool Test Completed");
                log.info("========================================");

            } catch (Exception e) {
                log.error("Error during archive tool test", e);
            }
        };
    }

    /**
     * Creates sample log files for testing
     */
    private void createSampleLogFiles(Path logDir, int count) throws IOException {
        for (int i = 1; i <= count; i++) {
            String fileName = "application_" + i + ".log";
            Path logFile = logDir.resolve(fileName);
            
            try (FileWriter writer = new FileWriter(logFile.toFile())) {
                writer.write("Sample log file " + i + "\n");
                writer.write("Timestamp: " + java.time.LocalDateTime.now() + "\n");
                writer.write("Log Level: INFO\n");
                writer.write("Message: This is a sample log entry for testing the archive tool\n");
                writer.write("".repeat(100)); // Add some content to make the file larger
                writer.write("End of log file " + i + "\n");
            }
            
            log.debug("Created sample log file: {}", fileName);
        }
    }
}
