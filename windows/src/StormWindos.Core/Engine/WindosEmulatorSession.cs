// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Diagnostics;
using System.Runtime.InteropServices;
using StormWindos.Core.Audio;
using StormWindos.Core.Configuration;
using StormWindos.Core.Input;
using StormWindos.Core.Native;
using StormWindos.Core.Paths;
using StormWindos.Core.Subsystems;

namespace StormWindos.Core.Engine;

public sealed record RaAchievementUnlockedEvent(
    uint Id,
    string Title,
    string Description,
    int Points,
    string BadgeUrl,
    bool IsHardcore
);

public readonly record struct GbcaLinkStatusInfo(
    StormLinkMode Mode,
    bool Connected,
    int PlayerId,
    int PlayerCount,
    int PingMs,
    int Port,
    string RoomName,
    string PeerInfo,
    string StatusText
);

public readonly record struct GbcaLanRoomInfo(
    string HostIp,
    int Port,
    StormLinkMode Mode,
    WindosPlatform Platform,
    int PlayerCount,
    int MaxPlayers,
    string RoomName,
    string GameTitle
);

public readonly record struct GbcaFrameMetrics(
    int Width,
    int Height,
    float TargetFps,
    double MeasuredFps,
    double FrameTimeMs,
    float RumbleIntensity,
    int RewindAvailableFrames,
    string ActiveCore,
    StormWindosCompilerStats CompilerStats
);

/// <summary>
/// Thread-safe emulation session driving storm_windos_core.dll across all 10 supported systems
/// (MS-DOS, IBM PCjr, Tandy Memorex VIS, Windows 3x/9x, MSX/MSX2/MSX2+/Turbo R, SpectraVideo SV-318/328),
/// with keyboard, mouse, P1+P2 XInput, WinMM audio, savestates, rewind ring, disk swap, VR head tracking, and STORM COMPILER telemetry.
/// </summary>
public sealed unsafe partial class WindosEmulatorSession : IDisposable
{
    public const int SavestateSlotCount = 10;
    private const int MaxPixels = 2560 * 1600;

    [LibraryImport("winmm.dll")]
    private static partial uint timeBeginPeriod(uint uPeriod);

    [LibraryImport("winmm.dll")]
    private static partial uint timeEndPeriod(uint uPeriod);

    private readonly object _coreLock = new();
    private readonly object _frameLock = new();
    private readonly WinMmAudioOutput _audioOut = new();
    private readonly XInputGamepadService _gamepad = new();
    private readonly short[] _audioScratch = new short[4096 * 2];

    private nint _ctx;
    private Thread? _runnerThread;
    private volatile bool _stopRequested;
    private volatile bool _isPaused;
    private volatile bool _isRunning;

    private uint _keyboardMask;
    private uint _overlayMask;
    private float _fastForwardMult = 1.0f;
    private float _fastForwardStepAccum;
    private bool _fastForwardActive;
    private volatile bool _rewindActive;

    private byte[] _frameBgra = new byte[640 * 480 * 4];
    private byte[] _prevFrameBgra = new byte[640 * 480 * 4];
    private readonly uint[] _stagingPixels = new uint[MaxPixels];
    private int _frameWidth = 640;
    private int _frameHeight = 480;
    private float _targetFps = 60.0f;
    private long _frameCounter;
    private long _frameSeq;
    private ulong _lastCopiedFrameSeq;
    private long _lastFrameTicks;
    private long _framePeriodTicks = (long)Math.Round(Stopwatch.Frequency / 60.0);
    private double _measuredFps = 60.0;
    private double _lastFrameMs = 16.67;
    private string _activeCoreName = "STORM CORE";
    private string _activeMachineName = string.Empty;
    private string _activeRomKey = string.Empty;
    private int _currentDiskIndex;
    private StormWindosCompilerStats _lastCompilerStats;
    private GbcaAppSettings? _settings;
    private StormVideoFilter? _romOverrideVideoFilter;
    private WindosScaleMode? _romOverrideScaleMode;
    private float? _romOverrideFastForwardMultiplier;
    private bool? _romOverrideRewindEnabled;
    private readonly List<byte[]> _rewindRing = [];
    private long _rewindTotalBytes;
    private int _rewindSampleTick;
    private float _rewindHoldAccum;
    private readonly Dictionary<string, bool> _prevHotkeyState = new(StringComparer.Ordinal);
    private bool _xinputFfToggleActive;

    public event Action<string>? XInputHotkeyTriggered;

    public bool IsRunning => _isRunning;
    public bool IsPaused => _isPaused;
    public bool IsFastForward => _fastForwardActive;
    public bool IsRewind => _rewindActive;
    public bool IsHardcoreMode => false;
    public float FastForwardMultiplier => _fastForwardMult;
    public nint NativeContext => _ctx;
    public WindosPlatform ActivePlatform { get; private set; } = WindosPlatform.None;
    public StormHwFlags ActiveHardwareFlags => StormHwFlags.Keyboard | StormHwFlags.Mouse;
    public string ActiveRomKey => _activeRomKey;
    public string LoadedRaHash => string.Empty;
    public string CurrentRichPresence => _activeMachineName;
    public XInputGamepadService Gamepad => _gamepad;

    public event Action<string>? StatusMessage;
    public event Action<GbcaFrameMetrics>? MetricsUpdated;
    public event Action<GbcaFrameMetrics>? FrameCompleted;
    public event Action<RaAchievementInfo, bool>? RaAchievementUnlocked { add { } remove { } }
    public event Action<uint, string, bool>? RaChallengePrimedChanged { add { } remove { } }
    public event Action<uint, string, int, string, StormRaEventType>? RaLeaderboardUpdated { add { } remove { } }
    public event Action<uint, string, int, int, string>? RaMeasuredProgressUpdated { add { } remove { } }
    public event Action<RaGameSessionInfo, bool>? RaSessionActivated { add { } remove { } }
    public event Action<RaAchievementUnlockedEvent>? AchievementUnlocked { add { } remove { } }
    public event Action<string, string, int>? AchievementNotification { add { } remove { } }

    public IReadOnlyDictionary<uint, (int Value, int Target, string Formatted)> GetMeasuredProgressSnapshot() =>
        new Dictionary<uint, (int, int, string)>();

    public IReadOnlySet<uint> GetPrimedAchievementsSnapshot() => new HashSet<uint>();

    public WindosEmulatorSession()
    {
        StormWindosPaths.EnsureDirectories();
        if (NativeCoreBindings.IsAvailable)
        {
            _ctx = NativeCoreBindings.storm_windos_create();
        }
    }

    public static IReadOnlyList<string> GetDmgPaletteNames() => ["Phosphor Green", "Amber CRT", "Paper White", "STORM CYAN"];

    public StormVideoFilter EffectiveVideoFilter =>
        _romOverrideVideoFilter ?? _settings?.VideoFilter ?? StormVideoFilter.CrtScanlines;
    public WindosScaleMode EffectiveScaleMode =>
        _romOverrideScaleMode ?? _settings?.ScaleMode ?? WindosScaleMode.AspectFit;

    public void ApplyRomOverrides(WindosRomRecord rom, GbcaAppSettings globalSettings, bool hardcoreActive = false)
    {
        if (rom == null) return;
        _romOverrideVideoFilter = rom.OverrideVideoFilter;
        _romOverrideScaleMode = rom.OverrideScaleMode;
        _romOverrideFastForwardMultiplier = rom.OverrideFastForwardMultiplier;
        _romOverrideRewindEnabled = rom.OverrideRewindEnabled;
        ApplySettings(globalSettings, hardcoreActive);
    }

    public void ApplySettings(GbcaAppSettings settings, bool hardcoreActive = false)
    {
        if (_ctx == IntPtr.Zero) return;
        lock (_coreLock)
        {
            var effective = CreateEffectiveSettingsSnapshot(settings);
            _settings = effective;
            string sysDir = !string.IsNullOrWhiteSpace(effective.CustomBiosDirectory) && Directory.Exists(effective.CustomBiosDirectory)
                ? effective.CustomBiosDirectory
                : StormWindosPaths.MsxSystemDirectory;
            NativeCoreBindings.storm_windos_set_system_dir(_ctx, sysDir);
            NativeCoreBindings.storm_windos_set_save_dir(_ctx, StormWindosPaths.SavesDirectory);
            NativeCoreBindings.storm_windos_set_compiler_mode(_ctx, (int)GbcaAppSettings.ProfileToMode(effective.GetEffectiveCompilerProfile()));
            NativeCoreBindings.storm_windos_set_backend_override(_ctx, 0);
            NativeCoreBindings.storm_windos_set_vr_mode(_ctx, effective.Depth3dMode == 3 ? 2 : 0);
            NativeCoreBindings.storm_windos_set_upscale(_ctx, Math.Clamp(effective.ResolutionScale, 1, 4), (int)effective.UpscaleMode);

            string osDisk = ActivePlatform switch
            {
                WindosPlatform.Windows9x => effective.Win9xOsDiskPath,
                WindosPlatform.Windows3x => effective.Win3xOsDiskPath,
                _ => string.Empty,
            };
            NativeCoreBindings.storm_windos_set_os_disk_image(_ctx, osDisk ?? string.Empty);

            _audioOut.IsMuted = effective.AudioMuted;
            _audioOut.Volume = Math.Clamp(effective.MasterVolume, 0f, 1.5f);
            _audioOut.StereoPanoramaLevel = Math.Clamp(effective.AudioStereoPanorama, 0, 12);
            _fastForwardMult = Math.Clamp(effective.FastForwardMultiplier, 1.5f, 8.0f);
        }
    }

    private GbcaAppSettings CreateEffectiveSettingsSnapshot(GbcaAppSettings globalSettings)
    {
        if (!_romOverrideVideoFilter.HasValue &&
            !_romOverrideScaleMode.HasValue &&
            !_romOverrideFastForwardMultiplier.HasValue &&
            !_romOverrideRewindEnabled.HasValue)
        {
            return globalSettings;
        }

        // Shallow copy of scalar runtime fields so globalSettings is never mutated.
        return new GbcaAppSettings
        {
            CustomBiosDirectory = globalSettings.CustomBiosDirectory,
            CompilerProfile = globalSettings.CompilerProfile,
            CompilerMode = globalSettings.CompilerMode,
            EnableStormCompiler = globalSettings.EnableStormCompiler,
            Depth3dMode = globalSettings.Depth3dMode,
            ResolutionScale = globalSettings.ResolutionScale,
            UpscaleMode = globalSettings.UpscaleMode,
            Win3xOsDiskPath = globalSettings.Win3xOsDiskPath,
            Win9xOsDiskPath = globalSettings.Win9xOsDiskPath,
            AudioMuted = globalSettings.AudioMuted,
            MasterVolume = globalSettings.MasterVolume,
            AudioStereoPanorama = globalSettings.AudioStereoPanorama,
            SwapPlayers = globalSettings.SwapPlayers,
            XInputHotkeyBindings = globalSettings.XInputHotkeyBindings,
            FastForwardMode = globalSettings.FastForwardMode,
            RewindSpeed = globalSettings.RewindSpeed,
            RewindBufferMb = globalSettings.RewindBufferMb,
            VideoFilter = _romOverrideVideoFilter ?? globalSettings.VideoFilter,
            ScaleMode = _romOverrideScaleMode ?? globalSettings.ScaleMode,
            FastForwardMultiplier = _romOverrideFastForwardMultiplier ?? globalSettings.FastForwardMultiplier,
            RewindEnabled = _romOverrideRewindEnabled ?? globalSettings.RewindEnabled,
        };
    }

    private static StormCoreBackend ResolveBackendForPlatform(WindosPlatform platform, GbcaAppSettings settings)
    {
        _ = platform;
        _ = settings;
        return StormCoreBackend.Auto;
    }

    public void SetBackendOverride(StormCoreBackend backend)
    {
        if (_ctx == IntPtr.Zero) return;
        lock (_coreLock)
        {
            NativeCoreBindings.storm_windos_set_backend_override(_ctx, (int)backend);
        }
    }

    public void SetVrMode(int vrMode)
    {
        if (_ctx == IntPtr.Zero) return;
        lock (_coreLock)
        {
            NativeCoreBindings.storm_windos_set_vr_mode(_ctx, vrMode);
        }
    }

    public void SetVrHeadTracking(float yaw, float pitch, float roll)
    {
        if (_ctx == IntPtr.Zero) return;
        lock (_coreLock)
        {
            NativeCoreBindings.storm_windos_set_vr_head_tracking(_ctx, yaw, pitch, roll);
        }
    }

    public void SendSpecialKey(int specialKeyCode)
    {
        if (_ctx == IntPtr.Zero) return;
        lock (_coreLock)
        {
            NativeCoreBindings.storm_windos_send_special_key(_ctx, specialKeyCode);
        }
    }

    public int GetDiskCount()
    {
        if (_ctx == IntPtr.Zero) return 0;
        lock (_coreLock)
        {
            return NativeCoreBindings.storm_windos_get_disk_count(_ctx);
        }
    }

    public bool SwapDisk(int index)
    {
        if (_ctx == IntPtr.Zero || index < 0) return false;
        lock (_coreLock)
        {
            bool ok = NativeCoreBindings.storm_windos_swap_disk(_ctx, index) != 0;
            if (ok) _currentDiskIndex = index;
            return ok;
        }
    }

    public int SwapDisk()
    {
        if (_ctx == IntPtr.Zero) return -1;
        lock (_coreLock)
        {
            int count = NativeCoreBindings.storm_windos_get_disk_count(_ctx);
            if (count <= 1) return -1;
            int next = (_currentDiskIndex + 1) % count;
            if (NativeCoreBindings.storm_windos_swap_disk(_ctx, next) != 0)
            {
                _currentDiskIndex = next;
                return next;
            }
            return -1;
        }
    }

    public bool LoadAndStartRom(WindosRomRecord rom, GbcaAppSettings settings, WindosCheatService? cheatService = null, RetroAchievementsService? raService = null)
    {
        _ = cheatService;
        _ = raService;
        if (rom == null) return false;
        _romOverrideVideoFilter = rom.OverrideVideoFilter;
        _romOverrideScaleMode = rom.OverrideScaleMode;
        _romOverrideFastForwardMultiplier = rom.OverrideFastForwardMultiplier;
        _romOverrideRewindEnabled = rom.OverrideRewindEnabled;
        return LoadAndStartRom(rom.FilePath, settings, rom.RaHash, rom.Platform, preserveRomOverrides: true);
    }

    public bool LoadAndStartRom(string romPath, GbcaAppSettings settings, string? raHashOverride = null, WindosPlatform platformOverride = WindosPlatform.None, bool preserveRomOverrides = false)
    {
        if (_ctx == IntPtr.Zero || string.IsNullOrWhiteSpace(romPath) || !File.Exists(romPath)) return false;

        var savedFilter = _romOverrideVideoFilter;
        var savedScale = _romOverrideScaleMode;
        var savedFf = _romOverrideFastForwardMultiplier;
        var savedRewind = _romOverrideRewindEnabled;

        Stop();
        if (preserveRomOverrides)
        {
            _romOverrideVideoFilter = savedFilter;
            _romOverrideScaleMode = savedScale;
            _romOverrideFastForwardMultiplier = savedFf;
            _romOverrideRewindEnabled = savedRewind;
        }
        lock (_coreLock)
        {
            ActivePlatform = platformOverride != WindosPlatform.None
                ? platformOverride
                : (WindosPlatform)NativeCoreBindings.storm_windos_detect_platform_file(romPath);

            ApplySettings(settings);
            _currentDiskIndex = 0;
            string playablePath = StormWindos.Core.Library.WindosArchiveHelper.PreparePlayablePath(romPath, ActivePlatform);
            int rc = NativeCoreBindings.storm_windos_load_game(_ctx, playablePath, (int)platformOverride);
            if (rc != 0)
            {
                StatusMessage?.Invoke($"Load failed ({rc}): {Path.GetFileName(romPath)}");
                return false;
            }

            NativeCoreBindings.storm_windos_get_rom_info(_ctx, out var rinfo);
            ActivePlatform = (WindosPlatform)rinfo.Platform;
            _activeCoreName = "STORM CORE";
            _lastCopiedFrameSeq = 0;
            _activeMachineName = rinfo.MachineName ?? string.Empty;
            _activeRomKey = Path.GetFileNameWithoutExtension(romPath);

            NativeCoreBindings.storm_windos_get_video_info(_ctx, out var vi);
            _frameWidth = Math.Clamp(vi.Width > 0 ? vi.Width : 640, 160, 1920);
            _frameHeight = Math.Clamp(vi.Height > 0 ? vi.Height : 400, 144, 1200);
            _targetFps = vi.Fps > 1.0 ? (float)vi.Fps : 60.0f;
            _framePeriodTicks = (long)Math.Round(Stopwatch.Frequency / Math.Max(20.0, _targetFps));
            EnsureFrameBufferSize(_frameWidth, _frameHeight);

            NativeCoreBindings.storm_windos_get_audio_info(_ctx, out var ai);
            _ = ai;
            _audioOut.ResetQueue();

            _stopRequested = false;
            _isPaused = false;
            _isRunning = true;
            _runnerThread = new Thread(EmulationLoop)
            {
                IsBackground = true,
                Name = "StormWindosEmuLoop",
                Priority = ThreadPriority.AboveNormal
            };
            _runnerThread.Start();
            StatusMessage?.Invoke($"{rinfo.Title} [{_activeMachineName}]");
            return true;
        }
    }

    public bool RunSingleFrameForTest(out int width, out int height)
    {
        width = _frameWidth;
        height = _frameHeight;
        if (_ctx == IntPtr.Zero) return false;
        lock (_coreLock)
        {
            NativeCoreBindings.storm_windos_run_frame(_ctx);
            CopyCoreFrameLocked(out width, out height);
            NativeCoreBindings.storm_windos_get_compiler_stats(_ctx, out _lastCompilerStats);
            return width > 0 && height > 0;
        }
    }

    public void Stop()
    {
        _stopRequested = true;
        _runnerThread?.Join(1500);
        _runnerThread = null;
        _isRunning = false;
        _lastCopiedFrameSeq = 0;
        _audioOut.ResetQueue();

        lock (_coreLock)
        {
            _rewindRing.Clear();
            _rewindTotalBytes = 0;
            _prevHotkeyState.Clear();
            _xinputFfToggleActive = false;
            _romOverrideVideoFilter = null;
            _romOverrideScaleMode = null;
            _romOverrideFastForwardMultiplier = null;
            _romOverrideRewindEnabled = null;
            if (_ctx != IntPtr.Zero)
            {
                NativeCoreBindings.storm_windos_unload_game(_ctx);
            }
        }
    }

    public void SetPaused(bool paused)
    {
        _isPaused = paused;
        if (paused)
        {
            _rewindActive = false;
            _rewindHoldAccum = 0f;
            _audioOut.ResetQueue();
        }
    }

    public void Reset()
    {
        if (_ctx == IntPtr.Zero) return;
        lock (_coreLock) { NativeCoreBindings.storm_windos_reset(_ctx); }
    }

    public void SetKeyboardMask(uint mask) => _keyboardMask = mask;
    public void SetOverlayMask(uint mask) => _overlayMask = mask;

    public void SendRetroKey(uint retroKey, bool pressed, uint unicodeChar = 0, ushort modifiers = 0)
    {
        if (_ctx != IntPtr.Zero)
        {
            NativeCoreBindings.storm_windos_send_key_event(_ctx, retroKey, pressed ? 1 : 0, unicodeChar, modifiers);
        }
    }

    public void SendMouseEvent(int dx, int dy, int absX, int absY, bool isAbsolute, uint buttonsMask, int wheelDelta = 0)
    {
        if (_ctx != IntPtr.Zero)
        {
            NativeCoreBindings.storm_windos_send_mouse_event(_ctx, dx, dy, absX, absY, isAbsolute ? 1 : 0, buttonsMask, wheelDelta);
        }
    }

    public void SetFastForward(bool enabled, float multiplier = 3.0f)
    {
        if (enabled)
        {
            _rewindActive = false;
            _rewindHoldAccum = 0f;
        }
        _fastForwardActive = enabled;
        _fastForwardMult = Math.Clamp(multiplier, 1.5f, 8.0f);
        if (!enabled) _fastForwardStepAccum = 0f;
    }

    public bool SetRewind(bool enabled)
    {
        if (!enabled)
        {
            _rewindActive = false;
            _rewindHoldAccum = 0f;
            return false;
        }
        if (_ctx == IntPtr.Zero || IsHardcoreMode || (_settings != null && !_settings.RewindEnabled))
        {
            _rewindActive = false;
            return false;
        }
        lock (_coreLock)
        {
            if (_rewindRing.Count == 0)
            {
                _rewindActive = false;
                return false;
            }
        }
        _fastForwardActive = false;
        _fastForwardStepAccum = 0f;
        _rewindActive = true;
        return true;
    }

    public bool StepFrame()
    {
        if (_ctx == IntPtr.Zero || !_isRunning) return false;
        lock (_coreLock)
        {
            NativeCoreBindings.storm_windos_run_frame(_ctx);
            CopyCoreFrameLocked(out _, out _);
        }
        return true;
    }

    public void SetSolarLux(int lux0To10) { }
    public void SetTilt(float x, float y) { }
    public void SetGyro(float z) { }
    public bool ApplyPatchFile(string patchPath) => false;

    public bool SaveState(int slot)
    {
        if (_ctx == IntPtr.Zero || string.IsNullOrWhiteSpace(_activeRomKey)) return false;
        lock (_coreLock)
        {
            nuint sz = NativeCoreBindings.storm_windos_get_state_size(_ctx);
            if (sz == 0) return false;
            byte[] buf = new byte[(int)sz];
            fixed (byte* p = buf)
            {
                if (NativeCoreBindings.storm_windos_save_state(_ctx, p, sz) == 0) return false;
            }
            string path = StormWindosPaths.GetSaveStateFilePath(_activeRomKey, slot);
            File.WriteAllBytes(path, buf);
            return true;
        }
    }

    public bool LoadState(int slot)
    {
        if (_ctx == IntPtr.Zero || string.IsNullOrWhiteSpace(_activeRomKey)) return false;
        string path = StormWindosPaths.GetSaveStateFilePath(_activeRomKey, slot);
        if (!File.Exists(path)) return false;
        byte[] buf = File.ReadAllBytes(path);
        lock (_coreLock)
        {
            fixed (byte* p = buf)
            {
                return NativeCoreBindings.storm_windos_load_state(_ctx, p, (nuint)buf.Length) != 0;
            }
        }
    }

    public bool RewindStep()
    {
        if (_ctx == IntPtr.Zero || IsHardcoreMode) return false;
        lock (_coreLock)
        {
            if (_rewindRing.Count == 0) return false;
            byte[] snap = _rewindRing[_rewindRing.Count - 1];
            _rewindRing.RemoveAt(_rewindRing.Count - 1);
            _rewindTotalBytes = Math.Max(0, _rewindTotalBytes - snap.Length);
            fixed (byte* p = snap)
            {
                bool ok = NativeCoreBindings.storm_windos_load_state(_ctx, p, (nuint)snap.Length) != 0;
                if (ok)
                {
                    NativeCoreBindings.storm_windos_run_frame(_ctx);
                    CopyCoreFrameLocked(out _, out _);
                }
                return ok;
            }
        }
    }

    public int GetRewindAvailableFrames()
    {
        lock (_coreLock) return _rewindRing.Count;
    }

    private void CaptureRewindSnapshotLocked()
    {
        if (_settings == null || !_settings.RewindEnabled || IsHardcoreMode || _ctx == IntPtr.Zero) return;
        if (++_rewindSampleTick < 6) return;
        _rewindSampleTick = 0;

        nuint sz = NativeCoreBindings.storm_windos_get_state_size(_ctx);
        if (sz == 0 || sz > 16u * 1024u * 1024u) return;
        byte[] buf = new byte[(int)sz];
        fixed (byte* p = buf)
        {
            if (NativeCoreBindings.storm_windos_save_state(_ctx, p, sz) == 0) return;
        }
        long maxBytes = (long)Math.Clamp(_settings.RewindBufferMb, 8, 64) * 1024L * 1024L;
        while (_rewindRing.Count > 0 && _rewindTotalBytes + buf.Length > maxBytes)
        {
            _rewindTotalBytes -= _rewindRing[0].Length;
            _rewindRing.RemoveAt(0);
        }
        _rewindRing.Add(buf);
        _rewindTotalBytes += buf.Length;
    }

    public int CopyCurrentFrameBgra(ref byte[] dst, out int width, out int height)
    {
        lock (_frameLock)
        {
            width = _frameWidth;
            height = _frameHeight;
            int need = width * height * 4;
            if (need <= 0) return 0;
            if (dst.Length < need) dst = new byte[need];
            Buffer.BlockCopy(_frameBgra, 0, dst, 0, need);
            return need;
        }
    }

    public bool CopyFramePairBgra(ref byte[] prevDst, ref byte[] currDst, out int width, out int height, out long seq, out float progress)
    {
        lock (_frameLock)
        {
            width = _frameWidth;
            height = _frameHeight;
            seq = _frameSeq;
            int need = width * height * 4;
            if (need <= 0) { progress = 0f; return false; }
            if (prevDst.Length < need) prevDst = new byte[need];
            if (currDst.Length < need) currDst = new byte[need];
            Buffer.BlockCopy(_prevFrameBgra, 0, prevDst, 0, need);
            Buffer.BlockCopy(_frameBgra, 0, currDst, 0, need);
            long elapsed = Math.Max(0, Stopwatch.GetTimestamp() - _lastFrameTicks);
            progress = Math.Clamp((float)elapsed / Math.Max(1, _framePeriodTicks), 0f, 1f);
            return true;
        }
    }

    public StormWindosCompilerStats GetCompilerStats()
    {
        if (_ctx != IntPtr.Zero)
        {
            NativeCoreBindings.storm_windos_get_compiler_stats(_ctx, out _lastCompilerStats);
        }
        return _lastCompilerStats;
    }

    public Task<bool> StartLinkAsync(StormLinkMode mode, string hostIp, int port, int clockPort, string roomName) => Task.FromResult(false);
    public bool StartLink(StormLinkMode mode, string hostIp, int port, int clockPort, string roomName) => false;
    public void StopLink() { }
    public GbcaLinkStatusInfo GetLinkStatus() => new(StormLinkMode.None, false, 0, 1, 0, 0, string.Empty, string.Empty, "Standalone");
    public List<GbcaLanRoomInfo> DiscoverLanRooms(int timeoutMs = 1200) => [];

    public int MemSearchReset(StormMemoryRegion region, int valueSizeBytes) => 0;
    public int MemSearchFilter(StormSearchCmp cmpOp, uint targetValue) => 0;
    public List<(uint Offset, uint Value)> MemSearchGetResults(int maxResults = 64) => [];
    public bool WriteMemoryValue(StormMemoryRegion region, uint offset, uint value, int sizeBytes) => false;
    public void SetHardcoreMode(bool enabled, GbcaAppSettings settings, WindosCheatService cheatService, RetroAchievementsService raService) { }
    public Task ActivateRaSessionAsync(RaGameSessionInfo session, string gameHash, CancellationToken ct = default) => Task.CompletedTask;
    public void PollRaEvents() { }

    private void EmulationLoop()
    {
        bool timerPeriodSet = OperatingSystem.IsWindows() && timeBeginPeriod(1) == 0;
        long nextTick = Stopwatch.GetTimestamp();
        long fpsTicks = nextTick;
        int fpsFrames = 0;

        try
        {
            while (!_stopRequested)
            {
                if (_isPaused)
                {
                    Thread.Sleep(16);
                    nextTick = Stopwatch.GetTimestamp();
                    continue;
                }

                long start = Stopwatch.GetTimestamp();
                var curSettings = _settings;
                bool swapPlayers = curSettings?.SwapPlayers == true;
                var snap0 = _gamepad.PollController(swapPlayers ? 1u : 0u);
                var snap1 = _gamepad.PollController(swapPlayers ? 0u : 1u);

                // Evaluate assignable XInput hotkeys from P1 controller
                bool rewindingFromXInput = false;
                if (curSettings != null && snap0.Connected)
                {
                    foreach (var kv in curSettings.XInputHotkeyBindings)
                    {
                        bool prev = _prevHotkeyState.TryGetValue(kv.Key, out bool pVal) && pVal;
                        bool nowPressed = XInputGamepadService.IsBindingPressed(kv.Value, snap0, prev);
                        _prevHotkeyState[kv.Key] = nowPressed;
                        if (string.Equals(kv.Key, "Rewind", StringComparison.Ordinal))
                        {
                            rewindingFromXInput = nowPressed;
                            if (nowPressed) _fastForwardActive = false;
                        }
                        else if (string.Equals(kv.Key, "FastForward", StringComparison.Ordinal))
                        {
                            bool isToggle = string.Equals(curSettings.FastForwardMode, "toggle", StringComparison.OrdinalIgnoreCase);
                            if (isToggle)
                            {
                                if (nowPressed && !prev)
                                {
                                    _xinputFfToggleActive = !_xinputFfToggleActive;
                                    SetFastForward(_xinputFfToggleActive, _fastForwardMult);
                                }
                            }
                            else
                            {
                                SetFastForward(nowPressed, _fastForwardMult);
                            }
                        }
                        else if (nowPressed && !prev)
                        {
                            XInputHotkeyTriggered?.Invoke(kv.Key);
                        }
                    }
                }

                bool rewindingNow = _rewindActive || rewindingFromXInput;
                int steps = 1;
                if (_fastForwardActive && !rewindingNow)
                {
                    _fastForwardStepAccum += Math.Clamp(_fastForwardMult, 1.5f, 8.0f);
                    steps = Math.Max(1, (int)_fastForwardStepAccum);
                    _fastForwardStepAccum = Math.Max(0f, _fastForwardStepAccum - steps);
                }
                else
                {
                    _fastForwardStepAccum = 0f;
                }

                lock (_coreLock)
                {
                    short lx0 = (short)Math.Clamp(snap0.LeftX * 32767f, short.MinValue, short.MaxValue);
                    short ly0 = (short)Math.Clamp(snap0.LeftY * 32767f, short.MinValue, short.MaxValue);
                    uint p0Mask = _keyboardMask | _overlayMask | snap0.ButtonMask;
                    NativeCoreBindings.storm_windos_set_gamepad_state(_ctx, 0, p0Mask, lx0, ly0, 0, 0);

                    if (snap1.Connected)
                    {
                        short lx1 = (short)Math.Clamp(snap1.LeftX * 32767f, short.MinValue, short.MaxValue);
                        short ly1 = (short)Math.Clamp(snap1.LeftY * 32767f, short.MinValue, short.MaxValue);
                        NativeCoreBindings.storm_windos_set_gamepad_state(_ctx, 1, snap1.ButtonMask, lx1, ly1, 0, 0);
                    }
                    else
                    {
                        NativeCoreBindings.storm_windos_set_gamepad_state(_ctx, 1, 0, 0, 0, 0, 0);
                    }

                    if (rewindingNow && curSettings != null && curSettings.RewindEnabled && !IsHardcoreMode)
                    {
                        float rwM = Math.Clamp(curSettings.RewindSpeed, 0.5f, 4.0f);
                    float rwRate = rwM <= 0.55f ? 0.10f
                        : rwM <= 1.05f ? 0.25f
                        : rwM <= 1.55f ? 0.50f
                        : rwM <= 2.05f ? 1.00f
                        : rwM <= 3.05f ? 2.00f
                        : 3.50f;
                    _rewindHoldAccum += rwRate;
                        while (_rewindHoldAccum >= 1.0f)
                        {
                            _rewindHoldAccum -= 1.0f;
                            if (!RewindStep())
                            {
                                _rewindActive = false;
                                _rewindHoldAccum = 0f;
                                break;
                            }
                        }
                    }
                    else
                    {
                        _rewindHoldAccum = 0f;
                        for (int s = 0; s < steps; s++)
                        {
                            NativeCoreBindings.storm_windos_run_frame(_ctx);
                        }
                        CaptureRewindSnapshotLocked();
                    }

                    CopyCoreFrameLocked(out int w, out int h);
                    _ = w;
                    _ = h;

                    fixed (short* pAud = _audioScratch)
                    {
                        int framesRead = NativeCoreBindings.storm_windos_read_audio(_ctx, pAud, 4096);
                        if (framesRead > 0 && !_fastForwardActive && !rewindingNow)
                        {
                            _audioOut.SubmitSamples(_audioScratch, framesRead);
                        }
                    }
                }

                _frameCounter++;
                fpsFrames++;
                long now = Stopwatch.GetTimestamp();
                _lastFrameMs = (now - start) * 1000.0 / Stopwatch.Frequency;

                if (now - fpsTicks >= Stopwatch.Frequency / 2)
                {
                    _measuredFps = fpsFrames * (double)Stopwatch.Frequency / (now - fpsTicks);
                    fpsFrames = 0;
                    fpsTicks = now;
                    NativeCoreBindings.storm_windos_get_compiler_stats(_ctx, out _lastCompilerStats);
                    var frameMetrics = new GbcaFrameMetrics(
                        _frameWidth, _frameHeight, _targetFps, _measuredFps, _lastFrameMs,
                        0f, 0, _activeCoreName, _lastCompilerStats
                    );
                    MetricsUpdated?.Invoke(frameMetrics);
                    FrameCompleted?.Invoke(frameMetrics);
                }

                nextTick += _framePeriodTicks;
                long remaining = nextTick - Stopwatch.GetTimestamp();
                if (remaining > 0)
                {
                    double ms = remaining * 1000.0 / Stopwatch.Frequency;
                    if (ms > 2.0) Thread.Sleep((int)(ms - 1.0));
                    while (Stopwatch.GetTimestamp() < nextTick) Thread.SpinWait(16);
                }
                else if (remaining < -_framePeriodTicks * 4)
                {
                    nextTick = Stopwatch.GetTimestamp();
                }
            }
        }
        finally
        {
            if (timerPeriodSet)
            {
                timeEndPeriod(1);
            }
        }
    }

    private void CopyCoreFrameLocked(out int outW, out int outH)
    {
        ulong coreFrameSeq = NativeCoreBindings.storm_windos_get_frame_seq(_ctx);
        if (coreFrameSeq != 0 && coreFrameSeq == _lastCopiedFrameSeq)
        {
            outW = _frameWidth;
            outH = _frameHeight;
            return;
        }

        fixed (uint* pPix = _stagingPixels)
        {
            int count = NativeCoreBindings.storm_windos_copy_upscaled_frame(
                _ctx, pPix, MaxPixels, (int)StormPixelFormat.Bgra8888, out outW, out outH
            );
            if (count > 0 && outW > 0 && outH > 0)
            {
                lock (_frameLock)
                {
                    EnsureFrameBufferSize(outW, outH);
                    Buffer.BlockCopy(_frameBgra, 0, _prevFrameBgra, 0, count * 4);
                    fixed (byte* dstPtr = _frameBgra)
                    {
                        Buffer.MemoryCopy(pPix, dstPtr, _frameBgra.Length, count * 4);
                    }
                    _frameWidth = outW;
                    _frameHeight = outH;
                    _frameSeq++;
                    _lastCopiedFrameSeq = coreFrameSeq;
                    _lastFrameTicks = Stopwatch.GetTimestamp();
                }
            }
        }
    }

    private void EnsureFrameBufferSize(int w, int h)
    {
        int need = w * h * 4;
        if (_frameBgra.Length < need)
        {
            _frameBgra = new byte[need];
            _prevFrameBgra = new byte[need];
        }
    }

    public void Dispose()
    {
        Stop();
        _gamepad.StopRumble();
        _audioOut.Dispose();
        if (_ctx != IntPtr.Zero)
        {
            NativeCoreBindings.storm_windos_destroy(_ctx);
            _ctx = IntPtr.Zero;
        }
    }
}
