package com.example.miniwindows.core;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ProcessManager implements Serializable {
    private static final long serialVersionUID = 1L;

    public static class Proc implements Serializable {
        private static final long serialVersionUID = 1L;
        public final int pid;
        public final String name;
        public final String user;
        public String status;
        public final long startedAt;
        public Proc(int pid, String name, String user) {
            this.pid = pid;
            this.name = name;
            this.user = user;
            this.status = "RUNNING";
            this.startedAt = System.currentTimeMillis();
        }
    }

    private int nextPid = 100;
    private final Map<Integer, Proc> processes = new LinkedHashMap<>();

    public ProcessManager() {
        start("System", "SYSTEM");
        start("explorer.exe", "Administrator");
        start("services.exe", "SYSTEM");
    }

    public synchronized Proc start(String name, String user) {
        Proc p = new Proc(nextPid++, name == null || name.isBlank() ? "process.exe" : name, user == null ? "SYSTEM" : user);
        processes.put(p.pid, p);
        return p;
    }

    public synchronized boolean kill(int pid) {
        Proc p = processes.get(pid);
        if (p == null) return false;
        if (pid < 103) return false;
        p.status = "TERMINATED";
        processes.remove(pid);
        return true;
    }

    public synchronized String list() {
        List<String> lines = new ArrayList<>();
        lines.add(String.format("%-8s %-20s %-15s %s", "PID", "IMAGE", "USER", "STATUS"));
        for (Proc p : processes.values()) lines.add(String.format("%-8d %-20s %-15s %s", p.pid, p.name, p.user, p.status));
        return String.join("\n", lines);
    }

    public synchronized int count() { return processes.size(); }
}
