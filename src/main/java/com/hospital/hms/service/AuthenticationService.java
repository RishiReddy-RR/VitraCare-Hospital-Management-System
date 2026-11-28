package com.hospital.hms.service;

import com.hospital.hms.config.AppConfig;
import com.hospital.hms.dao.AdminDAO;
import com.hospital.hms.exception.AuthenticationException;
import com.hospital.hms.model.Admin;
import com.hospital.hms.util.PasswordHasher;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Arrays;

public final class AuthenticationService {
    private final AdminDAO adminDAO;
    private final boolean demoMode;
    private final String demoPassword;

    public AuthenticationService(AdminDAO adminDAO) {
        this(adminDAO, AppConfig.demoMode(), AppConfig.getenv("HMS_DEMO_PASSWORD", ""));
    }

    AuthenticationService(AdminDAO adminDAO, boolean demoMode) {
        this(adminDAO, demoMode, AppConfig.getenv("HMS_DEMO_PASSWORD", ""));
    }

    AuthenticationService(AdminDAO adminDAO, boolean demoMode, String demoPassword) {
        this.adminDAO = adminDAO;
        this.demoMode = demoMode;
        this.demoPassword = demoPassword;
    }

    public Admin authenticate(String username, char[] password)
            throws AuthenticationException {
        if (username == null || username.isBlank()) {
            throw new AuthenticationException("Please enter your username.");
        }
        if (password == null || password.length == 0) {
            throw new AuthenticationException("Please enter your password.");
        }

        if (demoMode) {
            if (demoPassword == null || demoPassword.isBlank()) {
                throw new AuthenticationException(
                        "Demo mode requires HMS_DEMO_PASSWORD to be configured locally.");
            }
            char[] expectedPassword = demoPassword.toCharArray();
            try {
                if ("admin".equalsIgnoreCase(username.trim())
                        && Arrays.equals(password, expectedPassword)) {
                    return new Admin(
                            1, "admin", "System Administrator", "Administrator", Instant.now());
                }
                throw new AuthenticationException("Invalid username or password.");
            } finally {
                Arrays.fill(expectedPassword, '\0');
            }
        }

        try {
            String hash = adminDAO.findPasswordHash(username.trim());
            if (hash == null || !PasswordHasher.verify(password, hash)) {
                throw new AuthenticationException("Invalid username or password.");
            }
            Admin admin = adminDAO.findByUsername(username.trim());
            if (admin == null) {
                throw new AuthenticationException("Invalid username or password.");
            }
            return admin;
        } catch (SQLException e) {
            throw new AuthenticationException(
                    "Cannot connect to the database. Verify the MySQL service and HMS environment settings. "
                            + "For non-persistent demo data, restart with HMS_DEMO_MODE=true.",
                    e);
        }
    }
}
