# ClipBridge — LAN Clipboard Sharing

Copy text on one computer and paste it on another over the local network (LAN / Wi-Fi).
A Java Swing desktop application built as a Java course project (Roll No. 263).

**Download:** [ClipBridge-Setup-1.0.0.exe](https://github.com/tanishasingh27/ClipBridge/releases/latest) (Windows installer, ~2 MB)

## Features

- **Host or Join**: one computer hosts the server; others join with its IP address and port (default `5050`)
- **Send text or clipboard**: type, paste, or send whatever is copied (Ctrl+C) with one click
- **Auto-copy on receive**: received text goes straight into the clipboard, so just press Ctrl+V
- **Send to everyone or to one user**: choose the receiver from the "Send to" list
- **Multiple clients**: any number of computers can be connected at once
- **Online users list** and a **server log** on the host
- **Desktop notifications** when a clip arrives
- **History**: every sent and received clip is saved with sender, receiver and time; double-click an item to copy it again
- **Error handling**: wrong IP, server not running, port in use, duplicate or empty names, invalid port, and server shutdown are all reported with clear messages

## Java concepts used

| Concept | Where |
|---|---|
| OOP (classes, inheritance, interface, encapsulation, enum) | `Message`, `ClientListener`, `ClipServer`/`ClientHandler extends Thread`, windows `extends JFrame` |
| Socket programming (TCP) | `ServerSocket` in `ClipServer`, `Socket` in `ClipClient` |
| Multithreading and synchronization | One thread per client, reader thread on each client, `synchronized` methods |
| Collections and generics | `LinkedHashMap` for online users, `ArrayList` for history and user lists |
| Serialization | `Message implements Serializable`, sent with `ObjectOutputStream`/`ObjectInputStream` |
| File handling | History saved to and loaded from a `.dat` file (`HistoryStore`) |
| Exception handling | try/catch, multi-catch, `finally`, try-with-resources |
| Swing GUI and event handling | `JFrame`, `JList`, `JComboBox`, listeners, adapter classes, `SwingUtilities.invokeLater` |
| AWT clipboard and system tray | `Toolkit.getSystemClipboard()`, `TrayIcon` |

## How it works

```
 Client (Laptop A)                                Client (Laptop B)
 ClientWindow + ClipClient                        ClientWindow + ClipClient
          │                                                ▲
          │  Message (serialized object over TCP)          │
          ▼                                                │
   ┌──────────────────────── ClipServer (port 5050) ───────┴───┐
   │  one ClientHandler thread per connected client            │
   │  online users kept in a LinkedHashMap                     │
   │  routeClip(): forward to everyone or to one chosen user   │
   └───────────────────────────────────────────────────────────┘
```

1. The sender's text is wrapped in a `Message` object and written to the socket.
2. On the server, that client's `ClientHandler` thread reads it and calls `routeClip()`.
3. The server forwards it to everyone (except the sender) or to the chosen user.
4. The receiver's reader thread gets the message; the window shows it, copies it to the clipboard, adds it to history and shows a notification.

## Project structure

```
ClipBridge/
├── src/clipbridge/
│   ├── ClipBridge.java        main() entry point, logo, colours, shared UI helpers
│   ├── StartWindow.java       first screen: name, IP, port, Host / Join
│   ├── ServerWindow.java      host screen: IP to share, online users, server log
│   ├── ClientWindow.java      main screen: send, receive, history, online users
│   ├── ClipServer.java        server: accepts clients, keeps user list, routes clips
│   ├── ClientHandler.java     server side: one thread per connected client
│   ├── ClipClient.java        client side: connects to the server, sends and receives
│   ├── ClientListener.java    interface: events from ClipClient to the window
│   ├── Message.java           the serializable message sent over the network
│   ├── HistoryStore.java      saves and loads clip history to a file
│   └── logo.png               logo used inside the app
├── resources/                 logo.png, clipbridge.ico (application icon)
├── build.bat                  compile and create dist\ClipBridge.jar
├── run.bat                    run the app from the jar
├── make-small-exe.bat         build the small Windows installer (Launch4j + Inno Setup)
├── launch4j.xml               Launch4j config: wraps the jar into ClipBridge.exe
├── ClipBridge-setup.iss       Inno Setup script for the installer
├── make-installer.bat         alternative: self-contained installer with jpackage (larger, includes Java)
└── README.md
```

## Requirements

- Windows 10/11
- **Java 21 or newer** (JDK to build; JRE or JDK to run)
- For the small installer: [Launch4j 3.50](https://launch4j.sourceforge.net/) and [Inno Setup](https://jrsoftware.org/isdl.php)

## Build and run

Open **cmd** in the project folder:

```
build.bat
run.bat
```

`build.bat` compiles the code into `out\` and creates `dist\ClipBridge.jar`. Run `run.bat` twice to open two instances on one PC.

## Create the installer

```
make-small-exe.bat
```

Output:
- `exe\ClipBridge.exe` — the application
- `installer\ClipBridge-Setup-1.0.0.exe` — the installer (~2 MB), creates Start menu and optional desktop shortcuts

The app uses the Java already installed on the PC. If Java 21+ is not found, it shows a message with a download link.

`make-installer.bat` is an alternative that uses `jpackage` (needs WiX Toolset 3.14) and bundles Java inside, so it works without Java installed but the installer is much larger.

## Usage

**On one PC (two instances):**
1. Window 1: enter a name, e.g. `Tanisha` → **Host a Session**. The server window and a client window open.
2. Window 2: name `Riya`, IP `localhost`, port `5050` → **Join Session**.
3. Copy some text (Ctrl+C) → click **Send My Clipboard** → the other window gets a notification and the text is in its clipboard → press Ctrl+V anywhere.

**On two PCs:**
1. Connect both PCs to the **same Wi-Fi or mobile hotspot**.
2. PC 1 clicks **Host a Session**; the server window shows its IP, e.g. `192.168.1.5`.
3. If Windows Firewall asks, tick **Private networks** → **Allow access**.
4. PC 2 enters that IP and port `5050` → **Join Session**.

## Troubleshooting

| Problem | Fix |
|---|---|
| "Timed out" when joining | Check the IP and that both PCs are on the same network. Some college/office Wi-Fi blocks device-to-device traffic; use a mobile hotspot. |
| "Port already in use" | Another program (or another ClipBridge host) is using port 5050. Close it, or use another port (1024–65535) on both host and clients. |
| "Username already in use" | Names are not case-sensitive (`Riya` = `riya`). Pick another name. |
| App does not start after install | Install Java 21 or newer and try again. |

## History file

Saved per user at `C:\Users\<you>\ClipBridge\history_<name>.dat` (newest 200 clips). **Clear History** in the app empties it.

## Limitations and future scope

- Text only → support images and files
- Server IP must be typed → auto-discover the host with a UDP broadcast
- No encryption → use SSL sockets
- History in a local file → store it in a database with JDBC
- LAN only → a public server for use over the internet

## Author

Tanisha — Roll No. 263
