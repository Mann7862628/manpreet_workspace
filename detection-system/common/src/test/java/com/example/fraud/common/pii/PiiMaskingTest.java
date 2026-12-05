package com.example.fraud.common.pii;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PiiMaskingTest {

    @Test
    void shouldMaskIpv4ToSlash24() {
        assertThat(PiiMasking.maskIp("203.0.113.42")).isEqualTo("203.0.113.0");
    }

    @Test
    void shouldMaskIpv6ToFirstThreeGroups() {
        assertThat(PiiMasking.maskIp("2001:db8:85a3:0:0:8a2e:370:7334")).isEqualTo("2001:db8:85a3::");
    }

    @Test
    void shouldReturnNullForMissingIp() {
        assertThat(PiiMasking.maskIp(null)).isNull();
        assertThat(PiiMasking.maskIp(" ")).isNull();
    }

    @Test
    void shouldDetectLuhnValidCardNumbers() {
        assertThat(PiiMasking.looksLikePan("4111 1111 1111 1111")).isTrue();
        assertThat(PiiMasking.looksLikePan("device-4111111111111111")).isTrue();
    }

    @Test
    void shouldNotFlagOrdinaryIdentifiers() {
        assertThat(PiiMasking.looksLikePan("ord-12345")).isFalse();
        assertThat(PiiMasking.looksLikePan("1234567890123")).isFalse();
        assertThat(PiiMasking.looksLikePan(null)).isFalse();
    }

    @Test
    void shouldKeepLastFourCharactersOfId() {
        assertThat(PiiMasking.maskId("acct-998877")).isEqualTo("****8877");
        assertThat(PiiMasking.maskId("abc")).isEqualTo("****");
    }
}
