package com.hospital.hms.ui.settings;

import com.hospital.hms.model.Admin;
import com.hospital.hms.navigation.Module;
import javax.swing.JPanel;

public final class SettingsModule implements Module {
    private final Admin admin;

    public SettingsModule(Admin admin) {
        this.admin = admin;
    }

    @Override public String id() { return "settings"; }
    @Override public String title() { return "Settings"; }
    @Override public JPanel createView() { return new SettingsPanel(admin).createView(); }
}
