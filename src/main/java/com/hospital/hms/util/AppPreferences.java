package com.hospital.hms.util;

import java.util.prefs.Preferences;

public final class AppPreferences {
    private static final Preferences PREFERENCES =
            Preferences.userRoot().node("com/hospital/hms/settings");
    private static final String DASHBOARD_RANGE = "dashboardRangeDays";

    private AppPreferences() {}

    public static int dashboardRangeDays() {
        int days = PREFERENCES.getInt(DASHBOARD_RANGE, 30);
        return isSupportedRange(days) ? days : 30;
    }

    public static void setDashboardRangeDays(int days) {
        if (!isSupportedRange(days)) {
            throw new IllegalArgumentException("Dashboard range must be 7, 30 or 90 days.");
        }
        PREFERENCES.putInt(DASHBOARD_RANGE, days);
    }

    private static boolean isSupportedRange(int days) {
        return days == 7 || days == 30 || days == 90;
    }
}
