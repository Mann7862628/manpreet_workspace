package com.example.fraud.scoring.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.example.fraud.scoring.client.McpClientFactory;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;

@Configuration
public class AppConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    /**
     * MCP client for model-service over streamable HTTP, with tight timeouts: a slow model must not
     * slow down payments (CLAUDE.md latency target).
     */
    @Bean
    McpClientFactory modelServiceMcpClientFactory(ScoringProperties properties) {
        var cfg = properties.modelService();
        return () -> {
            var transport = HttpClientStreamableHttpTransport.builder(cfg.url())
                    .endpoint(cfg.mcpEndpoint())
                    .connectTimeout(cfg.connectTimeout())
                    .build();
            McpSyncClient client = McpClient.sync(transport)
                    .clientInfo(new McpSchema.Implementation("scoring-service", "1.0.0"))
                    .requestTimeout(cfg.requestTimeout())
                    .initializationTimeout(cfg.initTimeout())
                    .build();
            try {
                client.initialize();
            } catch (RuntimeException ex) {
                client.close();
                throw ex;
            }
            return client;
        };
    }
}
