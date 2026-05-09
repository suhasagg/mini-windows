package com.example.miniwindows;

import com.example.miniwindows.core.MiniWindowsOS;
import com.example.miniwindows.server.HttpControlServer;
import com.example.miniwindows.shell.CommandResult;
import com.example.miniwindows.shell.CommandShell;

import java.nio.file.Path;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        String mode = args.length > 0 ? args[0] : System.getenv().getOrDefault("MODE", "shell");
        Path dataDir = Path.of(System.getenv().getOrDefault("DATA_DIR", "data"));
        MiniWindowsOS os = MiniWindowsOS.load(dataDir);

        if ("server".equalsIgnoreCase(mode)) {
            int port = Integer.parseInt(System.getenv().getOrDefault("PORT", args.length > 1 ? args[1] : "8080"));
            HttpControlServer server = new HttpControlServer(port, os, dataDir);
            Runtime.getRuntime().addShutdownHook(new Thread(() -> os.save(dataDir)));
            server.start();
            System.out.println("Mini Windows HTTP server listening on http://localhost:" + port);
            Thread.currentThread().join();
            return;
        }

        CommandShell shell = new CommandShell(os, dataDir);
        System.out.println("Mini Windows [Version 1.0.0-java]");
        System.out.println("Type help for commands. Type exit to quit.");
        try (Scanner scanner = new Scanner(System.in)) {
            while (true) {
                System.out.print(shell.cwd() + "> ");
                if (!scanner.hasNextLine()) break;
                String line = scanner.nextLine();
                if (line.equalsIgnoreCase("exit")) break;
                CommandResult result = shell.execute(line);
                if (!result.output().isBlank()) System.out.println(result.output());
            }
        } finally {
            os.save(dataDir);
        }
    }
}
