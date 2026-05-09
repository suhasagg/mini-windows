# Mini Windows Java Architecture

## Goal

Mini Windows Java is an educational, dependency-free Java project that simulates Windows-like OS components in user space. The goal is to demonstrate how operating-system style subsystems can be modeled with clean Java classes while remaining easy to build, run, and test.

It is not a Windows clone and does not attempt to execute binaries or emulate a kernel.

---

## Component breakdown

| Component | Responsibility |
|---|---|
| `Main` | Boots the application in shell or HTTP server mode |
| `MiniWindowsOS` | Owns all subsystem managers and handles persistence |
| `CommandShell` | Parses user commands and dispatches to subsystems |
| `VirtualFileSystem` | Maintains drive roots, directories, files, path normalization, copy/move/delete |
| `VNode` | Represents one file or directory node |
| `UserManager` | Stores local users and roles |
| `ProcessManager` | Allocates fake PIDs and tracks simulated processes |
| `ServiceManager` | Tracks services and status transitions |
| `Registry` | Stores registry-like key/value entries |
| `PackageManager` | Provides `winget`-like package catalog and install state |
| `HttpControlServer` | Exposes `/health`, `/exec`, `/fs`, `/stats`, `/save` |
| `JsonUtil` | Small JSON writer to avoid dependencies |

---

## Shell flow

```text
Input line
  ↓
CommandShell.execute()
  ↓
Parse redirect operator: > or >>
  ↓
Tokenize quoted arguments
  ↓
Switch on command name
  ↓
Call subsystem
  ↓
Return CommandResult(exitCode, output)
```

The shell keeps session-specific state:

- Current working directory
- Current user
- Command history

The underlying OS state is shared across commands and can be saved to disk.

---

## Filesystem model

The filesystem is a tree of `VNode` objects.

```text
C:\
├── Windows\
│   └── System32\
├── Users\
│   └── Administrator\
│       └── README.txt
├── Program Files\
└── Temp\
```

Each `VNode` is either:

- Directory: has children
- File: has string content

Each node tracks:

- Name
- Type
- Content if file
- Children if directory
- Attributes
- Created timestamp
- Updated timestamp

Path handling supports:

- Absolute paths: `C:\Demo\a.txt`
- Relative paths: `a.txt`
- Parent navigation: `..\a.txt`
- `/` or `\` separators
- Case-insensitive child lookup

---

## Registry model

The registry is implemented as:

```text
Map<RegistryKey, Map<ValueName, Value>>
```

Examples:

```text
HKLM\Software\MiniWindows
    Version = 1.0

HKCU\Environment
    Path = C:\Windows\System32;C:\Program Files\MiniWindows\bin
```

Supported commands:

```cmd
reg query HKLM\Software\MiniWindows
reg set HKCU\Software\Demo Enabled true
reg get HKCU\Software\Demo Enabled
reg delete HKCU\Software\Demo Enabled
```

---

## Process model

`ProcessManager` simulates a process table.

Each process contains:

- PID
- Image name
- User
- Status
- Start timestamp

Default processes:

- `System`
- `explorer.exe`
- `services.exe`

The process model does not execute binaries. It is metadata-only and intended for system design demos.

---

## Service model

`ServiceManager` maintains services and their status.

Default services:

- `eventlog`
- `spooler`
- `wuauserv`
- `winrm`

Starting a service marks it as `RUNNING` and creates a corresponding fake process.

---

## Package manager model

`PackageManager` simulates `winget`.

It includes:

- Package catalog
- Installed package set
- Update flag

Example packages:

- `git`
- `curl`
- `vim`
- `jdk`
- `powershell`

---

## Persistence

The full `MiniWindowsOS` object graph is serialized to:

```text
data/mini-windows-state.bin
```

This includes:

- Filesystem
- Users
- Registry
- Processes
- Services
- Packages

On startup, `MiniWindowsOS.load(dataDir)` restores the previous state if the file exists.

---

## HTTP architecture

```text
Client
  ↓
HttpControlServer
  ├── GET  /health
  ├── POST /exec
  ├── GET  /fs?path=...
  ├── GET  /stats
  └── POST /save
      ↓
CommandShell / MiniWindowsOS
```

The HTTP API uses Java's built-in `com.sun.net.httpserver.HttpServer`, so no external web framework is required.

---

## Testing strategy

### Unit tests

Custom test runner:

```text
TestRunner
├── FileSystemTest
├── ShellCommandTest
├── SystemManagersTest
└── PersistenceTest
```

### Full test

`scripts/full-test.sh` validates:

- Build
- Unit tests
- Server startup
- HTTP command execution
- Filesystem operations
- Readonly attributes
- User switching
- Registry
- Services
- Packages
- Processes
- Persistence after restart
- Invalid command handling

---

## Design tradeoffs

### Why serialized object persistence?

It keeps the project dependency-free and easy to understand. A production system would use a structured storage format and migration support.

### Why simulated processes?

Running real OS processes would make the project platform-dependent and unsafe. Simulated processes demonstrate process-table concepts without side effects.

### Why no ACL model?

Windows ACLs are complex. This project focuses on architecture readability. A future version could add owner/group/permission checks.

### Why HTTP instead of real WinRM?

HTTP makes the project easy to test with `curl` and avoids implementing a complex remote management protocol.

---

## Possible extensions

- Add PowerShell-style pipeline support
- Add environment variables
- Add ACL-style permissions
- Add event log querying
- Add scheduled tasks
- Add INI/config parser
- Add real file export/import
- Add JSON-based persistence instead of Java serialization
- Add tab completion in shell
- Add a small GUI dashboard
