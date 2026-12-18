// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Globalization;
using System.IO.Compression;
using System.Net.Http.Headers;
using System.Text;
using System.Text.Json;
using System.Text.RegularExpressions;
using SkiaSharp;
using StormWindos.Core.Native;
using StormWindos.Core.Paths;

namespace StormWindos.UI.Views.Emulation;

public enum WinShaderFilterMode
{
    DontCare = 0,
    Nearest = 1,
    Linear = 2,
}

public enum WinShaderScaleMode
{
    Default = 0,
    Scale1x = 1,
    Scale2x = 2,
    Scale3x = 3,
    Scale4x = 4,
    Scale5x = 5,
    Viewport = 6,
}

public sealed class WinShaderPassConfig
{
    public string ShaderPath { get; set; } = string.Empty;
    public string DisplayName { get; set; } = string.Empty;
    public WinShaderFilterMode Filter { get; set; } = WinShaderFilterMode.DontCare;
    public WinShaderScaleMode Scale { get; set; } = WinShaderScaleMode.Default;
}

public sealed class WinShaderParameterDef
{
    public string Id { get; init; } = string.Empty;
    public string Label { get; init; } = string.Empty;
    public float DefaultValue { get; init; }
    public float MinValue { get; init; }
    public float MaxValue { get; init; } = 1f;
    public float Step { get; init; } = 0.05f;
    public float CurrentValue { get; set; }
}

public sealed class WinShaderChainConfig
{
    public List<WinShaderPassConfig> Passes { get; set; } = [];
    public Dictionary<string, float> Parameters { get; set; } = new(StringComparer.Ordinal);
}

public sealed record WinShaderPassChoice(string FileName, string RelativePath, string AbsolutePath, string Category, string Format);
public sealed record WinOnlineShaderEntry(string Id, string Name, string Repo, string Branch, string PresetRepoPath, string Category, string Format);

/// <summary>
/// Multi-pass RetroArch (.slangp / .glslp / .slang / .glsl) parser, SkSL GPU compiler & ping-pong runner
/// supporting Themaister dot.glsl, all bundled RetroArch shaders, custom .zip imports, and libretro GitHub downloads.
/// </summary>
public static class RetroArchShaderEngine
{
    private static readonly SKSamplingOptions s_nearest = new(SKFilterMode.Nearest);
    private static readonly SKSamplingOptions s_linear = new(SKFilterMode.Linear);
    private static readonly Regex s_paramRegex = new(
        @"^\s*#pragma\s+parameter\s+([A-Za-z_][A-Za-z0-9_]*)\s+""([^""]*)""\s+([-+]?\d*\.?\d+(?:[eE][-+]?\d+)?)\s+([-+]?\d*\.?\d+(?:[eE][-+]?\d+)?)\s+([-+]?\d*\.?\d+(?:[eE][-+]?\d+)?)\s*([-+]?\d*\.?\d+(?:[eE][-+]?\d+)?)?",
        RegexOptions.Compiled);

    private static readonly HttpClient s_http = CreateHttp();
    private static HttpClient CreateHttp()
    {
        var c = new HttpClient { Timeout = TimeSpan.FromSeconds(15) };
        c.DefaultRequestHeaders.UserAgent.Add(new ProductInfoHeaderValue("STORM-WINDOS", "1.10.3"));
        return c;
    }

    private static readonly object s_effectLock = new();
    private static readonly Dictionary<string, SKRuntimeEffect?> s_compiledEffects = new(StringComparer.OrdinalIgnoreCase);

    private static readonly object s_chainCacheLock = new();
    private static string s_cachedPresetPath = string.Empty;
    private static int s_cachedGen = -1;
    private static DateTime s_cachedWriteUtc;
    private static WinShaderChainConfig? s_cachedChain;

    public static string ShadersRootDir => EnsureShadersDir();
    public static string CustomShadersDir => Directory.CreateDirectory(Path.Combine(StormWindosPaths.RootDirectory, "shaders", "custom")).FullName;
    public static string OnlineShadersDir => Directory.CreateDirectory(Path.Combine(StormWindosPaths.RootDirectory, "shaders", "online")).FullName;
    public static string ActivePresetPathFor(WindosPlatform p) => Path.Combine(StormWindosPaths.RootDirectory, "shaders", $"active_{p}.slangp");

    private static string EnsureShadersDir()
    {
        string[] candidates =
        [
            Path.Combine(AppContext.BaseDirectory, "assets", "shaders"),
            Path.Combine(AppContext.BaseDirectory, "shaders"),
            @"F:\STORM WINDOS\windows\assets\shaders",
        ];
        return candidates.FirstOrDefault(Directory.Exists) ?? Directory.CreateDirectory(Path.Combine(StormWindosPaths.RootDirectory, "shaders")).FullName;
    }

    private static readonly WinOnlineShaderEntry[] s_curatedOnline =
    [
        new("dot_glsl", "handheld/dot.glslp", "libretro/glsl-shaders", "master", "handheld/dot.glslp", "handheld", "GLSL"),
        new("dot_slang", "handheld/dot.slangp", "libretro/slang-shaders", "master", "handheld/dot.slangp", "handheld", "Slang"),
        new("lcd_grid_v2_glsl", "handheld/lcd-grid-v2.glslp", "libretro/glsl-shaders", "master", "handheld/lcd-grid-v2.glslp", "handheld", "GLSL"),
        new("crt_lottes_glsl", "crt/crt-lottes.glslp", "libretro/glsl-shaders", "master", "crt/crt-lottes.glslp", "crt", "GLSL"),
        new("crt_geom_glsl", "crt/crt-geom.glslp", "libretro/glsl-shaders", "master", "crt/crt-geom.glslp", "crt", "GLSL"),
        new("crt_easymode_glsl", "crt/crt-easymode.glslp", "libretro/glsl-shaders", "master", "crt/crt-easymode.glslp", "crt", "GLSL"),
        new("zfast_crt_glsl", "crt/zfast-crt.glslp", "libretro/glsl-shaders", "master", "crt/zfast-crt.glslp", "crt", "GLSL"),
        new("crt_lottes_slang", "crt/crt-lottes.slangp", "libretro/slang-shaders", "master", "crt/crt-lottes.slangp", "crt", "Slang"),
        new("crt_geom_slang", "crt/crt-geom.slangp", "libretro/slang-shaders", "master", "crt/crt-geom.slangp", "crt", "Slang"),
        new("crt_easymode_slang", "crt/crt-easymode.slangp", "libretro/slang-shaders", "master", "crt/crt-easymode.slangp", "crt", "Slang"),
        new("zfast_crt_slang", "crt/zfast_crt.slangp", "libretro/slang-shaders", "master", "crt/zfast_crt.slangp", "crt", "Slang"),
        new("pixellate_slang", "pixel-art-scaling/pixellate.slangp", "libretro/slang-shaders", "master", "pixel-art-scaling/pixellate.slangp", "pixel-art-scaling", "Slang"),
        new("sharp_bilinear_slang", "pixel-art-scaling/sharp-bilinear.slangp", "libretro/slang-shaders", "master", "pixel-art-scaling/sharp-bilinear.slangp", "pixel-art-scaling", "Slang"),
        new("ntsc_320_slang", "ntsc/ntsc-320px.slangp", "libretro/slang-shaders", "master", "ntsc/ntsc-320px.slangp", "ntsc", "Slang"),
        new("vhs_slang", "vhs/vhs.slangp", "libretro/slang-shaders", "master", "vhs/vhs.slangp", "vhs", "Slang"),
    ];

    public static string NormalizePresetPath(string? path)
    {
        if (string.IsNullOrWhiteSpace(path)) return string.Empty;
        string trimmed = path.Trim();
        try
        {
            if (File.Exists(trimmed))
            {
                return Path.GetFullPath(trimmed).Replace('\\', '/').ToLowerInvariant();
            }
        }
        catch { }
        return trimmed.Replace('\\', '/').ToLowerInvariant();
    }

    public static bool PathsEqual(string? a, string? b)
    {
        string na = NormalizePresetPath(a);
        string nb = NormalizePresetPath(b);
        return !string.IsNullOrEmpty(na) && string.Equals(na, nb, StringComparison.Ordinal);
    }

    public static string CanonicalPresetDedupeKey(string path)
    {
        string stem = Path.GetFileNameWithoutExtension(path).Trim().ToLowerInvariant();
        return stem switch
        {
            "dot" or "dot_glsl" or "dot-matrix" => "alias:dot",
            "lcd3x" or "lcd3x-sharp" => "alias:lcd3x",
            "lcd-grid-v2" => "alias:lcd-grid-v2",
            "crt-lottes" => "alias:crt-lottes",
            "crt-lottes-fast" => "alias:crt-lottes-fast",
            "crt-geom" => "alias:crt-geom",
            "crt-easymode" => "alias:crt-easymode",
            "zfast-crt" => "alias:zfast-crt",
            "crt-scanlines" => "alias:crt-scanlines",
            "xbrz-freescale" or "xbrz-smooth" => "alias:xbrz",
            "hq2x" or "hq4x" => "alias:hqx",
            "sabr" or "sabr-v3" => "alias:sabr",
            "vhs" or "vhs-retro" => "alias:vhs",
            "fsr3-temporal-rcas" or "fsr31-super-quality" => "alias:fsr3",
            "adaptive-sharpen" => "alias:adaptive-sharpen",
            _ => $"stem:{stem}",
        };
    }

    public static List<string> ListAvailablePresets()
    {
        var files = new List<string>();
        foreach (string dir in new[] { ShadersRootDir, OnlineShadersDir, CustomShadersDir })
        {
            if (!Directory.Exists(dir)) continue;
            files.AddRange(Directory.EnumerateFiles(dir, "*.slangp", SearchOption.AllDirectories));
            files.AddRange(Directory.EnumerateFiles(dir, "*.glslp", SearchOption.AllDirectories));
        }

        // Prefer subdirectory RetroArch presets and .slangp over root duplicate wrappers
        var ordered = files
            .Distinct(StringComparer.OrdinalIgnoreCase)
            .OrderByDescending(f => f.EndsWith(".slangp", StringComparison.OrdinalIgnoreCase) ? 1 : 0)
            .ThenByDescending(f => Path.GetRelativePath(ShadersRootDir, f).Contains(Path.DirectorySeparatorChar) || Path.GetRelativePath(ShadersRootDir, f).Contains('/') ? 1 : 0)
            .ThenBy(f => f, StringComparer.OrdinalIgnoreCase);

        var seenPaths = new HashSet<string>(StringComparer.Ordinal);
        var seenKeys = new HashSet<string>(StringComparer.Ordinal);
        var deduped = new List<string>();
        foreach (string f in ordered)
        {
            string norm = NormalizePresetPath(f);
            if (!seenPaths.Add(norm)) continue;
            bool isCustom = f.StartsWith(CustomShadersDir, StringComparison.OrdinalIgnoreCase) ||
                            f.StartsWith(OnlineShadersDir, StringComparison.OrdinalIgnoreCase);
            if (!isCustom)
            {
                string key = CanonicalPresetDedupeKey(f);
                if (!seenKeys.Add(key)) continue;
            }
            deduped.Add(f);
        }
        return deduped.OrderBy(f => Path.GetFileName(f), StringComparer.OrdinalIgnoreCase).ToList();
    }

    public static List<WinShaderPassChoice> ListAvailablePassShaders()
    {
        var items = new List<WinShaderPassChoice>();
        void Scan(string root, string category)
        {
            if (!Directory.Exists(root)) return;
            foreach (string f in Directory.EnumerateFiles(root, "*.*", SearchOption.AllDirectories))
            {
                string ext = Path.GetExtension(f).ToLowerInvariant();
                if (ext is not (".glsl" or ".slang")) continue;
                string rel = Path.GetRelativePath(root, f).Replace('\\', '/');
                items.Add(new WinShaderPassChoice(Path.GetFileName(f), rel, f, category, ext == ".glsl" ? "GLSL" : "Slang"));
            }
        }
        Scan(ShadersRootDir, "Built-in");
        Scan(OnlineShadersDir, "Online RetroArch");
        Scan(CustomShadersDir, "Custom");
        return items
            .OrderBy(i => i.FileName.Equals("dot.glsl", StringComparison.OrdinalIgnoreCase) ? 0 : (i.FileName.Equals("dot.slang", StringComparison.OrdinalIgnoreCase) ? 1 : 2))
            .ThenBy(i => i.Category, StringComparer.Ordinal)
            .ThenBy(i => i.FileName, StringComparer.OrdinalIgnoreCase)
            .ToList();
    }

    public static List<WinShaderParameterDef> ParseParameters(string source)
    {
        var list = new List<WinShaderParameterDef>();
        var seen = new HashSet<string>(StringComparer.Ordinal);
        foreach (string rawLine in source.Split('\n'))
        {
            var m = s_paramRegex.Match(rawLine);
            if (!m.Success) continue;
            string id = m.Groups[1].Value;
            if (!seen.Add(id)) continue;
            float.TryParse(m.Groups[3].Value, NumberStyles.Float, CultureInfo.InvariantCulture, out float defVal);
            float.TryParse(m.Groups[4].Value, NumberStyles.Float, CultureInfo.InvariantCulture, out float minVal);
            float.TryParse(m.Groups[5].Value, NumberStyles.Float, CultureInfo.InvariantCulture, out float maxVal);
            float step = 0.05f;
            if (m.Groups[6].Success && float.TryParse(m.Groups[6].Value, NumberStyles.Float, CultureInfo.InvariantCulture, out float parsedStep) && parsedStep > 0f)
            {
                step = parsedStep;
            }
            list.Add(new WinShaderParameterDef
            {
                Id = id,
                Label = string.IsNullOrWhiteSpace(m.Groups[2].Value) ? id : m.Groups[2].Value,
                DefaultValue = defVal,
                MinValue = minVal,
                MaxValue = maxVal,
                Step = step,
                CurrentValue = defVal,
            });
        }
        return list;
    }

    public static List<WinShaderParameterDef> CollectChainParameters(WinShaderChainConfig chain)
    {
        var merged = new Dictionary<string, WinShaderParameterDef>(StringComparer.Ordinal);
        foreach (var pass in chain.Passes)
        {
            if (!File.Exists(pass.ShaderPath)) continue;
            foreach (var p in ParseParameters(File.ReadAllText(pass.ShaderPath)))
            {
                if (!merged.ContainsKey(p.Id))
                {
                    p.CurrentValue = chain.Parameters.TryGetValue(p.Id, out float ov) ? ov : p.DefaultValue;
                    merged[p.Id] = p;
                }
            }
        }
        return merged.Values.ToList();
    }

    public static WinShaderChainConfig ParseChain(string path)
    {
        if (string.IsNullOrWhiteSpace(path) || !File.Exists(path)) return new WinShaderChainConfig();
        string ext = Path.GetExtension(path).ToLowerInvariant();
        if (ext is ".slang" or ".glsl")
        {
            return new WinShaderChainConfig
            {
                Passes = [new WinShaderPassConfig { ShaderPath = path, DisplayName = Path.GetFileName(path) }],
            };
        }

        var kv = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
        foreach (string rawLine in File.ReadAllLines(path))
        {
            int cIdx = rawLine.IndexOf("//", StringComparison.Ordinal);
            string clean = (cIdx >= 0 ? rawLine[..cIdx] : rawLine).Trim();
            if (clean.Length == 0 || clean.StartsWith('#')) continue;
            int eq = clean.IndexOf('=');
            if (eq <= 0) continue;
            string k = clean[..eq].Trim();
            string v = clean[(eq + 1)..].Trim().Trim('"');
            kv[k] = v;
        }

        int count = kv.TryGetValue("shaders", out var cs) && int.TryParse(cs, out int cVal) ? Math.Clamp(cVal, 0, 8) : 0;
        string baseDir = Path.GetDirectoryName(path) ?? AppContext.BaseDirectory;
        var passes = new List<WinShaderPassConfig>(count);
        for (int i = 0; i < count; i++)
        {
            if (!kv.TryGetValue($"shader{i}", out string? rawPass) || string.IsNullOrWhiteSpace(rawPass)) continue;
            string resolved = Path.IsPathRooted(rawPass) && File.Exists(rawPass) ? rawPass : Path.GetFullPath(Path.Combine(baseDir, rawPass));
            if (!File.Exists(resolved))
            {
                string alt = Path.Combine(ShadersRootDir, rawPass.Replace('/', Path.DirectorySeparatorChar));
                if (File.Exists(alt)) resolved = alt;
            }
            string display = Path.GetFileName(resolved);
            string siblingGlsl = Path.Combine(Path.GetDirectoryName(resolved) ?? string.Empty, Path.GetFileNameWithoutExtension(resolved) + ".glsl");
            if (display.Equals("dot.slang", StringComparison.OrdinalIgnoreCase) && File.Exists(siblingGlsl))
            {
                resolved = siblingGlsl;
                display = Path.GetFileName(siblingGlsl);
            }

            kv.TryGetValue($"filter_linear{i}", out string? fl);
            kv.TryGetValue($"scale_type{i}", out string? st);
            if (!kv.TryGetValue($"scale{i}", out string? sc)) kv.TryGetValue($"scale_x{i}", out sc);

            passes.Add(new WinShaderPassConfig
            {
                ShaderPath = resolved,
                DisplayName = display,
                Filter = ParseFilter(fl),
                Scale = ParseScale(st, sc),
            });
        }

        var paramMap = new Dictionary<string, float>(StringComparer.Ordinal);
        foreach (var pair in kv)
        {
            if (pair.Key.Equals("shaders", StringComparison.OrdinalIgnoreCase) ||
                pair.Key.Equals("parameters", StringComparison.OrdinalIgnoreCase) ||
                pair.Key.Equals("textures", StringComparison.OrdinalIgnoreCase)) continue;
            if (Regex.IsMatch(pair.Key, @"^(shader|filter_linear|scale_type|scale|scale_x|scale_y|wrap_mode|mipmap_input|float_framebuffer|srgb_framebuffer|frame_count_mod|alias)\d+$", RegexOptions.IgnoreCase)) continue;
            if (float.TryParse(pair.Value, NumberStyles.Float, CultureInfo.InvariantCulture, out float fv))
            {
                paramMap[pair.Key] = fv;
            }
        }

        return new WinShaderChainConfig { Passes = passes, Parameters = paramMap };
    }

    public static string WriteChainPreset(WinShaderChainConfig config, string outPresetPath)
    {
        Directory.CreateDirectory(Path.GetDirectoryName(outPresetPath)!);
        var sb = new StringBuilder();
        sb.AppendLine($"shaders = \"{config.Passes.Count}\"");
        sb.AppendLine();
        for (int i = 0; i < config.Passes.Count; i++)
        {
            var pass = config.Passes[i];
            sb.AppendLine($"shader{i} = \"{pass.ShaderPath.Replace('\\', '/')}\"");
            if (pass.Filter == WinShaderFilterMode.Nearest) sb.AppendLine($"filter_linear{i} = \"false\"");
            else if (pass.Filter == WinShaderFilterMode.Linear) sb.AppendLine($"filter_linear{i} = \"true\"");

            switch (pass.Scale)
            {
                case WinShaderScaleMode.Scale1x:
                case WinShaderScaleMode.Scale2x:
                case WinShaderScaleMode.Scale3x:
                case WinShaderScaleMode.Scale4x:
                case WinShaderScaleMode.Scale5x:
                    int mult = (int)pass.Scale;
                    sb.AppendLine($"scale_type{i} = \"source\"");
                    sb.AppendLine($"scale_x{i} = \"{mult}.0\"");
                    sb.AppendLine($"scale_y{i} = \"{mult}.0\"");
                    break;
                case WinShaderScaleMode.Viewport:
                    sb.AppendLine($"scale_type{i} = \"viewport\"");
                    sb.AppendLine($"scale_x{i} = \"1.0\"");
                    sb.AppendLine($"scale_y{i} = \"1.0\"");
                    break;
            }
            sb.AppendLine();
        }

        var defs = CollectChainParameters(config);
        var modified = defs.Where(d => MathF.Abs(d.CurrentValue - d.DefaultValue) > 0.0005f).ToList();
        if (modified.Count > 0)
        {
            sb.AppendLine($"parameters = \"{string.Join(";", modified.Select(m => m.Id))}\"");
            foreach (var d in modified)
            {
                sb.AppendLine($"{d.Id} = \"{d.CurrentValue.ToString("0.####", CultureInfo.InvariantCulture)}\"");
            }
        }

        File.WriteAllText(outPresetPath, sb.ToString());
        return outPresetPath;
    }

    private static WinShaderFilterMode ParseFilter(string? raw) => raw?.Trim().ToLowerInvariant() switch
    {
        "false" or "0" => WinShaderFilterMode.Nearest,
        "true" or "1" => WinShaderFilterMode.Linear,
        _ => WinShaderFilterMode.DontCare,
    };

    private static WinShaderScaleMode ParseScale(string? scaleType, string? scale)
    {
        if (string.Equals(scaleType, "viewport", StringComparison.OrdinalIgnoreCase)) return WinShaderScaleMode.Viewport;
        if (string.Equals(scaleType, "source", StringComparison.OrdinalIgnoreCase) &&
            float.TryParse(scale, NumberStyles.Float, CultureInfo.InvariantCulture, out float v))
        {
            return v switch
            {
                <= 1.25f => WinShaderScaleMode.Scale1x,
                <= 2.25f => WinShaderScaleMode.Scale2x,
                <= 3.25f => WinShaderScaleMode.Scale3x,
                <= 4.25f => WinShaderScaleMode.Scale4x,
                _ => WinShaderScaleMode.Scale5x,
            };
        }
        return WinShaderScaleMode.Default;
    }

    public static async Task<List<WinOnlineShaderEntry>> FetchOnlineCatalogAsync()
    {
        var list = new List<WinOnlineShaderEntry>(s_curatedOnline);
        try
        {
            string body = await s_http.GetStringAsync("https://api.github.com/repos/libretro/slang-shaders/git/trees/master?recursive=1").ConfigureAwait(false);
            using var doc = JsonDocument.Parse(body);
            if (doc.RootElement.TryGetProperty("tree", out var tree))
            {
                var seen = new HashSet<string>(list.Select(x => x.PresetRepoPath), StringComparer.OrdinalIgnoreCase);
                foreach (var node in tree.EnumerateArray())
                {
                    if (node.GetProperty("type").GetString() != "blob") continue;
                    string p = node.GetProperty("path").GetString() ?? string.Empty;
                    if (!p.EndsWith(".slangp", StringComparison.OrdinalIgnoreCase)) continue;
                    if (!seen.Add(p)) continue;
                    string cat = p.Contains('/') ? p[..p.IndexOf('/')] : "presets";
                    list.Add(new WinOnlineShaderEntry($"slang_{p.Replace('/', '_')}", p, "libretro/slang-shaders", "master", p, cat, "Slang"));
                    if (list.Count >= 120) break;
                }
            }
        }
        catch { }
        return list;
    }

    public static async Task<string?> DownloadOnlinePresetAsync(WinOnlineShaderEntry entry)
    {
        try
        {
            string root = Directory.CreateDirectory(Path.Combine(OnlineShadersDir, entry.Repo.Replace('/', '_'))).FullName;
            var visited = new HashSet<string>(StringComparer.OrdinalIgnoreCase);

            async Task<string?> DownloadRelAsync(string repoPath)
            {
                string clean = NormalizeRepoPath(repoPath);
                string dst = Path.Combine(root, clean.Replace('/', Path.DirectorySeparatorChar));
                if (!visited.Add(clean)) return File.Exists(dst) ? dst : null;
                Directory.CreateDirectory(Path.GetDirectoryName(dst)!);
                string url = $"https://raw.githubusercontent.com/{entry.Repo}/{entry.Branch}/{Uri.EscapeDataString(clean).Replace("%2F", "/")}";
                byte[] bytes = await s_http.GetByteArrayAsync(url).ConfigureAwait(false);
                await File.WriteAllBytesAsync(dst, bytes).ConfigureAwait(false);
                return dst;
            }

            async Task ResolveIncludesAsync(string shaderRepoPath)
            {
                string? local = await DownloadRelAsync(shaderRepoPath).ConfigureAwait(false);
                if (local == null) return;
                string dirRepo = shaderRepoPath.Contains('/') ? shaderRepoPath[..shaderRepoPath.LastIndexOf('/')] : string.Empty;
                string txt = await File.ReadAllTextAsync(local).ConfigureAwait(false);
                foreach (Match m in Regex.Matches(txt, @"#include\s+""([^""]+)"""))
                {
                    string incRel = m.Groups[1].Value;
                    string target = string.IsNullOrEmpty(dirRepo) ? incRel : $"{dirRepo}/{incRel}";
                    await ResolveIncludesAsync(target).ConfigureAwait(false);
                }
            }

            string? presetLocal = await DownloadRelAsync(entry.PresetRepoPath).ConfigureAwait(false);
            if (presetLocal == null) return null;
            string presetRepoDir = entry.PresetRepoPath.Contains('/') ? entry.PresetRepoPath[..entry.PresetRepoPath.LastIndexOf('/')] : string.Empty;
            foreach (string line in await File.ReadAllLinesAsync(presetLocal).ConfigureAwait(false))
            {
                string c = line.Trim();
                var m = Regex.Match(c, @"^shader\d+\s*=\s*""?([^""\r\n]+)""?", RegexOptions.IgnoreCase);
                if (m.Success)
                {
                    string rel = m.Groups[1].Value.Trim();
                    await ResolveIncludesAsync(string.IsNullOrEmpty(presetRepoDir) ? rel : $"{presetRepoDir}/{rel}").ConfigureAwait(false);
                }
            }
            return presetLocal;
        }
        catch
        {
            return null;
        }
    }

    public static string? ImportCustomShader(string sourcePath)
    {
        try
        {
            if (!File.Exists(sourcePath)) return null;
            string name = Path.GetFileName(sourcePath);
            if (sourcePath.EndsWith(".zip", StringComparison.OrdinalIgnoreCase))
            {
                string packDir = Directory.CreateDirectory(Path.Combine(CustomShadersDir, Path.GetFileNameWithoutExtension(name))).FullName;
                ZipFile.ExtractToDirectory(sourcePath, packDir, overwriteFiles: true);
                var first = Directory.EnumerateFiles(packDir, "*.slangp", SearchOption.AllDirectories)
                    .Concat(Directory.EnumerateFiles(packDir, "*.glslp", SearchOption.AllDirectories))
                    .Concat(Directory.EnumerateFiles(packDir, "*.glsl", SearchOption.AllDirectories))
                    .Concat(Directory.EnumerateFiles(packDir, "*.slang", SearchOption.AllDirectories))
                    .FirstOrDefault();
                return first;
            }
            string dst = Path.Combine(CustomShadersDir, name);
            File.Copy(sourcePath, dst, overwrite: true);
            if (dst.EndsWith(".glsl", StringComparison.OrdinalIgnoreCase) || dst.EndsWith(".slang", StringComparison.OrdinalIgnoreCase))
            {
                string preset = Path.Combine(CustomShadersDir, Path.GetFileNameWithoutExtension(name) + ".slangp");
                WriteChainPreset(new WinShaderChainConfig
                {
                    Passes = [new WinShaderPassConfig { ShaderPath = dst, DisplayName = name, Filter = WinShaderFilterMode.Nearest, Scale = WinShaderScaleMode.Viewport }],
                }, preset);
                return preset;
            }
            return dst;
        }
        catch
        {
            return null;
        }
    }

    private static string NormalizeRepoPath(string p)
    {
        var stack = new List<string>();
        foreach (string seg in p.Replace('\\', '/').Split('/'))
        {
            if (seg is "" or ".") continue;
            if (seg == "..") { if (stack.Count > 0) stack.RemoveAt(stack.Count - 1); }
            else stack.Add(seg);
        }
        return string.Join('/', stack);
    }

    // -------------------------------------------------------------------------
    // GPU Multi-Pass SkSL Execution Engine
    // -------------------------------------------------------------------------

    private static WinShaderChainConfig GetCachedChain(string presetPath, int generation)
    {
        DateTime writeUtc = File.Exists(presetPath) ? File.GetLastWriteTimeUtc(presetPath) : DateTime.MinValue;
        lock (s_chainCacheLock)
        {
            if (s_cachedChain != null &&
                string.Equals(s_cachedPresetPath, presetPath, StringComparison.OrdinalIgnoreCase) &&
                s_cachedGen == generation &&
                s_cachedWriteUtc == writeUtc)
            {
                return s_cachedChain;
            }
            var parsed = ParseChain(presetPath);
            s_cachedPresetPath = presetPath;
            s_cachedGen = generation;
            s_cachedWriteUtc = writeUtc;
            s_cachedChain = parsed;
            return parsed;
        }
    }

    public static bool RenderChain(
        SKCanvas targetCanvas,
        GRContext? gr,
        SKImage srcImage,
        int srcW,
        int srcH,
        int outW,
        int outH,
        SKRect dstRect,
        long frameSeq,
        string presetPath,
        int generation)
    {
        if (string.IsNullOrWhiteSpace(presetPath) || !File.Exists(presetPath)) return false;
        var chain = GetCachedChain(presetPath, generation);
        if (chain.Passes.Count == 0) return false;

        SKImage currentInput = srcImage;
        int curW = srcW;
        int curH = srcH;
        var ownedIntermediates = new List<SKImage>();

        try
        {
            for (int i = 0; i < chain.Passes.Count; i++)
            {
                var pass = chain.Passes[i];
                bool isLast = i == chain.Passes.Count - 1;

                int passOutW, passOutH;
                switch (pass.Scale)
                {
                    case WinShaderScaleMode.Scale1x:
                    case WinShaderScaleMode.Scale2x:
                    case WinShaderScaleMode.Scale3x:
                    case WinShaderScaleMode.Scale4x:
                    case WinShaderScaleMode.Scale5x:
                        int m = (int)pass.Scale;
                        passOutW = Math.Clamp(curW * m, curW, 3840);
                        passOutH = Math.Clamp(curH * m, curH, 2160);
                        break;
                    default:
                        passOutW = outW;
                        passOutH = outH;
                        break;
                }

                // Software CPU safety: cap multi-pass offscreen render if gr == null
                if (gr == null && (long)passOutW * passOutH > 960L * 640L && !isLast)
                {
                    return false;
                }

                var sampling = pass.Filter == WinShaderFilterMode.Linear ? s_linear : s_nearest;
                var effect = ResolveEffectForPass(pass.ShaderPath);
                if (effect == null)
                {
                    if (isLast)
                    {
                        targetCanvas.DrawImage(currentInput, dstRect, sampling);
                        return true;
                    }
                    continue;
                }

                if (isLast)
                {
                    return DrawEffectPass(targetCanvas, effect, currentInput, curW, curH, srcW, srcH, dstRect, frameSeq, chain.Parameters, sampling);
                }

                var info = new SKImageInfo(passOutW, passOutH, SKColorType.Bgra8888, SKAlphaType.Premul);
                using var offSurface = gr != null ? (SKSurface.Create(gr, false, info) ?? SKSurface.Create(info)) : SKSurface.Create(info);
                if (offSurface == null) return false;

                offSurface.Canvas.Clear(SKColors.Black);
                var passRect = SKRect.Create(0, 0, passOutW, passOutH);
                if (!DrawEffectPass(offSurface.Canvas, effect, currentInput, curW, curH, srcW, srcH, passRect, frameSeq, chain.Parameters, sampling))
                {
                    return false;
                }
                var snap = offSurface.Snapshot();
                if (snap == null) return false;
                ownedIntermediates.Add(snap);
                currentInput = snap;
                curW = passOutW;
                curH = passOutH;
            }
            return false;
        }
        finally
        {
            foreach (var img in ownedIntermediates) img.Dispose();
        }
    }

    private static bool DrawEffectPass(
        SKCanvas canvas,
        SKRuntimeEffect effect,
        SKImage inputImage,
        int srcW,
        int srcH,
        int origW,
        int origH,
        SKRect dstRect,
        long frameSeq,
        Dictionary<string, float> paramOverrides,
        SKSamplingOptions sampling)
    {
        try
        {
            using var texShader = inputImage.ToShader(SKShaderTileMode.Clamp, SKShaderTileMode.Clamp, sampling);
            var uniforms = new SKRuntimeEffectUniforms(effect);
            TrySetUniform(effect, uniforms, "uSrcSize", new SKPoint(srcW, srcH));
            TrySetUniform(effect, uniforms, "uOrigSize", new SKPoint(origW, origH));
            TrySetUniform(effect, uniforms, "uDstSize", new SKPoint(dstRect.Width, dstRect.Height));
            TrySetUniform(effect, uniforms, "uFrame", (float)(frameSeq % 3600));

            // Dot-matrix & common parameter uniforms
            TrySetUniform(effect, uniforms, "uGamma", paramOverrides.GetValueOrDefault("gamma", 2.4f));
            TrySetUniform(effect, uniforms, "uShine", paramOverrides.GetValueOrDefault("shine", 0.05f));
            TrySetUniform(effect, uniforms, "uBlend", paramOverrides.GetValueOrDefault("blend", 0.65f));
            TrySetUniform(effect, uniforms, "uSoft", paramOverrides.GetValueOrDefault("soft", 0.0f));
            foreach (var kv in paramOverrides)
            {
                TrySetUniform(effect, uniforms, "p_" + kv.Key, kv.Value);
                TrySetUniform(effect, uniforms, kv.Key, kv.Value);
            }

            var children = new SKRuntimeEffectChildren(effect) { ["uTex"] = texShader };
            using var shader = effect.ToShader(uniforms, children);
            if (shader == null) return false;
            using var paint = new SKPaint { Shader = shader };
            canvas.DrawRect(dstRect, paint);
            return true;
        }
        catch
        {
            return false;
        }
    }

    private static void TrySetUniform(SKRuntimeEffect effect, SKRuntimeEffectUniforms uniforms, string name, SKPoint value)
    {
        if (effect.Uniforms.Contains(name)) uniforms[name] = value;
    }

    private static void TrySetUniform(SKRuntimeEffect effect, SKRuntimeEffectUniforms uniforms, string name, float value)
    {
        if (effect.Uniforms.Contains(name)) uniforms[name] = value;
    }

    private static SKRuntimeEffect? ResolveEffectForPass(string passPath)
    {
        lock (s_effectLock)
        {
            if (s_compiledEffects.TryGetValue(passPath, out var cached)) return cached;
        }

        string fileName = Path.GetFileNameWithoutExtension(passPath).ToLowerInvariant();
        string? builtinSksl = fileName switch
        {
            "dot" => DotMatrixSksl,
            "crt-lottes" => CrtLottesSksl,
            "crt-geom" => CrtGeomSksl,
            "crt-easymode" => CrtEasymodeSksl,
            "zfast-crt" or "zfast_crt" => ZfastCrtSksl,
            "crt-scanlines" => CrtScanlinesSksl,
            "lcd-grid-v2" or "lcd-gba-grid" or "lcd3x-sharp" => LcdGridSksl,
            "lcd-dmg-olive" => DmgOliveSksl,
            "pixellate" => PixellateSksl,
            "sharp-bilinear" => SharpBilinearSksl,
            "scale2x" or "xbrz-smooth" => Scale2xSksl,
            "ntsc-composite" or "ntsc-320px" => NtscSksl,
            "vhs-retro" or "vhs" => VhsSksl,
            "vibrant-hd" => VibrantSksl,
            "grayscale-pocket" => GrayscaleSksl,
            _ => null,
        };

        SKRuntimeEffect? compiled = null;
        if (builtinSksl != null)
        {
            compiled = CompileSksl(builtinSksl);
        }
        if (compiled == null && File.Exists(passPath))
        {
            string? transpiled = TryTranspileRetroArchToSksl(File.ReadAllText(passPath));
            if (transpiled != null) compiled = CompileSksl(transpiled);
        }
        compiled ??= CompileSksl(PassthroughSksl);

        lock (s_effectLock)
        {
            s_compiledEffects[passPath] = compiled;
        }
        return compiled;
    }

    private static SKRuntimeEffect? CompileSksl(string sksl)
    {
        try
        {
            return SKRuntimeEffect.CreateShader(sksl, out _);
        }
        catch
        {
            return null;
        }
    }

    private static string? TryTranspileRetroArchToSksl(string source)
    {
        // Best-effort converter for custom single-stage RetroArch fragment shaders
        try
        {
            int fragIdx = source.IndexOf("#pragma stage fragment", StringComparison.OrdinalIgnoreCase);
            if (fragIdx < 0) fragIdx = source.IndexOf("defined(FRAGMENT)", StringComparison.OrdinalIgnoreCase);
            if (fragIdx < 0) return null;

            string frag = source[fragIdx..];
            int mainIdx = frag.IndexOf("void main", StringComparison.Ordinal);
            if (mainIdx < 0) return null;
            int braceOpen = frag.IndexOf('{', mainIdx);
            int braceClose = frag.LastIndexOf('}');
            if (braceOpen < 0 || braceClose <= braceOpen) return null;

            string body = frag[(braceOpen + 1)..braceClose];
            body = Regex.Replace(body, @"COMPAT_TEXTURE\s*\(\s*\w+\s*,\s*([^)]+)\)", "sampleUV($1)");
            body = Regex.Replace(body, @"texture(?:2D)?\s*\(\s*\w+\s*,\s*([^)]+)\)", "sampleUV($1)");
            body = body.Replace("vTexCoord", "uv").Replace("TEX0.xy", "uv").Replace("gl_FragCoord.xy", "(fragCoord * (uDstSize / max(uSrcSize, float2(1.0))))");
            body = body.Replace("vec2", "float2").Replace("vec3", "float3").Replace("vec4", "float4");
            body = body.Replace("gl_FragColor =", "return half4(");
            body = Regex.Replace(body, @"FragColor\s*=\s*(.+?);", "return half4($1);");

            string header = "uniform shader uTex;\nuniform float2 uSrcSize;\nuniform float2 uOrigSize;\nuniform float2 uDstSize;\nfloat4 sampleUV(float2 p) { return float4(uTex.eval(clamp(p * uSrcSize, float2(0.5), uSrcSize - float2(0.5)))); }\nhalf4 main(float2 fragCoord) {\n  float2 uv = fragCoord / max(uSrcSize, float2(1.0));\n";
            return header + body + "\n  return half4(half3(sampleUV(uv).rgb), 1.0);\n}";
        }
        catch
        {
            return null;
        }
    }

    // Exact Themaister dot.glsl / dot.slang port to SkiaSharp SkSL
    private const string DotMatrixSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uOrigSize;
uniform float2 uDstSize;
uniform float uGamma;
uniform float uShine;
uniform float uBlend;
uniform float uSoft;

float3 texNorm(float2 uv) {
    float2 px = clamp(uv * uSrcSize, float2(0.5), uSrcSize - float2(0.5));
    return float3(uTex.eval(px).rgb);
}

float colorBloom(float3 c) {
    float bright = dot(c, float3(0.30, 0.59, 0.11));
    return mix(1.0 + uShine, 1.0 - uShine, bright);
}

float3 dotLookup(float2 pixelNo, float ox, float oy, float3 c) {
    float2 delta = fract(pixelNo) - (float2(ox, oy) + float2(0.5, 0.5));
    float d = sqrt(dot(delta, delta));
    return c * exp(-uGamma * d * colorBloom(c));
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uDstSize, float2(1.0));
    float2 pixelNo = uv * uOrigSize;
    float2 invOrig = 1.0 / max(uOrigSize, float2(1.0));

    float3 mid = dotLookup(pixelNo, 0.0, 0.0, texNorm(pixelNo * invOrig));
    float3 sum = mid;
    sum += dotLookup(pixelNo, -1.0, -1.0, texNorm((pixelNo + float2(-1.0, -1.0) * uSoft) * invOrig));
    sum += dotLookup(pixelNo,  0.0, -1.0, texNorm((pixelNo + float2( 0.0, -1.0) * uSoft) * invOrig));
    sum += dotLookup(pixelNo,  1.0, -1.0, texNorm((pixelNo + float2( 1.0, -1.0) * uSoft) * invOrig));
    sum += dotLookup(pixelNo, -1.0,  0.0, texNorm((pixelNo + float2(-1.0,  0.0) * uSoft) * invOrig));
    sum += dotLookup(pixelNo,  1.0,  0.0, texNorm((pixelNo + float2( 1.0,  0.0) * uSoft) * invOrig));
    sum += dotLookup(pixelNo, -1.0,  1.0, texNorm((pixelNo + float2(-1.0,  1.0) * uSoft) * invOrig));
    sum += dotLookup(pixelNo,  0.0,  1.0, texNorm((pixelNo + float2( 0.0,  1.0) * uSoft) * invOrig));
    sum += dotLookup(pixelNo,  1.0,  1.0, texNorm((pixelNo + float2( 1.0,  1.0) * uSoft) * invOrig));

    float3 res = mix(1.2 * mid, sum, uBlend);
    return half4(half3(clamp(res, 0.0, 1.0)), 1.0);
}
";

    private const string PassthroughSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uDstSize;
half4 main(float2 fragCoord) {
    float2 p = clamp((fragCoord / max(uDstSize, float2(1.0))) * uSrcSize, float2(0.5), uSrcSize - float2(0.5));
    return uTex.eval(p);
}
";

    private const string CrtLottesSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uOrigSize;
uniform float2 uDstSize;
uniform float p_CRT_LOTTES_MASK_DARK;
uniform float p_CRT_LOTTES_MASK_LIGHT;
uniform float p_CRT_LOTTES_HARD_SCAN;
uniform float p_CRT_LOTTES_BLOOM;
float3 fetch(float2 uv, float2 off) {
    float2 p = (floor(uv * uSrcSize + off) + float2(0.5));
    p = clamp(p, float2(0.5), uSrcSize - float2(0.5));
    return pow(clamp(float3(uTex.eval(p).rgb), 0.0, 1.0), float3(2.2));
}
half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uDstSize, float2(1.0));
    float2 dist = fract(uv * uSrcSize) - 0.5;
    float3 c0 = fetch(uv, float2(0.0));
    float3 cL = fetch(uv, float2(-1.0, 0.0));
    float3 cR = fetch(uv, float2(1.0, 0.0));
    float3 cU = fetch(uv, float2(0.0, -1.0));
    float3 cD = fetch(uv, float2(0.0, 1.0));
    float hard = p_CRT_LOTTES_HARD_SCAN < -1.0 ? p_CRT_LOTTES_HARD_SCAN : -8.0;
    float mDark = p_CRT_LOTTES_MASK_DARK > 0.0 ? p_CRT_LOTTES_MASK_DARK : 0.50;
    float mLight = p_CRT_LOTTES_MASK_LIGHT > 0.5 ? p_CRT_LOTTES_MASK_LIGHT : 1.50;
    float bloom = p_CRT_LOTTES_BLOOM;
    float3 horiz = mix(c0, (cL + c0 + cR) * 0.3333, 0.22);
    float scanW = exp2(hard * dist.y * dist.y);
    float scanNb = exp2(hard * (dist.y - sign(dist.y)) * (dist.y - sign(dist.y)));
    float3 nb = dist.y < 0.0 ? cU : cD;
    float3 color = horiz * scanW + nb * scanNb * 0.45;
    int mx = int(mod(fragCoord.x, 3.0));
    float3 mask = float3(mDark);
    if (mx == 0) mask.r = mLight; else if (mx == 1) mask.g = mLight; else mask.b = mLight;
    color = color * mask + c0 * bloom * 0.18;
    return half4(half3(pow(clamp(color, 0.0, 1.0), float3(1.0 / 2.2))), 1.0);
}
";

    private const string CrtGeomSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uOrigSize;
uniform float2 uDstSize;
half4 main(float2 fragCoord) {
    float2 uv0 = fragCoord / max(uDstSize, float2(1.0));
    float2 cc = uv0 - 0.5;
    float2 uv = uv0 + cc * dot(cc, cc) * 0.14;
    if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) return half4(0.0, 0.0, 0.0, 1.0);
    float3 col = float3(uTex.eval(clamp(uv * uSrcSize, float2(0.5), uSrcSize - float2(0.5))).rgb);
    float scan = 1.0 - 0.32 * (0.5 - 0.5 * cos(uv.y * uOrigSize.y * 6.2831853));
    float vig = 1.0 - dot(cc, cc) * 0.62;
    float mask = mod(fragCoord.x, 2.0) < 1.0 ? 1.04 : 0.90;
    return half4(half3(clamp(col * scan * vig * mask * 1.12, 0.0, 1.0)), 1.0);
}
";

    private const string CrtEasymodeSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uDstSize;
half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uDstSize, float2(1.0));
    float2 pix = uv * uSrcSize;
    float2 f = fract(pix);
    float2 s = clamp((floor(pix) + smoothstep(0.0, 1.0, f)) + float2(0.5), float2(0.5), uSrcSize - float2(0.5));
    float3 col = float3(uTex.eval(s).rgb);
    float scan = 1.0 - 0.42 * pow(sin(f.y * 3.14159265), 2.0);
    float m = 1.0 - 0.25 * step(1.5, mod(fragCoord.x, 3.0));
    return half4(half3(clamp(col * scan * m * 1.16, 0.0, 1.0)), 1.0);
}
";

    private const string ZfastCrtSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uDstSize;
half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uDstSize, float2(1.0));
    float2 tc = uv * uSrcSize;
    float3 col = float3(uTex.eval(clamp(tc, float2(0.5), uSrcSize - float2(0.5))).rgb);
    float scan = 1.0 - 0.35 * abs(sin(tc.y * 3.14159265));
    float mask = 1.0 - 0.18 * step(1.0, mod(fragCoord.x, 2.0));
    return half4(half3(clamp(col * scan * mask * 1.12, 0.0, 1.0)), 1.0);
}
";

    private const string CrtScanlinesSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uOrigSize;
uniform float2 uDstSize;
half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uDstSize, float2(1.0));
    float3 col = float3(uTex.eval(clamp(uv * uSrcSize, float2(0.5), uSrcSize - float2(0.5))).rgb);
    float scan = 0.86 + 0.14 * sin(uv.y * uOrigSize.y * 6.2831853);
    return half4(half3(clamp(col * scan * 1.08, 0.0, 1.0)), 1.0);
}
";

    private const string LcdGridSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uDstSize;
half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uDstSize, float2(1.0));
    float2 tc = uv * uSrcSize;
    float3 col = float3(uTex.eval(clamp(tc, float2(0.5), uSrcSize - float2(0.5))).rgb);
    float2 f = fract(tc);
    float bx = smoothstep(0.0, 0.14, f.x) * (1.0 - smoothstep(0.86, 1.0, f.x));
    float by = smoothstep(0.0, 0.14, f.y) * (1.0 - smoothstep(0.86, 1.0, f.y));
    return half4(half3(clamp(col * mix(1.0, bx * by, 0.30) * 1.08, 0.0, 1.0)), 1.0);
}
";

    private const string DmgOliveSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uDstSize;
half4 main(float2 fragCoord) {
    float2 tc = (fragCoord / max(uDstSize, float2(1.0))) * uSrcSize;
    float3 col = float3(uTex.eval(clamp(tc, float2(0.5), uSrcSize - float2(0.5))).rgb);
    float l = dot(col, float3(0.299, 0.587, 0.114));
    float3 olive = mix(float3(0.06, 0.22, 0.06), float3(0.61, 0.74, 0.06), l);
    return half4(half3(olive), 1.0);
}
";

    private const string PixellateSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uDstSize;
half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uDstSize, float2(1.0));
    float2 p = floor(uv * uSrcSize) + float2(0.5);
    return uTex.eval(clamp(p, float2(0.5), uSrcSize - float2(0.5)));
}
";

    private const string SharpBilinearSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uDstSize;
half4 main(float2 fragCoord) {
    float2 tc = (fragCoord / max(uDstSize, float2(1.0))) * uSrcSize;
    float2 s = max(uDstSize / max(uSrcSize, float2(1.0)), float2(1.0));
    float2 fl = floor(tc);
    float2 fr = clamp((fract(tc) - 0.5) * s + 0.5, 0.0, 1.0);
    return uTex.eval(clamp(fl + fr, float2(0.5), uSrcSize - float2(0.5)));
}
";

    private const string Scale2xSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uDstSize;
float3 sp(float2 p) { return float3(uTex.eval(clamp(p, float2(0.5), uSrcSize - float2(0.5))).rgb); }
half4 main(float2 fragCoord) {
    float2 tc = (fragCoord / max(uDstSize, float2(1.0))) * uSrcSize;
    float2 b = floor(tc) + float2(0.5);
    float2 fp = fract(tc);
    float3 E = sp(b), B = sp(b + float2(0, -1)), D = sp(b + float2(-1, 0)), F = sp(b + float2(1, 0)), H = sp(b + float2(0, 1));
    float3 o = E;
    if (distance(B, H) > 0.04 && distance(D, F) > 0.04) {
        if (fp.x < 0.5 && fp.y < 0.5 && distance(D, B) < 0.04) o = D;
        else if (fp.x >= 0.5 && fp.y < 0.5 && distance(B, F) < 0.04) o = F;
        else if (fp.x < 0.5 && fp.y >= 0.5 && distance(D, H) < 0.04) o = D;
        else if (fp.x >= 0.5 && fp.y >= 0.5 && distance(H, F) < 0.04) o = F;
    }
    return half4(half3(o), 1.0);
}
";

    private const string NtscSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uDstSize;
float3 sp(float2 p) { return float3(uTex.eval(clamp(p, float2(0.5), uSrcSize - float2(0.5))).rgb); }
half4 main(float2 fragCoord) {
    float2 p = (fragCoord / max(uDstSize, float2(1.0))) * uSrcSize;
    float3 l = sp(p - float2(0.45, 0.0)), c = sp(p), r = sp(p + float2(0.45, 0.0));
    float3 blur = (l + c + c + r) * 0.25;
    float yC = dot(c, float3(0.299, 0.587, 0.114));
    float3 chroma = blur - float3(dot(blur, float3(0.299, 0.587, 0.114)));
    return half4(half3(clamp(mix(c, float3(yC) + chroma, 0.45), 0.0, 1.0)), 1.0);
}
";

    private const string VhsSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uOrigSize;
uniform float2 uDstSize;
uniform float uFrame;
float hash(float2 p) { return fract(sin(dot(p, float2(12.9898, 78.233))) * 43758.5453); }
half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uDstSize, float2(1.0));
    float2 p = uv * uSrcSize;
    float r = uTex.eval(clamp(p + float2(0.65, 0.0), float2(0.5), uSrcSize - float2(0.5))).r;
    float g = uTex.eval(clamp(p, float2(0.5), uSrcSize - float2(0.5))).g;
    float b = uTex.eval(clamp(p - float2(0.65, 0.0), float2(0.5), uSrcSize - float2(0.5))).b;
    float grain = (hash(fragCoord + uFrame) - 0.5) * 0.04;
    float scan = 0.94 + 0.06 * sin(uv.y * uOrigSize.y * 6.2831853);
    return half4(half3(clamp(float3(r, g, b) * scan + grain, 0.0, 1.0)), 1.0);
}
";

    private const string VibrantSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uDstSize;
half4 main(float2 fragCoord) {
    float3 c = float3(uTex.eval(clamp((fragCoord / max(uDstSize, float2(1.0))) * uSrcSize, float2(0.5), uSrcSize - float2(0.5))).rgb);
    float l = dot(c, float3(0.299, 0.587, 0.114));
    c = mix(float3(l), c, 1.24);
    c = (c - 0.5) * 1.10 + 0.5;
    return half4(half3(clamp(c, 0.0, 1.0)), 1.0);
}
";

    private const string GrayscaleSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uDstSize;
half4 main(float2 fragCoord) {
    float3 c = float3(uTex.eval(clamp((fragCoord / max(uDstSize, float2(1.0))) * uSrcSize, float2(0.5), uSrcSize - float2(0.5))).rgb);
    float l = dot(c, float3(0.299, 0.587, 0.114));
    return half4(half3(l), 1.0);
}
";
}
