package com.example.ss13ex3.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for archiveOldLogsTool
 * Contains parameters for log archiving operation
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ArchiveRequest {
    
    /**
     * Path to the directory containing log files to be archived
     */
    private String logDirectoryPath;
    
    /**
     * Name of the output ZIP archive file
     */
    private String archiveZipName;
}
