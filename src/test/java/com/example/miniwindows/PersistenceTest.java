package com.example.miniwindows;

import com.example.miniwindows.core.MiniWindowsOS;
import com.example.miniwindows.shell.CommandShell;

import java.nio.file.Files;
import java.nio.file.Path;

public class PersistenceTest {
    public void run() throws Exception {
        Path dir = Path.of("build/test-data-persistence");
        Files.createDirectories(dir);
        MiniWindowsOS os = new MiniWindowsOS();
        CommandShell shell = new CommandShell(os, dir);
        shell.execute("mkdir C:\\Persist");
        shell.execute("echo saved > C:\\Persist\\state.txt");
        os.save(dir);
        MiniWindowsOS loaded = MiniWindowsOS.load(dir);
        CommandShell shell2 = new CommandShell(loaded, dir);
        Assertions.assertContains(shell2.execute("type C:\\Persist\\state.txt").output(), "saved", "state persisted");
    }
}
