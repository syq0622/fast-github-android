using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.Text;
using System.Threading;

namespace FastGet
{
    static class Cli
    {
        static StringBuilder log = new StringBuilder();

        static void W(string s)
        {
            log.AppendLine(s);
            try { Console.WriteLine(s); } catch { }
        }

        public static int Run(string[] args)
        {
            string url = null, outPath = null, proxy = null, mirrorsText = Mirrors.Default, logPath = null;
            int threads = 16;
            int maxSec = 0;
            bool probeOnly = false;
            string parseUrl = null;

            for (int i = 1; i < args.Length; i++)
            {
                string k = args[i];
                string v = i + 1 < args.Length ? args[i + 1] : null;
                if (k == "--url") { url = v; i++; }
                else if (k == "--out") { outPath = v; i++; }
                else if (k == "--threads") { int.TryParse(v, out threads); i++; }
                else if (k == "--mirrors") { mirrorsText = v.Replace(";", "\r\n"); i++; }
                else if (k == "--proxy") { proxy = v; i++; }
                else if (k == "--log") { logPath = v; i++; }
                else if (k == "--max-seconds") { int.TryParse(v, out maxSec); i++; }
                else if (k == "--probe-only") { probeOnly = true; }
                else if (k == "--parse") { parseUrl = v; i++; }
            }

            if (parseUrl != null)
            {
                string o, r, tg;
                if (!GhApi.TryParseRepo(parseUrl, out o, out r, out tg))
                {
                    W("不是 GitHub 仓库地址: " + parseUrl);
                    if (logPath != null) File.WriteAllText(logPath, log.ToString(), Encoding.UTF8);
                    return 2;
                }
                W("仓库: " + o + "/" + r + "   版本: " + (tg == null ? "(最新)" : tg));
                try
                {
                    List<GhApi.Asset> list = GhApi.GetAssets(o, r, tg, proxy);
                    W("解析到 " + list.Count + " 个文件:");
                    for (int i = 0; i < list.Count; i++)
                    {
                        GhApi.Asset a = list[i];
                        W("  " + a.Name + "   " + (a.Size > 0 ? (a.Size / 1048576.0).ToString("0.0") + " MB" : "(大小未知)") + "   " + a.Url);
                    }
                }
                catch (Exception ex)
                {
                    W("解析失败: " + ex.Message);
                    if (logPath != null) File.WriteAllText(logPath, log.ToString(), Encoding.UTF8);
                    return 1;
                }
                if (logPath != null) File.WriteAllText(logPath, log.ToString(), Encoding.UTF8);
                return 0;
            }

            if (url == null)
            {
                W("用法: FastGet.exe --test --url <地址> [--out <路径>] [--threads 16] [--mirrors \"DIRECT;https://x/\"] [--max-seconds 30] [--probe-only] [--log <日志>]");
                return 2;
            }

            List<string> raw = Mirrors.Parse(mirrorsText);
            if (raw.Count == 0) raw.Add("DIRECT");

            W("== 测速 ==");
            List<KeyValuePair<string, double>> res = new List<KeyValuePair<string, double>>();
            long total = -1;
            {
                object lk = new object();
                int pending = raw.Count;
                ManualResetEvent finished = new ManualResetEvent(false);
                double[] spdArr = new double[raw.Count];
                string[] errArr = new string[raw.Count];
                for (int i = 0; i < raw.Count; i++)
                {
                    int idx = i;
                    ThreadPool.QueueUserWorkItem(delegate
                    {
                        long ts; string err;
                        double spd = Probe.Measure(Mirrors.Combine(raw[idx], url), proxy, out ts, out err, 2500);
                        spdArr[idx] = spd; errArr[idx] = err;
                        if (ts > 0) { lock (lk) { total = ts; } }
                        if (Interlocked.Decrement(ref pending) == 0) finished.Set();
                    });
                }
                finished.WaitOne(20000);
                for (int i = 0; i < raw.Count; i++)
                {
                    double spd = spdArr[i];
                    res.Add(new KeyValuePair<string, double>(raw[i], spd));
                    W(string.Format("  {0,-26} {1,8:0.00} MB/s  {2}", Mirrors.Short(raw[i]), spd / 1048576.0,
                        spd > 0 ? "" : ("失败: " + (errArr[i] == null ? "超时" : errArr[i]))));
                }
            }
            res.Sort(delegate (KeyValuePair<string, double> a, KeyValuePair<string, double> b) { return b.Value.CompareTo(a.Value); });

            W("== 结论 ==");
            W("  文件大小: " + (total > 0 ? total.ToString() + " (" + (total / 1048576.0).ToString("0.0") + " MB)" : "未知"));
            W("  单连接最好: " + Mirrors.Short(res[0].Key) + "  " + (res[0].Value / 1048576.0).ToString("0.00") + " MB/s");

            if (probeOnly || outPath == null)
            {
                if (logPath != null) File.WriteAllText(logPath, log.ToString(), Encoding.UTF8);
                return 0;
            }

            List<string> srcs = new List<string>();
            for (int i = 0; i < res.Count; i++) if (res[i].Value > 0) srcs.Add(Mirrors.Combine(res[i].Key, url));
            if (srcs.Count == 0) srcs.Add(Mirrors.Combine(raw[0], url));

            Downloader d = new Downloader();
            d.SavePath = outPath;
            d.Sources = srcs;
            d.Concurrency = threads;
            d.ProxyUrl = proxy;
            try
            {
                d.Init();
            }
            catch (Exception ex)
            {
                W("== 初始化失败 ==\n  " + ex.Message);
                if (logPath != null) File.WriteAllText(logPath, log.ToString(), Encoding.UTF8);
                return 3;
            }

            W("== 下载 ==");
            W("  分片: " + d.SegCount + "  连接: " + threads + "  目标: " + outPath
                + (d.Size > 0 ? "" : "  （未取到文件大小，单连接顺序下载）"));

            Thread th = new Thread(d.Run);
            th.IsBackground = true;
            th.Start();

            Stopwatch sw = Stopwatch.StartNew();
            long last = 0;
            double peak = 0;
            while (th.IsAlive)
            {
                Thread.Sleep(1000);
                long cur = d.BytesCompleted();
                double spd = cur - last;
                last = cur;
                if (spd > peak) peak = spd;
                if (d.Size > 0)
                    W(string.Format("  {0,7:0.0}s  {1,8:0.0} MB  {2,6:0.00} MB/s  {3,5:0.0}%", sw.Elapsed.TotalSeconds,
                        cur / 1048576.0, spd / 1048576.0, cur * 100.0 / d.Size));
                else
                    W(string.Format("  {0,7:0.0}s  {1,8:0.0} MB  {2,6:0.00} MB/s", sw.Elapsed.TotalSeconds,
                        cur / 1048576.0, spd / 1048576.0));
                if (maxSec > 0 && sw.Elapsed.TotalSeconds >= maxSec)
                {
                    d.Stop = true;
                    W("  [达到 --max-seconds 上限，停止]");
                    break;
                }
            }
            th.Join(6000);

            W("== 结果 ==");
            W("  完成: " + d.Finished.ToString() + "  已下: " + (d.BytesCompleted() / 1048576.0).ToString("0.0") + " MB"
                + "  峰值: " + (peak / 1048576.0).ToString("0.00") + " MB/s  用时: " + sw.Elapsed.TotalSeconds.ToString("0.0") + "s");
            if (d.LastError != null) W("  错误: " + d.LastError);
            if (d.Finished) W("  SHA256: " + Downloader.Sha256(d.SavePath));

            if (logPath != null) File.WriteAllText(logPath, log.ToString(), Encoding.UTF8);
            return d.Finished ? 0 : 1;
        }
    }
}
