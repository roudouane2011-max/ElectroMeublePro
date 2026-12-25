; ============================================================
; ElectroMeublePro - Modern Windows Installer (Inno Setup 7)
; Publisher: EL GOLEA DEV (El Meniaa, Algeria)
; All-in-One: Backend Windows Service, Desktop App & Cloudflare Tunnel
; ============================================================

#define MyAppName "ElectroMeublePro"
#define MyAppTitle "ElectroMeuble Pro"
#define MyAppVersion "1.0.0"
#define MyAppPublisher "EL GOLEA DEV"
#define MyAppExeName "ElectroMeublePro.exe"
#define MyAppServiceExe "ElectroMeubleService.exe"
#define SourceDir "package"

[Setup]
AppId={{9C2B6F4D-0F3E-5B8C-C7D2-E5F6A7B8C9D0}
AppName={#MyAppTitle}
AppVersion={#MyAppVersion}
AppVerName={#MyAppTitle} {#MyAppVersion}
AppPublisher={#MyAppPublisher}

DefaultDirName={autopf}\{#MyAppName}
DefaultGroupName={#MyAppTitle}
DisableProgramGroupPage=yes

ArchitecturesInstallIn64BitMode=x64compatible
ArchitecturesAllowed=x64compatible

WizardStyle=modern
WizardSizePercent=120,120
PrivilegesRequired=admin

OutputDir=Output
OutputBaseFilename=ElectroMeublePro-Setup-1.0.0
Compression=lzma2/normal
SolidCompression=yes

Uninstallable=yes
UninstallDisplayIcon={app}\app.ico
CloseApplications=yes
RestartApplications=no

SetupLogging=yes
SetupIconFile=assets\ElectroMeublePro.ico
ShowLanguageDialog=yes
UsedUserAreasWarning=no

[Languages]
Name: "arabic"; MessagesFile: "compiler:Languages\Arabic.isl"
Name: "french"; MessagesFile: "compiler:Languages\French.isl"

[CustomMessages]
arabic.TypeFull=التثبيت الكامل (الخادم المركزي، تطبيق سطح المكتب، والنفق السحابي) - موصى به
french.TypeFull=Installation complète (Serveur central, Client Desktop et Tunnel Cloudflare) - Recommandé

arabic.TypeClient=محطة نقطة بيع فقط (واجهة سطح المكتب - ترتبط بالخادم المركزي عبر الشبكة)
french.TypeClient=Poste Caisse uniquement (Client Desktop - Connexion réseau au serveur central)

arabic.TypeServer=خادم رئيسي فقط (خدمة النظام الخلفية وقواعد البيانات والنفق السحابي)
french.TypeServer=Serveur principal uniquement (Service d'arrière-plan, API et Tunnel)

arabic.CompDesktop=تطبيق ElectroMeuble Pro لسطح المكتب وإدارة المبيعات والأقساط (Desktop Client)
french.CompDesktop=Application ElectroMeuble Pro — Interface de caisse et crédits (Client Desktop)

arabic.CompServer=خادم ElectroMeuble Pro وخدمة الويندوز — (Spring Boot API + Windows Service Port 8085)
french.CompServer=Serveur ElectroMeuble Pro & Service Windows — (Spring Boot API Port 8085)

arabic.CompTunnel=أداة النفق السحابي للوصول عن بُعد وتطبيق الأندرويد (Cloudflare Tunnel)
french.CompTunnel=Outil de Tunnel Cloudflare pour accès distant et application Android

arabic.CompJre=بيئة تشغيل Java 21 JRE المحمولة (لتشغيل الخادم والتطبيق)
french.CompJre=Environnement Java 21 JRE portable inclus

arabic.CompData=مجلدات النظام وسجلات التشغيل وقوالب الفواتير والنسخ الاحتياطي
french.CompData=Dossiers système, modèles de factures et sauvegardes

arabic.TaskDesktopIcon=إنشاء اختصار لتطبيق سطح المكتب
french.TaskDesktopIcon=Créer un raccourci Desktop sur le Bureau

arabic.TaskAutoStart=تشغيل خدمة الخادم تلقائياً مع بدء تشغيل الحاسوب
french.TaskAutoStart=Démarrer automatiquement le service au démarrage de Windows

arabic.GroupShortcuts=اختصارات سطح المكتب:
french.GroupShortcuts=Raccourcis sur le Bureau :

arabic.LaunchApp=تشغيل {#MyAppTitle} الآن
french.LaunchApp=Lancer {#MyAppTitle} maintenant

arabic.ConfiguringService=جاري تسجيل وإعداد خدمة الخادم (ElectroMeubleProBackend)...
french.ConfiguringService=Enregistrement du service Windows ElectroMeubleProBackend...

arabic.StartingService=جاري تشغيل خدمة ElectroMeuble Pro في الخلفية...
french.StartingService=Démarrage du service ElectroMeuble Pro en arrière-plan...

[Types]
Name: "full"; Description: "{cm:TypeFull}"; Flags: iscustom
Name: "client"; Description: "{cm:TypeClient}"
Name: "server"; Description: "{cm:TypeServer}"

[Components]
Name: "desktop"; Description: "{cm:CompDesktop}"; Types: full client
Name: "server"; Description: "{cm:CompServer}"; Types: full server
Name: "tunnel"; Description: "{cm:CompTunnel}"; Types: full server
Name: "jre"; Description: "{cm:CompJre}"; Types: full client server
Name: "data"; Description: "{cm:CompData}"; Types: full server client

[Tasks]
Name: "desktopicon"; Description: "{cm:TaskDesktopIcon}"; GroupDescription: "{cm:GroupShortcuts}"; Components: desktop
Name: "autostart"; Description: "{cm:TaskAutoStart}"; GroupDescription: "{cm:GroupShortcuts}"; Components: server

[InstallDelete]
Type: files; Name: "{autodesktop}\ElectroMeuble Pro - النفق السحابي.lnk"
Type: files; Name: "{autodesktop}\ElectroMeuble Pro - مصمم الفواتير والضمان.url"
Type: files; Name: "{autodesktop}\ElectroMeuble Pro - مصمم الفواتير والضمان.lnk"
Type: files; Name: "{commondesktop}\ElectroMeuble Pro - النفق السحابي.lnk"
Type: files; Name: "{commondesktop}\ElectroMeuble Pro - مصمم الفواتير والضمان.url"
Type: files; Name: "{commondesktop}\ElectroMeuble Pro - مصمم الفواتير والضمان.lnk"
Type: files; Name: "{userdesktop}\ElectroMeuble Pro - النفق السحابي.lnk"
Type: files; Name: "{userdesktop}\ElectroMeuble Pro - مصمم الفواتير والضمان.url"
Type: files; Name: "{userdesktop}\ElectroMeuble Pro - مصمم الفواتير والضمان.lnk"

[Dirs]
Name: "{app}\logs"; Permissions: users-modify; Components: data
Name: "{app}\backups"; Permissions: users-modify; Components: data
Name: "{app}\tools\tunnel"; Permissions: users-modify; Components: tunnel

[Files]
; --- Shared Resources ---
Source: "{#SourceDir}\app.ico"; DestDir: "{app}"; Flags: ignoreversion

; --- Desktop Application Binaries ---
Source: "{#SourceDir}\desktop\*"; DestDir: "{app}\desktop"; Components: desktop; Flags: ignoreversion recursesubdirs createallsubdirs

; --- Server Backend JAR & WinSW Engine ---
Source: "{#SourceDir}\server\*"; DestDir: "{app}\server"; Components: server; Flags: ignoreversion recursesubdirs createallsubdirs
Source: "{#SourceDir}\retail-backend-1.0.0-SNAPSHOT.jar"; DestDir: "{app}\server"; DestName: "electromeuble-backend.jar"; Components: server; Flags: ignoreversion

; --- Cloudflare Tunnel Tool & Launchers ---
Source: "..\tools\tunnel\cloudflared.exe"; DestDir: "{app}\tools\tunnel"; Components: tunnel; Flags: ignoreversion skipifsourcedoesntexist
Source: "..\start-online-tunnel.bat"; DestDir: "{app}"; Components: tunnel; Flags: ignoreversion
Source: "..\start-online-tunnel.ps1"; DestDir: "{app}"; Components: tunnel; Flags: ignoreversion

; --- Embedded Java 21 JRE Runtime ---
Source: "{#SourceDir}\jre\*"; DestDir: "{app}\jre"; Components: jre; Flags: ignoreversion recursesubdirs createallsubdirs skipifsourcedoesntexist

[Icons]
; Main Desktop App Shortcut (Only official single desktop icon)
Name: "{autoprograms}\{#MyAppTitle}"; Filename: "{app}\desktop\{#MyAppExeName}"; WorkingDir: "{app}\desktop"; IconFilename: "{app}\app.ico"; Components: desktop
Name: "{autodesktop}\{#MyAppTitle}"; Filename: "{app}\desktop\{#MyAppExeName}"; WorkingDir: "{app}\desktop"; IconFilename: "{app}\app.ico"; Components: desktop; Tasks: desktopicon

[Run]
; Windows Firewall rule for Backend port 8085 (allows multi-PC client connections)
Filename: "netsh.exe"; Parameters: "advfirewall firewall add rule name=""ElectroMeuble Pro Server (Port 8085)"" dir=in action=allow protocol=TCP localport=8085"; Flags: runhidden; Components: server

; Install & Start Windows Service
Filename: "{app}\server\{#MyAppServiceExe}"; Parameters: "install"; StatusMsg: "{cm:ConfiguringService}"; Components: server; Flags: runhidden waituntilterminated
Filename: "{app}\server\{#MyAppServiceExe}"; Parameters: "start"; StatusMsg: "{cm:StartingService}"; Components: server; Flags: runhidden waituntilterminated
Filename: "net.exe"; Parameters: "start ElectroMeubleProBackend"; StatusMsg: "{cm:StartingService}"; Components: server; Flags: runhidden waituntilterminated

; Launch Desktop App
Filename: "{app}\desktop\{#MyAppExeName}"; Description: "{cm:LaunchApp}"; WorkingDir: "{app}\desktop"; Components: desktop; Flags: nowait postinstall skipifsilent

[UninstallRun]
Filename: "netsh.exe"; Parameters: "advfirewall firewall delete rule name=""ElectroMeuble Pro Server (Port 8085)"""; Flags: runhidden; Components: server
Filename: "{app}\server\{#MyAppServiceExe}"; Parameters: "stop"; Flags: runhidden waituntilterminated; RunOnceId: "StopService"
Filename: "{app}\server\{#MyAppServiceExe}"; Parameters: "uninstall"; Flags: runhidden waituntilterminated; RunOnceId: "UninstallService"
Filename: "net.exe"; Parameters: "stop ElectroMeubleProBackend"; Flags: runhidden waituntilterminated; RunOnceId: "StopNetService"
Filename: "taskkill.exe"; Parameters: "/F /IM cloudflared.exe /T"; Flags: runhidden waituntilterminated; RunOnceId: "StopTunnel"

[UninstallDelete]
Type: filesandordirs; Name: "{app}\logs"
Type: filesandordirs; Name: "{app}\server"
Type: filesandordirs; Name: "{app}\desktop"
Type: filesandordirs; Name: "{app}\tools"

[Code]
procedure StopServicesAndProcesses();
var
  ResultCode: Integer;
begin
  Exec('net.exe', 'stop ElectroMeubleProBackend', '', SW_HIDE, ewWaitUntilTerminated, ResultCode);
  Exec('taskkill.exe', '/F /IM ElectroMeubleService.exe /T', '', SW_HIDE, ewWaitUntilTerminated, ResultCode);
  Exec('taskkill.exe', '/F /IM cloudflared.exe /T', '', SW_HIDE, ewWaitUntilTerminated, ResultCode);
  Sleep(1000);
end;

function InitializeSetup(): Boolean;
begin
  StopServicesAndProcesses();
  Result := True;
end;

procedure CurStepChanged(CurStep: TSetupStep);
begin
  if CurStep = ssInstall then
  begin
    StopServicesAndProcesses();
  end;
end;
