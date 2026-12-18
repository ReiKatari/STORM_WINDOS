// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

namespace StormWindos.Core.Paths;

/// <summary>
/// Resolves user data directories for STORM WINDOS (%APPDATA%\STORM_WINDOS or portable mode).
/// </summary>
public static class StormWindosPaths
{
    private const string AppFolderName = "STORM_WINDOS";
    private const string PortableMarkerFileName = "portable.txt";

    private static readonly Lazy<string> s_rootDirectory = new(ResolveRootDirectory);

    public static string RootDirectory => s_rootDirectory.Value;
    public static string SettingsFilePath => Path.Combine(RootDirectory, "settings.json");

    public static string RomsDirectory => Path.Combine(RootDirectory, "roms");
    public static string SavesDirectory => Path.Combine(RootDirectory, "saves");
    public static string StatesDirectory => Path.Combine(RootDirectory, "states");
    public static string BiosDirectory => Path.Combine(RootDirectory, "bios");
    public static string MsxSystemDirectory
    {
        get
        {
            string userSys = Path.Combine(BiosDirectory, "msx_system");
            if (Directory.Exists(Path.Combine(userSys, "Machines"))) return userSys;
            string bundled = Path.Combine(AppContext.BaseDirectory, "assets", "msx_system");
            return Directory.Exists(bundled) ? bundled : BiosDirectory;
        }
    }
    public static string Pc86BiosDirectory
    {
        get
        {
            string userSys = Path.Combine(BiosDirectory, "pc86_bios");
            if (File.Exists(Path.Combine(userSys, "BIOS-bochs-latest"))) return userSys;
            string bundled = Path.Combine(AppContext.BaseDirectory, "assets", "pc86_bios");
            return Directory.Exists(bundled) ? bundled : BiosDirectory;
        }
    }
    public static string PatchesDirectory => Path.Combine(RootDirectory, "patches");
    public static string CheatsDirectory => Path.Combine(RootDirectory, "cheats");
    public static string ConfigDirectory => Path.Combine(RootDirectory, "config");
    public static string CacheDirectory => Path.Combine(RootDirectory, "cache");
    public static string CoversDirectory => Path.Combine(CacheDirectory, "covers");
    public static string ScreenshotsDirectory => Path.Combine(RootDirectory, "screenshots");
    public static string LogsDirectory => Path.Combine(RootDirectory, "logs");

    public static string RetroAchievementsQueuePath => Path.Combine(ConfigDirectory, "ra_offline_queue.json");
    public static string LibraryCachePath => Path.Combine(CacheDirectory, "rom_library.json");

    public static void EnsureDirectories()
    {
        try
        {
            Directory.CreateDirectory(RootDirectory);
            Directory.CreateDirectory(RomsDirectory);
            Directory.CreateDirectory(SavesDirectory);
            Directory.CreateDirectory(StatesDirectory);
            Directory.CreateDirectory(BiosDirectory);
            Directory.CreateDirectory(PatchesDirectory);
            Directory.CreateDirectory(CheatsDirectory);
            Directory.CreateDirectory(ConfigDirectory);
            Directory.CreateDirectory(CacheDirectory);
            Directory.CreateDirectory(CoversDirectory);
            Directory.CreateDirectory(ScreenshotsDirectory);
            Directory.CreateDirectory(LogsDirectory);
        }
        catch (Exception ex)
        {
            Console.Error.WriteLine($"[StormWindosPaths] Warning: Failed to create directories: {ex.Message}");
        }
    }

    public static string GetSaveFilePath(string romPathOrKey)
    {
        string safe = SanitizeFileKey(Path.GetFileNameWithoutExtension(romPathOrKey));
        return Path.Combine(SavesDirectory, $"{safe}.sav");
    }

    public static string GetSaveStateFilePath(string romPathOrKey, int slotIndex)
    {
        string safe = SanitizeFileKey(Path.GetFileNameWithoutExtension(romPathOrKey));
        return Path.Combine(StatesDirectory, $"{safe}.st{slotIndex}");
    }

    public static string GetSaveStateThumbnailPath(string romPathOrKey, int slotIndex)
    {
        string safe = SanitizeFileKey(Path.GetFileNameWithoutExtension(romPathOrKey));
        return Path.Combine(StatesDirectory, $"{safe}.st{slotIndex}.png");
    }

    public static string GetCheatsFilePath(string romKey)
    {
        string safe = SanitizeFileKey(romKey);
        return Path.Combine(CheatsDirectory, $"{safe}.json");
    }

    public static string SanitizeFileKey(string raw)
    {
        if (string.IsNullOrWhiteSpace(raw)) return "STORM_ROM";
        char[] invalid = Path.GetInvalidFileNameChars();
        var chars = raw.Trim().ToCharArray();
        for (int i = 0; i < chars.Length; i++)
        {
            if (Array.IndexOf(invalid, chars[i]) >= 0) chars[i] = '_';
        }
        return new string(chars);
    }

    public static IReadOnlyList<string> GetRemovableDrivePaths()
    {
        var drives = new List<string>();
        if (!OperatingSystem.IsWindows()) return drives;
        try
        {
            foreach (var d in DriveInfo.GetDrives())
            {
                if (!d.IsReady) continue;
                if (d.DriveType == DriveType.Removable || d.DriveType == DriveType.CDRom)
                {
                    drives.Add(d.RootDirectory.FullName);
                }
            }
        }
        catch { }
        return drives;
    }

    public static IReadOnlyList<string> DiscoverRomDirectories()
    {
        var discovered = new List<string> { RomsDirectory };
        if (OperatingSystem.IsWindows())
        {
            string userProfile = Environment.GetFolderPath(Environment.SpecialFolder.UserProfile);
            string documents = Environment.GetFolderPath(Environment.SpecialFolder.MyDocuments);
            string downloads = Path.Combine(userProfile, "Downloads");
            var candidates = new List<string>
            {
                Path.Combine(downloads, "DOS"),
                Path.Combine(downloads, "MS-DOS"),
                Path.Combine(downloads, "MSX"),
                Path.Combine(documents, "ROMs", "MS-DOS"),
                Path.Combine(documents, "ROMs", "MSX"),
                @"Q:\PERSONAL COMPUTERS\Microsoft MS-DOS\GAMES",
                @"F:\TRANSLATE GAMES\PERSONAL COMPUTERS\Microsoft MS-DOS",
            };
            try
            {
                foreach (var drive in DriveInfo.GetDrives())
                {
                    if (!drive.IsReady) continue;
                    string root = drive.RootDirectory.FullName;
                    bool isRemovable = drive.DriveType == DriveType.Removable;
                    string[] subDirs =
                    [
                        "GAMES", "ROMS", "ROMs", "DOS", "MS-DOS", "MSX", "MSX2",
                        "Windows 3x", "Windows 9x", "STORM WINDOS\\roms", "STORM_WINDOS\\roms",
                    ];
                    foreach (string sub in subDirs)
                    {
                        candidates.Add(Path.Combine(root, sub));
                    }
                    if (isRemovable)
                    {
                        candidates.Add(root);
                    }
                }
            }
            catch { }
            foreach (string candidate in candidates)
            {
                if (Directory.Exists(candidate) && !discovered.Contains(candidate, StringComparer.OrdinalIgnoreCase))
                {
                    discovered.Add(candidate);
                }
            }
        }
        return discovered;
    }

    private static string ResolveRootDirectory()
    {
        string baseDirectory = AppContext.BaseDirectory;
        string dotPortableMarker = Path.Combine(baseDirectory, ".portable");
        if (File.Exists(dotPortableMarker)) return Path.Combine(baseDirectory, "data");
        string portableMarker = Path.Combine(baseDirectory, PortableMarkerFileName);
        if (File.Exists(portableMarker)) return baseDirectory;

        if (OperatingSystem.IsWindows())
        {
            string appData = Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData);
            return Path.Combine(appData, AppFolderName);
        }
        string home = Environment.GetFolderPath(Environment.SpecialFolder.UserProfile);
        return Path.Combine(home, ".config", AppFolderName);
    }
}
