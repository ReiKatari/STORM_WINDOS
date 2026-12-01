// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Controls.ApplicationLifetimes;
using Avalonia.Themes.Fluent;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Platform;
using Storm.AuroraFluid.Kit.Services;
using Storm.AuroraFluid.Kit.Themes;
using StormWindos.Core.Localization;
using StormWindos.UI.Common;
using StormWindos.UI.Windows;

namespace StormWindos.UI;

public class StormWindosApp : Application
{
    public override void Initialize()
    {
        Styles.Add(new FluentTheme());
    }

    public override void OnFrameworkInitializationCompleted()
    {
        AuroraIconCatalog.VerifyZeroDuplicates();

        var uiState = StormWindosUiState.Instance;
        string savedTheme = uiState.Settings.Theme;
        if (string.IsNullOrWhiteSpace(savedTheme)) savedTheme = AuroraThemeManager.ThemeMidnight;
        string themeKey = savedTheme.Replace("STORM ", "", StringComparison.OrdinalIgnoreCase).Trim();
        if (string.Equals(themeKey, "AURORA", StringComparison.OrdinalIgnoreCase))
        {
            themeKey = AuroraThemeManager.ThemeStorm;
        }

        AuroraAccentKind? parsedAccent = Enum.TryParse<AuroraAccentKind>(uiState.Settings.AccentName, true, out var acc) ? acc : null;
        AuroraTypographyPreset? parsedTypo = Enum.TryParse<AuroraTypographyPreset>(uiState.Settings.TypographyName, true, out var typ) ? typ : null;

        AuroraThemeManager.Instance.ApplyTheme(themeKey, parsedAccent, parsedTypo);
        AuroraTactileFeedbackService.Instance.Enabled = uiState.Settings.UiTactileAudioEnabled;

        if (!string.IsNullOrWhiteSpace(uiState.Settings.Language))
        {
            WindosLoc.CurrentLanguage = uiState.Settings.Language;
        }

        if (ApplicationLifetime is IClassicDesktopStyleApplicationLifetime desktop)
        {
            var mainWindow = new StormWindosMainWindow();
            desktop.MainWindow = mainWindow;

            string cleanVer = WindosLoc.AppVersion.TrimStart('v', 'V');
            var trayIcon = new TrayIcon { ToolTipText = $"STORM WINDOS {cleanVer}" };
            string iconPath = Path.Combine(AppContext.BaseDirectory, "assets", "AppIcon.ico");
            if (File.Exists(iconPath))
            {
                try { trayIcon.Icon = new WindowIcon(iconPath); } catch { }
            }

            var trayMenu = new NativeMenu();
            trayMenu.Items.Add(new NativeMenuItem($"STORM WINDOS {cleanVer}") { IsEnabled = false });
            var statusItem = new NativeMenuItem(WindosLoc.T("TrayReady")) { IsEnabled = false };
            trayMenu.Items.Add(statusItem);
            trayMenu.Items.Add(new NativeMenuItemSeparator());

            var openItem = new NativeMenuItem(WindosLoc.T("TrayOpenWindow"));
            openItem.Click += (_, _) => AuroraTrayManager.Instance.ShowAndActivate();
            trayMenu.Items.Add(openItem);

            var resumeItem = new NativeMenuItem(WindosLoc.T("TrayContinue"));
            resumeItem.Click += (_, _) =>
            {
                AuroraTrayManager.Instance.ShowAndActivate();
                if (!StormWindosUiState.Instance.IsEmulationActive) StormWindosUiState.Instance.StartEmulation();
                else if (StormWindosUiState.Instance.IsPaused) StormWindosUiState.Instance.TogglePause();
            };
            trayMenu.Items.Add(resumeItem);

            var pauseItem = new NativeMenuItem(WindosLoc.T("TrayPause"));
            pauseItem.Click += (_, _) =>
            {
                if (StormWindosUiState.Instance.IsEmulationActive && !StormWindosUiState.Instance.IsPaused)
                {
                    StormWindosUiState.Instance.TogglePause();
                }
            };
            trayMenu.Items.Add(pauseItem);

            var settingsItem = new NativeMenuItem(WindosLoc.T("TraySettings"));
            settingsItem.Click += (_, _) =>
            {
                AuroraTrayManager.Instance.ShowAndActivate();
                StormWindosUiState.Instance.SetNavSection(NavSectionKind.Settings);
            };
            trayMenu.Items.Add(settingsItem);

            trayMenu.Items.Add(new NativeMenuItemSeparator());
            var exitItem = new NativeMenuItem(WindosLoc.T("TrayExit"));
            exitItem.Click += (_, _) =>
            {
                StormWindosUiState.Instance.StopEmulation();
                AuroraTrayManager.Instance.RequestExit();
            };
            trayMenu.Items.Add(exitItem);
            trayIcon.Menu = trayMenu;

            void RefreshTrayMenu()
            {
                Dispatcher.UIThread.Post(() =>
                {
                    var state = StormWindosUiState.Instance;
                    bool active = state.IsEmulationActive;
                    bool paused = state.IsPaused;

                    if (active && state.SelectedRom != null)
                    {
                        statusItem.Header = paused
                            ? $"{state.SelectedRom.Title} ({WindosLoc.T("MenuPause")})"
                            : state.SelectedRom.Title;
                    }
                    else
                    {
                        statusItem.Header = WindosLoc.T("TrayReady");
                    }

                    openItem.Header = WindosLoc.T("TrayOpenWindow");
                    resumeItem.Header = WindosLoc.T("TrayContinue");
                    resumeItem.IsEnabled = !active || paused || state.SelectedRom != null;
                    pauseItem.Header = WindosLoc.T("TrayPause");
                    pauseItem.IsEnabled = active && !paused;
                    settingsItem.Header = WindosLoc.T("TraySettings");
                    exitItem.Header = WindosLoc.T("TrayExit");
                });
            }

            AuroraLocalizationService.Instance.SetLanguageCode(WindosLoc.CurrentLanguage);
            WindosLoc.LanguageChanged += lang =>
            {
                AuroraLocalizationService.Instance.SetLanguageCode(lang);
                RefreshTrayMenu();
            };
            uiState.EmulationStarted += _ => RefreshTrayMenu();
            uiState.EmulationStopped += RefreshTrayMenu;
            uiState.StateChanged += RefreshTrayMenu;
            RefreshTrayMenu();

            TrayIcon.SetIcons(this, new TrayIcons { trayIcon });
            AuroraTrayManager.Instance.AttachToWindow(
                mainWindow,
                "STORM WINDOS",
                cleanVer,
                trayIcon,
                onShowRequested: () =>
                {
                    StormWindosUiState.Instance.SetHiddenToTray(false);
                    mainWindow.Activate();
                });

            mainWindow.Closing += (_, _) =>
            {
                bool shouldMinimize = StormWindosUiState.Instance.Settings.MinimizeToTrayOnClose;
                if (!AuroraTrayManager.Instance.IsExitRequestedFromTray)
                {
                    if (shouldMinimize)
                    {
                        StormWindosUiState.Instance.SetHiddenToTray(true);
                    }
                    else
                    {
                        Dispatcher.UIThread.Post(() =>
                        {
                            StormWindosUiState.Instance.StopEmulation();
                            AuroraTrayManager.Instance.RequestExit();
                        });
                    }
                }
                else
                {
                    StormWindosUiState.Instance.StopEmulation();
                    StormWindosUiState.Instance.Emulator.Dispose();
                }
            };
        }

        base.OnFrameworkInitializationCompleted();
    }
}
