// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Globalization;
using System.IO.Compression;
using System.Security.Cryptography;
using System.Text;
using System.Text.Json;
using System.Text.RegularExpressions;
using StormWindos.Core.Configuration;
using StormWindos.Core.Native;
using StormWindos.Core.Paths;
using StormWindos.Core.Subsystems;

namespace StormWindos.Core.Library;

public enum GbcaPlatformFilter
{
    All = 0,
    MsDos = 1,
    Msx = 2,
    Msx2 = 3,
    Msx2Plus = 4,
    MsxTurboR = 5,
    Windows3x = 6,
    Windows9x = 7,
    Favorites = 8,
    IbmPcJr = 10,
    TandyVis = 11,
    SpectraVideoSv318 = 21,
}

public enum GbcaSortMode
{
    Title = 0,
    RecentlyPlayed = 1,
    MostPlayed = 2,
    FileSize = 3,
    Platform = 4,
}

/// <summary>
/// Scans user game folders for MS-DOS, IBM PCjr, Tandy VIS, Windows 3x/9x,
/// MSX/MSX2/MSX2+/Turbo R, SpectraVideo SV-318/328, and eXo collection images
/// using storm_windos_detect_platform_file, tracks Favorites and Recently Played,
/// and fetches/caches official boxart via Libretro index or RetroAchievements.
/// </summary>
public sealed partial class WindosRomLibrary
{
    private static readonly Regex s_parensTagRegex = new(@"\s*[\(\[][^\)\]]*[\)\]]", RegexOptions.Compiled);
    private static readonly Regex s_nonAlnumRegex = new(@"[^a-z0-9]+", RegexOptions.Compiled);
    private static readonly Regex s_yearRegex = new(@"\b(19\d\d|20\d\d)\b", RegexOptions.Compiled);
    private static readonly Dictionary<string, string[]> s_japanRomajiAliases = new(StringComparer.Ordinal);

    public sealed record LibretroIndexEntry(
        string FileName,
        string NormalizedTitle,
        string[] Tokens,
        IReadOnlyList<string> RegionTags,
        int BaseRegionScore
    );

    public sealed class LibretroSystemIndex
    {
        public List<LibretroIndexEntry> Entries { get; } = [];
        public Dictionary<string, List<LibretroIndexEntry>> ByNormalizedTitle { get; } = new(StringComparer.Ordinal);
    }

    private readonly List<WindosRomRecord> _roms = [];
    private readonly object _syncLock = new();
    private readonly HttpClient _httpClient = new() { Timeout = TimeSpan.FromSeconds(14) };
    private readonly Dictionary<string, List<string>> _indexCache = new(StringComparer.OrdinalIgnoreCase);
    private readonly Dictionary<string, LibretroSystemIndex> _regionalIndexCache = new(StringComparer.OrdinalIgnoreCase);
    private readonly SemaphoreSlim _indexLock = new(1, 1);
    private volatile bool _showLibretroCovers;
    private volatile bool _showRaCovers;
    private string _raUsername = string.Empty;
    private string _raToken = string.Empty;

    public event Action? LibraryChanged;
    public event Action<WindosRomRecord>? CoverArtUpdated;

    public IReadOnlyList<WindosRomRecord> AllRoms
    {
        get
        {
            lock (_syncLock) return _roms.ToList();
        }
    }

    public WindosRomLibrary()
    {
        _httpClient.DefaultRequestHeaders.UserAgent.ParseAdd("STORM-WINDOS/1.10.4 (Windows)");
        try
        {
            var initial = WindosSettingsStore.Load();
            ConfigureCoverSources(initial.ShowLibretroCovers, initial.ShowRaCovers, initial.RetroAchievementsUsername, initial.RetroAchievementsToken);
        }
        catch
        {
        }
        LoadCache();
    }

    public void ConfigureCoverSources(bool showLibretroCovers, bool showRaCovers, string? raUsername = null, string? raToken = null)
    {
        _showLibretroCovers = showLibretroCovers;
        _showRaCovers = showRaCovers;
        if (raUsername != null) _raUsername = raUsername;
        if (raToken != null) _raToken = raToken;
    }

    public Task RescanAsync(IEnumerable<string>? userFolders = null, CancellationToken ct = default)
        => ScanDirectoriesAsync(userFolders, ct);

    private void LoadCache()
    {
        try
        {
            string path = StormWindosPaths.LibraryCachePath;
            if (!File.Exists(path)) return;
            string json = File.ReadAllText(path);
            var list = JsonSerializer.Deserialize(json, GbcaJsonContext.Default.ListWindosRomRecord);
            if (list != null)
            {
                lock (_syncLock)
                {
                    _roms.Clear();
                    _roms.AddRange(list.Where(r => !string.IsNullOrWhiteSpace(r.FilePath) && File.Exists(r.FilePath)));
                }
            }
        }
        catch
        {
        }
    }

    private void SaveCache()
    {
        try
        {
            Directory.CreateDirectory(StormWindosPaths.CacheDirectory);
            lock (_syncLock)
            {
                string json = JsonSerializer.Serialize(_roms, GbcaJsonContext.Default.ListWindosRomRecord);
                File.WriteAllText(StormWindosPaths.LibraryCachePath, json);
            }
        }
        catch
        {
        }
    }

    private static bool IsRejectedSystemPath(string filePath)
    {
        if (string.IsNullOrWhiteSpace(filePath)) return true;
        string lower = filePath.ToLowerInvariant();
        string ext = Path.GetExtension(lower);
        if (ext is ".col" or ".sg" or ".sc" or ".sf" or ".sf7" or ".mv" or ".omv")
        {
            return true;
        }
        if (lower.Contains("colecovision", StringComparison.Ordinal) ||
            lower.Contains("sg-1000", StringComparison.Ordinal) ||
            lower.Contains("sg1000", StringComparison.Ordinal) ||
            lower.Contains("sc-3000", StringComparison.Ordinal) ||
            lower.Contains("sc3000", StringComparison.Ordinal) ||
            lower.Contains("sf-7000", StringComparison.Ordinal) ||
            lower.Contains("windows 7", StringComparison.Ordinal) ||
            lower.Contains("windows 8", StringComparison.Ordinal) ||
            lower.Contains("windows 10", StringComparison.Ordinal) ||
            lower.Contains("windows 11", StringComparison.Ordinal) ||
            lower.Contains("win10", StringComparison.Ordinal) ||
            lower.Contains("win11", StringComparison.Ordinal))
        {
            return true;
        }
        return false;
    }

    private static bool IsExoPath(string filePath)
    {
        if (string.IsNullOrWhiteSpace(filePath)) return false;
        string lower = filePath.ToLowerInvariant();
        return lower.Contains("exodos", StringComparison.Ordinal) ||
               lower.Contains("exowin3x", StringComparison.Ordinal) ||
               lower.Contains("exo_win3x", StringComparison.Ordinal) ||
               lower.Contains("exowin9x", StringComparison.Ordinal) ||
               lower.Contains("exo_win9x", StringComparison.Ordinal) ||
               lower.Contains("!dos", StringComparison.Ordinal) ||
               lower.Contains("!win3x", StringComparison.Ordinal) ||
               lower.Contains("!win9x", StringComparison.Ordinal) ||
               Path.GetExtension(lower) == ".exo";
    }

    public static bool IsSupportedRomExtension(string filePath)
    {
        if (IsRejectedSystemPath(filePath)) return false;
        string low = filePath.ToLowerInvariant();
        if (low.EndsWith(".tar.gz", StringComparison.Ordinal) ||
            low.EndsWith(".tar.bz2", StringComparison.Ordinal) ||
            low.EndsWith(".tar.xz", StringComparison.Ordinal))
        {
            return true;
        }
        string ext = Path.GetExtension(low);
        return ext is ".zip" or ".dosz" or ".7z" or ".rar" or ".exo"
            or ".tar" or ".tgz" or ".tbz2" or ".txz" or ".gz" or ".bz2" or ".xz"
            or ".exe" or ".com" or ".bat" or ".conf"
            or ".img" or ".ima" or ".flp" or ".vhd" or ".vhdx" or ".vmdk" or ".vdi" or ".hdd"
            or ".iso" or ".cue" or ".bin" or ".chd"
            or ".rom" or ".mx1" or ".mx2" or ".dsk" or ".cas" or ".ri" or ".tsx" or ".m3u" or ".jrc";
    }

    public async Task ScanDirectoriesAsync(IEnumerable<string>? userFolders, CancellationToken ct = default)
    {
        var dirs = new List<string>();
        foreach (var d in StormWindosPaths.DiscoverRomDirectories())
        {
            if (!dirs.Contains(d, StringComparer.OrdinalIgnoreCase)) dirs.Add(d);
        }
        if (userFolders != null)
        {
            foreach (var d in userFolders)
            {
                if (!string.IsNullOrWhiteSpace(d) && !dirs.Contains(d, StringComparer.OrdinalIgnoreCase))
                {
                    dirs.Add(d);
                }
            }
        }

        var discovered = new List<WindosRomRecord>();
        await Task.Run(() =>
        {
            foreach (string dir in dirs)
            {
                if (ct.IsCancellationRequested) break;
                if (!Directory.Exists(dir)) continue;

                try
                {
                    var allFiles = Directory.EnumerateFiles(dir, "*.*", SearchOption.AllDirectories).ToList();
                    var excludedTracks = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
                    foreach (string sf in allFiles)
                    {
                        string sExt = Path.GetExtension(sf).ToLowerInvariant();
                        string sDir = Path.GetDirectoryName(sf) ?? dir;
                        string sStem = Path.GetFileNameWithoutExtension(sf);
                        if (sExt == ".ccd")
                        {
                            excludedTracks.Add(Path.GetFullPath(Path.Combine(sDir, sStem + ".img")));
                            excludedTracks.Add(Path.GetFullPath(Path.Combine(sDir, sStem + ".sub")));
                        }
                        else if (sExt == ".mds")
                        {
                            excludedTracks.Add(Path.GetFullPath(Path.Combine(sDir, sStem + ".mdf")));
                        }
                        else if (sExt is ".cue" or ".m3u" or ".gdi")
                        {
                            if (sExt == ".cue") excludedTracks.Add(Path.GetFullPath(Path.Combine(sDir, sStem + ".bin")));
                            try
                            {
                                var lines = File.ReadLines(sf);
                                if (sExt == ".gdi") lines = lines.Skip(1);
                                foreach (string line in lines)
                                {
                                    string t = line.Trim();
                                    if (string.IsNullOrWhiteSpace(t) || (sExt == ".m3u" && t.StartsWith('#'))) continue;
                                    if (sExt == ".cue" && !t.StartsWith("FILE ", StringComparison.OrdinalIgnoreCase)) continue;
                                    string? refName = null;
                                    if (sExt == ".m3u")
                                    {
                                        refName = t;
                                    }
                                    else
                                    {
                                        int q1 = t.IndexOf('"');
                                        if (q1 >= 0)
                                        {
                                            int q2 = t.IndexOf('"', q1 + 1);
                                            if (q2 > q1) refName = t.Substring(q1 + 1, q2 - q1 - 1).Trim();
                                        }
                                        else
                                        {
                                            var parts = t.Split(' ', StringSplitOptions.RemoveEmptyEntries);
                                            int idx = sExt == ".gdi" ? 4 : 1;
                                            if (parts.Length > idx) refName = parts[idx].Trim();
                                        }
                                    }
                                    if (!string.IsNullOrWhiteSpace(refName))
                                    {
                                        excludedTracks.Add(Path.GetFullPath(Path.Combine(sDir, refName)));
                                    }
                                }
                            }
                            catch { }
                        }
                    }

                    var files = allFiles
                        .Where(IsSupportedRomExtension)
                        .Where(f => !excludedTracks.Contains(Path.GetFullPath(f)));

                    foreach (string file in files)
                    {
                        if (ct.IsCancellationRequested) break;
                        var rec = InspectRomFile(file);
                        if (rec != null)
                        {
                            discovered.Add(rec);
                        }
                    }
                }
                catch
                {
                }
            }
        }, ct).ConfigureAwait(false);

        lock (_syncLock)
        {
            var existingMap = _roms.ToDictionary(r => r.FilePath, StringComparer.OrdinalIgnoreCase);
            foreach (var rec in discovered)
            {
                if (existingMap.TryGetValue(rec.FilePath, out var prev))
                {
                    rec.IsFavorite = prev.IsFavorite;
                    rec.PlayCount = prev.PlayCount;
                    rec.LastPlayedUtc = prev.LastPlayedUtc;
                    if (string.IsNullOrWhiteSpace(rec.CoverLocalPath)) rec.CoverLocalPath = prev.CoverLocalPath;
                    if (string.IsNullOrWhiteSpace(rec.RaHash)) rec.RaHash = prev.RaHash;
                    rec.OverrideVideoFilter ??= prev.OverrideVideoFilter;
                    rec.OverrideScaleMode ??= prev.OverrideScaleMode;
                    rec.OverrideFastForwardMultiplier ??= prev.OverrideFastForwardMultiplier;
                    rec.OverrideRewindEnabled ??= prev.OverrideRewindEnabled;
                }
            }
            _roms.Clear();
            _roms.AddRange(discovered);
        }

        SaveCache();
        LibraryChanged?.Invoke();
    }

    public static bool TryExtractRomFromZip(string zipPath, out byte[] romBytes, out string innerEntryName)
    {
        romBytes = [];
        innerEntryName = string.Empty;
        const long maxRomBytes = 64L * 1024 * 1024;

        if (string.IsNullOrWhiteSpace(zipPath) || !File.Exists(zipPath)) return false;

        try
        {
            using var archive = ZipFile.OpenRead(zipPath);
            ZipArchiveEntry? match = null;
            foreach (var entry in archive.Entries)
            {
                if (string.IsNullOrEmpty(entry.Name) || entry.Length <= 0 || entry.Length > maxRomBytes) continue;
                string ext = Path.GetExtension(entry.Name).ToLowerInvariant();
                if (ext is ".rom" or ".mx1" or ".mx2" or ".dsk" or ".cas" or ".exe" or ".com" or ".bat" or ".img" or ".iso")
                {
                    match = entry;
                    break;
                }
            }

            if (match == null) return false;

            using var stream = match.Open();
            using var ms = new MemoryStream((int)Math.Min(match.Length, maxRomBytes));
            byte[] buf = new byte[81920];
            long total = 0;
            int read;
            while ((read = stream.Read(buf, 0, buf.Length)) > 0)
            {
                total += read;
                if (total > maxRomBytes) return false;
                ms.Write(buf, 0, read);
            }

            if (ms.Length == 0) return false;
            romBytes = ms.ToArray();
            innerEntryName = Path.GetFileName(match.Name);
            return true;
        }
        catch
        {
            romBytes = [];
            innerEntryName = string.Empty;
            return false;
        }
    }

    public WindosRomRecord? InspectRomFile(string filePath)
    {
        if (string.IsNullOrWhiteSpace(filePath) || !File.Exists(filePath)) return null;
        if (IsRejectedSystemPath(filePath)) return null;

        WindosPlatform detected = WindosPlatform.None;
        if (NativeCoreBindings.IsAvailable)
        {
            int p = NativeCoreBindings.storm_windos_detect_platform_file(filePath);
            if (Enum.IsDefined(typeof(WindosPlatform), p))
            {
                detected = (WindosPlatform)p;
            }
        }
        if (detected == WindosPlatform.None)
        {
            detected = DetectPlatformByExtensionAndName(filePath);
        }
        if (detected == WindosPlatform.None) return null;

        var fi = new FileInfo(filePath);
        ulong fileSize = (ulong)Math.Max(0L, fi.Length);
        if (fileSize < 16) return null;

        uint crc32 = 0;
        string md5Hex = string.Empty;
        if (fi.Length <= 32L * 1024 * 1024)
        {
            try
            {
                byte[] bytes = File.ReadAllBytes(filePath);
                crc32 = ComputeCrc32(bytes);
                md5Hex = Convert.ToHexStringLower(MD5.HashData(bytes));
            }
            catch
            {
            }
        }

        bool isMsx = detected is WindosPlatform.Msx or WindosPlatform.Msx2 or WindosPlatform.Msx2Plus or WindosPlatform.MsxTurboR or WindosPlatform.SpectraVideoSv318;
        bool isPc86 = false;
        string maker = detected switch
        {
            WindosPlatform.Msx or WindosPlatform.Msx2 or WindosPlatform.Msx2Plus or WindosPlatform.MsxTurboR => "MSX",
            WindosPlatform.SpectraVideoSv318 => "SpectraVideo",
            WindosPlatform.TandyVis => "Tandy / Memorex",
            WindosPlatform.Windows3x or WindosPlatform.Windows9x => "Microsoft",
            _ => "IBM PC",
        };
        string coreHint = "STORM CORE";
        bool isExo = IsExoPath(filePath);

        var rec = new WindosRomRecord
        {
            FilePath = filePath,
            FileName = Path.GetFileName(filePath),
            Platform = detected,
            Title = Path.GetFileNameWithoutExtension(filePath),
            GameCode = string.Empty,
            Maker = maker,
            Region = "World",
            Crc32 = crc32,
            Md5 = md5Hex,
            RomSize = (uint)Math.Min(fileSize, uint.MaxValue),
            HardwareFlags = isMsx ? (StormHwFlags.Keyboard | StormHwFlags.R800Cpu) : (StormHwFlags.Keyboard | StormHwFlags.Mouse),
            ActiveCoreHint = coreHint,
            RaHash = md5Hex,
            IsExoCollection = isExo,
        };

        string upperName = rec.FileName.ToUpperInvariant();
        if (upperName.Contains("[RUS]") || upperName.Contains("[M. RUS]") || upperName.Contains("(RU)") || upperName.Contains("[RU]"))
        {
            rec.Region = "Russia";
        }
        else if (string.IsNullOrWhiteSpace(rec.Region) || rec.Region == "World")
        {
            if (upperName.Contains("[US]") || upperName.Contains("(USA")) rec.Region = "USA";
            else if (upperName.Contains("[EU]") || upperName.Contains("(EUROPE")) rec.Region = "Europe";
            else if (upperName.Contains("[JP]") || upperName.Contains("(JAPAN")) rec.Region = "Japan";
        }

        string cachedCover = GetExpectedCoverCachePath(rec);
        if (File.Exists(cachedCover) && new FileInfo(cachedCover).Length > 512)
        {
            rec.CoverLocalPath = cachedCover;
        }

        return rec;
    }

    private static WindosPlatform DetectPlatformByExtensionAndName(string filePath)
    {
        if (IsRejectedSystemPath(filePath)) return WindosPlatform.None;
        string ext = Path.GetExtension(filePath).ToLowerInvariant();
        string lower = filePath.ToLowerInvariant();

        // eXo collections
        if (lower.Contains("exowin9x", StringComparison.Ordinal) || lower.Contains("exo_win9x", StringComparison.Ordinal) || lower.Contains("!win9x", StringComparison.Ordinal))
            return WindosPlatform.Windows9x;
        if (lower.Contains("exowin3x", StringComparison.Ordinal) || lower.Contains("exo_win3x", StringComparison.Ordinal) || lower.Contains("!win3x", StringComparison.Ordinal))
            return WindosPlatform.Windows3x;
        if (lower.Contains("exodos", StringComparison.Ordinal) || lower.Contains("!dos", StringComparison.Ordinal) || ext == ".exo")
            return WindosPlatform.MsDos;

        // Unsupported workstation OSes
        if (lower.Contains("windows nt") || lower.Contains("winnt") || lower.Contains("nt4") || lower.Contains("nt 4") || lower.Contains("nt35") || lower.Contains("nt 3.5") ||
            lower.Contains("windows 2000") || lower.Contains("win2000") || lower.Contains("win2k") || lower.Contains("w2k") ||
            lower.Contains("windows xp") || lower.Contains("winxp") || lower.Contains("wxp") ||
            lower.Contains("os-2") || lower.Contains("os/2") || lower.Contains("ibm os2") || lower.Contains("os2 warp") || lower.Contains("warp 4") || lower.Contains("warp4"))
            return WindosPlatform.None;
        if (lower.Contains("pcjr") || lower.Contains("pc-jr") || lower.Contains("pc jr") || ext == ".jrc")
            return WindosPlatform.IbmPcJr;
        if (lower.Contains("memorex vis") || lower.Contains("tandy vis") || lower.Contains("modular windows") || lower.Contains("[vis]"))
            return WindosPlatform.TandyVis;
        if (lower.Contains("zemmix") || lower.Contains("daewoo") || lower.Contains("cpc-50") || lower.Contains("cpc-300") || lower.Contains("cpc-400") || lower.Contains("dpc-100") || lower.Contains("dpc-200"))
            return WindosPlatform.Msx2;
        if (lower.Contains("svi-318") || lower.Contains("svi 318") || lower.Contains("sv-318") || lower.Contains("sv318") ||
            lower.Contains("svi-328") || lower.Contains("svi 328") || lower.Contains("sv-328") || lower.Contains("sv328") ||
            lower.Contains("spectravideo") || lower.Contains("spectra video") || lower.Contains("spectra-video") ||
            ext is ".ri" or ".svi")
            return WindosPlatform.SpectraVideoSv318;

        return ext switch
        {
            ".mx1" => WindosPlatform.Msx,
            ".mx2" => lower.Contains("2+") || lower.Contains("msx2+") ? WindosPlatform.Msx2Plus : WindosPlatform.Msx2,
            ".ri" or ".svi" => WindosPlatform.SpectraVideoSv318,
            ".rom" or ".dsk" or ".cas" => (lower.Contains("turbo") || lower.Contains("msxtr") || lower.Contains("a1gt") || lower.Contains("a1st")) ? WindosPlatform.MsxTurboR
                                       : lower.Contains("2+") ? WindosPlatform.Msx2Plus
                                       : lower.Contains("msx2") ? WindosPlatform.Msx2
                                       : WindosPlatform.Msx,
            ".zip" or ".dosz" or ".exe" or ".com" or ".bat" or ".img" or ".ima" or ".vhd" or ".vhdx" or ".vmdk" or ".vdi" or ".hdd" or ".iso" or ".cue" or ".bin" or ".chd" or ".m3u" or ".7z" =>
                (lower.Contains("win95") || lower.Contains("win98") || lower.Contains("windows 9") || lower.Contains("win 9x") || lower.Contains("w9x"))
                    ? WindosPlatform.Windows9x
                    : (lower.Contains("win3") || lower.Contains("windows 3") || lower.Contains("w3x"))
                        ? WindosPlatform.Windows3x
                        : WindosPlatform.MsDos,
            _ => WindosPlatform.None,
        };
    }

    private static uint ComputeCrc32(ReadOnlySpan<byte> data)
    {
        uint crc = 0xFFFFFFFFu;
        foreach (byte b in data)
        {
            crc ^= b;
            for (int k = 0; k < 8; k++)
            {
                crc = (crc & 1) != 0 ? (crc >> 1) ^ 0xEDB88320u : (crc >> 1);
            }
        }
        return crc ^ 0xFFFFFFFFu;
    }

    public WindosRomRecord? ImportSingleFile(string filePath)
    {
        var rec = InspectRomFile(filePath);
        if (rec == null) return null;

        bool added = false;
        lock (_syncLock)
        {
            var existing = _roms.FirstOrDefault(r => string.Equals(r.FilePath, filePath, StringComparison.OrdinalIgnoreCase));
            if (existing != null) return existing;
            _roms.Add(rec);
            added = true;
        }
        if (added)
        {
            SaveCache();
            LibraryChanged?.Invoke();
        }
        return rec;
    }

    public WindosRomRecord? ReplaceRomRecord(string oldFilePath, string newFilePath)
    {
        var rec = InspectRomFile(newFilePath);
        if (rec == null) return null;

        lock (_syncLock)
        {
            var old = _roms.FirstOrDefault(r => string.Equals(r.FilePath, oldFilePath, StringComparison.OrdinalIgnoreCase));
            if (old != null)
            {
                rec.IsFavorite = old.IsFavorite;
                rec.PlayCount = old.PlayCount;
                rec.LastPlayedUtc = old.LastPlayedUtc;
                if (string.IsNullOrWhiteSpace(rec.CoverLocalPath) && !string.IsNullOrWhiteSpace(old.CoverLocalPath) && File.Exists(old.CoverLocalPath))
                {
                    rec.CoverLocalPath = old.CoverLocalPath;
                }
                _roms.Remove(old);
            }
            _roms.RemoveAll(r => string.Equals(r.FilePath, newFilePath, StringComparison.OrdinalIgnoreCase));
            _roms.Add(rec);
        }

        SaveCache();
        LibraryChanged?.Invoke();
        return rec;
    }

    public bool DeleteRom(WindosRomRecord rom)
    {
        if (rom == null || rom.IsCloudSgw || string.IsNullOrWhiteSpace(rom.FilePath)) return false;
        try
        {
            if (File.Exists(rom.FilePath))
            {
                File.Delete(rom.FilePath);
            }
            lock (_syncLock)
            {
                _roms.RemoveAll(r => string.Equals(r.FilePath, rom.FilePath, StringComparison.OrdinalIgnoreCase));
            }
            SaveCache();
            LibraryChanged?.Invoke();
            return true;
        }
        catch
        {
            return false;
        }
    }

    public IReadOnlyList<WindosRomRecord> Query(
        string searchQuery,
        GbcaPlatformFilter filter,
        GbcaSortMode sortMode)
    {
        IEnumerable<WindosRomRecord> q;
        lock (_syncLock) q = _roms.ToList();

        q = filter switch
        {
            GbcaPlatformFilter.MsDos => q.Where(r => r.Platform == WindosPlatform.MsDos),
            GbcaPlatformFilter.Msx => q.Where(r => r.Platform == WindosPlatform.Msx),
            GbcaPlatformFilter.Msx2 => q.Where(r => r.Platform == WindosPlatform.Msx2),
            GbcaPlatformFilter.Msx2Plus => q.Where(r => r.Platform == WindosPlatform.Msx2Plus),
            GbcaPlatformFilter.MsxTurboR => q.Where(r => r.Platform == WindosPlatform.MsxTurboR),
            GbcaPlatformFilter.Windows3x => q.Where(r => r.Platform == WindosPlatform.Windows3x),
            GbcaPlatformFilter.Windows9x => q.Where(r => r.Platform == WindosPlatform.Windows9x),
            GbcaPlatformFilter.IbmPcJr => q.Where(r => r.Platform == WindosPlatform.IbmPcJr),
            GbcaPlatformFilter.TandyVis => q.Where(r => r.Platform == WindosPlatform.TandyVis),
            GbcaPlatformFilter.SpectraVideoSv318 => q.Where(r => r.Platform == WindosPlatform.SpectraVideoSv318),
            GbcaPlatformFilter.Favorites => q.Where(r => r.IsFavorite),
            _ => q,
        };

        if (!string.IsNullOrWhiteSpace(searchQuery))
        {
            string s = searchQuery.Trim();
            q = q.Where(r =>
                r.GetDisplayTitle().Contains(s, StringComparison.OrdinalIgnoreCase) ||
                r.Title.Contains(s, StringComparison.OrdinalIgnoreCase) ||
                r.GameCode.Contains(s, StringComparison.OrdinalIgnoreCase) ||
                r.Crc32Hex.Contains(s, StringComparison.OrdinalIgnoreCase));
        }

        q = sortMode switch
        {
            GbcaSortMode.RecentlyPlayed => q.OrderByDescending(r => r.LastPlayedUtc ?? DateTime.MinValue),
            GbcaSortMode.MostPlayed => q.OrderByDescending(r => r.PlayCount),
            GbcaSortMode.FileSize => q.OrderByDescending(r => r.RomSize),
            GbcaSortMode.Platform => q.OrderBy(r => r.Platform).ThenBy(r => r.GetDisplayTitle(), StringComparer.OrdinalIgnoreCase),
            _ => q.OrderBy(r => r.GetDisplayTitle(), StringComparer.OrdinalIgnoreCase),
        };

        return q.ToList();
    }

    public void SyncFavoritesAndRecents(GbcaAppSettings settings)
    {
        lock (_syncLock)
        {
            foreach (var r in _roms)
            {
                r.IsFavorite = settings.FavoriteRoms.Contains(r.FilePath, StringComparer.OrdinalIgnoreCase);
            }
        }
    }

    public void SaveMetadataChanges() => SaveCache();

    public void RecordPlay(WindosRomRecord rom, GbcaAppSettings settings)
    {
        lock (_syncLock)
        {
            rom.PlayCount++;
            rom.LastPlayedUtc = DateTime.UtcNow;
        }
        settings.RecentRoms.RemoveAll(p => string.Equals(p, rom.FilePath, StringComparison.OrdinalIgnoreCase));
        settings.RecentRoms.Insert(0, rom.FilePath);
        if (settings.RecentRoms.Count > 40) settings.RecentRoms.RemoveAt(settings.RecentRoms.Count - 1);
        SaveCache();
    }

    public void ToggleFavorite(WindosRomRecord rom, GbcaAppSettings settings)
    {
        lock (_syncLock)
        {
            rom.IsFavorite = !rom.IsFavorite;
            if (rom.IsFavorite)
            {
                if (!settings.FavoriteRoms.Contains(rom.FilePath, StringComparer.OrdinalIgnoreCase))
                {
                    settings.FavoriteRoms.Add(rom.FilePath);
                }
            }
            else
            {
                settings.FavoriteRoms.RemoveAll(p => string.Equals(p, rom.FilePath, StringComparison.OrdinalIgnoreCase));
            }
        }
        SaveCache();
        LibraryChanged?.Invoke();
    }

    public string GetExpectedCoverCachePath(WindosRomRecord rom)
    {
        string key = !string.IsNullOrWhiteSpace(rom.Crc32Hex) && rom.Crc32 != 0
            ? $"{rom.PlatformShortName}_{rom.Crc32Hex}"
            : StormWindosPaths.SanitizeFileKey($"{rom.PlatformShortName}_{rom.GetDisplayTitle()}");
        return Path.Combine(StormWindosPaths.CoversDirectory, $"{key}.png");
    }

    public int ClearCoverCache()
    {
        int removed = 0;
        try
        {
            if (Directory.Exists(StormWindosPaths.CoversDirectory))
            {
                foreach (var f in Directory.EnumerateFiles(StormWindosPaths.CoversDirectory, "*.png"))
                {
                    try { File.Delete(f); removed++; } catch { }
                }
            }
            lock (_syncLock)
            {
                foreach (var r in _roms) r.CoverLocalPath = string.Empty;
            }
            SaveCache();
            LibraryChanged?.Invoke();
        }
        catch { }
        return removed;
    }

    /// <summary>
    /// Downloads all missing covers in parallel (up to 4 concurrent workers) when enabled by user.
    /// </summary>
    public Task PreloadAllMissingCoversAsync(CancellationToken ct = default)
        => PreloadAllMissingCoversAsync(null, ct);

    public async Task PreloadAllMissingCoversAsync(GbcaAppSettings? settings, CancellationToken ct = default)
    {
        if (settings != null)
        {
            ConfigureCoverSources(settings.ShowLibretroCovers, settings.ShowRaCovers, settings.RetroAchievementsUsername, settings.RetroAchievementsToken);
        }
        if (!_showLibretroCovers && !_showRaCovers) return;

        List<WindosRomRecord> pending;
        lock (_syncLock)
        {
            pending = _roms.Where(r => string.IsNullOrWhiteSpace(r.CoverLocalPath) || !File.Exists(r.CoverLocalPath)).ToList();
        }
        if (pending.Count == 0) return;

        using var sem = new SemaphoreSlim(4, 4);
        var tasks = pending.Select(async rom =>
        {
            await sem.WaitAsync(ct).ConfigureAwait(false);
            try
            {
                await EnsureCoverArtAsync(rom, settings, ct).ConfigureAwait(false);
            }
            catch
            {
            }
            finally
            {
                sem.Release();
            }
        });
        await Task.WhenAll(tasks).ConfigureAwait(false);
    }

    /// <summary>
    /// Downloads and locally caches official boxart using bundled 9,132-title Libretro index
    /// (raw.githubusercontent.com primary + cdn.jsdelivr.net mirror fallback) and/or RetroAchievements.
    /// Strictly performs zero downloads when both ShowLibretroCovers and ShowRaCovers are false.
    /// </summary>
    public Task<string?> EnsureCoverArtAsync(WindosRomRecord rom, CancellationToken ct = default)
        => EnsureCoverArtAsync(rom, null, ct);

    public async Task<string?> EnsureCoverArtAsync(WindosRomRecord rom, GbcaAppSettings? settings, CancellationToken ct = default)
    {
        bool useLibretro = settings?.ShowLibretroCovers ?? _showLibretroCovers;
        bool useRa = settings?.ShowRaCovers ?? _showRaCovers;
        string raUser = settings?.RetroAchievementsUsername ?? _raUsername;
        string raToken = settings?.RetroAchievementsToken ?? _raToken;

        string localPath = GetExpectedCoverCachePath(rom);
        if (File.Exists(localPath) && new FileInfo(localPath).Length > 512)
        {
            rom.CoverLocalPath = localPath;
            return localPath;
        }

        if (!useLibretro && !useRa)
        {
            return null;
        }

        Directory.CreateDirectory(StormWindosPaths.CoversDirectory);

        if (useLibretro)
        {
            var systemsToTry = rom.Platform switch
            {
                WindosPlatform.Msx => new[] { "msx", "msx2" },
                WindosPlatform.Msx2 or WindosPlatform.Msx2Plus or WindosPlatform.MsxTurboR => new[] { "msx2", "msx" },
                WindosPlatform.SpectraVideoSv318 => new[] { "svi", "msx", "msx2" },
                _ => new[] { "dos" },
            };

            string rawName = Path.GetFileNameWithoutExtension(rom.FileName);
            string baseClean = s_parensTagRegex.Replace(rawName, string.Empty).Replace('_', ' ').Trim();
            var preferredRegions = ExtractRegionsFromRom(rom);
            var titleCandidates = new List<string>();
            if (!string.IsNullOrWhiteSpace(baseClean)) titleCandidates.Add(baseClean);
            if (!string.IsNullOrWhiteSpace(rawName)) titleCandidates.Add(rawName);
            if (!string.IsNullOrWhiteSpace(rom.Title) && rom.Title.Length >= 3) titleCandidates.Add(rom.Title);
            AppendJapanRomajiAliases(titleCandidates, preferredRegions);

            foreach (string sysKey in systemsToTry)
            {
                var regionalIndex = await GetOrLoadRegionalIndexAsync(sysKey, ct).ConfigureAwait(false);
                var matchedEntry = FindBestIndexEntry(regionalIndex, titleCandidates, preferredRegions);
                if (matchedEntry != null)
                {
                    foreach (string url in BuildLibretroImageUrls(sysKey, matchedEntry.FileName, "Named_Boxarts"))
                    {
                        if (await TryDownloadCoverAsync(url, localPath, ct).ConfigureAwait(false))
                        {
                            rom.CoverLocalPath = localPath;
                            SaveCache();
                            CoverArtUpdated?.Invoke(rom);
                            return localPath;
                        }
                    }
                    foreach (string url in BuildLibretroImageUrls(sysKey, matchedEntry.FileName, "Named_Titles"))
                    {
                        if (await TryDownloadCoverAsync(url, localPath, ct).ConfigureAwait(false))
                        {
                            rom.CoverLocalPath = localPath;
                            SaveCache();
                            CoverArtUpdated?.Invoke(rom);
                            return localPath;
                        }
                    }
                }
            }

            // Direct fallback probing prioritized by ROM's region
            string primarySys = systemsToTry[0];
            var candidates = new List<string>();
            if (!string.IsNullOrWhiteSpace(rawName)) candidates.Add(rawName);
            if (!string.IsNullOrWhiteSpace(baseClean))
            {
                AppendRegionalProbeCandidates(
                    candidates,
                    baseClean,
                    GetJapanRomajiAliases(titleCandidates, preferredRegions),
                    preferredRegions,
                    includeAustraliaFallback: true);
            }

            foreach (string nameCandidate in candidates.Distinct(StringComparer.OrdinalIgnoreCase))
            {
                if (ct.IsCancellationRequested) break;
                string sanitized = SanitizeLibretroFileName(nameCandidate) + ".png";
                foreach (string url in BuildLibretroImageUrls(primarySys, sanitized))
                {
                    if (await TryDownloadCoverAsync(url, localPath, ct).ConfigureAwait(false))
                    {
                        rom.CoverLocalPath = localPath;
                        SaveCache();
                        CoverArtUpdated?.Invoke(rom);
                        return localPath;
                    }
                }
            }
        }

        if (useRa && await TryFetchRaCoverAsync(rom, localPath, raUser, raToken, ct).ConfigureAwait(false))
        {
            rom.CoverLocalPath = localPath;
            SaveCache();
            CoverArtUpdated?.Invoke(rom);
            return localPath;
        }

        if (useLibretro)
        {
            string? sgwCoverUrl = SgwCatalogService.TryFindCachedCoverUrlForRom(rom);
            if (!string.IsNullOrWhiteSpace(sgwCoverUrl) &&
                await SgwCatalogService.TryDownloadSgwCoverAsync(sgwCoverUrl, localPath, ct).ConfigureAwait(false))
            {
                rom.CoverLocalPath = localPath;
                SaveCache();
                CoverArtUpdated?.Invoke(rom);
                return localPath;
            }
        }

        return null;
    }

    private async Task<bool> TryFetchRaCoverAsync(WindosRomRecord rom, string localPath, string raUser, string raToken, CancellationToken ct)
    {
        try
        {
            if (string.IsNullOrWhiteSpace(rom.RaHash))
            {
                rom.RaHash = ComputeRaHashSafe(rom);
            }

            string raUa = RetroAchievementsService.BuildUserAgent();
            if (rom.RaGameId <= 0 && !string.IsNullOrWhiteSpace(rom.RaHash))
            {
                using var idReq = new HttpRequestMessage(HttpMethod.Post, "https://retroachievements.org/dorequest.php");
                idReq.Headers.UserAgent.Clear();
                idReq.Headers.UserAgent.ParseAdd(raUa);
                idReq.Content = new FormUrlEncodedContent(new Dictionary<string, string>
                {
                    ["r"] = "gameid",
                    ["m"] = rom.RaHash,
                });
                using var idResp = await _httpClient.SendAsync(idReq, ct).ConfigureAwait(false);
                if (idResp.IsSuccessStatusCode)
                {
                    string idJson = await idResp.Content.ReadAsStringAsync(ct).ConfigureAwait(false);
                    using var idDoc = JsonDocument.Parse(idJson);
                    if (idDoc.RootElement.TryGetProperty("GameID", out var gidEl) && gidEl.TryGetInt32(out int gid) && gid > 0)
                    {
                        rom.RaGameId = gid;
                    }
                }
            }

            if (rom.RaGameId <= 0 || string.IsNullOrWhiteSpace(raUser) || string.IsNullOrWhiteSpace(raToken))
            {
                return false;
            }

            using var pReq = new HttpRequestMessage(HttpMethod.Post, "https://retroachievements.org/dorequest.php");
            pReq.Headers.UserAgent.Clear();
            pReq.Headers.UserAgent.ParseAdd(raUa);
            pReq.Content = new FormUrlEncodedContent(new Dictionary<string, string>
            {
                ["r"] = "patch",
                ["u"] = raUser,
                ["t"] = raToken,
                ["g"] = rom.RaGameId.ToString(CultureInfo.InvariantCulture),
            });
            using var pResp = await _httpClient.SendAsync(pReq, ct).ConfigureAwait(false);
            if (!pResp.IsSuccessStatusCode) return false;
            string pJson = await pResp.Content.ReadAsStringAsync(ct).ConfigureAwait(false);
            using var pDoc = JsonDocument.Parse(pJson);
            if (pDoc.RootElement.TryGetProperty("Success", out var okEl) && okEl.ValueKind == JsonValueKind.False) return false;
            if (!pDoc.RootElement.TryGetProperty("PatchData", out var patchData)) return false;

            string boxArt = patchData.TryGetProperty("ImageBoxArt", out var baEl) ? (baEl.GetString() ?? string.Empty) : string.Empty;
            string icon = patchData.TryGetProperty("ImageIcon", out var icEl) ? (icEl.GetString() ?? string.Empty) : string.Empty;

            foreach (string relPath in new[] { boxArt, icon })
            {
                if (string.IsNullOrWhiteSpace(relPath)) continue;
                string fullUrl = relPath.StartsWith("http", StringComparison.OrdinalIgnoreCase)
                    ? relPath
                    : $"https://media.retroachievements.org{relPath}";
                if (await TryDownloadCoverAsync(fullUrl, localPath, ct, raUa).ConfigureAwait(false))
                {
                    return true;
                }
            }
        }
        catch
        {
        }
        return false;
    }

    private static string ComputeRaHashSafe(WindosRomRecord rom)
    {
        if (string.IsNullOrWhiteSpace(rom.FilePath) || !File.Exists(rom.FilePath)) return string.Empty;
        try
        {
            var fi = new FileInfo(rom.FilePath);
            if (fi.Length <= 32L * 1024 * 1024)
            {
                using var fs = File.OpenRead(rom.FilePath);
                return Convert.ToHexStringLower(MD5.HashData(fs));
            }
        }
        catch
        {
        }
        return rom.Md5;
    }

    private static string RepoNameForKey(string sysKey) => sysKey switch
    {
        "msx" => "Microsoft_-_MSX",
        "msx2" => "Microsoft_-_MSX2",
        "svi" => "Spectravideo_-_SVI-318_-_SVI-328",
        _ => "DOS",
    };

    private static string[] BuildLibretroImageUrls(string sysKey, string fileName, string folder = "Named_Boxarts")
    {
        string repo = RepoNameForKey(sysKey);
        string branch = sysKey == "svi" ? "main" : "master";
        string sanitized = SanitizeLibretroFileName(fileName);
        string encoded = Uri.EscapeDataString(sanitized);
        string thumbnailsRepo = repo.Replace("_", "%20", StringComparison.Ordinal);
        return
        [
            $"https://raw.githubusercontent.com/libretro-thumbnails/{repo}/{branch}/{folder}/{encoded}",
            $"https://thumbnails.libretro.com/{thumbnailsRepo}/{folder}/{encoded}",
            $"https://cdn.jsdelivr.net/gh/libretro-thumbnails/{repo}@{branch}/{folder}/{encoded}",
            $"https://fastly.jsdelivr.net/gh/libretro-thumbnails/{repo}@{branch}/{folder}/{encoded}"
        ];
    }

    private async Task<bool> TryDownloadCoverAsync(string url, string localPath, CancellationToken ct, string? userAgentOverride = null)
    {
        try
        {
            using var req = new HttpRequestMessage(HttpMethod.Get, url);
            if (!string.IsNullOrWhiteSpace(userAgentOverride))
            {
                req.Headers.UserAgent.Clear();
                req.Headers.UserAgent.ParseAdd(userAgentOverride);
            }
            using var resp = await _httpClient.SendAsync(req, HttpCompletionOption.ResponseHeadersRead, ct).ConfigureAwait(false);
            if (!resp.IsSuccessStatusCode) return false;
            byte[] bytes = await resp.Content.ReadAsByteArrayAsync(ct).ConfigureAwait(false);
            if (!IsValidImageBytes(bytes)) return false;
            await File.WriteAllBytesAsync(localPath, bytes, ct).ConfigureAwait(false);
            return true;
        }
        catch
        {
            return false;
        }
    }

    private static bool IsValidImageBytes(byte[] bytes)
    {
        if (bytes.Length < 256) return false;
        bool isPng = bytes[0] == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47;
        bool isJpg = bytes[0] == 0xFF && bytes[1] == 0xD8 && bytes[2] == 0xFF;
        bool isWebp = bytes[0] == 0x52 && bytes[1] == 0x49 && bytes[2] == 0x46 && bytes[3] == 0x46;
        return isPng || isJpg || isWebp;
    }

    public async Task<IReadOnlyList<string>> ResolveRegionalLibretroBoxartUrlsAsync(
        WindosPlatform platform,
        IEnumerable<string> titleCandidates,
        IEnumerable<string> preferredRegions,
        CancellationToken ct = default)
    {
        var systemsToTry = platform switch
        {
            WindosPlatform.Msx => new[] { "msx", "msx2" },
            WindosPlatform.Msx2 or WindosPlatform.Msx2Plus or WindosPlatform.MsxTurboR => new[] { "msx2", "msx" },
            WindosPlatform.SpectraVideoSv318 => new[] { "svi", "msx", "msx2" },
            _ => new[] { "dos" },
        };

        var normPreferred = NormalizeRegionList(preferredRegions);
        var cleanCandidates = titleCandidates
            .Where(t => !string.IsNullOrWhiteSpace(t))
            .Select(t => t.Trim())
            .Distinct(StringComparer.OrdinalIgnoreCase)
            .ToList();
        if (cleanCandidates.Count == 0) return [];
        AppendJapanRomajiAliases(cleanCandidates, normPreferred);

        var urls = new List<string>();
        foreach (string sysKey in systemsToTry)
        {
            var idx = await GetOrLoadRegionalIndexAsync(sysKey, ct).ConfigureAwait(false);
            var matched = FindBestIndexEntry(idx, cleanCandidates, normPreferred);
            if (matched != null)
            {
                urls.AddRange(BuildLibretroImageUrls(sysKey, matched.FileName, "Named_Boxarts"));
                urls.AddRange(BuildLibretroImageUrls(sysKey, matched.FileName, "Named_Titles"));
                break;
            }
        }

        if (urls.Count == 0)
        {
            string primarySys = systemsToTry[0];
            string baseClean = s_parensTagRegex.Replace(cleanCandidates[0], string.Empty).Replace('_', ' ').Trim();
            if (!string.IsNullOrWhiteSpace(baseClean))
            {
                var probes = new List<string>();
                AppendRegionalProbeCandidates(
                    probes,
                    baseClean,
                    GetJapanRomajiAliases(cleanCandidates, normPreferred),
                    normPreferred,
                    includeAustraliaFallback: false);
                foreach (string probe in probes.Distinct(StringComparer.OrdinalIgnoreCase))
                {
                    string sanitized = SanitizeLibretroFileName(probe) + ".png";
                    urls.AddRange(BuildLibretroImageUrls(primarySys, sanitized, "Named_Boxarts"));
                }
            }
        }

        return urls.Distinct(StringComparer.OrdinalIgnoreCase).ToList();
    }

    private static List<string> GetJapanRomajiAliases(IEnumerable<string> candidates, IReadOnlyList<string> preferredRegions)
    {
        var aliases = new List<string>();
        if (!preferredRegions.Contains("JP", StringComparer.OrdinalIgnoreCase)) return aliases;

        foreach (string cand in candidates)
        {
            string norm = NormalizeTitle(cand);
            if (string.IsNullOrEmpty(norm)) continue;
            if (s_japanRomajiAliases.TryGetValue(norm, out string[]? mapped))
            {
                foreach (string alias in mapped)
                {
                    if (!aliases.Contains(alias, StringComparer.OrdinalIgnoreCase))
                    {
                        aliases.Add(alias);
                    }
                }
            }
        }
        return aliases;
    }

    private static void AppendJapanRomajiAliases(List<string> candidates, IReadOnlyList<string> preferredRegions)
    {
        foreach (string alias in GetJapanRomajiAliases(candidates, preferredRegions))
        {
            if (!candidates.Contains(alias, StringComparer.OrdinalIgnoreCase))
            {
                candidates.Add(alias);
            }
        }
    }

    private static void AppendRegionalProbeCandidates(
        List<string> target,
        string baseClean,
        IEnumerable<string> jpAliases,
        IReadOnlyList<string> preferredRegions,
        bool includeAustraliaFallback)
    {
        var jpAliasList = jpAliases as IReadOnlyList<string> ?? jpAliases.ToList();
        foreach (string reg in preferredRegions)
        {
            switch (reg)
            {
                case "US":
                    target.Add($"{baseClean} (USA)");
                    target.Add($"{baseClean} (USA, Europe)");
                    break;
                case "EU":
                    target.Add($"{baseClean} (Europe)");
                    target.Add($"{baseClean} (USA, Europe)");
                    break;
                case "JP":
                    foreach (string jpAlias in jpAliasList)
                    {
                        target.Add($"{jpAlias} (Japan)");
                    }
                    target.Add($"{baseClean} (Japan)");
                    break;
                case "AU":
                    target.Add($"{baseClean} (Australia)");
                    break;
                case "WW":
                    target.Add($"{baseClean} (World)");
                    break;
            }
        }
        target.Add($"{baseClean} (USA, Europe)");
        target.Add($"{baseClean} (USA)");
        target.Add($"{baseClean} (Europe)");
        target.Add($"{baseClean} (World)");
        target.Add($"{baseClean} (Japan)");
        if (includeAustraliaFallback)
        {
            target.Add($"{baseClean} (Australia)");
        }
    }

    public bool VerifyRomPayload(string filePath, string virtualFileName)
    {
        try
        {
            if (string.IsNullOrWhiteSpace(filePath) || !File.Exists(filePath)) return false;
            var fi = new FileInfo(filePath);
            if (fi.Length < 16 || fi.Length > 4L * 1024 * 1024 * 1024) return false;
            if (NativeCoreBindings.IsAvailable)
            {
                int p = NativeCoreBindings.storm_windos_detect_platform_file(filePath);
                if (p != (int)WindosPlatform.None) return true;
            }
            return DetectPlatformByExtensionAndName(string.IsNullOrWhiteSpace(virtualFileName) ? filePath : virtualFileName) != WindosPlatform.None;
        }
        catch
        {
            return false;
        }
    }

    private async Task<LibretroSystemIndex> GetOrLoadRegionalIndexAsync(string sysKey, CancellationToken ct)
    {
        await _indexLock.WaitAsync(ct).ConfigureAwait(false);
        try
        {
            if (_regionalIndexCache.TryGetValue(sysKey, out var regCached)) return regCached;

            List<string>? lines = _indexCache.TryGetValue(sysKey, out var cached) ? cached : null;
            if (lines == null)
            {
                string[] bundledCandidates =
                [
                    Path.Combine(AppContext.BaseDirectory, "assets", "boxart_index", $"{sysKey}.txt"),
                    Path.Combine(AppContext.BaseDirectory, "boxart_index", $"{sysKey}.txt"),
                    Path.Combine(StormWindosPaths.CacheDirectory, $"gh_idx_{sysKey}_v2.txt"),
                ];

                foreach (string path in bundledCandidates)
                {
                    if (File.Exists(path) && new FileInfo(path).Length > 1024)
                    {
                        var readLines = (await File.ReadAllLinesAsync(path, ct).ConfigureAwait(false))
                            .Where(l => l.EndsWith(".png", StringComparison.OrdinalIgnoreCase))
                            .ToList();
                        if (readLines.Count > 50)
                        {
                            lines = readLines;
                            _indexCache[sysKey] = lines;
                            break;
                        }
                    }
                }
            }

            if (lines == null)
            {
                string repo = RepoNameForKey(sysKey);
                string rootTreeUrl = $"https://api.github.com/repos/libretro-thumbnails/{repo}/git/trees/master";
                try
                {
                    string rootJson = await _httpClient.GetStringAsync(rootTreeUrl, ct).ConfigureAwait(false);
                    using var rootDoc = JsonDocument.Parse(rootJson);
                    string? subSha = null;
                    if (rootDoc.RootElement.TryGetProperty("tree", out var rootTree))
                    {
                        foreach (var item in rootTree.EnumerateArray())
                        {
                            if (item.TryGetProperty("path", out var pEl) && pEl.GetString() == "Named_Boxarts" &&
                                item.TryGetProperty("sha", out var sEl))
                            {
                                subSha = sEl.GetString();
                                break;
                            }
                        }
                    }
                    if (!string.IsNullOrWhiteSpace(subSha))
                    {
                        string subUrl = $"https://api.github.com/repos/libretro-thumbnails/{repo}/git/trees/{subSha}";
                        string json = await _httpClient.GetStringAsync(subUrl, ct).ConfigureAwait(false);
                        using var doc = JsonDocument.Parse(json);
                        var names = new List<string>(4096);
                        if (doc.RootElement.TryGetProperty("tree", out var tree))
                        {
                            foreach (var item in tree.EnumerateArray())
                            {
                                if (item.TryGetProperty("path", out var pEl))
                                {
                                    string p = pEl.GetString() ?? "";
                                    if (p.EndsWith(".png", StringComparison.OrdinalIgnoreCase))
                                    {
                                        names.Add(p);
                                    }
                                }
                            }
                        }
                        if (names.Count > 50)
                        {
                            Directory.CreateDirectory(StormWindosPaths.CacheDirectory);
                            string cacheFile = Path.Combine(StormWindosPaths.CacheDirectory, $"gh_idx_{sysKey}_v2.txt");
                            await File.WriteAllLinesAsync(cacheFile, names, ct).ConfigureAwait(false);
                            lines = names;
                            _indexCache[sysKey] = lines;
                        }
                    }
                }
                catch
                {
                }
            }

            var built = BuildRegionalIndex(lines ?? []);
            _regionalIndexCache[sysKey] = built;
            return built;
        }
        finally
        {
            _indexLock.Release();
        }
    }

    private static LibretroSystemIndex BuildRegionalIndex(List<string> lines)
    {
        var idx = new LibretroSystemIndex();
        foreach (string line in lines)
        {
            string fileName = line.Trim();
            if (fileName.Length == 0 || !fileName.EndsWith(".png", StringComparison.OrdinalIgnoreCase)) continue;

            string stem = Path.GetFileNameWithoutExtension(fileName);
            string stemBase = s_parensTagRegex.Replace(stem, string.Empty).Trim();
            string norm = NormalizeTitle(stemBase);
            if (string.IsNullOrEmpty(norm)) continue;

            string[] tokens = norm.Split(' ', StringSplitOptions.RemoveEmptyEntries);
            if (tokens.Length == 0) continue;

            var regionTags = ExtractRegionTagsFromLibretroStem(stem);
            int baseScore = ComputeBaseRegionScore(stem);
            var entry = new LibretroIndexEntry(fileName, norm, tokens, regionTags, baseScore);
            idx.Entries.Add(entry);
            if (!idx.ByNormalizedTitle.TryGetValue(norm, out var list))
            {
                list = [];
                idx.ByNormalizedTitle[norm] = list;
            }
            list.Add(entry);
        }
        return idx;
    }

    private static List<string> ExtractRegionTagsFromLibretroStem(string stem)
    {
        var tags = new List<string>();
        if (stem.Contains("USA", StringComparison.OrdinalIgnoreCase)) tags.Add("US");
        if (stem.Contains("Europe", StringComparison.OrdinalIgnoreCase)) tags.Add("EU");
        if (stem.Contains("Japan", StringComparison.OrdinalIgnoreCase)) tags.Add("JP");
        if (stem.Contains("Australia", StringComparison.OrdinalIgnoreCase)) tags.Add("AU");
        if (stem.Contains("World", StringComparison.OrdinalIgnoreCase)) tags.Add("WW");
        if (stem.Contains("Russia", StringComparison.OrdinalIgnoreCase)) tags.Add("RU");
        return tags;
    }

    private static int ComputeBaseRegionScore(string stem)
    {
        if (stem.Contains("(USA, Europe", StringComparison.OrdinalIgnoreCase)) return 50;
        if (stem.Contains("(USA", StringComparison.OrdinalIgnoreCase)) return 40;
        if (stem.Contains("(World", StringComparison.OrdinalIgnoreCase)) return 30;
        if (stem.Contains("(Europe", StringComparison.OrdinalIgnoreCase)) return 20;
        if (stem.Contains("(Japan", StringComparison.OrdinalIgnoreCase)) return 10;
        if (stem.Contains("(Australia", StringComparison.OrdinalIgnoreCase)) return 5;
        return 0;
    }

    private static int ComputeRegionMatchRank(IReadOnlyList<string> entryRegions, IReadOnlyList<string> preferredRegions)
    {
        if (preferredRegions.Count == 0) return 0;
        string primary = preferredRegions[0];
        bool hasPrimary = entryRegions.Contains(primary, StringComparer.OrdinalIgnoreCase);
        if (hasPrimary)
        {
            return entryRegions.Count == 1 ? 100 : 90;
        }
        for (int i = 1; i < preferredRegions.Count; i++)
        {
            if (entryRegions.Contains(preferredRegions[i], StringComparer.OrdinalIgnoreCase))
            {
                return 75 - i;
            }
        }
        if (entryRegions.Contains("WW", StringComparer.OrdinalIgnoreCase)) return 40;
        if (entryRegions.Count == 0) return 20;
        return 0;
    }

    private static List<string> NormalizeRegionList(IEnumerable<string> rawRegions)
    {
        var result = new List<string>();
        foreach (string item in rawRegions)
        {
            if (string.IsNullOrWhiteSpace(item)) continue;
            foreach (string part in item.Split([',', '/', '|'], StringSplitOptions.RemoveEmptyEntries | StringSplitOptions.TrimEntries))
            {
                string norm = NormalizeRegionTag(part);
                if (!string.IsNullOrEmpty(norm) && norm != "RU" && !result.Contains(norm, StringComparer.OrdinalIgnoreCase))
                {
                    result.Add(norm);
                }
            }
        }
        return result;
    }

    private static List<string> ExtractRegionsFromRom(WindosRomRecord rom)
    {
        var regs = new List<string>();
        void AddReg(string r)
        {
            if (!string.IsNullOrEmpty(r) && r != "RU" && !regs.Contains(r, StringComparer.OrdinalIgnoreCase))
            {
                regs.Add(r);
            }
        }

        string upper = (rom.FileName ?? string.Empty).ToUpperInvariant();
        if (upper.Contains("[US]") || upper.Contains("(USA") || upper.Contains("(U)") || upper.Contains("[U]")) AddReg("US");
        if (upper.Contains("[EU]") || upper.Contains("(EUROPE") || upper.Contains("(EUR") || upper.Contains("(E)") || upper.Contains("[E]")) AddReg("EU");
        if (upper.Contains("[JP]") || upper.Contains("(JAPAN") || upper.Contains("(JPN") || upper.Contains("(J)") || upper.Contains("[J]")) AddReg("JP");
        if (upper.Contains("[AU]") || upper.Contains("(AUSTRALIA")) AddReg("AU");
        if (upper.Contains("[WW]") || upper.Contains("(WORLD")) AddReg("WW");

        string romReg = NormalizeRegionTag(rom.Region);
        if (!string.IsNullOrEmpty(romReg) && romReg != "WW" && romReg != "RU") AddReg(romReg);

        string code = (rom.GameCode ?? string.Empty).Trim().ToUpperInvariant();
        if (code.Length == 4)
        {
            switch (code[3])
            {
                case 'E': AddReg("US"); break;
                case 'P':
                case 'D':
                case 'F':
                case 'I':
                case 'S': AddReg("EU"); break;
                case 'J': AddReg("JP"); break;
                case 'U': AddReg("AU"); break;
            }
        }

        if (regs.Count == 0 && !string.IsNullOrEmpty(romReg)) AddReg(romReg);
        return regs;
    }

    private static string NormalizeRegionTag(string? raw)
    {
        if (string.IsNullOrWhiteSpace(raw)) return string.Empty;
        string u = raw.Trim().ToUpperInvariant();
        if (u is "USA" or "US" or "U") return "US";
        if (u is "EUROPE" or "EU" or "EUR" or "E") return "EU";
        if (u is "JAPAN" or "JP" or "JPN" or "J") return "JP";
        if (u is "AUSTRALIA" or "AU" or "AUS") return "AU";
        if (u is "WORLD" or "WW" or "W") return "WW";
        if (u is "RUSSIA" or "RU" or "RUS" or "R") return "RU";
        return u;
    }

    private static LibretroIndexEntry? FindBestIndexEntry(
        LibretroSystemIndex index,
        IEnumerable<string> candidates,
        IReadOnlyList<string> preferredRegions)
    {
        if (index.Entries.Count == 0) return null;

        // Pass 1: Multi-entry exact normalized title lookup, ranked strictly by regionMatchRank FIRST!
        var exactMatches = new List<LibretroIndexEntry>();
        foreach (string cand in candidates)
        {
            string targetNorm = NormalizeTitle(cand);
            if (string.IsNullOrEmpty(targetNorm)) continue;
            if (index.ByNormalizedTitle.TryGetValue(targetNorm, out var variants))
            {
                exactMatches.AddRange(variants);
            }
        }
        if (exactMatches.Count > 0)
        {
            return exactMatches
                .OrderByDescending(e => ComputeRegionMatchRank(e.RegionTags, preferredRegions))
                .ThenByDescending(e => e.BaseRegionScore)
                .First();
        }

        // Pass 2: Fuzzy token Jaccard + containment, ranking high-confidence matches by regionMatchRank FIRST
        LibretroIndexEntry? bestMatch = null;
        int bestTier = 0;
        int bestRegRank = -1;
        double bestScore = 0.0;
        int bestBaseReg = -1;

        foreach (string cand in candidates)
        {
            string targetNorm = NormalizeTitle(cand);
            if (string.IsNullOrEmpty(targetNorm)) continue;

            string[] targetTokens = targetNorm.Split(' ', StringSplitOptions.RemoveEmptyEntries);
            if (targetTokens.Length == 0) continue;

            foreach (var entry in index.Entries)
            {
                int intersect = 0;
                foreach (string tt in targetTokens)
                {
                    if (entry.Tokens.Contains(tt)) intersect++;
                }
                if (intersect == 0) continue;

                double union = targetTokens.Length + entry.Tokens.Length - intersect;
                double jaccard = intersect / union;
                double contain = (double)intersect / Math.Min(targetTokens.Length, entry.Tokens.Length);
                double score = jaccard * 0.72 + contain * 0.28;
                if (entry.NormalizedTitle.StartsWith(targetNorm, StringComparison.Ordinal) ||
                    targetNorm.StartsWith(entry.NormalizedTitle, StringComparison.Ordinal))
                {
                    score += 0.08;
                }
                if (score < 0.58) continue;

                int tier = score >= 0.88 ? 3 : (score >= 0.74 ? 2 : 1);
                int regRank = ComputeRegionMatchRank(entry.RegionTags, preferredRegions);

                bool better = tier > bestTier
                    || (tier == bestTier && regRank > bestRegRank)
                    || (tier == bestTier && regRank == bestRegRank && score > bestScore + 0.001)
                    || (tier == bestTier && regRank == bestRegRank && Math.Abs(score - bestScore) <= 0.001 && entry.BaseRegionScore > bestBaseReg);

                if (better)
                {
                    bestTier = tier;
                    bestRegRank = regRank;
                    bestScore = score;
                    bestBaseReg = entry.BaseRegionScore;
                    bestMatch = entry;
                }
            }
        }

        return bestMatch;
    }

    private static string NormalizeTitle(string input)
    {
        if (string.IsNullOrWhiteSpace(input)) return string.Empty;
        string decomposed = input.Normalize(NormalizationForm.FormD);
        var sb = new StringBuilder(decomposed.Length);
        foreach (char c in decomposed)
        {
            if (CharUnicodeInfo.GetUnicodeCategory(c) != UnicodeCategory.NonSpacingMark)
                sb.Append(c);
        }
        string s = s_parensTagRegex.Replace(sb.ToString(), " ").ToLowerInvariant();
        s = s_yearRegex.Replace(s, " ");
        s = s.Replace("&", " and ").Replace("'", "").Replace("_", " ");
        s = Regex.Replace(s, @"\biii\b", "3");
        s = Regex.Replace(s, @"\bii\b", "2");
        s = Regex.Replace(s, @"\biv\b", "4");
        s = Regex.Replace(s, @"\bvi\b", "6");
        s = s_nonAlnumRegex.Replace(s, " ").Trim();
        return s;
    }

    internal static string SanitizeLibretroFileName(string name)
    {
        var sb = new StringBuilder(name.Length);
        foreach (char c in name)
        {
            sb.Append(c is '&' or '*' or '/' or ':' or '`' or '<' or '>' or '?' or '\\' or '|' or '"' ? '_' : c);
        }
        return sb.ToString().Trim();
    }
}
