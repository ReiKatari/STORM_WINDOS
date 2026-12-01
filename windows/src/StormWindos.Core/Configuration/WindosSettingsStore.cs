// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Text.Json;
using System.Text.Json.Serialization;
using System.Text.RegularExpressions;
using StormWindos.Core.Native;
using StormWindos.Core.Paths;

namespace StormWindos.Core.Configuration;

public enum WindosHardwareSkin
{
    None = 0,
    // MS-DOS & Classic x86 PCs (9)
    DosClassicCrt = 1,
    DosIbm5150 = 2,
    DosIbmXt5160 = 3,
    DosIbmAt5170 = 4,
    DosCompaqPortable = 5,
    DosTurbo486Dx = 6,
    DosPentiumMmx = 7,
    DosThinkPadRetro = 8,
    DosAmberTerminal = 9,
    // MSX1 (6)
    MsxSonyHitBit75 = 10,
    MsxPhilipsVg8020 = 11,
    MsxYamahaCx5m = 12,
    MsxCanonV20 = 13,
    MsxToshibaHx10 = 14,
    MsxCasioPv7 = 15,
    // MSX2 (5)
    Msx2PhilipsNms8250 = 16,
    Msx2PhilipsNms8280 = 17,
    Msx2SonyHbF1Xd = 18,
    Msx2PanasonicFsA1F = 19,
    Msx2SanyoPhc23 = 20,
    // MSX2+ (4)
    Msx2PlusSonyHbF1Xdj = 21,
    Msx2PlusPanasonicFsA1Wsx = 22,
    Msx2PlusSanyoWavy70Fd = 23,
    Msx2PlusAuroraEdition = 24,
    // MSX Turbo R (3)
    MsxTurboRFsA1St = 25,
    MsxTurboRFsA1Gt = 26,
    MsxTurboRAurora = 27,
    // Microsoft Windows 3x / 9x & STORM (4)
    Win3xWorkstation = 28,
    Win95DesktopTower = 29,
    Win98SeMultimedia = 30,
    StormAuroraWindos = 31,
}

public enum OverlayBezelStyle
{
    None = 0,
    MinimalFrame = 1,
    ClassicBezel = 2,
    GlassDeck = 3,
    RetroPlastic = 4,
    StormNeonDeck = 5,
    CyberGrid = 6,
    CrtMonitor = 7,
}

public enum OverlayButtonStyle
{
    DosAmber = 0,
    DosPhosphor = 1,
    MsxClassic = 2,
    Msx2Metallic = 3,
    MsxTurboRBlack = 4,
    Win3xClassic = 5,
    Win9xBevel = 6,
    StormNeon = 7,
    MatteDark = 8,
    CrystalGlass = 9,
    Cyberpunk = 10,
}

public enum WindosScaleMode
{
    AspectFit = 0,
    IntegerPixelPerfect = 1,
    StretchFill = 2,
}

public sealed class ScreenRectSettings
{
    public int ScreenPreset { get; set; } = 0; // 0=Inside 3D Skin, 1=Max Aspect Fit, 2=Fullscreen 100%, 3=Integer, 4=Free Custom
    public bool HideSkinInFullscreen { get; set; } = false;
    public bool UseCustom { get; set; } = false;
    public float WidthFraction { get; set; } = 0.85f;
    public float HeightFraction { get; set; } = 0.85f;
    public float CenterX { get; set; } = 0.50f;
    public float CenterY { get; set; } = 0.50f;
    public int RotationDeg { get; set; } = 0; // 0, 90, 180, 270
}

public sealed class SystemOverlayProfile
{
    public OverlayBezelStyle OverlayLayout { get; set; } = OverlayBezelStyle.ClassicBezel;
    public OverlayButtonStyle ButtonStyle { get; set; } = OverlayButtonStyle.StormNeon;
    public StormVideoFilter LcdFilter { get; set; } = StormVideoFilter.CrtScanlines;
    public float Opacity { get; set; } = 0.90f;
    public float Scale { get; set; } = 1.0f;
    public bool ShowControlsDeck { get; set; } = true;
    public bool ShowLR { get; set; } = true;
    public bool ShowQuickKeyboard { get; set; } = false;
    public bool SeparateABButtons { get; set; } = false;
    public int AbSpacingPercent { get; set; } = 100;
    public string RetroArchShaderPath { get; set; } = string.Empty;
    public ScreenRectSettings ScreenRect { get; set; } = new();
}

public sealed class GbcaAppSettings
{
    public string Language { get; set; } = "ru";
    public string ThemeMode { get; set; } = "AuroraDark";
    public string AccentPreset { get; set; } = "StormBlue";
    [JsonIgnore] public string Theme { get => ThemeMode; set => ThemeMode = value; }
    [JsonIgnore] public string AccentName { get => AccentPreset; set => AccentPreset = value; }
    public string TypographyName { get; set; } = "Segoe UI";
    public double WindowWidth { get; set; } = 1280;
    public double WindowHeight { get; set; } = 800;
    public bool WindowMaximized { get; set; } = false;
    public double UiScaleFactor { get; set; } = 1.0;
    public bool UiTactileAudioEnabled { get; set; } = true;
    public bool AutoFetchCovers { get; set; } = true;
    public bool AutoCheckGameUpdates { get; set; } = true;
    public int SolarLuxLevel { get; set; } = 5;
    public string DolphinIp { get; set; } = "127.0.0.1";
    public int DolphinDataPort { get; set; } = 54970;
    public int DolphinClockPort { get; set; } = 49420;
    public bool MinimizeToTray { get; set; } = true;
    public bool AutoCheckUpdates { get; set; } = true;
    public string DefaultUpdateSource { get; set; } = "storm"; // "storm" | "github"
    public string SkippedUpdateVersion { get; set; } = string.Empty;
    public DateTime? LastUpdateCheckUtc { get; set; }
    public bool PauseWhenUnfocused { get; set; } = true;
    public bool AutoSaveOnExit { get; set; } = true;
    public int AutoSaveIntervalSeconds { get; set; } = 0; // 0 = Off, 60 / 180 / 300
    public bool ShowFpsCounter { get; set; } = true;
    public bool ShowRomInspector { get; set; } = true;
    public bool ShowLibretroCovers { get; set; } = true;
    public bool ShowRaCovers { get; set; } = false;
    public bool ShowPlatformBadge { get; set; } = true;
    public bool ShowRegionBadge { get; set; } = true;
    public bool ShowHardwareBadges { get; set; } = true;
    public bool ShowRaBadge { get; set; } = true;
    public int UiBadgeDefaultsVersion { get; set; } = 1;

    // Hardware Optimization Profile & STORM-Compiler
    public StormOptimizationProfile OptimizationProfile { get; set; } = StormOptimizationProfile.Balanced;
    public bool EnableStormCompiler { get; set; } = true;
    public StormCompilerMode CompilerMode { get; set; } = StormCompilerMode.Turbo;
    public bool ShowCompilerTelemetry { get; set; } = false;
    public bool Show3DBootSplash { get; set; } = false;

    // Network & Room
    public string MultiplayerRoomName { get; set; } = "STORM WINDOS Room";
    public int MultiplayerPort { get; set; } = 54320;
    public string MultiplayerLastHostIp { get; set; } = "192.168.1.2";

    // Emulation Cores & Hardware
    public StormCoreBackend PreferredCoreDos { get; set; } = StormCoreBackend.DosboxPure;
    public StormCoreBackend PreferredCoreMsx { get; set; } = StormCoreBackend.BlueMsx;
    public int RunAheadFrames { get; set; } = 0;
    public bool RewindEnabled { get; set; } = true;
    public int RewindBufferMb { get; set; } = 32;
    public int RewindInterval { get; set; } = 1;
    public float FastForwardMultiplier { get; set; } = 3.0f;

    // Windows 3x/9x OS Disk Images & MSX BIOS Directory
    public string Win3xOsDiskPath { get; set; } = string.Empty;
    public string Win9xOsDiskPath { get; set; } = string.Empty;
    public string CustomBiosDirectory { get; set; } = string.Empty;

    // Video & Color
    public StormColorCorrectionMode ColorCorrectionMode { get; set; } = StormColorCorrectionMode.ModernBalanced;
    public int DmgPaletteIndex { get; set; } = 0;
    public uint[] CustomDmgPalette { get; set; } = [0x9BBC0F, 0x8BAC0F, 0x306230, 0x0F380F];
    public int LcdGhosting { get; set; } = 0;
    public StormVideoFilter VideoFilter { get; set; } = StormVideoFilter.CrtScanlines;
    public int FsrSharpness { get; set; } = 65;
    public int FsrQualityMode { get; set; } = 0; // 0=Ultra Quality 3.0x, 1=Quality 2.5x, 2=Balanced 2.0x, 3=Performance 1.5x
    public bool FrameGeneration { get; set; } = false;
    public int Depth3dMode { get; set; } = 0; // 0=Off, 1=Parallax, 2=Anaglyph, 3=SBS XR/VR
    public int Depth3dStrength { get; set; } = 50; // 25, 50, 75, 100
    public WindosScaleMode ScaleMode { get; set; } = WindosScaleMode.AspectFit;
    public int ResolutionScale { get; set; } = 1; // 1..4x
    public StormUpscaleMode UpscaleMode { get; set; } = StormUpscaleMode.None;
    public int CpuOverclockPct { get; set; } = 100; // 50..400%
    public int FrameSkip { get; set; } = 0; // 0..4

    // Audio & Mixer
    public StormAudioHighpassMode AudioHighpassMode { get; set; } = StormAudioHighpassMode.Accurate;
    public StormAudioInterpMode AudioInterpMode { get; set; } = StormAudioInterpMode.Hermite;
    public float MasterVolume { get; set; } = 1.0f;
    public float[] ChannelVolumes { get; set; } = [1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f];
    public bool DynamicRateControl { get; set; } = true;
    public float DrcMaxSkew { get; set; } = 0.005f;
    public bool AudioMuted { get; set; } = false;

    // Independent Per-System 3D Skins (31 custom PC/CRT/MSX/Windows skins)
    public WindosHardwareSkin DosConsoleSkin { get; set; } = WindosHardwareSkin.DosClassicCrt;
    public WindosHardwareSkin MsxConsoleSkin { get; set; } = WindosHardwareSkin.MsxSonyHitBit75;
    public WindosHardwareSkin Msx2ConsoleSkin { get; set; } = WindosHardwareSkin.Msx2PhilipsNms8250;
    public WindosHardwareSkin Msx2PlusConsoleSkin { get; set; } = WindosHardwareSkin.Msx2PlusSonyHbF1Xdj;
    public WindosHardwareSkin MsxTurboRConsoleSkin { get; set; } = WindosHardwareSkin.MsxTurboRFsA1Gt;
    public WindosHardwareSkin Win3xConsoleSkin { get; set; } = WindosHardwareSkin.Win3xWorkstation;
    public WindosHardwareSkin Win9xConsoleSkin { get; set; } = WindosHardwareSkin.Win98SeMultimedia;
    public bool SkinNightDimming { get; set; } = false;

    // Independent Per-System Overlay Profiles
    public SystemOverlayProfile DosOverlayProfile { get; set; } = new()
    {
        OverlayLayout = OverlayBezelStyle.CrtMonitor,
        ButtonStyle = OverlayButtonStyle.DosAmber,
        LcdFilter = StormVideoFilter.CrtScanlines,
        Opacity = 0.90f,
        Scale = 1.0f,
        ShowControlsDeck = true,
        ShowLR = true,
    };

    public SystemOverlayProfile MsxOverlayProfile { get; set; } = new()
    {
        OverlayLayout = OverlayBezelStyle.ClassicBezel,
        ButtonStyle = OverlayButtonStyle.MsxClassic,
        LcdFilter = StormVideoFilter.SharpBilinear,
        Opacity = 0.90f,
        Scale = 1.0f,
        ShowControlsDeck = true,
        ShowLR = false,
    };

    public SystemOverlayProfile Msx2OverlayProfile { get; set; } = new()
    {
        OverlayLayout = OverlayBezelStyle.GlassDeck,
        ButtonStyle = OverlayButtonStyle.Msx2Metallic,
        LcdFilter = StormVideoFilter.SharpBilinear,
        Opacity = 0.90f,
        Scale = 1.0f,
        ShowControlsDeck = true,
        ShowLR = true,
    };

    public SystemOverlayProfile Msx2PlusOverlayProfile { get; set; } = new()
    {
        OverlayLayout = OverlayBezelStyle.StormNeonDeck,
        ButtonStyle = OverlayButtonStyle.Msx2Metallic,
        LcdFilter = StormVideoFilter.SharpBilinear,
        Opacity = 0.90f,
        Scale = 1.0f,
        ShowControlsDeck = true,
        ShowLR = true,
    };

    public SystemOverlayProfile MsxTurboROverlayProfile { get; set; } = new()
    {
        OverlayLayout = OverlayBezelStyle.CyberGrid,
        ButtonStyle = OverlayButtonStyle.MsxTurboRBlack,
        LcdFilter = StormVideoFilter.SharpBilinear,
        Opacity = 0.92f,
        Scale = 1.0f,
        ShowControlsDeck = true,
        ShowLR = true,
    };

    public SystemOverlayProfile Win3xOverlayProfile { get; set; } = new()
    {
        OverlayLayout = OverlayBezelStyle.RetroPlastic,
        ButtonStyle = OverlayButtonStyle.Win3xClassic,
        LcdFilter = StormVideoFilter.Bilinear,
        Opacity = 0.92f,
        Scale = 1.0f,
        ShowControlsDeck = true,
        ShowLR = true,
    };

    public SystemOverlayProfile Win9xOverlayProfile { get; set; } = new()
    {
        OverlayLayout = OverlayBezelStyle.StormNeonDeck,
        ButtonStyle = OverlayButtonStyle.Win9xBevel,
        LcdFilter = StormVideoFilter.Bilinear,
        Opacity = 0.92f,
        Scale = 1.0f,
        ShowControlsDeck = true,
        ShowLR = true,
    };

    // Peripherals & Input
    public bool UseHostRtc { get; set; } = true;
    public bool RumbleToXInput { get; set; } = true;
    public float GyroSensitivity { get; set; } = 1.0f;

    // Keyboard Mappings (Avalonia Key enum string names)
    public Dictionary<string, string> KeyBindings { get; set; } = new()
    {
        ["Up"] = "Up",
        ["Down"] = "Down",
        ["Left"] = "Left",
        ["Right"] = "Right",
        ["A"] = "X",
        ["B"] = "Z",
        ["L"] = "A",
        ["R"] = "S",
        ["Start"] = "Return",
        ["Select"] = "Space",
        ["FastForward"] = "Tab",
        ["Rewind"] = "Back",
        ["QuickSave"] = "F5",
        ["QuickLoad"] = "F8",
    };

    // RetroAchievements
    public string RetroAchievementsUsername { get; set; } = string.Empty;
    public string RetroAchievementsToken { get; set; } = string.Empty;
    public bool RetroAchievementsHardcoreMode { get; set; } = false;
    public bool RetroAchievementsEnabled { get; set; } = true;
    public bool RetroAchievementsRichPresence { get; set; } = true;
    public bool RetroAchievementsEncoreMode { get; set; } = false;
    public bool RetroAchievementsUnofficial { get; set; } = false;
    public bool RetroAchievementsNotifications { get; set; } = true;
    public bool RetroAchievementsLeaderboards { get; set; } = true;
    public bool RetroAchievementsShowLeaderboardPopups { get; set; } = true;
    public bool RetroAchievementsProgressIndicators { get; set; } = true;
    public bool RetroAchievementsChallengeIndicators { get; set; } = true;
    public int RetroAchievementsPoints { get; set; } = 0;
    public int RetroAchievementsSoftcorePoints { get; set; } = 0;
    public int RetroAchievementsRank { get; set; } = 0;

    // Library
    public List<string> RomDirectories { get; set; } = [];
    public List<string> FavoriteRoms { get; set; } = [];
    public List<string> RecentRoms { get; set; } = [];

    public SystemOverlayProfile GetOverlayProfileForPlatform(WindosPlatform platform) => platform switch
    {
        WindosPlatform.Msx => MsxOverlayProfile,
        WindosPlatform.Msx2 => Msx2OverlayProfile,
        WindosPlatform.Msx2Plus => Msx2PlusOverlayProfile,
        WindosPlatform.MsxTurboR => MsxTurboROverlayProfile,
        WindosPlatform.Windows3x => Win3xOverlayProfile,
        WindosPlatform.Windows9x => Win9xOverlayProfile,
        _ => DosOverlayProfile,
    };

    public WindosHardwareSkin GetSkinForPlatform(WindosPlatform platform) => platform switch
    {
        WindosPlatform.Msx => MsxConsoleSkin,
        WindosPlatform.Msx2 => Msx2ConsoleSkin,
        WindosPlatform.Msx2Plus => Msx2PlusConsoleSkin,
        WindosPlatform.MsxTurboR => MsxTurboRConsoleSkin,
        WindosPlatform.Windows3x => Win3xConsoleSkin,
        WindosPlatform.Windows9x => Win9xConsoleSkin,
        _ => DosConsoleSkin,
    };

    public void SetSkinForPlatform(WindosPlatform platform, WindosHardwareSkin skin)
    {
        switch (platform)
        {
            case WindosPlatform.Msx: MsxConsoleSkin = skin; break;
            case WindosPlatform.Msx2: Msx2ConsoleSkin = skin; break;
            case WindosPlatform.Msx2Plus: Msx2PlusConsoleSkin = skin; break;
            case WindosPlatform.MsxTurboR: MsxTurboRConsoleSkin = skin; break;
            case WindosPlatform.Windows3x: Win3xConsoleSkin = skin; break;
            case WindosPlatform.Windows9x: Win9xConsoleSkin = skin; break;
            default: DosConsoleSkin = skin; break;
        }
    }
}

public sealed class WindosRomRecord
{
    public string FilePath { get; set; } = string.Empty;
    public string FileName { get; set; } = string.Empty;
    public WindosPlatform Platform { get; set; } = WindosPlatform.MsDos;
    public string Title { get; set; } = string.Empty;
    public string GameCode { get; set; } = string.Empty;
    public string Maker { get; set; } = string.Empty;
    public string Region { get; set; } = "World";
    public uint Crc32 { get; set; }
    public string Md5 { get; set; } = string.Empty;
    public uint RomSize { get; set; }
    public StormHwFlags HardwareFlags { get; set; } = StormHwFlags.None;
    public string ActiveCoreHint { get; set; } = "DOSBox-Pure-STORM";
    public string RaHash { get; set; } = string.Empty;
    public int RaGameId { get; set; }
    public string? CoverLocalPath { get; set; }
    public bool IsFavorite { get; set; }
    public int PlayCount { get; set; }
    public DateTime? LastPlayedUtc { get; set; }

    [JsonIgnore]
    public string Crc32Hex => $"{Crc32:X8}";

    [JsonIgnore]
    public string PlatformShortName => Platform switch
    {
        WindosPlatform.MsDos => "DOS",
        WindosPlatform.Msx => "MSX",
        WindosPlatform.Msx2 => "MSX2",
        WindosPlatform.Msx2Plus => "MSX2+",
        WindosPlatform.MsxTurboR => "TURBO R",
        WindosPlatform.Windows3x => "WIN 3x",
        WindosPlatform.Windows9x => "WIN 9x",
        _ => "PC",
    };

    [JsonIgnore]
    public string RegionBadgeCode => Region switch
    {
        "USA" => "USA",
        "Europe" => "EUR",
        "Japan" => "JPN",
        "Russia" => "RUS",
        _ => "WLD",
    };

    private static readonly Regex s_yearTagRegex = new(@"\s*[\(\[]\s*(?:19|20)\d{2}\b.*", RegexOptions.Compiled);
    private static readonly Regex s_metaTagRegex = new(@"\s*[\(\[].*", RegexOptions.Compiled);

    public string GetDisplayTitle()
    {
        string fileTitle = Path.GetFileNameWithoutExtension(FileName);
        if (!string.IsNullOrWhiteSpace(fileTitle)) return fileTitle;
        return !string.IsNullOrWhiteSpace(Title) ? Title : GameCode;
    }

    public string GetCleanTitleBeforeYear()
    {
        string raw = GetDisplayTitle();
        if (string.IsNullOrWhiteSpace(raw)) return raw;

        string cleaned = s_yearTagRegex.IsMatch(raw)
            ? s_yearTagRegex.Replace(raw, string.Empty)
            : s_metaTagRegex.Replace(raw, string.Empty);

        cleaned = cleaned.Trim().TrimEnd('-', '_').Trim();
        return string.IsNullOrWhiteSpace(cleaned) ? raw : cleaned;
    }
}

public sealed class WindosCheatEntry
{
    public string Name { get; set; } = string.Empty;
    public string Code { get; set; } = string.Empty;
    public bool Enabled { get; set; } = true;
}

public sealed class RetroAchievementsQueueItem
{
    public string ItemType { get; set; } = "achievement"; // "achievement" | "leaderboard"
    public int AchievementId { get; set; }
    public int LeaderboardId { get; set; }
    public int Score { get; set; }
    public bool Hardcore { get; set; }
    public string GameHash { get; set; } = string.Empty;
    public string Username { get; set; } = string.Empty;
    public DateTime TimestampUtc { get; set; } = DateTime.UtcNow;
}

[JsonSourceGenerationOptions(WriteIndented = true)]
[JsonSerializable(typeof(GbcaAppSettings))]
[JsonSerializable(typeof(SystemOverlayProfile))]
[JsonSerializable(typeof(ScreenRectSettings))]
[JsonSerializable(typeof(List<WindosRomRecord>))]
[JsonSerializable(typeof(List<WindosCheatEntry>))]
[JsonSerializable(typeof(List<RetroAchievementsQueueItem>))]
internal partial class GbcaJsonContext : JsonSerializerContext
{
}

public static class WindosSettingsStore
{
    public static GbcaAppSettings Load()
    {
        StormWindosPaths.EnsureDirectories();
        string path = StormWindosPaths.SettingsFilePath;
        if (File.Exists(path))
        {
            try
            {
                string json = File.ReadAllText(path);
                var loaded = JsonSerializer.Deserialize(json, GbcaJsonContext.Default.GbcaAppSettings);
                if (loaded != null)
                {
                    Normalize(loaded);
                    MigrateBadgeDefaultsIfNeeded(loaded);
                    return loaded;
                }
            }
            catch (Exception ex)
            {
                Console.Error.WriteLine($"[WindosSettingsStore] Notice: Failed reading settings.json: {ex.Message}");
            }
        }

        var fresh = new GbcaAppSettings();
        Normalize(fresh);
        MigrateBadgeDefaultsIfNeeded(fresh);
        return fresh;
    }

    private static void MigrateBadgeDefaultsIfNeeded(GbcaAppSettings settings)
    {
        if (settings.UiBadgeDefaultsVersion < 1)
        {
            settings.ShowPlatformBadge = true;
            settings.ShowRegionBadge = true;
            settings.ShowHardwareBadges = true;
            settings.ShowRaBadge = true;
            settings.UiBadgeDefaultsVersion = 1;
            Save(settings);
        }
    }

    public static void Save(GbcaAppSettings settings)
    {
        try
        {
            Normalize(settings);
            StormWindosPaths.EnsureDirectories();
            string json = JsonSerializer.Serialize(settings, GbcaJsonContext.Default.GbcaAppSettings);
            File.WriteAllText(StormWindosPaths.SettingsFilePath, json);
        }
        catch (Exception ex)
        {
            Console.Error.WriteLine($"[WindosSettingsStore] Warning: Failed saving settings.json: {ex.Message}");
        }
    }

    private static void Normalize(GbcaAppSettings s)
    {
        if (s.CustomDmgPalette == null || s.CustomDmgPalette.Length != 4)
        {
            s.CustomDmgPalette = [0x9BBC0F, 0x8BAC0F, 0x306230, 0x0F380F];
        }
        if (s.ChannelVolumes == null || s.ChannelVolumes.Length != 6)
        {
            s.ChannelVolumes = [1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f];
        }
        s.DosOverlayProfile ??= new SystemOverlayProfile { OverlayLayout = OverlayBezelStyle.CrtMonitor, ButtonStyle = OverlayButtonStyle.DosAmber, ShowLR = true };
        s.MsxOverlayProfile ??= new SystemOverlayProfile { OverlayLayout = OverlayBezelStyle.ClassicBezel, ButtonStyle = OverlayButtonStyle.MsxClassic, ShowLR = false };
        s.Msx2OverlayProfile ??= new SystemOverlayProfile { OverlayLayout = OverlayBezelStyle.GlassDeck, ButtonStyle = OverlayButtonStyle.Msx2Metallic, ShowLR = true };
        s.Msx2PlusOverlayProfile ??= new SystemOverlayProfile { OverlayLayout = OverlayBezelStyle.StormNeonDeck, ButtonStyle = OverlayButtonStyle.Msx2Metallic, ShowLR = true };
        s.MsxTurboROverlayProfile ??= new SystemOverlayProfile { OverlayLayout = OverlayBezelStyle.CyberGrid, ButtonStyle = OverlayButtonStyle.MsxTurboRBlack, ShowLR = true };
        s.Win3xOverlayProfile ??= new SystemOverlayProfile { OverlayLayout = OverlayBezelStyle.RetroPlastic, ButtonStyle = OverlayButtonStyle.Win3xClassic, ShowLR = true };
        s.Win9xOverlayProfile ??= new SystemOverlayProfile { OverlayLayout = OverlayBezelStyle.StormNeonDeck, ButtonStyle = OverlayButtonStyle.Win9xBevel, ShowLR = true };
        foreach (var p in new[] { s.DosOverlayProfile, s.MsxOverlayProfile, s.Msx2OverlayProfile, s.Msx2PlusOverlayProfile, s.MsxTurboROverlayProfile, s.Win3xOverlayProfile, s.Win9xOverlayProfile })
        {
            p.ScreenRect ??= new ScreenRectSettings();
        }
        s.ResolutionScale = Math.Clamp(s.ResolutionScale, 1, 4);
        s.FsrSharpness = Math.Clamp(s.FsrSharpness, 0, 100);
        s.FsrQualityMode = Math.Clamp(s.FsrQualityMode, 0, 3);
        s.Depth3dMode = Math.Clamp(s.Depth3dMode, 0, 3);
        s.Depth3dStrength = s.Depth3dStrength <= 37 ? 25 : s.Depth3dStrength <= 62 ? 50 : s.Depth3dStrength <= 87 ? 75 : 100;
        s.CpuOverclockPct = Math.Clamp(s.CpuOverclockPct, 50, 400);
        s.FrameSkip = Math.Clamp(s.FrameSkip, 0, 4);
        s.KeyBindings ??= new Dictionary<string, string>();
        s.RomDirectories ??= [];
        s.FavoriteRoms ??= [];
        s.RecentRoms ??= [];
        s.DefaultUpdateSource = string.Equals(s.DefaultUpdateSource, "github", StringComparison.OrdinalIgnoreCase)
            ? "github"
            : "storm";
    }
}
