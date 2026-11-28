package com.hospital.hms.dao;

import com.hospital.hms.model.DashboardSnapshot;
import java.sql.SQLException;

public interface DashboardDAO {
    DashboardSnapshot load(int rangeDays) throws SQLException;
}
