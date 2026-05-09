package com.example.miniwindows.shell;

import com.example.miniwindows.core.MiniWindowsOS;
import com.example.miniwindows.fs.FileSystemException;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class CommandShell {
    private final MiniWindowsOS os;
    private final Path dataDir;
    private String cwd = "C:\\Users\\Administrator";
    private String currentUser = "Administrator";
    private final List<String> history = new ArrayList<>();

    public CommandShell(MiniWindowsOS os, Path dataDir) {
        this.os = os;
        this.dataDir = dataDir;
    }

    public String cwd() { return cwd; }
    public String currentUser() { return currentUser; }

    public synchronized CommandResult execute(String line) {
        if (line == null || line.isBlank()) return CommandResult.ok("");
        history.add(line);
        try {
            return executeInternal(line.trim());
        } catch (Exception e) {
            return CommandResult.error("ERROR: " + e.getMessage());
        }
    }

    private CommandResult executeInternal(String line) {
        Redirect redirect = parseRedirect(line);
        String commandLine = redirect.command;
        List<String> args = tokenize(commandLine);
        if (args.isEmpty()) return CommandResult.ok("");
        String cmd = args.get(0).toLowerCase();
        CommandResult result;
        switch (cmd) {
            case "help", "?" -> result = help();
            case "ver" -> result = CommandResult.ok("Mini Windows [Version 1.0.0-java]");
            case "pwd", "cd." -> result = CommandResult.ok(cwd);
            case "cd", "chdir" -> result = cd(args);
            case "dir", "ls" -> result = dir(args);
            case "mkdir", "md" -> result = mkdir(args);
            case "touch" -> result = touch(args);
            case "echo" -> result = echo(args, redirect);
            case "type", "cat" -> result = type(args);
            case "copy", "cp" -> result = copy(args);
            case "move", "mv" -> result = move(args);
            case "del", "erase", "rm" -> result = del(args);
            case "tree" -> result = tree(args);
            case "attrib" -> result = attrib(args);
            case "whoami" -> result = CommandResult.ok(currentUser);
            case "useradd" -> result = useradd(args);
            case "users" -> result = CommandResult.ok(os.users().list());
            case "su", "runas" -> result = su(args);
            case "tasklist", "ps" -> result = CommandResult.ok(os.processes().list());
            case "start" -> result = start(args);
            case "taskkill", "kill" -> result = taskkill(args);
            case "sc" -> result = sc(args);
            case "reg" -> result = reg(args);
            case "winget", "pkg" -> result = winget(args);
            case "history" -> result = CommandResult.ok(String.join("\n", history));
            case "df", "stats" -> result = CommandResult.ok(os.fs().stats() + ", processes=" + os.processes().count());
            case "save" -> { os.save(dataDir); result = CommandResult.ok("State saved to " + dataDir); }
            case "cls", "clear" -> result = CommandResult.ok("");
            default -> result = CommandResult.error("Unknown command: " + args.get(0));
        }
        if (redirect.target != null && !cmd.equals("echo")) {
            os.fs().writeFile(cwd, redirect.target, result.output() + "\n", redirect.append);
            return CommandResult.ok("");
        }
        return result;
    }

    private CommandResult help() {
        return CommandResult.ok(String.join("\n",
                "Mini Windows commands:",
                "  ver, help, pwd, cd, dir, mkdir, touch",
                "  echo text > file, type file, copy src dst, move src dst, del file, tree",
                "  attrib +/-readonly file, users, useradd name [role], su name, whoami",
                "  tasklist, start process.exe, taskkill pid",
                "  sc query|start|stop service",
                "  reg query|set|get|delete key name [value]",
                "  winget update|search|install|uninstall|list",
                "  df, stats, history, save"));
    }

    private CommandResult cd(List<String> args) {
        if (args.size() == 1) return CommandResult.ok(cwd);
        String target = os.fs().canonical(cwd, args.get(1));
        if (!os.fs().exists(cwd, target)) os.fs().mkdirs(cwd, target);
        if (!os.fs().isDirectory(cwd, target)) return CommandResult.error("Not a directory: " + args.get(1));
        cwd = target;
        return CommandResult.ok(cwd);
    }

    private CommandResult dir(List<String> args) {
        String path = args.size() > 1 ? args.get(1) : cwd;
        return CommandResult.ok(String.join("\n", os.fs().list(cwd, path)));
    }

    private CommandResult mkdir(List<String> args) {
        require(args, 2, "mkdir <path>");
        os.fs().mkdirs(cwd, args.get(1));
        return CommandResult.ok("Directory created: " + os.fs().canonical(cwd, args.get(1)));
    }

    private CommandResult touch(List<String> args) {
        require(args, 2, "touch <file>");
        os.fs().touch(cwd, args.get(1));
        return CommandResult.ok("Touched: " + os.fs().canonical(cwd, args.get(1)));
    }

    private CommandResult echo(List<String> args, Redirect redirect) {
        String text = args.size() <= 1 ? "" : String.join(" ", args.subList(1, args.size()));
        if (redirect.target != null) {
            os.fs().writeFile(cwd, redirect.target, text + "\n", redirect.append);
            return CommandResult.ok("");
        }
        return CommandResult.ok(text);
    }

    private CommandResult type(List<String> args) {
        require(args, 2, "type <file>");
        return CommandResult.ok(os.fs().readFile(cwd, args.get(1)));
    }

    private CommandResult copy(List<String> args) {
        require(args, 3, "copy <src> <dst>");
        os.fs().copy(cwd, args.get(1), args.get(2));
        return CommandResult.ok("Copied");
    }

    private CommandResult move(List<String> args) {
        require(args, 3, "move <src> <dst>");
        os.fs().move(cwd, args.get(1), args.get(2));
        return CommandResult.ok("Moved");
    }

    private CommandResult del(List<String> args) {
        require(args, 2, "del <path>");
        os.fs().delete(cwd, args.get(1));
        return CommandResult.ok("Deleted");
    }

    private CommandResult tree(List<String> args) {
        return CommandResult.ok(os.fs().tree(cwd, args.size() > 1 ? args.get(1) : cwd));
    }

    private CommandResult attrib(List<String> args) {
        require(args, 3, "attrib +/-readonly <path>");
        String attr = args.get(1);
        boolean enabled = attr.startsWith("+");
        os.fs().setAttribute(cwd, args.get(2), attr, enabled);
        return CommandResult.ok("Attributes updated");
    }

    private CommandResult useradd(List<String> args) {
        require(args, 2, "useradd <name> [role]");
        String name = args.get(1);
        os.users().addUser(name, args.size() > 2 ? args.get(2) : "user");
        os.fs().mkdirs(cwd, "C:\\Users\\" + name);
        return CommandResult.ok("User created: " + name);
    }

    private CommandResult su(List<String> args) {
        require(args, 2, "su <name>");
        if (!os.users().exists(args.get(1))) return CommandResult.error("Unknown user: " + args.get(1));
        currentUser = args.get(1);
        os.fs().mkdirs(cwd, "C:\\Users\\" + currentUser);
        cwd = "C:\\Users\\" + currentUser;
        return CommandResult.ok("Switched to " + currentUser);
    }

    private CommandResult start(List<String> args) {
        require(args, 2, "start <process-name>");
        var p = os.processes().start(args.get(1), currentUser);
        return CommandResult.ok("Started " + p.name + " pid=" + p.pid);
    }

    private CommandResult taskkill(List<String> args) {
        require(args, 2, "taskkill <pid>");
        int pid = Integer.parseInt(args.get(1).replace("/PID", "").trim());
        return os.processes().kill(pid) ? CommandResult.ok("Killed " + pid) : CommandResult.error("Could not kill " + pid);
    }

    private CommandResult sc(List<String> args) {
        require(args, 2, "sc query|start|stop [service]");
        String op = args.get(1).toLowerCase();
        return switch (op) {
            case "query" -> CommandResult.ok(os.services().query(args.size() > 2 ? args.get(2) : null));
            case "start" -> { require(args, 3, "sc start <service>"); yield CommandResult.ok(os.services().start(args.get(2))); }
            case "stop" -> { require(args, 3, "sc stop <service>"); yield CommandResult.ok(os.services().stop(args.get(2))); }
            default -> CommandResult.error("Unknown sc operation: " + op);
        };
    }

    private CommandResult reg(List<String> args) {
        require(args, 2, "reg query|set|get|delete ...");
        String op = args.get(1).toLowerCase();
        return switch (op) {
            case "query" -> CommandResult.ok(os.registry().query(args.size() > 2 ? args.get(2) : ""));
            case "get" -> { require(args, 4, "reg get <key> <name>"); yield CommandResult.ok(os.registry().get(args.get(2), args.get(3))); }
            case "set" -> { require(args, 5, "reg set <key> <name> <value>"); os.registry().set(args.get(2), args.get(3), String.join(" ", args.subList(4, args.size()))); yield CommandResult.ok("Registry value set"); }
            case "delete" -> { require(args, 4, "reg delete <key> <name>"); os.registry().delete(args.get(2), args.get(3)); yield CommandResult.ok("Registry value deleted"); }
            default -> CommandResult.error("Unknown reg operation: " + op);
        };
    }

    private CommandResult winget(List<String> args) {
        require(args, 2, "winget update|search|install|uninstall|list");
        String op = args.get(1).toLowerCase();
        return switch (op) {
            case "update" -> CommandResult.ok(os.packages().update());
            case "search" -> CommandResult.ok(os.packages().search(args.size() > 2 ? args.get(2) : ""));
            case "install" -> { require(args, 3, "winget install <package>"); yield CommandResult.ok(os.packages().install(args.get(2))); }
            case "uninstall" -> { require(args, 3, "winget uninstall <package>"); yield CommandResult.ok(os.packages().uninstall(args.get(2))); }
            case "list" -> CommandResult.ok(os.packages().list());
            default -> CommandResult.error("Unknown winget operation: " + op);
        };
    }

    private void require(List<String> args, int n, String usage) {
        if (args.size() < n) throw new IllegalArgumentException("Usage: " + usage);
    }

    private Redirect parseRedirect(String line) {
        boolean inQuote = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') inQuote = !inQuote;
            if (!inQuote && c == '>') {
                boolean append = i + 1 < line.length() && line.charAt(i + 1) == '>';
                String left = line.substring(0, i).trim();
                String right = line.substring(i + (append ? 2 : 1)).trim();
                return new Redirect(left, stripQuotes(right), append);
            }
        }
        return new Redirect(line, null, false);
    }

    private List<String> tokenize(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuote = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') { inQuote = !inQuote; continue; }
            if (Character.isWhitespace(c) && !inQuote) {
                if (current.length() > 0) { out.add(current.toString()); current.setLength(0); }
            } else current.append(c);
        }
        if (current.length() > 0) out.add(current.toString());
        return out;
    }

    private String stripQuotes(String s) {
        if (s == null) return null;
        s = s.trim();
        if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"")) return s.substring(1, s.length() - 1);
        return s;
    }

    private static class Redirect {
        final String command;
        final String target;
        final boolean append;
        Redirect(String command, String target, boolean append) { this.command = command; this.target = target; this.append = append; }
    }
}
