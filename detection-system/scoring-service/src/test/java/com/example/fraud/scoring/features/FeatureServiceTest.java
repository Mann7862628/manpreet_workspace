package com.example.fraud.scoring.features;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.example.fraud.common.event.Channel;
import com.example.fraud.scoring.TestData;
import com.example.fraud.scoring.domain.TransactionInput;
import com.example.fraud.scoring.repository.Account;
import com.example.fraud.scoring.repository.AccountRepository;

class FeatureServiceTest {

    private final VelocityStore store = mock(VelocityStore.class);
    private final AccountRepository accounts = mock(AccountRepository.class);
    private final FeatureService service = new FeatureService(store, accounts, TestData.properties());

    @Test
    void shouldBuildFeaturesFromPriorWindowsDeviceAndAccount() {
        when(store.recordAndGetPrior(eq("acct-1"), eq("1h"), any(), any()))
                .thenReturn(new VelocityStore.WindowStats(2, new BigDecimal("40.00")));
        when(store.recordAndGetPrior(eq("acct-1"), eq("24h"), any(), any()))
                .thenReturn(new VelocityStore.WindowStats(7, new BigDecimal("310.50")));
        when(store.rememberDevice("acct-1", "dev-1", Duration.ofDays(90))).thenReturn(true);
        when(accounts.findById("acct-1")).thenReturn(Optional.of(
                new Account("acct-1", Instant.parse("2026-11-28T10:00:00Z"), "GB", "STANDARD")));

        var f = service.computeAndRecord(TestData.transaction("ext-1", "25.00"));

        assertThat(f.txnCount1h()).isEqualTo(2);
        assertThat(f.txnCount24h()).isEqualTo(7);
        assertThat(f.amountSum24h()).isEqualByComparingTo("310.50");
        assertThat(f.newDevice()).isTrue();
        assertThat(f.foreignCountry()).isTrue();
        assertThat(f.accountAgeDays()).isEqualTo(3);
    }

    @Test
    void shouldLeaveAccountFeaturesNullForUnknownAccountAndSkipMissingDevice() {
        when(store.recordAndGetPrior(anyString(), anyString(), any(), any()))
                .thenReturn(VelocityStore.WindowStats.EMPTY);
        when(accounts.findById("acct-1")).thenReturn(Optional.empty());
        var txn = new TransactionInput(UUID.randomUUID(), "ext-2", "acct-1", null, BigDecimal.TEN, "USD",
                Channel.POS, null, null, "US", Instant.parse("2026-12-01T10:00:00Z"));

        var f = service.computeAndRecord(txn);

        assertThat(f.newDevice()).isFalse();
        assertThat(f.foreignCountry()).isNull();
        assertThat(f.accountAgeDays()).isNull();
        verify(store, never()).rememberDevice(anyString(), anyString(), any());
    }

    @Test
    void shouldLabelWindowsForRedisKeys() {
        assertThat(FeatureService.label(Duration.ofHours(1))).isEqualTo("1h");
        assertThat(FeatureService.label(Duration.ofHours(24))).isEqualTo("24h");
        assertThat(FeatureService.label(Duration.ofMinutes(90))).isEqualTo("90m");
    }
}
