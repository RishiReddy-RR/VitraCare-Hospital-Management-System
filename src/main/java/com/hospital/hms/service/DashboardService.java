package com.hospital.hms.service;

import com.hospital.hms.dao.DashboardDAO;
import com.hospital.hms.model.DashboardSnapshot;
import java.sql.SQLException;

public final class DashboardService {
    private final DashboardDAO dashboardDAO;

    public DashboardService(DashboardDAO dashboardDAO) {
        this.dashboardDAO = dashboardDAO;
    }

    public DashboardSnapshot load(int rangeDays) throws SQLException {
        if (rangeDays != 7 && rangeDays != 30 && rangeDays != 90) {
            throw new IllegalArgumentException("Choose a 7, 30 or 90 day range.");
        }
        return dashboardDAO.load(rangeDays);
    }
}
