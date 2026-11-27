# ClipBridge — LAN Clipboard Sharing (Roll No. 263)

Copy text on one computer and get it on another computer's clipboard over the LAN.

## Folder layout
```
ClipBridge/
├── src/clipbridge/          ← all Java code (+ logo.png used inside the app)
├── resources/               ← logo.png, clipbridge.ico (icon for the .exe)
├── build.bat                ← compile + make dist\ClipBridge.jar
├── run.bat                  ← run the app
├── make-installer.bat       ← make installer\ClipBridge-1.0.0.exe
├── README.md                ← this file
└── VIVA_NOTES.md            ← explanation of everything for the viva
```

## 1. One-time setup (tonight)
1. Extract the zip to a simple path, e.g. `D:\ClipBridge` (no spaces is safest).
2. **VS Code:** open the folder (File → Open Folder). Install the extension **"Extension Pack for Java"** (Microsoft) when VS Code suggests it — this gives colour/IntelliSense. You don't need VS Code to build; the .bat files do it.
3. **WiX Toolset 3.14** (needed only for the .exe installer):
   - Download `wix314.exe` from https://github.com/wixtoolset/wix3/releases → install.
   - Close and reopen cmd, then check: `candle -?` should print help.

## 2. Build and run
Open **cmd** in the folder (type `cmd` in File Explorer's address bar → Enter):
```
build.bat
run.bat
```
Run `run.bat` twice to get two windows on one PC.

## 3. Make the installer
```
make-installer.bat
```
Output: `installer\ClipBridge-1.0.0.exe` → double-click → install → open **ClipBridge** from Start menu/desktop.
If WiX is missing it still makes `installer\ClipBridge\ClipBridge.exe` (portable, no install needed).

**Test the INSTALLED app before the review** (the PDF requires this).

## 4. Demo script
**One PC (two instances):**
1. Window 1: name `Archit` → **Host a Session**. Server window + your client window open.
2. Window 2: name `Rahul`, IP `localhost` → **Join Session**.
3. In Notepad copy some text (Ctrl+C) → in Rahul's window click **Send My Clipboard** → Archit gets a notification, text is auto-copied → Ctrl+V in Notepad. 
4. Show: Send to a specific user, History (double-click copies), Online list, Server log.
5. Error handling: Join with wrong IP / a name already used / empty name / port `abc`. Stop server → clients show "Disconnected".
6. Close and reopen → history is still there (saved file).

**Two PCs:**
1. Both on the **same Wi-Fi / hotspot**. PC-1 clicks **Host**; the server window shows its IP (e.g. `192.168.1.5`).
2. When Windows Firewall asks → tick **Private networks** → **Allow access**.
3. PC-2 enters that IP → **Join**.
4. If it times out: college Wi-Fi often blocks device-to-device traffic → use a **mobile hotspot** for both laptops.

## History file
`C:\Users\<you>\ClipBridge\history_<name>.dat`
