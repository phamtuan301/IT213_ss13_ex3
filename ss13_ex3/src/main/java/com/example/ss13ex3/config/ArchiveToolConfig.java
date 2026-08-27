package com.example.ss13ex3.config;

import com.example.ss13ex3.dto.ArchiveRequest;
import com.example.ss13ex3.dto.ArchiveResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Description;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import java.util.function.Function;

/**
 * Configuration class for Custom Tool: archiveOldLogsTool
 * Provides functionality to compress old log files into ZIP archives
 */
@Slf4j
@Configuration
public class ArchiveToolConfig {

    private static final String ARCHIVE_BASE_DIR = "C:/data/logistics/archives/";

    /**
     * Custom Tool Bean: archiveOldLogsTool
     * Archives old log files from a specified directory into a ZIP archive
     * 
     * @return Function that processes ArchiveRequest and returns ArchiveResponse
     */
    @Bean
    @Description("Archives old log files from a specified directory into a ZIP archive. " +
            "Accepts logDirectoryPath (path to directory containing .log files) " +
            "and archiveZipName (name of the output ZIP file). " +
            "Returns archiveFilePath, filesArchivedCount, freedSpaceBytes, and status.")
    public Function<ArchiveRequest, ArchiveResponse> archiveOldLogsTool() {
        return request -> {
            log.info("Starting log archiving operation");
            log.info("Log directory: {}", request.getLogDirectoryPath());
            log.info("Archive name: {}", request.getArchiveZipName());

            ArchiveResponse response = new ArchiveResponse();
            
            try {
                // Validate input parameters
                if (request.getLogDirectoryPath() == null || request.getLogDirectoryPath().trim().isEmpty()) {
                    response.setStatus("FAILED");
                    response.setMessage("Log directory path cannot be null or empty");
                    log.error("Validation failed: Log directory path is null or empty");
                    return response;
                }

                if (request.getArchiveZipName() == null || request.getArchiveZipName().trim().isEmpty()) {
                    response.setStatus("FAILED");
                    response.setMessage("Archive ZIP name cannot be null or empty");
                    log.error("Validation failed: Archive ZIP name is null or empty");
                    return response;
                }

                Path logDirPath = Paths.get(request.getLogDirectoryPath());
                
                // Check if log directory exists
                if (!Files.exists(logDirPath) || !Files.isDirectory(logDirPath)) {
                    response.setStatus("FAILED");
                    response.setMessage("Log directory does not exist or is not a directory: " + request.getLogDirectoryPath());
                    log.error("Log directory validation failed: {}", request.getLogDirectoryPath());
                    return response;
                }

                // Create archive directory if it doesn't exist
                Path archiveDirPath = Paths.get(ARCHIVE_BASE_DIR);
                if (!Files.exists(archiveDirPath)) {
                    Files.createDirectories(archiveDirPath);
                    log.info("Created archive directory: {}", ARCHIVE_BASE_DIR);
                }

                // Ensure archive name has .zip extension
                String zipFileName = request.getArchiveZipName();
                if (!zipFileName.toLowerCase().endsWith(".zip")) {
                    zipFileName += ".zip";
                }

                Path zipFilePath = archiveDirPath.resolve(zipFileName);
                response.setArchiveFilePath(zipFilePath.toString());

                // Find all .log files in the directory
                var logFiles = Files.list(logDirPath)
                        .filter(path -> path.toString().toLowerCase().endsWith(".log"))
                        .toList();

                if (logFiles.isEmpty()) {
                    response.setStatus("FAILED");
                    response.setMessage("No .log files found in directory: " + request.getLogDirectoryPath());
                    log.warn("No .log files found in directory: {}", request.getLogDirectoryPath());
                    return response;
                }

                log.info("Found {} log files to archive", logFiles.size());

                // Calculate total size before archiving
                long totalSizeBefore = logFiles.stream()
                        .mapToLong(path -> {
                            try {
                                return Files.size(path);
                            } catch (IOException e) {
                                log.warn("Could not get size for file: {}", path, e);
                                return 0;
                            }
                        })
                        .sum();

                // Create ZIP archive
                try (FileOutputStream fos = new FileOutputStream(zipFilePath.toFile());
                     ZipOutputStream zos = new ZipOutputStream(fos)) {

                    for (Path logFile : logFiles) {
                        ZipEntry zipEntry = new ZipEntry(logFile.getFileName().toString());
                        zos.putNextEntry(zipEntry);
                        
                        try (FileInputStream fis = new FileInputStream(logFile.toFile())) {
                            byte[] buffer = new byte[1024];
                            int len;
                            while ((len = fis.read(buffer)) > 0) {
                                zos.write(buffer, 0, len);
                            }
                        }
                        
                        zos.closeEntry();
                        log.debug("Added file to archive: {}", logFile.getFileName());
                    }

                    log.info("ZIP archive created successfully: {}", zipFilePath);
                }

                // Delete original log files after successful archiving
                int deletedCount = 0;
                for (Path logFile : logFiles) {
                    try {
                        Files.delete(logFile);
                        deletedCount++;
                        log.debug("Deleted original log file: {}", logFile.getFileName());
                    } catch (IOException e) {
                        log.error("Failed to delete log file: {}", logFile, e);
                    }
                }

                // Set response
                response.setFilesArchivedCount(logFiles.size());
                response.setFreedSpaceBytes(totalSizeBefore);
                response.setStatus("SUCCESS");
                response.setMessage(String.format(
                        "Successfully archived %d log files to %s. Freed %d bytes (%.2f MB).",
                        logFiles.size(),
                        zipFilePath,
                        totalSizeBefore,
                        totalSizeBefore / (1024.0 * 1024.0)
                ));

                log.info("Archiving completed successfully. Files archived: {}, Space freed: {} bytes",
                        logFiles.size(), totalSizeBefore);

            } catch (IOException e) {
                response.setStatus("FAILED");
                response.setMessage("IO error during archiving: " + e.getMessage());
                log.error("IO error during log archiving operation", e);
            } catch (Exception e) {
                response.setStatus("FAILED");
                response.setMessage("Unexpected error during archiving: " + e.getMessage());
                log.error("Unexpected error during log archiving operation", e);
            }

            return response;
        };
    }
}
