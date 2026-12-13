package com.gamerevents.security;

import io.jsonwebtoken.ExpiredJwtException;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtServiceTest {

    private static final String SECRET = "test-secret-key-for-unit-tests-only-32chars-minimum";

    private Authentication authentication(String name) {
        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn(name);
        return authentication;
    }

    @Test
    void generateAndExtractUsername() {
        JwtService service = new JwtService(SECRET, 60_000);
        String token = service.generateToken(authentication("u@test.com"));
        assertThat(token).isNotBlank();
        assertThat(service.extractUsername(token)).isEqualTo("u@test.com");
        assertThat(service.isTokenValid(token)).isTrue();
    }

    @Test
    void expiredTokenIsInvalid() {
        JwtService service = new JwtService(SECRET, -1_000);
        String token = service.generateToken(authentication("u@test.com"));
        assertThat(service.isTokenValid(token)).isFalse();
        assertThatThrownBy(() -> service.extractUsername(token))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void tokenSignedWithAnotherSecretIsInvalid() {
        JwtService service = new JwtService(SECRET, 60_000);
        JwtService other = new JwtService("another-secret-key-for-unit-tests-32chars-min", 60_000);
        String foreignToken = other.generateToken(authentication("u@test.com"));
        assertThat(service.isTokenValid(foreignToken)).isFalse();
        assertThatThrownBy(() -> service.extractUsername(foreignToken))
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    void malformedAndNullTokensAreInvalid() {
        JwtService service = new JwtService(SECRET, 60_000);
        assertThat(service.isTokenValid("not-a-jwt")).isFalse();
        assertThat(service.isTokenValid("")).isFalse();
        assertThat(service.isTokenValid(null)).isFalse();
        assertThatThrownBy(() -> service.extractUsername("not-a-jwt"))
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    void tokenWithoutSubjectIsInvalid() {
        JwtService service = new JwtService(SECRET, 60_000);
        String token = service.generateToken(authentication(null));
        assertThat(service.extractUsername(token)).isNull();
        assertThat(service.isTokenValid(token)).isFalse();
    }

    @Test
    void tamperedTokenIsInvalid() {
        JwtService service = new JwtService(SECRET, 60_000);
        String token = service.generateToken(authentication("u@test.com"));
        String tampered = token.substring(0, token.length() - 4) + "AAAA";
        if (!tampered.equals(token)) {
            assertThat(service.isTokenValid(tampered)).isFalse();
        }
    }
}
