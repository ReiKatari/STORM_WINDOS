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
    // IBM PC / PCjr / Tandy VIS / Forte VFX1 / Soviet XT / Workstations / Zemmix / SVI / STORM 1.1.0 (19)
    IbmPc5150Mono = 32,
    IbmPcJrHome = 33,
    TandyVisModular = 34,
    ForteVfx1Headset = 35,
    SovietIskra1030 = 36,
    SovietPoisk1 = 37,
    SovietElektronikaMs1502 = 38,
    WinNtWorkstation = 39,
    Win2000ProDeck = 40,
    WinXpLunaStation = 41,
    WinXpSilverRoyale = 42,
    IbmOs2WarpDeck = 43,
    DaewooZemmixV = 44,
    DaewooZemmixSuperV = 45,
    DaewooZemmixTurbo = 46,
    Sv318Classic = 47,
    Sv328Professional = 48,
    StormQuantumPc86 = 49,
    StormRussianRetro = 50,
    // Expanded 3D skins (>= 10 per platform across all 10 platforms)
    // IBM PCjr (51..59)
    PcJrChicletCream = 51,
    PcJr4863Rgb = 52,
    PcJrTandy1000 = 53,
    PcJrTwinCartridge = 54,
    PcJrSierraIvory = 55,
    PcJrIrStealth = 56,
    PcJrCobalt8088 = 57,
    PcJrStormAmber = 58,
    PcJrStormNeon = 59,
    // Tandy Memorex VIS (60..68)
    VisMemorexMd2500 = 60,
    VisRadioShackAv = 61,
    VisLaserEmerald = 62,
    VisZenithSlate = 63,
    VisLivingRoomSilver = 64,
    VisMemorexBronze = 65,
    VisMidnightIr = 66,
    VisStormGold = 67,
    VisStormAurora = 68,
    // MSX1 (69..72)
    MsxSanyoMpc100 = 69,
    MsxMitsubishiMlf80 = 70,
    MsxGoldstarFc200 = 71,
    MsxStormCyber = 72,
    // MSX2 (73..74)
    Msx2SonyHbF900 = 73,
    Msx2StormViolet = 74,
    // MSX2+ (75..80)
    Msx2PlusPanasonicFx = 75,
    Msx2PlusSanyoWavy35 = 76,
    Msx2PlusV9958Cobalt = 77,
    Msx2PlusToshibaFsA1 = 78,
    Msx2PlusYjkNeon = 79,
    Msx2PlusStormCyber = 80,
    // MSX Turbo R (81..87)
    MsxTurboRR800Carbon = 81,
    MsxTurboRStormViolet = 82,
    MsxTurboRMidiChampagne = 83,
    MsxTurboRTitanium = 84,
    MsxTurboRPcmCrimson = 85,
    MsxTurboRAsciiObsidian = 86,
    MsxTurboRGunmetalLab = 87,
    // SpectraVideo SV-318/328 (88..95)
    Svi318Mk2 = 88,
    Svi328Mk2Black = 89,
    Svi728Msx = 90,
    Svi738Xpress = 91,
    Svi601Expander = 92,
    SviNordicAmber = 93,
    SviStormEmber = 94,
    SviStormCyber = 95,
    // Windows 3x (96..104)
    Win3xProgmanTeal = 96,
    Win3xThinkPad700C = 97,
    Win3xCompaqDeskpro = 98,
    Win3xAstBravo = 99,
    Win3xDell486 = 100,
    Win3xGateway2000 = 101,
    Win3xWorkgroups = 102,
    Win3xHotdogStand = 103,
    Win3xStormTeal = 104,
    // Windows 9x expanded (105..110)
    Win95Osr2Tower = 105,
    Win98GoldEdition = 106,
    Win9xVoodoo2Rig = 107,
    Win9xTrinitronFd = 108,
    Win9xCompaqPresario = 109,
    Win9xAwe64Studio = 110,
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
    TandyVisDeck = 8,
    ForteVfx1Hud = 9,
    SovietPcTerminal = 10,
    WorkstationNtBezel = 11,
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
    TandyVisRemote = 11,
    Vfx1CyberPuck = 12,
    SovietCyrillicKeys = 13,
    WinNtWorkstation = 14,
    WinXpLuna = 15,
    IbmOs2Warp = 16,
    ZemmixSpectraPad = 17,
}

public enum StormRendererBackend
{
    OpenGL = 0,
    Vulkan = 1,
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
    public int RetroArchShaderGeneration { get; set; } = 0;
    public string GraphicBezelId { get; set; } = string.Empty;
    public float BezelOpacity { get; set; } = 1.0f;
    public bool BezelAutoFitScreen { get; set; } = true;
    public bool BezelPortraitAutoAdapt { get; set; } = true;
    public int LeftControlMode { get; set; } = 0; // 0=D-Pad, 1=Virtual Stick, 2=Floating Stick
    public bool LeftHanded { get; set; } = false;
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
    [JsonIgnore] public bool MinimizeToTrayOnClose { get => MinimizeToTray; set => MinimizeToTray = value; }
    public bool AutoCheckUpdates { get; set; } = true;
    public string DefaultUpdateSource { get; set; } = "storm"; // "storm" | "mirror" | "github"
    public string SkippedUpdateVersion { get; set; } = string.Empty;
    public DateTime? LastUpdateCheckUtc { get; set; }
    public bool PauseWhenUnfocused { get; set; } = true;
    public bool AutoSaveOnExit { get; set; } = true;
    public int AutoSaveIntervalSeconds { get; set; } = 0; // 0 = Off, 60 / 180 / 300
    public bool ShowFpsCounter { get; set; } = false;
    public bool ShowRomInspector { get; set; } = true;
    public bool ShowLibretroCovers { get; set; } = true;
    public bool ShowRaCovers { get; set; } = true;
    public bool ShowPlatformBadge { get; set; } = false;
    public bool ShowRegionBadge { get; set; } = true;
    public bool ShowHardwareBadges { get; set; } = true;
    public bool ShowRaBadge { get; set; } = true;
    public int UiBadgeDefaultsVersion { get; set; } = 2;
    public bool SgwDirectPlayEnabled { get; set; } = false;
    public bool Enable3dChassis { get; set; } = false;
    public int Ui3dChassisDefaultVersion { get; set; } = 0;

    // Hardware Optimization Profile & STORM COMPILER
    public StormOptimizationProfile OptimizationProfile { get; set; } = StormOptimizationProfile.Balanced;
    public bool EnableStormCompiler { get; set; } = true;
    public StormCompilerMode CompilerMode { get; set; } = StormCompilerMode.Auto;
    public string CompilerProfile { get; set; } = string.Empty;
    public bool ShowCompilerTelemetry { get; set; } = false;

    public static string NormalizeCompilerProfile(string? profile) => (profile ?? string.Empty).Trim().ToLowerInvariant() switch
    {
        "compatibility" or "compat" or "off" or "0" => "compatibility",
        "balanced" or "1" => "balanced",
        "performance" or "turbo" or "2" => "performance",
        "ultra" or "max" or "maximum" or "3" => "ultra",
        _ => "auto",
    };

    public static StormCompilerMode ProfileToMode(string? profile) => NormalizeCompilerProfile(profile) switch
    {
        "compatibility" => StormCompilerMode.Compatibility,
        "balanced" => StormCompilerMode.Balanced,
        "performance" => StormCompilerMode.Performance,
        "ultra" => StormCompilerMode.Ultra,
        _ => StormCompilerMode.Auto,
    };

    public static string ModeToProfile(StormCompilerMode mode) => mode switch
    {
        StormCompilerMode.Compatibility => "compatibility",
        StormCompilerMode.Balanced => "balanced",
        StormCompilerMode.Performance => "performance",
        StormCompilerMode.Ultra => "ultra",
        _ => "auto",
    };

    public string GetEffectiveCompilerProfile()
    {
        if (!string.IsNullOrWhiteSpace(CompilerProfile))
            return NormalizeCompilerProfile(CompilerProfile);
        if (!EnableStormCompiler)
            return "compatibility";
        return ModeToProfile(CompilerMode);
    }

    public void SetCompilerProfile(string? profile)
    {
        string norm = NormalizeCompilerProfile(profile);
        CompilerProfile = norm;
        CompilerMode = ProfileToMode(norm);
        EnableStormCompiler = norm != "compatibility";
    }
    public bool Show3DBootSplash { get; set; } = false;

    // Network & Room
    public string MultiplayerRoomName { get; set; } = "STORM WINDOS Room";
    public int MultiplayerPort { get; set; } = 54320;
    public string MultiplayerLastHostIp { get; set; } = "192.168.1.2";

    // Emulation Cores & Hardware
    public StormCoreBackend PreferredCoreDos { get; set; } = StormCoreBackend.DosboxPure;
    public StormCoreBackend PreferredCoreMsx { get; set; } = StormCoreBackend.BlueMsx;
    public StormCoreBackend PreferredCorePc86 { get; set; } = StormCoreBackend.BochsPc86;
    public StormCoreBackend PreferredCoreGlobal { get; set; } = StormCoreBackend.Auto;
    public Dictionary<string, StormCoreBackend> PerSystemBackends { get; set; } = new();
    public int RunAheadFrames { get; set; } = 0;
    public bool RewindEnabled { get; set; } = true;
    public float RewindSpeed { get; set; } = 1.0f;
    public int RewindBufferMb { get; set; } = 32;
    public int RewindInterval { get; set; } = 1;
    public float FastForwardMultiplier { get; set; } = 3.0f;
    public bool SwapPlayers { get; set; } = false;

    // Windows / OS-2 Disk Images & BIOS Directory
    public string Win3xOsDiskPath { get; set; } = string.Empty;
    public string Win9xOsDiskPath { get; set; } = string.Empty;
    public string WinNtOsDiskPath { get; set; } = string.Empty;
    public string Win2000OsDiskPath { get; set; } = string.Empty;
    public string WinXpOsDiskPath { get; set; } = string.Empty;
    public string Os2OsDiskPath { get; set; } = string.Empty;
    public string CustomBiosDirectory { get; set; } = string.Empty;

    // Video, Phosphor & VR
    public StormRendererBackend RendererBackend { get; set; } = StormRendererBackend.Vulkan;
    public StormColorCorrectionMode ColorCorrectionMode { get; set; } = StormColorCorrectionMode.Disabled;
    public int MonitorPhosphorMode { get; set; } = 0; // 0=Color RGB, 1=Phosphor Green, 2=Amber CRT, 3=Paper White
    public bool VrHeadTrackingEnabled { get; set; } = true;
    public int DmgPaletteIndex { get; set; } = 0;
    public uint[] CustomDmgPalette { get; set; } = [0x9BBC0F, 0x8BAC0F, 0x306230, 0x0F380F];
    public int LcdGhosting { get; set; } = 0;
    public StormVideoFilter VideoFilter { get; set; } = StormVideoFilter.CrtScanlines;
    public int FsrSharpness { get; set; } = 65;
    public int FsrQualityMode { get; set; } = 1; // 0=Ultra Quality 3.0x, 1=Quality 2.5x, 2=Balanced 2.0x, 3=Performance 1.5x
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
    public int AudioStereoPanorama { get; set; } = 0;
    public string TvCalibrationMode { get; set; } = "off";
    public bool TvCalibrationAsBackground { get; set; } = false;

    // Independent Per-System 3D Skins (50 custom PC/CRT/MSX/Windows/Workstation/Soviet/Zemmix/SVI skins)
    public WindosHardwareSkin DosConsoleSkin { get; set; } = WindosHardwareSkin.DosClassicCrt;
    public WindosHardwareSkin MsxConsoleSkin { get; set; } = WindosHardwareSkin.MsxSonyHitBit75;
    public WindosHardwareSkin Msx2ConsoleSkin { get; set; } = WindosHardwareSkin.Msx2PhilipsNms8250;
    public WindosHardwareSkin Msx2PlusConsoleSkin { get; set; } = WindosHardwareSkin.Msx2PlusSonyHbF1Xdj;
    public WindosHardwareSkin MsxTurboRConsoleSkin { get; set; } = WindosHardwareSkin.MsxTurboRFsA1Gt;
    public WindosHardwareSkin Win3xConsoleSkin { get; set; } = WindosHardwareSkin.Win3xWorkstation;
    public WindosHardwareSkin Win9xConsoleSkin { get; set; } = WindosHardwareSkin.Win98SeMultimedia;
    public WindosHardwareSkin IbmPcConsoleSkin { get; set; } = WindosHardwareSkin.IbmPc5150Mono;
    public WindosHardwareSkin IbmPcJrConsoleSkin { get; set; } = WindosHardwareSkin.IbmPcJrHome;
    public WindosHardwareSkin TandyVisConsoleSkin { get; set; } = WindosHardwareSkin.TandyVisModular;
    public WindosHardwareSkin ForteVfx1ConsoleSkin { get; set; } = WindosHardwareSkin.ForteVfx1Headset;
    public WindosHardwareSkin IskraConsoleSkin { get; set; } = WindosHardwareSkin.SovietIskra1030;
    public WindosHardwareSkin PoiskConsoleSkin { get; set; } = WindosHardwareSkin.SovietPoisk1;
    public WindosHardwareSkin ElektronikaConsoleSkin { get; set; } = WindosHardwareSkin.SovietElektronikaMs1502;
    public WindosHardwareSkin WinNtConsoleSkin { get; set; } = WindosHardwareSkin.WinNtWorkstation;
    public WindosHardwareSkin Win2000ConsoleSkin { get; set; } = WindosHardwareSkin.Win2000ProDeck;
    public WindosHardwareSkin WinXpConsoleSkin { get; set; } = WindosHardwareSkin.WinXpLunaStation;
    public WindosHardwareSkin Os2ConsoleSkin { get; set; } = WindosHardwareSkin.IbmOs2WarpDeck;
    public WindosHardwareSkin ZemmixConsoleSkin { get; set; } = WindosHardwareSkin.DaewooZemmixSuperV;
    public WindosHardwareSkin Sv318ConsoleSkin { get; set; } = WindosHardwareSkin.Sv318Classic;
    public WindosHardwareSkin Sv328ConsoleSkin { get; set; } = WindosHardwareSkin.Sv328Professional;
    public bool SkinNightDimming { get; set; } = false;

    // Independent Per-System Overlay Profiles
    public SystemOverlayProfile DosOverlayProfile { get; set; } = new()
    {
        OverlayLayout = OverlayBezelStyle.CrtMonitor,
        ButtonStyle = OverlayButtonStyle.DosAmber,
        LcdFilter = StormVideoFilter.Nearest,
        Opacity = 0.90f,
        Scale = 1.0f,
        ShowControlsDeck = true,
        ShowLR = true,
    };

    public SystemOverlayProfile MsxOverlayProfile { get; set; } = new()
    {
        OverlayLayout = OverlayBezelStyle.ClassicBezel,
        ButtonStyle = OverlayButtonStyle.MsxClassic,
        LcdFilter = StormVideoFilter.Nearest,
        Opacity = 0.90f,
        Scale = 1.0f,
        ShowControlsDeck = true,
        ShowLR = false,
    };

    public SystemOverlayProfile Msx2OverlayProfile { get; set; } = new()
    {
        OverlayLayout = OverlayBezelStyle.GlassDeck,
        ButtonStyle = OverlayButtonStyle.Msx2Metallic,
        LcdFilter = StormVideoFilter.Nearest,
        Opacity = 0.90f,
        Scale = 1.0f,
        ShowControlsDeck = true,
        ShowLR = true,
    };

    public SystemOverlayProfile Msx2PlusOverlayProfile { get; set; } = new()
    {
        OverlayLayout = OverlayBezelStyle.StormNeonDeck,
        ButtonStyle = OverlayButtonStyle.Msx2Metallic,
        LcdFilter = StormVideoFilter.Nearest,
        Opacity = 0.90f,
        Scale = 1.0f,
        ShowControlsDeck = true,
        ShowLR = true,
    };

    public SystemOverlayProfile MsxTurboROverlayProfile { get; set; } = new()
    {
        OverlayLayout = OverlayBezelStyle.CyberGrid,
        ButtonStyle = OverlayButtonStyle.MsxTurboRBlack,
        LcdFilter = StormVideoFilter.Nearest,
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

    public SystemOverlayProfile Pc86OverlayProfile { get; set; } = new()
    {
        OverlayLayout = OverlayBezelStyle.WorkstationNtBezel,
        ButtonStyle = OverlayButtonStyle.WinNtWorkstation,
        LcdFilter = StormVideoFilter.Bilinear,
        Opacity = 0.92f,
        Scale = 1.0f,
        ShowControlsDeck = true,
        ShowLR = true,
    };

    public SystemOverlayProfile SovietOverlayProfile { get; set; } = new()
    {
        OverlayLayout = OverlayBezelStyle.SovietPcTerminal,
        ButtonStyle = OverlayButtonStyle.SovietCyrillicKeys,
        LcdFilter = StormVideoFilter.Nearest,
        Opacity = 0.92f,
        Scale = 1.0f,
        ShowControlsDeck = true,
        ShowLR = false,
    };

    public SystemOverlayProfile Vfx1OverlayProfile { get; set; } = new()
    {
        OverlayLayout = OverlayBezelStyle.ForteVfx1Hud,
        ButtonStyle = OverlayButtonStyle.Vfx1CyberPuck,
        LcdFilter = StormVideoFilter.Nearest,
        Opacity = 0.88f,
        Scale = 1.0f,
        ShowControlsDeck = true,
        ShowLR = true,
    };

    public SystemOverlayProfile TandyVisOverlayProfile { get; set; } = new()
    {
        OverlayLayout = OverlayBezelStyle.TandyVisDeck,
        ButtonStyle = OverlayButtonStyle.TandyVisRemote,
        LcdFilter = StormVideoFilter.Nearest,
        Opacity = 0.92f,
        Scale = 1.0f,
        ShowControlsDeck = true,
        ShowLR = true,
    };

    public SystemOverlayProfile ZemmixOverlayProfile { get; set; } = new()
    {
        OverlayLayout = OverlayBezelStyle.ClassicBezel,
        ButtonStyle = OverlayButtonStyle.ZemmixSpectraPad,
        LcdFilter = StormVideoFilter.Nearest,
        Opacity = 0.90f,
        Scale = 1.0f,
        ShowControlsDeck = true,
        ShowLR = false,
    };

    public SystemOverlayProfile SviOverlayProfile { get; set; } = new()
    {
        OverlayLayout = OverlayBezelStyle.ClassicBezel,
        ButtonStyle = OverlayButtonStyle.ZemmixSpectraPad,
        LcdFilter = StormVideoFilter.Nearest,
        Opacity = 0.90f,
        Scale = 1.0f,
        ShowControlsDeck = true,
        ShowLR = false,
    };

    // Peripherals & Input
    public bool UseHostRtc { get; set; } = true;
    public bool RumbleToXInput { get; set; } = true;
    public float GyroSensitivity { get; set; } = 1.0f;

    // N1 / N2 / N3 & Screen Lock
    public bool ShowTouchControls { get; set; } = true;
    public bool HideTouchOnGamepad { get; set; } = true;
    public string FastForwardMode { get; set; } = "hold";
    public bool ScreenViewLocked { get; set; } = false;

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
        ["HoldFastForward"] = "F6",
        ["OpenMenu"] = "F1",
        ["Rewind"] = "Back",
        ["QuickSave"] = "F5",
        ["QuickLoad"] = "F8",
    };

    public Dictionary<string, string> XInputHotkeyBindings { get; set; } = new()
    {
        ["Rewind"] = "LeftTrigger",
        ["FastForward"] = "RightTrigger",
        ["QuickSave"] = string.Empty,
        ["QuickLoad"] = string.Empty,
        ["Pause"] = "RightThumb",
        ["Screenshot"] = string.Empty,
        ["SwapDisk"] = string.Empty,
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
        WindosPlatform.IbmPcJr => DosOverlayProfile,
        WindosPlatform.TandyVis => TandyVisOverlayProfile,
        WindosPlatform.SpectraVideoSv318 => SviOverlayProfile,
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
        WindosPlatform.IbmPcJr => IbmPcJrConsoleSkin,
        WindosPlatform.TandyVis => TandyVisConsoleSkin,
        WindosPlatform.SpectraVideoSv318 => Sv318ConsoleSkin,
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
            case WindosPlatform.IbmPcJr: IbmPcJrConsoleSkin = skin; break;
            case WindosPlatform.TandyVis: TandyVisConsoleSkin = skin; break;
            case WindosPlatform.SpectraVideoSv318: Sv318ConsoleSkin = skin; break;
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
    public string ActiveCoreHint { get; set; } = "STORM CORE";
    public string RaHash { get; set; } = string.Empty;
    public int RaGameId { get; set; }
    public string? CoverLocalPath { get; set; }
    public bool IsFavorite { get; set; }
    public bool IsExoCollection { get; set; }
    public bool IsCloudSgw { get; set; }
    public int SgwGameId { get; set; }
    public string SgwDownloadUrl { get; set; } = string.Empty;
    public string SgwCoverUrl { get; set; } = string.Empty;
    public string SgwTranslatorTeam { get; set; } = string.Empty;
    public int PlayCount { get; set; }
    public DateTime? LastPlayedUtc { get; set; }

    // Per-game launch overrides (null = inherit global GbcaAppSettings)
    public StormVideoFilter? OverrideVideoFilter { get; set; }
    public WindosScaleMode? OverrideScaleMode { get; set; }
    public float? OverrideFastForwardMultiplier { get; set; }
    public bool? OverrideRewindEnabled { get; set; }

    [JsonIgnore]
    public bool HasPerGameOverrides =>
        OverrideVideoFilter.HasValue ||
        OverrideScaleMode.HasValue ||
        OverrideFastForwardMultiplier.HasValue ||
        OverrideRewindEnabled.HasValue;

    [JsonIgnore]
    public string Crc32Hex => $"{Crc32:X8}";

    [JsonIgnore]
    public string PlatformFullName => Platform switch
    {
        WindosPlatform.MsDos => "Microsoft MS-DOS",
        WindosPlatform.Msx => "Microsoft MSX",
        WindosPlatform.Msx2 => "Microsoft MSX2",
        WindosPlatform.Msx2Plus => "Microsoft MSX2+",
        WindosPlatform.MsxTurboR => "Microsoft MSX Turbo R",
        WindosPlatform.Windows3x => "Microsoft Windows 3x",
        WindosPlatform.Windows9x => "Microsoft Windows 9x",
        WindosPlatform.IbmPcJr => "IBM PCjr",
        WindosPlatform.TandyVis => "Tandy Memorex VIS",
        WindosPlatform.SpectraVideoSv318 => "SpectraVideo SV-318/328",
        _ => "Microsoft MS-DOS",
    };

    [JsonIgnore]
    public string PlatformShortName => PlatformFullName;

    [JsonIgnore]
    public string RegionBadgeCode => Region switch
    {
        "USA" => "USA",
        "Europe" => "EUR",
        "Japan" => "JPN",
        "Russia" => "RUS",
        _ => "WW",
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
[JsonSerializable(typeof(StormCoreBackend))]
[JsonSerializable(typeof(Dictionary<string, StormCoreBackend>))]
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
        bool dirty = false;
        if (settings.UiBadgeDefaultsVersion < 2)
        {
            settings.ShowPlatformBadge = false;
            settings.ShowRegionBadge = true;
            settings.ShowHardwareBadges = true;
            settings.ShowRaBadge = true;
            settings.UiBadgeDefaultsVersion = 2;
            dirty = true;
        }
        if (settings.Ui3dChassisDefaultVersion < 1)
        {
            settings.Enable3dChassis = false;
            settings.Ui3dChassisDefaultVersion = 1;
            dirty = true;
        }
        if (dirty)
        {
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
        s.Pc86OverlayProfile ??= new SystemOverlayProfile { OverlayLayout = OverlayBezelStyle.WorkstationNtBezel, ButtonStyle = OverlayButtonStyle.WinNtWorkstation, ShowLR = true };
        s.SovietOverlayProfile ??= new SystemOverlayProfile { OverlayLayout = OverlayBezelStyle.SovietPcTerminal, ButtonStyle = OverlayButtonStyle.SovietCyrillicKeys, ShowLR = false };
        s.Vfx1OverlayProfile ??= new SystemOverlayProfile { OverlayLayout = OverlayBezelStyle.ForteVfx1Hud, ButtonStyle = OverlayButtonStyle.Vfx1CyberPuck, ShowLR = true };
        s.TandyVisOverlayProfile ??= new SystemOverlayProfile { OverlayLayout = OverlayBezelStyle.TandyVisDeck, ButtonStyle = OverlayButtonStyle.TandyVisRemote, ShowLR = true };
        s.ZemmixOverlayProfile ??= new SystemOverlayProfile { OverlayLayout = OverlayBezelStyle.ClassicBezel, ButtonStyle = OverlayButtonStyle.ZemmixSpectraPad, ShowLR = false };
        s.SviOverlayProfile ??= new SystemOverlayProfile { OverlayLayout = OverlayBezelStyle.ClassicBezel, ButtonStyle = OverlayButtonStyle.ZemmixSpectraPad, ShowLR = false };
        foreach (var p in new[]
        {
            s.DosOverlayProfile, s.MsxOverlayProfile, s.Msx2OverlayProfile, s.Msx2PlusOverlayProfile,
            s.MsxTurboROverlayProfile, s.Win3xOverlayProfile, s.Win9xOverlayProfile, s.Pc86OverlayProfile,
            s.SovietOverlayProfile, s.Vfx1OverlayProfile, s.TandyVisOverlayProfile, s.ZemmixOverlayProfile, s.SviOverlayProfile
        })
        {
            p.ScreenRect ??= new ScreenRectSettings();
        }
        s.MonitorPhosphorMode = Math.Clamp(s.MonitorPhosphorMode, 0, 3);
        s.SetCompilerProfile(s.GetEffectiveCompilerProfile());
        s.PerSystemBackends ??= new Dictionary<string, StormCoreBackend>();
        s.ResolutionScale = Math.Clamp(s.ResolutionScale, 1, 4);
        s.FsrSharpness = Math.Clamp(s.FsrSharpness, 0, 100);
        s.FsrQualityMode = Math.Clamp(s.FsrQualityMode, 0, 3);
        s.Depth3dMode = Math.Clamp(s.Depth3dMode, 0, 3);
        s.Depth3dStrength = s.Depth3dStrength <= 37 ? 25 : s.Depth3dStrength <= 62 ? 50 : s.Depth3dStrength <= 87 ? 75 : 100;
        s.CpuOverclockPct = Math.Clamp(s.CpuOverclockPct, 50, 400);
        s.FrameSkip = Math.Clamp(s.FrameSkip, 0, 4);
        s.KeyBindings ??= new Dictionary<string, string>();
        s.KeyBindings.TryAdd("HoldFastForward", "F6");
        s.KeyBindings.TryAdd("OpenMenu", "F1");
        s.XInputHotkeyBindings ??= new Dictionary<string, string>();
        s.XInputHotkeyBindings.TryAdd("Rewind", "LeftTrigger");
        s.XInputHotkeyBindings.TryAdd("FastForward", "RightTrigger");
        s.XInputHotkeyBindings.TryAdd("QuickSave", string.Empty);
        s.XInputHotkeyBindings.TryAdd("QuickLoad", string.Empty);
        s.XInputHotkeyBindings.TryAdd("Pause", "RightThumb");
        s.XInputHotkeyBindings.TryAdd("Screenshot", string.Empty);
        s.XInputHotkeyBindings.TryAdd("SwapDisk", string.Empty);
        s.RewindSpeed = Math.Clamp(s.RewindSpeed <= 0f ? 1.0f : s.RewindSpeed, 0.5f, 4.0f);
        s.FastForwardMode = string.Equals(s.FastForwardMode, "toggle", StringComparison.OrdinalIgnoreCase) ? "toggle" : "hold";
        s.AudioStereoPanorama = Math.Clamp(s.AudioStereoPanorama, 0, 12);
        s.TvCalibrationMode = string.IsNullOrWhiteSpace(s.TvCalibrationMode) ? "off" : s.TvCalibrationMode.Trim().ToLowerInvariant();
        s.RomDirectories ??= [];
        s.FavoriteRoms ??= [];
        s.RecentRoms ??= [];
        s.DefaultUpdateSource = (s.DefaultUpdateSource ?? string.Empty).Trim().ToLowerInvariant() switch
        {
            "github" => "github",
            "mirror" => "mirror",
            _ => "storm",
        };
    }
}
