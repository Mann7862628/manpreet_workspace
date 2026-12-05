package com.example.fraud.scoring.client;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.example.fraud.scoring.domain.Features;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;

/**
 * Calls the {@code score_transaction} MCP tool on model-service
 * (contracts/mcp/model-service.tools.v1.json). One initialised MCP client is kept and reused;
 * after any failure it is dropped and re-created on the next call. Any failure, timeout or
 * MODEL_UNAVAILABLE tool error returns empty so the caller falls back to rules-only; it never throws.
 */
@Component
public class ModelClient implements DisposableBean {

    static final String SCORE_TOOL = "score_transaction";

    private static final Logger log = LoggerFactory.getLogger(ModelClient.class);

    private final McpClientFactory clientFactory;
    private McpSyncClient client; // guarded by this

    public ModelClient(McpClientFactory clientFactory) {
        this.clientFactory = clientFactory;
    }

    /** Connect at startup so the first payment doesn't pay for the MCP handshake. */
    @EventListener(ApplicationReadyEvent.class)
    public void warmUp() {
        try {
            currentClient();
            log.info("Connected to model-service over MCP");
        } catch (RuntimeException ex) {
            log.warn("model-service not reachable at startup, will retry on first score: {}", ex.getMessage());
        }
    }

    public Optional<ModelScore> score(UUID transactionId, Features features) {
        McpSyncClient mcp;
        try {
            mcp = currentClient();
        } catch (RuntimeException ex) {
            log.warn("model-service unavailable for transaction {}: {}", transactionId, ex.getMessage());
            return Optional.empty();
        }
        try {
            var result = mcp.callTool(new McpSchema.CallToolRequest(SCORE_TOOL, arguments(transactionId, features)));
            if (Boolean.TRUE.equals(result.isError())) {
                log.warn("model-service tool error for transaction {}: {}", transactionId, errorText(result));
                return Optional.empty();
            }
            return parse(transactionId, result.structuredContent());
        } catch (RuntimeException ex) {
            log.warn("model-service call failed for transaction {}: {}", transactionId, ex.getMessage());
            discard(mcp);
            return Optional.empty();
        }
    }

    /** Tool arguments in the shared feature contract: snake_case, money as decimal strings. */
    static Map<String, Object> arguments(UUID transactionId, Features f) {
        Map<String, Object> features = new LinkedHashMap<>();
        features.put("amount", f.amount().toPlainString());
        features.put("txn_count_1h", f.txnCount1h());
        features.put("txn_count_24h", f.txnCount24h());
        features.put("amount_sum_24h", f.amountSum24h().toPlainString());
        features.put("is_new_device", f.newDevice());
        features.put("is_foreign_country", f.foreignCountry());
        features.put("account_age_days", f.accountAgeDays());
        features.put("channel", f.channel().name());
        Map<String, Object> args = new LinkedHashMap<>();
        args.put("transaction_id", transactionId.toString());
        args.put("features", features);
        return args;
    }

    private static Optional<ModelScore> parse(UUID transactionId, Object structured) {
        if (!(structured instanceof Map<?, ?> body)
                || !(body.get("model_score") instanceof Number score)
                || !(body.get("model_version") instanceof String version)) {
            log.warn("model-service returned no usable structured result for transaction {}", transactionId);
            return Optional.empty();
        }
        double value = score.doubleValue();
        if (Double.isNaN(value) || value < 0.0 || value > 1.0) {
            log.warn("model-service returned out-of-range score {} for transaction {}", value, transactionId);
            return Optional.empty();
        }
        return Optional.of(new ModelScore(value, version));
    }

    private static String errorText(McpSchema.CallToolResult result) {
        List<McpSchema.Content> content = result.content();
        return content.stream()
                .filter(McpSchema.TextContent.class::isInstance)
                .map(c -> ((McpSchema.TextContent) c).text())
                .findFirst().orElse("(no message)");
    }

    private synchronized McpSyncClient currentClient() {
        if (client == null) {
            client = clientFactory.create();
        }
        return client;
    }

    private synchronized void discard(McpSyncClient failed) {
        if (client == failed) {
            client = null;
        }
        try {
            failed.close();
        } catch (RuntimeException ignored) {
            // already broken; nothing more to do
        }
    }

    @Override
    public synchronized void destroy() {
        if (client != null) {
            client.closeGracefully();
            client = null;
        }
    }

    public record ModelScore(double score, String version) {
    }
}
