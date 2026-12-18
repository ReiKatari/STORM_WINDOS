// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Runtime.InteropServices;
using System.Text;

namespace StormWindos.Core.Native;

[Flags]
public enum StormKeyMask : uint
{
    None = 0,
    B = 1u << 0,
    Y = 1u << 1,
    Select = 1u << 2,
    Start = 1u << 3,
    Up = 1u << 4,
    Down = 1u << 5,
    Left = 1u << 6,
    Right = 1u << 7,
    A = 1u << 8,
    X = 1u << 9,
    L = 1u << 10,
    R = 1u << 11,
    L2 = 1u << 12,
    R2 = 1u << 13,
    L3 = 1u << 14,
    R3 = 1u << 15,
}

public enum WindosPlatform : int
{
    None = 0,
    MsDos = 1,
    Msx = 2,
    Msx2 = 3,
    Msx2Plus = 4,
    MsxTurboR = 5,
    Windows3x = 6,
    Windows9x = 7,
    IbmPcJr = 9,
    TandyVis = 10,
    SpectraVideoSv318 = 20,
}

public static class WindosPlatformExtensions
{
    public static string LinkedGroup(this WindosPlatform p) => p.ToString();

    public static bool MatchesLinkedGroup(this WindosPlatform a, WindosPlatform b) =>
        a == b || a.LinkedGroup() == b.LinkedGroup();
}

public enum StormCoreBackend : int
{
    Auto = 0,
    DosboxPure = 1,
    BlueMsx = 2,
    BochsPc86 = 3,
}

public enum StormCompilerMode : int
{
    Off = 0,
    Compatibility = 0,
    Balanced = 1,
    Turbo = 2,
    Performance = 2,
    Max = 3,
    Ultra = 3,
    Auto = 4,
}

public enum StormPixelFormat : int
{
    Rgba8888 = 0,
    Bgra8888 = 1,
}

public enum StormColorCorrectionMode : int
{
    Disabled = 0,
    CorrectCurves = 1,
    ModernBalanced = 2,
    ModernBoost = 3,
    ReduceContrast = 4,
    LowContrast = 5,
    ModernAccurate = 6,
}

public enum StormVideoFilter : int
{
    Nearest = 0,
    Bilinear = 1,
    LcdGrid = 2,
    RgbSubpixel = 3,
    XbrzLite = 4,
    CrtScanlines = 5,
    SharpBilinear = 6,
    Fsr1 = 7,
    Fsr3 = 8,
}

public enum StormAudioHighpassMode : int { Off = 0, Accurate = 1, RemoveDc = 2 }
public enum StormAudioInterpMode : int { Nearest = 0, Linear = 1, Hermite = 2 }

[Flags]
public enum StormHwFlags : uint
{
    None = 0,
    Rtc = 1u << 0,
    Rumble = 1u << 1,
    Mouse = 1u << 2,
    Keyboard = 1u << 3,
    Voodoo3Dfx = 1u << 4,
    R800Cpu = 1u << 5,
    V9958 = 1u << 6,
}

public enum StormMemoryRegion : int
{
    SystemRam = 0,
    VideoRam = 1,
    SystemBus = 2,
    Iwram = 0,
    Wram = 0,
    Hram = 1,
    Ewram = 2,
    CartRam = 2,
}

public enum StormUpscaleMode : int { None = 0, Xbrz = 1, ScaleEpx = 2, Mmpx = 3, LcdHd = 4, CrtHd = 5 }
public enum StormSearchCmp : int { Eq = 0, Neq = 1, Gt = 2, Lt = 3, Changed = 4, Unchanged = 5, Increased = 6, Decreased = 7 }
public enum StormOptimizationProfile : int { Lite = 0, Balanced = 1, Performance = 2, HighAccuracy = 3 }
public enum StormRaEventType : int { LboardStarted = 0, LboardUpdated = 1, LboardTriggered = 2, LboardCanceled = 3 }
public enum StormLinkMode : int
{
    None = 0,
    LanHost = 1,
    LanClient = 2,
    WirelessHost = 3,
    WirelessClient = 4,
    IrHost = 5,
    IrClient = 6,
    IpxNetwork = 7,
    DolphinJoyBus = 7,
    SerialNullModem = 8,
    GbPrinter = 8,
    LocalLoopback = 9,
}

[StructLayout(LayoutKind.Sequential, CharSet = CharSet.Ansi)]
public struct StormWindosCompilerStats
{
    public int Mode;
    public ulong X86CompiledBlocks;
    public ulong X86FastDispatchHits;
    public ulong X86FastDispatchMisses;
    public uint X86CodeCacheUsedKb;
    public uint X86CodeCacheCapacityKb;
    public ulong MsxSuperblockCompiled;
    public ulong MsxSuperblockHits;
    public ulong ShaderCacheHits;
    public float EffectiveSpeedMhz;
    [MarshalAs(UnmanagedType.ByValTStr, SizeConst = 96)]
    public string BackendName;
}

[StructLayout(LayoutKind.Sequential, CharSet = CharSet.Ansi)]
public struct StormWindosRomInfo
{
    public int Platform;
    public int Backend;
    [MarshalAs(UnmanagedType.ByValTStr, SizeConst = 128)]
    public string Title;
    [MarshalAs(UnmanagedType.ByValTStr, SizeConst = 256)]
    public string LaunchTarget;
    public uint Crc32;
    [MarshalAs(UnmanagedType.ByValTStr, SizeConst = 33)]
    public string Md5;
    public ulong RomSize;
    [MarshalAs(UnmanagedType.ByValTStr, SizeConst = 32)]
    public string ActiveCore;
    [MarshalAs(UnmanagedType.ByValTStr, SizeConst = 64)]
    public string MachineName;
}

[StructLayout(LayoutKind.Sequential)]
public struct StormWindosVideoInfo
{
    public int Width;
    public int Height;
    public double Fps;
    public float AspectRatio;
}

[StructLayout(LayoutKind.Sequential)]
public struct StormWindosAudioInfo
{
    public int SampleRate;
    public int Channels;
}


public enum StormNetplayMode : int
{
    None = 0,
    Local = 1,
    LanHost = 2,
    LanClient = 3,
    InternetHost = 4,
    InternetClient = 5,
    LocalNetHost = 6,
    LocalNetClient = 7,
}

public readonly record struct StormNetplayStatusInfo(
    StormNetplayMode Mode,
    bool Active,
    bool Connected,
    int PlayerSlot,
    int PlayerCount,
    int PingMs,
    ulong TxPackets,
    ulong RxPackets,
    string RoomCode,
    string StatusText);

public readonly record struct StormNetplayLanRoomInfo(
    string HostIp,
    ushort Port,
    string RoomName,
    string Emulator,
    string GameTitle,
    int PlayerCount);

[StructLayout(LayoutKind.Sequential)]
public unsafe struct StormNetplayStatus
{
    public int mode;
    public int active;
    public int connected;
    public int player_slot;
    public int player_count;
    public int ping_ms;
    public ulong tx_packets;
    public ulong rx_packets;
    public fixed byte room_code[64];
    public fixed byte status_text[64];

    public readonly string GetRoomCode() { fixed (byte* p = room_code) return ReadFixedUtf8(p, 64); }
    public readonly string GetStatusText() { fixed (byte* p = status_text) return ReadFixedUtf8(p, 64); }

    internal static string ReadFixedUtf8(byte* ptr, int maxLen)
    {
        int len = 0;
        while (len < maxLen && ptr[len] != 0) len++;
        return len == 0 ? string.Empty : Encoding.UTF8.GetString(ptr, len);
    }
}

[StructLayout(LayoutKind.Sequential)]
public unsafe struct StormNetplayLanRoom
{
    public fixed byte host_ip[64];
    public ushort port;
    public fixed byte room_name[64];
    public fixed byte emulator[32];
    public fixed byte game_title[128];
    public int player_count;

    public readonly string GetHostIp() { fixed (byte* p = host_ip) return StormNetplayStatus.ReadFixedUtf8(p, 64); }
    public readonly string GetRoomName() { fixed (byte* p = room_name) return StormNetplayStatus.ReadFixedUtf8(p, 64); }
    public readonly string GetEmulator() { fixed (byte* p = emulator) return StormNetplayStatus.ReadFixedUtf8(p, 32); }
    public readonly string GetGameTitle() { fixed (byte* p = game_title) return StormNetplayStatus.ReadFixedUtf8(p, 128); }
}

[UnmanagedFunctionPointer(CallingConvention.Cdecl)]
public unsafe delegate int StormNetplayRelaySendCallback(
    nint roomCodeUtf8,
    uint frame,
    ushort channel,
    byte playerSlot,
    byte flags,
    byte* payload,
    ushort payloadLen,
    nint userData);

public static partial class NativeCoreBindings
{
    private const string DllName = "storm_windos_core";

    public const uint MouseLeft = 1u << 0;
    public const uint MouseRight = 1u << 1;
    public const uint MouseMiddle = 1u << 2;

    private static readonly Lazy<bool> s_isAvailable = new(() =>
    {
        try { return storm_windos_version() != IntPtr.Zero; }
        catch { return false; }
    });

    public static bool IsAvailable => s_isAvailable.Value;

    public static string GetVersionString()
    {
        if (!IsAvailable) return "1.10.4";
        return Marshal.PtrToStringUTF8(storm_windos_version()) ?? "1.10.4";
    }

    [LibraryImport(DllName)]
    public static partial IntPtr storm_windos_version();

    [LibraryImport(DllName)]
    public static partial IntPtr storm_windos_create();

    [LibraryImport(DllName)]
    public static partial void storm_windos_destroy(IntPtr ctx);

    [LibraryImport(DllName, StringMarshalling = StringMarshalling.Utf8)]
    public static partial void storm_windos_set_system_dir(IntPtr ctx, string path);

    [LibraryImport(DllName, StringMarshalling = StringMarshalling.Utf8)]
    public static partial void storm_windos_set_save_dir(IntPtr ctx, string path);

    [LibraryImport(DllName)]
    public static partial void storm_windos_set_platform_hint(IntPtr ctx, int platform);

    [LibraryImport(DllName)]
    public static partial void storm_windos_set_backend_override(IntPtr ctx, int backend);

    [LibraryImport(DllName, StringMarshalling = StringMarshalling.Utf8)]
    public static partial void storm_windos_set_os_disk_image(IntPtr ctx, string path);

    [LibraryImport(DllName)]
    public static partial void storm_windos_set_vr_mode(IntPtr ctx, int vrMode);

    [LibraryImport(DllName)]
    public static partial void storm_windos_set_vr_head_tracking(IntPtr ctx, float yaw, float pitch, float roll);

    [LibraryImport(DllName)]
    public static partial void storm_windos_send_special_key(IntPtr ctx, int specialKeyCode);

    [LibraryImport(DllName)]
    public static partial int storm_windos_get_disk_count(IntPtr ctx);

    [LibraryImport(DllName)]
    public static partial int storm_windos_swap_disk(IntPtr ctx, int index);

    [LibraryImport(DllName, StringMarshalling = StringMarshalling.Utf8)]
    public static partial void storm_windos_set_core_option(IntPtr ctx, string key, string? value);

    [LibraryImport(DllName)]
    public static partial void storm_windos_set_compiler_mode(IntPtr ctx, int mode);

    [LibraryImport(DllName)]
    public static partial int storm_windos_get_compiler_mode(IntPtr ctx);

    [DllImport(DllName, CallingConvention = CallingConvention.Cdecl)]
    public static extern void storm_windos_get_compiler_stats(IntPtr ctx, out StormWindosCompilerStats outStats);

    [LibraryImport(DllName, StringMarshalling = StringMarshalling.Utf8)]
    public static partial int storm_windos_detect_platform_file(string path);

    [LibraryImport(DllName, StringMarshalling = StringMarshalling.Utf8)]
    public static partial int storm_windos_load_game(IntPtr ctx, string path, int platformOverride);

    [LibraryImport(DllName)]
    public static partial void storm_windos_unload_game(IntPtr ctx);

    [LibraryImport(DllName)]
    public static partial void storm_windos_reset(IntPtr ctx);

    [LibraryImport(DllName)]
    public static partial int storm_windos_is_loaded(IntPtr ctx);

    [DllImport(DllName, CallingConvention = CallingConvention.Cdecl)]
    public static extern void storm_windos_get_rom_info(IntPtr ctx, out StormWindosRomInfo outInfo);

    [LibraryImport(DllName)]
    public static partial void storm_windos_run_frame(IntPtr ctx);

    [LibraryImport(DllName)]
    public static partial ulong storm_windos_get_frame_seq(IntPtr ctx);

    [DllImport(DllName, CallingConvention = CallingConvention.Cdecl)]
    public static extern void storm_windos_get_video_info(IntPtr ctx, out StormWindosVideoInfo outInfo);

    [LibraryImport(DllName)]
    public static unsafe partial int storm_windos_copy_frame(IntPtr ctx, uint* dst, int maxPixels, int pixelFormat, out int outW, out int outH);

    [LibraryImport(DllName)]
    public static partial void storm_windos_set_upscale(IntPtr ctx, int scale, int mode);

    [LibraryImport(DllName)]
    public static unsafe partial int storm_windos_copy_upscaled_frame(IntPtr ctx, uint* dst, int maxPixels, int pixelFormat, out int outW, out int outH);

    [DllImport(DllName, CallingConvention = CallingConvention.Cdecl)]
    public static extern void storm_windos_get_audio_info(IntPtr ctx, out StormWindosAudioInfo outInfo);

    [LibraryImport(DllName)]
    public static unsafe partial int storm_windos_read_audio(IntPtr ctx, short* dstStereo, int maxFrames);

    [LibraryImport(DllName)]
    public static partial void storm_windos_set_gamepad_state(IntPtr ctx, int port, uint buttonsMask, short lx, short ly, short rx, short ry);

    [LibraryImport(DllName)]
    public static partial void storm_windos_send_key_event(IntPtr ctx, uint retroKey, int pressed, uint unicodeChar, ushort modifiers);

    [LibraryImport(DllName)]
    public static partial void storm_windos_send_mouse_event(IntPtr ctx, int dx, int dy, int absX, int absY, int isAbsolute, uint buttonsMask, int wheelDelta);

    [LibraryImport(DllName)]
    public static partial nuint storm_windos_get_state_size(IntPtr ctx);

    [LibraryImport(DllName)]
    public static unsafe partial int storm_windos_save_state(IntPtr ctx, byte* dst, nuint capacity);

    [LibraryImport(DllName)]
    public static unsafe partial int storm_windos_load_state(IntPtr ctx, byte* src, nuint size);

    [LibraryImport(DllName)]
    public static partial nuint storm_windos_get_memory_size(IntPtr ctx, int regionId);

    [LibraryImport(DllName)]
    public static partial IntPtr storm_windos_get_memory_data(IntPtr ctx, int regionId);

    // Step 1.3 Part B: Unified Netplay (Local / LAN / Internet / Local-over-Internet)
    [DllImport(DllName, CallingConvention = CallingConvention.Cdecl)]
    public static extern int storm_windos_netplay_start_local(
        nint ctx,
        [MarshalAs(UnmanagedType.LPUTF8Str)] string game_title);

    [DllImport(DllName, CallingConvention = CallingConvention.Cdecl)]
    public static extern int storm_windos_netplay_start_lan_host(
        nint ctx,
        [MarshalAs(UnmanagedType.LPUTF8Str)] string game_title,
        [MarshalAs(UnmanagedType.LPUTF8Str)] string room_name,
        ushort tcp_port);

    [DllImport(DllName, CallingConvention = CallingConvention.Cdecl)]
    public static extern int storm_windos_netplay_start_lan_client(
        nint ctx,
        [MarshalAs(UnmanagedType.LPUTF8Str)] string host_ip,
        ushort tcp_port);

    [DllImport(DllName, CallingConvention = CallingConvention.Cdecl)]
    public static extern int storm_windos_netplay_start_internet(
        nint ctx,
        int mode,
        [MarshalAs(UnmanagedType.LPUTF8Str)] string room_code,
        int player_slot,
        [MarshalAs(UnmanagedType.LPUTF8Str)] string game_title,
        nint relay_cb,
        nint user_data);

    [DllImport(DllName, CallingConvention = CallingConvention.Cdecl)]
    public static extern unsafe int storm_windos_netplay_discover_lan(
        StormNetplayLanRoom* out_rooms,
        int max_rooms,
        int timeout_ms);

    [DllImport(DllName, CallingConvention = CallingConvention.Cdecl)]
    public static extern unsafe int storm_windos_netplay_push_relay_packet(
        nint ctx,
        uint frame,
        ushort channel,
        byte player_slot,
        byte flags,
        byte* payload,
        ushort payload_len);

    [DllImport(DllName, CallingConvention = CallingConvention.Cdecl)]
    public static extern unsafe int storm_windos_netplay_get_status(
        nint ctx,
        StormNetplayStatus* out_status);

    [DllImport(DllName, CallingConvention = CallingConvention.Cdecl)]
    public static extern void storm_windos_netplay_stop(nint ctx);

    [DllImport(DllName, CallingConvention = CallingConvention.Cdecl)]
    public static extern int storm_windos_netplay_send_input(
        nint ctx,
        uint frame,
        byte player_slot,
        uint pad_mask);

    [DllImport(DllName, CallingConvention = CallingConvention.Cdecl)]
    public static extern unsafe int storm_windos_netplay_poll_input(
        nint ctx,
        uint* out_frame,
        byte* out_player_slot,
        uint* out_pad_mask);

    [DllImport(DllName, CallingConvention = CallingConvention.Cdecl)]
    public static extern int storm_windos_netplay_set_relay_info(
        nint ctx,
        int player_count,
        int ping_ms);

    private static StormNetplayRelaySendCallback? _activeRelayCallback;

    public static int NetplayStartLocal(nint ctx, string gameTitle)
    {
        if (ctx == nint.Zero || !IsAvailable) return -1;
        try { return storm_windos_netplay_start_local(ctx, gameTitle ?? string.Empty); }
        catch (DllNotFoundException) { return -1; }
        catch (EntryPointNotFoundException) { return -1; }
    }

    public static int NetplayStartLanHost(nint ctx, string gameTitle, string roomName, ushort tcpPort)
    {
        if (ctx == nint.Zero || !IsAvailable) return -1;
        try { return storm_windos_netplay_start_lan_host(ctx, gameTitle ?? string.Empty, roomName ?? "STORM-LAN", tcpPort); }
        catch (DllNotFoundException) { return -1; }
        catch (EntryPointNotFoundException) { return -1; }
    }

    public static int NetplayStartLanClient(nint ctx, string hostIp, ushort tcpPort)
    {
        if (ctx == nint.Zero || !IsAvailable) return -1;
        try { return storm_windos_netplay_start_lan_client(ctx, hostIp ?? string.Empty, tcpPort); }
        catch (DllNotFoundException) { return -1; }
        catch (EntryPointNotFoundException) { return -1; }
    }

    public static int NetplayStartInternet(nint ctx, StormNetplayMode mode, string roomCode, int playerSlot, string gameTitle, StormNetplayRelaySendCallback? relayCb = null)
    {
        if (ctx == nint.Zero || !IsAvailable) return -1;
        try
        {
            _activeRelayCallback = relayCb;
            nint cbPtr = relayCb != null ? Marshal.GetFunctionPointerForDelegate(relayCb) : nint.Zero;
            return storm_windos_netplay_start_internet(ctx, (int)mode, roomCode ?? string.Empty, playerSlot, gameTitle ?? string.Empty, cbPtr, nint.Zero);
        }
        catch (DllNotFoundException) { return -1; }
        catch (EntryPointNotFoundException) { return -1; }
    }

    public static unsafe List<StormNetplayLanRoomInfo> NetplayDiscoverLan(int timeoutMs = 900)
    {
        if (!IsAvailable) return [];
        try
        {
            const int maxRooms = 16;
            var rooms = new StormNetplayLanRoom[maxRooms];
            int count;
            fixed (StormNetplayLanRoom* ptr = rooms)
            {
                count = storm_windos_netplay_discover_lan(ptr, maxRooms, timeoutMs);
            }
            var list = new List<StormNetplayLanRoomInfo>();
            for (int i = 0; i < count && i < maxRooms; i++)
            {
                list.Add(new StormNetplayLanRoomInfo(
                    rooms[i].GetHostIp(),
                    rooms[i].port,
                    rooms[i].GetRoomName(),
                    rooms[i].GetEmulator(),
                    rooms[i].GetGameTitle(),
                    rooms[i].player_count));
            }
            return list;
        }
        catch (DllNotFoundException) { return []; }
        catch (EntryPointNotFoundException) { return []; }
    }

    public static unsafe int NetplayPushRelayPacket(nint ctx, uint frame, ushort channel, byte playerSlot, byte flags, byte[]? payload)
    {
        if (ctx == nint.Zero || !IsAvailable) return -1;
        try
        {
            if (payload == null || payload.Length == 0)
            {
                return storm_windos_netplay_push_relay_packet(ctx, frame, channel, playerSlot, flags, null, 0);
            }
            fixed (byte* p = payload)
            {
                return storm_windos_netplay_push_relay_packet(ctx, frame, channel, playerSlot, flags, p, (ushort)Math.Min(payload.Length, ushort.MaxValue));
            }
        }
        catch (DllNotFoundException) { return -1; }
        catch (EntryPointNotFoundException) { return -1; }
    }

    public static unsafe bool NetplayGetStatus(nint ctx, out StormNetplayStatusInfo status)
    {
        status = new StormNetplayStatusInfo(StormNetplayMode.None, false, false, 0, 1, 0, 0, 0, string.Empty, string.Empty);
        if (ctx == nint.Zero || !IsAvailable) return false;
        try
        {
            StormNetplayStatus raw = default;
            if (storm_windos_netplay_get_status(ctx, &raw) != 0) return false;
            status = new StormNetplayStatusInfo(
                (StormNetplayMode)raw.mode,
                raw.active != 0,
                raw.connected != 0,
                raw.player_slot,
                raw.player_count,
                raw.ping_ms,
                raw.tx_packets,
                raw.rx_packets,
                raw.GetRoomCode(),
                raw.GetStatusText());
            return true;
        }
        catch (DllNotFoundException) { return false; }
        catch (EntryPointNotFoundException) { return false; }
    }

    public static void NetplayStop(nint ctx)
    {
        _activeRelayCallback = null;
        if (ctx == nint.Zero || !IsAvailable) return;
        try { storm_windos_netplay_stop(ctx); }
        catch (DllNotFoundException) { }
        catch (EntryPointNotFoundException) { }
    }

    public static int NetplaySendInput(nint ctx, uint frame, byte playerSlot, uint padMask)
    {
        if (ctx == nint.Zero || !IsAvailable) return -1;
        try { return storm_windos_netplay_send_input(ctx, frame, playerSlot, padMask); }
        catch (DllNotFoundException) { return -1; }
        catch (EntryPointNotFoundException) { return -1; }
    }

    public static unsafe bool NetplayPollInput(nint ctx, out uint frame, out byte playerSlot, out uint padMask)
    {
        frame = 0; playerSlot = 0; padMask = 0;
        if (ctx == nint.Zero || !IsAvailable) return false;
        try
        {
            uint f = 0; byte slot = 0; uint mask = 0;
            int rc = storm_windos_netplay_poll_input(ctx, &f, &slot, &mask);
            frame = f; playerSlot = slot; padMask = mask;
            return rc > 0;
        }
        catch (DllNotFoundException) { return false; }
        catch (EntryPointNotFoundException) { return false; }
    }

    public static int NetplaySetRelayInfo(nint ctx, int playerCount, int pingMs)
    {
        if (ctx == nint.Zero || !IsAvailable) return -1;
        try { return storm_windos_netplay_set_relay_info(ctx, playerCount, pingMs); }
        catch (DllNotFoundException) { return -1; }
        catch (EntryPointNotFoundException) { return -1; }
    }
}
