package br.edu.ads.easyschedule.config;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SecurityConfigTest {
    @Test
    void requiresBootstrapPasswordsWithinBcryptByteLimit() {
        assertThrows(IllegalStateException.class, () -> SecurityConfig.validarSenhaInicial("ADMIN_PASSWORD", ""));
        assertThrows(IllegalStateException.class, () -> SecurityConfig.validarSenhaInicial("ADMIN_PASSWORD", "short"));
        assertDoesNotThrow(() -> SecurityConfig.validarSenhaInicial("ADMIN_PASSWORD", "123456789012"));
        assertThrows(IllegalStateException.class, () ->
                SecurityConfig.validarSenhaInicial("ADMIN_PASSWORD", "a".repeat(73)));
    }

    @Test
    void countsUtf8BytesRatherThanJavaCharacters() {
        assertThrows(IllegalStateException.class, () -> SecurityConfig.validarSenhaInicial("ADMIN_PASSWORD", "ç".repeat(37)));
    }
}
