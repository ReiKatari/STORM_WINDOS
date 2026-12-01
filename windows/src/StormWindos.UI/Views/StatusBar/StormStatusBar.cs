// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Services;
using StormWindos.Core.Configuration;
using StormWindos.Core.Engine;
using StormWindos.Core.Library;
using StormWindos.Core.Localization;
using StormWindos.UI.Common;

namespace StormWindos.UI.Views.StatusBar;

/// <summary>
/// Canonical localized Bottom Status Bar with 3 middle telemetry items
/// (Core Backend Tier, Audio Mute &amp; Latency, Live Emulation/Network Status) and dd.MM.yyyy HH:mm clock.
/// </summary>
public class StormStatusBar : Border
{
    private readonly TextBlock _countText;
    private readonly TextBlock _coreTierText;
    private readonly TextBlock _audioText;
    private readonly TextBlock _statusText;
    private readonly TextBlock _clockText;
    private readonly DispatcherTimer _timer;
    private long _lastMetricsPostTickMs;
    private long _notificationUntilTickMs;

    public StormStatusBar()
    {
        Height = 28;
        BorderThickness = new Thickness(0, 1, 0, 0);
        Padding = new Thickness(14, 0);

        var grid = new Grid { ColumnDefinitions = new ColumnDefinitions("Auto,*,Auto") };

        var leftStack = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 6, VerticalAlignment = VerticalAlignment.Center };
        leftStack.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.LibraryGrid, Size = 13, VerticalAlignment = VerticalAlignment.Center });
        _countText = new TextBlock { Text = WindosLoc.FormatGamesCount(0), FontSize = 11, VerticalAlignment = VerticalAlignment.Center };
        leftStack.Children.Add(_countText);
        grid.Children.Add(leftStack);

        var midStack = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 16,
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center
        };

        // 1. Core / GPU Backend Tier
        var coreRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 4 };
        coreRow.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.VulkanFlame, Size = 13, VerticalAlignment = VerticalAlignment.Center });
        _coreTierText = new TextBlock { Text = FormatCoreTierText(), FontSize = 10.5, VerticalAlignment = VerticalAlignment.Center };
        coreRow.Children.Add(_coreTierText);
        midStack.Children.Add(coreRow);

        // 2. Audio Mute & Latency
        var audioRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 4 };
        audioRow.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.AudioWaveDsp, Size = 13, VerticalAlignment = VerticalAlignment.Center });
        _audioText = new TextBlock { Text = FormatAudioText(), FontSize = 10.5, VerticalAlignment = VerticalAlignment.Center };
        audioRow.Children.Add(_audioText);
        midStack.Children.Add(audioRow);

        // 3. Live Session / Cores Status
        var msgRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 4 };
        msgRow.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.WifiGlobe, Size = 13, VerticalAlignment = VerticalAlignment.Center });
        _statusText = new TextBlock { Text = WindosLoc.T("StatusCoresReady"), FontSize = 10.5, VerticalAlignment = VerticalAlignment.Center };
        msgRow.Children.Add(_statusText);
        midStack.Children.Add(msgRow);

        grid.Children.Add(midStack);
        Grid.SetColumn(midStack, 1);

        _clockText = new TextBlock
        {
            Text = $"{DateTime.Now:dd.MM.yyyy HH:mm}",
            FontSize = 11,
            VerticalAlignment = VerticalAlignment.Center
        };
        grid.Children.Add(_clockText);
        Grid.SetColumn(_clockText, 2);

        Child = grid;

        _timer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(500) };
        _timer.Tick += (_, _) =>
        {
            _clockText.Text = $"{DateTime.Now:dd.MM.yyyy HH:mm}";
            _audioText.Text = FormatAudioText();
            _coreTierText.Text = FormatCoreTierText();
        };
        _timer.Start();

        StormWindosUiState.Instance.Library.LibraryChanged += UpdateCount;
        StormWindosUiState.Instance.FilterChanged += UpdateCount;
        StormWindosUiState.Instance.SettingsSaved += () => Dispatcher.UIThread.Post(RefreshLiveIndicators);
        StormWindosUiState.Instance.StatusNotification += msg =>
        {
            if (!string.IsNullOrWhiteSpace(msg))
            {
                Dispatcher.UIThread.Post(() =>
                {
                    _notificationUntilTickMs = Environment.TickCount64 + 4000;
                    _statusText.Text = msg;
                    DispatcherTimer.RunOnce(() =>
                    {
                        if (Environment.TickCount64 >= _notificationUntilTickMs)
                        {
                            ResetIdleStatusText();
                        }
                    }, TimeSpan.FromSeconds(4));
                });
            }
        };

        AttachedToVisualTree += (_, _) =>
        {
            WindosLoc.LanguageChanged -= OnLanguageChanged;
            WindosLoc.LanguageChanged += OnLanguageChanged;
            StormWindosUiState.Instance.Emulator.FrameCompleted -= OnFrameCompleted;
            StormWindosUiState.Instance.Emulator.FrameCompleted += OnFrameCompleted;
            StormWindosUiState.Instance.EmulationStarted -= OnEmulationStarted;
            StormWindosUiState.Instance.EmulationStarted += OnEmulationStarted;
            StormWindosUiState.Instance.EmulationStopped -= OnEmulationStopped;
            StormWindosUiState.Instance.EmulationStopped += OnEmulationStopped;
            ApplyLocalization();
        };

        DetachedFromVisualTree += (_, _) =>
        {
            WindosLoc.LanguageChanged -= OnLanguageChanged;
            StormWindosUiState.Instance.Emulator.FrameCompleted -= OnFrameCompleted;
            StormWindosUiState.Instance.EmulationStarted -= OnEmulationStarted;
            StormWindosUiState.Instance.EmulationStopped -= OnEmulationStopped;
        };

        StormThemeBrushes.BindTheme(this, () =>
        {
            Background = StormThemeBrushes.ChromeSurface;
            BorderBrush = StormThemeBrushes.SubtleBorder;
            _countText.Foreground = StormThemeBrushes.BodyText;
            _coreTierText.Foreground = StormThemeBrushes.IsDark
                ? new SolidColorBrush(Color.Parse("#10B981"))
                : new SolidColorBrush(Color.Parse("#047857"));
            _audioText.Foreground = StormThemeBrushes.IsDark
                ? StormThemeBrushes.Accent
                : new SolidColorBrush(Color.Parse("#0369A1"));
            _statusText.Foreground = StormThemeBrushes.IsDark
                ? StormThemeBrushes.AccentSecondary
                : StormThemeBrushes.PrimaryText;
            _clockText.Foreground = StormThemeBrushes.SecondaryText;
        });

        UpdateCount();
    }

    private static string FormatCoreTierText()
    {
        var state = StormWindosUiState.Instance;
        if (state.IsEmulationActive)
        {
            var m = state.LastMetrics;
            if (!string.IsNullOrWhiteSpace(m.ActiveCore)) return m.ActiveCore;
        }
        return state.SelectedRom != null
            ? state.ResolveEffectiveCoreName(state.SelectedRom.Platform)
            : "STORM CORE";
    }

    private static string FormatAudioText()
    {
        var state = StormWindosUiState.Instance;
        if (state.Settings.AudioMuted)
        {
            return WindosUiLoc.T("StatusAudioMuted");
        }
        int latencyMs = state.Settings.DynamicRateControl ? 16 : 24;
        return $"{WindosLoc.T("StatusAudioDsp")} | {WindosUiLoc.Format("StatusAudioLatencyFmt", latencyMs)}";
    }

    private void OnEmulationStarted(WindosRomRecord _)
    {
        Dispatcher.UIThread.Post(RefreshLiveIndicators);
    }

    private void OnEmulationStopped()
    {
        Dispatcher.UIThread.Post(RefreshLiveIndicators);
    }

    private void RefreshLiveIndicators()
    {
        _coreTierText.Text = FormatCoreTierText();
        _audioText.Text = FormatAudioText();
        if (Environment.TickCount64 >= _notificationUntilTickMs)
        {
            ResetIdleStatusText();
        }
    }

    private void OnFrameCompleted(GbcaFrameMetrics metrics)
    {
        if (Environment.TickCount64 < _notificationUntilTickMs) return;
        long now = Environment.TickCount64;
        long prev = Interlocked.Read(ref _lastMetricsPostTickMs);
        if (now - prev < 240) return;
        if (Interlocked.CompareExchange(ref _lastMetricsPostTickMs, now, prev) != prev) return;

        Dispatcher.UIThread.Post(() =>
        {
            if (!StormWindosUiState.Instance.IsEmulationActive || Environment.TickCount64 < _notificationUntilTickMs) return;
            _coreTierText.Text = string.IsNullOrWhiteSpace(metrics.ActiveCore) ? FormatCoreTierText() : metrics.ActiveCore;
            _statusText.Text = WindosLoc.Format("StatusMetricsFmt", metrics.ActiveCore, metrics.MeasuredFps, metrics.FrameTimeMs);
        });
    }

    private void OnLanguageChanged(string _) => ApplyLocalization();

    private void ApplyLocalization()
    {
        if (!Dispatcher.UIThread.CheckAccess())
        {
            Dispatcher.UIThread.Post(ApplyLocalization);
            return;
        }
        UpdateCount();
        RefreshLiveIndicators();
    }

    private void ResetIdleStatusText()
    {
        if (StormWindosUiState.Instance.IsEmulationActive)
        {
            var m = StormWindosUiState.Instance.LastMetrics;
            if (!string.IsNullOrWhiteSpace(m.ActiveCore))
            {
                _statusText.Text = WindosLoc.Format("StatusMetricsFmt", m.ActiveCore, m.MeasuredFps, m.FrameTimeMs);
                return;
            }
        }
        _statusText.Text = WindosLoc.T("StatusCoresReady");
    }

    private void UpdateCount()
    {
        if (!Dispatcher.UIThread.CheckAccess())
        {
            Dispatcher.UIThread.Post(UpdateCount);
            return;
        }
        int count = StormWindosUiState.Instance.GetFilteredRoms().Count;
        _countText.Text = WindosLoc.FormatGamesCount(count);
    }
}
