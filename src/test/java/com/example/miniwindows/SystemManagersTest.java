package com.example.miniwindows;

import com.example.miniwindows.core.MiniWindowsOS;
import com.example.miniwindows.shell.CommandShell;

import java.nio.file.Path;

public class SystemManagersTest {
    public void run() {
        CommandShell shell = new CommandShell(new MiniWindowsOS(), Path.of("build/test-data-managers"));
        Assertions.assertContains(shell.execute("users").output(), "Administrator", "default user");
        shell.execute("useradd alice admin");
        Assertions.assertContains(shell.execute("users").output(), "alice", "useradd");
        shell.execute("su alice");
        Assertions.assertEquals("alice", shell.execute("whoami").output(), "su/whoami");
        Assertions.assertContains(shell.execute("sc query eventlog").output(), "RUNNING", "service query");
        Assertions.assertContains(shell.execute("sc start spooler").output(), "RUNNING", "service start");
        shell.execute("reg set HKCU\\Software\\Demo Enabled true");
        Assertions.assertEquals("true", shell.execute("reg get HKCU\\Software\\Demo Enabled").output(), "registry get");
        shell.execute("winget update");
        Assertions.assertContains(shell.execute("winget search git").output(), "git", "package search");
        shell.execute("winget install git");
        Assertions.assertContains(shell.execute("winget list").output(), "git", "package install");
        String out = shell.execute("start notepad.exe").output();
        Assertions.assertContains(out, "pid=", "process start");
        Assertions.assertContains(shell.execute("tasklist").output(), "notepad.exe", "tasklist");
    }
}
