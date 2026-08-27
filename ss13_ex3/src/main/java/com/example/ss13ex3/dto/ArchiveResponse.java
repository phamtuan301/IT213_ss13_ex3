package com.example.ss13ex3.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response DTO for archiveOldLogsTool
 * Contains results of log archiving operation
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ArchiveResponse {
    
    /**
     * Full path to the created archive file
     */
    private String archiveFilePath;
    
    /**
     * Number of log files archived
     */
    private int filesArchivedCount;
    
    /**
     * Total disk space freed in bytes
     */
    private long freedSpaceBytes;
    
    /**
     * Status of the operation (SUCCESS, PARTIAL, FAILED)
     */
    private String status;
    
    /**
     * Detailed message about the operation result
     */
    private String message;
}
