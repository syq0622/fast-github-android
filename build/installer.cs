// 极速 GitHub 安装程序（单文件，内嵌主程序）
// 编译：见 build.ps1（csc /resource 把 app 文件塞进来）
// 用法：极速GitHub-4.4-setup.exe          → 图形安装
//       极速GitHub-4.4-setup.exe /S       → 静默安装到 %LOCALAPPDATA%\Programs\FastGitHub
//       极速GitHub-4.4-setup.exe /uninstall → 卸载
using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.Reflection;
using System.Text;
using System.Windows.Forms;
using Microsoft.Win32;

namespace FastGitHubSetup
{
    static class Info
    {
        public const string AppName = "极速 GitHub";
        public const string Version = "4.4";
        public const string ExeName = "极速GitHub.exe";
        public const string Key = @"Software\Microsoft\Windows\CurrentVersion\Uninstall\FastGitHub";
        public const string UninstName = "卸载.exe";

        public static string DefaultDir
        {
            get
            {
                string b = Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData);
                return Path.Combine(b, @"Programs\FastGitHub");
            }
        }

        // 内嵌资源：app/极速GitHub.exe、app/mirrors.txt、app/使用说明.txt
        public static Dictionary<string, string> Files()
        {
            Dictionary<string, string> d = new Dictionary<string, string>();
            d["app/极速GitHub.exe"] = ExeName;
            d["app/mirrors.txt"] = "mirrors.txt";
            d["app/使用说明.txt"] = "使用说明.txt";
            return d;
        }
    }

    static class Installer
    {
        public static string LastError = "";

        public static bool Install(string dir, bool desktop, bool startMenu, Action<int, string> progress)
        {
            try
            {
                if (dir.EndsWith("\\")) dir = dir.Substring(0, dir.Length - 1);
                Directory.CreateDirectory(dir);

                Assembly asm = Assembly.GetExecutingAssembly();
                int n = 0;
                foreach (KeyValuePair<string, string> kv in Info.Files())
                {
                    n++;
                    if (progress != null) progress(n * 60 / Info.Files().Count, "正在释放 " + kv.Value + " …");
                    using (Stream s = asm.GetManifestResourceStream(kv.Key))
                    {
                        if (s == null) continue;
                        string target = Path.Combine(dir, kv.Value);
                        using (FileStream fs = new FileStream(target, FileMode.Create, FileAccess.Write))
                            s.CopyTo(fs);
                    }
                }

                // 卸载程序 = 本安装包自己的副本
                try
                {
                    string self = Assembly.GetExecutingAssembly().Location;
                    string un = Path.Combine(dir, Info.UninstName);
                    if (!string.Equals(self, un, StringComparison.OrdinalIgnoreCase))
                        File.Copy(self, un, true);
                }
                catch { }

                if (progress != null) progress(70, "正在创建快捷方式 …");
                string exe = Path.Combine(dir, Info.ExeName);
                if (desktop) Shortcut(Environment.GetFolderPath(Environment.SpecialFolder.DesktopDirectory), exe, dir);
                if (startMenu) Shortcut(Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.Programs), Info.AppName), exe, dir);

                if (progress != null) progress(85, "正在登记到「应用和功能」…");
                WriteUninstallEntry(dir);

                if (progress != null) progress(100, "安装完成");
                return true;
            }
            catch (Exception ex)
            {
                LastError = ex.Message;
                return false;
            }
        }

        static void Shortcut(string dir, string exe, string workDir)
        {
            try
            {
                Directory.CreateDirectory(dir);
                string lnk = Path.Combine(dir, Info.AppName + ".lnk");
                Type t = Type.GetTypeFromProgID("WScript.Shell");
                object shell = Activator.CreateInstance(t);
                object sc = t.InvokeMember("CreateShortcut", BindingFlags.InvokeMethod, null, shell, new object[] { lnk });
                Type st = sc.GetType();
                st.InvokeMember("TargetPath", BindingFlags.SetProperty, null, sc, new object[] { exe });
                st.InvokeMember("WorkingDirectory", BindingFlags.SetProperty, null, sc, new object[] { workDir });
                st.InvokeMember("IconLocation", BindingFlags.SetProperty, null, sc, new object[] { exe + ",0" });
                st.InvokeMember("Description", BindingFlags.SetProperty, null, sc, new object[] { "GitHub 搜索 / 中文翻译 / 加速下载" });
                st.InvokeMember("Save", BindingFlags.InvokeMethod, null, sc, new object[] { });
            }
            catch { }
        }

        static void WriteUninstallEntry(string dir)
        {
            try
            {
                using (RegistryKey k = Registry.CurrentUser.CreateSubKey(Info.Key))
                {
                    if (k == null) return;
                    k.SetValue("DisplayName", Info.AppName);
                    k.SetValue("DisplayVersion", Info.Version);
                    k.SetValue("Publisher", "FastGitHub");
                    k.SetValue("DisplayIcon", Path.Combine(dir, Info.ExeName));
                    k.SetValue("InstallLocation", dir);
                    k.SetValue("UninstallString", "\"" + Path.Combine(dir, Info.UninstName) + "\" /uninstall");
                    k.SetValue("NoModify", 1, RegistryValueKind.DWord);
                    k.SetValue("NoRepair", 1, RegistryValueKind.DWord);
                    try
                    {
                        long size = 0;
                        foreach (string f in Directory.GetFiles(dir)) size += new FileInfo(f).Length;
                        k.SetValue("EstimatedSize", (int)(size / 1024), RegistryValueKind.DWord);
                    }
                    catch { }
                }
            }
            catch { }
        }

        public static void Uninstall()
        {
            string dir = Info.DefaultDir;
            try
            {
                using (RegistryKey k = Registry.CurrentUser.OpenSubKey(Info.Key))
                {
                    if (k != null)
                    {
                        object o = k.GetValue("InstallLocation");
                        if (o != null) dir = o.ToString();
                    }
                }
            }
            catch { }
            try { Registry.CurrentUser.DeleteSubKeyTree(Info.Key, false); } catch { }
            try { File.Delete(Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.DesktopDirectory), Info.AppName + ".lnk")); } catch { }
            try { Directory.Delete(Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.Programs), Info.AppName), true); } catch { }
            try
            {
                foreach (string f in Directory.GetFiles(dir))
                {
                    try
                    {
                        if (Path.GetFileName(f) == Info.UninstName || Path.GetFileName(f) == Info.ExeName) continue;
                        File.Delete(f);
                    }
                    catch { }
                }
            }
            catch { }
            // 主程序可能正在运行：交给 cmd 延时删除
            try
            {
                string cmd = "/c ping 127.0.0.1 -n 3 >nul & rd /s /q \"" + dir + "\"";
                Process.Start(new ProcessStartInfo("cmd.exe", cmd) { WindowStyle = ProcessWindowStyle.Hidden, CreateNoWindow = true });
            }
            catch { }
        }

        public static string ReadConfigValue(string file, string key)
        {
            try
            {
                if (!File.Exists(file)) return "";
                foreach (string line in File.ReadAllLines(file, Encoding.UTF8))
                {
                    int eq = line.IndexOf('=');
                    if (eq <= 0) continue;
                    if (line.Substring(0, eq).Trim() == key) return line.Substring(eq + 1).Trim();
                }
            }
            catch { }
            return "";
        }
    }

    class SetupForm : Form
    {
        TextBox inDir;
        CheckBox chkDesktop, chkStart, chkRun;
        FlatBtn btnInstall, btnCancel;
        Panel bar;
        Label lblState, lblTitle, lblSub, lblDir;
        int pct;
        bool installing;

        public SetupForm()
        {
            Text = Info.AppName + " 安装程序";
            FormBorderStyle = FormBorderStyle.FixedSingle;
            MaximizeBox = false; MinimizeBox = false;
            StartPosition = FormStartPosition.CenterScreen;
            ClientSize = new Size(620, 380);
            BackColor = Color.FromArgb(16, 22, 30);
            ForeColor = Color.FromArgb(228, 236, 244);
            Font = new Font("Microsoft YaHei UI", 9f);
            DoubleBuffered = true;

            lblTitle = new Label();
            lblTitle.Text = "极速 GitHub  " + Info.Version;
            lblTitle.Font = new Font("Microsoft YaHei UI", 17f, FontStyle.Bold);
            lblTitle.ForeColor = Color.FromArgb(34, 211, 238);
            lblTitle.SetBounds(24, 20, 420, 38);
            Controls.Add(lblTitle);

            lblSub = new Label();
            lblSub.Text = "搜索仓库 · 中文翻译 · 多通道加速下载　免安装绿色内核，装完就能用";
            lblSub.ForeColor = Color.FromArgb(140, 156, 172);
            lblSub.SetBounds(26, 60, 570, 22);
            Controls.Add(lblSub);

            Panel line = new Panel();
            line.BackColor = Color.FromArgb(32, 42, 54);
            line.SetBounds(24, 92, 572, 1);
            Controls.Add(line);

            lblDir = new Label();
            lblDir.Text = "安装位置";
            lblDir.ForeColor = Color.FromArgb(140, 156, 172);
            lblDir.SetBounds(26, 108, 80, 22);
            Controls.Add(lblDir);

            inDir = new TextBox();
            inDir.Text = Info.DefaultDir;
            inDir.BorderStyle = BorderStyle.FixedSingle;
            inDir.BackColor = Color.FromArgb(24, 32, 42);
            inDir.ForeColor = Color.FromArgb(228, 236, 244);
            inDir.SetBounds(26, 132, 500, 30);
            Controls.Add(inDir);

            Button btnBrowse = new Button();
            btnBrowse.Text = "浏览";
            btnBrowse.FlatStyle = FlatStyle.Flat;
            btnBrowse.FlatAppearance.BorderColor = Color.FromArgb(52, 66, 82);
            btnBrowse.BackColor = Color.FromArgb(24, 32, 42);
            btnBrowse.ForeColor = Color.FromArgb(228, 236, 244);
            btnBrowse.SetBounds(534, 131, 62, 30);
            btnBrowse.Click += delegate
            {
                FolderBrowserDialog d = new FolderBrowserDialog();
                d.SelectedPath = inDir.Text;
                if (d.ShowDialog(this) == DialogResult.OK) inDir.Text = d.SelectedPath;
            };
            Controls.Add(btnBrowse);

            chkDesktop = new CheckBox();
            chkDesktop.Text = "创建桌面快捷方式";
            chkDesktop.Checked = true;
            chkDesktop.ForeColor = Color.FromArgb(228, 236, 244);
            chkDesktop.SetBounds(26, 176, 200, 24);
            Controls.Add(chkDesktop);

            chkStart = new CheckBox();
            chkStart.Text = "创建开始菜单项";
            chkStart.Checked = true;
            chkStart.ForeColor = Color.FromArgb(228, 236, 244);
            chkStart.SetBounds(240, 176, 200, 24);
            Controls.Add(chkStart);

            chkRun = new CheckBox();
            chkRun.Text = "装完立即运行";
            chkRun.Checked = true;
            chkRun.ForeColor = Color.FromArgb(228, 236, 244);
            chkRun.SetBounds(430, 176, 170, 24);
            Controls.Add(chkRun);

            Panel track = new Panel();
            track.BackColor = Color.FromArgb(30, 40, 52);
            track.SetBounds(26, 216, 570, 8);
            Controls.Add(track);
            bar = new Panel();
            bar.BackColor = Color.FromArgb(34, 211, 238);
            bar.SetBounds(26, 216, 0, 8);
            Controls.Add(bar);
            bar.BringToFront();

            lblState = new Label();
            lblState.Text = "点「开始安装」后会自动解压文件并建好快捷方式，不写系统目录、需要管理员权限的弹窗不会出现。";
            lblState.ForeColor = Color.FromArgb(140, 156, 172);
            lblState.SetBounds(26, 234, 570, 46);
            Controls.Add(lblState);

            btnInstall = new FlatBtn();
            btnInstall.Text = "开始安装";
            btnInstall.Primary = true;
            btnInstall.SetBounds(26, 300, 150, 42);
            btnInstall.Click += delegate { DoInstall(); };
            Controls.Add(btnInstall);

            btnCancel = new FlatBtn();
            btnCancel.Text = "取消";
            btnCancel.Ghost = true;
            btnCancel.SetBounds(186, 300, 100, 42);
            btnCancel.Click += delegate { Close(); };
            Controls.Add(btnCancel);

            Label foot = new Label();
            foot.Text = "开源项目（MIT）· 卸载：设置 → 应用 → 极速 GitHub，或运行安装目录里的「卸载.exe」";
            foot.ForeColor = Color.FromArgb(96, 110, 126);
            foot.SetBounds(26, 350, 570, 20);
            Controls.Add(foot);
        }

        void SetPct(int v, string msg)
        {
            pct = Math.Max(0, Math.Min(100, v));
            bar.Width = (int)(570.0 * pct / 100.0);
            if (msg != null) lblState.Text = msg;
            Application.DoEvents();
        }

        void DoInstall()
        {
            if (installing) return;
            installing = true;
            btnInstall.Enabled = false;
            string dir = inDir.Text.Trim();
            if (dir.Length < 3) { lblState.Text = "安装位置填错了。"; installing = false; btnInstall.Enabled = true; return; }

            bool ok = Installer.Install(dir, chkDesktop.Checked, chkStart.Checked, SetPct);
            if (!ok)
            {
                lblState.Text = "安装失败：" + Installer.LastError;
                installing = false;
                btnInstall.Enabled = true;
                return;
            }
            btnInstall.Text = "完成";
            btnCancel.Visible = false;
            btnInstall.Click += delegate { Close(); };
            try { btnInstall.Click -= null; } catch { }
            string exe = Path.Combine(dir, Info.ExeName);
            if (chkRun.Checked)
            {
                try { Process.Start(exe); } catch { }
            }
            // 按钮改成关闭
            btnInstall.Enabled = true;
        }
    }

    class FlatBtn : Button
    {
        public bool Primary, Ghost;
        bool hot;
        protected override void OnMouseEnter(EventArgs e) { hot = true; Invalidate(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { hot = false; Invalidate(); base.OnMouseLeave(e); }
        protected override void OnPaint(PaintEventArgs e)
        {
            Graphics g = e.Graphics;
            g.SmoothingMode = System.Drawing.Drawing2D.SmoothingMode.AntiAlias;
            Color bg = Primary ? (hot ? Color.FromArgb(56, 224, 248) : Color.FromArgb(34, 211, 238))
                               : (hot ? Color.FromArgb(38, 50, 64) : Color.FromArgb(24, 32, 42));
            Color fg = Primary ? Color.FromArgb(10, 20, 26) : Color.FromArgb(228, 236, 244);
            Color edge = Primary ? Color.FromArgb(34, 211, 238) : Color.FromArgb(52, 66, 82);
            Rectangle r = new Rectangle(0, 0, Width - 1, Height - 1);
            using (System.Drawing.Drawing2D.GraphicsPath p = Round(r, 8))
            {
                using (SolidBrush b = new SolidBrush(bg)) g.FillPath(b, p);
                using (Pen pe = new Pen(edge)) g.DrawPath(pe, p);
            }
            TextRenderer.DrawText(g, Text, Font, r, fg, TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter);
        }
        static System.Drawing.Drawing2D.GraphicsPath Round(Rectangle r, int rad)
        {
            System.Drawing.Drawing2D.GraphicsPath p = new System.Drawing.Drawing2D.GraphicsPath();
            int d = rad * 2;
            p.AddArc(r.X, r.Y, d, d, 180, 90);
            p.AddArc(r.Right - d, r.Y, d, d, 270, 90);
            p.AddArc(r.Right - d, r.Bottom - d, d, d, 0, 90);
            p.AddArc(r.X, r.Bottom - d, d, d, 90, 90);
            p.CloseFigure();
            return p;
        }
    }

    static class Program
    {
        [STAThread]
        static void Main(string[] args)
        {
            Application.EnableVisualStyles();
            Application.SetCompatibleTextRenderingDefault(false);
            bool silent = false, uninstall = false;
            foreach (string a in args)
            {
                if (a.Equals("/S", StringComparison.OrdinalIgnoreCase) || a.Equals("/silent", StringComparison.OrdinalIgnoreCase)) silent = true;
                if (a.Equals("/uninstall", StringComparison.OrdinalIgnoreCase) || a.Equals("/u", StringComparison.OrdinalIgnoreCase)) uninstall = true;
            }
            if (uninstall)
            {
                if (MessageBox.Show("确定卸载「极速 GitHub」吗？安装目录里的配置和记录会一起删除。", "卸载",
                    MessageBoxButtons.OKCancel, MessageBoxIcon.Warning) != DialogResult.OK) return;
                Installer.Uninstall();
                MessageBox.Show("已卸载。", "极速 GitHub", MessageBoxButtons.OK, MessageBoxIcon.Information);
                return;
            }
            if (silent)
            {
                if (!Installer.Install(Info.DefaultDir, true, true, null))
                {
                    Console.Error.WriteLine("install failed: " + Installer.LastError);
                    Environment.Exit(1);
                }
                Environment.Exit(0);
            }
            Application.Run(new SetupForm());
        }
    }
}
