// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Net.Http.Headers;
using System.Text.Json;
using System.Text.Json.Serialization;
using System.Text.RegularExpressions;
using Avalonia;
using Avalonia.Media.Imaging;
using Avalonia.Platform;
using SkiaSharp;
using StormWindos.Core.Configuration;
using StormWindos.Core.Native;
using StormWindos.Core.Paths;

namespace StormWindos.UI.Views.Emulation;

public readonly record struct BezelNormalizedRect(float Left, float Top, float Right, float Bottom)
{
    public float Width => Math.Max(0.01f, Right - Left);
    public float Height => Math.Max(0.01f, Bottom - Top);
    public static readonly BezelNormalizedRect Default43 = new(0.125f, 0.0f, 0.875f, 1.0f);
}

public sealed class WindosBezelEntry
{
    public string Id { get; init; } = string.Empty;
    public string Name { get; init; } = string.Empty;
    public string Source { get; init; } = "STORM";
    public string Category { get; init; } = "ALL";
    public List<string> Systems { get; init; } = ["ALL"];
    public string FilePath { get; init; } = string.Empty;
    public string PortraitFilePath { get; init; } = string.Empty;
    public int Width { get; init; } = 1280;
    public int Height { get; init; } = 720;
    public BezelNormalizedRect Cutout { get; init; } = BezelNormalizedRect.Default43;
    public BezelNormalizedRect? PortraitCutout { get; init; }
    public bool IsCustom { get; init; }
    public bool IsOnlineDownloaded { get; init; }
    public bool HasPortraitAsset => !string.IsNullOrWhiteSpace(PortraitFilePath) && File.Exists(PortraitFilePath);
}

public sealed class OnlineBezelCatalogEntry
{
    [JsonPropertyName("id")] public string Id { get; set; } = string.Empty;
    [JsonPropertyName("name")] public string Name { get; set; } = string.Empty;
    [JsonPropertyName("source")] public string Source { get; set; } = string.Empty;
    [JsonPropertyName("systems")] public List<string> Systems { get; set; } = ["ALL"];
    [JsonPropertyName("url")] public string Url { get; set; } = string.Empty;
    [JsonPropertyName("portrait")] public bool Portrait { get; set; }
}

internal sealed class BezelManifestRootDto
{
    [JsonPropertyName("version")] public int Version { get; set; } = 1;
    [JsonPropertyName("bezels")] public List<BezelManifestEntryDto> Bezels { get; set; } = [];
    [JsonPropertyName("onlineCatalog")] public List<OnlineBezelCatalogEntry> OnlineCatalog { get; set; } = [];
}

internal sealed class BezelManifestEntryDto
{
    [JsonPropertyName("id")] public string Id { get; set; } = string.Empty;
    [JsonPropertyName("name")] public string Name { get; set; } = string.Empty;
    [JsonPropertyName("source")] public string Source { get; set; } = "STORM";
    [JsonPropertyName("category")] public string Category { get; set; } = "ALL";
    [JsonPropertyName("systems")] public List<string> Systems { get; set; } = ["ALL"];
    [JsonPropertyName("assetFile")] public string AssetFile { get; set; } = string.Empty;
    [JsonPropertyName("portraitAssetFile")] public string PortraitAssetFile { get; set; } = string.Empty;
    [JsonPropertyName("width")] public int Width { get; set; } = 1280;
    [JsonPropertyName("height")] public int Height { get; set; } = 720;
    [JsonPropertyName("cutoutLeft")] public float CutoutLeft { get; set; } = 0.125f;
    [JsonPropertyName("cutoutTop")] public float CutoutTop { get; set; } = 0.0f;
    [JsonPropertyName("cutoutRight")] public float CutoutRight { get; set; } = 0.875f;
    [JsonPropertyName("cutoutBottom")] public float CutoutBottom { get; set; } = 1.0f;
    [JsonPropertyName("portraitCutoutLeft")] public float? PortraitCutoutLeft { get; set; }
    [JsonPropertyName("portraitCutoutTop")] public float? PortraitCutoutTop { get; set; }
    [JsonPropertyName("portraitCutoutRight")] public float? PortraitCutoutRight { get; set; }
    [JsonPropertyName("portraitCutoutBottom")] public float? PortraitCutoutBottom { get; set; }
}

internal sealed class DownloadedBezelMetaDto
{
    public string Id { get; set; } = string.Empty;
    public string Name { get; set; } = string.Empty;
    public string Source { get; set; } = string.Empty;
    public List<string> Systems { get; set; } = [];
    public string FileName { get; set; } = string.Empty;
    public int Width { get; set; }
    public int Height { get; set; }
    public float CutoutLeft { get; set; }
    public float CutoutTop { get; set; }
    public float CutoutRight { get; set; }
    public float CutoutBottom { get; set; }
    public bool Portrait { get; set; }
}

/// <summary>
/// Manages offline bundled, online community-downloaded (TheBezelProject, Duimon, nosh01),
/// and user-imported graphic bezels across all 21 platforms.
/// </summary>
public static class WindosBezelCatalog
{
    private static readonly JsonSerializerOptions s_jsonOpts = new() { PropertyNameCaseInsensitive = true, WriteIndented = true };
    private static readonly HttpClient s_http = CreateHttp();

    private static HttpClient CreateHttp()
    {
        var c = new HttpClient { Timeout = TimeSpan.FromSeconds(25) };
        c.DefaultRequestHeaders.UserAgent.Add(new ProductInfoHeaderValue("STORM-WINDOS", "1.4.0"));
        return c;
    }

    public static string UserBezelsRoot => Directory.CreateDirectory(Path.Combine(StormWindosPaths.RootDirectory, "bezels")).FullName;
    public static string CustomBezelsDir => Directory.CreateDirectory(Path.Combine(UserBezelsRoot, "custom")).FullName;
    public static string OnlineBezelsDir => Directory.CreateDirectory(Path.Combine(UserBezelsRoot, "online")).FullName;

    public static string MapPlatformToManifestTag(WindosPlatform p) => p switch
    {
        WindosPlatform.MsDos => "MS_DOS",
        WindosPlatform.Msx => "MSX",
        WindosPlatform.Msx2 => "MSX2",
        WindosPlatform.Msx2Plus => "MSX2_PLUS",
        WindosPlatform.MsxTurboR => "MSX_TURBO_R",
        WindosPlatform.Windows3x => "WINDOWS_3X",
        WindosPlatform.Windows9x => "WINDOWS_9X",
        WindosPlatform.IbmPc => "IBM_PC",
        WindosPlatform.IbmPcJr => "IBM_PCJR",
        WindosPlatform.TandyVis => "TANDY_VIS",
        WindosPlatform.ForteVfx1 => "FORTE_VFX1",
        WindosPlatform.Iskra1030 => "ISKRA_1030",
        WindosPlatform.Poisk => "POISK",
        WindosPlatform.ElektronikaMs1502 => "ELEKTRONIKA_MS1502",
        WindosPlatform.WindowsNt => "WINDOWS_NT",
        WindosPlatform.Windows2000 => "WINDOWS_2000",
        WindosPlatform.WindowsXp => "WINDOWS_XP",
        WindosPlatform.IbmOs2 => "IBM_OS2",
        WindosPlatform.DaewooZemmix => "DAEWOO_ZEMMIX",
        WindosPlatform.SpectraVideoSv318 => "SPECTRAVIDEO_SV318",
        WindosPlatform.SpectraVideoSv328 => "SPECTRAVIDEO_SV328",
        _ => "MS_DOS",
    };

    private static string? FindBundledBezelsDir()
    {
        string[] candidates =
        [
            Path.Combine(AppContext.BaseDirectory, "assets", "bezels"),
            Path.Combine(AppContext.BaseDirectory, "bezels"),
            @"F:\STORM WINDOS\windows\assets\bezels",
        ];
        return candidates.FirstOrDefault(Directory.Exists);
    }

    private static BezelManifestRootDto LoadManifest(out string? baseDir)
    {
        baseDir = FindBundledBezelsDir();
        if (baseDir == null) return new BezelManifestRootDto();
        string mf = Path.Combine(baseDir, "bezel_manifest.json");
        if (!File.Exists(mf)) return new BezelManifestRootDto();
        try
        {
            return JsonSerializer.Deserialize<BezelManifestRootDto>(File.ReadAllText(mf), s_jsonOpts) ?? new BezelManifestRootDto();
        }
        catch
        {
            return new BezelManifestRootDto();
        }
    }

    public static List<WindosBezelEntry> ListForPlatform(WindosPlatform? platform = null)
    {
        var list = new List<WindosBezelEntry>();
        AppendUserMetaDir(CustomBezelsDir, isCustom: true, isOnline: false, list);
        AppendUserMetaDir(OnlineBezelsDir, isCustom: false, isOnline: true, list);

        var mf = LoadManifest(out string? baseDir);
        if (baseDir != null)
        {
            foreach (var item in mf.Bezels)
            {
                string fPath = string.IsNullOrWhiteSpace(item.AssetFile) ? string.Empty : Path.Combine(baseDir, item.AssetFile);
                string pPath = string.IsNullOrWhiteSpace(item.PortraitAssetFile) ? string.Empty : Path.Combine(baseDir, item.PortraitAssetFile);
                if (!File.Exists(fPath) && !File.Exists(pPath)) continue;

                BezelNormalizedRect? portCut = null;
                if (item.PortraitCutoutLeft is { } pl && item.PortraitCutoutTop is { } pt &&
                    item.PortraitCutoutRight is { } pr && item.PortraitCutoutBottom is { } pb)
                {
                    portCut = new BezelNormalizedRect(pl, pt, pr, pb);
                }

                list.Add(new WindosBezelEntry
                {
                    Id = item.Id,
                    Name = item.Name,
                    Source = item.Source,
                    Category = item.Category,
                    Systems = item.Systems,
                    FilePath = fPath,
                    PortraitFilePath = pPath,
                    Width = item.Width,
                    Height = item.Height,
                    Cutout = new BezelNormalizedRect(item.CutoutLeft, item.CutoutTop, item.CutoutRight, item.CutoutBottom),
                    PortraitCutout = portCut,
                });
            }
        }

        if (platform == null || platform == WindosPlatform.None) return list;
        string tag = MapPlatformToManifestTag(platform.Value);
        var exact = list.Where(e => e.Systems.Any(s => string.Equals(s, tag, StringComparison.OrdinalIgnoreCase))).ToList();
        var universal = list.Where(e => e.Systems.Any(s => string.Equals(s, "ALL", StringComparison.OrdinalIgnoreCase)) && !exact.Contains(e)).ToList();
        exact.AddRange(universal);
        return exact;
    }

    public static List<OnlineBezelCatalogEntry> ListOnlineCatalog(WindosPlatform? platform = null)
    {
        var mf = LoadManifest(out _);
        if (platform == null || platform == WindosPlatform.None) return mf.OnlineCatalog;
        string tag = MapPlatformToManifestTag(platform.Value);
        return mf.OnlineCatalog
            .Where(o => o.Systems.Any(s => string.Equals(s, tag, StringComparison.OrdinalIgnoreCase) || string.Equals(s, "ALL", StringComparison.OrdinalIgnoreCase)))
            .ToList();
    }

    public static WindosBezelEntry? FindById(string? bezelId)
    {
        if (string.IsNullOrWhiteSpace(bezelId)) return null;
        return ListForPlatform(null).FirstOrDefault(e => string.Equals(e.Id, bezelId, StringComparison.Ordinal));
    }

    public static BezelNormalizedRect DetectCutoutFromAlpha(SKBitmap bmp)
    {
        int w = bmp.Width;
        int h = bmp.Height;
        if (w <= 2 || h <= 2) return BezelNormalizedRect.Default43;
        int cx = w / 2;
        int cy = h / 2;
        if (bmp.GetPixel(cx, cy).Alpha >= 48)
        {
            return w >= h ? new BezelNormalizedRect(0.125f, 0f, 0.875f, 1f) : new BezelNormalizedRect(0.04f, 0.08f, 0.96f, 0.92f);
        }

        int left = cx;
        while (left > 0 && bmp.GetPixel(left - 1, cy).Alpha < 48) left--;
        int right = cx;
        while (right < w - 1 && bmp.GetPixel(right + 1, cy).Alpha < 48) right++;
        int top = cy;
        while (top > 0 && bmp.GetPixel(cx, top - 1).Alpha < 48) top--;
        int bottom = cy;
        while (bottom < h - 1 && bmp.GetPixel(cx, bottom + 1).Alpha < 48) bottom++;

        return new BezelNormalizedRect(
            Math.Clamp((float)left / w, 0f, 0.45f),
            Math.Clamp((float)top / h, 0f, 0.45f),
            Math.Clamp((float)(right + 1) / w, 0.55f, 1f),
            Math.Clamp((float)(bottom + 1) / h, 0.55f, 1f));
    }

    public static async Task<WindosBezelEntry?> DownloadOnlineBezelAsync(OnlineBezelCatalogEntry item)
    {
        try
        {
            byte[] data = await s_http.GetByteArrayAsync(item.Url).ConfigureAwait(false);
            string dstImg = Path.Combine(OnlineBezelsDir, $"{item.Id}.png");
            await File.WriteAllBytesAsync(dstImg, data).ConfigureAwait(false);
            using var bmp = SKBitmap.Decode(dstImg);
            if (bmp == null) return null;
            var cut = DetectCutoutFromAlpha(bmp);
            var meta = new DownloadedBezelMetaDto
            {
                Id = item.Id,
                Name = item.Name,
                Source = item.Source,
                Systems = item.Systems,
                FileName = Path.GetFileName(dstImg),
                Width = bmp.Width,
                Height = bmp.Height,
                CutoutLeft = cut.Left,
                CutoutTop = cut.Top,
                CutoutRight = cut.Right,
                CutoutBottom = cut.Bottom,
                Portrait = item.Portrait || bmp.Height > bmp.Width,
            };
            await File.WriteAllTextAsync(Path.Combine(OnlineBezelsDir, $"{item.Id}.json"), JsonSerializer.Serialize(meta, s_jsonOpts)).ConfigureAwait(false);
            return FindById(item.Id);
        }
        catch
        {
            return null;
        }
    }

    public static WindosBezelEntry? ImportCustomBezel(string sourcePath, WindosPlatform platform)
    {
        try
        {
            if (!File.Exists(sourcePath)) return null;
            string actualImagePath = sourcePath;
            if (sourcePath.EndsWith(".cfg", StringComparison.OrdinalIgnoreCase))
            {
                string cfgText = File.ReadAllText(sourcePath);
                var m = Regex.Match(cfgText, @"overlay0_overlay\s*=\s*""?([^""\r\n]+)""?", RegexOptions.IgnoreCase);
                if (!m.Success) return null;
                string rel = m.Groups[1].Value.Trim();
                actualImagePath = Path.IsPathRooted(rel) ? rel : Path.Combine(Path.GetDirectoryName(sourcePath)!, rel);
                if (!File.Exists(actualImagePath)) return null;
            }

            using var bmp = SKBitmap.Decode(actualImagePath);
            if (bmp == null) return null;
            string safeBase = Regex.Replace(Path.GetFileNameWithoutExtension(actualImagePath), @"[^a-zA-Z0-9._-]", "_");
            string id = $"custom_{safeBase}_{DateTimeOffset.UtcNow.ToUnixTimeSeconds() % 100000}";
            string ext = Path.GetExtension(actualImagePath);
            if (string.IsNullOrWhiteSpace(ext)) ext = ".png";
            string dstImg = Path.Combine(CustomBezelsDir, id + ext);
            File.Copy(actualImagePath, dstImg, overwrite: true);

            var cut = DetectCutoutFromAlpha(bmp);
            var meta = new DownloadedBezelMetaDto
            {
                Id = id,
                Name = Path.GetFileNameWithoutExtension(actualImagePath),
                Source = "Imported",
                Systems = [MapPlatformToManifestTag(platform)],
                FileName = Path.GetFileName(dstImg),
                Width = bmp.Width,
                Height = bmp.Height,
                CutoutLeft = cut.Left,
                CutoutTop = cut.Top,
                CutoutRight = cut.Right,
                CutoutBottom = cut.Bottom,
                Portrait = bmp.Height > bmp.Width,
            };
            File.WriteAllText(Path.Combine(CustomBezelsDir, $"{id}.json"), JsonSerializer.Serialize(meta, s_jsonOpts));
            WindosBezelRenderer.InvalidateCache();
            return FindById(id);
        }
        catch
        {
            return null;
        }
    }

    private static void AppendUserMetaDir(string dir, bool isCustom, bool isOnline, List<WindosBezelEntry> list)
    {
        if (!Directory.Exists(dir)) return;
        foreach (string jf in Directory.EnumerateFiles(dir, "*.json").OrderBy(x => x, StringComparer.OrdinalIgnoreCase))
        {
            try
            {
                var meta = JsonSerializer.Deserialize<DownloadedBezelMetaDto>(File.ReadAllText(jf), s_jsonOpts);
                if (meta == null) continue;
                string img = Path.Combine(dir, meta.FileName);
                if (!File.Exists(img)) continue;
                var cut = new BezelNormalizedRect(meta.CutoutLeft, meta.CutoutTop, meta.CutoutRight, meta.CutoutBottom);
                list.Add(new WindosBezelEntry
                {
                    Id = meta.Id,
                    Name = meta.Name,
                    Source = meta.Source,
                    Category = isCustom ? "Custom" : "Online",
                    Systems = meta.Systems,
                    FilePath = meta.Portrait ? string.Empty : img,
                    PortraitFilePath = meta.Portrait ? img : string.Empty,
                    Width = meta.Width,
                    Height = meta.Height,
                    Cutout = cut,
                    PortraitCutout = meta.Portrait ? cut : null,
                    IsCustom = isCustom,
                    IsOnlineDownloaded = isOnline,
                });
            }
            catch { }
        }
    }
}

/// <summary>
/// Auto-adapts graphic system bezels between Landscape (including ultra-wide edge extension)
/// and Portrait (dedicated vertical overlay or seamless side-pillar split) with cutout snapping.
/// </summary>
public static class WindosBezelRenderer
{
    private static readonly Dictionary<string, SKBitmap> s_bmpCache = new(StringComparer.Ordinal);
    private static readonly object s_cacheLock = new();
    private static readonly SKSamplingOptions s_linear = new(SKFilterMode.Linear, SKMipmapMode.Linear);

    public static void InvalidateCache()
    {
        lock (s_cacheLock)
        {
            foreach (var kv in s_bmpCache) kv.Value.Dispose();
            s_bmpCache.Clear();
        }
    }

    private static SKBitmap? LoadCachedBitmap(string path)
    {
        if (string.IsNullOrWhiteSpace(path) || !File.Exists(path)) return null;
        lock (s_cacheLock)
        {
            if (s_bmpCache.TryGetValue(path, out var existing)) return existing;
            var decoded = SKBitmap.Decode(path);
            if (decoded != null)
            {
                if (s_bmpCache.Count > 24)
                {
                    var first = s_bmpCache.Keys.First();
                    s_bmpCache[first].Dispose();
                    s_bmpCache.Remove(first);
                }
                s_bmpCache[path] = decoded;
            }
            return decoded;
        }
    }

    public static Rect ComputeViewport(
        double stageW,
        double stageH,
        int nativeW,
        int nativeH,
        WindosBezelEntry entry,
        SystemOverlayProfile prof,
        WindosScaleMode scaleMode)
    {
        bool isPortrait = stageH > stageW;
        bool useDedicatedPortrait = isPortrait && entry.HasPortraitAsset;
        var cutout = useDedicatedPortrait ? (entry.PortraitCutout ?? entry.Cutout) : entry.Cutout;
        var bmp = LoadCachedBitmap(useDedicatedPortrait ? entry.PortraitFilePath : (File.Exists(entry.FilePath) ? entry.FilePath : entry.PortraitFilePath));
        float bw = bmp?.Width ?? entry.Width;
        float bh = bmp?.Height ?? entry.Height;
        bool rotated = prof.ScreenRect is { RotationDeg: 90 or 270 };
        double srcW = Math.Max(1, rotated ? nativeH : nativeW);
        double srcH = Math.Max(1, rotated ? nativeW : nativeH);

        if (!isPortrait)
        {
            double bezelAspect = Math.Max(0.2, bw / Math.Max(1f, bh));
            double stageAspect = stageW / Math.Max(1.0, stageH);
            double drawW = stageAspect >= bezelAspect ? stageH * bezelAspect : stageW;
            double drawH = stageAspect >= bezelAspect ? stageH : stageW / bezelAspect;
            double bx = (stageW - drawW) * 0.5;
            double by = (stageH - drawH) * 0.5;
            var hole = new Rect(
                Math.Max(0, bx + cutout.Left * drawW - 2),
                Math.Max(0, by + cutout.Top * drawH - 2),
                Math.Min(stageW, bx + cutout.Right * drawW + 2) - Math.Max(0, bx + cutout.Left * drawW - 2),
                Math.Min(stageH, by + cutout.Bottom * drawH + 2) - Math.Max(0, by + cutout.Top * drawH - 2));
            return FitNativeInsideHole(hole, srcW, srcH, scaleMode);
        }

        if (useDedicatedPortrait || !prof.BezelPortraitAutoAdapt)
        {
            double bezelAspect = Math.Max(0.2, bw / Math.Max(1f, bh));
            double stageAspect = stageW / Math.Max(1.0, stageH);
            double drawW = stageAspect >= bezelAspect ? stageH * bezelAspect : stageW;
            double drawH = stageAspect >= bezelAspect ? stageH : stageW / bezelAspect;
            double bx = (stageW - drawW) * 0.5;
            double by = (stageH - drawH) * 0.5;
            var hole = new Rect(
                Math.Max(0, bx + cutout.Left * drawW - 2),
                Math.Max(0, by + cutout.Top * drawH - 2),
                Math.Min(stageW, bx + cutout.Right * drawW + 2) - Math.Max(0, bx + cutout.Left * drawW - 2),
                Math.Min(stageH, by + cutout.Bottom * drawH + 2) - Math.Max(0, by + cutout.Top * drawH - 2));
            return FitNativeInsideHole(hole, srcW, srcH, scaleMode);
        }

        // Portrait Auto-Adapt for 16:9 bezel: reserve clean room below top & above controls deck
        double zoneTop = stageH * (prof.ShowQuickKeyboard ? 0.09 : 0.04);
        double zoneBottom = stageH * (prof.ShowControlsDeck ? 0.62 : 0.96);
        double sidePad = Math.Clamp(stageW * 0.085, 22, 68);
        double rimV = 14;
        var availHole = new Rect(sidePad, zoneTop + rimV, Math.Max(64, stageW - sidePad * 2), Math.Max(64, zoneBottom - zoneTop - rimV * 2));
        return FitNativeInsideHole(availHole, srcW, srcH, scaleMode);
    }

    private static Rect FitNativeInsideHole(Rect hole, double srcW, double srcH, WindosScaleMode mode)
    {
        double hw = Math.Max(1, hole.Width);
        double hh = Math.Max(1, hole.Height);
        double outW, outH;
        if (mode == WindosScaleMode.StretchFill)
        {
            outW = hw; outH = hh;
        }
        else if (mode == WindosScaleMode.IntegerPixelPerfect)
        {
            int k = Math.Max(1, (int)Math.Floor(Math.Min(hw / srcW, hh / srcH)));
            outW = Math.Min(hw, srcW * k);
            outH = Math.Min(hh, srcH * k);
        }
        else
        {
            double asp = srcW / srcH;
            if (hw / hh > asp) { outH = hh; outW = hh * asp; }
            else { outW = hw; outH = hw / asp; }
        }
        double x = hole.X + (hw - outW) * 0.5;
        double y = hole.Y + (hh - outH) * 0.5;
        return new Rect(Math.Round(x), Math.Round(y), Math.Round(outW), Math.Round(outH));
    }

    public static WriteableBitmap? RenderBezelBitmap(
        int width,
        int height,
        Rect viewportRect,
        WindosBezelEntry entry,
        SystemOverlayProfile prof)
    {
        int w = Math.Max(64, width);
        int h = Math.Max(64, height);
        bool isPortrait = h > w;
        bool useDedicatedPortrait = isPortrait && entry.HasPortraitAsset;
        var bmp = LoadCachedBitmap(useDedicatedPortrait ? entry.PortraitFilePath : (File.Exists(entry.FilePath) ? entry.FilePath : entry.PortraitFilePath));
        if (bmp == null) return null;

        var wb = new WriteableBitmap(new PixelSize(w, h), new Vector(96, 96), PixelFormat.Bgra8888, AlphaFormat.Premul);
        using var locked = wb.Lock();
        var info = new SKImageInfo(w, h, SKColorType.Bgra8888, SKAlphaType.Premul);
        using var surface = SKSurface.Create(info, locked.Address, locked.RowBytes);
        var canvas = surface.Canvas;
        canvas.Clear(SKColors.Transparent);

        byte alphaByte = (byte)Math.Clamp((int)Math.Round(prof.BezelOpacity * 255f), 38, 255);
        using var paint = new SKPaint { IsAntialias = true, Color = new SKColor(255, 255, 255, alphaByte) };
        using var img = SKImage.FromBitmap(bmp);

        // Sample left/right pillar fill color
        var lSample = bmp.GetPixel((int)(bmp.Width * 0.03f), bmp.Height / 2);
        var rSample = bmp.GetPixel((int)(bmp.Width * 0.97f), bmp.Height / 2);
        var leftColor = lSample.Alpha > 64 ? lSample.WithAlpha(alphaByte) : new SKColor(10, 13, 20, alphaByte);
        var rightColor = rSample.Alpha > 64 ? rSample.WithAlpha(alphaByte) : new SKColor(10, 13, 20, alphaByte);

        if (!isPortrait || useDedicatedPortrait || !prof.BezelPortraitAutoAdapt)
        {
            float bezelAspect = bmp.Width / Math.Max(1f, bmp.Height);
            float stageAspect = w / Math.Max(1f, h);
            float drawW = stageAspect >= bezelAspect ? h * bezelAspect : w;
            float drawH = stageAspect >= bezelAspect ? h : w / bezelAspect;
            float bx = (w - drawW) * 0.5f;
            float by = (h - drawH) * 0.5f;
            if (bx > 1f)
            {
                using var lp = new SKPaint { Color = leftColor };
                canvas.DrawRect(0, 0, bx + 1f, h, lp);
                using var rp = new SKPaint { Color = rightColor };
                canvas.DrawRect(bx + drawW - 1f, 0, w - (bx + drawW) + 1f, h, rp);
            }
            canvas.DrawImage(img, SKRect.Create(bx, by, drawW, drawH), s_linear, paint);
        }
        else
        {
            // Auto-adapt 16:9 landscape artwork into portrait without squishing
            float leftSrcNorm = Math.Clamp(entry.Cutout.Left, 0.06f, 0.25f);
            float rightSrcNorm = Math.Clamp(entry.Cutout.Right, 0.75f, 0.94f);
            float rimV = 14f;
            float frameTop = Math.Max(0, (float)viewportRect.Y - rimV);
            float frameBot = Math.Min(h, (float)viewportRect.Bottom + rimV);

            float lx = (float)viewportRect.X;
            float rx = (float)viewportRect.Right;
            if (lx > 1f)
            {
                using var lp = new SKPaint { Color = leftColor };
                canvas.DrawRect(0, frameTop, lx + 2f, frameBot - frameTop, lp);
                canvas.DrawImage(
                    img,
                    SKRect.Create(0, 0, bmp.Width * leftSrcNorm, bmp.Height),
                    SKRect.Create(0, frameTop, lx + 2f, frameBot - frameTop),
                    s_linear,
                    paint);
            }
            if (rx < w - 1f)
            {
                using var rp = new SKPaint { Color = rightColor };
                canvas.DrawRect(rx - 2f, frameTop, w - rx + 2f, frameBot - frameTop, rp);
                canvas.DrawImage(
                    img,
                    SKRect.Create(bmp.Width * rightSrcNorm, 0, bmp.Width * (1f - rightSrcNorm), bmp.Height),
                    SKRect.Create(rx - 2f, frameTop, w - rx + 2f, frameBot - frameTop),
                    s_linear,
                    paint);
            }

            // Molded top & bottom horizontal bezel bands around cutout
            using var bandShader = SKShader.CreateLinearGradient(
                new SKPoint(lx, 0),
                new SKPoint(rx, 0),
                [leftColor, new SKColor(26, 30, 40, alphaByte), rightColor],
                null,
                SKShaderTileMode.Clamp);
            using var bandPaint = new SKPaint { Shader = bandShader };
            canvas.DrawRect(lx, frameTop, rx - lx, (float)viewportRect.Y - frameTop + 2f, bandPaint);
            canvas.DrawRect(lx, (float)viewportRect.Bottom - 2f, rx - lx, frameBot - (float)viewportRect.Bottom + 2f, bandPaint);
        }

        canvas.Flush();
        return wb;
    }

    public static WriteableBitmap? RenderThumbnailBitmap(WindosBezelEntry entry, int width = 224, int height = 126)
    {
        string path = File.Exists(entry.FilePath) ? entry.FilePath : entry.PortraitFilePath;
        var bmp = LoadCachedBitmap(path);
        if (bmp == null) return null;

        var wb = new WriteableBitmap(new PixelSize(width, height), new Vector(96, 96), PixelFormat.Bgra8888, AlphaFormat.Premul);
        using var locked = wb.Lock();
        var info = new SKImageInfo(width, height, SKColorType.Bgra8888, SKAlphaType.Premul);
        using var surface = SKSurface.Create(info, locked.Address, locked.RowBytes);
        var canvas = surface.Canvas;
        canvas.Clear(SKColor.Parse("#0A0D14"));

        float aspect = bmp.Width / Math.Max(1f, bmp.Height);
        float boxAspect = width / Math.Max(1f, height);
        float dw = boxAspect >= aspect ? height * aspect : width;
        float dh = boxAspect >= aspect ? height : width / aspect;
        using var img = SKImage.FromBitmap(bmp);
        canvas.DrawImage(img, SKRect.Create((width - dw) * 0.5f, (height - dh) * 0.5f, dw, dh), s_linear);
        canvas.Flush();
        return wb;
    }
}
