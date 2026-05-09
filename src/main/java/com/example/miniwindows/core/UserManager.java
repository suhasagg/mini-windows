package com.example.miniwindows.core;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

public class UserManager implements Serializable {
    private static final long serialVersionUID = 1L;

    public static class User implements Serializable {
        private static final long serialVersionUID = 1L;
        public final String name;
        public final String role;
        public final long createdAt;
        public User(String name, String role) {
            this.name = name;
            this.role = role;
            this.createdAt = System.currentTimeMillis();
        }
    }

    private final Map<String, User> users = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

    public UserManager() {
        addUser("Administrator", "admin");
        addUser("Guest", "guest");
    }

    public synchronized void addUser(String name, String role) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("username is required");
        users.putIfAbsent(name.trim(), new User(name.trim(), role == null || role.isBlank() ? "user" : role.trim()));
    }

    public synchronized boolean exists(String name) {
        return users.containsKey(name);
    }

    public synchronized String list() {
        ArrayList<String> lines = new ArrayList<>();
        for (User u : users.values()) lines.add(u.name + "\t" + u.role);
        Collections.sort(lines, String.CASE_INSENSITIVE_ORDER);
        return String.join("\n", lines);
    }
}
