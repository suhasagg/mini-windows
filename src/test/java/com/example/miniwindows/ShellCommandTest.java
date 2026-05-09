package com.example.miniwindows;

import com.example.miniwindows.core.MiniWindowsOS;
import com.example.miniwindows.shell.CommandShell;

import java.nio.file.Path;

public class ShellCommandTest {
    public void run() {
        CommandShell shell = new CommandShell(new MiniWindowsOS(), Path.of("build/test-data-shell"));
        Assertions.assertContains(shell.execute("ver").output(), "Mini Windows", "ver command");
        shell.execute("mkdir C:\\Work");
        shell.execute("cd C:\\Work");
        shell.execute("echo hello world > hello.txt");
        Assertions.assertContains(shell.execute("type hello.txt").output(), "hello world", "echo/type");
        shell.execute("copy hello.txt copy.txt");
        Assertions.assertContains(shell.execute("dir").output(), "copy.txt", "dir copy");
        shell.execute("move copy.txt moved.txt");
        Assertions.assertContains(shell.execute("dir").output(), "moved.txt", "move");
        Assertions.assertContains(shell.execute("tree C:\\Work").output(), "hello.txt", "tree");
        shell.execute("del moved.txt");
        Assertions.assertTrue(shell.execute("type moved.txt").exitCode() != 0, "deleted file should fail");
    }
}
