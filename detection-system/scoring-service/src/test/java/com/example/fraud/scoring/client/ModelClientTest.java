package com.example.fraud.scoring.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.example.fraud.scoring.TestData;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;

class ModelClientTest {

    private final UUID txnId = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private final McpSyncClient mcp = mock(McpSyncClient.class);
    private final McpClientFactory factory = mock(McpClientFactory.class);
    private ModelClient client;

    @BeforeEach
    void setUp() {
        when(factory.create()).thenReturn(mcp);
        client = new ModelClient(factory);
    }

    private static McpSchema.CallToolResult ok(Object structured) {
        return new McpSchema.CallToolResult(List.of(new McpSchema.TextContent("{}")), false, structured, null);
    }

    private static McpSchema.CallToolResult toolError(String text) {
        return new McpSchema.CallToolResult(List.of(new McpSchema.TextContent(text)), true, null, null);
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldCallScoreToolWithSnakeCaseFeaturesAndReadStructuredResult() {
        when(mcp.callTool(any())).thenReturn(ok(Map.of("transaction_id", txnId.toString(),
                "model_score", 0.73, "model_version", "fraud-model:3")));

        var result = client.score(txnId, TestData.features("1500.00", 6, true));

        assertThat(result).hasValueSatisfying(m -> {
            assertThat(m.score()).isEqualTo(0.73);
            assertThat(m.version()).isEqualTo("fraud-model:3");
        });
        ArgumentCaptor<McpSchema.CallToolRequest> captor = ArgumentCaptor.forClass(McpSchema.CallToolRequest.class);
        verify(mcp).callTool(captor.capture());
        assertThat(captor.getValue().name()).isEqualTo("score_transaction");
        assertThat(captor.getValue().arguments()).containsEntry("transaction_id", txnId.toString());
        var features = (Map<String, Object>) captor.getValue().arguments().get("features");
        assertThat(features).containsEntry("amount", "1500.00")
                .containsEntry("txn_count_1h", 6L)
                .containsEntry("amount_sum_24h", "100.00")
                .containsEntry("is_new_device", true)
                .containsEntry("is_foreign_country", false)
                .containsEntry("account_age_days", 365)
                .containsEntry("channel", "WEB");
    }

    @Test
    void shouldReuseOneMcpClientAcrossCalls() {
        when(mcp.callTool(any())).thenReturn(ok(Map.of("model_score", 0.1, "model_version", "v")));

        client.score(txnId, TestData.features("1", 0, false));
        client.score(txnId, TestData.features("1", 0, false));

        verify(factory, times(1)).create();
    }

    @Test
    void shouldReturnEmptyWhenModelUnavailableToolError() {
        when(mcp.callTool(any())).thenReturn(toolError("MODEL_UNAVAILABLE: no model loaded"));

        assertThat(client.score(txnId, TestData.features("1", 0, false))).isEmpty();
    }

    @Test
    void shouldReturnEmptyOnTimeoutAndReconnectNextTime() {
        when(mcp.callTool(any()))
                .thenThrow(new RuntimeException("Did not observe any item or terminal signal within 100ms"))
                .thenReturn(ok(Map.of("model_score", 0.2, "model_version", "v")));

        assertThat(client.score(txnId, TestData.features("1", 0, false))).isEmpty();
        assertThat(client.score(txnId, TestData.features("1", 0, false))).isPresent();
        verify(mcp).close();
        verify(factory, times(2)).create();
    }

    @Test
    void shouldReturnEmptyWhenModelServiceUnreachable() {
        when(factory.create()).thenThrow(new RuntimeException("Connection refused"));

        assertThat(client.score(txnId, TestData.features("1", 0, false))).isEmpty();
    }

    @Test
    void shouldReturnEmptyForOutOfRangeOrMissingScore() {
        when(mcp.callTool(any()))
                .thenReturn(ok(Map.of("model_score", 1.7, "model_version", "v")))
                .thenReturn(ok(Map.of("model_version", "v")))
                .thenReturn(ok(null));

        assertThat(client.score(txnId, TestData.features("1", 0, false))).isEmpty();
        assertThat(client.score(txnId, TestData.features("1", 0, false))).isEmpty();
        assertThat(client.score(txnId, TestData.features("1", 0, false))).isEmpty();
    }

    @Test
    void shouldNotFailStartupWhenModelServiceIsDown() {
        when(factory.create()).thenThrow(new RuntimeException("Connection refused"));

        client.warmUp();

        assertThat(client.score(txnId, TestData.features("1", 0, false))).isEmpty();
    }
}
