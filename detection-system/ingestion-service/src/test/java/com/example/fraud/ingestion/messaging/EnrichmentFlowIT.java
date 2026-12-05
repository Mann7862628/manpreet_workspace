package com.example.fraud.ingestion.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

import com.example.fraud.common.event.Channel;
import com.example.fraud.common.event.TransactionEvent;
import com.example.fraud.common.event.Topics;

/** Needs Docker; runs with `mvnw verify`. */
@SpringBootTest
@Testcontainers
class EnrichmentFlowIT {

    @Container
    @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:4.1.0")
            .withStartupTimeout(Duration.ofMinutes(3)); // first start after an image pull can be slow

    @TestConfiguration
    static class TopicConfig {
        @Bean
        NewTopic raw() {
            return TopicBuilder.name(Topics.TRANSACTIONS_RAW).partitions(1).build();
        }

        @Bean
        NewTopic enriched() {
            return TopicBuilder.name(Topics.TRANSACTIONS_ENRICHED).partitions(1).build();
        }
    }

    @Autowired private KafkaTemplate<String, TransactionEvent> kafkaTemplate;

    @Test
    void shouldPublishEnrichedEventWithMaskedIp() {
        UUID id = UUID.randomUUID();
        kafkaTemplate.send(Topics.TRANSACTIONS_RAW, "acct-9", new TransactionEvent(1, id, "ext-9", "acct-9", null,
                new BigDecimal("99.9900"), "gbp", Channel.MOBILE, "dev-9", "192.0.2.10", "gb",
                Instant.parse("2026-12-01T10:00:00Z"), null));

        var deserializer = new JacksonJsonDeserializer<>(TransactionEvent.class).trustedPackages("*");
        try (var consumer = new KafkaConsumer<>(Map.<String, Object>of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "it-" + id,
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest"), new StringDeserializer(), deserializer)) {
            consumer.subscribe(List.of(Topics.TRANSACTIONS_ENRICHED));
            TransactionEvent found = null;
            Instant deadline = Instant.now().plusSeconds(30);
            while (found == null && Instant.now().isBefore(deadline)) {
                for (var rec : consumer.poll(Duration.ofMillis(500))) {
                    if (rec.value().transactionId().equals(id)) {
                        found = rec.value();
                    }
                }
            }
            assertThat(found).isNotNull();
            assertThat(found.ipAddress()).isEqualTo("192.0.2.0");
            assertThat(found.currency()).isEqualTo("GBP");
            assertThat(found.receivedAt()).isNotNull();
        }
    }
}
