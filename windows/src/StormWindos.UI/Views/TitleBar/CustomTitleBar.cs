// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Threading;
using Avalonia.VisualTree;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Services;
using Storm.AuroraFluid.Kit.Themes;
using StormWindos.Core.Configuration;
using StormWindos.Core.Engine;
using StormWindos.Core.Library;
using StormWindos.Core.Localization;
using StormWindos.Core.Native;
using StormWindos.UI.Common;

namespace StormWindos.UI.Views.TitleBar;

/// <summary>
/// Custom desktop TitleBar with zero native OS chrome collisions:
/// clean STORM WINDOS version title (without 'v'), live Core/FPS/IPX/Theme pills,
/// full-strip window drag + double-click maximize/restore, and theme-aware 42x32 window controls.
/// </summary>
public class CustomTitleBar : Grid
{
    private readonly Window? _hostWindow;
    private readonly Border _corePill;
    private readonly Border _fpsPill;
    private readonly Border _netPill;
    private readonly Border _themePill;
    private readonly TextBlock _titleBrand;
    private readonly TextBlock _versionLabel;
    private readonly TextBlock _coreText;
    private readonly TextBlock _fpsText;
    private readonly TextBlock _netText;
    private readonly TextBlock _themeLabelText;
    private readonly List<TextBlock> _pillLabels = [];
    private readonly List<(Border Pill, Color Accent)> _pillBorders = [];
    private readonly List<AuroraVectorIcon> _windowIcons = [];
    private readonly Button _minBtn;
    private readonly Button _maxBtn;
    private readonly Button _closeBtn;
    private readonly AuroraVectorIcon _minIcon;
    private readonly AuroraVectorIcon _maxIcon;
    private readonly AuroraVectorIcon _closeIcon;
    private bool _isCloseHovered;
    private bool _isIdleReady = true;
    private long _lastFpsPostTickMs;

    public CustomTitleBar(Window? hostWindow = null)
    {
        _hostWindow = hostWindow;
        Height = 42;
        Background = Brushes.Transparent;
        VerticalAlignment = VerticalAlignment.Top;

        ColumnDefinitions = new ColumnDefinitions("Auto,Auto,*,Auto");

        // 1. App Title (ALL CAPS, single space, no 'v')
        var titleStack = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            VerticalAlignment = VerticalAlignment.Center,
            Margin = new Thickness(14, 0, 14, 0),
            Spacing = 6
        };

        var appIcon = new AuroraVectorIcon
        {
            Kind = AuroraIconKind.LibraryGrid,
            Size = 18,
            VerticalAlignment = VerticalAlignment.Center
        };

        _titleBrand = new TextBlock
        {
            Text = "STORM WINDOS",
            FontSize = 13,
            FontWeight = FontWeight.Bold,
            VerticalAlignment = VerticalAlignment.Center
        };

        _versionLabel = new TextBlock
        {
            Text = WindosLoc.AppVersion.TrimStart('v', 'V'),
            FontSize = 11,
            FontWeight = FontWeight.SemiBold,
            VerticalAlignment = VerticalAlignment.Center
        };

        titleStack.Children.Add(appIcon);
        titleStack.Children.Add(_titleBrand);
        titleStack.Children.Add(_versionLabel);
        SetColumn(titleStack, 0);
        Children.Add(titleStack);

        // 2. Hardware & Status Badges (4 pills)
        var badgesStack = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            VerticalAlignment = VerticalAlignment.Center,
            Spacing = 8
        };

        _coreText = CreatePillLabel("STORM CORE");
        _corePill = CreateCustomPill(AuroraIconKind.TurnipDriver, _coreText, Color.Parse("#10B981"));
        badgesStack.Children.Add(_corePill);

        _fpsText = CreatePillLabel(WindosLoc.T("StatusReady"));
        _fpsPill = CreateCustomPill(AuroraIconKind.SpeedGauge, _fpsText, Color.Parse("#06B6D4"));
        badgesStack.Children.Add(_fpsPill);

        _netText = CreatePillLabel(FormatNetStatus());
        _netPill = CreateCustomPill(AuroraIconKind.WifiGlobe, _netText, Color.Parse("#818CF8"));
        badgesStack.Children.Add(_netPill);

        _themeLabelText = CreatePillLabel(AuroraThemeManager.Instance.CurrentTheme.DisplayName);
        _themePill = CreateCustomPill(AuroraIconKind.ThemePalette, _themeLabelText, Color.Parse("#A855F7"));
        _themePill.Tag = "Interactive";
        _themePill.Cursor = new Cursor(StandardCursorType.Hand);
        _themePill.PointerPressed += (_, e) =>
        {
            e.Handled = true;
            AuroraTactileFeedbackService.Instance.PlayClick();
            CycleTheme();
        };
        badgesStack.Children.Add(_themePill);

        SetColumn(badgesStack, 1);
        Children.Add(badgesStack);

        // 3. Middle Draggable Area
        var dragArea = new Border
        {
            Background = Brushes.Transparent,
            HorizontalAlignment = HorizontalAlignment.Stretch,
            VerticalAlignment = VerticalAlignment.Stretch
        };
        SetColumn(dragArea, 2);
        Children.Add(dragArea);

        PointerPressed += (_, e) =>
        {
            if (e.GetCurrentPoint(this).Properties.IsLeftButtonPressed && !IsInteractiveElement(e.Source as Visual))
            {
                var w = _hostWindow ?? (VisualRoot as Window);
                w?.BeginMoveDrag(e);
            }
        };
        DoubleTapped += (_, e) =>
        {
            if (!IsInteractiveElement(e.Source as Visual))
            {
                ToggleMaximize();
            }
        };

        // 4. Window Control Buttons (42x32px filled)
        var winControls = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            VerticalAlignment = VerticalAlignment.Top,
            Margin = new Thickness(8, 0, 0, 0)
        };

        (_minBtn, _minIcon) = CreateWindowControlButton(AuroraIconKind.WindowMinimize, () =>
        {
            var w = _hostWindow ?? (VisualRoot as Window);
            if (w != null) w.WindowState = WindowState.Minimized;
        }, isClose: false);

        (_maxBtn, _maxIcon) = CreateWindowControlButton(AuroraIconKind.WindowMaximize, ToggleMaximize, isClose: false);

        (_closeBtn, _closeIcon) = CreateWindowControlButton(AuroraIconKind.WindowClose, () =>
        {
            var w = _hostWindow ?? (VisualRoot as Window);
            w?.Close();
        }, isClose: true);

        _closeBtn.PointerEntered += (_, _) =>
        {
            _isCloseHovered = true;
            _closeBtn.Background = new SolidColorBrush(Color.Parse("#E81123"));
            _closeIcon.CustomColorOverride = Brushes.White;
        };
        _closeBtn.PointerExited += (_, _) =>
        {
            _isCloseHovered = false;
            _closeBtn.Background = Brushes.Transparent;
            _closeIcon.CustomColorOverride = StormThemeBrushes.PrimaryText;
        };

        winControls.Children.Add(_minBtn);
        winControls.Children.Add(_maxBtn);
        winControls.Children.Add(_closeBtn);
        SetColumn(winControls, 3);
        Children.Add(winControls);

        if (_hostWindow != null)
        {
            _hostWindow.PropertyChanged += (_, change) =>
            {
                if (change.Property == Window.WindowStateProperty)
                {
                    UpdateMaximizeIcon(_hostWindow.WindowState == WindowState.Maximized);
                }
            };
            UpdateMaximizeIcon(_hostWindow.WindowState == WindowState.Maximized);
        }

        AttachedToVisualTree += (_, _) =>
        {
            WindosLoc.LanguageChanged -= OnLanguageChanged;
            WindosLoc.LanguageChanged += OnLanguageChanged;
            StormWindosUiState.Instance.SettingsSaved -= RefreshLiveTelemetry;
            StormWindosUiState.Instance.SettingsSaved += RefreshLiveTelemetry;
            StormWindosUiState.Instance.Emulator.FrameCompleted -= OnFrameCompleted;
            StormWindosUiState.Instance.Emulator.FrameCompleted += OnFrameCompleted;
            StormWindosUiState.Instance.EmulationStarted -= OnEmulationStarted;
            StormWindosUiState.Instance.EmulationStarted += OnEmulationStarted;
            StormWindosUiState.Instance.EmulationStopped -= OnEmulationStopped;
            StormWindosUiState.Instance.EmulationStopped += OnEmulationStopped;
            RefreshLiveTelemetry();
        };

        DetachedFromVisualTree += (_, _) =>
        {
            WindosLoc.LanguageChanged -= OnLanguageChanged;
            StormWindosUiState.Instance.SettingsSaved -= RefreshLiveTelemetry;
            StormWindosUiState.Instance.Emulator.FrameCompleted -= OnFrameCompleted;
            StormWindosUiState.Instance.EmulationStarted -= OnEmulationStarted;
            StormWindosUiState.Instance.EmulationStopped -= OnEmulationStopped;
        };

        StormThemeBrushes.BindTheme(this, ApplyTheme);
        RefreshLiveTelemetry();
    }

    public void UpdateMaximizeIcon(bool isMaximized)
    {
        _maxIcon.Kind = isMaximized ? AuroraIconKind.WindowRestore : AuroraIconKind.WindowMaximize;
    }

    private void ApplyTheme()
    {
        var theme = AuroraThemeManager.Instance.CurrentTheme;
        _themeLabelText.Text = theme.DisplayName;
        _titleBrand.Foreground = StormThemeBrushes.Accent;
        _versionLabel.Foreground = StormThemeBrushes.SecondaryText;

        var pillTextBrush = StormThemeBrushes.PrimaryText;
        foreach (var lbl in _pillLabels)
        {
            lbl.Foreground = pillTextBrush;
        }

        foreach (var (pill, acc) in _pillBorders)
        {
            pill.Background = StormThemeBrushes.BadgeFill(acc);
            pill.BorderBrush = StormThemeBrushes.BadgeBorder(acc);
        }

        var winIconBrush = StormThemeBrushes.PrimaryText;
        foreach (var icon in _windowIcons)
        {
            icon.CustomColorOverride = winIconBrush;
        }
        if (_isCloseHovered)
        {
            _closeIcon.CustomColorOverride = Brushes.White;
        }
    }

    private static string FormatNetStatus()
    {
        var link = StormWindosUiState.Instance.Emulator.GetLinkStatus();
        if (link.Connected && link.Mode != StormLinkMode.None)
        {
            return link.Mode switch
            {
                StormLinkMode.IpxNetwork => "IPX Online",
                StormLinkMode.SerialNullModem => "Serial COM",
                _ => $"Link ({link.PlayerCount})"
            };
        }
        return "IPX + Serial";
    }

    private void OnLanguageChanged(string _)
    {
        Dispatcher.UIThread.Post(() =>
        {
            if (_isIdleReady || !StormWindosUiState.Instance.IsEmulationActive)
            {
                RefreshLiveTelemetry();
            }
        });
    }

    private void OnEmulationStarted(WindosRomRecord _) => Dispatcher.UIThread.Post(RefreshLiveTelemetry);
    private void OnEmulationStopped() => Dispatcher.UIThread.Post(RefreshLiveTelemetry);

    private void OnFrameCompleted(GbcaFrameMetrics metrics)
    {
        long now = Environment.TickCount64;
        long prev = Interlocked.Read(ref _lastFpsPostTickMs);
        if (now - prev < 240) return;
        if (Interlocked.CompareExchange(ref _lastFpsPostTickMs, now, prev) != prev) return;

        Dispatcher.UIThread.Post(() =>
        {
            if (!StormWindosUiState.Instance.IsEmulationActive) return;
            _isIdleReady = false;
            _fpsText.Text = StormWindosUiState.Instance.IsPaused
                ? WindosLoc.T("TrayPause")
                : (metrics.MeasuredFps > 0.1 ? $"{metrics.MeasuredFps:0.0} FPS" : "60.0 FPS");
            _coreText.Text = string.IsNullOrWhiteSpace(metrics.ActiveCore)
                ? "STORM CORE"
                : $"{metrics.ActiveCore} | {metrics.Width}x{metrics.Height}";
            _netText.Text = FormatNetStatus();
        });
    }

    private void RefreshLiveTelemetry()
    {
        _netText.Text = FormatNetStatus();
        if (StormWindosUiState.Instance.IsEmulationActive)
        {
            _isIdleReady = false;
            var m = StormWindosUiState.Instance.LastMetrics;
            _fpsText.Text = StormWindosUiState.Instance.IsPaused
                ? WindosLoc.T("TrayPause")
                : (m.MeasuredFps > 0.1 ? $"{m.MeasuredFps:0.0} FPS" : "60.0 FPS");
            _coreText.Text = string.IsNullOrWhiteSpace(m.ActiveCore)
                ? "STORM CORE"
                : $"{m.ActiveCore} | {m.Width}x{m.Height}";
        }
        else
        {
            _isIdleReady = true;
            _fpsText.Text = WindosLoc.T("StatusReady");
            _coreText.Text = "STORM CORE";
        }
    }

    protected override void OnPropertyChanged(AvaloniaPropertyChangedEventArgs change)
    {
        base.OnPropertyChanged(change);
        if (change.Property == BoundsProperty && Bounds.Width > 0)
        {
            _corePill.IsVisible = Bounds.Width >= 780;
            _netPill.IsVisible = Bounds.Width >= 940;
        }
    }

    private bool IsInteractiveElement(Visual? source)
    {
        Visual? cur = source;
        while (cur != null && cur != this)
        {
            if (cur is Button) return true;
            if (cur is Border b && Equals(b.Tag, "Interactive")) return true;
            cur = cur.GetVisualParent();
        }
        return false;
    }

    private void ToggleMaximize()
    {
        var w = _hostWindow ?? (VisualRoot as Window);
        if (w == null) return;

        if (w.WindowState == WindowState.FullScreen)
        {
            StormWindosUiState.Instance.RequestToggleFullscreen();
            return;
        }

        w.WindowState = w.WindowState == WindowState.Maximized
            ? WindowState.Normal
            : WindowState.Maximized;
        UpdateMaximizeIcon(w.WindowState == WindowState.Maximized);
    }

    private static void CycleTheme()
    {
        string[] themes =
        [
            AuroraThemeManager.ThemeMidnight,
            AuroraThemeManager.ThemeNight,
            AuroraThemeManager.ThemeDark,
            AuroraThemeManager.ThemeDay,
            AuroraThemeManager.ThemeFantasy,
            AuroraThemeManager.ThemeCyberpunk,
            AuroraThemeManager.ThemeWarhammer40K,
            AuroraThemeManager.ThemeElemental,
            AuroraThemeManager.ThemeStorm
        ];
        int idx = Array.IndexOf(themes, AuroraThemeManager.Instance.CurrentTheme.Id);
        string next = themes[(idx + 1) % themes.Length];
        AuroraThemeManager.Instance.ApplyTheme(next);
        StormWindosUiState.Instance.Settings.Theme = next;
        StormWindosUiState.Instance.SaveSettings();
    }

    private TextBlock CreatePillLabel(string text)
    {
        var tb = new TextBlock
        {
            Text = text,
            FontSize = 10.5,
            FontWeight = FontWeight.Medium,
            VerticalAlignment = VerticalAlignment.Center
        };
        _pillLabels.Add(tb);
        return tb;
    }

    private Border CreateCustomPill(AuroraIconKind icon, Control textControl, Color accent)
    {
        var border = new Border
        {
            Background = StormThemeBrushes.BadgeFill(accent),
            BorderBrush = StormThemeBrushes.BadgeBorder(accent),
            BorderThickness = new Thickness(1),
            CornerRadius = new CornerRadius(12),
            Padding = new Thickness(8, 3),
            VerticalAlignment = VerticalAlignment.Center
        };
        _pillBorders.Add((border, accent));

        var stack = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 5,
            VerticalAlignment = VerticalAlignment.Center
        };
        stack.Children.Add(new AuroraVectorIcon { Kind = icon, Size = 13, VerticalAlignment = VerticalAlignment.Center });
        stack.Children.Add(textControl);
        border.Child = stack;
        return border;
    }

    private (Button Button, AuroraVectorIcon Icon) CreateWindowControlButton(AuroraIconKind iconKind, Action action, bool isClose)
    {
        var btn = new Button
        {
            Width = 42,
            Height = 32,
            Padding = new Thickness(0),
            Background = Brushes.Transparent,
            BorderThickness = new Thickness(0),
            CornerRadius = new CornerRadius(0),
            Cursor = new Cursor(StandardCursorType.Hand),
            HorizontalContentAlignment = HorizontalAlignment.Center,
            VerticalContentAlignment = VerticalAlignment.Center
        };

        var iconCtrl = new AuroraVectorIcon
        {
            Kind = iconKind,
            Size = 12,
            CustomColorOverride = StormThemeBrushes.PrimaryText,
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center
        };
        _windowIcons.Add(iconCtrl);
        btn.Content = iconCtrl;

        btn.PointerEntered += (_, _) =>
        {
            if (isClose)
            {
                btn.Background = new SolidColorBrush(Color.Parse("#E81123"));
                iconCtrl.CustomColorOverride = Brushes.White;
            }
            else
            {
                btn.Background = StormThemeBrushes.IsDark
                    ? new SolidColorBrush(Color.FromArgb(40, 255, 255, 255))
                    : new SolidColorBrush(Color.FromArgb(26, 15, 23, 42));
                iconCtrl.CustomColorOverride = StormThemeBrushes.PrimaryText;
            }
        };

        btn.PointerExited += (_, _) =>
        {
            btn.Background = Brushes.Transparent;
            iconCtrl.CustomColorOverride = StormThemeBrushes.PrimaryText;
        };

        btn.Click += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            action();
        };

        return (btn, iconCtrl);
    }
}
