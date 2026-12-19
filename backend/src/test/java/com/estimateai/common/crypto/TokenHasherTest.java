package com.estimateai.common.crypto;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TokenHasherTest {

    private final TokenHasher hasher = new TokenHasher();

    @Test
    void hashesAreDeterministicAndNotPlaintext() {
        String token = hasher.randomToken();
        assertThat(token).hasSize(64);
        assertThat(hasher.sha256(token)).isEqualTo(hasher.sha256(token));
        assertThat(hasher.sha256(token)).isNotEqualTo(token);
        assertThat(hasher.sha256(token)).hasSize(64);
    }
}
