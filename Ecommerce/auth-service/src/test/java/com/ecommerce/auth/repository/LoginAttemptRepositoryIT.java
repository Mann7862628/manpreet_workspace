package com.ecommerce.auth.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import com.ecommerce.auth.entity.LoginAttempt;

/** Runs the real Flyway migrations against MySQL. Needs Docker; runs with `mvn verify`. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class LoginAttemptRepositoryIT {

    @Container
    @ServiceConnection
    static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

    @Autowired private LoginAttemptRepository repository;

    @Test
    void shouldCountOnlyRecentFailuresForEmail() {
        Instant now = Instant.parse("2026-01-01T10:00:00Z");
        repository.save(new LoginAttempt("ann@example.com", "1.1.1.1", false, now.minusSeconds(60)));
        repository.save(new LoginAttempt("ann@example.com", "1.1.1.1", false, now.minusSeconds(3600)));
        repository.save(new LoginAttempt("ann@example.com", "1.1.1.1", true, now.minusSeconds(30)));
        repository.save(new LoginAttempt("bob@example.com", "1.1.1.1", false, now.minusSeconds(30)));

        long count = repository.countByEmailIgnoreCaseAndSuccessFalseAndAttemptedAtAfter(
                "ANN@example.com", now.minusSeconds(900));

        assertThat(count).isEqualTo(1);
    }
}
