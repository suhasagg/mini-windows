package com.example.miniwindows.shell;

public class CommandResult {
    private final int exitCode;
    private final String output;

    public CommandResult(int exitCode, String output) {
        this.exitCode = exitCode;
        this.output = output == null ? "" : output;
    }

    public static CommandResult ok(String output) {
        return new CommandResult(0, output);
    }

    public static CommandResult error(String output) {
        return new CommandResult(1, output);
    }

    public int exitCode() {
        return exitCode;
    }

    public String output() {
        return output;
    }
}
