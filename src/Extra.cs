using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.Text;
using System.Text.RegularExpressions;
using System.Threading;
using System.Windows.Forms;
using Microsoft.Win32;

namespace FastGet
{
    // ==================== 主题扩展：强调色 / 跟随系统 ====================
    static class Look
    {
        public static string Accent = "cyan";   // cyan / blue / purple

        public static void ApplyAccent()
        {
            string a = (Accent ?? "cyan").ToLowerInvariant();
            bool dark = T.Dark;
            if (a == "blue")
            {
                T.Accent = dark ? Color.FromArgb(88, 166, 255) : Color.FromArgb(9, 105, 218);
                T.AccentHover = dark ? Color.FromArgb(126, 190, 255) : Color.FromArgb(20, 130, 240);
                T.AccentDown = dark ? Color.FromArgb(58, 130, 210) : Color.FromArgb(6, 82, 178);
                T.AccentEdge = dark ? Color.FromArgb(160, 205, 255) : Color.FromArgb(96, 160, 230);
                T.BorderHi = dark ? Color.FromArgb(88, 166, 255) : Color.FromArgb(70, 140, 200);
            }
            else if (a == "purple")
            {
                T.Accent = dark ? Color.FromArgb(178, 140, 255) : Color.FromArgb(112, 72, 200);
                T.AccentHover = dark ? Color.FromArgb(200, 172, 255) : Color.FromArgb(134, 96, 220);
                T.AccentDown = dark ? Color.FromArgb(140, 104, 214) : Color.FromArgb(88, 56, 168);
                T.AccentEdge = dark ? Color.FromArgb(220, 202, 255) : Color.FromArgb(160, 132, 226);
                T.BorderHi = dark ? Color.FromArgb(178, 140, 255) : Color.FromArgb(130, 96, 200);
            }
            else
            {
                // 默认青绿（与 v4 原色一致）
                T.Accent = dark ? Color.FromArgb(45, 226, 230) : Color.FromArgb(12, 138, 162);
                T.AccentHover = dark ? Color.FromArgb(80, 240, 244) : Color.FromArgb(20, 158, 184);
                T.AccentDown = dark ? Color.FromArgb(28, 150, 158) : Color.FromArgb(9, 112, 132);
                T.AccentEdge = dark ? Color.FromArgb(130, 250, 252) : Color.FromArgb(80, 186, 206);
                T.BorderHi = dark ? Color.FromArgb(64, 150, 185) : Color.FromArgb(44, 143, 176);
            }
        }

        // Windows 的"应用模式"是否浅色
        public static bool SystemLight()
        {
            try
            {
                object v = Registry.GetValue(
                    @"HKEY_CURRENT_USER\Software\Microsoft\Windows\CurrentVersion\Themes\Personalize",
                    "AppsUseLightTheme", 0);
                if (v != null) return Convert.ToInt32(v) == 0 ? false : true;
            }
            catch { }
            return false;
        }
    }

    // ==================== 极简 Markdown → HTML（README 渲染用） ====================
    static class MiniMd
    {
        static string Esc(string s)
        {
            return s.Replace("&", "&amp;").Replace("<", "&lt;").Replace(">", "&gt;");
        }

        // GitHub 的图片经常被墙：相对路径补成 raw，再套一层中转
        public static string Img(string u, string owner, string repo, string branch)
        {
            if (u == null) return "";
            u = u.Trim();
            if (u.StartsWith("//")) u = "https:" + u;
            if (u.StartsWith("./")) u = u.Substring(2);
            if (!u.StartsWith("http", StringComparison.OrdinalIgnoreCase))
            {
                string b = branch == null || branch.Length == 0 ? "main" : branch;
                u = "https://raw.githubusercontent.com/" + owner + "/" + repo + "/" + b + "/" + u.TrimStart('/');
            }
            if (u.IndexOf("githubusercontent.com", StringComparison.OrdinalIgnoreCase) >= 0
                || u.IndexOf("github.com", StringComparison.OrdinalIgnoreCase) >= 0)
                return "https://gh-proxy.com/" + u;
            return u;
        }

        static string Inline(string s, string owner, string repo, string branch)
        {
            if (s == null) return "";
            s = Esc(s);
            // 图片
            s = Regex.Replace(s, @"!\[([^\]]*)\]\(([^)\s]+)(?:\s+""[^""]*"")?\)", delegate (Match m)
            {
                string alt = m.Groups[1].Value;
                string src = m.Groups[2].Value;
                return "<img src=\"" + Img(src, owner, repo, branch) + "\" alt=\"" + alt + "\" />";
            });
            // 链接
            s = Regex.Replace(s, @"\[([^\]]+)\]\(([^)\s]+)(?:\s+""[^""]*"")?\)", "<a href=\"$2\">$1</a>");
            // 行内代码
            s = Regex.Replace(s, "`([^`]+)`", "<code>$1</code>");
            // 粗体 / 斜体
            s = Regex.Replace(s, @"\*\*([^*]+)\*\*", "<b>$1</b>");
            s = Regex.Replace(s, @"(?<![\w*])\*([^*\n]+)\*(?![\w*])", "<i>$1</i>");
            s = Regex.Replace(s, @"~~([^~]+)~~", "<s>$1</s>");
            return s;
        }

        public static string ToHtml(string md, string owner, string repo, string branch)
        {
            if (md == null) md = "";
            md = md.Replace("\r\n", "\n").Replace("\r", "\n");
            StringBuilder sb = new StringBuilder();
            bool inCode = false;
            List<string> code = new List<string>();
            bool inList = false;

            string[] lines = md.Split('\n');
            for (int i = 0; i < lines.Length; i++)
            {
                string t = lines[i];
                if (t.TrimStart().StartsWith("```"))
                {
                    if (inList) { sb.Append("</ul>\n"); inList = false; }
                    if (!inCode) { inCode = true; code.Clear(); }
                    else
                    {
                        inCode = false;
                        sb.Append("<pre><code>").Append(Esc(string.Join("\n", code.ToArray()))).Append("</code></pre>\n");
                    }
                    continue;
                }
                if (inCode) { code.Add(t); continue; }

                string tr = t.Trim();
                if (tr.Length == 0)
                {
                    if (inList) { sb.Append("</ul>\n"); inList = false; }
                    continue;
                }
                // 标题
                Match h = Regex.Match(tr, "^(#{1,6})\\s+(.*)$");
                if (h.Success)
                {
                    if (inList) { sb.Append("</ul>\n"); inList = false; }
                    int lv = h.Groups[1].Value.Length;
                    if (lv > 4) lv = 4;
                    sb.Append("<h" + lv + ">" + Inline(h.Groups[2].Value, owner, repo, branch) + "</h" + lv + ">\n");
                    continue;
                }
                // 分隔线
                if (Regex.IsMatch(tr, "^(\\*\\s*){3,}$") || Regex.IsMatch(tr, "^(-\\s*){3,}$") || Regex.IsMatch(tr, "^(=\\s*){3,}$"))
                {
                    if (inList) { sb.Append("</ul>\n"); inList = false; }
                    sb.Append("<hr/>\n");
                    continue;
                }
                // 引用
                if (tr.StartsWith(">"))
                {
                    if (inList) { sb.Append("</ul>\n"); inList = false; }
                    sb.Append("<blockquote>" + Inline(tr.TrimStart('>', ' '), owner, repo, branch) + "</blockquote>\n");
                    continue;
                }
                // 列表
                Match li = Regex.Match(tr, "^[-*+]\\s+(.*)$");
                Match ol = Regex.Match(tr, "^\\d+[.)]\\s+(.*)$");
                if (li.Success || ol.Success)
                {
                    if (!inList) { sb.Append("<ul>\n"); inList = true; }
                    sb.Append("<li>" + Inline(li.Success ? li.Groups[1].Value : ol.Groups[1].Value, owner, repo, branch) + "</li>\n");
                    continue;
                }
                if (inList) { sb.Append("</ul>\n"); inList = false; }
                sb.Append("<p>" + Inline(tr, owner, repo, branch) + "</p>\n");
            }
            if (inList) sb.Append("</ul>\n");
            if (inCode) sb.Append("<pre><code>").Append(Esc(string.Join("\n", code.ToArray()))).Append("</code></pre>\n");
            return sb.ToString();
        }
    }

    // ==================== README 渲染窗（网页版 + 图片走镜像） ====================
    class ReadmeForm : Form
    {
        WebBrowser wb;
        Label state;
        FlatBtn btnZh;
        string owner, repo, branch, full;
        string md;

        public ReadmeForm(string fullRepo, string br)
        {
            full = fullRepo;
            string[] p = fullRepo.Split('/');
            owner = p.Length > 0 ? p[0] : "";
            repo = p.Length > 1 ? p[1] : "";
            branch = br;

            float s = T.Scale; if (s < 0.9f) s = 0.9f;
            Text = "简介 · " + fullRepo;
            StartPosition = FormStartPosition.CenterParent;
            BackColor = T.Bg; ForeColor = T.Text;
            ClientSize = new Size((int)(920 * s), (int)(700 * s));
            MinimumSize = new Size((int)(600 * s), (int)(420 * s));

            Panel bar = new Panel();
            bar.SetBounds(0, 0, ClientSize.Width, (int)(52 * s));
            bar.BackColor = T.Card;
            Controls.Add(bar);

            Label t = new Label();
            t.Text = "README · " + fullRepo;
            t.ForeColor = T.Text;
            t.Font = new Font("Microsoft YaHei UI", 10.5f * s, FontStyle.Bold);
            t.SetBounds((int)(18 * s), (int)(16 * s), (int)(520 * s), (int)(24 * s));
            bar.Controls.Add(t);

            btnZh = new FlatBtn();
            btnZh.Text = "译成中文";
            btnZh.SetBounds(bar.Width - (int)(340 * s), (int)(10 * s), (int)(104 * s), (int)(32 * s));
            btnZh.Enabled = false;
            btnZh.Click += delegate { Translate(); };
            bar.Controls.Add(btnZh);

            FlatBtn btnOpen = new FlatBtn();
            btnOpen.Text = "浏览器打开";
            btnOpen.Ghost = true;
            btnOpen.SetBounds(bar.Width - (int)(226 * s), (int)(10 * s), (int)(112 * s), (int)(32 * s));
            btnOpen.Click += delegate { try { Process.Start("https://github.com/" + full); } catch { } };
            bar.Controls.Add(btnOpen);

            FlatBtn btnClose = new FlatBtn();
            btnClose.Text = "关闭";
            btnClose.Ghost = true;
            btnClose.SetBounds(bar.Width - (int)(104 * s), (int)(10 * s), (int)(90 * s), (int)(32 * s));
            btnClose.Click += delegate { Close(); };
            bar.Controls.Add(btnClose);

            state = new Label();
            state.Text = "正在读取 README…";
            state.ForeColor = T.Dim;
            state.SetBounds((int)(18 * s), (int)(60 * s), ClientSize.Width - (int)(36 * s), (int)(22 * s));
            Controls.Add(state);

            wb = new WebBrowser();
            wb.SetBounds(0, (int)(86 * s), ClientSize.Width, ClientSize.Height - (int)(86 * s));
            wb.Anchor = AnchorStyles.Top | AnchorStyles.Bottom | AnchorStyles.Left | AnchorStyles.Right;
            wb.ScriptErrorsSuppressed = true;
            wb.AllowNavigation = true;
            Controls.Add(wb);
            wb.BringToFront();

            Resize += delegate
            {
                bar.Width = ClientSize.Width;
                wb.Width = ClientSize.Width;
                wb.Height = ClientSize.Height - (int)(86 * s);
                state.Width = ClientSize.Width - (int)(36 * s);
                btnZh.Left = bar.Width - (int)(340 * s);
                btnOpen.Left = bar.Width - (int)(226 * s);
                btnClose.Left = bar.Width - (int)(104 * s);
            };

            Shown += delegate { Fetch(); };
        }

        void Fetch()
        {
            ThreadPool.QueueUserWorkItem(delegate
            {
                string err;
                string text = GitHubApi.Readme(owner, repo, 1400, out err);
                try
                {
                    BeginInvoke((Action)delegate
                    {
                        if (text.Length == 0)
                        {
                            state.Text = err == null ? "这个仓库没有 README（或是纯图片）" : err;
                            state.ForeColor = T.Bad;
                            return;
                        }
                        md = text;
                        btnZh.Enabled = true;
                        state.Text = "已渲染（图片已走中转，加载慢时稍等）　字符 " + md.Length;
                        state.ForeColor = T.Dim2;
                        Render(md);
                    });
                }
                catch { }
            });
        }

        void Translate()
        {
            if (md == null) return;
            btnZh.Enabled = false;
            state.Text = "正在翻译…（DeepL/百度额度会被消耗）";
            ThreadPool.QueueUserWorkItem(delegate
            {
                string e2, by;
                string zhText = Trans.Do(md, out e2, out by);
                try
                {
                    BeginInvoke((Action)delegate
                    {
                        btnZh.Enabled = true;
                        if (zhText == null) { state.Text = "翻译失败：" + e2; state.ForeColor = T.Bad; return; }
                        state.Text = "中文版（" + by + "）";
                        state.ForeColor = T.Dim2;
                        Render(zhText);
                    });
                }
                catch { }
            });
        }

        void Render(string text)
        {
            bool dark = T.Dark;
            string body = MiniMd.ToHtml(text, owner, repo, branch);
            string css =
                "body{font-family:'Microsoft YaHei UI',Consolas;font-size:14px;line-height:1.7;"
                + "background:" + Hex(dark ? Color.FromArgb(13, 18, 25) : Color.White) + ";"
                + "color:" + Hex(dark ? Color.FromArgb(226, 236, 245) : Color.FromArgb(28, 38, 48)) + ";margin:24px 30px;}"
                + "h1,h2,h3,h4{color:" + Hex(dark ? Color.FromArgb(238, 246, 252) : Color.FromArgb(18, 26, 34)) + ";margin:22px 0 10px;}"
                + "h1{border-bottom:1px solid " + Hex(dark ? Color.FromArgb(40, 54, 70) : Color.FromArgb(220, 228, 236)) + ";padding-bottom:8px;}"
                + "a{color:" + Hex(T.Accent) + ";text-decoration:none;}"
                + "img{max-width:100%;height:auto;margin:8px 0;}"
                + "pre{background:" + Hex(dark ? Color.FromArgb(18, 24, 32) : Color.FromArgb(244, 247, 250)) + ";padding:12px;overflow:auto;"
                + "border:1px solid " + Hex(dark ? Color.FromArgb(34, 46, 60) : Color.FromArgb(226, 232, 240)) + ";}"
                + "code{font-family:Consolas;font-size:13px;}"
                + "blockquote{margin:10px 0;padding:6px 12px;border-left:3px solid " + Hex(T.Accent) + ";"
                + "background:" + Hex(dark ? Color.FromArgb(19, 26, 34) : Color.FromArgb(248, 250, 252)) + ";}"
                + "hr{border:0;border-top:1px solid " + Hex(dark ? Color.FromArgb(38, 50, 64) : Color.FromArgb(222, 230, 238)) + ";margin:18px 0;}";

            string html = "<html><head><meta charset=\"utf-8\"><style>" + css + "</style></head><body>" + body + "</body></html>";
            try
            {
                wb.DocumentText = html;
            }
            catch { }
        }

        static string Hex(Color c)
        {
            return "#" + c.R.ToString("x2") + c.G.ToString("x2") + c.B.ToString("x2");
        }
    }

    // ==================== 版本更新说明窗 ====================
    class NotesForm : Form
    {
        RichTextBox box;
        Label state;
        string owner, repo, tag;
        FlatBtn btnZh;
        string body = "";

        public NotesForm(string owner, string repo, string tag)
        {
            this.owner = owner; this.repo = repo; this.tag = tag;
            float s = T.Scale; if (s < 0.9f) s = 0.9f;
            Text = "更新说明 · " + tag;
            StartPosition = FormStartPosition.CenterParent;
            BackColor = T.Bg; ForeColor = T.Text;
            ClientSize = new Size((int)(760 * s), (int)(560 * s));

            Label t = new Label();
            t.Text = owner + "/" + repo + "　" + tag;
            t.ForeColor = T.Text;
            t.Font = new Font("Microsoft YaHei UI", 10.5f * s, FontStyle.Bold);
            t.SetBounds((int)(18 * s), (int)(16 * s), (int)(500 * s), (int)(24 * s));
            Controls.Add(t);

            btnZh = new FlatBtn();
            btnZh.Text = "译成中文";
            btnZh.Enabled = false;
            btnZh.SetBounds(ClientSize.Width - (int)(220 * s), (int)(12 * s), (int)(100 * s), (int)(30 * s));
            btnZh.Click += delegate { Translate(); };
            Controls.Add(btnZh);

            FlatBtn btnClose = new FlatBtn();
            btnClose.Text = "关闭";
            btnClose.Ghost = true;
            btnClose.SetBounds(ClientSize.Width - (int)(110 * s), (int)(12 * s), (int)(92 * s), (int)(30 * s));
            btnClose.Click += delegate { Close(); };
            Controls.Add(btnClose);

            state = new Label();
            state.Text = "正在读取…";
            state.ForeColor = T.Dim2;
            state.SetBounds((int)(18 * s), (int)(48 * s), ClientSize.Width - (int)(36 * s), (int)(20 * s));
            Controls.Add(state);

            box = new RichTextBox();
            box.SetBounds((int)(16 * s), (int)(74 * s), ClientSize.Width - (int)(32 * s), ClientSize.Height - (int)(90 * s));
            box.Anchor = AnchorStyles.Top | AnchorStyles.Bottom | AnchorStyles.Left | AnchorStyles.Right;
            box.BackColor = T.Card;
            box.ForeColor = T.Text;
            box.BorderStyle = BorderStyle.None;
            box.Font = new Font("Microsoft YaHei UI", 9.5f * s);
            box.ReadOnly = true;
            box.WordWrap = true;
            box.Text = "";
            Controls.Add(box);

            Shown += delegate { Fetch(); };
        }

        void Fetch()
        {
            ThreadPool.QueueUserWorkItem(delegate
            {
                string err;
                string b = GhApi.ReleaseBody(owner, repo, tag, "", out err);
                try
                {
                    BeginInvoke((Action)delegate
                    {
                        if (b == null || b.Trim().Length == 0)
                        {
                            state.Text = err == null ? "这个版本没有写说明" : err;
                            state.ForeColor = T.Bad;
                            return;
                        }
                        body = b;
                        btnZh.Enabled = true;
                        state.Text = "原文（" + b.Length + " 字）";
                        box.Text = b;
                    });
                }
                catch { }
            });
        }

        void Translate()
        {
            if (body.Length == 0) return;
            btnZh.Enabled = false;
            state.Text = "正在翻译…";
            ThreadPool.QueueUserWorkItem(delegate
            {
                string e2, by;
                string zhText = Trans.Do(body, out e2, out by);
                try
                {
                    BeginInvoke((Action)delegate
                    {
                        btnZh.Enabled = true;
                        if (zhText == null) { state.Text = "翻译失败：" + e2; return; }
                        state.Text = "中文版（" + by + "）";
                        box.Text = zhText;
                    });
                }
                catch { }
            });
        }
    }

    // ==================== 批量检查更新 ====================
    class UpdateForm : Form
    {
        public string Pick = "";      // 选中的仓库（点下载后回填）
        public bool OpenDownload;
        ListView lv;
        Label state;

        class Row
        {
            public string Full, Installed, Latest;
        }

        public UpdateForm(List<string> repos)
        {
            float s = T.Scale; if (s < 0.9f) s = 0.9f;
            Text = "检查更新";
            StartPosition = FormStartPosition.CenterParent;
            BackColor = T.Bg; ForeColor = T.Text;
            ClientSize = new Size((int)(760 * s), (int)(520 * s));

            Label t = new Label();
            t.Text = "已装仓库的新版本";
            t.Font = new Font("Microsoft YaHei UI", 11f * s, FontStyle.Bold);
            t.SetBounds((int)(18 * s), (int)(16 * s), (int)(400 * s), (int)(26 * s));
            Controls.Add(t);

            state = new Label();
            state.Text = "正在检查 " + repos.Count + " 个仓库…";
            state.ForeColor = T.Dim2;
            state.SetBounds((int)(18 * s), (int)(46 * s), ClientSize.Width - (int)(36 * s), (int)(20 * s));
            Controls.Add(state);

            lv = new ListView();
            lv.View = View.Details;
            lv.FullRowSelect = true;
            lv.HideSelection = false;
            lv.SetBounds((int)(18 * s), (int)(72 * s), ClientSize.Width - (int)(36 * s), ClientSize.Height - (int)(150 * s));
            lv.Anchor = AnchorStyles.Top | AnchorStyles.Bottom | AnchorStyles.Left | AnchorStyles.Right;
            lv.Columns.Add("仓库", (int)(300 * s));
            lv.Columns.Add("已装", (int)(140 * s));
            lv.Columns.Add("最新", (int)(140 * s));
            lv.Columns.Add("说明", (int)(120 * s));
            lv.BackColor = T.Card;
            lv.ForeColor = T.Text;
            lv.BorderStyle = BorderStyle.None;
            Controls.Add(lv);

            FlatBtn btnDown = new FlatBtn();
            btnDown.Text = "下载选中的最新版";
            btnDown.Primary = true;
            btnDown.SetBounds((int)(18 * s), ClientSize.Height - (int)(62 * s), (int)(180 * s), (int)(38 * s));
            btnDown.Anchor = AnchorStyles.Bottom | AnchorStyles.Left;
            btnDown.Click += delegate
            {
                if (lv.SelectedItems.Count == 0) { state.Text = "先选一行"; return; }
                Pick = (string)lv.SelectedItems[0].Tag;
                OpenDownload = true;
                Close();
            };
            Controls.Add(btnDown);

            FlatBtn btnCopy = new FlatBtn();
            btnCopy.Text = "全部复制到批量清单";
            btnCopy.Ghost = true;
            btnCopy.SetBounds((int)(212 * s), ClientSize.Height - (int)(62 * s), (int)(200 * s), (int)(38 * s));
            btnCopy.Anchor = AnchorStyles.Bottom | AnchorStyles.Left;
            btnCopy.Click += delegate { CopyAll(); };
            Controls.Add(btnCopy);

            FlatBtn btnClose = new FlatBtn();
            btnClose.Text = "关闭";
            btnClose.Ghost = true;
            btnClose.SetBounds(ClientSize.Width - (int)(110 * s), ClientSize.Height - (int)(62 * s), (int)(92 * s), (int)(38 * s));
            btnClose.Anchor = AnchorStyles.Bottom | AnchorStyles.Right;
            btnClose.Click += delegate { Close(); };
            Controls.Add(btnClose);

            Shown += delegate { Fetch(repos); };
        }

        void Fetch(List<string> repos)
        {
            ThreadPool.QueueUserWorkItem(delegate
            {
                List<Row> rows = new List<Row>();
                for (int i = 0; i < repos.Count; i++)
                {
                    string full = repos[i];
                    string[] p = full.Split('/');
                    if (p.Length < 2) continue;
                    string inst = Store.InstalledTag(full);
                    string err;
                    string tag = GhApi.LatestTag(p[0], p[1], "", out err);
                    Row r = new Row();
                    r.Full = full;
                    r.Installed = inst == null ? "—" : inst;
                    r.Latest = tag == null ? "读取失败" : tag;
                    rows.Add(r);
                    int done = i + 1;
                    try
                    {
                        BeginInvoke((Action)delegate { state.Text = "正在检查…（" + done + "/" + repos.Count + "）"; });
                    }
                    catch { }
                }
                try
                {
                    BeginInvoke((Action)delegate
                    {
                        lv.Items.Clear();
                        int up = 0;
                        for (int i = 0; i < rows.Count; i++)
                        {
                            Row r = rows[i];
                            bool has = r.Latest != null && r.Latest != "读取失败";
                            bool newer = has && (r.Installed == "—" || !string.Equals(r.Installed, r.Latest, StringComparison.OrdinalIgnoreCase));
                            ListViewItem it = new ListViewItem(r.Full);
                            it.SubItems.Add(r.Installed);
                            it.SubItems.Add(r.Latest);
                            it.SubItems.Add(!has ? "接口失败" : (newer ? "可升级" : "已是最新"));
                            it.Tag = r.Full;
                            if (newer) { it.ForeColor = T.Accent; up++; }
                            lv.Items.Add(it);
                        }
                        state.Text = rows.Count == 0 ? "没有已装记录（下载过的仓库才会记在这里）"
                            : ("共 " + rows.Count + " 个，其中 " + up + " 个有新版本");
                    });
                }
                catch { }
            });
        }

        void CopyAll()
        {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < lv.Items.Count; i++)
                if (((string)lv.Items[i].SubItems[3].Text) == "可升级")
                    sb.AppendLine("https://github.com/" + (string)lv.Items[i].Tag + "/releases/latest");
            if (sb.Length == 0) { state.Text = "没有可升级的仓库"; return; }
            try
            {
                Clipboard.SetText(sb.ToString());
                state.Text = "已复制到剪贴板，粘进「批量」清单里（这些是仓库页，需要逐个解析）";
            }
            catch { }
        }
    }
}
