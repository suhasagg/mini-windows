package com.example.miniwindows.server;

import com.example.miniwindows.core.MiniWindowsOS;
import com.example.miniwindows.shell.CommandResult;
import com.example.miniwindows.shell.CommandShell;
import com.example.miniwindows.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

public class HttpControlServer {
    private final HttpServer server;
    private final MiniWindowsOS os;
    private final CommandShell shell;

    public HttpControlServer(int port, MiniWindowsOS os, Path dataDir) throws IOException {
        this.os = os;
        this.shell = new CommandShell(os, dataDir);
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        this.server.setExecutor(Executors.newFixedThreadPool(8));
        this.server.createContext("/health", this::health);
        this.server.createContext("/exec", this::exec);
        this.server.createContext("/fs", this::fs);
        this.server.createContext("/stats", this::stats);
        this.server.createContext("/save", this::save);
    }

    public void start() { server.start(); }
    public void stop() { server.stop(0); }

    private void health(HttpExchange ex) throws IOException {
        Map<String,Object> m = new LinkedHashMap<>();
        m.put("status", "UP");
        m.put("service", "mini-windows-java");
        m.put("cwd", shell.cwd());
        m.put("user", shell.currentUser());
        sendJson(ex, 200, JsonUtil.object(m));
    }

    private void exec(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) { sendJson(ex, 405, "{\"error\":\"POST required\"}"); return; }
        String command = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8).trim();
        if (command.startsWith("{")) command = extractCommand(command);
        CommandResult r = shell.execute(command);
        Map<String,Object> m = new LinkedHashMap<>();
        m.put("exitCode", r.exitCode());
        m.put("output", r.output());
        sendJson(ex, r.exitCode() == 0 ? 200 : 400, JsonUtil.object(m));
    }

    private void fs(HttpExchange ex) throws IOException {
        Map<String,String> q = query(ex.getRequestURI().getRawQuery());
        String path = q.getOrDefault("path", shell.cwd());
        try {
            Map<String,Object> m = new LinkedHashMap<>();
            m.put("path", os.fs().canonical(shell.cwd(), path));
            if (os.fs().isDirectory(shell.cwd(), path)) {
                List<String> entries = os.fs().list(shell.cwd(), path);
                m.put("type", "directory");
                m.put("entries", entries);
            } else {
                m.put("type", "file");
                m.put("content", os.fs().readFile(shell.cwd(), path));
            }
            sendJson(ex, 200, JsonUtil.object(m));
        } catch (Exception e) {
            sendJson(ex, 404, JsonUtil.object(Map.of("error", e.getMessage())));
        }
    }

    private void stats(HttpExchange ex) throws IOException {
        Map<String,Object> m = new LinkedHashMap<>();
        m.put("filesystem", os.fs().stats());
        m.put("processes", os.processes().count());
        m.put("bootedAt", os.bootedAt());
        sendJson(ex, 200, JsonUtil.object(m));
    }

    private void save(HttpExchange ex) throws IOException {
        CommandResult r = shell.execute("save");
        sendJson(ex, 200, JsonUtil.object(Map.of("output", r.output())));
    }

    private String extractCommand(String json) {
        int idx = json.indexOf("command");
        if (idx < 0) return json;
        int colon = json.indexOf(':', idx);
        int first = json.indexOf('"', colon + 1);
        int second = first < 0 ? -1 : json.indexOf('"', first + 1);
        if (first >= 0 && second > first) return json.substring(first + 1, second).replace("\\n", "\n").replace("\\\"", "\"");
        return json;
    }

    private Map<String,String> query(String raw) {
        Map<String,String> out = new LinkedHashMap<>();
        if (raw == null || raw.isBlank()) return out;
        Arrays.stream(raw.split("&")).forEach(pair -> {
            String[] kv = pair.split("=", 2);
            String k = decode(kv[0]);
            String v = kv.length > 1 ? decode(kv[1]) : "";
            out.put(k, v);
        });
        return out;
    }

    private String decode(String s) { return URLDecoder.decode(s, StandardCharsets.UTF_8); }

    private void sendJson(HttpExchange ex, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }
}
