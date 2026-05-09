package com.example.miniwindows.fs;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class VirtualFileSystem implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Map<String, VNode> drives = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

    public VirtualFileSystem() {
        createDrive("C");
        mkdirs("C:\\", "C:\\Windows\\System32");
        mkdirs("C:\\", "C:\\Users\\Administrator");
        mkdirs("C:\\", "C:\\Program Files");
        mkdirs("C:\\", "C:\\Temp");
        writeFile("C:\\", "C:\\Users\\Administrator\\README.txt", "Welcome to Mini Windows Java. Type help to see commands.\n", false);
    }

    public synchronized void createDrive(String driveLetter) {
        String d = normalizeDrive(driveLetter);
        drives.putIfAbsent(d, new VNode(d + ":", true));
    }

    public synchronized List<String> drives() {
        return new ArrayList<>(drives.keySet());
    }

    public synchronized String canonical(String cwd, String input) {
        PathParts parts = parse(cwd, input == null || input.isBlank() ? cwd : input);
        return toPath(parts.drive, parts.parts);
    }

    public synchronized void mkdirs(String cwd, String path) {
        PathParts p = parse(cwd, path);
        VNode current = driveRoot(p.drive);
        for (String part : p.parts) {
            VNode child = current.children().get(part);
            if (child == null) {
                child = new VNode(part, true);
                current.children().put(part, child);
            }
            if (!child.isDirectory()) {
                throw new FileSystemException("A file exists at " + part);
            }
            current = child;
        }
    }

    public synchronized void touch(String cwd, String path) {
        writeFile(cwd, path, "", false, true);
    }

    public synchronized void writeFile(String cwd, String path, String content, boolean append) {
        writeFile(cwd, path, content, append, false);
    }

    private synchronized void writeFile(String cwd, String path, String content, boolean append, boolean touchOnly) {
        PathParts p = parse(cwd, path);
        if (p.parts.isEmpty()) throw new FileSystemException("Cannot write to drive root");
        VNode parent = getParent(p, true);
        String name = p.parts.get(p.parts.size() - 1);
        VNode node = parent.children().get(name);
        if (node == null) {
            node = new VNode(name, false);
            parent.children().put(name, node);
        }
        if (node.isDirectory()) throw new FileSystemException("Path is a directory: " + path);
        if (node.attributes().contains("readonly")) throw new FileSystemException("File is read-only: " + path);
        if (touchOnly) node.touch();
        else if (append) node.appendContent(content);
        else node.setContent(content);
    }

    public synchronized String readFile(String cwd, String path) {
        VNode n = getNode(cwd, path);
        if (n.isDirectory()) throw new FileSystemException("Path is a directory: " + path);
        return n.content();
    }

    public synchronized List<String> list(String cwd, String path) {
        VNode n = getNode(cwd, path == null || path.isBlank() ? cwd : path);
        if (!n.isDirectory()) return Collections.singletonList(formatNode(n));
        List<String> out = new ArrayList<>();
        for (VNode child : n.children().values()) {
            out.add(formatNode(child));
        }
        return out;
    }

    public synchronized boolean exists(String cwd, String path) {
        try {
            getNode(cwd, path);
            return true;
        } catch (FileSystemException e) {
            return false;
        }
    }

    public synchronized boolean isDirectory(String cwd, String path) {
        return getNode(cwd, path).isDirectory();
    }

    public synchronized void copy(String cwd, String source, String target) {
        VNode src = getNode(cwd, source);
        PathParts targetParts = parse(cwd, target);
        if (targetParts.parts.isEmpty()) throw new FileSystemException("Cannot copy to drive root");
        VNode parent = getParent(targetParts, true);
        String name = targetParts.parts.get(targetParts.parts.size() - 1);
        parent.children().put(name, deepCopy(src, name));
    }

    public synchronized void move(String cwd, String source, String target) {
        copy(cwd, source, target);
        delete(cwd, source);
    }

    public synchronized void delete(String cwd, String path) {
        PathParts p = parse(cwd, path);
        if (p.parts.isEmpty()) throw new FileSystemException("Cannot delete drive root");
        VNode parent = getParent(p, false);
        String name = p.parts.get(p.parts.size() - 1);
        VNode node = parent.children().get(name);
        if (node == null) throw new FileSystemException("Path not found: " + path);
        if (node.attributes().contains("readonly")) throw new FileSystemException("Path is read-only: " + path);
        parent.children().remove(name);
    }

    public synchronized void setAttribute(String cwd, String path, String attr, boolean enabled) {
        VNode n = getNode(cwd, path);
        String clean = attr.toLowerCase().replace("+", "").replace("-", "").trim();
        if (clean.isBlank()) throw new FileSystemException("Missing attribute");
        if (enabled) n.attributes().add(clean);
        else n.attributes().remove(clean);
        n.touch();
    }

    public synchronized String tree(String cwd, String path) {
        PathParts p = parse(cwd, path == null || path.isBlank() ? cwd : path);
        VNode n = getNode(p);
        StringBuilder sb = new StringBuilder();
        sb.append(toPath(p.drive, p.parts)).append("\n");
        appendTree(sb, n, "");
        return sb.toString();
    }

    public synchronized String stats() {
        Counter c = new Counter();
        for (VNode root : drives.values()) count(root, c);
        return "drives=" + drives.size() + ", directories=" + c.dirs + ", files=" + c.files + ", bytes=" + c.bytes;
    }

    private void appendTree(StringBuilder sb, VNode node, String indent) {
        if (!node.isDirectory()) return;
        List<VNode> children = new ArrayList<>(node.children().values());
        for (int i = 0; i < children.size(); i++) {
            VNode child = children.get(i);
            boolean last = i == children.size() - 1;
            sb.append(indent).append(last ? "└── " : "├── ").append(child.name()).append(child.isDirectory() ? "\\" : "").append("\n");
            if (child.isDirectory()) appendTree(sb, child, indent + (last ? "    " : "│   "));
        }
    }

    private String formatNode(VNode n) {
        String type = n.isDirectory() ? "<DIR>" : String.format("%5d", n.size());
        String attrs = n.attributes().isEmpty() ? "" : " " + n.attributes();
        return String.format("%-8s %s%s", type, n.name(), attrs);
    }

    private void count(VNode n, Counter c) {
        if (n.isDirectory()) {
            c.dirs++;
            for (VNode ch : n.children().values()) count(ch, c);
        } else {
            c.files++;
            c.bytes += n.size();
        }
    }

    private VNode deepCopy(VNode src, String newName) {
        VNode copy = new VNode(newName, src.isDirectory());
        copy.attributes().addAll(src.attributes());
        if (src.isDirectory()) {
            for (VNode child : src.children().values()) copy.children().put(child.name(), deepCopy(child, child.name()));
        } else {
            copy.setContent(src.content());
        }
        return copy;
    }

    private VNode getParent(PathParts p, boolean createMissing) {
        if (p.parts.isEmpty()) return driveRoot(p.drive);
        VNode current = driveRoot(p.drive);
        for (int i = 0; i < p.parts.size() - 1; i++) {
            String part = p.parts.get(i);
            VNode child = current.children().get(part);
            if (child == null) {
                if (!createMissing) throw new FileSystemException("Path not found: " + toPath(p.drive, p.parts));
                child = new VNode(part, true);
                current.children().put(part, child);
            }
            if (!child.isDirectory()) throw new FileSystemException("Not a directory: " + part);
            current = child;
        }
        return current;
    }

    private VNode getNode(String cwd, String path) {
        return getNode(parse(cwd, path));
    }

    private VNode getNode(PathParts p) {
        VNode current = driveRoot(p.drive);
        for (String part : p.parts) {
            if (!current.isDirectory()) throw new FileSystemException("Not a directory: " + part);
            current = current.children().get(part);
            if (current == null) throw new FileSystemException("Path not found: " + toPath(p.drive, p.parts));
        }
        return current;
    }

    private VNode driveRoot(String drive) {
        String d = normalizeDrive(drive);
        VNode root = drives.get(d);
        if (root == null) throw new FileSystemException("Drive not found: " + d + ":");
        return root;
    }

    private PathParts parse(String cwd, String input) {
        if (cwd == null || cwd.isBlank()) cwd = "C:\\";
        String s = input == null || input.isBlank() ? cwd : input.trim();
        s = s.replace('/', '\\');
        String drive;
        String rest;
        if (s.matches("^[A-Za-z]:.*")) {
            drive = normalizeDrive(s.substring(0, 1));
            rest = s.substring(2);
            if (!rest.startsWith("\\")) {
                PathParts cwdParts = parse("C:\\", cwd);
                if (cwdParts.drive.equalsIgnoreCase(drive)) {
                    List<String> merged = new ArrayList<>(cwdParts.parts);
                    parsePartsInto(rest, merged);
                    return new PathParts(drive, merged);
                }
            }
        } else if (s.startsWith("\\")) {
            PathParts cwdParts = parse("C:\\", cwd);
            drive = cwdParts.drive;
            rest = s;
        } else {
            PathParts cwdParts = parse("C:\\", cwd);
            drive = cwdParts.drive;
            List<String> merged = new ArrayList<>(cwdParts.parts);
            parsePartsInto(s, merged);
            return new PathParts(drive, merged);
        }
        List<String> parts = new ArrayList<>();
        parsePartsInto(rest, parts);
        return new PathParts(drive, parts);
    }

    private void parsePartsInto(String rest, List<String> parts) {
        for (String raw : rest.split("\\\\+")) {
            if (raw == null || raw.isBlank() || raw.equals(".")) continue;
            if (raw.equals("..")) {
                if (!parts.isEmpty()) parts.remove(parts.size() - 1);
            } else {
                parts.add(raw);
            }
        }
    }

    private String toPath(String drive, List<String> parts) {
        StringBuilder sb = new StringBuilder(normalizeDrive(drive)).append(":\\");
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) sb.append("\\");
            sb.append(parts.get(i));
        }
        return sb.toString();
    }

    private String normalizeDrive(String d) {
        if (d == null || d.isBlank()) return "C";
        return d.substring(0, 1).toUpperCase();
    }

    private static class PathParts implements Serializable {
        final String drive;
        final List<String> parts;
        PathParts(String drive, List<String> parts) { this.drive = drive; this.parts = parts; }
    }

    private static class Counter {
        int dirs;
        int files;
        long bytes;
    }
}
