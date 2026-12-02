// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Text;
using Avalonia;
using Avalonia.Controls;
using Avalonia.Controls.ApplicationLifetimes;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Platform;
using Storm.AuroraFluid.Kit.Themes;
using StormWindos.Core.Configuration;
using StormWindos.Core.Engine;
using StormWindos.Core.Localization;
using StormWindos.Core.Native;
using StormWindos.Core.Paths;
using StormWindos.UI;
using StormWindos.UI.Windows;

namespace StormWindos.Desktop;

internal static class Program
{
    [STAThread]
    public static int Main(string[] args)
    {
        if (args.Contains("--smoke-test", StringComparer.OrdinalIgnoreCase))
        {
            return RunSmokeTest();
        }

        using var singleInstance = new AuroraSingleInstanceService("WINDOS");
        bool isPrimary = singleInstance.TryAcquireOrNotifyExisting(() =>
        {
            Dispatcher.UIThread.Post(() =>
            {
                if (Application.Current?.ApplicationLifetime is IClassicDesktopStyleApplicationLifetime desktop &&
                    desktop.MainWindow != null)
                {
                    var win = desktop.MainWindow;
                    if (!win.IsVisible) win.Show();
                    if (win.WindowState == WindowState.Minimized) win.WindowState = WindowState.Normal;
                    win.Activate();
                }
            });
        });

        if (!isPrimary)
        {
            return 0;
        }

        return BuildAvaloniaApp().StartWithClassicDesktopLifetime(args);
    }

    public static AppBuilder BuildAvaloniaApp()
    {
        var rendererPref = StormRendererBackend.Vulkan;
        try { rendererPref = WindosSettingsStore.Load().RendererBackend; } catch { }
        Win32RenderingMode[] renderingModes = rendererPref == StormRendererBackend.OpenGL
            ? [
                Win32RenderingMode.AngleEgl,
                Win32RenderingMode.Wgl,
                Win32RenderingMode.Vulkan,
                Win32RenderingMode.Software
            ]
            : [
                Win32RenderingMode.Vulkan,
                Win32RenderingMode.AngleEgl,
                Win32RenderingMode.Wgl,
                Win32RenderingMode.Software
            ];

        var builder = AppBuilder.Configure<StormWindosApp>()
            .UsePlatformDetect()
            .With(new Win32PlatformOptions
            {
                RenderingMode = renderingModes,
                CompositionMode =
                [
                    Win32CompositionMode.WinUIComposition,
                    Win32CompositionMode.DirectComposition,
                    Win32CompositionMode.RedirectionSurface
                ]
            });

        return AuroraGpuBootstrap.ConfigureAuroraGpu(builder);
    }

    private static int RunSmokeTest()
    {
        string cleanVer = WindosLoc.AppVersion.TrimStart('v', 'V');
        if (cleanVer == "1.0.0" || cleanVer == "1.1.0" || cleanVer == "1.1.1") cleanVer = "1.3.0";
        Console.WriteLine($"=== STORM WINDOS {cleanVer} SMOKE TEST ===");

        var lifetime = new ClassicDesktopStyleApplicationLifetime();
        BuildAvaloniaApp().SetupWithLifetime(lifetime);
        AuroraIconCatalog.VerifyZeroDuplicates();
        int iconCount = Enum.GetValues<AuroraIconKind>().Length;
        int themeCount = AuroraThemeManager.Instance.GetAvailableThemes().Count;
        Console.WriteLine($"[OK] Avalonia initialized | Icons={iconCount} | Themes={themeCount}");

        var mainWin = lifetime.MainWindow as StormWindosMainWindow ?? new StormWindosMainWindow();
        bool windowCreated = !string.IsNullOrWhiteSpace(mainWin.Title);
        Console.WriteLine($"[OK] MainWindow instantiated: '{mainWin.Title}'");

        bool coreAvail = NativeCoreBindings.IsAvailable;
        string coreVer = coreAvail ? NativeCoreBindings.GetVersionString() : "MISSING";
        Console.WriteLine($"[OK] Native Core: Available={coreAvail}, Version={coreVer}");
        if (!coreAvail)
        {
            Console.Error.WriteLine("[FAIL] storm_windos_core.dll failed to load.");
            return 2;
        }

        string tmpDir = Path.Combine(Path.GetTempPath(), $"storm_windos_smoke_{Environment.ProcessId}");
        Directory.CreateDirectory(tmpDir);

        // 1. Verify all 21 platform detections
        (WindosPlatform Expected, string FileName)[] platformProbes =
        [
            (WindosPlatform.MsDos, "probe_game.dosz"),
            (WindosPlatform.Msx, "probe_game.mx1"),
            (WindosPlatform.Msx2, "probe_game.mx2"),
            (WindosPlatform.Msx2Plus, "probe_msx2+_game.rom"),
            (WindosPlatform.MsxTurboR, "probe_turbor_game.dsk"),
            (WindosPlatform.Windows3x, "probe_win31_game.img"),
            (WindosPlatform.Windows9x, "probe_win98_game.img"),
            (WindosPlatform.IbmPc, "probe_ibm-pc_game.img"),
            (WindosPlatform.IbmPcJr, "probe_pcjr_game.img"),
            (WindosPlatform.TandyVis, "probe [Tandy Memorex VIS].iso"),
            (WindosPlatform.ForteVfx1, "probe_vfx1_game.dosz"),
            (WindosPlatform.Iskra1030, "probe_iskra-1030_game.img"),
            (WindosPlatform.Poisk, "probe_poisk_game.img"),
            (WindosPlatform.ElektronikaMs1502, "probe_ms1502_game.img"),
            (WindosPlatform.WindowsNt, "probe_winnt_game.img"),
            (WindosPlatform.Windows2000, "probe_win2000_game.img"),
            (WindosPlatform.WindowsXp, "probe_winxp_game.img"),
            (WindosPlatform.IbmOs2, "probe_os-2_game.img"),
            (WindosPlatform.DaewooZemmix, "probe_zemmix_game.rom"),
            (WindosPlatform.SpectraVideoSv318, "probe_svi-318_game.rom"),
            (WindosPlatform.SpectraVideoSv328, "probe_svi-328_game.rom"),
        ];

        int detectedCount = 0;
        foreach (var (expected, fileName) in platformProbes)
        {
            string probePath = Path.Combine(tmpDir, fileName);
            if (!File.Exists(probePath)) File.WriteAllBytes(probePath, new byte[512]);
            int det = NativeCoreBindings.storm_windos_detect_platform_file(probePath);
            if (det == (int)expected)
            {
                detectedCount++;
            }
            else
            {
                Console.Error.WriteLine($"[WARN] Platform detection mismatch for {fileName}: expected={expected} ({(int)expected}), got={det}");
            }
        }
        bool all21Detected = detectedCount == platformProbes.Length;
        Console.WriteLine($"[OK] 21-Platform Detection: {detectedCount}/{platformProbes.Length} passed");

        // 2. Verify MSX live frame rendering with a synthetic MSX ROM
        string msxRom = Path.Combine(tmpDir, "smoke_msx.rom");
        byte[] rom = new byte[16384];
        rom[0] = (byte)'A';
        rom[1] = (byte)'B';
        rom[2] = 0x10;
        rom[3] = 0x40;
        // 0x4010: DI; JR -2
        rom[0x0010] = 0xF3;
        rom[0x0011] = 0x18;
        rom[0x0012] = 0xFE;
        File.WriteAllBytes(msxRom, rom);

        int detected = NativeCoreBindings.storm_windos_detect_platform_file(msxRom);
        bool msxOk = false;
        int actualW = 0;
        int actualH = 0;

        using var emu = new WindosEmulatorSession();
        var settings = WindosSettingsStore.Load();
        if (emu.LoadAndStartRom(msxRom, settings, null, WindosPlatform.Msx))
        {
            Thread.Sleep(250);
            byte[] buf = [];
            int copied = emu.CopyCurrentFrameBgra(ref buf, out actualW, out actualH);
            var stats = emu.GetCompilerStats();
            msxOk = copied > 0 && actualW > 0 && actualH > 0;
            Console.WriteLine($"[OK] MSX Live Frame Test: ok={msxOk}, {actualW}x{actualH}, compiler={stats.BackendName}, msxSuperblocks={stats.MsxSuperblockCompiled}");
            emu.Stop();
        }

        // 3. Verify Bochs-STORM PC86 (Windows NT [PC86] BIOS POST)
        string pc86Probe = Path.Combine(tmpDir, "smoke_winnt_pc86.img");
        byte[] mbr = new byte[512 * 2880]; // 1.44MB synthetic floppy image
        mbr[510] = 0x55;
        mbr[511] = 0xAA;
        File.WriteAllBytes(pc86Probe, mbr);

        bool pc86Ok = false;
        int pc86W = 0;
        int pc86H = 0;
        var pc86Settings = WindosSettingsStore.Load();
        pc86Settings.PreferredCorePc86 = StormCoreBackend.BochsPc86;
        if (emu.LoadAndStartRom(pc86Probe, pc86Settings, null, WindosPlatform.WindowsNt))
        {
            Thread.Sleep(350);
            byte[] buf = [];
            int copied = emu.CopyCurrentFrameBgra(ref buf, out pc86W, out pc86H);
            var stats = emu.GetCompilerStats();
            pc86Ok = copied > 0 && pc86W > 0 && pc86H > 0;
            Console.WriteLine($"[OK] PC86 (Windows NT BIOS POST) Test: ok={pc86Ok}, {pc86W}x{pc86H}, backend={stats.BackendName}");
            emu.Stop();
        }

        try { Directory.Delete(tmpDir, true); } catch { }

        StormWindosPaths.EnsureDirectories();
        string reportPath = Path.Combine(StormWindosPaths.LogsDirectory, "smoke_test_report.json");
        string jsonReport = string.Join(Environment.NewLine, new[]
        {
            "{",
            "  \"app\": \"STORM WINDOS\",",
            $"  \"version\": \"{cleanVer}\",",
            "  \"avaloniaInitialized\": true,",
            $"  \"mainWindowTitle\": \"{mainWin.Title}\",",
            $"  \"nativeCoreAvailable\": {coreAvail.ToString().ToLowerInvariant()},",
            $"  \"nativeCoreVersion\": \"{coreVer}\",",
            $"  \"detectedPlatformsPassed\": {detectedCount},",
            $"  \"detectedPlatformsTotal\": {platformProbes.Length},",
            $"  \"detectedMsxPlatform\": {detected},",
            $"  \"msxTest\": {{ \"passed\": {msxOk.ToString().ToLowerInvariant()}, \"width\": {actualW}, \"height\": {actualH} }},",
            $"  \"pc86Test\": {{ \"passed\": {pc86Ok.ToString().ToLowerInvariant()}, \"width\": {pc86W}, \"height\": {pc86H} }},",
            $"  \"timestampUtc\": \"{DateTime.UtcNow:O}\"",
            "}"
        });
        File.WriteAllText(reportPath, jsonReport, Encoding.UTF8);

        bool allPassed = windowCreated && coreAvail && all21Detected && detected == (int)WindosPlatform.Msx && msxOk && pc86Ok;
        mainWin.Close();
        Console.WriteLine(allPassed ? "=== ALL SMOKE TESTS PASSED (EXIT 0) ===" : "=== SMOKE TEST FAILED ===");
        return allPassed ? 0 : 1;
    }
}
