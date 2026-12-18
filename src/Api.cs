using System;
using System.Collections.Generic;
using System.Globalization;
using System.IO;
using System.Net;
using System.Security.Cryptography;
using System.Text;
using System.Threading;
using System.Text.RegularExpressions;
using System.Web.Script.Serialization;

namespace FastGet
{
    // ============================ HTTP ============================
    static class Hx
    {
        public static string Get(string url, string token, int timeoutMs)
        {
            HttpWebRequest req = (HttpWebRequest)WebRequest.Create(url);
            req.UserAgent = "FastGitHub/2.0";
            req.Accept = "application/vnd.github+json, text/html";
            req.Timeout = timeoutMs;
            req.ReadWriteTimeout = timeoutMs;
            req.AutomaticDecompression = DecompressionMethods.GZip | DecompressionMethods.Deflate;
            req.Proxy = NetSetup.Make("");
            if (!string.IsNullOrEmpty(token)) req.Headers["Authorization"] = "Bearer " + token;
            try
            {
                using (HttpWebResponse resp = (HttpWebResponse)req.GetResponse())
                using (Stream s = resp.GetResponseStream())
                using (StreamReader sr = new StreamReader(s, Encoding.UTF8))
                    return sr.ReadToEnd();
            }
            finally { try { req.Abort(); } catch { } }
        }

        public static string GetAuth(string url, string authHeader, int timeoutMs)
        {
            HttpWebRequest req = (HttpWebRequest)WebRequest.Create(url);
            req.UserAgent = "FastGitHub/2.0";
            req.Timeout = timeoutMs;
            req.ReadWriteTimeout = timeoutMs;
            req.Proxy = NetSetup.Make("");
            if (!string.IsNullOrEmpty(authHeader)) req.Headers["Authorization"] = authHeader;
            try
            {
                using (HttpWebResponse resp = (HttpWebResponse)req.GetResponse())
                using (Stream s = resp.GetResponseStream())
                using (StreamReader sr = new StreamReader(s, Encoding.UTF8))
                    return sr.ReadToEnd();
            }
            finally { try { req.Abort(); } catch { } }
        }

        public static string PostForm(string url, string authHeader, string body, int timeoutMs)
        {
            byte[] data = Encoding.UTF8.GetBytes(body);
            HttpWebRequest req = (HttpWebRequest)WebRequest.Create(url);
            req.Method = "POST";
            req.UserAgent = "FastGitHub/2.0";
            req.ContentType = "application/x-www-form-urlencoded";
            req.Timeout = timeoutMs;
            req.ReadWriteTimeout = timeoutMs;
            req.Proxy = NetSetup.Make("");
            if (!string.IsNullOrEmpty(authHeader)) req.Headers["Authorization"] = authHeader;
            req.ContentLength = data.Length;
            try
            {
                using (Stream s = req.GetRequestStream()) s.Write(data, 0, data.Length);
                using (HttpWebResponse resp = (HttpWebResponse)req.GetResponse())
                using (Stream s = resp.GetResponseStream())
                using (StreamReader sr = new StreamReader(s, Encoding.UTF8))
                    return sr.ReadToEnd();
            }
            finally { try { req.Abort(); } catch { } }
        }

        // 带 Accept 头的表单提交（设备码登录用）
        public static string PostFormAccept(string url, string body, string accept, int timeoutMs)
        {
            return PostFormAccept(url, body, accept, timeoutMs, NetSetup.Make(""));
        }

        // 指定代理的版本：proxy 传 NetSetup.Bypass 表示强制直连
        public static string PostFormAccept(string url, string body, string accept, int timeoutMs, IWebProxy proxy)
        {
            byte[] data = Encoding.UTF8.GetBytes(body);
            HttpWebRequest req = (HttpWebRequest)WebRequest.Create(url);
            req.Method = "POST";
            req.UserAgent = "FastGitHub/4.0";
            req.ContentType = "application/x-www-form-urlencoded";
            req.Accept = accept;
            req.KeepAlive = false;
            req.Timeout = timeoutMs;
            req.ReadWriteTimeout = timeoutMs;
            req.Proxy = proxy;
            req.ContentLength = data.Length;
            try
            {
                using (Stream s = req.GetRequestStream()) s.Write(data, 0, data.Length);
                using (HttpWebResponse resp = (HttpWebResponse)req.GetResponse())
                using (Stream s = resp.GetResponseStream())
                using (StreamReader sr = new StreamReader(s, Encoding.UTF8))
                    return sr.ReadToEnd();
            }
            finally { try { req.Abort(); } catch { } }
        }

        public static string StatusOf(Exception ex)
        {
            WebException we = ex as WebException;
            if (we == null) return ex.Message;
            HttpWebResponse r = we.Response as HttpWebResponse;
            if (r == null) return we.Status.ToString();
            return "HTTP " + (int)r.StatusCode;
        }

        // JSON 提交（Gist 同步用）
        public static string PostJson(string url, string token, string body, string method, int timeoutMs)
        {
            byte[] data = Encoding.UTF8.GetBytes(body);
            HttpWebRequest req = (HttpWebRequest)WebRequest.Create(url);
            req.Method = method;
            req.UserAgent = "FastGitHub/3.0";
            req.ContentType = "application/json; charset=utf-8";
            req.Accept = "application/vnd.github+json";
            req.Timeout = timeoutMs;
            req.ReadWriteTimeout = timeoutMs;
            req.Proxy = NetSetup.Make("");
            if (!string.IsNullOrEmpty(token)) req.Headers["Authorization"] = "Bearer " + token;
            req.ContentLength = data.Length;
            try
            {
                using (Stream s = req.GetRequestStream()) s.Write(data, 0, data.Length);
                using (HttpWebResponse resp = (HttpWebResponse)req.GetResponse())
                using (Stream s = resp.GetResponseStream())
                using (StreamReader sr = new StreamReader(s, Encoding.UTF8))
                    return sr.ReadToEnd();
            }
            finally { try { req.Abort(); } catch { } }
        }
    }

    // ============================ 数据模型 ============================
    class Repo
    {
        public string Full = "";
        public string Owner = "";
        public string Name = "";
        public string Desc = "";
        public string DescZh = "";
        public bool Translated;
        public string Url = "";
        public string Lang = "";
        public string License = "";
        public string Homepage = "";
        public string Topics = "";
        public long Stars;
        public long Forks;
        public long Watchers;
        public long OpenIssues;
        public DateTime Pushed = DateTime.MinValue;
        public DateTime Created = DateTime.MinValue;
        public bool Archived;
        public string DefaultBranch = "main";
        public string AvatarUrl = "";

        public string StarsText { get { return Num(Stars); } }
        public string ForksText { get { return Num(Forks); } }

        public static string Num(long n)
        {
            if (n >= 100000) return (n / 1000).ToString("0") + "k";
            if (n >= 1000) return (n / 1000.0).ToString("0.0") + "k";
            return n.ToString();
        }

        public string Ago()
        {
            if (Pushed == DateTime.MinValue) return "";
            TimeSpan t = DateTime.UtcNow - Pushed;
            if (t.TotalDays < 1) return "今天更新";
            if (t.TotalDays < 2) return "1 天前更新";
            if (t.TotalDays < 30) return ((int)t.TotalDays) + " 天前更新";
            if (t.TotalDays < 365) return ((int)(t.TotalDays / 30)) + " 个月前更新";
            return ((int)(t.TotalDays / 365)) + " 年前更新";
        }
    }

    // ============================ GitHub ============================
    static class GitHubApi
    {
        public static string Token = "";
        static readonly JavaScriptSerializer Js = new JavaScriptSerializer();

        static Dictionary<string, object> AsDict(object o) { return o as Dictionary<string, object>; }

        static string S(Dictionary<string, object> d, string k)
        {
            object v;
            if (d == null || !d.TryGetValue(k, out v) || v == null) return "";
            return v.ToString();
        }

        static long L(Dictionary<string, object> d, string k)
        {
            object v;
            if (d == null || !d.TryGetValue(k, out v) || v == null) return 0;
            long n;
            if (long.TryParse(v.ToString(), out n)) return n;
            return 0;
        }

        static DateTime Date(Dictionary<string, object> d, string k)
        {
            string s = S(d, k);
            DateTime t;
            if (DateTime.TryParse(s, CultureInfo.InvariantCulture, DateTimeStyles.AdjustToUniversal, out t)) return t;
            return DateTime.MinValue;
        }

        static Repo FromJson(Dictionary<string, object> d)
        {
            Repo r = new Repo();
            r.Full = S(d, "full_name");
            r.Name = S(d, "name");
            Dictionary<string, object> own = AsDict(d.ContainsKey("owner") ? d["owner"] : null);
            r.Owner = own != null ? S(own, "login") : (r.Full.IndexOf('/') > 0 ? r.Full.Substring(0, r.Full.IndexOf('/')) : "");
            if (own != null) r.AvatarUrl = S(own, "avatar_url");
            r.Desc = S(d, "description");
            r.Url = S(d, "html_url");
            r.Lang = S(d, "language");
            Dictionary<string, object> lic = AsDict(d.ContainsKey("license") ? d["license"] : null);
            r.License = lic != null ? S(lic, "spdx_id") : "";
            if (r.License == "NOASSERTION") r.License = "";
            r.Homepage = S(d, "homepage");
            r.Stars = L(d, "stargazers_count");
            r.Forks = L(d, "forks_count");
            r.Watchers = L(d, "watchers_count");
            r.OpenIssues = L(d, "open_issues_count");
            r.Pushed = Date(d, "pushed_at");
            r.Created = Date(d, "created_at");
            r.DefaultBranch = S(d, "default_branch");
            if (r.DefaultBranch.Length == 0) r.DefaultBranch = "main";
            object arch;
            r.Archived = d.TryGetValue("archived", out arch) && arch != null && arch.ToString().ToLower() == "true";
            object tp;
            if (d.TryGetValue("topics", out tp) && tp is object[])
            {
                StringBuilder sb = new StringBuilder();
                foreach (object t in (object[])tp) { if (sb.Length > 0) sb.Append(" · "); sb.Append(t); }
                r.Topics = sb.ToString();
            }
            return r;
        }

        public static List<Repo> Search(string query, string sort, int perPage, out string err)
        {
            err = null;
            string url = "https://api.github.com/search/repositories?q=" + Uri.EscapeDataString(query)
                + "&sort=" + sort + "&order=desc&per_page=" + perPage.ToString();
            try
            {
                string json = Hx.Get(url, Token, 25000);
                Dictionary<string, object> root = AsDict(Js.DeserializeObject(json));
                List<Repo> list = new List<Repo>();
                object items;
                if (root != null && root.TryGetValue("items", out items) && items is object[])
                {
                    foreach (object it in (object[])items)
                    {
                        Dictionary<string, object> d = AsDict(it);
                        if (d != null) list.Add(FromJson(d));
                    }
                }
                return list;
            }
            catch (Exception ex) { err = TranslateErr(Hx.StatusOf(ex)); return new List<Repo>(); }
        }

        public static Repo Get(string owner, string name, out string err)
        {
            err = null;
            try
            {
                string json = Hx.Get("https://api.github.com/repos/" + owner + "/" + name, Token, 25000);
                return FromJson(AsDict(Js.DeserializeObject(json)));
            }
            catch (Exception ex) { err = TranslateErr(Hx.StatusOf(ex)); return null; }
        }

        // README：取回 markdown 后去掉标记，截取一段可读文本
        public static string Readme(string owner, string name, int maxChars, out string err)
        {
            err = null;
            try
            {
                string json = Hx.Get("https://api.github.com/repos/" + owner + "/" + name + "/readme", Token, 25000);
                Dictionary<string, object> d = AsDict(Js.DeserializeObject(json));
                string b64 = S(d, "content").Replace("\n", "").Replace("\r", "");
                if (b64.Length == 0) { err = "没有 README"; return ""; }
                byte[] raw = Convert.FromBase64String(b64);
                string md = Encoding.UTF8.GetString(raw);
                string plain = Markdown2Text(md);
                if (plain.Length > maxChars) plain = plain.Substring(0, maxChars) + " …";
                return plain;
            }
            catch (Exception ex) { err = TranslateErr(Hx.StatusOf(ex)); return ""; }
        }

        static string Markdown2Text(string md)
        {
            string s = md;
            s = Regex.Replace(s, "```[\\s\\S]*?```", " ");            // 代码块
            s = Regex.Replace(s, "<!--[\\s\\S]*?-->", " ");
            s = Regex.Replace(s, "<[^>]+>", " ");                      // HTML 标签
            s = Regex.Replace(s, "!\\[[^\\]]*\\]\\([^)]*\\)", " ");     // 图片
            s = Regex.Replace(s, "\\[([^\\]]*)\\]\\([^)]*\\)", "$1");   // 链接留文字
            s = Regex.Replace(s, "(?m)^\\s{0,3}#{1,6}\\s*", "");        // 标题符号
            s = Regex.Replace(s, "(?m)^\\s*[-*+]\\s+", "· ");           // 列表
            s = Regex.Replace(s, "(?m)^\\s*>\\s?", "");
            s = Regex.Replace(s, "[`*_~|]", "");
            s = Regex.Replace(s, "\\r", "");
            s = Regex.Replace(s, "\\n{2,}", "\n");
            s = Regex.Replace(s, "[ \\t]{2,}", " ");
            return s.Trim();
        }

        // 热门榜：抓 github.com/trending（不需要 token），失败再用搜索接口兜底
        public static List<Repo> Trending(string lang, string since, out string err)
        {
            err = null;
            string path = "https://github.com/trending";
            string sub = "";
            if (!string.IsNullOrEmpty(lang) && lang != "全部语言") sub += "/" + Uri.EscapeDataString(lang.ToLowerInvariant().Replace(" ", "-"));
            if (!string.IsNullOrEmpty(since)) sub += "?since=" + since;
            string url = path + sub;

            // 依次尝试：直连 → 香港中转 → 公共中转（每步都短超时，避免卡住界面）
            string[] tries = new string[] { url, "https://hk.gh-proxy.com/" + url, "https://gh-proxy.com/" + url };
            for (int i = 0; i < tries.Length; i++)
            {
                try
                {
                    string html = Hx.Get(tries[i], i == 0 ? Token : null, i == 0 ? 9000 : 8000);
                    List<Repo> list = ParseTrending(html);
                    int good = 0;
                    for (int k = 0; k < list.Count; k++) if (list[k].Stars > 0) good++;
                    if (good >= 3) return list;
                    if (list.Count > 0) err = "中转返回的页面不对，换下一条通道";
                }
                catch (Exception ex) { err = TranslateErr(Hx.StatusOf(ex)); }
            }

            // 兜底：用搜索接口按“最近活跃 + 高星”近似，日期按当前时间算
            DateTime from = DateTime.UtcNow.AddDays(since == "monthly" ? -30 : (since == "weekly" ? -7 : -1));
            string q = "stars:>50 pushed:>" + from.ToString("yyyy-MM-dd");
            if (!string.IsNullOrEmpty(lang) && lang != "全部语言") q += " language:" + lang;
            List<Repo> fb = Search(q, "stars", 25, out err);
            if (fb.Count > 0) return fb;
            return new List<Repo>();
        }

        static List<Repo> ParseTrending(string html)
        {
            List<Repo> list = new List<Repo>();
            MatchCollection arts = Regex.Matches(html, "<article[\\s\\S]*?</article>");
            foreach (Match a in arts)
            {
                string block = a.Value;
                Match link = Regex.Match(block, "href=\"/([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+)/stargazers\"");
                if (!link.Success) link = Regex.Match(block, "<h2[^>]*>[\\s\\S]*?href=\"/([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+)\"");
                if (!link.Success) continue;
                Repo r = new Repo();
                r.Owner = link.Groups[1].Value;
                r.Name = link.Groups[2].Value;
                r.Full = r.Owner + "/" + r.Name;
                r.Url = "https://github.com/" + r.Full;

                Match d = Regex.Match(block, "<p[^>]*>([\\s\\S]*?)</p>");
                if (d.Success)
                {
                    string desc = Regex.Replace(d.Groups[1].Value, "<[^>]+>", " ");
                    r.Desc = WebUtility.HtmlDecode(desc).Trim();
                }
                Match st = Regex.Match(block, "href=\"/[^\"]+/stargazers\"[^>]*>\\s*([0-9,]+)");
                if (st.Success) r.Stars = ParseNum(st.Groups[1].Value);
                Match fk = Regex.Match(block, "href=\"/[^\"]+/forks\"[^>]*>\\s*([0-9,]+)");
                if (fk.Success) r.Forks = ParseNum(fk.Groups[1].Value);
                Match lg = Regex.Match(block, "itemprop=\"programmingLanguage\">([^<]+)<");
                r.Lang = lg.Success ? lg.Groups[1].Value.Trim() : "";
                Match tod = Regex.Match(block, "relative-time[^>]*datetime=\"([^\"]+)\"");
                if (tod.Success)
                {
                    DateTime t;
                    if (DateTime.TryParse(tod.Groups[1].Value, CultureInfo.InvariantCulture, DateTimeStyles.AdjustToUniversal, out t)) r.Pushed = t;
                }
                list.Add(r);
            }
            return list;
        }

        static long ParseNum(string s)
        {
            long n;
            if (long.TryParse(s.Replace(",", ""), out n)) return n;
            return 0;
        }

        public static string TranslateErr(string s)
        {
            if (s == "HTTP 403") return "HTTP 403（访问太频繁被限流，可在“设置”里填 GitHub Token 提高额度）";
            if (s == "HTTP 404") return "HTTP 404（仓库或内容不存在）";
            if (s == "HTTP 401") return "HTTP 401（Token 无效）";
            return s;
        }
    }

    // ============================ 翻译 ============================
    static class Trans
    {
        public static string Key = "";
        public static string Engine = "auto";      // auto / deepl / baidu / free / off
        public static string BaiduId = "";
        public static string BaiduKey = "";
        public static string TargetLang = "ZH";    // ZH / ZH-HANT / EN
        public static bool AutoDesc = true;
        public static bool LowQuotaSwitch = true;  // DeepL 额度低于 10% 自动走百度/免费

        static readonly Dictionary<string, string> Mem = new Dictionary<string, string>();
        static string cachePath;
        static bool loaded;

        public static string CachePath
        {
            get
            {
                if (cachePath == null)
                    cachePath = Path.Combine(Path.GetDirectoryName(System.Windows.Forms.Application.ExecutablePath), "trans_cache.txt");
                return cachePath;
            }
        }

        static void LoadCache()
        {
            if (loaded) return;
            loaded = true;
            try
            {
                if (!File.Exists(CachePath)) return;
                foreach (string line in File.ReadAllLines(CachePath, Encoding.UTF8))
                {
                    int tab = line.IndexOf('\t');
                    if (tab <= 0) continue;
                    Mem[line.Substring(0, tab)] = line.Substring(tab + 1);
                }
            }
            catch { }
        }

        static string Hash(string s)
        {
            using (SHA1 sha = SHA1.Create())
            {
                byte[] h = sha.ComputeHash(Encoding.UTF8.GetBytes(s));
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < 10; i++) sb.Append(h[i].ToString("x2"));
                return sb.ToString();
            }
        }

        static void SaveCache(string k, string v)
        {
            try
            {
                File.AppendAllText(CachePath, k + "\t" + v.Replace("\t", " ").Replace("\n", " ") + Environment.NewLine, Encoding.UTF8);
            }
            catch { }
        }

        public static bool Ready { get { return Engine != "off"; } }

        // 剩余额度（字符），-1 表示未知
        public static long LeftChars = -1;

        static bool LowQuota { get { return LowQuotaSwitch && LeftChars >= 0 && LeftChars < 60000; } }

        // 主入口：走缓存 → 按引擎顺序尝试
        public static string Do(string text, out string err, out string usedBy)
        {
            err = null; usedBy = "";
            if (string.IsNullOrEmpty(text)) return "";
            text = text.Trim();
            if (text.Length == 0) return "";
            if (Engine == "off") return text;

            LoadCache();
            string k = (TargetLang + "|" + text);
            string key = Hash(k);
            string hit;
            if (Mem.TryGetValue(key, out hit)) { usedBy = "缓存"; return hit; }

            string r = null;

            // 1) DeepL（auto 且额度见底时跳过）
            if (Engine == "deepl" || Engine == "auto")
            {
                if (!(Engine == "auto" && LowQuota && Baidu.Ready))
                {
                    r = Deepl(text, out err);
                    if (r != null) { Mem[key] = r; SaveCache(key, r); usedBy = "DeepL"; return r; }
                }
            }

            // 2) 百度（国内直连，需自填 AppID/密钥，免费额度每月 5 万字符）
            if (Engine == "baidu" || Engine == "auto")
            {
                string bd = Baidu.Do(text, TargetLang, out err);
                if (bd != null) { Mem[key] = bd; SaveCache(key, bd); usedBy = "百度"; return bd; }
            }

            // 3) 免费备用（MyMemory，免密钥，国内可访问）
            if (Engine != "baidu")
            {
                string b = MyMemory(text, out err);
                if (b != null) { Mem[key] = b; SaveCache(key, b); usedBy = "免费引擎"; return b; }
            }
            return text;
        }

        static string Deepl(string text, out string err)
        {
            err = null;
            if (Key.Length < 10) { err = "没填 DeepL 密钥"; return null; }
            string endpoint = Key.EndsWith(":fx") ? "https://api-free.deepl.com/v2/translate" : "https://api.deepl.com/v2/translate";
            try
            {
                string lang = TargetLang == "ZH" ? "ZH-HANS" : (TargetLang == "ZH-HANT" ? "ZH-HANT" : "EN-US");
                string body = "text=" + Uri.EscapeDataString(text) + "&target_lang=" + lang;
                string json = Hx.PostForm(endpoint, "DeepL-Auth-Key " + Key, body, 25000);
                Match m = Regex.Match(json, "\"text\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
                if (!m.Success) { err = "DeepL 返回内容异常"; return null; }
                return Unescape(m.Groups[1].Value);
            }
            catch (Exception ex)
            {
                string s = Hx.StatusOf(ex);
                if (s == "HTTP 456") err = "DeepL 本月额度用完";
                else if (s == "HTTP 403") err = "DeepL 密钥无效（HTTP 403）";
                else err = "DeepL 失败：" + s;
                return null;
            }
        }

        static string MyMemory(string text, out string err)
        {
            err = null;
            try
            {
                string src = TargetLang.StartsWith("ZH") ? "en|zh-CN" : "zh-CN|en";
                if (text.Length > 480) text = text.Substring(0, 480);
                string url = "https://api.mymemory.translated.net/get?q=" + Uri.EscapeDataString(text) + "&langpair=" + src;
                string json = Hx.Get(url, null, 20000);
                Match m = Regex.Match(json, "\"translatedText\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
                if (!m.Success) { err = "备用翻译失败"; return null; }
                string r = Unescape(m.Groups[1].Value);
                if (r.Length == 0 || r.IndexOf("MYMEMORY WARNING", StringComparison.OrdinalIgnoreCase) >= 0) { err = "备用翻译额度用尽"; return null; }
                return r;
            }
            catch (Exception ex) { err = "备用翻译失败：" + Hx.StatusOf(ex); return null; }
        }

        public static string Unescape(string s)
        {
            return Regex.Replace(s, "\\\\u([0-9a-fA-F]{4})", delegate (Match m)
            {
                return ((char)Convert.ToInt32(m.Groups[1].Value, 16)).ToString();
            }).Replace("\\\"", "\"").Replace("\\\\", "\\").Replace("\\n", " ").Replace("\\r", "").Replace("\\t", " ");
        }

        // 额度查询
        public static string Usage(out string err)
        {
            err = null;
            try
            {
                string endpoint = Key.EndsWith(":fx") ? "https://api-free.deepl.com/v2/usage" : "https://api.deepl.com/v2/usage";
                string json = Hx.GetAuth(endpoint, "DeepL-Auth-Key " + Key, 20000);
                Match c = Regex.Match(json, "\"character_count\"\\s*:\\s*(\\d+)");
                Match l = Regex.Match(json, "\"character_limit\"\\s*:\\s*(\\d+)");
                if (!c.Success || !l.Success) { err = "额度信息解析失败"; return null; }
                long used = long.Parse(c.Groups[1].Value), lim = long.Parse(l.Groups[1].Value);
                long left = Math.Max(0, lim - used);
                LeftChars = left;
                return "已用 " + Num(used) + " / " + Num(lim) + " 字符，剩 " + Num(left);
            }
            catch (Exception ex) { err = Hx.StatusOf(ex); return null; }
        }

        static string Num(long n)
        {
            if (n >= 10000) return (n / 1000).ToString("0") + "k";
            return n.ToString("N0");
        }

        public static int CacheCount()
        {
            LoadCache();
            return Mem.Count;
        }
    }

    // ============================ 本地记录 ============================
    static class Store
    {
        static string Dir { get { return Path.GetDirectoryName(System.Windows.Forms.Application.ExecutablePath); } }
        public static string FavPath { get { return Path.Combine(Dir, "favorites.txt"); } }
        public static string InstPath { get { return Path.Combine(Dir, "installed.txt"); } }

        public static List<string> LoadList(string path)
        {
            List<string> list = new List<string>();
            try { if (File.Exists(path)) foreach (string s in File.ReadAllLines(path, Encoding.UTF8)) if (s.Trim().Length > 0) list.Add(s.Trim()); } catch { }
            return list;
        }

        public static void SaveList(string path, List<string> list)
        {
            try { File.WriteAllLines(path, list.ToArray(), Encoding.UTF8); } catch { }
        }

        public static bool IsFav(string full)
        {
            List<string> l = LoadList(FavPath);
            for (int i = 0; i < l.Count; i++) if (string.Equals(l[i], full, StringComparison.OrdinalIgnoreCase)) return true;
            return false;
        }

        public static void ToggleFav(string full)
        {
            List<string> l = LoadList(FavPath);
            for (int i = 0; i < l.Count; i++)
            {
                if (string.Equals(l[i], full, StringComparison.OrdinalIgnoreCase)) { l.RemoveAt(i); SaveList(FavPath, l); return; }
            }
            l.Insert(0, full);
            SaveList(FavPath, l);
        }

        public static string InstalledTag(string full)
        {
            try
            {
                if (File.Exists(InstPath))
                {
                    foreach (string line in File.ReadAllLines(InstPath, Encoding.UTF8))
                    {
                        string[] p = line.Split('\t');
                        if (p.Length >= 2 && string.Equals(p[0], full, StringComparison.OrdinalIgnoreCase)) return p[1];
                    }
                }
            }
            catch { }
            return null;
        }

        public static void MarkInstalled(string full, string tag)
        {
            List<string> lines = new List<string>();
            try
            {
                if (File.Exists(InstPath))
                {
                    foreach (string line in File.ReadAllLines(InstPath, Encoding.UTF8))
                    {
                        if (line.Split('\t')[0].Equals(full, StringComparison.OrdinalIgnoreCase)) continue;
                        if (line.Trim().Length > 0) lines.Add(line);
                    }
                }
                lines.Insert(0, full + "\t" + tag);
                File.WriteAllLines(InstPath, lines.ToArray(), Encoding.UTF8);
            }
            catch { }
        }

        // ---------------- 历史记录：kind = down / view / search ----------------
        public static string HistPath { get { return Path.Combine(Dir, "history.txt"); } }

        public static void Log(string kind, string a, string b)
        {
            try
            {
                string line = DateTime.Now.ToString("yyyy-MM-dd HH:mm") + "\t" + kind + "\t"
                    + (a == null ? "" : a.Replace("\t", " ")) + "\t" + (b == null ? "" : b.Replace("\t", " "));
                List<string> l = new List<string>();
                if (File.Exists(HistPath)) l.AddRange(File.ReadAllLines(HistPath, Encoding.UTF8));
                if (l.Count > 0 && l[0] == line) return;
                l.Insert(0, line);
                if (l.Count > 500) l.RemoveRange(500, l.Count - 500);
                File.WriteAllLines(HistPath, l.ToArray(), Encoding.UTF8);
            }
            catch { }
        }

        // 返回 string[]{时间, 类型, 主项, 副项}
        public static List<string[]> Hist(string kind, int max)
        {
            List<string[]> outl = new List<string[]>();
            try
            {
                if (!File.Exists(HistPath)) return outl;
                foreach (string line in File.ReadAllLines(HistPath, Encoding.UTF8))
                {
                    string[] p = line.Split('\t');
                    if (p.Length < 3) continue;
                    if (kind.Length > 0 && p[1] != kind) continue;
                    outl.Add(new string[] { p[0], p[1], p[2], p.Length > 3 ? p[3] : "" });
                    if (outl.Count >= max) break;
                }
            }
            catch { }
            return outl;
        }

        public static void ClearHist()
        {
            try { if (File.Exists(HistPath)) File.Delete(HistPath); } catch { }
        }
    }

    // ============================ 百度翻译 ============================
    static class Baidu
    {
        public static bool Ready { get { return Trans.BaiduId.Length > 5 && Trans.BaiduKey.Length > 5; } }

        public static string Do(string text, string target, out string err)
        {
            err = null;
            if (!Ready) { err = "没填百度 AppID / 密钥"; return null; }
            try
            {
                string salt = DateTime.Now.Ticks.ToString();
                string to = target == "EN" ? "en" : (target == "ZH-HANT" ? "cht" : "zh");
                string sign = Md5(Trans.BaiduId + text + salt + Trans.BaiduKey);
                string body = "q=" + Uri.EscapeDataString(text) + "&from=auto&to=" + to
                    + "&appid=" + Trans.BaiduId + "&salt=" + salt + "&sign=" + sign;
                string json = Hx.PostForm("https://fanyi-api.baidu.com/api/trans/vip/translate", null, body, 20000);
                if (json.IndexOf("\"error_code\"") >= 0)
                {
                    Match e = Regex.Match(json, "\"error_code\"\\s*:\\s*\"?([0-9]+)");
                    string code = e.Success ? e.Groups[1].Value : "";
                    if (code == "54003") err = "百度：请求太频繁，稍等";
                    else if (code == "54001") err = "百度：签名错误，检查 AppID/密钥";
                    else if (code == "54004") err = "百度：账户余额不足";
                    else if (code == "58001") err = "百度：语言方向不支持";
                    else err = "百度翻译错误 " + code;
                    return null;
                }
                Match m = Regex.Match(json, "\"dst\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
                if (!m.Success) { err = "百度翻译返回异常"; return null; }
                return Trans.Unescape(m.Groups[1].Value);
            }
            catch (Exception ex) { err = "百度翻译失败：" + Hx.StatusOf(ex); return null; }
        }

        public static string Md5(string s)
        {
            using (MD5 md5 = MD5.Create())
            {
                byte[] h = md5.ComputeHash(Encoding.UTF8.GetBytes(s));
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < h.Length; i++) sb.Append(h[i].ToString("x2"));
                return sb.ToString();
            }
        }
    }

    // ============================ GitHub 账号 + Gist 同步 ============================
    static class GhAccount
    {
        public static string Token = "";
        public static string Login = "";
        public static string GistId = "";
        public static string GistUrl = "";

        public static bool Signed { get { return Token.Length > 10 && Login.Length > 0; } }

        // 校验 Token，返回登录名
        public static string Me(out string name, out string err)
        {
            name = ""; err = null;
            if (Token.Length < 10) { err = "还没填 Token"; return null; }
            try
            {
                string json = Hx.GetAuth("https://api.github.com/user", "Bearer " + Token, 15000);
                Match m = Regex.Match(json, "\"login\"\\s*:\\s*\"([^\"]+)\"");
                if (!m.Success) { err = "Token 无效或已过期"; return null; }
                Match n = Regex.Match(json, "\"name\"\\s*:\\s*\"([^\"]*)\"");
                name = n.Success ? n.Groups[1].Value : "";
                return m.Groups[1].Value;
            }
            catch (Exception ex) { err = "登录失败：" + Hx.StatusOf(ex); return null; }
        }

        static string ReadOr(string name)
        {
            try
            {
                string p = Path.Combine(Path.GetDirectoryName(System.Windows.Forms.Application.ExecutablePath), name);
                if (!File.Exists(p)) return "";
                return File.ReadAllText(p, Encoding.UTF8);
            }
            catch { return ""; }
        }

        const string Marker = "极速 GitHub 收藏与记录";
        static readonly JavaScriptSerializer Js = new JavaScriptSerializer();
        static readonly string[] SyncedFiles = new string[] { "favorites.txt", "installed.txt", "history.txt" };

        static Dictionary<string, object> Obj(object o) { return o as Dictionary<string, object>; }

        static string Str(Dictionary<string, object> d, string k)
        {
            object v;
            if (d == null || !d.TryGetValue(k, out v) || v == null) return "";
            return v.ToString();
        }

        // gist 的 JSON → { 文件名: 内容 }；交给 JavaScriptSerializer，别再手写转义和正则
        static Dictionary<string, string> FilesOf(string gistJson)
        {
            Dictionary<string, string> map = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
            try
            {
                Dictionary<string, object> root = Obj(Js.DeserializeObject(gistJson));
                Dictionary<string, object> files = Obj(root != null && root.ContainsKey("files") ? root["files"] : null);
                if (files == null) return map;
                foreach (KeyValuePair<string, object> kv in files)
                {
                    string content = Str(Obj(kv.Value), "content");
                    if (content.Length > 0) map[kv.Key] = content;
                }
            }
            catch { }
            return map;
        }

        static string Body()
        {
            Dictionary<string, object> files = new Dictionary<string, object>();
            for (int i = 0; i < SyncedFiles.Length; i++)
                files[SyncedFiles[i]] = new Dictionary<string, object> { { "content", ReadOr(SyncedFiles[i]) } };
            Dictionary<string, object> root = new Dictionary<string, object>();
            root["description"] = Marker + "（自动同步）";
            root["public"] = false;
            root["files"] = files;
            return Js.Serialize(root);
        }

        // 上传（没有 Gist 就新建，有就覆盖）
        public static string Push(out string err)
        {
            err = null;
            if (!Signed) { err = "先登录 GitHub"; return null; }
            try
            {
                string body = Body();
                string json = GistId.Length > 0
                    ? Hx.PostJson("https://api.github.com/gists/" + GistId, Token, body, "PATCH", 25000)
                    : Hx.PostJson("https://api.github.com/gists", Token, body, "POST", 25000);

                Dictionary<string, object> root = Obj(Js.DeserializeObject(json));
                string id = Str(root, "id");
                if (id.Length > 0) GistId = id;
                string url = Str(root, "html_url");
                if (url.Length > 0) GistUrl = url;
                if (GistId.Length == 0) { err = "同步失败：返回里没有 Gist 标识"; return null; }
                return GistUrl.Length > 0 ? GistUrl : "已同步";
            }
            catch (Exception ex)
            {
                string s = Hx.StatusOf(ex);
                if (s == "HTTP 404") err = "同步失败：Gist 找不到（可能被删），清掉本地 gistId 后重试";
                else if (s == "HTTP 401") err = "同步失败：Token 无效";
                else err = "同步失败：" + s + "（Token 需要 gist 权限）";
                return null;
            }
        }

        // 拉取：先试本地记住的 GistId，失效就翻自己账号里的列表（最多 3 页）
        public static bool Pull(out string err)
        {
            err = null;
            if (!Signed) { err = "先登录 GitHub"; return false; }
            try
            {
                string json = null;
                if (GistId.Length > 0)
                {
                    try { json = Hx.GetAuth("https://api.github.com/gists/" + GistId, "Bearer " + Token, 25000); }
                    catch { json = null; }
                }

                Dictionary<string, string> files = json == null ? null : FilesOf(json);
                if (files == null || !HasData(files))
                {
                    files = FindRemote(out json, out err);
                    if (files == null) return false;
                }

                Dictionary<string, object> root = Obj(Js.DeserializeObject(json));
                string url = Str(root, "html_url");
                if (url.Length > 0) GistUrl = url;

                bool any = false;
                any |= Restore(files, "favorites.txt", Store.FavPath);
                any |= Restore(files, "installed.txt", Store.InstPath);
                any |= Restore(files, "history.txt", Store.HistPath);
                if (!any) { err = "云端没有可恢复的内容"; return false; }
                return true;
            }
            catch (Exception ex) { err = "拉取失败：" + Hx.StatusOf(ex); return false; }
        }

        static bool HasData(Dictionary<string, string> files)
        {
            for (int i = 0; i < SyncedFiles.Length; i++)
            {
                string v;
                if (files.TryGetValue(SyncedFiles[i], out v) && v.Trim().Length > 0) return true;
            }
            return false;
        }

        // 在账号的 Gist 列表里找自己那份：先认描述里的标记，再退一步认有没有 favorites.txt
        static Dictionary<string, string> FindRemote(out string detailJson, out string err)
        {
            detailJson = null;
            err = null;
            List<Dictionary<string, object>> all = new List<Dictionary<string, object>>();
            for (int page = 1; page <= 3; page++)
            {
                string list = Hx.GetAuth("https://api.github.com/gists?per_page=100&page=" + page, "Bearer " + Token, 25000);
                object[] arr = Js.DeserializeObject(list) as object[];
                if (arr == null || arr.Length == 0) break;
                for (int i = 0; i < arr.Length; i++)
                {
                    Dictionary<string, object> g = Obj(arr[i]);
                    if (g != null) all.Add(g);
                }
                if (arr.Length < 100) break;
            }
            if (all.Count == 0) { err = "账号里还没有云端记录，先在另一台机器点「上传」"; return null; }

            for (int pass = 0; pass < 2; pass++)
            {
                for (int i = 0; i < all.Count; i++)
                {
                    Dictionary<string, object> g = all[i];
                    string id = Str(g, "id");
                    if (id.Length == 0) continue;
                    Dictionary<string, object> fs = Obj(g.ContainsKey("files") ? g["files"] : null);
                    if (fs == null || !fs.ContainsKey("favorites.txt")) continue;
                    bool named = Str(g, "description").IndexOf(Marker, StringComparison.Ordinal) >= 0;
                    if (pass == 0 && !named) continue;
                    detailJson = Hx.GetAuth("https://api.github.com/gists/" + id, "Bearer " + Token, 25000);
                    Dictionary<string, string> got = FilesOf(detailJson);
                    if (got.Count == 0 || !HasData(got)) { detailJson = null; continue; }
                    GistId = id;
                    return got;
                }
            }
            err = "账号里没有可恢复的 Gist（需要 favorites.txt 这类记录文件）";
            return null;
        }

        static bool Restore(Dictionary<string, string> files, string fileName, string localPath)
        {
            string content;
            if (!files.TryGetValue(fileName, out content)) return false;
            if (content.Trim().Length == 0) return false;
            try { File.WriteAllText(localPath, content, Encoding.UTF8); return true; } catch { return false; }
        }
    }

    // GitHub 设备码登录（OAuth Device Flow，无需 client_secret）
    // 注意：开源版不内置任何 OAuth App 的 Client ID，请自行注册一个 OAuth App
    // （勾上 Enable Device Flow），然后把它写进 config.ini 的 ghClient= 一栏。
    static class GhDevice
    {
        public static string Client = "";
        public static string DeviceCode = "";
        public static string UserCode = "";
        public static string VerifyUrl = "https://github.com/login/device";
        public static int Interval = 5;
        public static int ExpiresIn = 900;
        static int FailCount = 0;
        public static string LastMsg = "";

        // 网络请求统一入口：先按配置的代理走，代理连不上就自动改直连并记住。
        // 否则设置里填了一个已失效的代理，登录会永远卡在“没反应”。
        static bool viaDirect = false;
        static string Post(string url, string body, int timeoutMs)
        {
            if (viaDirect) return Hx.PostFormAccept(url, body, "application/json", timeoutMs, NetSetup.Bypass);
            try { return Hx.PostFormAccept(url, body, "application/json", timeoutMs); }
            catch (Exception ex)
            {
                string s = Hx.StatusOf(ex);
                bool net = s.Contains("Proxy") || s.Contains("Connect") || s.Contains("Timeout")
                        || s.Contains("Resolve") || s.Contains("Receive") || s.Contains("Send")
                        || s.Contains("Name") || s.Contains("Closed") || s.Contains("Abort");
                if (!net) throw;
                string r = Hx.PostFormAccept(url, body, "application/json", timeoutMs, NetSetup.Bypass);
                viaDirect = true;
                LastMsg = "设置里的代理连不上（" + s + "），已自动改为直连";
                return r;
            }
        }

        public static bool Start(out string err)
        {
            err = null;
            string last = "";
            for (int attempt = 1; attempt <= 2; attempt++)
            {
                try
                {
                    string json = Post("https://github.com/login/device/code",
                        "client_id=" + Client + "&scope=gist", 15000);
                    Match d = Regex.Match(json, "\"device_code\"\\s*:\\s*\"([^\"]+)\"");
                    Match u = Regex.Match(json, "\"user_code\"\\s*:\\s*\"([^\"]+)\"");
                    Match v = Regex.Match(json, "\"verification_uri\"\\s*:\\s*\"([^\"]+)\"");
                    Match i = Regex.Match(json, "\"interval\"\\s*:\\s*(\\d+)");
                    Match e = Regex.Match(json, "\"expires_in\"\\s*:\\s*(\\d+)");
                    if (!d.Success) d = Regex.Match(json, "(?:^|[?&])device_code=([^&\\s\"<>]+)");
                    if (!u.Success) u = Regex.Match(json, "(?:^|[?&])user_code=([^&\\s\"<>]+)");
                    if (!d.Success || !u.Success)
                    {
                        last = "申请登录码失败：" + (json.Length > 150 ? json.Substring(0, 150) : json);
                        continue;
                    }
                    DeviceCode = d.Groups[1].Value;
                    UserCode = u.Groups[1].Value;
                    VerifyUrl = v.Success ? v.Groups[1].Value : "https://github.com/login/device";
                    Interval = i.Success ? int.Parse(i.Groups[1].Value) : 5;
                    ExpiresIn = e.Success ? int.Parse(e.Groups[1].Value) : 900;
                    FailCount = 0;
                    return true;
                }
                catch (Exception ex)
                {
                    last = Hx.StatusOf(ex);
                    if (attempt < 3) Thread.Sleep(1500);
                }
            }
            err = "连不上 GitHub 主站（" + last + "）。先在浏览器试能不能打开 github.com，"
                + "能打开再点一次登录；如果走代理，确认设置里的代理地址是通的（或者清空它走直连）；实在不行就直接填 Token（设置 → GitHub 接口）。";
            return false;
        }

        // 返回 Token；pending=true 表示用户还没在浏览器里授权
        public static string Poll(out bool pending, out string err)
        {
            pending = false; err = null;
            try
            {
                string json = Post("https://github.com/login/oauth/access_token",
                    "client_id=" + Client + "&device_code=" + DeviceCode +
                    "&grant_type=urn:ietf:params:oauth:grant-type:device_code", 20000);
                Match t = Regex.Match(json, "\"access_token\"\\s*:\\s*\"([^\"]+)\"");
                if (!t.Success) t = Regex.Match(json, "(?:^|[?&])access_token=([^&\\s\"<>]+)");
                if (t.Success) { FailCount = 0; LastMsg = ""; return t.Groups[1].Value; }
                Match er = Regex.Match(json, "\"error\"\\s*:\\s*\"([^\"]+)\"");
                if (!er.Success) er = Regex.Match(json, "(?:^|[?&])error=([a-z_]+)");
                string code = er.Success ? er.Groups[1].Value : "unknown";
                if (code == "authorization_pending") { FailCount = 0; LastMsg = ""; pending = true; return null; }
                if (code == "slow_down") { FailCount = 0; Interval += 5; LastMsg = "GitHub 要求放慢轮询，已改为每 " + Interval + " 秒一次"; pending = true; return null; }
                if (code == "expired_token") err = "登录码已过期，请重新点一次登录";
                else if (code == "access_denied") err = "你在浏览器里点了取消授权";
                else if (code == "incorrect_client_credentials") err = "Client ID 无效";
                else if (code == "unsupported_grant_type") err = "该 OAuth App 没开设备码登录（Enable Device Flow）";
                else err = "登录失败：" + code;
                return null;
            }
            catch (Exception ex)
            {
                string s = Hx.StatusOf(ex);
                if (s.IndexOf("KeepAlive") >= 0 || s.IndexOf("Timeout") >= 0 || s.IndexOf("Connect") >= 0 ||
                    s.IndexOf("Receive") >= 0 || s.IndexOf("Send") >= 0 || s.IndexOf("Resolve") >= 0)
                {
                    // 网络抖动：不让弹窗直接失败，等到码过期为止一直重试
                    FailCount++;
                    LastMsg = "第 " + FailCount + " 次连不上（" + s + "），下一轮继续试";
                    pending = true;
                    return null;
                }
                err = "轮询失败：" + s;
                return null;
            }
        }

        public static int Fails { get { return FailCount; } }
    }
}
