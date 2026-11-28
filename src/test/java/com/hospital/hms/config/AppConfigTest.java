package com.hospital.hms.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AppConfigTest {
    @Test
    void demoModeRequiresAnExplicitTrueSetting() {
        assertFalse(AppConfig.isDemoMode(null));
        assertFalse(AppConfig.isDemoMode("false"));
        assertFalse(AppConfig.isDemoMode("yes"));
        assertTrue(AppConfig.isDemoMode("true"));
        assertTrue(AppConfig.isDemoMode(" TRUE "));
    }
}
