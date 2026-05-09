package com.example.miniwindows.core;

import com.example.miniwindows.fs.VirtualFileSystem;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;

public class MiniWindowsOS implements Serializable {
    private static final long serialVersionUID = 1L;

    private final VirtualFileSystem fileSystem;
    private final UserManager userManager;
    private final ProcessManager processManager;
    private final ServiceManager serviceManager;
    private final Registry registry;
    private final PackageManager packageManager;
    private final long bootedAt;

    public MiniWindowsOS() {
        this.fileSystem = new VirtualFileSystem();
        this.userManager = new UserManager();
        this.processManager = new ProcessManager();
        this.serviceManager = new ServiceManager(processManager);
        this.registry = new Registry();
        this.packageManager = new PackageManager();
        this.bootedAt = System.currentTimeMillis();
    }

    public VirtualFileSystem fs() { return fileSystem; }
    public UserManager users() { return userManager; }
    public ProcessManager processes() { return processManager; }
    public ServiceManager services() { return serviceManager; }
    public Registry registry() { return registry; }
    public PackageManager packages() { return packageManager; }
    public long bootedAt() { return bootedAt; }

    public synchronized void save(Path dataDir) {
        try {
            Files.createDirectories(dataDir);
            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(dataDir.resolve("mini-windows-state.bin")))) {
                out.writeObject(this);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to save MiniWindows state", e);
        }
    }

    public static MiniWindowsOS load(Path dataDir) {
        Path state = dataDir.resolve("mini-windows-state.bin");
        if (!Files.exists(state)) return new MiniWindowsOS();
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(state))) {
            return (MiniWindowsOS) in.readObject();
        } catch (Exception e) {
            throw new RuntimeException("Failed to load MiniWindows state from " + state, e);
        }
    }
}
