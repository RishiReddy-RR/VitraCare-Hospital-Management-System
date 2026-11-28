package com.hospital.hms.util;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.SQLException;
import org.junit.jupiter.api.Test;

class DatabaseConnectionTest {
    @Test
    void reportsConnectionFailureWhenTheConfiguredMySqlPortIsUnavailable() {
        assertThrows(SQLException.class, () -> DatabaseConnection.getConnection(
                "jdbc:mysql://127.0.0.1:1/hospital_management?connectTimeout=1000",
                "test_user",
                "",
                "VERIFY_IDENTITY"));
    }
}
