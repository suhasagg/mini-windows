package com.example.miniwindows.fs;

import java.io.Serializable;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

public class VNode implements Serializable {
    private static final long serialVersionUID = 1L;

    private String name;
    private final boolean directory;
    private String content;
    private final Map<String, VNode> children;
    private final Set<String> attributes;
    private final long createdAt;
    private long updatedAt;

    public VNode(String name, boolean directory) {
        this.name = name;
        this.directory = directory;
        this.content = "";
        this.children = directory ? new TreeMap<>(String.CASE_INSENSITIVE_ORDER) : null;
        this.attributes = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        this.createdAt = Instant.now().toEpochMilli();
        this.updatedAt = this.createdAt;
    }

    public String name() { return name; }
    public void rename(String newName) { this.name = newName; touch(); }
    public boolean isDirectory() { return directory; }
    public String content() { return content; }
    public void setContent(String content) { this.content = content == null ? "" : content; touch(); }
    public void appendContent(String content) { this.content = this.content + (content == null ? "" : content); touch(); }
    public Map<String, VNode> children() { return children; }
    public Set<String> attributes() { return attributes; }
    public long createdAt() { return createdAt; }
    public long updatedAt() { return updatedAt; }
    public void touch() { this.updatedAt = Instant.now().toEpochMilli(); }
    public long size() {
        if (directory) return 0;
        return content == null ? 0 : content.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
    }
}
