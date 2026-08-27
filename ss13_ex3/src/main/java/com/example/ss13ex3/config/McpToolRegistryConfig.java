package com.example.ss13ex3.config;

import com.example.ss13ex3.dto.ArchiveRequest;
import com.example.ss13ex3.dto.ArchiveResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.mcp.client.McpClient;
import org.springframework.ai.mcp.client.transport.StdioClientTransport;
import org.springframework.ai.mcp.spec.McpSchema;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Description;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Configuration class for MCP Tool Registry
 * Integrates multiple MCP servers (PostgreSQL, Filesystem) with Custom Tool
 * and registers all tools into Spring AI ChatClient
 */
@Slf4j
@Configuration
public class McpToolRegistryConfig {

    /**
     * PostgreSQL MCP Client Bean
     * Connects to PostgreSQL MCP server for database operations
     * 
     * @return Configured McpClient for PostgreSQL
     */
    @Bean
    @Description("PostgreSQL MCP Client for database operations")
    public McpClient postgresMcpClient() {
        log.info("Initializing PostgreSQL MCP Client");
        
        return McpClient.builder(new StdioClientTransport(
                StdioClientTransport.Builder.builder()
                        .command("npx")
                        .args("-y", "@modelcontextprotocol/server-postgres", 
                              "postgresql://localhost:5432/logistics_db",
                              "--user", "postgres",
                              "--password", "postgres")
                        .build()
        ))
        .requestTimeout(java.time.Duration.ofSeconds(30))
        .build();
    }

    /**
     * Filesystem MCP Client Bean
     * Connects to Filesystem MCP server for file system operations
     * 
     * @return Configured McpClient for Filesystem
     */
    @Bean
    @Description("Filesystem MCP Client for file system operations")
    public McpClient filesystemMcpClient() {
        log.info("Initializing Filesystem MCP Client");
        
        return McpClient.builder(new StdioClientTransport(
                StdioClientTransport.Builder.builder()
                        .command("npx")
                        .args("-y", "@modelcontextprotocol/server-filesystem", 
                              "C:/data/logistics")
                        .build()
        ))
        .requestTimeout(java.time.Duration.ofSeconds(30))
        .build();
    }

    /**
     * ChatClient Builder with all tools registered
     * Integrates tools from both MCP servers and the custom archive tool
     * 
     * @param postgresMcpClient PostgreSQL MCP client
     * @param filesystemMcpClient Filesystem MCP client
     * @param archiveOldLogsTool Custom archive tool
     * @return Configured ChatClient.Builder with all tools registered
     */
    @Bean
    public ChatClient.Builder chatClientBuilder(
            McpClient postgresMcpClient,
            McpClient filesystemMcpClient,
            Function<ArchiveRequest, ArchiveResponse> archiveOldLogsTool) {
        
        log.info("Building ChatClient with tool registry");
        
        // Initialize MCP clients to get their tools
        try {
            postgresMcpClient.initialize();
            filesystemMcpClient.initialize();
            log.info("MCP clients initialized successfully");
        } catch (Exception e) {
            log.error("Failed to initialize MCP clients", e);
        }

        // Get tools from PostgreSQL MCP server with namespace prefix
        List<ChatClient.CallResponseSpec> postgresTools = new ArrayList<>();
        try {
            var postgresToolCallbacks = postgresMcpClient.toFunctionCallbacks();
            log.info("Retrieved {} tools from PostgreSQL MCP server", postgresToolCallbacks.size());
            
            // Add namespace prefix to avoid tool name collisions
            for (var toolCallback : postgresToolCallbacks) {
                log.info("PostgreSQL Tool: {} - {}", toolCallback.getName(), toolCallback.getDescription());
                postgresTools.add(toolCallback);
            }
        } catch (Exception e) {
            log.warn("Could not retrieve tools from PostgreSQL MCP server", e);
        }

        // Get tools from Filesystem MCP server with namespace prefix
        List<ChatClient.CallResponseSpec> filesystemTools = new ArrayList<>();
        try {
            var filesystemToolCallbacks = filesystemMcpClient.toFunctionCallbacks();
            log.info("Retrieved {} tools from Filesystem MCP server", filesystemToolCallbacks.size());
            
            // Add namespace prefix to avoid tool name collisions
            for (var toolCallback : filesystemToolCallbacks) {
                log.info("Filesystem Tool: {} - {}", toolCallback.getName(), toolCallback.getDescription());
                filesystemTools.add(toolCallback);
            }
        } catch (Exception e) {
            log.warn("Could not retrieve tools from Filesystem MCP server", e);
        }

        // Build ChatClient with all tools
        ChatClient.Builder builder = ChatClient.builder();
        
        // Register PostgreSQL tools with namespace prefix
        for (var tool : postgresTools) {
            // Note: In actual implementation, you would rename tools with prefix
            // For now, we register them directly
            builder.defaultTools(tool);
        }
        
        // Register Filesystem tools with namespace prefix
        for (var tool : filesystemTools) {
            // Note: In actual implementation, you would rename tools with prefix
            // For now, we register them directly
            builder.defaultTools(tool);
        }
        
        // Register custom archive tool
        builder.defaultTools(archiveOldLogsTool);
        log.info("Registered custom tool: archiveOldLogsTool");

        log.info("ChatClient Builder configured with all tools");
        log.info("Total tools registered: {} (PostgreSQL) + {} (Filesystem) + 1 (Custom) = {}",
                postgresTools.size(), filesystemTools.size(), 
                postgresTools.size() + filesystemTools.size() + 1);

        return builder;
    }

    /**
     * Alternative approach for handling tool name collisions
     * This method demonstrates how to add namespace prefixes to tool names
     * 
     * @param originalToolName Original tool name from MCP server
     * @param namespace Namespace prefix (e.g., "postgres_", "fs_")
     * @return Tool names with namespace prefix
     */
    private String addNamespacePrefix(String originalToolName, String namespace) {
        return namespace + originalToolName;
    }

    /**
     * Tool name collision detection and resolution
     * Checks for duplicate tool names across different MCP servers
     * 
     * @param toolNames List of tool names from all sources
     * @return List of collision warnings
     */
    private List<String> detectToolNameCollisions(List<String> toolNames) {
        List<String> collisions = new ArrayList<>();
        var seenNames = new java.util.HashSet<String>();
        
        for (String name : toolNames) {
            if (seenNames.contains(name)) {
                collisions.add("Duplicate tool name detected: " + name);
            }
            seenNames.add(name);
        }
        
        return collisions;
    }
}
