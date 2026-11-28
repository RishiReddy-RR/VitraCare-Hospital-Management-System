package com.hospital.hms.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.hospital.hms.dao.AdminDAO;
import com.hospital.hms.exception.AuthenticationException;
import com.hospital.hms.model.Admin;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AuthenticationServiceTest {
    @Test
    void authenticatesTheConfiguredDemoAdministratorWhenDemoModeIsEnabled() throws Exception {
        AdminDAO databaseMustNotBeUsed = new AdminDAO() {
            @Override
            public String findPasswordHash(String username) {
                throw new AssertionError("Demo authentication must not connect to MySQL.");
            }
        };
        String demoPassword = UUID.randomUUID().toString();
        AuthenticationService service =
                new AuthenticationService(databaseMustNotBeUsed, true, demoPassword);
        char[] suppliedPassword = demoPassword.toCharArray();
        try {
            Admin admin = service.authenticate("admin", suppliedPassword);

            assertEquals("admin", admin.getUsername());
            assertEquals("System Administrator", admin.getFullName());
        } finally {
            Arrays.fill(suppliedPassword, '\0');
        }
    }

    @Test
    void rejectsIncorrectDemoCredentials() {
        AuthenticationService service = new AuthenticationService(
                new AdminDAO(), true, UUID.randomUUID().toString());

        assertThrows(AuthenticationException.class,
                () -> service.authenticate("admin", "wrong".toCharArray()));
    }

    @Test
    void requiresLocalDemoPasswordConfiguration() {
        AuthenticationService service = new AuthenticationService(new AdminDAO(), true, "");

        AuthenticationException error = assertThrows(AuthenticationException.class,
                () -> service.authenticate("admin", "not-configured".toCharArray()));

        assertTrue(error.getMessage().contains("HMS_DEMO_PASSWORD"));
    }

    @Test
    void explainsHowToUseDemoModeWhenDatabaseAuthenticationFails() {
        AdminDAO unavailableDatabase = new AdminDAO() {
            @Override
            public String findPasswordHash(String username) throws SQLException {
                throw new SQLException("connection refused");
            }
        };
        AuthenticationService service = new AuthenticationService(unavailableDatabase, false);

        AuthenticationException error = assertThrows(AuthenticationException.class,
                () -> service.authenticate("admin", "password".toCharArray()));

        assertTrue(error.getMessage().contains("HMS_DEMO_MODE=true"));
        assertTrue(error.getCause() instanceof SQLException);
    }
}
