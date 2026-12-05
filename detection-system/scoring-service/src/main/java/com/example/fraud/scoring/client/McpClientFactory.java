package com.example.fraud.scoring.client;

import io.modelcontextprotocol.client.McpSyncClient;

/** Creates an initialised MCP client for model-service. A seam so tests can supply a mock client. */
@FunctionalInterface
public interface McpClientFactory {

    /** Connects and completes the MCP initialize handshake; throws if model-service is unreachable. */
    McpSyncClient create();
}
