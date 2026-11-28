package com.hospital.hms.navigation;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

public final class NavigationController {
    private final Map<String, Module> modules = new LinkedHashMap<>();
    private final Consumer<String> onNavigate;
    private String activeId;

    public NavigationController(Consumer<String> onNavigate) {
        this.onNavigate = onNavigate;
    }

    public void register(Module module) {
        modules.put(module.id(), module);
    }

    public Module get(String id) {
        return modules.get(id);
    }

    public void navigate(String id) {
        if (!modules.containsKey(id)) return;
        activeId = id;
        onNavigate.accept(id);
    }

    public String activeId() {
        return activeId;
    }
}
