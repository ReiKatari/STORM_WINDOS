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
        var builder = AppBuilder.Configure<StormWindosApp>()
            .UsePlatformDetect()
            .With(new Win32PlatformOptions
            {
                RenderingMode =
                [
                    Win32RenderingMode.Vulkan,
                    Win32RenderingMode.AngleEgl,
                    Win32RenderingMode.Wgl,
                    Win32RenderingMode.Software
                ],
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
        Console.WriteLine($"=== STORM WINDOS {WindosLoc.AppVersion} SMOKE TEST ===");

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

        // Verify platform detection and native frame rendering with a synthetic MSX ROM
        string tmpDir = Path.Combine(Path.GetTempPath(), $"storm_windos_smoke_{Environment.ProcessId}");
        Directory.CreateDirectory(tmpDir);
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
        try { Directory.Delete(tmpDir, true); } catch { }

        StormWindosPaths.EnsureDirectories();
        string reportPath = Path.Combine(StormWindosPaths.LogsDirectory, "smoke_test_report.json");
        string jsonReport = string.Join(Environment.NewLine, new[]
        {
            "{",
            "  \"app\": \"STORM WINDOS\",",
            $"  \"version\": \"{WindosLoc.AppVersion}\",",
            "  \"avaloniaInitialized\": true,",
            $"  \"mainWindowTitle\": \"{mainWin.Title}\",",
            $"  \"nativeCoreAvailable\": {coreAvail.ToString().ToLowerInvariant()},",
            $"  \"nativeCoreVersion\": \"{coreVer}\",",
            $"  \"detectedMsxPlatform\": {detected},",
            $"  \"msxTest\": {{ \"passed\": {msxOk.ToString().ToLowerInvariant()}, \"width\": {actualW}, \"height\": {actualH} }},",
            $"  \"timestampUtc\": \"{DateTime.UtcNow:O}\"",
            "}"
        });
        File.WriteAllText(reportPath, jsonReport, Encoding.UTF8);

        bool allPassed = windowCreated && coreAvail && detected == (int)WindosPlatform.Msx && msxOk;
        mainWin.Close();
        Console.WriteLine(allPassed ? "=== ALL SMOKE TESTS PASSED (EXIT 0) ===" : "=== SMOKE TEST FAILED ===");
        return allPassed ? 0 : 1;
    }
}
