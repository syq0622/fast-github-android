using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Drawing;
using System.Globalization;
using System.IO;
using System.Net;
using System.Runtime.InteropServices;
using System.Text;
using System.Text.RegularExpressions;
using System.Threading;
using System.Windows.Forms;

namespace FastGet
{
    static class Program
    {
        [System.Runtime.InteropServices.DllImport("user32.dll")]
        static extern bool SetProcessDPIAware();

        [STAThread]
        static void Main(string[] args)
        {
            // 先声明 DPI 感知：否则 125%/150% 缩放下窗口尺寸会被系统二次放大，
            // 结果窗口比屏幕还高，设置页最下面的卡片和按钮跑到屏幕外面点不到，字还发虚。
            try { SetProcessDPIAware(); } catch { }
            NetSetup.Apply();
            if (args.Length > 0 && (args[0] == "--test" || args[0] == "--cli"))
            {
                Environment.Exit(Cli.Run(args));
                return;
            }
            Application.EnableVisualStyles();
            Application.SetCompatibleTextRenderingDefault(false);
            string firstUrl = null;
            if (args.Length > 0 && !args[0].StartsWith("--")) firstUrl = args[0];

            // 单实例：已有窗口在跑，就把地址甩给它，自己退出
            bool isFirst;
            Mutex once = new Mutex(true, "Global\\FastGitHub_Single_v42", out isFirst);
            if (!isFirst)
            {
                try
                {
                    if (firstUrl != null)
                        File.WriteAllText(Path.Combine(AppDomain.CurrentDomain.BaseDirectory, "pending.txt"), firstUrl, Encoding.UTF8);
                    else
                        File.WriteAllText(Path.Combine(AppDomain.CurrentDomain.BaseDirectory, "pending.txt"), "ACTIVATE", Encoding.UTF8);
                }
                catch { }
                return;
            }
            try { Application.Run(new MainForm(firstUrl)); }
            catch (Exception ex)
            {
                Trace.Write("崩溃: " + ex.ToString());
                // 别只留一个 startup.log，给用户一条能复述的信息
                try
                {
                    MessageBox.Show(
                        "程序遇到错误，已记录到 startup.log。\r\n\r\n" + ex.Message
                        + "\r\n\r\n日志：" + System.IO.Path.Combine(AppDomain.CurrentDomain.BaseDirectory, "startup.log"),
                        "极速 GitHub", MessageBoxButtons.OK, MessageBoxIcon.Error);
                }
                catch { }
                Environment.ExitCode = 1;
            }
            finally { GC.KeepAlive(once); }
        }
    }

    static class Trace
    {
        public static void Write(string s)
        {
            try
            {
                File.AppendAllText(System.IO.Path.Combine(AppDomain.CurrentDomain.BaseDirectory, "startup.log"),
                    DateTime.Now.ToString("HH:mm:ss.fff") + "  " + s + Environment.NewLine, Encoding.UTF8);
            }
            catch { }
        }
    }

    static class NetSetup
    {
        public static void Apply()
        {
            ServicePointManager.DefaultConnectionLimit = 128;
            ServicePointManager.Expect100Continue = false;
            try { ServicePointManager.SecurityProtocol = (SecurityProtocolType)3072 | (SecurityProtocolType)12288; }
            catch { ServicePointManager.SecurityProtocol = (SecurityProtocolType)3072; }
        }

        public static string ProxyUrl = "";   // 用户手填的代理，如 http://127.0.0.1:7890 或 socks5://127.0.0.1:7891

        // 明确不走代理（地址为空的 WebProxy 就是直连，比 null 可靠：null 会退回系统代理）
        public static readonly IWebProxy Bypass = new WebProxy();

        public static IWebProxy Make(string proxyUrl)
        {
            if (string.IsNullOrWhiteSpace(proxyUrl)) proxyUrl = ProxyUrl;
            if (string.IsNullOrWhiteSpace(proxyUrl)) return WebRequest.DefaultWebProxy;
            string p = proxyUrl.Trim();
            if (p.Equals("direct", StringComparison.OrdinalIgnoreCase)) return Bypass;
            try { return new WebProxy(p); } catch { return WebRequest.DefaultWebProxy; }
        }

        // 镜像出错时常返回一个 HTML 错误页（200 OK），必须识别出来，否则会把错误页当文件存下来
        public static bool IsHtmlError(HttpWebResponse resp, string src)
        {
            string ct = resp.ContentType;
            if (string.IsNullOrEmpty(ct)) return false;
            if (ct.IndexOf("text/html", StringComparison.OrdinalIgnoreCase) < 0) return false;
            string u = (src == null ? "" : src).ToLowerInvariant();
            if (u.EndsWith(".html") || u.EndsWith(".htm") || u.EndsWith(".shtml")) return false;
            return true;
        }
    }

    static class Mirrors
    {
        public const string Default =
            "DIRECT\r\n" +
            "https://hk.gh-proxy.com/\r\n" +
            "https://gh-proxy.com/\r\n" +
            "https://gh-proxy.net/\r\n" +
            "https://ghfast.top/\r\n" +
            "https://ghproxy.net/\r\n" +
            "https://ghproxy.cc/\r\n" +
            "https://ghps.cc/\r\n" +
            "https://gh.llkk.cc/\r\n" +
            "https://gitproxy.click/\r\n" +
            "https://github.moeyy.xyz/";

        public static List<string> Parse(string text)
        {
            List<string> list = new List<string>();
            if (text == null) text = "";
            string[] lines = text.Replace("\r", "").Split('\n');
            for (int i = 0; i < lines.Length; i++)
            {
                string line = lines[i].Trim();
                if (line.Length == 0) continue;
                if (line.StartsWith("#")) continue;
                list.Add(line);
            }
            return list;
        }

        public static string Combine(string prefix, string url)
        {
            if (prefix.Equals("DIRECT", StringComparison.OrdinalIgnoreCase)) return url;
            if (prefix.Contains("{url}")) return prefix.Replace("{url}", url);
            return prefix.TrimEnd('/') + "/" + url;
        }

        public static string Short(string prefix)
        {
            if (prefix.Equals("DIRECT", StringComparison.OrdinalIgnoreCase)) return "GitHub 直连";
            return prefix.Replace("https://", "").Replace("http://", "").TrimEnd('/');
        }
    }

    static class Probe
    {
        public static double Measure(string url, string proxy, out long totalSize, out string err, int sampleMs)
        {
            totalSize = -1;
            err = null;
            HttpWebRequest req = null;
            try
            {
                req = (HttpWebRequest)WebRequest.Create(url);
                req.UserAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) FastGet/1.0";
                req.Timeout = 8000;
                req.ReadWriteTimeout = 8000;
                req.Headers.Add("Accept-Encoding", "identity");
                req.AddRange(0, 8388607);
                req.Proxy = NetSetup.Make(proxy);
                using (HttpWebResponse resp = (HttpWebResponse)req.GetResponse())
                {
                    if (NetSetup.IsHtmlError(resp, url))
                    {
                        err = "镜像返回了网页错误页，不是文件";
                        return 0;
                    }
                    string cr = resp.Headers["Content-Range"];
                    if (!string.IsNullOrEmpty(cr))
                    {
                        int i = cr.LastIndexOf('/');
                        long tot;
                        if (i > 0 && long.TryParse(cr.Substring(i + 1).Trim(), out tot)) totalSize = tot;
                    }
                    else if (resp.ContentLength > 0 && resp.StatusCode == HttpStatusCode.OK)
                    {
                        totalSize = resp.ContentLength;
                    }
                    using (Stream s = resp.GetResponseStream())
                    {
                        byte[] buf = new byte[65536];
                        Stopwatch sw = Stopwatch.StartNew();
                        long got = 0;
                        while (sw.ElapsedMilliseconds < sampleMs && got < 8388608)
                        {
                            int n = s.Read(buf, 0, buf.Length);
                            if (n <= 0) break;
                            got += n;
                        }
                        sw.Stop();
                        double sec = sw.Elapsed.TotalSeconds;
                        if (sec < 0.2) sec = 0.2;
                        return got / sec;
                    }
                }
            }
            catch (Exception ex)
            {
                err = ex.Message;
                return 0;
            }
            finally
            {
                if (req != null) { try { req.Abort(); } catch { } }
            }
        }
    }

    class Seg
    {
        public long Start;
        public long End;
        public long Written;
        public bool Done;
        public bool Taken;
        public int Fails;
        public long Length { get { return End >= Start ? End - Start + 1 : 0; } }
    }

    class Downloader
    {
        public string SavePath;
        public List<string> Sources = new List<string>();
        public int Concurrency = 16;
        public long MaxBps = 0;   // 0 = 不限速
        long limitTotal = 0;
        Stopwatch limitSw = Stopwatch.StartNew();
        public string ProxyUrl;

        public long Size = -1;
        public volatile bool Stop;
        public volatile bool Pause;
        public bool SingleMode;
        public bool Finished;
        public string LastError;

        readonly object segLock = new object();
        readonly object ioLock = new object();
        List<Seg> segs = new List<Seg>();
        FileStream fs;
        int failedSegs;

        public string PartPath { get { return SavePath + ".part"; } }
        public string StatePath { get { return SavePath + ".part.state"; } }

        public long BytesCompleted()
        {
            long t = 0;
            lock (segLock)
            {
                for (int i = 0; i < segs.Count; i++)
                {
                    Seg s = segs[i];
                    t += s.Done ? s.Length : s.Written;
                }
            }
            return t;
        }

        public int SegCount { get { lock (segLock) { return segs.Count; } } }
        public int DoneCount
        {
            get
            {
                int n = 0;
                lock (segLock) { for (int i = 0; i < segs.Count; i++) if (segs[i].Done) n++; }
                return n;
            }
        }

        public void Init()
        {
            string dir = Path.GetDirectoryName(SavePath);
            if (!string.IsNullOrEmpty(dir) && !Directory.Exists(dir)) Directory.CreateDirectory(dir);

            if (Size <= 0) Size = DetectSize();

            // 拿不到文件大小（比如 chunked 传输）：退化成单连接顺序下载，边下边写
            if (Size <= 0)
            {
                Size = -1;
                SingleMode = true;
                segs.Add(new Seg { Start = 0, End = -1 });
                fs = new FileStream(PartPath, FileMode.Create, FileAccess.Write, FileShare.Read, 1 << 16);
                return;
            }

            if (File.Exists(SavePath) && new FileInfo(SavePath).Length == Size)
            {
                Finished = true;
                return;
            }

            if (SingleMode)
            {
                segs.Add(new Seg { Start = 0, End = Size - 1 });
                fs = new FileStream(PartPath, FileMode.Create, FileAccess.Write, FileShare.Read, 1 << 16);
                return;
            }

            BuildSegments();

            bool reuse = false;
            if (File.Exists(PartPath) && new FileInfo(PartPath).Length == Size) reuse = true;
            fs = new FileStream(PartPath, FileMode.OpenOrCreate, FileAccess.Write, FileShare.Read, 1 << 16);
            if (!reuse)
            {
                fs.SetLength(Size);
                try { if (File.Exists(StatePath)) File.Delete(StatePath); } catch { }
            }
            else
            {
                LoadState();
            }
        }

        long DetectSize()
        {
            for (int i = 0; i < Sources.Count; i++)
            {
                HttpWebRequest req = null;
                try
                {
                    req = (HttpWebRequest)WebRequest.Create(Sources[i]);
                    req.UserAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) FastGet/1.0";
                    req.Timeout = 15000;
                    req.ReadWriteTimeout = 15000;
                    req.Headers.Add("Accept-Encoding", "identity");
                    req.AddRange(0, 0);
                    req.Proxy = NetSetup.Make(ProxyUrl);
                    using (HttpWebResponse resp = (HttpWebResponse)req.GetResponse())
                    {
                        if (NetSetup.IsHtmlError(resp, Sources[i])) continue;
                        string cr = resp.Headers["Content-Range"];
                        if (!string.IsNullOrEmpty(cr))
                        {
                            int k = cr.LastIndexOf('/');
                            long tot;
                            if (k > 0 && long.TryParse(cr.Substring(k + 1).Trim(), out tot)) return tot;
                        }
                        if (resp.StatusCode == HttpStatusCode.OK && resp.ContentLength > 0)
                        {
                            SingleMode = true;
                            return resp.ContentLength;
                        }
                    }
                }
                catch { }
                finally { if (req != null) { try { req.Abort(); } catch { } } }
            }
            return -1;
        }

        void BuildSegments()
        {
            long segSize = Size / Math.Max(1, Concurrency * 4);
            if (segSize < (1L << 20)) segSize = 1L << 20;
            if (segSize > (8L << 20)) segSize = 8L << 20;

            long pos = 0;
            while (pos < Size)
            {
                long end = pos + segSize - 1;
                if (end >= Size) end = Size - 1;
                segs.Add(new Seg { Start = pos, End = end });
                pos = end + 1;
            }
        }

        void LoadState()
        {
            try
            {
                if (!File.Exists(StatePath)) return;
                string[] lines = File.ReadAllLines(StatePath);
                for (int i = 0; i < lines.Length; i++)
                {
                    string line = lines[i].Trim();
                    if (line.Length == 0) continue;
                    string[] p = line.Split('-');
                    if (p.Length != 2) continue;
                    long st, en;
                    if (!long.TryParse(p[0], out st)) continue;
                    if (!long.TryParse(p[1], out en)) continue;
                    foreach (Seg s in segs)
                        if (s.Start == st && s.End == en) { s.Done = true; s.Written = s.Length; }
                }
            }
            catch { }
        }

        void AppendState(Seg s)
        {
            try
            {
                using (StreamWriter w = new StreamWriter(StatePath, true, Encoding.ASCII))
                {
                    w.WriteLine(s.Start.ToString() + "-" + s.End.ToString());
                }
            }
            catch { }
        }

        public void Run()
        {
            if (Finished) return;
            int workers = SingleMode ? 1 : Math.Max(1, Math.Min(Concurrency, segs.Count));
            Thread[] ts = new Thread[workers];
            for (int i = 0; i < workers; i++)
            {
                ts[i] = new Thread(WorkerLoop);
                ts[i].IsBackground = true;
                ts[i].Start();
            }
            for (int i = 0; i < workers; i++) ts[i].Join();

            if (Stop) return;
            if (failedSegs > 0 || !AllDone())
            {
                LastError = "有分片下载失败（已尝试全部分片源），请稍后重试或更换镜像。已下载部分会保留，可续传。";
                try { if (fs != null) fs.Flush(true); } catch { }
                return;
            }
            Complete();
        }

        bool AllDone()
        {
            lock (segLock) { for (int i = 0; i < segs.Count; i++) if (!segs[i].Done) return false; }
            return true;
        }

        void WorkerLoop()
        {
            while (!Stop)
            {
                Seg s = TakeNext();
                if (s == null) return;
                while (Pause && !Stop) Thread.Sleep(200);
                if (Stop) return;

                bool ok = FetchSegment(s);
                lock (segLock)
                {
                    s.Taken = false;
                    if (ok)
                    {
                        s.Done = true;
                        s.Written = s.Length;
                        AppendState(s);
                        // 之前重试过的分片这次成功了，要把失败计数还回去。
                        // 否则“先失败两次、第三次成功”的分片下完了，整包仍会被误判为失败。
                        if (s.Fails > 0) { failedSegs -= s.Fails; s.Fails = 0; }
                    }
                    else if (!Stop) { s.Fails++; failedSegs++; }
                }
            }
        }

        Seg TakeNext()
        {
            lock (segLock)
            {
                for (int i = 0; i < segs.Count; i++)
                {
                    Seg s = segs[i];
                    if (!s.Done && !s.Taken && s.Fails < 3) { s.Taken = true; return s; }
                }
            }
            return null;
        }

        bool FetchSegment(Seg s)
        {
            int n = Sources.Count;
            if (n == 0) return false;
            int offset = (int)((s.Start / (8L << 20)) % n);
            for (int attempt = 0; attempt < n + 1 && !Stop; attempt++)
            {
                string src = Sources[(offset + attempt) % n];
                if (FetchOnce(s, src)) return true;
            }
            return false;
        }

        bool FetchOnce(Seg s, string src)
        {
            HttpWebRequest req = null;
            try
            {
                long from = s.Start + s.Written;
                if (s.End >= 0 && from > s.End) return true;

                req = (HttpWebRequest)WebRequest.Create(src);
                req.UserAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) FastGet/1.0";
                req.Timeout = 20000;
                req.ReadWriteTimeout = 20000;
                req.Headers.Add("Accept-Encoding", "identity");
                if (!SingleMode) req.AddRange(from, s.End);
                req.Proxy = NetSetup.Make(ProxyUrl);

                using (HttpWebResponse resp = (HttpWebResponse)req.GetResponse())
                {
                    if (NetSetup.IsHtmlError(resp, src)) return false;
                    if (!SingleMode && resp.StatusCode != HttpStatusCode.PartialContent) return false;

                    using (Stream rs = resp.GetResponseStream())
                    {
                        byte[] buf = new byte[131072];
                        long pos = from;
                        long end = s.End;
                        while ((end < 0 || pos <= end) && !Stop)
                        {
                            while (Pause && !Stop) Thread.Sleep(200);
                            if (Stop) return false;
                            int want = end < 0 ? buf.Length : (int)Math.Min((long)buf.Length, end - pos + 1);
                            int r = rs.Read(buf, 0, want);
                            if (r <= 0) break;
                            lock (ioLock)
                            {
                                fs.Seek(pos, SeekOrigin.Begin);
                                fs.Write(buf, 0, r);
                            }
                            pos += r;
                            s.Written += r;

                            // 限速：全局限速（所有连接合计），按"累计字节 / 允许速率"超前就睡
                            if (MaxBps > 0)
                            {
                                long allowed;
                                lock (ioLock) { limitTotal += r; allowed = limitTotal * 1000 / MaxBps; }
                                long actual = limitSw.ElapsedMilliseconds;
                                if (allowed > actual) Thread.Sleep((int)Math.Min(300, allowed - actual));
                            }
                        }
                        return end < 0 || pos > end;
                    }
                }
            }
            catch
            {
                return false;
            }
            finally
            {
                if (req != null) { try { req.Abort(); } catch { } }
            }
        }

        void Complete()
        {
            try
            {
                if (fs != null) { fs.Flush(true); fs.Close(); fs = null; }
            }
            catch { }

            FileInfo fi = new FileInfo(PartPath);
            bool okSize = Size > 0 ? (fi.Exists && fi.Length == Size) : (fi.Exists && fi.Length > 0);
            if (okSize)
            {
                if (Size <= 0) Size = fi.Length;
                if (File.Exists(SavePath)) File.Delete(SavePath);
                File.Move(PartPath, SavePath);
                try { if (File.Exists(StatePath)) File.Delete(StatePath); } catch { }
                Finished = true;
            }
            else
            {
                LastError = "文件大小与预期不符，可能下载被截断。";
            }
        }

        public static string Sha256(string path)
        {
            using (FileStream f = File.OpenRead(path))
            using (System.Security.Cryptography.SHA256 sha = System.Security.Cryptography.SHA256.Create())
            {
                byte[] h = sha.ComputeHash(f);
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < h.Length; i++) sb.Append(h[i].ToString("x2"));
                return sb.ToString();
            }
        }
    }

    static class GhApi
    {
        public class Asset
        {
            public string Name;
            public long Size;
            public string Url;
            public string Digest = "";   // sha256:xxx（GitHub 2025 起提供，老资产为空）
        }

        public class Release
        {
            public string Tag = "";
            public string Name = "";
            public string Published = "";
            public bool Prerelease;
            public List<Asset> Assets = new List<Asset>();
        }

        public static bool TryParseRepo(string url, out string owner, out string repo, out string tag)
        {
            owner = null; repo = null; tag = null;
            Match m = Regex.Match(url, @"github\.com/([^/\s]+)/([^/\s]+)", RegexOptions.IgnoreCase);
            if (!m.Success) return false;
            owner = m.Groups[1].Value;
            repo = m.Groups[2].Value;
            if (repo.EndsWith(".git")) repo = repo.Substring(0, repo.Length - 4);
            Match t = Regex.Match(url, @"/releases/tag/([^/?#\s]+)", RegexOptions.IgnoreCase);
            if (t.Success) tag = t.Groups[1].Value;
            return true;
        }

        // 只取最新版本的 tag（检查更新用，不解析资产，省流量）
        public static string LatestTag(string owner, string repo, string proxy, out string err)
        {
            err = null;
            string api = "https://api.github.com/repos/" + owner + "/" + repo + "/releases/latest";
            HttpWebRequest req = null;
            try
            {
                req = (HttpWebRequest)WebRequest.Create(api);
                req.UserAgent = "FastGet/1.0";
                req.Accept = "application/vnd.github+json";
                req.Timeout = 20000;
                req.ReadWriteTimeout = 20000;
                req.Proxy = NetSetup.Make(proxy);
                using (HttpWebResponse resp = (HttpWebResponse)req.GetResponse())
                using (StreamReader sr = new StreamReader(resp.GetResponseStream(), Encoding.UTF8))
                {
                    string json = sr.ReadToEnd();
                    Match t = Regex.Match(json, "\"tag_name\"\\s*:\\s*\"([^\"]+)\"");
                    if (!t.Success) { err = "没有 release"; return null; }
                    return t.Groups[1].Value;
                }
            }
            catch (WebException we)
            {
                HttpWebResponse hr = we.Response as HttpWebResponse;
                err = hr != null ? ("HTTP " + (int)hr.StatusCode) : we.Message;
                return null;
            }
            catch (Exception ex) { err = ex.Message; return null; }
            finally { try { if (req != null) req.Abort(); } catch { } }
        }

        // 某个版本的更新说明正文（markdown）
        public static string ReleaseBody(string owner, string repo, string tag, string proxy, out string err)
        {
            err = null;
            string api = "https://api.github.com/repos/" + owner + "/" + repo + "/releases/tags/" + tag;
            HttpWebRequest req = null;
            try
            {
                req = (HttpWebRequest)WebRequest.Create(api);
                req.UserAgent = "FastGet/1.0";
                req.Accept = "application/vnd.github+json";
                req.Timeout = 20000;
                req.ReadWriteTimeout = 20000;
                req.Proxy = NetSetup.Make(proxy);
                using (HttpWebResponse resp = (HttpWebResponse)req.GetResponse())
                using (StreamReader sr = new StreamReader(resp.GetResponseStream(), Encoding.UTF8))
                {
                    string json = sr.ReadToEnd();
                    Match b = Regex.Match(json, "\"body\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
                    if (!b.Success) { err = "这个版本没有说明"; return null; }
                    string body = Regex.Unescape(b.Groups[1].Value);
                    body = body.Replace("\\r\\n", "\n").Replace("\\n", "\n").Replace("\\\"", "\"");
                    return body;
                }
            }
            catch (WebException we)
            {
                HttpWebResponse hr = we.Response as HttpWebResponse;
                err = hr != null ? ("HTTP " + (int)hr.StatusCode) : we.Message;
                return null;
            }
            catch (Exception ex) { err = ex.Message; return null; }
            finally { try { if (req != null) req.Abort(); } catch { } }
        }

        public static bool IsDirectFile(string url)        {
            return url.IndexOf("/releases/download/", StringComparison.OrdinalIgnoreCase) >= 0
                || url.IndexOf("/releases/latest/download/", StringComparison.OrdinalIgnoreCase) >= 0;
        }

        public static List<Asset> GetAssets(string owner, string repo, string tag, string proxy)
        {
            List<string> rawMirrors = new List<string>();
            string err1;
            List<Asset> list = TryApi(owner, repo, tag, proxy, out err1);
            if (list.Count > 0) return list;

            // API 不可用（常见：403 频率限制 / 超时）→ 退回抓发布页 HTML
            string htmlErr;
            list = TryHtml(owner, repo, tag, proxy, out htmlErr);
            if (list.Count > 0) return list;

            throw new Exception("接口失败（" + err1 + "）；网页通道也失败（" + htmlErr + "）");
        }

        static List<Asset> TryApi(string owner, string repo, string tag, string proxy, out string err)
        {
            err = null;
            string api = tag == null
                ? "https://api.github.com/repos/" + owner + "/" + repo + "/releases/latest"
                : "https://api.github.com/repos/" + owner + "/" + repo + "/releases/tags/" + tag;

            HttpWebRequest req = null;
            try
            {
                req = (HttpWebRequest)WebRequest.Create(api);
                req.UserAgent = "FastGet/1.0";
                req.Accept = "application/vnd.github+json";
                req.Timeout = 25000;
                req.ReadWriteTimeout = 25000;
                req.Proxy = NetSetup.Make(proxy);
                using (HttpWebResponse resp = (HttpWebResponse)req.GetResponse())
                using (StreamReader sr = new StreamReader(resp.GetResponseStream(), Encoding.UTF8))
                {
                    string json = sr.ReadToEnd();
                    List<Asset> list = new List<Asset>();

                    // 每个文件块都以 browser_download_url 结尾，向前回溯取同名块里的 name / size，
                    // 不能用固定长度窗口 —— 块长度不固定（uploader 对象可长可短）
                    MatchCollection urls = Regex.Matches(json, "\"browser_download_url\"\\s*:\\s*\"([^\"]+)\"");
                    foreach (Match u in urls)
                    {
                        int start = Math.Max(0, u.Index - 6000);
                        string seg = json.Substring(start, u.Index - start);

                        MatchCollection names = Regex.Matches(seg, "\"name\"\\s*:\\s*\"([^\"]+)\"");
                        MatchCollection sizes = Regex.Matches(seg, "\"size\"\\s*:\\s*(\\d+)");

                        Asset a = new Asset();
                        a.Url = u.Groups[1].Value;
                        a.Name = names.Count > 0 ? names[names.Count - 1].Groups[1].Value : "";
                        if (a.Name.Length == 0)
                        {
                            string p2 = u.Groups[1].Value;
                            a.Name = Uri.UnescapeDataString(p2.Substring(p2.LastIndexOf('/') + 1));
                        }
                        if (sizes.Count > 0)
                        {
                            long sz;
                            if (long.TryParse(sizes[sizes.Count - 1].Groups[1].Value, out sz)) a.Size = sz;
                        }
                        // digest 在同一条资产的 browser_download_url 之前（可能为 null）：
                        // 只取"上一个 url 之后、本 url 之前"的那一个，避免误配到相邻资产
                        int lastUrlIdx = seg.LastIndexOf("\"browser_download_url\"");
                        foreach (Match d in Regex.Matches(seg, "\"digest\"\\s*:\\s*\"(?:sha256:)?([0-9a-fA-F]{64})\""))
                        {
                            if (d.Index > lastUrlIdx) a.Digest = d.Groups[1].Value.ToLowerInvariant();
                        }
                        list.Add(a);
                    }
                    if (list.Count == 0) err = "接口返回内容里没有找到发布文件";
                    return list;
                }
            }
            catch (WebException we)
            {
                HttpWebResponse hr = we.Response as HttpWebResponse;
                err = hr != null ? ("HTTP " + (int)hr.StatusCode) : we.Message;
                if (hr != null && (int)hr.StatusCode == 403) err = "HTTP 403（同一 IP 访问太频繁，被 GitHub 限流）";
                return new List<Asset>();
            }
            catch (Exception ex)
            {
                err = ex.Message;
                return new List<Asset>();
            }
            finally
            {
                if (req != null) { try { req.Abort(); } catch { } }
            }
        }

        // 抓发布页：/releases/expanded_assets/<tag> 只含文件列表，体积小、能用镜像加速
        static List<Asset> TryHtml(string owner, string repo, string tag, string proxy, out string err)
        {
            err = null;
            string realTag = tag;

            if (realTag == null)
            {
                string latest = "https://github.com/" + owner + "/" + repo + "/releases/latest";
                string finalUrl = null;
                string e2;
                FetchText(latest, proxy, out finalUrl, out e2);
                if (finalUrl != null)
                {
                    Match tm = Regex.Match(finalUrl, @"/releases/tag/([^/?#\s]+)");
                    if (tm.Success) realTag = tm.Groups[1].Value;
                }
            }

            if (realTag == null)
            {
                err = "没能确定发布版本号，请打开 releases 页面复制带 tag 的网址";
                return new List<Asset>();
            }

            string[] hosts = new string[] { "", "https://hk.gh-proxy.com/", "https://gh-proxy.com/", "https://ghproxy.net/" };
            string lastErr = null;
            for (int i = 0; i < hosts.Length; i++)
            {
                string pageUrl = "https://github.com/" + owner + "/" + repo + "/releases/expanded_assets/" + realTag;
                string full = hosts[i].Length == 0 ? pageUrl : hosts[i].TrimEnd('/') + "/" + pageUrl;
                string finalUrl;
                string e3;
                string html = FetchText(full, proxy, out finalUrl, out e3);
                if (html == null) { lastErr = e3; continue; }

                List<Asset> list = new List<Asset>();
                MatchCollection ms = Regex.Matches(html,
                    "href=\"/" + Regex.Escape(owner) + "/" + Regex.Escape(repo) + "/releases/download/"
                    + Regex.Escape(realTag) + "/([^\"]+)\"");
                foreach (Match m in ms)
                {
                    string name = WebUtility.UrlDecode(m.Groups[1].Value);
                    if (name.IndexOf('/') >= 0) continue;
                    bool dup = false;
                    foreach (Asset x in list) if (x.Name == name) { dup = true; break; }
                    if (dup) continue;
                    Asset a = new Asset();
                    a.Name = name;
                    a.Url = "https://github.com/" + owner + "/" + repo + "/releases/download/" + realTag + "/" + Uri.EscapeDataString(name);
                    list.Add(a);
                }
                if (list.Count > 0) return list;
                lastErr = "页面里没有解析到文件";
            }
            err = lastErr == null ? "抓取发布页失败" : lastErr;
            return new List<Asset>();
        }

        static string FetchText(string url, string proxy, out string finalUrl, out string err)
        {
            finalUrl = null; err = null;
            HttpWebRequest req = null;
            try
            {
                req = (HttpWebRequest)WebRequest.Create(url);
                req.UserAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) FastGet/1.0";
                req.Timeout = 25000;
                req.ReadWriteTimeout = 25000;
                req.AllowAutoRedirect = true;
                req.Proxy = NetSetup.Make(proxy);
                using (HttpWebResponse resp = (HttpWebResponse)req.GetResponse())
                {
                    finalUrl = resp.ResponseUri == null ? url : resp.ResponseUri.ToString();
                    using (StreamReader sr = new StreamReader(resp.GetResponseStream(), Encoding.UTF8))
                        return sr.ReadToEnd();
                }
            }
            catch (WebException we)
            {
                HttpWebResponse hr = we.Response as HttpWebResponse;
                err = hr != null ? ("HTTP " + (int)hr.StatusCode) : we.Message;
                return null;
            }
            catch (Exception ex)
            {
                err = ex.Message;
                return null;
            }
            finally
            {
                if (req != null) { try { req.Abort(); } catch { } }
            }
        }
    }
    static class Gh
    {
        public static List<GhApi.Release> GetReleases(string owner, string repo, string proxy, out string err)
        {
            err = null;
            string api = "https://api.github.com/repos/" + owner + "/" + repo + "/releases?per_page=15";
            HttpWebRequest req = null;
            try
            {
                req = (HttpWebRequest)WebRequest.Create(api);
                req.UserAgent = "FastGet/1.1";
                req.Accept = "application/vnd.github+json";
                req.Timeout = 25000;
                req.ReadWriteTimeout = 25000;
                req.Proxy = NetSetup.Make(proxy);
                using (HttpWebResponse resp = (HttpWebResponse)req.GetResponse())
                using (StreamReader sr = new StreamReader(resp.GetResponseStream(), Encoding.UTF8))
                {
                    string json = sr.ReadToEnd();
                    List<GhApi.Release> list = new List<GhApi.Release>();
                    MatchCollection tags = Regex.Matches(json, "\"tag_name\"\\s*:\\s*\"([^\"]+)\"");
                    for (int i = 0; i < tags.Count; i++)
                    {
                        int start = tags[i].Index;
                        int end = (i + 1 < tags.Count) ? tags[i + 1].Index : json.Length;
                        if (end <= start) continue;
                        string region = json.Substring(start, end - start);

                        GhApi.Release r = new GhApi.Release();
                        r.Tag = tags[i].Groups[1].Value;
                        r.Prerelease = region.IndexOf("\"prerelease\":true", StringComparison.OrdinalIgnoreCase) >= 0;
                        Match pd = Regex.Match(region, "\"published_at\"\\s*:\\s*\"([^\"]+)\"");
                        r.Published = pd.Success ? pd.Groups[1].Value : "";
                        Match nm = Regex.Match(region, "\"name\"\\s*:\\s*\"([^\"]+)\"");
                        r.Name = nm.Success ? nm.Groups[1].Value : r.Tag;

                        MatchCollection urls = Regex.Matches(region, "\"browser_download_url\"\\s*:\\s*\"([^\"]+)\"");
                        foreach (Match u in urls)
                        {
                            int segStart = Math.Max(0, u.Index - 6000);
                            string seg = region.Substring(segStart, u.Index - segStart);
                            MatchCollection names = Regex.Matches(seg, "\"name\"\\s*:\\s*\"([^\"]+)\"");
                            MatchCollection sizes = Regex.Matches(seg, "\"size\"\\s*:\\s*(\\d+)");
                            GhApi.Asset a = new GhApi.Asset();
                            a.Url = u.Groups[1].Value;
                            a.Name = names.Count > 0 ? names[names.Count - 1].Groups[1].Value : "";
                            if (a.Name.Length == 0)
                            {
                                string p2 = a.Url;
                                a.Name = Uri.UnescapeDataString(p2.Substring(p2.LastIndexOf('/') + 1));
                            }
                            if (sizes.Count > 0)
                            {
                                long sz;
                                if (long.TryParse(sizes[sizes.Count - 1].Groups[1].Value, out sz)) a.Size = sz;
                            }
                            // digest 在本条 url 之前，取最近的、且在上一个 url 之后的那一个
                            int lastU = seg.LastIndexOf("\"browser_download_url\"");
                            foreach (Match dg in Regex.Matches(seg, "\"digest\"\\s*:\\s*\"(?:sha256:)?([0-9a-fA-F]{64})\""))
                                if (dg.Index > lastU) a.Digest = dg.Groups[1].Value.ToLowerInvariant();
                            r.Assets.Add(a);
                        }
                        list.Add(r);
                    }
                    if (list.Count > 0) return list;
                    err = "接口里没有版本信息";
                }
            }
            catch (WebException we)
            {
                HttpWebResponse hr = we.Response as HttpWebResponse;
                err = hr != null ? ("HTTP " + (int)hr.StatusCode) : we.Message;
                if (hr != null && (int)hr.StatusCode == 403) err = "HTTP 403（同一 IP 访问太频繁，被 GitHub 限流）";
            }
            catch (Exception ex) { err = ex.Message; }
            finally
            {
                if (req != null) { try { req.Abort(); } catch { } }
            }

            // 兜底：只取最新一版（可能是抓网页得到的，大小未知）
            // 只有“被限流 / 找不到”才值得改用网页兜底；纯粹网络超时就别硬试，免得界面卡很久
            if (err != null && err.IndexOf("403") < 0 && err.IndexOf("404") < 0) return new List<GhApi.Release>();
            try
            {
                string e2;
                List<GhApi.Asset> only = GhApi.GetAssets(owner, repo, null, proxy);
                if (only.Count > 0)
                {
                    GhApi.Release r = new GhApi.Release();
                    r.Tag = "最新版本";
                    r.Name = "最新版本";
                    r.Assets = only;
                    List<GhApi.Release> one = new List<GhApi.Release>();
                    one.Add(r);
                    return one;
                }
                e2 = "没有文件";
                if (err == null) err = e2;
            }
            catch (Exception ex2)
            {
                if (err == null) err = ex2.Message;
            }
            return new List<GhApi.Release>();
        }

        public static string PlatformOf(string name)
        {
            string n = (name == null ? "" : name).ToLowerInvariant();
            if (n.EndsWith(".exe") || n.EndsWith(".msi") || n.EndsWith(".msix")) return "Windows";
            if (n.EndsWith(".dmg") || n.EndsWith(".pkg")) return "macOS";
            if (n.EndsWith(".deb") || n.EndsWith(".rpm") || n.EndsWith(".appimage")) return "Linux";
            if (n.Contains("windows") || n.Contains("win64") || n.Contains("win32") || n.Contains("_win")) return "Windows";
            if (n.Contains("macos") || n.Contains("darwin") || n.Contains("osx") || n.Contains("-mac")) return "macOS";
            if (n.Contains("linux")) return "Linux";
            return "其它";
        }

        public static string ArchOf(string name)
        {
            string n = (name == null ? "" : name).ToLowerInvariant();
            if (n.Contains("arm64") || n.Contains("aarch64") || n.Contains("m1") || n.Contains("m2")) return "ARM64";
            if (n.Contains("universal")) return "通用";
            if (n.Contains("x64") || n.Contains("amd64") || n.Contains("x86_64") || n.Contains("win64") || n.Contains("64bit")) return "x64";
            if (n.Contains("ia32") || n.Contains("i386") || n.Contains("x86") || n.Contains("win32") || n.Contains("32bit") || n.Contains("386")) return "x86";
            return "—";
        }
    }
}