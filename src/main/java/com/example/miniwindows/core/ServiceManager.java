package com.example.miniwindows.core;

import java.io.Serializable;
import java.util.Map;
import java.util.TreeMap;

public class ServiceManager implements Serializable {
    private static final long serialVersionUID = 1L;

    public static class Service implements Serializable {
        private static final long serialVersionUID = 1L;
        public final String name;
        public final String description;
        public String status;
        public Service(String name, String description, String status) {
            this.name = name;
            this.description = description;
            this.status = status;
        }
    }

    private final Map<String, Service> services = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final ProcessManager processManager;

    public ServiceManager(ProcessManager processManager) {
        this.processManager = processManager;
        register("wuauserv", "Windows Update simulator", "STOPPED");
        register("eventlog", "Event Log simulator", "RUNNING");
        register("spooler", "Print Spooler simulator", "STOPPED");
        register("winrm", "Remote management simulator", "STOPPED");
    }

    public synchronized void register(String name, String description, String status) {
        services.putIfAbsent(name, new Service(name, description, status));
    }

    public synchronized String start(String name) {
        Service s = service(name);
        if (!"RUNNING".equals(s.status)) {
            s.status = "RUNNING";
            processManager.start(s.name + ".service", "SYSTEM");
        }
        return s.name + " RUNNING";
    }

    public synchronized String stop(String name) {
        Service s = service(name);
        s.status = "STOPPED";
        return s.name + " STOPPED";
    }

    public synchronized String query(String name) {
        if (name == null || name.isBlank()) return list();
        Service s = service(name);
        return s.name + "\t" + s.status + "\t" + s.description;
    }

    public synchronized String list() {
        StringBuilder sb = new StringBuilder();
        for (Service s : services.values()) sb.append(s.name).append("\t").append(s.status).append("\t").append(s.description).append("\n");
        return sb.toString().trim();
    }

    private Service service(String name) {
        Service s = services.get(name);
        if (s == null) throw new IllegalArgumentException("Unknown service: " + name);
        return s;
    }
}
