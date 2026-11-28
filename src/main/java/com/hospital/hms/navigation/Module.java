package com.hospital.hms.navigation;

import javax.swing.JPanel;

public interface Module {
    String id();
    String title();
    JPanel createView();
}
