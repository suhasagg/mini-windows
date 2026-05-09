package com.example.miniwindows.core;

import java.io.Serializable;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

public class PackageManager implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Map<String, String> catalog = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final Set<String> installed = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    private boolean updated;

    public PackageManager() {
        catalog.put("git", "Distributed version control system");
        catalog.put("curl", "HTTP client utility");
        catalog.put("vim", "Text editor");
        catalog.put("jdk", "Java development kit");
        catalog.put("powershell", "PowerShell-like shell tools");
    }

    public synchronized String update() {
        updated = true;
        return "Package source updated. " + catalog.size() + " packages available.";
    }

    public synchronized String search(String query) {
        String q = query == null ? "" : query.toLowerCase();
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : catalog.entrySet()) {
            if (q.isBlank() || e.getKey().toLowerCase().contains(q) || e.getValue().toLowerCase().contains(q)) {
                sb.append(e.getKey()).append(" - ").append(e.getValue()).append("\n");
            }
        }
        return sb.toString().trim();
    }

    public synchronized String install(String name) {
        if (!catalog.containsKey(name)) throw new IllegalArgumentException("Package not found: " + name);
        installed.add(name);
        return "Installed " + name + (updated ? "" : " (catalog was not updated, but install allowed in simulator)");
    }

    public synchronized String uninstall(String name) {
        installed.remove(name);
        return "Uninstalled " + name;
    }

    public synchronized String list() {
        if (installed.isEmpty()) return "No packages installed";
        return String.join("\n", installed);
    }
}
