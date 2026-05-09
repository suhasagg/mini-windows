# Mini Windows Java

A dependency-free Java implementation of a **Windows-like operating system simulator**.

This is not a real bootable OS. It models familiar Windows concepts in user-space Java:

- Virtual `C:` drive
- CMD-like shell
- Files and directories
- File attributes such as `readonly`
- Users and sessions
- Fake process table
- Service Control Manager-like commands
- Registry-like key/value store
- `winget`-like package manager
- State persistence
- HTTP control API
- Plain `javac` build scripts
- Unit tests and full end-to-end test script

---

## 1. Architecture

```text
                        ┌──────────────────────────┐
                        │      CLI / HTTP API       │
                        │  shell, /exec, /fs, stats │
                        └─────────────┬────────────┘
                                      │
                                      ▼
                        ┌──────────────────────────┐
                        │      CommandShell         │
                        │ parse + dispatch commands │
                        └─────────────┬────────────┘
                                      │
       ┌──────────────────────────────┼──────────────────────────────┐
       ▼                              ▼                              ▼
┌──────────────┐              ┌──────────────┐              ┌──────────────┐
│ Virtual FS   │              │ User/Process │              │ Registry     │
│ C: drive     │              │ Service mgr  │              │ HKLM / HKCU   │
│ files/dirs   │              │ fake PIDs    │              │ key-values    │
└──────┬───────┘              └──────┬───────┘              └──────┬───────┘
       │                             │                             │
       └─────────────────────────────┼─────────────────────────────┘
                                     ▼
                         ┌──────────────────────┐
                         │  MiniWindowsOS state  │
                         │ serialized persistence│
                         └──────────────────────┘
```

---

## 2. Implemented Windows-like concepts

| Windows concept | Implemented class / command |
|---|---|
| `C:` drive | `VirtualFileSystem` |
| Directories and files | `mkdir`, `dir`, `type`, `copy`, `move`, `del` |
| Current working directory | `CommandShell.cwd` |
| CMD-like shell | `CommandShell` |
| Users | `UserManager`, `useradd`, `users`, `su`, `whoami` |
| Process table | `ProcessManager`, `tasklist`, `start`, `taskkill` |
| Services | `ServiceManager`, `sc query/start/stop` |
| Registry | `Registry`, `reg query/set/get/delete` |
| Package manager | `PackageManager`, `winget update/search/install/list` |
| File attributes | `attrib +readonly`, `attrib -readonly` |
| Persistence | `MiniWindowsOS.save/load` |
| HTTP management | `HttpControlServer` |

---

## 3. Requirements

- Java 17+
- Bash shell
- `curl` for full HTTP tests

No Maven or Gradle is required.

Check Java:

```bash
java -version
javac -version
```

---

## 4. Build

```bash
./scripts/build.sh
```

This creates:

```text
build/mini-windows.jar
```

---

## 5. Run unit tests

```bash
./scripts/test.sh
```

Expected output:

```text
[PASS] FileSystemTest
[PASS] ShellCommandTest
[PASS] SystemManagersTest
[PASS] PersistenceTest
All tests passed.
```

---

## 6. Run full end-to-end test

```bash
./scripts/full-test.sh
```

It validates:

- Build
- Unit tests
- HTTP server boot
- `/health`, `/exec`, `/fs`, `/stats`
- File operations
- User operations
- Registry operations
- Service operations
- Package operations
- Process operations
- Persistence after restart
- Error handling

---

## 7. Run interactive shell

```bash
./scripts/run-shell.sh
```

Example:

```cmd
Mini Windows [Version 1.0.0-java]
Type help for commands. Type exit to quit.
C:\Users\Administrator> mkdir C:\Demo
C:\Users\Administrator> cd C:\Demo
C:\Demo> echo hello windows > hello.txt
C:\Demo> type hello.txt
hello windows
```

---

## 8. Run HTTP server

```bash
PORT=8080 ./scripts/run-server.sh
```

Health check:

```bash
curl -s http://localhost:8080/health
```

Execute command:

```bash
curl -s -X POST http://localhost:8080/exec --data 'ver'
```

Create and read a file:

```bash
curl -s -X POST http://localhost:8080/exec --data 'mkdir C:\Demo'
curl -s -X POST http://localhost:8080/exec --data 'echo hello > C:\Demo\hello.txt'
curl -s -X POST http://localhost:8080/exec --data 'type C:\Demo\hello.txt'
```

Read through filesystem endpoint:

```bash
curl -s 'http://localhost:8080/fs?path=C:%5CDemo%5Chello.txt'
```

---

## 9. Command examples

### Filesystem

```cmd
pwd
mkdir C:\Projects\App
cd C:\Projects\App
echo hello world > readme.txt
type readme.txt
copy readme.txt readme-copy.txt
move readme-copy.txt moved.txt
dir
tree C:\Projects
del moved.txt
```

### Attributes

```cmd
attrib +readonly readme.txt
del readme.txt
attrib -readonly readme.txt
del readme.txt
```

### Users

```cmd
users
useradd alice admin
su alice
whoami
```

### Registry

```cmd
reg query HKLM\Software\MiniWindows
reg set HKCU\Software\Demo Enabled true
reg get HKCU\Software\Demo Enabled
reg delete HKCU\Software\Demo Enabled
```

### Services

```cmd
sc query
sc query spooler
sc start spooler
sc stop spooler
```

### Packages

```cmd
winget update
winget search git
winget install git
winget list
winget uninstall git
```

### Processes

```cmd
tasklist
start notepad.exe
tasklist
taskkill 103
```

---

## 10. Source code map

```text
src/main/java/com/example/miniwindows
├── Main.java
├── core
│   ├── MiniWindowsOS.java
│   ├── PackageManager.java
│   ├── ProcessManager.java
│   ├── Registry.java
│   ├── ServiceManager.java
│   └── UserManager.java
├── fs
│   ├── FileSystemException.java
│   ├── VNode.java
│   └── VirtualFileSystem.java
├── server
│   └── HttpControlServer.java
├── shell
│   ├── CommandResult.java
│   └── CommandShell.java
└── util
    └── JsonUtil.java
```

---

## 11. Limitations

- No kernel
- No bootloader
- No real Windows APIs
- No real NTFS
- No real ACL security model
- No real process isolation
- No executable loading
- No real service supervisor
- No real registry hive format
- No networking stack except the Java HTTP demo server
- No PowerShell parser


---

## 12. Clean generated data

```bash
rm -rf build data data-demo
```
