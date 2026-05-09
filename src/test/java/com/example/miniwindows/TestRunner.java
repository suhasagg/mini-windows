package com.example.miniwindows;

public class TestRunner {
    public static void main(String[] args) throws Exception {
        run("FileSystemTest", () -> new FileSystemTest().run());
        run("ShellCommandTest", () -> new ShellCommandTest().run());
        run("SystemManagersTest", () -> new SystemManagersTest().run());
        run("PersistenceTest", () -> new PersistenceTest().run());
        System.out.println("All tests passed.");
    }

    private static void run(String name, ThrowingRunnable r) throws Exception {
        r.run();
        System.out.println("[PASS] " + name);
    }

    private interface ThrowingRunnable { void run() throws Exception; }
}
