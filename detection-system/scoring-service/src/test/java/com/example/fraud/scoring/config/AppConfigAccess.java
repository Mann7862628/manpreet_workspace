package com.example.fraud.scoring.config;

import com.example.fraud.scoring.client.McpClientFactory;

/** Test helper: exposes the production MCP client factory bean method to tests in other packages. */
public class AppConfigAccess {

    public McpClientFactory factory(ScoringProperties properties) {
        return new AppConfig().modelServiceMcpClientFactory(properties);
    }
}
