using System;
using System.Diagnostics;
using System.IO;
using System.Net;
using System.Threading;
using System.Windows.Forms;

namespace ElectroMeublePro.Launcher
{
    static class Program
    {
        private const string AppTitle = "ElectroMeuble Pro";

        [STAThread]
        static void Main()
        {
            try
            {
                string baseDir = AppDomain.CurrentDomain.BaseDirectory;
                // If running from {app}\desktop, root is ..\
                string rootDir = baseDir;
                if (Directory.Exists(Path.Combine(baseDir, "..", "server")))
                {
                    rootDir = Path.GetFullPath(Path.Combine(baseDir, ".."));
                }

                // Determine target server URL (local or central server IP for multi-computer setups)
                string baseUrl = GetConfiguredBaseUrl(baseDir, rootDir);
                bool isLocal = IsLocalServer(baseUrl);

                // 1. If local workstation server, ensure local backend is running
                if (isLocal && !IsBackendRunning(baseUrl))
                {
                    StartBackend(rootDir, baseUrl);
                }

                // 2. Locate Java Runtime
                string javaExe = FindJava(rootDir);
                if (string.IsNullOrEmpty(javaExe))
                {
                    MessageBox.Show(
                        "لم يتم العثور على بيئة تشغيل Java (JRE 21+).\nيرجى التأكد من تثبيت Java أو استخدام حزمة التثبيت الكاملة.",
                        AppTitle,
                        MessageBoxButtons.OK,
                        MessageBoxIcon.Error
                    );
                    return;
                }

                // 3. Locate Desktop JAR
                string desktopJar = FindDesktopJar(baseDir, rootDir);
                if (string.IsNullOrEmpty(desktopJar))
                {
                    MessageBox.Show(
                        "تعذر العثور على ملف تطبيق الواجهة المكتبية (electromeuble-desktop.jar).",
                        AppTitle,
                        MessageBoxButtons.OK,
                        MessageBoxIcon.Error
                    );
                    return;
                }

                // 4. Launch Desktop App with javaw (no console) pointing to configured base URL
                ProcessStartInfo psi = new ProcessStartInfo
                {
                    FileName = javaExe,
                    Arguments = string.Format("-Xms128m -Xmx768m -Dfile.encoding=UTF-8 -Dapi.base.url=\"{0}\" -jar \"{1}\"", baseUrl, desktopJar),
                    WorkingDirectory = Path.GetDirectoryName(desktopJar),
                    UseShellExecute = false,
                    CreateNoWindow = true
                };
                psi.EnvironmentVariables["API_BASE_URL"] = baseUrl;

                Process.Start(psi);
            }
            catch (Exception ex)
            {
                MessageBox.Show(
                    "حدث خطأ أثناء تشغيل ElectroMeuble Pro:\n" + ex.Message,
                    AppTitle,
                    MessageBoxButtons.OK,
                    MessageBoxIcon.Error
                );
            }
        }

        private static string GetConfiguredBaseUrl(string baseDir, string rootDir)
        {
            // 1. %LOCALAPPDATA%\ElectroMeublePro\server.conf
            try
            {
                string localApp = Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData);
                string confFile = Path.Combine(localApp, "ElectroMeublePro", "server.conf");
                if (File.Exists(confFile))
                {
                    string content = File.ReadAllText(confFile).Trim();
                    if (!string.IsNullOrEmpty(content)) return NormalizeUrl(content);
                }
            }
            catch { }

            // 2. {app}\desktop\server.conf or {app}\server.conf
            try
            {
                string confFile = Path.Combine(baseDir, "server.conf");
                if (File.Exists(confFile))
                {
                    string content = File.ReadAllText(confFile).Trim();
                    if (!string.IsNullOrEmpty(content)) return NormalizeUrl(content);
                }
                confFile = Path.Combine(rootDir, "server.conf");
                if (File.Exists(confFile))
                {
                    string content = File.ReadAllText(confFile).Trim();
                    if (!string.IsNullOrEmpty(content)) return NormalizeUrl(content);
                }
            }
            catch { }

            // 3. Environment variable
            string envUrl = Environment.GetEnvironmentVariable("API_BASE_URL");
            if (!string.IsNullOrEmpty(envUrl)) return NormalizeUrl(envUrl);

            return "http://localhost:8085";
        }

        private static string NormalizeUrl(string input)
        {
            string s = input.Trim();
            if (!s.StartsWith("http://", StringComparison.OrdinalIgnoreCase) &&
                !s.StartsWith("https://", StringComparison.OrdinalIgnoreCase))
            {
                s = "http://" + s;
            }
            // If port missing, default to 8085
            int schemeIdx = s.IndexOf("://");
            string hostPart = schemeIdx >= 0 ? s.Substring(schemeIdx + 3) : s;
            if (!hostPart.Contains(":") && !hostPart.Contains("/"))
            {
                s += ":8085";
            }
            if (s.EndsWith("/")) s = s.Substring(0, s.Length - 1);
            return s;
        }

        private static bool IsLocalServer(string url)
        {
            if (string.IsNullOrEmpty(url)) return true;
            string lower = url.ToLowerInvariant();
            return lower.Contains("localhost") || lower.Contains("127.0.0.1");
        }

        private static bool IsBackendRunning(string baseUrl)
        {
            try
            {
                string health = baseUrl.TrimEnd('/') + "/actuator/health";
                HttpWebRequest req = (HttpWebRequest)WebRequest.Create(health);
                req.Timeout = 1800;
                req.Method = "GET";
                using (HttpWebResponse resp = (HttpWebResponse)req.GetResponse())
                {
                    return resp.StatusCode == HttpStatusCode.OK;
                }
            }
            catch
            {
                return false;
            }
        }

        private static void StartBackend(string rootDir, string baseUrl)
        {
            // Try Windows Service first
            try
            {
                Process netStart = Process.Start(new ProcessStartInfo
                {
                    FileName = "net.exe",
                    Arguments = "start ElectroMeubleProBackend",
                    CreateNoWindow = true,
                    UseShellExecute = false
                });
                netStart.WaitForExit(3000);
            }
            catch { }

            // If still not running, try jar directly
            if (!IsBackendRunning(baseUrl))
            {
                string serverJar = Path.Combine(rootDir, "server", "electromeuble-backend.jar");
                if (!File.Exists(serverJar))
                {
                    serverJar = Path.Combine(rootDir, "backend", "target", "retail-backend-1.0.0-SNAPSHOT.jar");
                }

                if (File.Exists(serverJar))
                {
                    string javaExe = FindJava(rootDir);
                    if (!string.IsNullOrEmpty(javaExe))
                    {
                        ProcessStartInfo psi = new ProcessStartInfo
                        {
                            FileName = javaExe,
                            Arguments = string.Format("-Xmx512m -Dfile.encoding=UTF-8 -jar \"{0}\"", serverJar),
                            WorkingDirectory = Path.GetDirectoryName(serverJar),
                            CreateNoWindow = true,
                            UseShellExecute = false
                        };
                        psi.EnvironmentVariables["SERVER_PORT"] = "8085";
                        psi.EnvironmentVariables["DB_NAME"] = "electrofurniture";
                        psi.EnvironmentVariables["DB_USER"] = "quincaillerie_app";
                        psi.EnvironmentVariables["DB_PASSWORD"] = "quincaillerie_app_2026";
                        Process.Start(psi);
                    }
                }
            }

            // Wait up to 30 seconds for backend to become UP
            for (int i = 0; i < 60; i++)
            {
                Thread.Sleep(500);
                if (IsBackendRunning(baseUrl)) break;
            }
        }

        private static string FindJava(string rootDir)
        {
            // 1. Embedded JRE in {app}\jre
            string embedded = Path.Combine(rootDir, "jre", "bin", "javaw.exe");
            if (File.Exists(embedded)) return embedded;

            // 2. JAVA_HOME environment
            string javaHome = Environment.GetEnvironmentVariable("JAVA_HOME");
            if (!string.IsNullOrEmpty(javaHome))
            {
                string jhW = Path.Combine(javaHome, "bin", "javaw.exe");
                if (File.Exists(jhW)) return jhW;
            }

            // 3. Path
            string systemJavaw = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles), "Eclipse Adoptium", "jdk-21.0.12.1-hotspot", "bin", "javaw.exe");
            if (File.Exists(systemJavaw)) return systemJavaw;

            // Search in standard Program Files Java dirs
            string pf = Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles);
            if (Directory.Exists(pf))
            {
                try
                {
                    string[] jDirs = Directory.GetDirectories(pf, "*jdk*21*", SearchOption.TopDirectoryOnly);
                    foreach (var d in jDirs)
                    {
                        string test = Path.Combine(d, "bin", "javaw.exe");
                        if (File.Exists(test)) return test;
                    }
                }
                catch { }
            }

            return "javaw.exe";
        }

        private static string FindDesktopJar(string baseDir, string rootDir)
        {
            string[] candidates = new string[]
            {
                Path.Combine(baseDir, "electromeuble-desktop.jar"),
                Path.Combine(rootDir, "desktop", "electromeuble-desktop.jar"),
                Path.Combine(rootDir, "desktop", "target", "electromeuble-desktop.jar"),
                Path.Combine(baseDir, "retail-desktop-1.0.0-SNAPSHOT.jar")
            };

            foreach (var c in candidates)
            {
                if (File.Exists(c)) return Path.GetFullPath(c);
            }
            return null;
        }
    }
}
