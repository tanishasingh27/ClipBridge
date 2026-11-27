; Inno Setup script: packs exe\ClipBridge.exe into a small Windows installer

[Setup]
AppId={{8F2C6A1E-4B7D-4E39-9C1A-2D5B7E0C3F41}
AppName=ClipBridge
AppVersion=1.0.0
AppPublisher=Tanisha - Roll 263
DefaultDirName={autopf}\ClipBridge
DefaultGroupName=ClipBridge
DisableProgramGroupPage=yes
PrivilegesRequired=lowest
OutputDir=installer
OutputBaseFilename=ClipBridge-Setup-1.0.0
SetupIconFile=resources\clipbridge.ico
UninstallDisplayIcon={app}\ClipBridge.exe
Compression=lzma2
SolidCompression=yes
WizardStyle=modern

[Tasks]
Name: "desktopicon"; Description: "Create a desktop shortcut"; GroupDescription: "Additional shortcuts:"

[Files]
Source: "exe\ClipBridge.exe"; DestDir: "{app}"; Flags: ignoreversion

[Icons]
Name: "{group}\ClipBridge"; Filename: "{app}\ClipBridge.exe"
Name: "{group}\Uninstall ClipBridge"; Filename: "{uninstallexe}"
Name: "{autodesktop}\ClipBridge"; Filename: "{app}\ClipBridge.exe"; Tasks: desktopicon

[Run]
Filename: "{app}\ClipBridge.exe"; Description: "Launch ClipBridge"; Flags: nowait postinstall skipifsilent
