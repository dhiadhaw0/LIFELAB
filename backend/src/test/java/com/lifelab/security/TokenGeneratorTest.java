package com.lifelab.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TokenGeneratorTest {

    @Test
    void generatesUrlSafeHighEntropyUniqueTokens() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            String t = TokenGenerator.generate();
            assertThat(t).matches("[A-Za-z0-9_-]{43}"); // 32 bytes, base64url, no padding
            seen.add(t);
        }
        assertThat(seen).hasSize(1000);
    }

    @Test
    void hashIsDeterministicHexSha256AndNotTheToken() {
        String token = "abc";
        assertThat(TokenGenerator.hash(token))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad")
                .isEqualTo(TokenGenerator.hash(token))
                .isNotEqualTo(token);
    }
}
