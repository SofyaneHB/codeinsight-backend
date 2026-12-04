package com.codeinsight.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthServiceTest {
    private final AuthService authService = new AuthService();

    @Test
    void rejectsBlankName() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> authService.inscrire(" ", "dev@example.com", "password123"));

        assertEquals("Le nom est obligatoire.", error.getMessage());
    }

    @Test
    void rejectsInvalidEmail() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> authService.inscrire("Developer", "not-an-email", "password123"));

        assertEquals("Saisissez une adresse e-mail valide.", error.getMessage());
    }

    @Test
    void enforcesBcryptCompatiblePasswordLength() {
        IllegalArgumentException shortPassword = assertThrows(IllegalArgumentException.class,
                () -> authService.inscrire("Developer", "dev@example.com", "short"));
        IllegalArgumentException longPassword = assertThrows(IllegalArgumentException.class,
                () -> authService.inscrire("Developer", "dev@example.com", "p".repeat(73)));

        assertEquals("Le mot de passe doit contenir entre 8 et 72 caracteres.", shortPassword.getMessage());
        assertEquals(shortPassword.getMessage(), longPassword.getMessage());
    }
}
