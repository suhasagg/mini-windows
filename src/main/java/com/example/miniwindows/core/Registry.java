package com.example.miniwindows.core;

import java.io.Serializable;
import java.util.Map;
import java.util.TreeMap;

public class Registry implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Map<String, Map<String, String>> keys = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

    public Registry() {
        set("HKLM\\Software\\MiniWindows", "Version", "1.0");
        set("HKCU\\Environment", "Path", "C:\\Windows\\System32;C:\\Program Files\\MiniWindows\\bin");
    }

    public synchronized void set(String key, String name, String value) {
        String k = normalize(key);
        keys.computeIfAbsent(k, x -> new TreeMap<>(String.CASE_INSENSITIVE_ORDER)).put(name, value == null ? "" : value);
    }

    public synchronized String get(String key, String name) {
        Map<String, String> values = keys.get(normalize(key));
        if (values == null || !values.containsKey(name)) throw new IllegalArgumentException("Registry value not found");
        return values.get(name);
    }

    public synchronized void delete(String key, String name) {
        Map<String, String> values = keys.get(normalize(key));
        if (values != null) values.remove(name);
    }

    public synchronized String query(String key) {
        String k = normalize(key);
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Map<String, String>> e : keys.entrySet()) {
            if (key == null || key.isBlank() || e.getKey().startsWith(k)) {
                sb.append(e.getKey()).append("\n");
                for (Map.Entry<String, String> v : e.getValue().entrySet()) sb.append("    ").append(v.getKey()).append(" = ").append(v.getValue()).append("\n");
            }
        }
        return sb.toString().trim();
    }

    private String normalize(String key) {
        if (key == null || key.isBlank()) return "";
        return key.replace('/', '\\').replaceAll("\\\\+", "\\\\").trim();
    }
}
