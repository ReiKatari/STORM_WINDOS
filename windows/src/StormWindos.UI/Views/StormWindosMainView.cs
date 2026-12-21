// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Platform.Storage;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Controls;
using Storm.AuroraFluid.Kit.Platform;
using Storm.AuroraFluid.Kit.Services;
using StormWindos.Core.Configuration;
using StormWindos.Core.Library;
using StormWindos.Core.Localization;
using StormWindos.Core.Native;
using StormWindos.UI.Common;
using StormWindos.UI.Views.Bento;
using StormWindos.UI.Views.Emulation;
using StormWindos.UI.Views.Inspector;
using StormWindos.UI.Views.Modals;
using StormWindos.UI.Views.Navigation;
using StormWindos.UI.Views.Sections;
using StormWindos.UI.Views.Settings;
using StormWindos.UI.Views.Skins;
using StormWindos.UI.Views.StatusBar;
using StormWindos.UI.Views.TitleBar;

namespace StormWindos.UI.Views;

public class StormWindosMainView : Grid
{
    private readonly Window? _hostWindow;
    private readonly CustomTitleBar? _titleBar;
    private readonly Grid _bodyHeaderGrid;
    private readonly Grid _centerGrid;
    private readonly NavRailView _navRail;
    private readonly NavDockView _navDock;
    private readonly BentoWorkspaceView _bentoWorkspace;
    private readonly CatalogView _catalogView;
    private readonly WindosSkinAndOverlayViews _skinsView;
    private readonly AchievementsView _achievementsView;
    private readonly NetplayView _netplayView;
    private readonly PlayerStatsView _playerStatsView;
    private readonly SettingsView _settingsView;
    private readonly RomInspectorPane _inspectorPane;
    private readonly SingleScreenSessionView _emulationView;
    private readonly StormStatusBar _statusBar;
    private readonly DropImportOverlay _dropOverlay;
    private readonly AuroraModalHost _modalHost;
    private readonly StormTvCalibrationBackgroundControl _tvBgControl;
    private StormTvCalibrationFullscreenOverlay? _tvOverlay;
    private readonly Border _topToastBanner;
    private readonly TextBlock _topToastText;
    private long _topToastUntilTickMs;

    private AuroraSearchBox? _searchBox;
    private Button? _fileMenuBtn;
    private Button? _emuMenuBtn;
    private Button? _toolsMenuBtn;
    private Button? _skinsMenuBtn;
    private Button? _configMenuBtn;
    private Button? _helpMenuBtn;
    private TextBlock? _stormTitleText;
    private TextBlock? _gbcaTitleText;
    private TextBlock? _subTitleText;
    private CancellationTokenSource? _updateCheckCts;

    public StormWindosMainView(Window? hostWindow = null, bool includeTitleBar = true)
    {
        _hostWindow = hostWindow;
        ClipToBounds = true;
        Focusable = true;

        int rowOffset = includeTitleBar ? 1 : 0;
        int totalRows = includeTitleBar ? 4 : 3;
        RowDefinitions = includeTitleBar
            ? new RowDefinitions("Auto,Auto,*,Auto")
            : new RowDefinitions("Auto,*,Auto");

        _tvBgControl = new StormTvCalibrationBackgroundControl();
        Children.Add(_tvBgControl);
        Grid.SetRowSpan(_tvBgControl, totalRows);

        if (includeTitleBar)
        {
            _titleBar = new CustomTitleBar(_hostWindow);
            Children.Add(_titleBar);
            Grid.SetRow(_titleBar, 0);
        }

        _bodyHeaderGrid = BuildTopCommandAndHeader();
        Children.Add(_bodyHeaderGrid);
        Grid.SetRow(_bodyHeaderGrid, rowOffset);

        var workspaceGrid = new Grid { ColumnDefinitions = new ColumnDefinitions("Auto,*,Auto") };

        _navRail = new NavRailView();
        workspaceGrid.Children.Add(_navRail);

        _centerGrid = new Grid();
        _bentoWorkspace = new BentoWorkspaceView();
        _catalogView = new CatalogView { IsVisible = false };
        _skinsView = new WindosSkinAndOverlayViews { IsVisible = false };
        _achievementsView = new AchievementsView { IsVisible = false };
        _netplayView = new NetplayView { IsVisible = false };
        _playerStatsView = new PlayerStatsView { IsVisible = false };
        _settingsView = new SettingsView { IsVisible = false };
        _emulationView = new SingleScreenSessionView { IsVisible = false };

        _centerGrid.Children.Add(_bentoWorkspace);
        _centerGrid.Children.Add(_catalogView);
        _centerGrid.Children.Add(_skinsView);
        _centerGrid.Children.Add(_achievementsView);
        _centerGrid.Children.Add(_netplayView);
        _centerGrid.Children.Add(_playerStatsView);
        _centerGrid.Children.Add(_settingsView);
        _centerGrid.Children.Add(_emulationView);
        workspaceGrid.Children.Add(_centerGrid);
        Grid.SetColumn(_centerGrid, 1);

        _inspectorPane = new RomInspectorPane((rom, tab) => ShowRomModal(rom, tab));
        workspaceGrid.Children.Add(_inspectorPane);
        Grid.SetColumn(_inspectorPane, 2);

        Children.Add(workspaceGrid);
        Grid.SetRow(workspaceGrid, rowOffset + 1);

        _navDock = new NavDockView { IsVisible = false };
        Children.Add(_navDock);
        Grid.SetRow(_navDock, rowOffset + 1);

        _statusBar = new StormStatusBar();
        Children.Add(_statusBar);
        Grid.SetRow(_statusBar, rowOffset + 2);

        _dropOverlay = new DropImportOverlay { IsVisible = false };
        Children.Add(_dropOverlay);
        Grid.SetRowSpan(_dropOverlay, totalRows);

        _modalHost = new AuroraModalHost();
        _modalHost.Closed += (_, _) =>
        {
            CancelUpdateCheck();
            if (_emulationView.IsVisible && StormWindosUiState.Instance.IsEmulationActive)
            {
                _emulationView.Focus();
            }
        };
        DetachedFromVisualTree += (_, _) => CancelUpdateCheck();
        Children.Add(_modalHost);
        Grid.SetRowSpan(_modalHost, totalRows);

        _topToastText = new TextBlock
        {
            FontSize = 12,
            FontWeight = FontWeight.Bold,
            Foreground = Brushes.White,
            TextWrapping = TextWrapping.Wrap,
            TextAlignment = TextAlignment.Center
        };
        _topToastBanner = new Border
        {
            IsVisible = false,
            IsHitTestVisible = false,
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Top,
            Margin = new Thickness(0, 48, 0, 0),
            Padding = new Thickness(16, 8),
            CornerRadius = new CornerRadius(12),
            Background = new SolidColorBrush(Color.FromArgb(232, 14, 18, 30)),
            BorderBrush = new SolidColorBrush(Color.Parse("#10B981")),
            BorderThickness = new Thickness(1.2),
            BoxShadow = new BoxShadows(new BoxShadow { Blur = 14, OffsetY = 4, Color = Color.FromArgb(140, 0, 0, 0) }),
            Child = _topToastText
        };
        Children.Add(_topToastBanner);
        Grid.SetRowSpan(_topToastBanner, totalRows);

        StormWindosUiState.Instance.StatusNotification += msg =>
        {
            if (string.IsNullOrWhiteSpace(msg)) return;
            Dispatcher.UIThread.Post(() =>
            {
                _topToastUntilTickMs = Environment.TickCount64 + 3400;
                _topToastText.Text = msg;
                _topToastBanner.IsVisible = true;
                DispatcherTimer.RunOnce(() =>
                {
                    if (Environment.TickCount64 >= _topToastUntilTickMs)
                    {
                        _topToastBanner.IsVisible = false;
                    }
                }, TimeSpan.FromMilliseconds(3500));
            });
        };
        StormWindosUiState.Instance.DeleteRomRequested += ShowDeleteRomConfirmModal;

        DragDrop.SetAllowDrop(this, true);
        AddHandler(DragDrop.DragEnterEvent, (_, _) => _dropOverlay.IsVisible = true);
        AddHandler(DragDrop.DragLeaveEvent, (_, _) => _dropOverlay.IsVisible = false);
        AddHandler(DragDrop.DropEvent, OnDrop);

        KeyDown += OnRootKeyDown;
        StormWindosUiState.Instance.NavSectionChanged += OnNavSectionChanged;
        StormWindosUiState.Instance.SettingsTabRequested += tabIdx =>
        {
            StormWindosUiState.Instance.SetNavSection(NavSectionKind.Settings);
            _settingsView.OpenTab(tabIdx);
        };
        StormWindosUiState.Instance.CatalogUpdatesRequested += () => _catalogView.OpenUpdatesTab();
        StormWindosUiState.Instance.EmulationStarted += _ => SwitchToEmulation(true);
        StormWindosUiState.Instance.EmulationStopped += () => SwitchToEmulation(false);
        StormWindosUiState.Instance.FullscreenChanged += OnFullscreenChanged;
        StormWindosUiState.Instance.UpdateCheckRequested += manual => _ = CheckAndShowUpdateModalAsync(manual);
        StormWindosUiState.Instance.RomModalRequested += ShowRomModal;
        StormWindosUiState.Instance.CoverViewerRequested += ShowCoverViewer;
        WindosLoc.LanguageChanged += _ => Dispatcher.UIThread.Post(ApplyHeaderTextsAndTheme);
        StormWindosUiState.Instance.TvCalibrationChanged += ApplyTvCalibrationBackground;
        StormWindosUiState.Instance.TvCalibrationPreviewRequested += ShowTvCalibrationOverlay;
        StormThemeBrushes.BindTheme(this, () => { ApplyHeaderTextsAndTheme(); ApplyTvCalibrationBackground(); });
        ApplyTvCalibrationBackground();

        _ = ScanLibraryAndCheckGameUpdatesAsync();

        if (StormWindosUiState.Instance.Settings.AutoCheckUpdates)
        {
            DispatcherTimer.RunOnce(() => _ = CheckAndShowUpdateModalAsync(manual: false), TimeSpan.FromMilliseconds(1400));
        }
    }

    private async Task ScanLibraryAndCheckGameUpdatesAsync()
    {
        try
        {
            await StormWindosUiState.Instance.Library.ScanDirectoriesAsync(StormWindosUiState.Instance.Settings.RomDirectories);
            if (StormWindosUiState.Instance.Settings.AutoCheckGameUpdates)
            {
                await StormWindosUiState.Instance.RefreshCatalogAndUpdatesAsync(forceRefresh: false);
            }
        }
        catch
        {
        }
    }

    private Grid BuildTopCommandAndHeader()
    {
        var root = new Grid
        {
            RowDefinitions = new RowDefinitions("Auto,Auto"),
            Margin = new Thickness(0, 0, 0, 4)
        };

        var menuStrip = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 4, Margin = new Thickness(14, 2, 14, 2) };
        _fileMenuBtn = CreateMenuButton(WindosLoc.T("MenuFile"), ShowFileMenu);
        _emuMenuBtn = CreateMenuButton(WindosLoc.T("MenuEmulation"), ShowEmulationMenu);
        _toolsMenuBtn = CreateMenuButton(WindosUiLoc.T("MenuTools"), ShowToolsMenu);
        _skinsMenuBtn = CreateMenuButton(WindosLoc.T("MenuSkins"), _ => StormWindosUiState.Instance.SetNavSection(NavSectionKind.SkinsAndOverlays));
        _configMenuBtn = CreateMenuButton(WindosLoc.T("MenuSettings"), _ => StormWindosUiState.Instance.SetNavSection(NavSectionKind.Settings));
        _helpMenuBtn = CreateMenuButton(WindosLoc.T("MenuHelp"), ShowHelpMenu);

        menuStrip.Children.Add(_fileMenuBtn);
        menuStrip.Children.Add(_emuMenuBtn);
        menuStrip.Children.Add(_toolsMenuBtn);
        menuStrip.Children.Add(_skinsMenuBtn);
        menuStrip.Children.Add(_configMenuBtn);
        menuStrip.Children.Add(_helpMenuBtn);
        root.Children.Add(menuStrip);

        var headerBar = new Grid
        {
            Margin = new Thickness(16, 6, 16, 6),
            ColumnDefinitions = new ColumnDefinitions("Auto,*,Auto")
        };
        var brandStack = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 5, VerticalAlignment = VerticalAlignment.Center };
        _stormTitleText = new TextBlock { Text = "STORM", FontSize = 18, FontWeight = FontWeight.Black, Foreground = StormThemeBrushes.Accent, VerticalAlignment = VerticalAlignment.Center };
        _gbcaTitleText = new TextBlock { Text = "WINDOS", FontSize = 18, FontWeight = FontWeight.Black, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
        _subTitleText = new TextBlock { Text = "- " + WindosLoc.T("AppSubtitle"), FontSize = 12, Foreground = StormThemeBrushes.SecondaryText, VerticalAlignment = VerticalAlignment.Center, Margin = new Thickness(4, 0, 0, 0) };
        brandStack.Children.Add(_stormTitleText);
        brandStack.Children.Add(_gbcaTitleText);
        brandStack.Children.Add(_subTitleText);
        headerBar.Children.Add(brandStack);

        _searchBox = new AuroraSearchBox
        {
            PlaceholderText = WindosLoc.T("SearchLibraryPlaceholder"),
            HotkeyHint = "Ctrl+K",
            MinWidth = 220,
            MaxWidth = 340,
            HorizontalAlignment = HorizontalAlignment.Right,
            VerticalAlignment = VerticalAlignment.Center
        };
        _searchBox.TextChanged += (_, _) => StormWindosUiState.Instance.SetSearchQuery(_searchBox.Text ?? string.Empty);
        headerBar.Children.Add(_searchBox);
        Grid.SetColumn(_searchBox, 2);

        headerBar.PropertyChanged += (_, ch) =>
        {
            if (ch.Property == BoundsProperty && headerBar.Bounds.Width > 0)
            {
                _subTitleText.IsVisible = headerBar.Bounds.Width >= 900;
            }
        };

        root.Children.Add(headerBar);
        Grid.SetRow(headerBar, 1);
        return root;
    }

    private void ApplyHeaderTextsAndTheme()
    {
        var cfgTv = StormWindosUiState.Instance.Settings;
        bool tvActive = cfgTv.TvCalibrationAsBackground && StormTvCalibrationModes.FromId(cfgTv.TvCalibrationMode) != StormTvCalibrationMode.Off;
        _bodyHeaderGrid.Background = tvActive ? Brushes.Transparent : StormThemeBrushes.ChromeSurface;
        if (_stormTitleText != null) _stormTitleText.Foreground = StormThemeBrushes.Accent;
        if (_gbcaTitleText != null) _gbcaTitleText.Foreground = StormThemeBrushes.PrimaryText;
        if (_subTitleText != null)
        {
            _subTitleText.Foreground = StormThemeBrushes.SecondaryText;
            _subTitleText.Text = "- " + WindosLoc.T("AppSubtitle");
        }
        if (_searchBox != null)
        {
            _searchBox.PlaceholderText = WindosLoc.T("SearchLibraryPlaceholder");
        }
        SetMenuText(_fileMenuBtn, WindosLoc.T("MenuFile"));
        SetMenuText(_emuMenuBtn, WindosLoc.T("MenuEmulation"));
        SetMenuText(_toolsMenuBtn, WindosUiLoc.T("MenuTools"));
        SetMenuText(_skinsMenuBtn, WindosLoc.T("MenuSkins"));
        SetMenuText(_configMenuBtn, WindosLoc.T("MenuSettings"));
        SetMenuText(_helpMenuBtn, WindosLoc.T("MenuHelp"));
    }

    private static void SetMenuText(Button? btn, string text)
    {
        if (btn == null) return;
        btn.Resources["ButtonBackgroundPointerOver"] = StormThemeBrushes.HoverSurface;
        btn.Resources["ButtonBackgroundPressed"] = StormThemeBrushes.RowSurface;
        if (btn.Content is TextBlock tb)
        {
            tb.Text = text;
            tb.Foreground = StormThemeBrushes.BodyText;
        }
    }

    private static Button CreateMenuButton(string text, Action<Button> onClick)
    {
        var btn = new Button
        {
            Padding = new Thickness(8, 4),
            Background = Brushes.Transparent,
            BorderThickness = new Thickness(0),
            CornerRadius = new CornerRadius(6),
            Cursor = new Cursor(StandardCursorType.Hand),
            Content = new TextBlock { Text = text, FontSize = 11.5, FontWeight = FontWeight.Medium, Foreground = StormThemeBrushes.BodyText }
        };
        btn.Resources["ButtonBackground"] = Brushes.Transparent;
        btn.Resources["ButtonBackgroundPointerOver"] = StormThemeBrushes.HoverSurface;
        btn.Resources["ButtonBackgroundPressed"] = StormThemeBrushes.RowSurface;
        btn.PointerEntered += (_, _) => btn.Background = StormThemeBrushes.HoverSurface;
        btn.PointerExited += (_, _) => btn.Background = Brushes.Transparent;
        btn.Click += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            onClick(btn);
        };
        return btn;
    }

    private static MenuItem CreateMenuItem(string header, Action action, bool enabled = true)
    {
        var item = new MenuItem { Header = header, IsEnabled = enabled };
        item.Click += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            action();
        };
        return item;
    }

    private void ShowFileMenu(Button anchor)
    {
        var flyout = new MenuFlyout();
        flyout.Items.Add(CreateMenuItem(WindosLoc.T("MenuOpenRom"), () => _ = PickAndOpenRomAsync()));
        flyout.Items.Add(CreateMenuItem(WindosLoc.T("MenuScanFolder"), () => _ = PickAndScanFolderAsync()));
        flyout.Items.Add(CreateMenuItem(WindosLoc.T("MenuRescanLibrary"), () => _ = StormWindosUiState.Instance.Library.ScanDirectoriesAsync(StormWindosUiState.Instance.Settings.RomDirectories)));
        flyout.Items.Add(new Separator());
        flyout.Items.Add(CreateMenuItem(WindosLoc.T("MenuExit"), () => AuroraTrayManager.Instance.RequestExit()));
        flyout.ShowAt(anchor, true);
    }

    private void ShowEmulationMenu(Button anchor)
    {
        bool active = StormWindosUiState.Instance.IsEmulationActive;
        bool paused = StormWindosUiState.Instance.IsPaused;
        var flyout = new MenuFlyout();
        flyout.Items.Add(CreateMenuItem(active ? (paused ? WindosLoc.T("MenuResume") : WindosLoc.T("MenuPause")) : WindosLoc.T("LaunchGame"), () =>
        {
            if (active) StormWindosUiState.Instance.TogglePause();
            else StormWindosUiState.Instance.StartEmulation();
        }));
        flyout.Items.Add(new Separator());
        flyout.Items.Add(CreateMenuItem(WindosLoc.T("MenuReset"), () => StormWindosUiState.Instance.Emulator.Reset(), active));
        flyout.Items.Add(CreateMenuItem(WindosLoc.T("MenuQuickSave"), () => StormWindosUiState.Instance.Emulator.SaveState(0), active));
        flyout.Items.Add(CreateMenuItem(WindosLoc.T("MenuQuickLoad"), () =>
        {
            if (StormWindosUiState.Instance.RetroAchievements.IsFeatureAllowedInCurrentMode("loadstate"))
            {
                StormWindosUiState.Instance.Emulator.LoadState(0);
            }
        }, active));
        flyout.ShowAt(anchor, true);
    }

    private void ShowToolsMenu(Button anchor)
    {
        var flyout = new MenuFlyout();
        flyout.Items.Add(CreateMenuItem(WindosLoc.T("NavCatalog"), () => StormWindosUiState.Instance.SetNavSection(NavSectionKind.Catalog)));
        flyout.Items.Add(CreateMenuItem(WindosLoc.T("NavAchievements"), () => StormWindosUiState.Instance.SetNavSection(NavSectionKind.Achievements)));
        flyout.Items.Add(CreateMenuItem(WindosLoc.T("MenuSkins"), () => StormWindosUiState.Instance.SetNavSection(NavSectionKind.SkinsAndOverlays)));
        flyout.Items.Add(new Separator());
        flyout.Items.Add(CreateMenuItem(WindosLoc.T("MenuCommandPalette"), ShowCommandPalette));
        flyout.ShowAt(anchor, true);
    }

    private void ShowHelpMenu(Button anchor)
    {
        var flyout = new MenuFlyout();
        flyout.Items.Add(CreateMenuItem(WindosLoc.T("MenuCheckUpdates"), () => StormWindosUiState.Instance.RequestUpdateCheck(true)));
        flyout.Items.Add(CreateMenuItem(WindosLoc.T("MenuAbout"), ShowAboutModal));
        flyout.ShowAt(anchor, true);
    }

    private void ShowAboutModal()
    {
        string cleanVer = WindosLoc.AppVersion.TrimStart('v', 'V');
        if (cleanVer == "1.0.0") cleanVer = "1.10.4";

        var card = new AuroraGlassCard { Width = 500, Padding = new Thickness(22), SpotlightEnabled = true };
        var sp = new StackPanel { Spacing = 10 };
        sp.Children.Add(new TextBlock { Text = $"STORM WINDOS {cleanVer}", FontSize = 18, FontWeight = FontWeight.Black, Foreground = StormThemeBrushes.Accent });
        sp.Children.Add(new TextBlock { Text = WindosLoc.T("AppSubtitle"), FontSize = 12.5, Foreground = StormThemeBrushes.PrimaryText, TextWrapping = TextWrapping.Wrap });
        sp.Children.Add(new TextBlock { Text = WindosLoc.Format("MainCoresVersionFmt", NativeCoreBindings.GetVersionString()), FontSize = 11.5, Foreground = StormThemeBrushes.SecondaryText, TextWrapping = TextWrapping.Wrap });
        sp.Children.Add(new TextBlock { Text = WindosLoc.T("AboutOpenSourceDesc"), FontSize = 11.5, Foreground = StormThemeBrushes.BodyText, TextWrapping = TextWrapping.Wrap });

        sp.Children.Add(new TextBlock
        {
            Text = WindosUiLoc.T("AboutCreditsTitle"),
            FontSize = 13,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.Accent,
            Margin = new Thickness(0, 4, 0, 0)
        });
        var creditsScroll = new ScrollViewer
        {
            MaxHeight = 160,
            Content = new TextBlock
            {
                Text = WindosUiLoc.T("AboutCreditsBody"),
                FontSize = 11,
                LineHeight = 16,
                Foreground = StormThemeBrushes.SecondaryText,
                TextWrapping = TextWrapping.Wrap
            }
        };
        sp.Children.Add(creditsScroll);

        var linkRow = new WrapPanel { Orientation = Orientation.Horizontal };
        void AddLink(string title, string url)
        {
            var lb = new AuroraVolumetricButton { Height = 28, Padding = new Thickness(10, 0), Margin = new Thickness(0, 0, 8, 4) };
            lb.Content = new TextBlock { Text = title, FontSize = 11, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.Accent, VerticalAlignment = VerticalAlignment.Center };
            lb.Click += (_, _) => { try { System.Diagnostics.Process.Start(new System.Diagnostics.ProcessStartInfo(url) { UseShellExecute = true }); } catch { } };
            linkRow.Children.Add(lb);
        }
        AddLink(WindosLoc.T("PrivacyPolicyLink"), "https://github.com/ReiKatari/STORM_WINDOS/blob/main/PRIVACY_POLICY.md");
        AddLink(WindosLoc.T("ThirdPartyLicensesLink"), "https://github.com/ReiKatari/STORM_WINDOS/blob/main/THIRD_PARTY_LICENSES.md");
        sp.Children.Add(linkRow);

        var closeBtn = new AuroraVolumetricButton { Height = 32, Width = 140, HorizontalAlignment = HorizontalAlignment.Right };
        closeBtn.Content = new TextBlock { Text = WindosLoc.T("ActionClose"), FontWeight = FontWeight.SemiBold, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        closeBtn.Click += (_, _) => _modalHost.Dismiss();
        sp.Children.Add(closeBtn);
        card.Content = sp;
        _modalHost.Show(card);
    }

    private async Task PickAndOpenRomAsync()
    {
        var top = TopLevel.GetTopLevel(this);
        if (top?.StorageProvider == null) return;
        var files = await top.StorageProvider.OpenFilePickerAsync(new FilePickerOpenOptions
        {
            Title = WindosLoc.T("MenuOpenRom"),
            AllowMultiple = false,
            FileTypeFilter =
            [
                new FilePickerFileType(WindosUiLoc.T("DialogWindosRomFilter")) { Patterns = WindosUiLoc.AllSupportedRomPatterns },
                FilePickerFileTypes.All
            ]
        });
        string? path = files.Count > 0 ? files[0].TryGetLocalPath() : null;
        if (!string.IsNullOrWhiteSpace(path) && File.Exists(path))
        {
            StormWindosUiState.Instance.StartRomFromPath(path);
        }
    }

    private async Task PickAndScanFolderAsync()
    {
        var top = TopLevel.GetTopLevel(this);
        if (top?.StorageProvider == null) return;
        var folders = await top.StorageProvider.OpenFolderPickerAsync(new FolderPickerOpenOptions { Title = WindosLoc.T("MenuScanFolder"), AllowMultiple = false });
        string? folder = folders.Count > 0 ? folders[0].TryGetLocalPath() : null;
        if (!string.IsNullOrWhiteSpace(folder) && Directory.Exists(folder))
        {
            if (!StormWindosUiState.Instance.Settings.RomDirectories.Contains(folder, StringComparer.OrdinalIgnoreCase))
            {
                StormWindosUiState.Instance.Settings.RomDirectories.Add(folder);
                StormWindosUiState.Instance.SaveSettings();
            }
            await StormWindosUiState.Instance.Library.ScanDirectoriesAsync(StormWindosUiState.Instance.Settings.RomDirectories);
        }
    }

    private void CancelUpdateCheck()
    {
        var cts = _updateCheckCts;
        _updateCheckCts = null;
        if (cts != null)
        {
            try { cts.Cancel(); } catch (ObjectDisposedException) { }
            cts.Dispose();
        }
    }

    private async Task CheckAndShowUpdateModalAsync(bool manual)
    {
        CancelUpdateCheck();
        var cts = new CancellationTokenSource();
        _updateCheckCts = cts;
        var ct = cts.Token;

        StormUpdateModal? modal = null;
        if (manual)
        {
            modal = new StormUpdateModal(StormUpdateModal.UpdateModalMode.Checking, onRetry: () => _ = CheckAndShowUpdateModalAsync(true));
            modal.CloseRequested += () => _modalHost.Dismiss();
            _modalHost.Show(modal);
        }

        try
        {
            string verRaw = WindosLoc.AppVersion.TrimStart('v', 'V');
            if (verRaw == "1.0.0") verRaw = "1.10.4";
            var curVer = AuroraDualMirrorUpdater.TryParseSemanticVersion(verRaw, out var parsed) ? parsed : new Version(1, 1, 0);
            var updater = new AuroraDualMirrorUpdater();
            var res = await updater.CheckStormWindosUpdateAsync(curVer, StormWindosUiState.Instance.Settings.DefaultUpdateSource, ct);
            if (ct.IsCancellationRequested) return;

            await Dispatcher.UIThread.InvokeAsync(() =>
            {
                if (ct.IsCancellationRequested) return;

                if (res.IsUpdateAvailable)
                {
                    string cleanNew = res.LatestVersion.ToString().TrimStart('v', 'V');
                    if (!manual && string.Equals(StormWindosUiState.Instance.Settings.SkippedUpdateVersion, cleanNew, StringComparison.OrdinalIgnoreCase))
                    {
                        return;
                    }
                    AuroraTactileFeedbackService.Instance.PlayAchievementChime();
                    if (modal == null)
                    {
                        modal = new StormUpdateModal(StormUpdateModal.UpdateModalMode.UpdateAvailable, res, onRetry: () => _ = CheckAndShowUpdateModalAsync(true));
                        modal.CloseRequested += () => _modalHost.Dismiss();
                        _modalHost.Show(modal);
                    }
                    else if (_modalHost.IsOpen && ReferenceEquals(_modalHost.Content, modal))
                    {
                        modal.UpdateState(StormUpdateModal.UpdateModalMode.UpdateAvailable, res);
                    }
                }
                else if (manual && modal != null && _modalHost.IsOpen && ReferenceEquals(_modalHost.Content, modal))
                {
                    modal.UpdateState(res.CheckSucceeded ? StormUpdateModal.UpdateModalMode.UpToDate : StormUpdateModal.UpdateModalMode.Error, res);
                }
            });
        }
        catch (OperationCanceledException)
        {
        }
        catch (Exception ex)
        {
            if (ct.IsCancellationRequested) return;
            if (manual && modal != null)
            {
                var curVer = new Version(1, 1, 0);
                await Dispatcher.UIThread.InvokeAsync(() =>
                {
                    if (!ct.IsCancellationRequested && _modalHost.IsOpen && ReferenceEquals(_modalHost.Content, modal))
                    {
                        modal.UpdateState(StormUpdateModal.UpdateModalMode.Error, new AuroraUpdateCheckResult(false, curVer, curVer, string.Empty, string.Empty, null, "None", CheckSucceeded: false, ErrorMessage: ex.Message));
                    }
                });
            }
        }
        finally
        {
            if (ReferenceEquals(_updateCheckCts, cts))
            {
                _updateCheckCts = null;
            }
            cts.Dispose();
        }
    }

    private void ShowCommandPalette()
    {
        var palette = new CommandPaletteModal();
        palette.CloseRequested += () => _modalHost.Dismiss();
        _modalHost.Show(palette);
    }

    private void ShowRomModal(WindosRomRecord rom, int tabIdx)
    {
        var modal = new RomDetailsModal(rom, tabIdx);
        modal.CloseRequested += () => _modalHost.Dismiss();
        _modalHost.Show(modal);
    }

    private void ShowCoverViewer(WindosRomRecord rom)
    {
        var viewer = new CoverViewerModal(rom);
        viewer.CloseRequested += () => _modalHost.Dismiss();
        _modalHost.Show(viewer);
    }

    private void ShowDeleteRomConfirmModal(WindosRomRecord rom)
    {
        if (rom == null || rom.IsCloudSgw) return;
        var card = new AuroraGlassCard { Width = 440, Padding = new Thickness(20), SpotlightEnabled = true };
        var sp = new StackPanel { Spacing = 12 };
        sp.Children.Add(new TextBlock
        {
            Text = WindosUiLoc.T("DeleteGameConfirmTitle"),
            FontSize = 16,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.PrimaryText,
            TextWrapping = TextWrapping.Wrap
        });
        sp.Children.Add(new TextBlock
        {
            Text = WindosUiLoc.Format("DeleteGameConfirmMsgFmt", rom.GetDisplayTitle(), rom.FileName),
            FontSize = 12.5,
            Foreground = StormThemeBrushes.BodyText,
            TextWrapping = TextWrapping.Wrap
        });
        var btns = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 10, HorizontalAlignment = HorizontalAlignment.Right };
        var cancelBtn = new AuroraVolumetricButton { Height = 34, MinWidth = 105, Padding = new Thickness(14, 0) };
        cancelBtn.Content = new TextBlock { Text = WindosLoc.T("ActionCancel"), FontWeight = FontWeight.SemiBold, VerticalAlignment = VerticalAlignment.Center, HorizontalAlignment = HorizontalAlignment.Center };
        cancelBtn.Click += (_, _) => _modalHost.Dismiss();
        var confirmBtn = new AuroraVolumetricButton { IsHero = true, Height = 34, MinWidth = 115, Padding = new Thickness(14, 0) };
        confirmBtn.Content = new TextBlock { Text = WindosUiLoc.T("DeleteGameAction"), FontWeight = FontWeight.Bold, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center, HorizontalAlignment = HorizontalAlignment.Center };
        confirmBtn.Click += (_, _) =>
        {
            _modalHost.Dismiss();
            bool ok = StormWindosUiState.Instance.DeleteLocalRom(rom);
            StormWindosUiState.Instance.NotifyStatus(ok
                ? WindosUiLoc.Format("DeleteGameOkFmt", rom.GetDisplayTitle())
                : WindosUiLoc.T("DeleteGameFail"));
        };
        btns.Children.Add(cancelBtn);
        btns.Children.Add(confirmBtn);
        sp.Children.Add(btns);
        card.Content = sp;
        _modalHost.Show(card);
    }

    private void OnNavSectionChanged(NavSectionKind section)
    {
        if (StormWindosUiState.Instance.IsEmulationActive) return;
        _bentoWorkspace.IsVisible = section is NavSectionKind.Library or NavSectionKind.Favorites or NavSectionKind.Recent;
        _catalogView.IsVisible = section == NavSectionKind.Catalog;
        _skinsView.IsVisible = section == NavSectionKind.SkinsAndOverlays;
        _achievementsView.IsVisible = section == NavSectionKind.Achievements;
        _netplayView.IsVisible = section == NavSectionKind.Netplay;
        _playerStatsView.IsVisible = section == NavSectionKind.PlayerStats;
        if (_playerStatsView.IsVisible) _playerStatsView.Refresh();
        _settingsView.IsVisible = section == NavSectionKind.Settings;
        if (_catalogView.IsVisible) _ = _catalogView.EnsureLoadedAsync();
        if (_skinsView.IsVisible) _skinsView.RefreshBody();
        if (_achievementsView.IsVisible) _achievementsView.RefreshData();
        UpdateResponsiveChrome();
    }

    private void SwitchToEmulation(bool active)
    {
        var sec = StormWindosUiState.Instance.ActiveNavSection;
        _emulationView.IsVisible = active;
        _bodyHeaderGrid.IsVisible = !active;
        _bentoWorkspace.IsVisible = !active && sec is NavSectionKind.Library or NavSectionKind.Favorites or NavSectionKind.Recent;
        _catalogView.IsVisible = !active && sec == NavSectionKind.Catalog;
        _skinsView.IsVisible = !active && sec == NavSectionKind.SkinsAndOverlays;
        _achievementsView.IsVisible = !active && sec == NavSectionKind.Achievements;
        _netplayView.IsVisible = !active && sec == NavSectionKind.Netplay;
        _playerStatsView.IsVisible = !active && sec == NavSectionKind.PlayerStats;
        _settingsView.IsVisible = !active && sec == NavSectionKind.Settings;
        UpdateResponsiveChrome();
        if (active) _emulationView.Focus();
    }

    private void OnFullscreenChanged(bool isFullscreen)
    {
        if (_titleBar != null) _titleBar.IsVisible = !isFullscreen;
        _statusBar.IsVisible = !isFullscreen;
        if (!isFullscreen)
        {
            _bodyHeaderGrid.IsVisible = !StormWindosUiState.Instance.IsEmulationActive;
            UpdateResponsiveChrome();
        }
    }

    private void UpdateResponsiveChrome()
    {
        double w = Bounds.Width;
        if (w <= 0) return;
        bool emulating = StormWindosUiState.Instance.IsEmulationActive;
        bool isDesktop = w >= 840;
        bool isLibrarySection = StormWindosUiState.Instance.ActiveNavSection is NavSectionKind.Library or NavSectionKind.Favorites or NavSectionKind.Recent;
        _navRail.IsVisible = !emulating && isDesktop;
        _navDock.IsVisible = !emulating && !isDesktop;
        _inspectorPane.IsVisible = !emulating && isDesktop && w >= 1120 && isLibrarySection;
        _centerGrid.Margin = new Thickness(0);
    }

    public bool TryDismissOpenModal()
    {
        if (!_modalHost.IsOpen) return false;
        if (_modalHost.Content is StormUpdateModal upd) upd.RequestSafeClose();
        else _modalHost.Dismiss();
        return true;
    }

    protected override void OnPropertyChanged(AvaloniaPropertyChangedEventArgs change)
    {
        base.OnPropertyChanged(change);
        if (change.Property == BoundsProperty) UpdateResponsiveChrome();
    }

    private void OnRootKeyDown(object? sender, KeyEventArgs e)
    {
        if (e.Key == Key.K && (e.KeyModifiers & KeyModifiers.Control) != 0)
        {
            ShowCommandPalette();
            e.Handled = true;
            return;
        }
        if (e.Key == Key.F && (e.KeyModifiers & KeyModifiers.Control) != 0)
        {
            if (_settingsView.IsVisible)
            {
                _settingsView.FocusSearchBox();
            }
            else
            {
                _searchBox?.Focus();
            }
            e.Handled = true;
            return;
        }
        if (e.Key == Key.Escape && TryDismissOpenModal())
        {
            e.Handled = true;
        }
    }

    private void OnDrop(object? sender, DragEventArgs e)
    {
        _dropOverlay.IsVisible = false;
        var files = e.DataTransfer?.TryGetFiles();
        if (files == null) return;

        foreach (var item in files)
        {
            string? path = item.TryGetLocalPath();
            if (string.IsNullOrWhiteSpace(path)) continue;
            if (Directory.Exists(path))
            {
                _ = StormWindosUiState.Instance.Library.ScanDirectoriesAsync([path]);
            }
            else if (File.Exists(path) && WindosRomLibrary.IsSupportedRomExtension(path))
            {
                StormWindosUiState.Instance.StartRomFromPath(path);
                break;
            }
        }
    }

    private void ApplyTvCalibrationBackground()
    {
        var s = StormWindosUiState.Instance.Settings;
        bool active = s.TvCalibrationAsBackground && StormTvCalibrationModes.FromId(s.TvCalibrationMode) != StormTvCalibrationMode.Off;
        _tvBgControl.Configure(s.TvCalibrationMode, active, StormThemeBrushes.IsDark);
        _bodyHeaderGrid.Background = active ? Brushes.Transparent : StormThemeBrushes.ChromeSurface;
    }

    private void ShowTvCalibrationOverlay()
    {
        if (_tvOverlay != null)
        {
            Children.Remove(_tvOverlay);
            _tvOverlay = null;
        }
        var s = StormWindosUiState.Instance.Settings;
        string toggleLbl = WindosLoc.T("TvCalUseAsBackground");
        _tvOverlay = new StormTvCalibrationFullscreenOverlay(
            s.TvCalibrationMode,
            s.TvCalibrationAsBackground,
            StormThemeBrushes.IsDark,
            toggleLbl,
            (modeId, bgEnabled) =>
            {
                s.TvCalibrationMode = modeId;
                s.TvCalibrationAsBackground = bgEnabled;
                StormWindosUiState.Instance.SaveSettings();
                StormWindosUiState.Instance.NotifyTvCalibrationChanged();
            },
            () =>
            {
                if (_tvOverlay != null)
                {
                    Children.Remove(_tvOverlay);
                    _tvOverlay = null;
                }
            });
        Children.Add(_tvOverlay);
        Grid.SetRowSpan(_tvOverlay, RowDefinitions.Count);
        _tvOverlay.Focus();
    }
}
