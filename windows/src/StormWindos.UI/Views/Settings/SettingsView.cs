// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Diagnostics;
using Avalonia;
using Avalonia.Controls;
using Avalonia.Controls.Primitives;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Platform.Storage;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Controls;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Services;
using Storm.AuroraFluid.Kit.Themes;
using StormWindos.Core.Configuration;
using StormWindos.Core.Engine;
using StormWindos.Core.Localization;
using StormWindos.Core.Native;
using StormWindos.Core.Paths;
using StormWindos.UI.Common;
using StormWindos.UI.Views.Emulation;

namespace StormWindos.UI.Views.Settings;

/// <summary>
/// Full Settings View covering STORM CORE, STORM COMPILER, 6 OS Disks, Video &amp; Monitor Phosphor, Audio Mixer and Input.
/// Video (7-mode Color Correction + CRT Monitor Phosphor + Forte VFX1 VR + Filters),
/// Audio (48kHz + High-Pass + Hermite + DRC + 6-Channel Mixer),
/// Per-System 3D Skins & Overlays (50 Skins, 21 Systems), Input (Keyboard with 3D keycaps + XInput),
/// RetroAchievements, and 9 STORM Themes / 13 Accents / 10 Fonts / 12 Languages / Multi-Mirror Updater.
/// </summary>
public class SettingsView : Grid
{
    private readonly AuroraSearchBox _searchBox;
    private readonly ScrollViewer _tabsScroll;
    private readonly StackPanel _tabsRail;
    private readonly AuroraGlassCard _glassCard;
    private readonly ContentControl _contentPresenter;
    private readonly TextBlock _savedFeedbackText;
    private readonly TextBlock _savePillLabel;
    private readonly DispatcherTimer _saveDebounceTimer;
    private readonly List<(int Index, AuroraIconKind Icon, string Title, Border Button)> _tabButtons = [];

    private int _activeTabIndex;
    private string _filterQuery = string.Empty;
    private string? _listeningActionKey;
    private bool _pendingDebouncedBanner;
    private bool _isCompactLayout;
    private bool _isWideInputCols = true;
    private string _lastRefreshSignature = string.Empty;
    private UniformGrid? _inputBindingsGrid;

    private StormLinkMode _mpSelectedMode = StormLinkMode.LanHost;
    private readonly List<GbcaLanRoomInfo> _discoveredRooms = [];
    private string _mpFeedback = string.Empty;
    private bool _pendingHardcoreConfirm;
    private bool _fsr3BlockedNotice;
    private TextBlock? _videoRendererTitle;
    private ScrollViewer? _activeTabScroll;

    public SettingsView()
    {
        Focusable = true;
        Margin = new Thickness(16, 8, 16, 12);
        RowDefinitions = new RowDefinitions("Auto,*");
        ColumnDefinitions = new ColumnDefinitions("200,*");

        _saveDebounceTimer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(250) };
        _saveDebounceTimer.Tick += (_, _) =>
        {
            _saveDebounceTimer.Stop();
            CommitSave(_pendingDebouncedBanner);
            _pendingDebouncedBanner = false;
        };

        var topHeader = new Grid
        {
            ColumnDefinitions = new ColumnDefinitions("*,Auto"),
            Margin = new Thickness(0, 0, 0, 10)
        };

        _searchBox = new AuroraSearchBox
        {
            PlaceholderText = WindosLoc.T("SearchSettingsPlaceholder"),
            HotkeyHint = "Ctrl+F",
            Height = 36,
            MaxWidth = 360,
            HorizontalAlignment = HorizontalAlignment.Stretch,
            Margin = new Thickness(0, 0, 14, 0)
        };
        _searchBox.TextChanged += (_, _) =>
        {
            _filterQuery = _searchBox.Text ?? string.Empty;
            LoadTab(_activeTabIndex);
        };
        topHeader.Children.Add(_searchBox);

        var topRight = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 12,
            HorizontalAlignment = HorizontalAlignment.Right,
            VerticalAlignment = VerticalAlignment.Center
        };
        _savedFeedbackText = new TextBlock
        {
            Text = string.Empty,
            FontSize = 11.5,
            FontWeight = FontWeight.SemiBold,
            Foreground = GetSuccessTextBrush(),
            VerticalAlignment = VerticalAlignment.Center,
            IsVisible = false
        };
        topRight.Children.Add(_savedFeedbackText);

        var savePill = new Border
        {
            Height = 36,
            CornerRadius = new CornerRadius(8),
            Background = new SolidColorBrush(Color.FromArgb(40, 16, 185, 129)),
            BorderBrush = new SolidColorBrush(Color.Parse("#10B981")),
            BorderThickness = new Thickness(1),
            Padding = new Thickness(14, 0),
            Cursor = new Cursor(StandardCursorType.Hand)
        };
        var spStack = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 6, VerticalAlignment = VerticalAlignment.Center };
        spStack.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.CheckSuccess, Size = 14, VerticalAlignment = VerticalAlignment.Center });
        _savePillLabel = new TextBlock
        {
            Text = WindosLoc.T("SaveSettingsBtn"),
            FontSize = 11.5,
            FontWeight = FontWeight.Bold,
            Foreground = GetSuccessTextBrush(),
            VerticalAlignment = VerticalAlignment.Center
        };
        spStack.Children.Add(_savePillLabel);
        savePill.Child = spStack;
        savePill.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayAchievementChime();
            CommitSave(showBanner: true);
        };
        StormTooltipHelper.SetTip(savePill, WindosLoc.T("SaveSettingsBtn"));
        topRight.Children.Add(savePill);
        topHeader.Children.Add(topRight);
        Grid.SetColumn(topRight, 1);

        Children.Add(topHeader);
        Grid.SetColumnSpan(topHeader, 2);

        _tabsScroll = new ScrollViewer
        {
            Padding = new Thickness(0, 0, 10, 0),
            HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled,
            VerticalScrollBarVisibility = ScrollBarVisibility.Auto
        };
        _tabsRail = new StackPanel { Spacing = 4, Orientation = Orientation.Vertical };
        AddTabHeader(0, AuroraIconKind.SettingsCore, "TabCoreOpt");
        AddTabHeader(1, AuroraIconKind.ShaderPrism, "TabVideo");
        AddTabHeader(2, AuroraIconKind.RomCartridge, "TabCoversBadges");
        AddTabHeader(3, AuroraIconKind.SyncDevices, "TabMultiplayer");
        AddTabHeader(4, AuroraIconKind.AudioWaveDsp, "TabAudio");
        AddTabHeader(5, AuroraIconKind.DualScreenLayout, "TabSkins");
        AddTabHeader(6, AuroraIconKind.GamepadController, "TabInput");
        AddTabHeader(7, AuroraIconKind.TrophyCrown, "TabRA");
        AddTabHeader(8, AuroraIconKind.ThemePalette, "TabThemes");
        _tabsScroll.Content = _tabsRail;
        Children.Add(_tabsScroll);
        Grid.SetRow(_tabsScroll, 1);

        _glassCard = new AuroraGlassCard { SpotlightEnabled = true, Margin = new Thickness(6, 0, 0, 0) };
        _contentPresenter = new ContentControl();
        _glassCard.Content = _contentPresenter;
        Children.Add(_glassCard);
        Grid.SetRow(_glassCard, 1);
        Grid.SetColumn(_glassCard, 1);

        KeyDown += OnKeyCaptureKeyDown;
        SizeChanged += (_, e) => UpdateResponsiveLayout(e.NewSize.Width);
        WindosLoc.LanguageChanged += _ => Dispatcher.UIThread.Post(() => RefreshTabLabelsAndContent(force: false));
        StormThemeBrushes.BindTheme(this, () => RefreshTabLabelsAndContent(force: false));
        SkiaLcdViewportControl.RendererInfoDetected += info =>
        {
            if (_videoRendererTitle != null)
            {
                _videoRendererTitle.Text = $"{WindosLoc.T("GpuRendererLabel")} {info}";
            }
        };
    }

    private static IBrush GetSuccessTextBrush()
        => new SolidColorBrush(StormThemeBrushes.IsDark ? Color.Parse("#34D399") : Color.Parse("#047857"));

    private static IBrush GetDangerTextBrush()
        => new SolidColorBrush(StormThemeBrushes.IsDark ? Color.Parse("#F87171") : Color.Parse("#DC2626"));

    private static IBrush GetWarningTextBrush()
        => new SolidColorBrush(StormThemeBrushes.IsDark ? Color.Parse("#FBBF24") : Color.Parse("#B45309"));

    private void UpdateResponsiveLayout(double width)
    {
        if (width <= 0) return;

        bool compact = width < 960;
        if (compact != _isCompactLayout)
        {
            _isCompactLayout = compact;
            if (compact)
            {
                RowDefinitions = new RowDefinitions("Auto,Auto,*");
                ColumnDefinitions = new ColumnDefinitions("*,Auto");
                _tabsRail.Orientation = Orientation.Vertical;
                _tabsRail.Spacing = 6;
                _tabsScroll.Padding = new Thickness(0, 0, 0, 8);
                _tabsScroll.MaxHeight = 168;
                _tabsScroll.HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled;
                _tabsScroll.VerticalScrollBarVisibility = ScrollBarVisibility.Auto;
                Grid.SetRow(_tabsScroll, 1);
                Grid.SetColumn(_tabsScroll, 0);
                Grid.SetColumnSpan(_tabsScroll, 2);

                _glassCard.Margin = new Thickness(0, 4, 0, 0);
                Grid.SetRow(_glassCard, 2);
                Grid.SetColumn(_glassCard, 0);
                Grid.SetColumnSpan(_glassCard, 2);
            }
            else
            {
                RowDefinitions = new RowDefinitions("Auto,*");
                ColumnDefinitions = new ColumnDefinitions("200,*");
                _tabsRail.Orientation = Orientation.Vertical;
                _tabsRail.Spacing = 4;
                _tabsScroll.Padding = new Thickness(0, 0, 10, 0);
                _tabsScroll.MaxHeight = double.PositiveInfinity;
                _tabsScroll.HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled;
                _tabsScroll.VerticalScrollBarVisibility = ScrollBarVisibility.Auto;
                Grid.SetRow(_tabsScroll, 1);
                Grid.SetColumn(_tabsScroll, 0);
                Grid.SetColumnSpan(_tabsScroll, 1);

                _glassCard.Margin = new Thickness(6, 0, 0, 0);
                Grid.SetRow(_glassCard, 1);
                Grid.SetColumn(_glassCard, 1);
                Grid.SetColumnSpan(_glassCard, 1);
            }
        }

        bool wideInput = width >= 900;
        if (wideInput != _isWideInputCols)
        {
            _isWideInputCols = wideInput;
            if (_inputBindingsGrid != null)
            {
                _inputBindingsGrid.Columns = wideInput ? 2 : 1;
            }
        }
    }

    private void CommitSave(bool showBanner = false)
    {
        _saveDebounceTimer.Stop();
        _pendingDebouncedBanner = false;
        StormWindosUiState.Instance.SaveSettings(showBanner);
        _savedFeedbackText.Foreground = GetSuccessTextBrush();
        _savedFeedbackText.Text = WindosLoc.T("SettingsSavedMsg");
        _savedFeedbackText.IsVisible = true;
        DispatcherTimer.RunOnce(() => _savedFeedbackText.IsVisible = false, TimeSpan.FromSeconds(2));
    }

    private void ScheduleDebouncedSave(bool showBanner = false)
    {
        _pendingDebouncedBanner = _pendingDebouncedBanner || showBanner;
        _saveDebounceTimer.Stop();
        _saveDebounceTimer.Start();
    }

    private void RefreshTabLabelsAndContent(bool force)
    {
        var theme = AuroraThemeManager.Instance.CurrentTheme;
        string signature = $"{theme.Id}|{AuroraThemeManager.Instance.CurrentAccentOverride}|{AuroraThemeManager.Instance.CurrentTypography}|{WindosLoc.CurrentLanguage}";
        if (!force && string.Equals(_lastRefreshSignature, signature, StringComparison.Ordinal))
        {
            return;
        }
        _lastRefreshSignature = signature;

        _searchBox.PlaceholderText = WindosLoc.T("SearchSettingsPlaceholder");
        _savePillLabel.Text = WindosLoc.T("SaveSettingsBtn");
        _savePillLabel.Foreground = GetSuccessTextBrush();
        _savedFeedbackText.Foreground = GetSuccessTextBrush();

        foreach (var item in _tabButtons)
        {
            if (item.Button.Child is Grid g && g.Children.Count > 1 && g.Children[1] is TextBlock tb)
            {
                tb.Text = WindosLoc.T(item.Title);
            }
        }
        LoadTab(_activeTabIndex, preserveScroll: true);
    }

    public void FocusSearchBox() => _searchBox.Focus();

    public void OpenTab(int index)
    {
        if (index is < 0 or > 8) return;
        _fsr3BlockedNotice = false;
        LoadTab(index, preserveScroll: false);
    }

    private void ReloadActiveTabPreservingScroll()
    {
        LoadTab(_activeTabIndex, preserveScroll: true);
    }

    private void AddTabHeader(int idx, AuroraIconKind icon, string title)
    {
        var btn = new Border
        {
            Height = 42,
            CornerRadius = new CornerRadius(10),
            Padding = new Thickness(10, 0),
            Background = Brushes.Transparent,
            Cursor = new Cursor(StandardCursorType.Hand)
        };
        var row = new Grid { ColumnDefinitions = new ColumnDefinitions("Auto,*") };
        row.Children.Add(new AuroraVectorIcon { Kind = icon, Size = 18, VerticalAlignment = VerticalAlignment.Center, Margin = new Thickness(0, 0, 10, 0) });
        var tb = new TextBlock { Text = WindosLoc.T(title), FontSize = 12, FontWeight = FontWeight.Medium, VerticalAlignment = VerticalAlignment.Center, TextTrimming = TextTrimming.CharacterEllipsis };
        row.Children.Add(tb);
        Grid.SetColumn(tb, 1);
        btn.Child = row;
        btn.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            if (_saveDebounceTimer.IsEnabled)
            {
                CommitSave(false);
            }
            LoadTab(idx);
        };
        StormTooltipHelper.SetTip(btn, WindosLoc.T(title));
        _tabsRail.Children.Add(btn);
        _tabButtons.Add((idx, icon, title, btn));
    }

    private void LoadTab(int index, bool preserveScroll = false)
    {
        Vector savedOffset = preserveScroll && _activeTabScroll != null ? _activeTabScroll.Offset : default;
        _activeTabIndex = index;
        _inputBindingsGrid = null;
        var primary = StormThemeBrushes.AccentPrimaryColor;

        foreach (var item in _tabButtons)
        {
            bool sel = item.Index == index;
            item.Button.Background = sel ? new SolidColorBrush(Color.FromArgb(50, primary.R, primary.G, primary.B)) : Brushes.Transparent;
            item.Button.BorderBrush = sel ? new SolidColorBrush(primary) : Brushes.Transparent;
            item.Button.BorderThickness = new Thickness(sel ? 1 : 0);
            if (item.Button.Child is Grid g && g.Children.Count > 1 && g.Children[1] is TextBlock tb)
            {
                tb.Foreground = sel ? StormThemeBrushes.PrimaryText : StormThemeBrushes.SecondaryText;
            }
        }

        var scroll = new ScrollViewer { Padding = new Thickness(18, 16, 22, 16), HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled };
        _activeTabScroll = scroll;
        var container = new StackPanel { Spacing = 12 };
        string q = _filterQuery.Trim();

        if (q.Length >= 2)
        {
            var all = new StackPanel { Spacing = 12 };
            BuildCoreTab(all);
            BuildVideoTab(all);
            BuildCoversBadgesTab(all);
            BuildMultiplayerTab(all);
            BuildAudioTab(all);
            BuildSkinsSummaryTab(all);
            BuildInputTab(all);
            BuildRaTab(all);
            BuildThemesTab(all);
            foreach (var c in all.Children.ToList())
            {
                if (ControlContainsText(c, q))
                {
                    all.Children.Remove(c);
                    container.Children.Add(c);
                }
            }
            if (container.Children.Count == 0)
            {
                container.Children.Add(new TextBlock { Text = WindosLoc.Format("SetSearchNotFoundFmt", q), FontSize = 12, Foreground = StormThemeBrushes.SecondaryText });
            }
        }
        else
        {
            switch (index)
            {
                case 0: BuildCoreTab(container); break;
                case 1: BuildVideoTab(container); break;
                case 2: BuildCoversBadgesTab(container); break;
                case 3: BuildMultiplayerTab(container); break;
                case 4: BuildAudioTab(container); break;
                case 5: BuildSkinsSummaryTab(container); break;
                case 6: BuildInputTab(container); break;
                case 7: BuildRaTab(container); break;
                case 8: BuildThemesTab(container); break;
            }
        }

        scroll.Content = container;
        _contentPresenter.Content = scroll;
        if (preserveScroll && savedOffset != default)
        {
            Dispatcher.UIThread.Post(() =>
            {
                if (_activeTabScroll == scroll)
                {
                    scroll.Offset = savedOffset;
                }
            }, DispatcherPriority.Loaded);
        }
    }

    private static bool ControlContainsText(Control control, string query)
    {
        if (control is TextBlock tb && tb.Text?.Contains(query, StringComparison.OrdinalIgnoreCase) == true) return true;
        if (control is AuroraNeonCheckBox cb && cb.Label?.Contains(query, StringComparison.OrdinalIgnoreCase) == true) return true;
        if (control is HeaderedContentControl hcc)
        {
            if (hcc.Header is string hs && hs.Contains(query, StringComparison.OrdinalIgnoreCase)) return true;
            if (hcc.Header is Control hc && ControlContainsText(hc, query)) return true;
        }
        if (control is Panel p) return p.Children.Any(c => ControlContainsText(c, query));
        if (control is Border b && b.Child is Control bc) return ControlContainsText(bc, query);
        if (control is ContentControl cc && cc.Content is Control c2) return ControlContainsText(c2, query);
        return false;
    }

    private void BuildCoreTab(StackPanel p)
    {
        var s = StormWindosUiState.Instance.Settings;

        // Unified STORM CORE Status / Architecture Card
        string coreVer = NativeCoreBindings.IsAvailable
            ? NativeCoreBindings.GetVersionString().TrimStart('v', 'V')
            : "1.10.4";
        var coreCard = new Border
        {
            Padding = new Thickness(12, 10),
            Margin = new Thickness(0, 0, 0, 6),
            CornerRadius = new CornerRadius(10),
            Background = StormThemeBrushes.RowSurface,
            BorderBrush = StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1)
        };
        var coreCol = new StackPanel { Spacing = 4 };
        var coreHeaderRow = new Grid { ColumnDefinitions = new ColumnDefinitions("Auto,*,Auto"), ColumnSpacing = 8 };
        coreHeaderRow.Children.Add(new AuroraVectorIcon
        {
            Kind = AuroraIconKind.TurnipDriver,
            Size = 18,
            VerticalAlignment = VerticalAlignment.Center
        });
        var coreTitle = new TextBlock
        {
            Text = WindosUiLoc.T("StormCoreCardTitle"),
            FontSize = 13,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.Accent,
            VerticalAlignment = VerticalAlignment.Center
        };
        coreHeaderRow.Children.Add(coreTitle);
        Grid.SetColumn(coreTitle, 1);

        string curProfile = s.GetEffectiveCompilerProfile();
        int effectiveProfileIdx = curProfile switch
        {
            "compatibility" => 1,
            "balanced" => 2,
            "performance" => 3,
            "ultra" => 4,
            _ => 0,
        };
        string compilerModeName = curProfile switch
        {
            "compatibility" => WindosUiLoc.T("CompilerProfileCompatibility"),
            "balanced" => WindosUiLoc.T("CompilerProfileBalanced"),
            "performance" => WindosUiLoc.T("CompilerProfilePerformance"),
            "ultra" => WindosUiLoc.T("CompilerProfileUltra"),
            _ => WindosUiLoc.T("CompilerProfileAuto"),
        };
        string compilerTag = $"STORM COMPILER: {compilerModeName}";
        var compilerBadge = new Border
        {
            Padding = new Thickness(8, 2),
            CornerRadius = new CornerRadius(6),
            Background = new SolidColorBrush(Color.FromArgb(40, 16, 185, 129)),
            BorderBrush = new SolidColorBrush(Color.Parse("#10B981")),
            BorderThickness = new Thickness(1),
            VerticalAlignment = VerticalAlignment.Center,
            Child = new TextBlock
            {
                Text = compilerTag,
                FontSize = 10.5,
                FontWeight = FontWeight.Bold,
                Foreground = GetSuccessTextBrush()
            }
        };
        coreHeaderRow.Children.Add(compilerBadge);
        Grid.SetColumn(compilerBadge, 2);
        coreCol.Children.Add(coreHeaderRow);

        coreCol.Children.Add(new TextBlock
        {
            Text = WindosUiLoc.Format("StormCoreCardDescFmt", coreVer),
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        });
        coreCard.Child = coreCol;
        p.Children.Add(coreCard);

        string optDescKey = s.OptimizationProfile switch
        {
            StormOptimizationProfile.Lite => "OptLiteDesc",
            StormOptimizationProfile.Balanced => "OptBalancedDesc",
            StormOptimizationProfile.HighAccuracy => "OptAccuracyDesc",
            _ => "OptPerformanceDesc",
        };
        p.Children.Add(CreateSectionTitle(WindosLoc.T("OptProfileTitle")));
        p.Children.Add(CreateCombo(WindosLoc.T("OptProfileTitle") + ":",
        [
            WindosLoc.T("OptLite"),
            WindosLoc.T("OptBalanced"),
            WindosLoc.T("OptPerformance"),
            WindosLoc.T("OptAccuracy")
        ], (int)s.OptimizationProfile, i =>
        {
            s.OptimizationProfile = (StormOptimizationProfile)i;
            if (s.OptimizationProfile != StormOptimizationProfile.Lite) _fsr3BlockedNotice = false;
            if (s.OptimizationProfile == StormOptimizationProfile.Lite)
            {
                s.ResolutionScale = 1;
                s.UpscaleMode = StormUpscaleMode.None;
                s.RewindEnabled = false;
                s.RunAheadFrames = 0;
                s.FrameGeneration = false;
                if (s.VideoFilter == StormVideoFilter.Fsr3) s.VideoFilter = StormVideoFilter.Bilinear;
                if (s.DosOverlayProfile.LcdFilter == StormVideoFilter.Fsr3) s.DosOverlayProfile.LcdFilter = StormVideoFilter.Bilinear;
                if (s.MsxOverlayProfile.LcdFilter == StormVideoFilter.Fsr3) s.MsxOverlayProfile.LcdFilter = StormVideoFilter.Bilinear;
                if (s.Win9xOverlayProfile.LcdFilter == StormVideoFilter.Fsr3) s.Win9xOverlayProfile.LcdFilter = StormVideoFilter.Bilinear;
            }
            else if (s.OptimizationProfile == StormOptimizationProfile.Balanced)
            {
                s.RewindEnabled = true;
            }
            else if (s.OptimizationProfile == StormOptimizationProfile.Performance)
            {
                s.RewindEnabled = true;
                s.RunAheadFrames = Math.Max(s.RunAheadFrames, 1);
            }
            else if (s.OptimizationProfile == StormOptimizationProfile.HighAccuracy)
            {
                s.AudioInterpMode = StormAudioInterpMode.Hermite;
                s.AudioHighpassMode = StormAudioHighpassMode.Accurate;
                s.RewindBufferMb = Math.Max(s.RewindBufferMb, 24);
            }
        }, reloadAfter: true, tooltip: WindosLoc.T(optDescKey)));
        p.Children.Add(new TextBlock
        {
            Text = WindosLoc.T(optDescKey),
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap,
            Margin = new Thickness(2, 0, 0, 2)
        });
        p.Children.Add(new TextBlock
        {
            Text = WindosLoc.Format("SetCpuCoresInfoFmt", Environment.ProcessorCount, Environment.Is64BitOperatingSystem, Environment.ProcessorCount <= 4 ? WindosLoc.T("OptLite") : WindosLoc.T("OptBalanced")),
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        });

        p.Children.Add(CreateSectionTitle(WindosLoc.T("SetSecCoreBios")));
        string[] compProfiles = ["auto", "compatibility", "balanced", "performance", "ultra"];
        string compDescKey = effectiveProfileIdx switch
        {
            1 => "CompilerProfileCompatibilityDesc",
            2 => "CompilerProfileBalancedDesc",
            3 => "CompilerProfilePerformanceDesc",
            4 => "CompilerProfileUltraDesc",
            _ => "CompilerProfileAutoDesc",
        };
        p.Children.Add(CreateCombo(
            WindosUiLoc.T("SetCompilerModeLabel"),
            [
                WindosUiLoc.T("CompilerProfileAuto"),
                WindosUiLoc.T("CompilerProfileCompatibility"),
                WindosUiLoc.T("CompilerProfileBalanced"),
                WindosUiLoc.T("CompilerProfilePerformance"),
                WindosUiLoc.T("CompilerProfileUltra")
            ],
            effectiveProfileIdx,
            i =>
            {
                s.SetCompilerProfile(compProfiles[Math.Clamp(i, 0, compProfiles.Length - 1)]);
                if (StormWindosUiState.Instance.IsEmulationActive)
                {
                    StormWindosUiState.Instance.Emulator.ApplySettings(s);
                }
            },
            reloadAfter: true,
            tooltip: WindosUiLoc.T(compDescKey)));
        p.Children.Add(new TextBlock
        {
            Text = WindosUiLoc.T(compDescKey),
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap,
            Margin = new Thickness(2, 0, 0, 2)
        });
        p.Children.Add(CreateCheck(WindosUiLoc.T("SetCompilerTelemetry"), s.ShowCompilerTelemetry, v => s.ShowCompilerTelemetry = v));
        bool hcCore = StormWindosUiState.Instance.IsEmulationActive && StormWindosUiState.Instance.Emulator.IsHardcoreMode;
        var rwCheck = CreateCheck(hcCore ? WindosLoc.T("SetRewindBlocked") : WindosLoc.T("SetRewindEnable"), hcCore ? false : s.RewindEnabled, v => { if (!hcCore) s.RewindEnabled = v; });
        if (hcCore)
        {
            rwCheck.IsEnabled = false;
            rwCheck.Opacity = 0.5;
        }
        p.Children.Add(rwCheck);
        p.Children.Add(CreateSlider(WindosLoc.T("SetRunAheadLabel"), 0, 2, s.RunAheadFrames, WindosLoc.T("UnitFrames"), v => s.RunAheadFrames = (int)v));
        p.Children.Add(CreateSlider(WindosLoc.T("SetRewindBufLabel"), 8, 64, s.RewindBufferMb, WindosLoc.T("UnitMb"), v => s.RewindBufferMb = (int)v));

        p.Children.Add(CreateSectionTitle(WindosLoc.T("SetSecBiosFiles")));
        string[] diskPatterns = ["*.img", "*.ima", "*.vhd", "*.vhdx", "*.vmdk", "*.vdi", "*.hdd", "*.iso"];

        int CountConfiguredDisks() => new[]
        {
            s.Win3xOsDiskPath, s.Win9xOsDiskPath
        }.Count(path => !string.IsNullOrWhiteSpace(path));

        var diskBadgeText = new TextBlock
        {
            FontSize = 10.5,
            FontWeight = FontWeight.Bold,
            VerticalAlignment = VerticalAlignment.Center
        };
        var diskBadge = new Border
        {
            Padding = new Thickness(8, 2),
            CornerRadius = new CornerRadius(6),
            BorderThickness = new Thickness(1),
            VerticalAlignment = VerticalAlignment.Center,
            Child = diskBadgeText
        };
        void UpdateDiskBadge()
        {
            int count = CountConfiguredDisks();
            diskBadgeText.Text = WindosUiLoc.Format("OsDisksConfiguredFmt", count);
            if (count > 0)
            {
                diskBadge.Background = new SolidColorBrush(Color.FromArgb(40, 16, 185, 129));
                diskBadge.BorderBrush = new SolidColorBrush(Color.Parse("#10B981"));
                diskBadgeText.Foreground = GetSuccessTextBrush();
            }
            else
            {
                diskBadge.Background = StormThemeBrushes.CardSurface;
                diskBadge.BorderBrush = StormThemeBrushes.SubtleBorder;
                diskBadgeText.Foreground = StormThemeBrushes.SecondaryText;
            }
        }
        UpdateDiskBadge();

        var osDisksHeader = new Grid
        {
            ColumnDefinitions = new ColumnDefinitions("*,Auto"),
            ColumnSpacing = 10,
            HorizontalAlignment = HorizontalAlignment.Stretch
        };
        osDisksHeader.Children.Add(new TextBlock
        {
            Text = WindosUiLoc.T("OsDisksExpanderTitle"),
            FontSize = 12,
            FontWeight = FontWeight.SemiBold,
            Foreground = StormThemeBrushes.PrimaryText,
            VerticalAlignment = VerticalAlignment.Center
        });
        osDisksHeader.Children.Add(diskBadge);
        Grid.SetColumn(diskBadge, 1);

        var osDisksBody = new StackPanel { Spacing = 6, Margin = new Thickness(0, 6, 0, 2) };
        osDisksBody.Children.Add(CreatePathRow(WindosUiLoc.T("OsDiskWin3x"), s.Win3xOsDiskPath, diskPatterns, t => { s.Win3xOsDiskPath = t; UpdateDiskBadge(); ScheduleDebouncedSave(); }, tImmediate => { s.Win3xOsDiskPath = tImmediate; UpdateDiskBadge(); CommitSave(); }));
        osDisksBody.Children.Add(CreatePathRow(WindosUiLoc.T("OsDiskWin9x"), s.Win9xOsDiskPath, diskPatterns, t => { s.Win9xOsDiskPath = t; UpdateDiskBadge(); ScheduleDebouncedSave(); }, tImmediate => { s.Win9xOsDiskPath = tImmediate; UpdateDiskBadge(); CommitSave(); }));

        var osDisksExpander = new Expander
        {
            Header = osDisksHeader,
            Content = osDisksBody,
            IsExpanded = _filterQuery.Trim().Length >= 2,
            HorizontalAlignment = HorizontalAlignment.Stretch,
            Background = StormThemeBrushes.RowSurface,
            BorderBrush = StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1),
            CornerRadius = new CornerRadius(10),
            Padding = new Thickness(10, 6)
        };
        p.Children.Add(osDisksExpander);
        p.Children.Add(CreatePathRow(WindosUiLoc.T("BiosMsxFolder"), s.CustomBiosDirectory, ["*.rom"], t => { s.CustomBiosDirectory = t; ScheduleDebouncedSave(); }, tImmediate => { s.CustomBiosDirectory = tImmediate; CommitSave(); }));
    }

    private Border BuildRomFoldersCard(GbcaAppSettings s)
    {
        var card = new Border
        {
            Padding = new Thickness(12, 10),
            CornerRadius = new CornerRadius(10),
            Background = StormThemeBrushes.CardSurface,
            BorderBrush = StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1)
        };
        var col = new StackPanel { Spacing = 8 };
        col.Children.Add(new TextBlock
        {
            Text = $"{WindosLoc.T("RomFoldersDesc")} ({StormWindosPaths.RomsDirectory})",
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        });

        if (s.RomDirectories.Count == 0)
        {
            col.Children.Add(new TextBlock
            {
                Text = WindosLoc.T("RomFoldersEmpty"),
                FontSize = 11.5,
                Foreground = StormThemeBrushes.SecondaryText
            });
        }
        else
        {
            foreach (string dir in s.RomDirectories.ToList())
            {
                string captured = dir;
                var row = new Border
                {
                    Padding = new Thickness(10, 6),
                    CornerRadius = new CornerRadius(8),
                    Background = StormThemeBrushes.RowSurface,
                    BorderBrush = StormThemeBrushes.SubtleBorder,
                    BorderThickness = new Thickness(1)
                };
                var rg = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto") };
                rg.Children.Add(new TextBlock
                {
                    Text = captured,
                    FontSize = 11.5,
                    Foreground = StormThemeBrushes.PrimaryText,
                    VerticalAlignment = VerticalAlignment.Center,
                    TextTrimming = TextTrimming.CharacterEllipsis,
                    Margin = new Thickness(0, 0, 10, 0)
                });
                var removeBtn = new AuroraVolumetricButton
                {
                    Height = 28,
                    Padding = new Thickness(10, 0)
                };
                removeBtn.Content = new TextBlock
                {
                    Text = WindosLoc.T("BtnRemoveFolder"),
                    FontSize = 11,
                    FontWeight = FontWeight.SemiBold,
                    Foreground = StormThemeBrushes.PrimaryText,
                    VerticalAlignment = VerticalAlignment.Center
                };
                removeBtn.Click += (_, _) =>
                {
                    s.RomDirectories.RemoveAll(d => string.Equals(d, captured, StringComparison.OrdinalIgnoreCase));
                    CommitSave();
                    _ = StormWindosUiState.Instance.Library.RescanAsync(s.RomDirectories);
                    LoadTab(_activeTabIndex);
                };
                rg.Children.Add(removeBtn);
                Grid.SetColumn(removeBtn, 1);
                row.Child = rg;
                col.Children.Add(row);
            }
        }

        var actions = new WrapPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 2, 0, 0) };
        var addBtn = new AuroraVolumetricButton
        {
            Height = 32,
            Padding = new Thickness(12, 0),
            Margin = new Thickness(0, 0, 8, 4)
        };
        addBtn.Content = new TextBlock
        {
            Text = WindosLoc.T("BtnAddFolder"),
            FontSize = 11.5,
            FontWeight = FontWeight.SemiBold,
            Foreground = StormThemeBrushes.PrimaryText,
            VerticalAlignment = VerticalAlignment.Center
        };
        addBtn.Click += async (_, _) =>
        {
            var top = TopLevel.GetTopLevel(this);
            if (top?.StorageProvider == null) return;
            var folders = await top.StorageProvider.OpenFolderPickerAsync(new FolderPickerOpenOptions
            {
                Title = WindosLoc.T("MenuScanFolder"),
                AllowMultiple = false
            });
            string? folder = folders.Count > 0 ? folders[0].TryGetLocalPath() : null;
            if (!string.IsNullOrWhiteSpace(folder) && Directory.Exists(folder))
            {
                if (!s.RomDirectories.Contains(folder, StringComparer.OrdinalIgnoreCase))
                {
                    s.RomDirectories.Add(folder);
                    CommitSave();
                    _ = StormWindosUiState.Instance.Library.RescanAsync(s.RomDirectories);
                    LoadTab(_activeTabIndex);
                }
            }
        };
        actions.Children.Add(addBtn);

        var scanBtn = new AuroraVolumetricButton
        {
            Height = 32,
            Padding = new Thickness(12, 0),
            Margin = new Thickness(0, 0, 8, 4)
        };
        scanBtn.Content = new TextBlock
        {
            Text = WindosUiLoc.T("ScanRemovableDrivesBtn"),
            FontSize = 11.5,
            FontWeight = FontWeight.SemiBold,
            Foreground = StormThemeBrushes.PrimaryText,
            VerticalAlignment = VerticalAlignment.Center
        };
        scanBtn.Click += (_, _) =>
        {
            foreach (string driveRoot in StormWindosPaths.GetRemovableDrivePaths())
            {
                if (!s.RomDirectories.Contains(driveRoot, StringComparer.OrdinalIgnoreCase))
                {
                    s.RomDirectories.Add(driveRoot);
                }
            }
            CommitSave();
            _ = StormWindosUiState.Instance.Library.RescanAsync(s.RomDirectories);
            LoadTab(_activeTabIndex);
        };
        actions.Children.Add(scanBtn);

        var rescanBtn = new AuroraVolumetricButton
        {
            Height = 32,
            Padding = new Thickness(12, 0),
            Margin = new Thickness(0, 0, 0, 4)
        };
        rescanBtn.Content = new TextBlock
        {
            Text = WindosLoc.T("MenuRescanLibrary"),
            FontSize = 11.5,
            FontWeight = FontWeight.SemiBold,
            Foreground = StormThemeBrushes.PrimaryText,
            VerticalAlignment = VerticalAlignment.Center
        };
        rescanBtn.Click += (_, _) =>
        {
            _ = StormWindosUiState.Instance.Library.RescanAsync(s.RomDirectories);
            StormWindosUiState.Instance.NotifyStatus(WindosLoc.T("MenuRescanLibrary"));
        };
        actions.Children.Add(rescanBtn);
        col.Children.Add(actions);

        card.Child = col;
        return card;
    }

    private void BuildVideoTab(StackPanel p)
    {
        var s = StormWindosUiState.Instance.Settings;

        p.Children.Add(CreateCombo(
            WindosLoc.T("GpuRendererLabel"),
            ["OpenGL", "Vulkan"],
            s.RendererBackend == StormRendererBackend.OpenGL ? 0 : 1,
            i =>
            {
                s.RendererBackend = i == 0 ? StormRendererBackend.OpenGL : StormRendererBackend.Vulkan;
            },
            reloadAfter: true));
        p.Children.Add(new TextBlock
        {
            Text = WindosLoc.T(s.RendererBackend == StormRendererBackend.OpenGL ? "GpuRendererOpenGlDesc" : "GpuRendererVulkanDesc"),
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap,
            Margin = new Thickness(2, 0, 0, 4)
        });

        var gpuCard = new Border
        {
            Padding = new Thickness(12, 9),
            Margin = new Thickness(0, 0, 0, 8),
            CornerRadius = new CornerRadius(10),
            Background = StormThemeBrushes.RowSurface,
            BorderBrush = StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1)
        };
        var gpuRow = new StackPanel { Spacing = 3 };
        var rendererTitle = new TextBlock
        {
            Text = $"{WindosLoc.T("GpuRendererLabel")} {SkiaLcdViewportControl.ActiveRendererInfo}",
            FontSize = 12,
            FontWeight = FontWeight.SemiBold,
            Foreground = StormThemeBrushes.Accent,
            TextWrapping = TextWrapping.Wrap
        };
        _videoRendererTitle = rendererTitle;
        var probe = new SkiaRendererProbeControl();
        gpuRow.Children.Add(rendererTitle);
        gpuRow.Children.Add(new TextBlock
        {
            Text = $"{WindosLoc.T("GpuMinReqLabel")} | SkiaSharp 3.119.4 GPU SkSL (AMD FSR 1 (EASU + RCAS) / AMD FSR 3 (Temporal + RCAS) / Frame Generation)",
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        });
        gpuRow.Children.Add(probe);
        gpuCard.Child = gpuRow;
        p.Children.Add(gpuCard);

        p.Children.Add(CreateSectionTitle(WindosLoc.T("SetSecVidScale")));
        p.Children.Add(CreateCombo(WindosLoc.T("SetVidInternalScale"),
        [
            WindosLoc.T("SetScale1xLong"),
            WindosUiLoc.T("SetScale2xPc"),
            WindosUiLoc.T("SetScale3xPc"),
            WindosUiLoc.T("SetScale4xPc")
        ], Math.Clamp(s.ResolutionScale - 1, 0, 3), i =>
        {
            s.ResolutionScale = i + 1;
            if (s.ResolutionScale > 1 && s.UpscaleMode == StormUpscaleMode.None)
            {
                s.UpscaleMode = StormUpscaleMode.Xbrz;
            }
        }, reloadAfter: true));

        p.Children.Add(CreateCombo(WindosLoc.T("UpscalingAlgorithmLabel"),
        [
            WindosLoc.T("SetUpscalerNearestDesc"),
            WindosLoc.T("SetUpscalerXbrzDesc"),
            WindosLoc.T("SetUpscalerScale2xDesc"),
            WindosLoc.T("SetUpscalerMmpxDesc"),
            WindosLoc.T("SetUpscalerLcdDesc"),
            WindosLoc.T("SetUpscalerCrtDesc")
        ], (int)s.UpscaleMode, i =>
        {
            s.UpscaleMode = (StormUpscaleMode)i;
            if (s.UpscaleMode == StormUpscaleMode.None)
            {
                s.ResolutionScale = 1;
            }
            else if (s.ResolutionScale < 2)
            {
                s.ResolutionScale = 2;
            }
        }, reloadAfter: true));

        bool hcVideo = StormWindosUiState.Instance.IsEmulationActive && StormWindosUiState.Instance.Emulator.IsHardcoreMode;
        var ocSlider = CreateSlider(hcVideo ? WindosLoc.T("SetCpuOverclockHardcore") : WindosLoc.T("SetCpuOverclockLabel"), 50, 400, hcVideo ? 100 : s.CpuOverclockPct, "%", v =>
        {
            if (!hcVideo) s.CpuOverclockPct = Math.Clamp((int)v, 50, 400);
        }, v => Math.Clamp(Math.Round(v / 25.0) * 25.0, 50, 400));
        if (hcVideo)
        {
            ocSlider.IsEnabled = false;
            ocSlider.Opacity = 0.5;
        }
        p.Children.Add(ocSlider);
        p.Children.Add(CreateCombo(WindosLoc.T("SetFrameSkipLabel"), [WindosLoc.T("SetFrameSkip0"), WindosLoc.T("SetFrameSkip1"), WindosLoc.T("SetFrameSkip2"), WindosLoc.T("SetFrameSkip3"), WindosLoc.T("SetFrameSkip4")], Math.Clamp(s.FrameSkip, 0, 4), i => s.FrameSkip = i));

        p.Children.Add(CreateSectionTitle(WindosLoc.T("SetSecVidColor")));
        p.Children.Add(CreateCombo(WindosLoc.T("SetColorModesLabel"),
        [
            WindosLoc.T("SetColorOff"),
            WindosLoc.T("SetColorCurves"),
            WindosLoc.T("SetColorModBal"),
            WindosLoc.T("SetColorModBoost"),
            WindosLoc.T("SetColorReduce"),
            WindosLoc.T("SetColorLow"),
            WindosLoc.T("SetColorModAcc")
        ], Math.Clamp((int)s.ColorCorrectionMode, 0, 6), i => s.ColorCorrectionMode = (StormColorCorrectionMode)i));

        p.Children.Add(CreateCombo(WindosUiLoc.T("SetMonitorPhosphorLabel"),
        [
            WindosUiLoc.T("PhosphorRgb"),
            WindosUiLoc.T("PhosphorP31"),
            WindosUiLoc.T("PhosphorP39"),
            WindosUiLoc.T("PhosphorSovietWhite")
        ], Math.Clamp(s.MonitorPhosphorMode, 0, 3), i => s.MonitorPhosphorMode = Math.Clamp(i, 0, 3)));

        bool isLiteProfile = s.OptimizationProfile == StormOptimizationProfile.Lite;
        if (isLiteProfile)
        {
            s.FrameGeneration = false;
            if (s.VideoFilter == StormVideoFilter.Fsr3)
            {
                s.VideoFilter = StormVideoFilter.Bilinear;
                s.DosOverlayProfile.LcdFilter = StormVideoFilter.Bilinear;
                s.MsxOverlayProfile.LcdFilter = StormVideoFilter.Bilinear;
                s.Win9xOverlayProfile.LcdFilter = StormVideoFilter.Bilinear;
            }
        }
        string activeShaderPath = GetActiveRetroArchShaderPath(s);
        bool hasCustomShader = !string.IsNullOrWhiteSpace(activeShaderPath);
        bool isFsrFilter = s.VideoFilter is StormVideoFilter.Fsr1 or StormVideoFilter.Fsr3;
        bool canTuneFsr = isFsrFilter && !hasCustomShader;

        p.Children.Add(BuildVideoInterlockBanner(s, isLiteProfile, activeShaderPath, canTuneFsr, out var interlockBannerText));

        string fsr3OptionLabel = isLiteProfile
            ? $"{WindosLoc.T("FilterFsr3")} [{WindosLoc.T("FsrInterlockLockedTag")}]"
            : WindosLoc.T("FilterFsr3");

        p.Children.Add(CreateCombo(WindosLoc.T("SetVideoFilterLabel"),
        [
            WindosLoc.T("FilterNearest"),
            WindosLoc.T("FilterBilinear"),
            WindosLoc.T("FilterLcdGrid"),
            WindosLoc.T("FilterRgbSubpixel"),
            WindosLoc.T("FilterXbrzLite"),
            WindosLoc.T("FilterCrtScanlines"),
            WindosLoc.T("FilterSharpBilinear"),
            WindosLoc.T("FilterFsr1"),
            fsr3OptionLabel
        ], (int)s.VideoFilter, i =>
        {
            var filter = (StormVideoFilter)i;
            if (s.OptimizationProfile == StormOptimizationProfile.Lite && filter == StormVideoFilter.Fsr3)
            {
                filter = StormVideoFilter.Bilinear;
                _fsr3BlockedNotice = true;
            }
            else
            {
                _fsr3BlockedNotice = false;
            }
            s.VideoFilter = filter;
            s.DosOverlayProfile.LcdFilter = filter;
            s.MsxOverlayProfile.LcdFilter = filter;
            s.Win9xOverlayProfile.LcdFilter = filter;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        }, reloadAfter: true));

        if (isLiteProfile)
        {
            p.Children.Add(new TextBlock
            {
                Text = _fsr3BlockedNotice ? WindosLoc.T("FsrInterlockFsr3RejectedMsg") : WindosLoc.T("FsrInterlockFsr3LockHint"),
                FontSize = 10.5,
                FontWeight = _fsr3BlockedNotice ? FontWeight.SemiBold : FontWeight.Normal,
                Foreground = GetWarningTextBrush(),
                TextWrapping = TextWrapping.Wrap,
                Margin = new Thickness(4, 0, 0, 4)
            });
        }

        var fsrQualityRow = CreateCombo(WindosLoc.T("FsrQualityLabel"),
        [
            WindosLoc.T("FsrQuality0"),
            WindosLoc.T("FsrQuality1"),
            WindosLoc.T("FsrQuality2"),
            WindosLoc.T("FsrQuality3"),
            WindosLoc.T("FsrQuality4"),
            WindosLoc.T("FsrQuality5")
        ], Math.Clamp(s.FsrQualityMode, 0, 5), i =>
        {
            s.FsrQualityMode = i;
            if (canTuneFsr && interlockBannerText != null)
            {
                interlockBannerText.Text = FormatActiveFsrBanner(s);
            }
        });
        fsrQualityRow.IsEnabled = canTuneFsr;
        fsrQualityRow.Opacity = canTuneFsr ? 1.0 : 0.48;
        p.Children.Add(fsrQualityRow);

        var fsrSharpnessRow = CreateSlider(WindosLoc.T("FsrSharpnessLabel"), 0, 100, s.FsrSharpness, "%", v =>
        {
            s.FsrSharpness = Math.Clamp((int)Math.Round(v), 0, 100);
            if (canTuneFsr && interlockBannerText != null)
            {
                interlockBannerText.Text = FormatActiveFsrBanner(s);
            }
        });
        fsrSharpnessRow.IsEnabled = canTuneFsr;
        fsrSharpnessRow.Opacity = canTuneFsr ? 1.0 : 0.48;
        p.Children.Add(fsrSharpnessRow);

        if (!canTuneFsr)
        {
            p.Children.Add(new TextBlock
            {
                Text = hasCustomShader ? WindosLoc.T("FsrInterlockControlsShaderDisabled") : WindosLoc.T("FsrInterlockRequiresFsrHint"),
                FontSize = 10.5,
                Foreground = hasCustomShader ? GetWarningTextBrush() : StormThemeBrushes.SecondaryText,
                TextWrapping = TextWrapping.Wrap,
                Margin = new Thickness(4, 0, 0, 4)
            });
        }

        var fgCheck = CreateCheck(WindosLoc.T("FrameGenToggle"), !isLiteProfile && s.FrameGeneration, v =>
        {
            if (s.OptimizationProfile == StormOptimizationProfile.Lite)
            {
                s.FrameGeneration = false;
                return;
            }
            s.FrameGeneration = v;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
            Dispatcher.UIThread.Post(ReloadActiveTabPreservingScroll);
        }, tooltip: WindosLoc.T("FrameGenNote"));
        fgCheck.IsEnabled = !isLiteProfile;
        fgCheck.Opacity = isLiteProfile ? 0.5 : 1.0;
        p.Children.Add(fgCheck);
        if (isLiteProfile)
        {
            p.Children.Add(new TextBlock
            {
                Text = WindosLoc.T("FsrInterlockFrameGenLockReason"),
                FontSize = 10.5,
                FontWeight = FontWeight.SemiBold,
                Foreground = GetWarningTextBrush(),
                TextWrapping = TextWrapping.Wrap,
                Margin = new Thickness(24, 0, 0, 2)
            });
        }
        p.Children.Add(new TextBlock
        {
            Text = WindosLoc.T("FrameGenNote"),
            FontSize = 10.5,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap,
            Margin = new Thickness(24, 0, 0, 6)
        });
        p.Children.Add(CreateSectionTitle(WindosLoc.T("Depth3dSection")));
        p.Children.Add(CreateCombo(
            WindosLoc.T("Depth3dModeLabel"),
            [
                WindosLoc.T("Depth3dMode0"),
                WindosLoc.T("Depth3dMode1"),
                WindosLoc.T("Depth3dMode2"),
                WindosLoc.T("Depth3dMode3")
            ],
            Math.Clamp(s.Depth3dMode, 0, 3),
            i =>
            {
                s.Depth3dMode = Math.Clamp(i, 0, 3);
                StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
                CommitSave();
            },
            reloadAfter: true));
        var depthStrengthValues = new[] { 25, 50, 75, 100 };
        int curDepthStrengthIdx = Array.IndexOf(depthStrengthValues, s.Depth3dStrength);
        if (curDepthStrengthIdx < 0) curDepthStrengthIdx = 1;
        var depthStrengthRow = CreateCombo(
            WindosLoc.T("Depth3dStrengthLabel"),
            ["25%", "50%", "75%", "100%"],
            curDepthStrengthIdx,
            i =>
            {
                s.Depth3dStrength = depthStrengthValues[Math.Clamp(i, 0, 3)];
                StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
                CommitSave();
            });
        depthStrengthRow.IsEnabled = s.Depth3dMode != 0;
        depthStrengthRow.Opacity = s.Depth3dMode != 0 ? 1.0 : 0.48;
        p.Children.Add(depthStrengthRow);
        p.Children.Add(CreateCheck(WindosUiLoc.T("SetVrHeadTrackingChk"), s.VrHeadTrackingEnabled, v => s.VrHeadTrackingEnabled = v));

        p.Children.Add(CreateCombo(WindosLoc.T("SetAspectModeLabel"), [WindosLoc.T("SetAspectKeep"), WindosLoc.T("SetAspectInt"), WindosLoc.T("SetAspectStretch")], (int)s.ScaleMode, i =>
        {
            s.ScaleMode = (WindosScaleMode)i;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        }));

        p.Children.Add(CreateSlider(WindosLoc.T("SetGhostingCheck"), 0, 100, s.LcdGhosting, "%", v => s.LcdGhosting = (int)v));
        p.Children.Add(CreateCheck(WindosLoc.T("SetBoot3dCheck"), s.Show3DBootSplash, v => s.Show3DBootSplash = v));
        p.Children.Add(CreateCheck(WindosUiLoc.T("SetEnable3dChassis"), s.Enable3dChassis, v =>
        {
            s.Enable3dChassis = v;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        }));
        p.Children.Add(CreateCheck(WindosLoc.T("SetScreenViewLocked"), s.ScreenViewLocked, v => s.ScreenViewLocked = v));

        var shaderPlat = StormWindosUiState.Instance.IsEmulationActive
            ? StormWindosUiState.Instance.Emulator.ActivePlatform
            : WindosPlatform.MsDos;
        p.Children.Add(CreateSectionTitle(WindosUiLoc.T("StudioShaderLabel")));
        p.Children.Add(new WindosRetroArchShaderPanel(shaderPlat, () => Dispatcher.UIThread.Post(ReloadActiveTabPreservingScroll)));
    }

    private static string GetActiveRetroArchShaderPath(GbcaAppSettings s)
    {
        if (StormWindosUiState.Instance.IsEmulationActive)
        {
            return s.GetOverlayProfileForPlatform(StormWindosUiState.Instance.Emulator.ActivePlatform).RetroArchShaderPath ?? string.Empty;
        }
        if (!string.IsNullOrWhiteSpace(s.Win9xOverlayProfile.RetroArchShaderPath)) return s.Win9xOverlayProfile.RetroArchShaderPath;
        if (!string.IsNullOrWhiteSpace(s.MsxOverlayProfile.RetroArchShaderPath)) return s.MsxOverlayProfile.RetroArchShaderPath;
        if (!string.IsNullOrWhiteSpace(s.DosOverlayProfile.RetroArchShaderPath)) return s.DosOverlayProfile.RetroArchShaderPath;
        return string.Empty;
    }

    private static string FormatActiveFsrBanner(GbcaAppSettings s)
    {
        string baseText = s.VideoFilter == StormVideoFilter.Fsr3
            ? WindosLoc.T("FsrInterlockActiveFsr3")
            : WindosLoc.T("FsrInterlockActiveFsr1");
        string qualityLabel = WindosLoc.T($"FsrQuality{Math.Clamp(s.FsrQualityMode, 0, 5)}");
        string summary = $"{baseText} | {qualityLabel} | {s.FsrSharpness}%";
        return s.FrameGeneration
            ? $"{summary} + {WindosLoc.T("FsrInterlockFrameGenActive")}"
            : summary;
    }

    private Border BuildVideoInterlockBanner(GbcaAppSettings s, bool isLiteProfile, string activeShaderPath, bool canTuneFsr, out TextBlock? bannerText)
    {
        bannerText = null;
        bool hasCustomShader = !string.IsNullOrWhiteSpace(activeShaderPath);
        Color borderColor;
        Color bgColor;
        IBrush textBrush;
        string message;
        string? actionLabel = null;
        Action? actionCallback = null;

        if (isLiteProfile)
        {
            borderColor = Color.Parse("#F59E0B");
            bgColor = Color.FromArgb(42, 245, 158, 11);
            textBrush = GetWarningTextBrush();
            message = WindosLoc.T("FsrInterlockLiteBanner");
            actionLabel = WindosLoc.T("FsrInterlockSwitchBalancedBtn");
            actionCallback = () =>
            {
                s.OptimizationProfile = StormOptimizationProfile.Balanced;
                s.RewindEnabled = true;
                _fsr3BlockedNotice = false;
                StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
                CommitSave();
                Dispatcher.UIThread.Post(ReloadActiveTabPreservingScroll);
            };
        }
        else if (hasCustomShader)
        {
            borderColor = Color.Parse("#F59E0B");
            bgColor = Color.FromArgb(42, 245, 158, 11);
            textBrush = GetWarningTextBrush();
            message = string.Format(WindosLoc.T("FsrInterlockShaderBanner"), Path.GetFileName(activeShaderPath));
            actionLabel = WindosLoc.T("FsrInterlockResetShaderBtn");
            actionCallback = () =>
            {
                if (StormWindosUiState.Instance.IsEmulationActive)
                {
                    s.GetOverlayProfileForPlatform(StormWindosUiState.Instance.Emulator.ActivePlatform).RetroArchShaderPath = string.Empty;
                }
                else
                {
                    s.DosOverlayProfile.RetroArchShaderPath = string.Empty;
                    s.MsxOverlayProfile.RetroArchShaderPath = string.Empty;
                    s.Win9xOverlayProfile.RetroArchShaderPath = string.Empty;
                }
                StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
                CommitSave();
                Dispatcher.UIThread.Post(ReloadActiveTabPreservingScroll);
            };
        }
        else if (canTuneFsr)
        {
            borderColor = Color.Parse("#10B981");
            bgColor = Color.FromArgb(40, 16, 185, 129);
            textBrush = GetSuccessTextBrush();
            message = FormatActiveFsrBanner(s);
        }
        else
        {
            return new Border
            {
                Padding = new Thickness(12, 8),
                Margin = new Thickness(0, 2, 0, 4),
                CornerRadius = new CornerRadius(8),
                Background = StormThemeBrushes.RowSurface,
                BorderBrush = StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(1),
                Child = new TextBlock
                {
                    Text = WindosLoc.T("FsrInterlockSelectFsrHint"),
                    FontSize = 11,
                    Foreground = StormThemeBrushes.SecondaryText,
                    TextWrapping = TextWrapping.Wrap
                }
            };
        }

        var rowPanel = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 12 };
        bannerText = new TextBlock
        {
            Text = message,
            FontSize = 11.5,
            FontWeight = FontWeight.SemiBold,
            Foreground = textBrush,
            TextWrapping = TextWrapping.Wrap,
            VerticalAlignment = VerticalAlignment.Center
        };
        rowPanel.Children.Add(bannerText);
        if (!string.IsNullOrEmpty(actionLabel) && actionCallback != null)
        {
            var btn = new AuroraVolumetricButton
            {
                Height = 30,
                Padding = new Thickness(12, 0),
                VerticalAlignment = VerticalAlignment.Center
            };
            btn.Content = new TextBlock
            {
                Text = actionLabel,
                FontSize = 11,
                FontWeight = FontWeight.SemiBold,
                Foreground = StormThemeBrushes.PrimaryText,
                VerticalAlignment = VerticalAlignment.Center
            };
            btn.Click += (_, _) => actionCallback();
            rowPanel.Children.Add(btn);
            Grid.SetColumn(btn, 1);
        }

        return new Border
        {
            Padding = new Thickness(12, 8),
            Margin = new Thickness(0, 2, 0, 4),
            CornerRadius = new CornerRadius(10),
            Background = new SolidColorBrush(bgColor),
            BorderBrush = new SolidColorBrush(borderColor),
            BorderThickness = new Thickness(1),
            Child = rowPanel
        };
    }

    private void BuildCoversBadgesTab(StackPanel p)
    {
        var s = StormWindosUiState.Instance.Settings;
        var lib = StormWindosUiState.Instance.Library;

        p.Children.Add(CreateSectionTitle(WindosLoc.T("RomFoldersTitle")));
        p.Children.Add(BuildRomFoldersCard(s));

        p.Children.Add(CreateSectionTitle(WindosLoc.T("SecCoversTitle")));
        p.Children.Add(CreateCheck(WindosLoc.T("OptLibretroCovers"), s.ShowLibretroCovers, v =>
        {
            s.ShowLibretroCovers = v;
            s.AutoFetchCovers = v;
            lib.ConfigureCoverSources(s.ShowLibretroCovers, s.ShowRaCovers, s.RetroAchievementsUsername, s.RetroAchievementsToken);
            if (v) _ = lib.PreloadAllMissingCoversAsync(s);
        }));
        p.Children.Add(CreateCheck(WindosLoc.T("OptRaCovers"), s.ShowRaCovers, v =>
        {
            s.ShowRaCovers = v;
            lib.ConfigureCoverSources(s.ShowLibretroCovers, s.ShowRaCovers, s.RetroAchievementsUsername, s.RetroAchievementsToken);
            if (v) _ = lib.PreloadAllMissingCoversAsync(s);
        }));

        var covActions = new WrapPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 6, 0, 4) };
        var fetchBtn = new AuroraVolumetricButton { IsHero = true, Height = 34, Padding = new Thickness(14, 0), Margin = new Thickness(0, 0, 10, 4) };
        fetchBtn.Content = new TextBlock { Text = WindosLoc.T("BtnFetchCoversNow"), FontSize = 11.5, FontWeight = FontWeight.Bold, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center };
        fetchBtn.Click += (_, _) =>
        {
            if (!s.ShowLibretroCovers && !s.ShowRaCovers)
            {
                s.ShowLibretroCovers = true;
                s.AutoFetchCovers = true;
            }
            lib.ConfigureCoverSources(s.ShowLibretroCovers, s.ShowRaCovers, s.RetroAchievementsUsername, s.RetroAchievementsToken);
            CommitSave();
            _ = lib.PreloadAllMissingCoversAsync(s);
            StormWindosUiState.Instance.NotifyStatus(WindosLoc.T("SetDownloadingCovers"));
            LoadTab(_activeTabIndex);
        };
        covActions.Children.Add(fetchBtn);

        var clearBtn = new AuroraVolumetricButton { Height = 34, Padding = new Thickness(14, 0), Margin = new Thickness(0, 0, 0, 4) };
        clearBtn.Content = new TextBlock { Text = WindosLoc.T("BtnClearCoverCache"), FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
        clearBtn.Click += (_, _) =>
        {
            int removed = lib.ClearCoverCache();
            StormWindosUiState.Instance.NotifyStatus(WindosLoc.Format("SetCoverCacheClearedFmt", removed));
            CommitSave();
        };
        covActions.Children.Add(clearBtn);
        p.Children.Add(covActions);

        p.Children.Add(CreateCheck(WindosUiLoc.T("SgwDirectPlayChk"), s.SgwDirectPlayEnabled, v =>
        {
            s.SgwDirectPlayEnabled = v;
            if (v && StormWindosUiState.Instance.CatalogGames.Count == 0)
            {
                _ = StormWindosUiState.Instance.RefreshCatalogAndUpdatesAsync(forceRefresh: false);
            }
        }));

        p.Children.Add(CreateSectionTitle(WindosLoc.T("SecBadgesTitle")));
        p.Children.Add(CreateCheck(WindosLoc.T("OptRegionBadge"), s.ShowRegionBadge, v => s.ShowRegionBadge = v));
        p.Children.Add(CreateCheck(WindosLoc.T("OptHardwareBadges"), s.ShowHardwareBadges, v => s.ShowHardwareBadges = v));
        p.Children.Add(CreateCheck(WindosLoc.T("OptRaBadge"), s.ShowRaBadge, v => s.ShowRaBadge = v));
    }

    private void BuildMultiplayerTab(StackPanel p)
    {
        var s = StormWindosUiState.Instance.Settings;
        var emu = StormWindosUiState.Instance.Emulator;
        var status = emu.GetLinkStatus();

        p.Children.Add(CreateSectionTitle(WindosLoc.T("MpSectionTitle")));

        var stBanner = new Border
        {
            Padding = new Thickness(12, 9),
            CornerRadius = new CornerRadius(10),
            Background = status.Connected ? new SolidColorBrush(Color.FromArgb(45, 16, 185, 129)) : StormThemeBrushes.RowSurface,
            BorderBrush = status.Connected ? new SolidColorBrush(Color.Parse("#10B981")) : StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1)
        };
        var stCol = new StackPanel { Spacing = 2 };
        stCol.Children.Add(new TextBlock
        {
            Text = status.Mode == StormLinkMode.None
                ? WindosLoc.Format("MpUiStatusFmt", WindosLoc.T("MpDisconnected"))
                : WindosLoc.Format("MpUiActiveLineFmt", status.Mode, status.PlayerCount, status.Port, status.PingMs),
            FontSize = 12.5,
            FontWeight = FontWeight.Bold,
            Foreground = status.Connected ? GetSuccessTextBrush() : StormThemeBrushes.PrimaryText,
            TextWrapping = TextWrapping.Wrap
        });
        stCol.Children.Add(new TextBlock
        {
            Text = string.IsNullOrWhiteSpace(status.StatusText) ? WindosLoc.T("MpUiBannerDesc") : status.StatusText,
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        });
        stBanner.Child = stCol;
        p.Children.Add(stBanner);

        StormLinkMode[] modes =
        [
            StormLinkMode.LanHost, StormLinkMode.LanClient,
            StormLinkMode.WirelessHost, StormLinkMode.WirelessClient,
            StormLinkMode.IrHost, StormLinkMode.IrClient,
            StormLinkMode.IpxNetwork, StormLinkMode.SerialNullModem, StormLinkMode.LocalLoopback
        ];
        string[] modeLabels =
        [
            WindosLoc.T("MpModeLanHost"), WindosLoc.T("MpModeLanClient"),
            WindosLoc.T("MpModeWirelessHost"), WindosLoc.T("MpModeWirelessClient"),
            WindosLoc.T("MpModeIrHost"), WindosLoc.T("MpModeIrClient"),
            WindosUiLoc.T("MpModeIpx"), WindosUiLoc.T("MpModeSerial"), WindosLoc.T("MpModeLoopback")
        ];
        int mIdx = Math.Max(0, Array.IndexOf(modes, _mpSelectedMode));
        p.Children.Add(CreateCombo(WindosLoc.T("MpUiLinkModeLabel"), modeLabels, mIdx, i => { _mpSelectedMode = modes[i]; LoadTab(_activeTabIndex); }));
        p.Children.Add(CreateTextRow(WindosLoc.T("MpUiRoomNameLabel"), s.MultiplayerRoomName, t => s.MultiplayerRoomName = t));
        p.Children.Add(CreateTextRow(WindosLoc.T("MpUiHostIpLabel"), s.MultiplayerLastHostIp, t => s.MultiplayerLastHostIp = t));
        p.Children.Add(CreateTextRow(WindosLoc.T("MpUiPortLabel"), s.MultiplayerPort.ToString(), t =>
        {
            if (int.TryParse(t, out int pv) && pv is >= 1024 and <= 65535)
            {
                s.MultiplayerPort = pv;
            }
        }));

        var btnWrap = new WrapPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 6, 0, 2) };
        var startBtn = new AuroraVolumetricButton { IsHero = true, Height = 34, Padding = new Thickness(14, 0), Margin = new Thickness(0, 0, 8, 6) };
        startBtn.Content = new TextBlock { Text = WindosLoc.T("MpBtnConnect"), FontSize = 11.5, FontWeight = FontWeight.Bold, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center };
        startBtn.Click += async (_, _) =>
        {
            CommitSave();
            string ip = s.MultiplayerLastHostIp;
            int port = s.MultiplayerPort;
            int clk = 0;
            _mpFeedback = WindosLoc.Format("MpUiConnectingFmt", _mpSelectedMode);
            LoadTab(_activeTabIndex);
            bool ok = await emu.StartLinkAsync(_mpSelectedMode, ip, port, clk, s.MultiplayerRoomName);
            await Dispatcher.UIThread.InvokeAsync(() =>
            {
                _mpFeedback = ok ? WindosLoc.Format("MpUiStartedFmt", _mpSelectedMode) : WindosLoc.T("MpUiStartHint");
                LoadTab(_activeTabIndex);
            });
        };
        btnWrap.Children.Add(startBtn);

        var stopBtn = new AuroraVolumetricButton { Height = 34, Padding = new Thickness(14, 0), Margin = new Thickness(0, 0, 8, 6) };
        stopBtn.Content = new TextBlock { Text = WindosLoc.T("MpBtnDisconnect"), FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
        stopBtn.Click += (_, _) =>
        {
            emu.StopLink();
            _mpFeedback = WindosLoc.T("MpDisconnected");
            LoadTab(_activeTabIndex);
        };
        btnWrap.Children.Add(stopBtn);

        var scanBtn = new AuroraVolumetricButton { Height = 34, Padding = new Thickness(14, 0), Margin = new Thickness(0, 0, 0, 6) };
        scanBtn.Content = new TextBlock { Text = WindosLoc.T("MpBtnScanLan"), FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
        scanBtn.Click += async (_, _) =>
        {
            _mpFeedback = WindosLoc.T("MpUiScanningLan");
            LoadTab(_activeTabIndex);
            var found = await Task.Run(() => emu.DiscoverLanRooms(1200));
            await Dispatcher.UIThread.InvokeAsync(() =>
            {
                _discoveredRooms.Clear();
                _discoveredRooms.AddRange(found);
                _mpFeedback = found.Count > 0 ? WindosLoc.Format("MpUiFoundRoomsFmt", found.Count) : WindosLoc.T("MpUiNoRooms");
                LoadTab(_activeTabIndex);
            });
        };
        btnWrap.Children.Add(scanBtn);
        p.Children.Add(btnWrap);

        if (!string.IsNullOrWhiteSpace(_mpFeedback))
        {
            p.Children.Add(new TextBlock { Text = _mpFeedback, FontSize = 11.5, Foreground = StormThemeBrushes.AccentSecondary, TextWrapping = TextWrapping.Wrap });
        }

        foreach (var room in _discoveredRooms)
        {
            var rBorder = new Border
            {
                Padding = new Thickness(10, 7),
                CornerRadius = new CornerRadius(8),
                Background = StormThemeBrushes.RowSurface,
                BorderBrush = StormThemeBrushes.Accent,
                BorderThickness = new Thickness(1),
                Cursor = new Cursor(StandardCursorType.Hand)
            };
            var rg = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto") };
            rg.Children.Add(new TextBlock
            {
                Text = $"{room.RoomName} ({room.HostIp}:{room.Port}) - {room.GameTitle} [{room.PlayerCount}/{room.MaxPlayers}]",
                FontSize = 11.5,
                Foreground = StormThemeBrushes.PrimaryText,
                VerticalAlignment = VerticalAlignment.Center,
                TextWrapping = TextWrapping.Wrap
            });
            var joinLbl = new TextBlock { Text = WindosLoc.T("MpUiJoinArrow"), FontSize = 11, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.Accent, VerticalAlignment = VerticalAlignment.Center };
            rg.Children.Add(joinLbl);
            Grid.SetColumn(joinLbl, 1);
            rBorder.Child = rg;
            rBorder.PointerPressed += async (_, _) =>
            {
                s.MultiplayerLastHostIp = room.HostIp;
                s.MultiplayerPort = room.Port;
                _mpSelectedMode = room.Mode == StormLinkMode.WirelessHost ? StormLinkMode.WirelessClient : (room.Mode == StormLinkMode.IrHost ? StormLinkMode.IrClient : StormLinkMode.LanClient);
                CommitSave();
                await emu.StartLinkAsync(_mpSelectedMode, room.HostIp, room.Port, 0, room.RoomName);
                await Dispatcher.UIThread.InvokeAsync(() => LoadTab(_activeTabIndex));
            };
            p.Children.Add(rBorder);
        }
    }

    private void BuildAudioTab(StackPanel p)
    {
        var s = StormWindosUiState.Instance.Settings;
        p.Children.Add(CreateSectionTitle(WindosLoc.T("AudSecDsp")));
        p.Children.Add(CreateCombo(WindosLoc.T("AudHpLabel"), [WindosLoc.T("AudHpOff"), WindosLoc.T("AudHpAcc"), WindosLoc.T("AudHpDc")], (int)s.AudioHighpassMode, i => s.AudioHighpassMode = (StormAudioHighpassMode)i));
        p.Children.Add(CreateCombo(WindosLoc.T("AudInterpLabel"), [WindosLoc.T("AudInterpNear"), WindosLoc.T("AudInterpLin"), WindosLoc.T("AudInterpHerm")], (int)s.AudioInterpMode, i => s.AudioInterpMode = (StormAudioInterpMode)i));
        p.Children.Add(CreateCheck(WindosLoc.T("AudDrcLabel"), s.DynamicRateControl, v => s.DynamicRateControl = v));
        p.Children.Add(CreateCheck(WindosLoc.T("AudMuteLabel"), s.AudioMuted, v => s.AudioMuted = v));
        p.Children.Add(CreateSlider(WindosLoc.T("AudMasterVolLabel"), 0.0, 2.0, s.MasterVolume, "x", v => s.MasterVolume = (float)v));

        string[] chLabels = [WindosLoc.T("AudCh1"), WindosLoc.T("AudCh2"), WindosLoc.T("AudCh3"), WindosLoc.T("AudCh4"), WindosLoc.T("AudCh5"), WindosLoc.T("AudCh6")];
        for (int i = 0; i < 6; i++)
        {
            int idx = i;
            p.Children.Add(CreateSlider(chLabels[idx], 0.0, 1.5, s.ChannelVolumes[idx], "x", v => s.ChannelVolumes[idx] = (float)v));
        }

                string panoTitle = WindosLoc.T("AudStereoPanoramaTitle");
        var panoLabel = new TextBlock
        {
            Text = s.AudioStereoPanorama <= 0
                ? $"{panoTitle}: {WindosLoc.T("CommonOffState")}"
                : $"{panoTitle}: {s.AudioStereoPanorama}/12",
            FontSize = 11.5,
            FontWeight = FontWeight.SemiBold,
            Foreground = StormThemeBrushes.PrimaryText,
        };
        var panoSlider = new Slider
        {
            Minimum = 0,
            Maximum = 12,
            TickFrequency = 1,
            IsSnapToTickEnabled = true,
            Value = Math.Clamp(s.AudioStereoPanorama, 0, 12),
        };
        panoSlider.PropertyChanged += (_, ch) =>
        {
            if (ch.Property == RangeBase.ValueProperty)
            {
                int lvl = Math.Clamp((int)Math.Round(panoSlider.Value), 0, 12);
                s.AudioStereoPanorama = lvl;
                panoLabel.Text = lvl <= 0
                    ? $"{panoTitle}: {WindosLoc.T("CommonOffState")}"
                    : $"{panoTitle}: {lvl}/12";
                ScheduleDebouncedSave();
            }
        };
        var panoCard = new Border
        {
            Padding = new Thickness(12, 10),
            CornerRadius = new CornerRadius(10),
            Background = StormThemeBrushes.RowSurface,
            BorderBrush = StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1),
            Child = new StackPanel { Spacing = 6, Children = { panoLabel, panoSlider } },
        };
        p.Children.Add(panoCard);
        p.Children.Add(CreateCheck(WindosLoc.T("AudUiSoundsLabel"), s.UiTactileAudioEnabled, v =>
        {
            s.UiTactileAudioEnabled = v;
            AuroraTactileFeedbackService.Instance.Enabled = v;
        }));
    }

    private void BuildSkinsSummaryTab(StackPanel p)
    {
        var s = StormWindosUiState.Instance.Settings;
        p.Children.Add(CreateSectionTitle(WindosLoc.T("SetSecSkins")));
        p.Children.Add(CreateCheck(WindosUiLoc.T("SetEnable3dChassis"), s.Enable3dChassis, v =>
        {
            s.Enable3dChassis = v;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        }));
        var allSkins = Enum.GetValues<WindosHardwareSkin>()
            .Where(sk => sk == WindosHardwareSkin.None || WindosConsoleSkinRenderer.GetPlatform(sk) != null)
            .ToArray();
        string[] skinNames = allSkins.Select(sk => sk == WindosHardwareSkin.None ? WindosLoc.T("SkinNoneLabel") : WindosConsoleSkinRenderer.GetPalette(sk).DisplayName).ToArray();
        foreach (var desc in WindosUiLoc.AllPlatforms)
        {
            var plat = desc.Platform;
            var cur = s.GetSkinForPlatform(plat);
            int curIdx = Math.Max(0, Array.IndexOf(allSkins, cur));
            p.Children.Add(CreateCombo(WindosUiLoc.Format("SkinForPlatformFmt", desc.DisplayName), skinNames, curIdx, i =>
            {
                var chosen = allSkins[Math.Clamp(i, 0, allSkins.Length - 1)];
                s.SetSkinForPlatform(plat, chosen);
                s.Enable3dChassis = chosen != WindosHardwareSkin.None;
                StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
            }));
        }
        p.Children.Add(CreateCheck(WindosLoc.T("SetSkinDimLabel"), s.SkinNightDimming, v => { s.SkinNightDimming = v; StormWindosUiState.Instance.NotifySkinOrOverlayChanged(); }));

        var bezelPlat = StormWindosUiState.Instance.IsEmulationActive
            ? StormWindosUiState.Instance.Emulator.ActivePlatform
            : WindosPlatform.MsDos;
        p.Children.Add(new WindosBezelGalleryPanel(bezelPlat, () => Dispatcher.UIThread.Post(ReloadActiveTabPreservingScroll)));

        var openStudioBtn = new AuroraVolumetricButton { IsHero = true, Height = 38, Padding = new Thickness(18, 0), HorizontalAlignment = HorizontalAlignment.Left, Margin = new Thickness(0, 6, 0, 0) };
        openStudioBtn.Content = new TextBlock { Text = WindosLoc.T("SetOpenStudioBtn"), FontSize = 12, FontWeight = FontWeight.Bold, Foreground = Brushes.White, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        openStudioBtn.Click += (_, _) => StormWindosUiState.Instance.SetNavSection(NavSectionKind.SkinsAndOverlays);
        p.Children.Add(openStudioBtn);
    }

    private void BuildInputTab(StackPanel p)
    {
        var s = StormWindosUiState.Instance.Settings;
        float[] rwSpeeds = [0.5f, 1.0f, 1.5f, 2.0f, 3.0f, 4.0f];
        string[] rwSpeedLabels = ["0.5x", "1.0x", "1.5x", "2.0x", "3.0x", "4.0x"];
        int rwSpeedIdx = Array.FindIndex(rwSpeeds, v => Math.Abs(v - s.RewindSpeed) < 0.25f);
        p.Children.Add(CreateCombo(WindosUiLoc.T("RewindSpeedLabel"), rwSpeedLabels, Math.Max(0, rwSpeedIdx), i => s.RewindSpeed = rwSpeeds[Math.Clamp(i, 0, rwSpeeds.Length - 1)]));
        p.Children.Add(CreateSlider(WindosLoc.T("SetFastForwardLabel"), 1, 8, s.FastForwardMultiplier, "x", v => s.FastForwardMultiplier = (float)v));
        p.Children.Add(CreateSectionTitle(WindosLoc.T("SetSecKeyboard")));

        var grid = new UniformGrid { Columns = _isWideInputCols ? 2 : 1 };
        _inputBindingsGrid = grid;
        (string Key, string Label)[] bindings =
        [
            ("Up", WindosLoc.T("KeyUpLabel")),
            ("Down", WindosLoc.T("KeyDownLabel")),
            ("Left", WindosLoc.T("KeyLeftLabel")),
            ("Right", WindosLoc.T("KeyRightLabel")),
            ("A", WindosLoc.T("KeyALabel")),
            ("B", WindosLoc.T("KeyBLabel")),
            ("L", WindosLoc.T("KeyLLabel")),
            ("R", WindosLoc.T("KeyRLabel")),
            ("Start", WindosLoc.T("KeyStartLabel")),
            ("Select", WindosLoc.T("KeySelectLabel")),
            ("FastForward", WindosLoc.T("KeyFfLabel")),
            ("HoldFastForward", WindosLoc.T("BindHoldFastForward")),
            ("Rewind", WindosLoc.T("KeyRewindLabel")),
            ("QuickSave", WindosLoc.T("MenuQuickSave")),
            ("QuickLoad", WindosLoc.T("MenuQuickLoad")),
            ("OpenMenu", WindosLoc.T("BindOpenMenu"))
        ];

        foreach (var b in bindings)
        {
            string currentKey = s.KeyBindings.TryGetValue(b.Key, out string? k) ? k : "-";
            bool listening = _listeningActionKey == b.Key;

            var row = new Border
            {
                Margin = new Thickness(0, 3, 8, 3),
                Padding = new Thickness(10, 6),
                CornerRadius = new CornerRadius(10),
                Background = StormThemeBrushes.RowSurface,
                BorderBrush = listening ? StormThemeBrushes.Accent : StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(1),
                Cursor = new Cursor(StandardCursorType.Hand)
            };
            var rg = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto") };
            rg.Children.Add(new TextBlock
            {
                Text = b.Label,
                FontSize = 11.5,
                Foreground = StormThemeBrushes.BodyText,
                VerticalAlignment = VerticalAlignment.Center,
                TextWrapping = TextWrapping.Wrap,
                Margin = new Thickness(0, 0, 8, 0)
            });

            var keyCap = Create3DPhysicalKeyBadge(listening ? WindosLoc.T("SetPressKeyWait") : currentKey, listening);
            rg.Children.Add(keyCap);
            Grid.SetColumn(keyCap, 1);

            row.Child = rg;
            row.PointerPressed += (_, _) =>
            {
                AuroraTactileFeedbackService.Instance.PlayClick();
                _listeningActionKey = b.Key;
                Focus();
                ReloadActiveTabPreservingScroll();
            };
            grid.Children.Add(row);
        }
        p.Children.Add(grid);

        var resetKeysBtn = new AuroraVolumetricButton { Height = 32, Padding = new Thickness(14, 0), HorizontalAlignment = HorizontalAlignment.Left, Margin = new Thickness(0, 4, 0, 8) };
        resetKeysBtn.Content = new TextBlock { Text = WindosUiLoc.T("SetResetKeybindingsBtn"), FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        resetKeysBtn.Click += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            s.KeyBindings = new GbcaAppSettings().KeyBindings;
            _listeningActionKey = null;
            CommitSave(showBanner: true);
            StormWindosUiState.Instance.NotifyStatus(WindosUiLoc.T("SetResetKeybindingsDone"));
            ReloadActiveTabPreservingScroll();
        };
        p.Children.Add(resetKeysBtn);

        p.Children.Add(CreateSectionTitle(WindosLoc.T("SetSecXinput")));
        var gp = StormWindosUiState.Instance.Emulator.Gamepad;
        bool p1Conn = gp.IsControllerConnected(s.SwapPlayers ? 1u : 0u);
        bool p2Conn = gp.IsControllerConnected(s.SwapPlayers ? 0u : 1u);
        p.Children.Add(new TextBlock
        {
            Text = $"{WindosLoc.T("SetXinputStatusLabel")} {(gp.IsSupported ? WindosLoc.T("SetXinputActive") : WindosLoc.T("SetXinputUnavail"))}",
            FontSize = 11.5,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        });
        p.Children.Add(new TextBlock
        {
            Text = $"{WindosUiLoc.T("Player1Label")}: {(p1Conn ? "XInput #1" : WindosUiLoc.T("GamepadNoController"))}  |  {WindosUiLoc.T("Player2Label")}: {(p2Conn ? "XInput #2" : WindosUiLoc.T("GamepadNoController"))}",
            FontSize = 11.5,
            FontWeight = FontWeight.SemiBold,
            Foreground = StormThemeBrushes.Accent,
            TextWrapping = TextWrapping.Wrap
        });
        p.Children.Add(CreateCheck(WindosUiLoc.T("SwapPlayersChk"), s.SwapPlayers, v =>
        {
            s.SwapPlayers = v;
            LoadTab(_activeTabIndex);
        }));
        p.Children.Add(CreateCheck(WindosLoc.T("SetShowTouchControls"), s.ShowTouchControls, v => { s.ShowTouchControls = v; StormWindosUiState.Instance.NotifySkinOrOverlayChanged(); }));
        p.Children.Add(CreateCheck(WindosLoc.T("SetHideTouchOnGamepad"), s.HideTouchOnGamepad, v => { s.HideTouchOnGamepad = v; StormWindosUiState.Instance.NotifySkinOrOverlayChanged(); }));
        p.Children.Add(CreateCombo(WindosLoc.T("SetFastForwardMode"), [WindosLoc.T("FastForwardHold"), WindosLoc.T("FastForwardToggle")],
            string.Equals(s.FastForwardMode, "toggle", StringComparison.OrdinalIgnoreCase) ? 1 : 0,
            i => s.FastForwardMode = i == 1 ? "toggle" : "hold"));
        p.Children.Add(CreateCheck(WindosLoc.T("SetXinputRumble"), s.RumbleToXInput, v => s.RumbleToXInput = v));
        p.Children.Add(CreateCheck(WindosLoc.T("SetRtcSync"), s.UseHostRtc, v => s.UseHostRtc = v));

        p.Children.Add(CreateSectionTitle(WindosUiLoc.T("XInputHotkeysTitle")));
        string[] xinputChoices =
        [
            "", "LeftTrigger", "RightTrigger",
            "RightStickLeft", "RightStickRight", "RightStickUp", "RightStickDown",
            "LeftThumb", "RightThumb", "LeftShoulder", "RightShoulder", "Back", "Start"
        ];
        string[] xinputLabels =
        [
            WindosLoc.T("SkinNoneLabel"), "LT (Left Trigger)", "RT (Right Trigger)",
            "Right Stick Left", "Right Stick Right", "Right Stick Up", "Right Stick Down",
            "L3 (Left Stick)", "R3 (Right Stick)", "LB", "RB", "Back / Select", "Start"
        ];
        (string Key, string Label)[] xHotkeys =
        [
            ("Rewind", WindosLoc.T("KeyRewindLabel")),
            ("FastForward", WindosLoc.T("KeyFfLabel")),
            ("QuickSave", WindosLoc.T("MenuQuickSave")),
            ("QuickLoad", WindosLoc.T("MenuQuickLoad")),
            ("Pause", WindosLoc.T("BindOpenMenu")),
            ("Screenshot", WindosLoc.T("HudScreenshotBtn")),
            ("SwapDisk", WindosLoc.T("SwapDiskLabel")),
        ];
        foreach (var (hkKey, hkLabel) in xHotkeys)
        {
            string cur = s.XInputHotkeyBindings.TryGetValue(hkKey, out var v) ? v : string.Empty;
            int idx = Math.Max(0, Array.FindIndex(xinputChoices, c => string.Equals(c, cur, StringComparison.OrdinalIgnoreCase)));
            p.Children.Add(CreateCombo(hkLabel, xinputLabels, idx, i =>
            {
                s.XInputHotkeyBindings[hkKey] = xinputChoices[Math.Clamp(i, 0, xinputChoices.Length - 1)];
            }));
        }
    }

    private static Border Create3DPhysicalKeyBadge(string keyName, bool highlighted)
    {
        var accent = StormThemeBrushes.AccentPrimaryColor;
        bool isDark = StormThemeBrushes.IsDark;

        Color topColor = highlighted
            ? accent
            : (isDark ? Color.Parse("#334155") : Color.Parse("#F8FAFC"));
        Color bottomColor = highlighted
            ? Color.FromArgb(200, accent.R, accent.G, accent.B)
            : (isDark ? Color.Parse("#1E293B") : Color.Parse("#E2E8F0"));
        IBrush borderBrush = highlighted
            ? new SolidColorBrush(Colors.White)
            : (isDark
                ? new SolidColorBrush(Color.FromArgb(140, 255, 255, 255))
                : new SolidColorBrush(Color.Parse("#94A3B8")));
        IBrush textBrush = (highlighted || isDark)
            ? Brushes.White
            : new SolidColorBrush(Color.Parse("#0F172A"));
        Color shadowColor = isDark
            ? Color.FromArgb(120, 0, 0, 0)
            : Color.FromArgb(45, 15, 23, 42);

        return new Border
        {
            MinWidth = 68,
            Height = 28,
            Padding = new Thickness(10, 2),
            CornerRadius = new CornerRadius(7),
            Background = new LinearGradientBrush
            {
                StartPoint = new RelativePoint(0, 0, RelativeUnit.Relative),
                EndPoint = new RelativePoint(0, 1, RelativeUnit.Relative),
                GradientStops =
                {
                    new GradientStop(topColor, 0.0),
                    new GradientStop(bottomColor, 1.0)
                }
            },
            BorderBrush = borderBrush,
            BorderThickness = new Thickness(1, 1, 1, 3),
            BoxShadow = new BoxShadows(new BoxShadow { OffsetX = 0, OffsetY = 2, Blur = 5, Color = shadowColor }),
            Child = new TextBlock
            {
                Text = keyName,
                FontSize = 11,
                FontWeight = FontWeight.Bold,
                FontFamily = new FontFamily("Consolas, Cascadia Mono, monospace"),
                Foreground = textBrush,
                HorizontalAlignment = HorizontalAlignment.Center,
                VerticalAlignment = VerticalAlignment.Center
            }
        };
    }

    private void OnKeyCaptureKeyDown(object? sender, KeyEventArgs e)
    {
        if (string.IsNullOrWhiteSpace(_listeningActionKey)) return;
        if (e.Key != Key.Escape)
        {
            StormWindosUiState.Instance.Settings.KeyBindings[_listeningActionKey] = e.Key.ToString();
            CommitSave();
        }
        _listeningActionKey = null;
        e.Handled = true;
        LoadTab(_activeTabIndex, preserveScroll: true);
    }

    private void BuildRaTab(StackPanel p)
    {
        var s = StormWindosUiState.Instance.Settings;
        var ra = StormWindosUiState.Instance.RetroAchievements;
        p.Children.Add(CreateSectionTitle(WindosLoc.T("SetSecRaAccount")));

        var statusBanner = new Border
        {
            Padding = new Thickness(14, 10),
            CornerRadius = new CornerRadius(10),
            Background = ra.IsLoggedIn
                ? new SolidColorBrush(Color.FromArgb(40, 16, 185, 129))
                : StormThemeBrushes.RowSurface,
            BorderBrush = ra.IsLoggedIn ? new SolidColorBrush(Color.Parse("#10B981")) : StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1)
        };
        var statusCol = new StackPanel { Spacing = 4 };
        var statusTitle = new TextBlock
        {
            Text = ra.IsLoggedIn ? WindosLoc.Format("RaUiConnectedFmt", ra.Username) : WindosLoc.T("SetRaNotLinked"),
            FontSize = 13.5,
            FontWeight = FontWeight.Bold,
            Foreground = ra.IsLoggedIn ? GetSuccessTextBrush() : StormThemeBrushes.PrimaryText,
            TextWrapping = TextWrapping.Wrap
        };
        var statusSub = new TextBlock
        {
            Text = ra.IsLoggedIn
                ? $"Hardcore: {ra.Points} {WindosLoc.T("UnitPts")}  |  Casual: {ra.SoftcorePoints} {WindosLoc.T("UnitPts")}{(ra.Rank > 0 ? $"  |  {WindosLoc.T("SetRaRankWord")} #{ra.Rank}" : "")}"
                : WindosLoc.T("SetRaLoginDesc"),
            FontSize = 11.5,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        };
        statusCol.Children.Add(statusTitle);
        statusCol.Children.Add(statusSub);
        statusBanner.Child = statusCol;
        p.Children.Add(statusBanner);

        p.Children.Add(CreateTextRow(WindosLoc.T("SetRaUserLabel"), s.RetroAchievementsUsername, t => s.RetroAchievementsUsername = t));

        var passGrid = new Grid { ColumnDefinitions = new ColumnDefinitions("*,210"), Margin = new Thickness(0, 4) };
        passGrid.Children.Add(new TextBlock
        {
            Text = WindosLoc.T("SetRaPassLabel"),
            FontSize = 11.5,
            Foreground = StormThemeBrushes.BodyText,
            VerticalAlignment = VerticalAlignment.Center,
            TextWrapping = TextWrapping.Wrap,
            Margin = new Thickness(0, 0, 12, 0)
        });
        var passBox = new TextBox { PlaceholderText = WindosLoc.T("SetRaPassHint"), PasswordChar = '*', Height = 32, MinWidth = 0 };
        passGrid.Children.Add(passBox);
        Grid.SetColumn(passBox, 1);
        p.Children.Add(passGrid);

        var statusTxt = new TextBlock { Text = ra.LastStatusMessage, FontSize = 11.5, Foreground = StormThemeBrushes.AccentSecondary, TextWrapping = TextWrapping.Wrap };
        var btnRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 10, Margin = new Thickness(0, 4) };

        var loginBtn = new AuroraVolumetricButton { IsHero = true, Height = 34, Padding = new Thickness(16, 0) };
        loginBtn.Content = new TextBlock { Text = WindosLoc.T("SetRaBtnSignIn"), FontSize = 12, FontWeight = FontWeight.Bold, Foreground = Brushes.White, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        loginBtn.Click += async (_, _) =>
        {
            statusTxt.Text = WindosLoc.T("SetRaAuthorizing");
            var res = await ra.LoginAsync(s.RetroAchievementsUsername, passBox.Text ?? string.Empty);
            await Dispatcher.UIThread.InvokeAsync(() =>
            {
                if (res.Success)
                {
                    s.RetroAchievementsUsername = ra.Username;
                    s.RetroAchievementsToken = ra.Token;
                    s.RetroAchievementsPoints = ra.Points;
                    s.RetroAchievementsSoftcorePoints = ra.SoftcorePoints;
                    s.RetroAchievementsRank = ra.Rank;
                    StormWindosUiState.Instance.Library.ConfigureCoverSources(s.ShowLibretroCovers, s.ShowRaCovers, s.RetroAchievementsUsername, s.RetroAchievementsToken);
                    CommitSave(true);
                    LoadTab(_activeTabIndex);
                }
                else
                {
                    statusTxt.Text = res.Message;
                }
            });
        };
        btnRow.Children.Add(loginBtn);

        if (ra.IsLoggedIn)
        {
            var logoutBtn = new AuroraVolumetricButton { Height = 34, Padding = new Thickness(14, 0) };
            logoutBtn.Content = new TextBlock { Text = WindosLoc.T("SetRaBtnSignOut"), FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = GetDangerTextBrush(), HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
            logoutBtn.Click += (_, _) =>
            {
                ra.Logout();
                s.RetroAchievementsUsername = string.Empty;
                s.RetroAchievementsToken = string.Empty;
                s.RetroAchievementsPoints = 0;
                s.RetroAchievementsSoftcorePoints = 0;
                s.RetroAchievementsRank = 0;
                StormWindosUiState.Instance.Library.ConfigureCoverSources(s.ShowLibretroCovers, s.ShowRaCovers, string.Empty, string.Empty);
                CommitSave(true);
                LoadTab(_activeTabIndex);
            };
            btnRow.Children.Add(logoutBtn);
        }

        p.Children.Add(btnRow);
        p.Children.Add(statusTxt);

        var hcCheck = new AuroraNeonCheckBox
        {
            Label = WindosLoc.T("SetRaHardcoreLong"),
            IsChecked = s.RetroAchievementsHardcoreMode,
            Margin = new Thickness(0, 2)
        };
        hcCheck.IsCheckedChanged += (_, v) =>
        {
            if (StormWindosUiState.Instance.IsEmulationActive && v && !StormWindosUiState.Instance.Emulator.IsHardcoreMode)
            {
                _pendingHardcoreConfirm = true;
                LoadTab(_activeTabIndex);
                return;
            }
            _pendingHardcoreConfirm = false;
            StormWindosUiState.Instance.SetHardcoreModeFromUi(v);
            LoadTab(_activeTabIndex);
        };
        p.Children.Add(hcCheck);

        if (_pendingHardcoreConfirm && StormWindosUiState.Instance.IsEmulationActive)
        {
            var confirmCard = new Border
            {
                Padding = new Thickness(12, 9),
                CornerRadius = new CornerRadius(10),
                Background = new SolidColorBrush(Color.FromArgb(45, 245, 158, 11)),
                BorderBrush = new SolidColorBrush(Color.Parse("#F59E0B")),
                BorderThickness = new Thickness(1)
            };
            var cCol = new StackPanel { Spacing = 8 };
            cCol.Children.Add(new TextBlock
            {
                Text = WindosLoc.T("SetRaConfirmTitleMsg"),
                FontSize = 11.5,
                FontWeight = FontWeight.SemiBold,
                Foreground = StormThemeBrushes.PrimaryText,
                TextWrapping = TextWrapping.Wrap
            });
            var cBtns = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8 };
            var okBtn = new AuroraVolumetricButton { IsHero = true, Height = 30, Padding = new Thickness(12, 0) };
            okBtn.Content = new TextBlock { Text = WindosLoc.T("SetBtnConfirmRestart"), FontSize = 11, FontWeight = FontWeight.Bold, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center };
            okBtn.Click += (_, _) =>
            {
                _pendingHardcoreConfirm = false;
                StormWindosUiState.Instance.SetHardcoreModeFromUi(true);
                LoadTab(_activeTabIndex);
            };
            var cancelBtn = new AuroraVolumetricButton { Height = 30, Padding = new Thickness(12, 0) };
            cancelBtn.Content = new TextBlock { Text = WindosLoc.T("ActionCancel"), FontSize = 11, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
            cancelBtn.Click += (_, _) =>
            {
                _pendingHardcoreConfirm = false;
                LoadTab(_activeTabIndex);
            };
            cBtns.Children.Add(okBtn);
            cBtns.Children.Add(cancelBtn);
            cCol.Children.Add(cBtns);
            confirmCard.Child = cCol;
            p.Children.Add(confirmCard);
        }

        bool isHardcore = s.RetroAchievementsHardcoreMode;
        var rpCheck = CreateCheck(WindosLoc.T("SetRaRichPres"), isHardcore || s.RetroAchievementsRichPresence, v => s.RetroAchievementsRichPresence = v);
        rpCheck.IsEnabled = !isHardcore;
        rpCheck.Opacity = isHardcore ? 0.55 : 1.0;
        p.Children.Add(rpCheck);
        p.Children.Add(CreateCheck(WindosLoc.T("SetRaEnableChk"), s.RetroAchievementsEnabled, v => s.RetroAchievementsEnabled = v));
        p.Children.Add(CreateCheck(WindosLoc.T("SetRaEncoreChk"), s.RetroAchievementsEncoreMode, v => s.RetroAchievementsEncoreMode = v));
        var unoffCheck = CreateCheck(WindosLoc.T("SetRaUnofficialChk"), !isHardcore && s.RetroAchievementsUnofficial, v => s.RetroAchievementsUnofficial = v);
        unoffCheck.IsEnabled = !isHardcore;
        unoffCheck.Opacity = isHardcore ? 0.55 : 1.0;
        p.Children.Add(unoffCheck);
        p.Children.Add(CreateCheck(WindosLoc.T("SetRaNotifPopupsChk"), s.RetroAchievementsNotifications, v => s.RetroAchievementsNotifications = v));
        var lbCheck = CreateCheck(WindosLoc.T("SetRaLbEvalChk"), isHardcore || s.RetroAchievementsLeaderboards, v => s.RetroAchievementsLeaderboards = v);
        lbCheck.IsEnabled = !isHardcore;
        lbCheck.Opacity = isHardcore ? 0.55 : 1.0;
        p.Children.Add(lbCheck);
        p.Children.Add(CreateCheck(WindosLoc.T("SetRaLbPopupsChk"), s.RetroAchievementsShowLeaderboardPopups, v => s.RetroAchievementsShowLeaderboardPopups = v));
        p.Children.Add(CreateCheck(WindosLoc.T("SetRaChallengeIndChk"), s.RetroAchievementsProgressIndicators, v => { s.RetroAchievementsProgressIndicators = v; s.RetroAchievementsChallengeIndicators = v; }));

        var testBtn = new AuroraVolumetricButton { Height = 34, Padding = new Thickness(16, 0), HorizontalAlignment = HorizontalAlignment.Left, Margin = new Thickness(0, 6, 0, 0) };
        testBtn.Content = new TextBlock { Text = WindosLoc.T("RaTestConn"), FontSize = 11.5, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        testBtn.Click += async (_, _) =>
        {
            statusTxt.Text = WindosLoc.T("RaUiTestingServer");
            var (ok, _, details) = await ra.TestConnectionAsync();
            await Dispatcher.UIThread.InvokeAsync(() => statusTxt.Text = (ok ? "[OK] " : "[FAIL] ") + details);
        };
        p.Children.Add(testBtn);
    }

    private void BuildThemesTab(StackPanel p)
    {
        var s = StormWindosUiState.Instance.Settings;
        p.Children.Add(CreateSectionTitle(WindosLoc.T("SetSecThemes9")));

        (string Id, string Title, string Sub)[] themes =
        [
            ("MIDNIGHT", "STORM MIDNIGHT", "Deep Violet"),
            ("NIGHT", "STORM NIGHT", "OLED Dark"),
            ("DARK", "STORM DARK", "Slate Cyber"),
            ("DAY", "STORM DAY", "Light Mode"),
            ("FANTASY", "STORM FANTASY", "Royal Gold"),
            ("CYBERPUNK", "STORM CYBERPUNK", "Night City Neon"),
            ("WARHAMMER 40K", "STORM WARHAMMER 40K", "Imperial Gothic"),
            ("ELEMENTAL", "STORM ELEMENTAL", "Emerald Matrix"),
            ("STORM", "STORM AURORA", "Plasma Gradient")
        ];

        var themesGrid = new UniformGrid { Columns = 3 };
        foreach (var t in themes)
        {
            bool sel = string.Equals(AuroraThemeManager.Instance.CurrentTheme.Id, t.Id, StringComparison.OrdinalIgnoreCase);
            var btn = new Button
            {
                Margin = new Thickness(4),
                Padding = new Thickness(8, 6),
                Background = sel ? StormThemeBrushes.HoverSurface : StormThemeBrushes.CardSurface,
                BorderBrush = sel ? StormThemeBrushes.Accent : StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(1),
                CornerRadius = new CornerRadius(8),
                Cursor = new Cursor(StandardCursorType.Hand),
                HorizontalContentAlignment = HorizontalAlignment.Center
            };
            var st = new StackPanel { Spacing = 2, HorizontalAlignment = HorizontalAlignment.Center };
            st.Children.Add(new TextBlock { Text = t.Title, FontSize = 11, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText, HorizontalAlignment = HorizontalAlignment.Center, TextTrimming = TextTrimming.CharacterEllipsis });
            st.Children.Add(new TextBlock { Text = t.Sub, FontSize = 9.5, Foreground = StormThemeBrushes.SecondaryText, HorizontalAlignment = HorizontalAlignment.Center, TextTrimming = TextTrimming.CharacterEllipsis });
            btn.Content = st;
            btn.Click += (_, _) =>
            {
                AuroraTactileFeedbackService.Instance.PlayClick();
                s.Theme = t.Id;
                CommitSave();
                AuroraThemeManager.Instance.ApplyTheme(t.Id);
            };
            themesGrid.Children.Add(btn);
        }
        p.Children.Add(themesGrid);

        p.Children.Add(CreateSectionTitle(WindosLoc.T("SetSecAccents13")));
        var accentsWrap = new WrapPanel { Orientation = Orientation.Horizontal };
        foreach (var kind in Enum.GetValues<AuroraAccentKind>())
        {
            var (swatchColor, _) = AuroraThemeManager.ResolveAccentColors(AuroraThemeManager.Instance.CurrentTheme, kind);
            bool activeAccent = AuroraThemeManager.Instance.CurrentAccentOverride == kind;
            var swatchBtn = new Button
            {
                Margin = new Thickness(0, 0, 6, 6),
                Padding = new Thickness(8, 5),
                CornerRadius = new CornerRadius(8),
                Background = activeAccent ? StormThemeBrushes.HoverSurface : StormThemeBrushes.CardSurface,
                BorderBrush = activeAccent ? new SolidColorBrush(swatchColor) : StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(1),
                Cursor = new Cursor(StandardCursorType.Hand)
            };
            var row = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 6, VerticalAlignment = VerticalAlignment.Center };
            row.Children.Add(new Border { Width = 12, Height = 12, CornerRadius = new CornerRadius(6), Background = new SolidColorBrush(swatchColor) });
            row.Children.Add(new TextBlock { Text = kind == AuroraAccentKind.DefaultThemeAccent ? WindosLoc.T("SetAccentByTheme") : kind.ToString(), FontSize = 10.5, Foreground = StormThemeBrushes.PrimaryText });
            swatchBtn.Content = row;
            swatchBtn.Click += (_, _) =>
            {
                AuroraTactileFeedbackService.Instance.PlayClick();
                s.AccentName = kind.ToString();
                CommitSave();
                AuroraThemeManager.Instance.ApplyTheme(AuroraThemeManager.Instance.CurrentTheme.Id, kind);
            };
            accentsWrap.Children.Add(swatchBtn);
        }
        p.Children.Add(accentsWrap);

        p.Children.Add(CreateSectionTitle(WindosLoc.T("SetSecFonts10")));
        var fontsGrid = new UniformGrid { Columns = 2 };
        foreach (var preset in Enum.GetValues<AuroraTypographyPreset>())
        {
            bool activeFont = AuroraThemeManager.Instance.CurrentTypography == preset;
            var fBtn = new Button
            {
                Margin = new Thickness(3),
                Padding = new Thickness(8, 5),
                CornerRadius = new CornerRadius(6),
                Background = activeFont ? StormThemeBrushes.HoverSurface : StormThemeBrushes.CardSurface,
                BorderBrush = activeFont ? StormThemeBrushes.Accent : StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(1),
                Cursor = new Cursor(StandardCursorType.Hand),
                HorizontalContentAlignment = HorizontalAlignment.Center,
                Content = new TextBlock { Text = preset.ToString(), FontSize = 11, FontFamily = AuroraThemeManager.ResolveFontFamily(preset), Foreground = StormThemeBrushes.PrimaryText }
            };
            fBtn.Click += (_, _) =>
            {
                AuroraTactileFeedbackService.Instance.PlayClick();
                s.TypographyName = preset.ToString();
                CommitSave();
                AuroraThemeManager.Instance.ApplyTheme(AuroraThemeManager.Instance.CurrentTheme.Id, null, preset);
            };
            fontsGrid.Children.Add(fBtn);
        }
        p.Children.Add(fontsGrid);

        p.Children.Add(CreateSectionTitle(WindosLoc.T("SetSecLangUpdater")));
        double uiScaleInit = s.UiScaleFactor > 0.05 ? Math.Clamp(s.UiScaleFactor, 0.75, 1.50) : 1.00;
        p.Children.Add(CreateSlider(
            WindosUiLoc.T("SetUiScaleLabel"),
            0.75,
            1.50,
            uiScaleInit,
            "x",
            v =>
            {
                s.UiScaleFactor = Math.Clamp(v, 0.75, 1.50);
                StormWindosUiState.Instance.NotifyUiScaleChanged();
            },
            v => Math.Round(v * 20.0) / 20.0));
        p.Children.Add(CreateCheck(WindosUiLoc.T("SetMinimizeToTrayOnClose"), s.MinimizeToTrayOnClose, v => s.MinimizeToTrayOnClose = v));

        var langGrid = new UniformGrid { Columns = 4, Margin = new Thickness(0, 4, 0, 6) };
        foreach (var l in WindosLoc.SupportedLanguages)
        {
            bool activeLang = string.Equals(WindosLoc.CurrentLanguage, l.Code, StringComparison.OrdinalIgnoreCase);
            var lBtn = new Button
            {
                Margin = new Thickness(3),
                Padding = new Thickness(6, 5),
                Background = activeLang ? StormThemeBrushes.HoverSurface : StormThemeBrushes.CardSurface,
                BorderBrush = activeLang ? StormThemeBrushes.Accent : StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(1),
                CornerRadius = new CornerRadius(6),
                Cursor = new Cursor(StandardCursorType.Hand),
                HorizontalContentAlignment = HorizontalAlignment.Center,
                Content = new TextBlock { Text = l.NativeName, FontSize = 11, Foreground = StormThemeBrushes.PrimaryText, HorizontalAlignment = HorizontalAlignment.Center, TextTrimming = TextTrimming.CharacterEllipsis }
            };
            lBtn.Click += (_, _) =>
            {
                AuroraTactileFeedbackService.Instance.PlayClick();
                WindosLoc.CurrentLanguage = l.Code;
                s.Language = l.Code;
                CommitSave();
                LoadTab(_activeTabIndex);
            };
            langGrid.Children.Add(lBtn);
        }
        p.Children.Add(langGrid);
        p.Children.Add(CreateSectionTitle(WindosLoc.T("TvCalSectionTitle")));
        string[] tvCardLabels =
        [
            WindosLoc.T("CommonOffState"),
            WindosLoc.T("TvCalWhiteSnow"),
            "UEIT-0167",
            "TIT-0249",
            "SMPTE",
            "Philips PM5544",
            "EBU",
            "Telefunken FuBK",
            "RCA Indian Head",
        ];
        string[] tvCardIds = ["off", "white_snow", "ueit", "tit_0249", "smpte", "pm5544", "ebu", "fubk", "indian_head"];
        int tvIdx = Math.Max(0, Array.IndexOf(tvCardIds, (s.TvCalibrationMode ?? "off").Trim().ToLowerInvariant()));
        p.Children.Add(CreateCombo(
            WindosLoc.T("TvCalPatternLabel"),
            tvCardLabels,
            tvIdx,
            idx =>
            {
                s.TvCalibrationMode = tvCardIds[Math.Clamp(idx, 0, tvCardIds.Length - 1)];
                if (s.TvCalibrationMode == "off") s.TvCalibrationAsBackground = false;
                StormWindosUiState.Instance.SaveSettings();
                StormWindosUiState.Instance.NotifyTvCalibrationChanged();
            }));
        p.Children.Add(CreateCheck(
            WindosLoc.T("TvCalUseAsBackground"),
            s.TvCalibrationAsBackground,
            v =>
            {
                if (v && string.Equals(s.TvCalibrationMode, "off", StringComparison.OrdinalIgnoreCase))
                {
                    s.TvCalibrationMode = "white_snow";
                }
                s.TvCalibrationAsBackground = v;
                StormWindosUiState.Instance.SaveSettings();
                StormWindosUiState.Instance.NotifyTvCalibrationChanged();
            }));
        var tvPreviewBtn = new AuroraVolumetricButton { Height = 36, Padding = new Thickness(16, 0), HorizontalAlignment = HorizontalAlignment.Left };
        tvPreviewBtn.Content = new TextBlock
        {
            Text = WindosLoc.T("TvCalOpenFullscreen"),
            FontSize = 11.5,
            FontWeight = FontWeight.SemiBold,
            Foreground = StormThemeBrushes.PrimaryText,
            VerticalAlignment = VerticalAlignment.Center,
        };
        tvPreviewBtn.Click += (_, _) => StormWindosUiState.Instance.RequestTvCalibrationPreview();
        p.Children.Add(tvPreviewBtn);


        p.Children.Add(CreateCheck(WindosLoc.T("SetAutoCheckUpdatesChk"), s.AutoCheckUpdates, v => s.AutoCheckUpdates = v));
        int srcIdx = (s.DefaultUpdateSource ?? string.Empty).Trim().ToLowerInvariant() switch
        {
            "mirror" => 1,
            "github" => 2,
            _ => 0
        };
        p.Children.Add(CreateCombo(
            WindosLoc.T("DefaultUpdateSourceSetting"),
            ["STORM GAMES WORLD", WindosUiLoc.T("UpdateMirrorSource"), "GitHub"],
            srcIdx,
            idx => s.DefaultUpdateSource = idx switch
            {
                1 => "mirror",
                2 => "github",
                _ => "storm"
            }));
        p.Children.Add(CreateCheck(WindosLoc.T("AutoCheckGameUpdatesSetting"), s.AutoCheckGameUpdates, v =>
        {
            s.AutoCheckGameUpdates = v;
            if (v) _ = StormWindosUiState.Instance.RefreshCatalogAndUpdatesAsync(forceRefresh: false);
        }));

        var updBtn = new AuroraVolumetricButton { Height = 34, Padding = new Thickness(16, 0), HorizontalAlignment = HorizontalAlignment.Left };
        updBtn.Content = new TextBlock { Text = WindosLoc.T("SetBtnCheckUpdatesNow"), FontSize = 12, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        updBtn.Click += (_, _) => StormWindosUiState.Instance.RequestUpdateCheck(true);
        p.Children.Add(updBtn);

        p.Children.Add(CreateSectionTitle(WindosLoc.T("SetSecAboutOpenSource")));
        var aboutCard = new Border
        {
            Padding = new Thickness(14, 10),
            CornerRadius = new CornerRadius(10),
            Background = StormThemeBrushes.RowSurface,
            BorderBrush = StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1)
        };
        var aboutCol = new StackPanel { Spacing = 8 };
        aboutCol.Children.Add(new TextBlock
        {
            Text = WindosLoc.Format("SetAboutMplDescFmt", WindosLoc.AppVersion.TrimStart('v', 'V') == "1.0.0" ? "1.10.4" : WindosLoc.AppVersion.TrimStart('v', 'V')),
            FontSize = 11.5,
            Foreground = StormThemeBrushes.BodyText,
            TextWrapping = TextWrapping.Wrap
        });
        aboutCol.Children.Add(new TextBlock
        {
            Text = $"{WindosLoc.T("GpuRendererLabel")} {SkiaLcdViewportControl.ActiveRendererInfo} | {WindosLoc.T("GpuMinReqLabel")} | OS: {Environment.OSVersion.Version} ({(Environment.Is64BitOperatingSystem ? "x64" : "x86")})",
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        });
        var linksWrap = new WrapPanel { Orientation = Orientation.Horizontal };
        linksWrap.Children.Add(CreateExternalLinkBtn($"{WindosLoc.T("PrivacyPolicyLink")} (PRIVACY_POLICY.md)", "https://github.com/ReiKatari/STORM_WINDOS/blob/main/PRIVACY_POLICY.md"));
        linksWrap.Children.Add(CreateExternalLinkBtn($"{WindosLoc.T("ThirdPartyLicensesLink")} (THIRD_PARTY_LICENSES.md)", "https://github.com/ReiKatari/STORM_WINDOS/blob/main/THIRD_PARTY_LICENSES.md"));
        linksWrap.Children.Add(CreateExternalLinkBtn(WindosLoc.T("SetGithubSourceBtn"), "https://github.com/ReiKatari/STORM_WINDOS"));
        aboutCol.Children.Add(linksWrap);
        aboutCard.Child = aboutCol;
        p.Children.Add(aboutCard);
    }

    private static AuroraVolumetricButton CreateExternalLinkBtn(string label, string url)
    {
        var btn = new AuroraVolumetricButton { Height = 30, Padding = new Thickness(12, 0), Margin = new Thickness(0, 0, 8, 6) };
        btn.Content = new TextBlock
        {
            Text = label,
            FontSize = 11,
            FontWeight = FontWeight.SemiBold,
            Foreground = StormThemeBrushes.Accent,
            VerticalAlignment = VerticalAlignment.Center
        };
        btn.Click += (_, _) =>
        {
            try
            {
                Process.Start(new ProcessStartInfo(url) { UseShellExecute = true });
            }
            catch { }
        };
        return btn;
    }

    private static TextBlock CreateSectionTitle(string title) => new()
    {
        Text = title.ToUpperInvariant(),
        FontSize = 11,
        FontWeight = FontWeight.Bold,
        Foreground = StormThemeBrushes.Accent,
        Margin = new Thickness(0, 6, 0, 2),
        TextWrapping = TextWrapping.Wrap
    };

    private Control CreateCheck(string label, bool initial, Action<bool> onChange, string? tooltip = null)
    {
        var cb = new AuroraNeonCheckBox { Label = label, IsChecked = initial, Margin = new Thickness(0, 2) };
        cb.IsCheckedChanged += (_, chk) =>
        {
            onChange(chk);
            CommitSave();
        };
        StormTooltipHelper.SetTip(cb, tooltip ?? label);
        return cb;
    }

    private Grid CreateSlider(string label, double min, double max, double initial, string unit, Action<double> onChange, Func<double, double>? quantize = null, string? tooltip = null)
    {
        double initVal = quantize != null ? quantize(initial) : initial;
        var g = new Grid { Margin = new Thickness(0, 4), RowDefinitions = new RowDefinitions("Auto,Auto") };
        var lbl = new TextBlock { Text = $"{label} {initVal:0.##} {unit}", FontSize = 11, Foreground = StormThemeBrushes.BodyText, TextWrapping = TextWrapping.Wrap };
        g.Children.Add(lbl);
        var slider = new AuroraVolumetricSlider { Minimum = min, Maximum = max, Value = Math.Clamp(initVal, min, max), Height = 24 };
        slider.ValueChanged += (_, val) =>
        {
            double qv = quantize != null ? quantize(val) : val;
            lbl.Text = $"{label} {qv:0.##} {unit}";
            onChange(qv);
            ScheduleDebouncedSave();
        };
        StormTooltipHelper.SetTip(g, tooltip ?? label);
        StormTooltipHelper.SetTip(slider, tooltip ?? label);
        g.Children.Add(slider);
        Grid.SetRow(slider, 1);
        return g;
    }

    private Grid CreateCombo(string label, string[] options, int selectedIndex, Action<int> onSelect, bool reloadAfter = false, string? tooltip = null)
    {
        var g = new Grid { ColumnDefinitions = new ColumnDefinitions("*,210"), Margin = new Thickness(0, 4) };
        g.Children.Add(new TextBlock
        {
            Text = label,
            FontSize = 11.5,
            Foreground = StormThemeBrushes.BodyText,
            VerticalAlignment = VerticalAlignment.Center,
            TextWrapping = TextWrapping.Wrap,
            Margin = new Thickness(0, 0, 12, 0)
        });
        var combo = new ComboBox
        {
            HorizontalAlignment = HorizontalAlignment.Stretch,
            MinWidth = 0,
            ItemsSource = options,
            SelectedIndex = Math.Clamp(selectedIndex, 0, Math.Max(0, options.Length - 1))
        };
        combo.SelectionChanged += (_, _) =>
        {
            if (combo.SelectedIndex >= 0)
            {
                onSelect(combo.SelectedIndex);
                CommitSave();
                if (reloadAfter)
                {
                    Dispatcher.UIThread.Post(ReloadActiveTabPreservingScroll);
                }
            }
        };
        StormTooltipHelper.SetTip(g, tooltip ?? label);
        StormTooltipHelper.SetTip(combo, tooltip ?? label);
        g.Children.Add(combo);
        Grid.SetColumn(combo, 1);
        return g;
    }

    private Grid CreateTextRow(string label, string initial, Action<string> onChange, string? tooltip = null)
    {
        var g = new Grid { ColumnDefinitions = new ColumnDefinitions("*,210"), Margin = new Thickness(0, 4) };
        g.Children.Add(new TextBlock
        {
            Text = label,
            FontSize = 11.5,
            Foreground = StormThemeBrushes.BodyText,
            VerticalAlignment = VerticalAlignment.Center,
            TextWrapping = TextWrapping.Wrap,
            Margin = new Thickness(0, 0, 12, 0)
        });
        var tb = new TextBox { Text = initial, Height = 30, MinWidth = 0 };
        tb.TextChanged += (_, _) =>
        {
            onChange(tb.Text ?? string.Empty);
            ScheduleDebouncedSave();
        };
        StormTooltipHelper.SetTip(g, tooltip ?? label);
        StormTooltipHelper.SetTip(tb, tooltip ?? label);
        g.Children.Add(tb);
        Grid.SetColumn(tb, 1);
        return g;
    }

    private Grid CreatePathRow(string label, string initial, string[] patterns, Action<string> onTextChange, Action<string> onPicked, string? tooltip = null)
    {
        var g = new Grid { ColumnDefinitions = new ColumnDefinitions("*,180,Auto"), Margin = new Thickness(0, 4) };
        g.Children.Add(new TextBlock
        {
            Text = label,
            FontSize = 11.5,
            Foreground = StormThemeBrushes.BodyText,
            VerticalAlignment = VerticalAlignment.Center,
            TextWrapping = TextWrapping.Wrap,
            Margin = new Thickness(0, 0, 12, 0)
        });
        var tb = new TextBox { Text = initial, Height = 30, MinWidth = 0 };
        tb.TextChanged += (_, _) => onTextChange(tb.Text ?? string.Empty);
        StormTooltipHelper.SetTip(g, tooltip ?? label);
        StormTooltipHelper.SetTip(tb, tooltip ?? label);
        g.Children.Add(tb);
        Grid.SetColumn(tb, 1);
        var btn = new Button
        {
            Content = WindosLoc.T("BtnBrowse"),
            Foreground = StormThemeBrushes.PrimaryText,
            Height = 30,
            Margin = new Thickness(6, 0, 0, 0),
            Padding = new Thickness(10, 0),
            Cursor = new Cursor(StandardCursorType.Hand)
        };
        StormTooltipHelper.SetTip(btn, WindosLoc.T("BtnBrowse"));
        btn.Click += async (_, _) =>
        {
            var top = TopLevel.GetTopLevel(this);
            if (top?.StorageProvider == null) return;
            var files = await top.StorageProvider.OpenFilePickerAsync(new FilePickerOpenOptions
            {
                Title = label,
                AllowMultiple = false,
                FileTypeFilter = [new FilePickerFileType(label) { Patterns = patterns }, FilePickerFileTypes.All]
            });
            string? path = files.Count > 0 ? files[0].TryGetLocalPath() : null;
            if (!string.IsNullOrWhiteSpace(path))
            {
                tb.Text = path;
                onPicked(path);
            }
        };
        g.Children.Add(btn);
        Grid.SetColumn(btn, 2);
        return g;
    }
}
