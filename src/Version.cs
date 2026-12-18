using System;
using System.Reflection;

namespace FastGet
{
    // 版本号统一入口。
    // build.ps1 会在编译时额外生成 dist/version.cs，写入 AssemblyInformationalVersion，
    // 所以打包出来的 exe 显示的是构建时传入的 -Version；没有走脚本的本地编译则回落到 Fallback。
    static class AppInfo
    {
        public const string Fallback = "4.5";

        public static readonly string Version = Detect();

        static string Detect()
        {
            try
            {
                object[] a = typeof(AppInfo).Assembly.GetCustomAttributes(
                    typeof(AssemblyInformationalVersionAttribute), false);
                if (a != null && a.Length > 0)
                {
                    string v = ((AssemblyInformationalVersionAttribute)a[0]).InformationalVersion;
                    if (!string.IsNullOrEmpty(v)) return v.Trim();
                }
            }
            catch { }
            return Fallback;
        }

        public static string Title { get { return "极速 GitHub v" + Version; } }
    }
}
