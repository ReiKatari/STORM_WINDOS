// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Globalization;
using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Interactivity;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Threading;

namespace StormWindos.UI.Views.Emulation;

public enum WinSpeedHotkeyKind
{
    FastForward,
    Rewind,
}

/// <summary>
/// Unified 3-gesture controller for Fast-Forward & Rewind HUD hotkeys on Windows:
/// - Single short tap (< 260ms): Toggle ON/OFF
/// - Hold (>= 260ms): Momentary active while held, turns OFF on release (NO radial wheel on hold)
/// - Fast double-tap (<= 280ms): Restores pre-tap state cleanly and opens Circular Speed Radial Wheel
/// </summary>
public sealed class WinSpeedHotkeyController
{
    public const int HoldThresholdMs = 260;
    public const int DoubleTapWindowMs = 280;

    public static readonly float[] FastForwardPresets = [1.5f, 2.0f, 3.0f, 4.0f, 6.0f, 8.0f];
    public static readonly float[] RewindPresets = [0.5f, 1.0f, 1.5f, 2.0f, 3.0f, 4.0f];

    private readonly DispatcherTimer _holdTimer;
    private readonly Func<bool> _getActive;
    private readonly Action<bool> _setActive;
    private readonly Action _openWheel;

    private bool _pressed;
    private bool _holdTriggered;
    private bool _doubleTapTriggered;
    private bool _preTapActive;
    private long _downTickMs = -1;
    private long _lastTapUpTickMs = -1;

    public WinSpeedHotkeyController(
        Func<bool> getActive,
        Action<bool> setActive,
        Action openWheel)
    {
        _getActive = getActive;
        _setActive = setActive;
        _openWheel = openWheel;
        _holdTimer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(HoldThresholdMs) };
        _holdTimer.Tick += (_, _) =>
        {
            _holdTimer.Stop();
            if (!_pressed || _doubleTapTriggered || _holdTriggered) return;
            _holdTriggered = true;
            _lastTapUpTickMs = -1;
            _setActive(true);
        };
    }

    public void Attach(Button button)
    {
        button.AddHandler(InputElement.PointerPressedEvent, (_, e) =>
        {
            if (!e.GetCurrentPoint(button).Properties.IsLeftButtonPressed) return;
            OnPointerDown(Environment.TickCount64);
        }, RoutingStrategies.Tunnel | RoutingStrategies.Bubble, handledEventsToo: true);

        button.AddHandler(InputElement.PointerReleasedEvent, (_, _) =>
        {
            OnPointerUp(Environment.TickCount64);
        }, RoutingStrategies.Tunnel | RoutingStrategies.Bubble, handledEventsToo: true);

        button.AddHandler(InputElement.PointerCaptureLostEvent, (_, _) =>
        {
            OnPointerCancel();
        }, RoutingStrategies.Tunnel | RoutingStrategies.Bubble, handledEventsToo: true);
    }

    private void OnPointerDown(long nowMs)
    {
        _pressed = true;
        _downTickMs = nowMs;
        _holdTriggered = false;
        _doubleTapTriggered = false;
        _holdTimer.Stop();

        bool isDoubleTap = _lastTapUpTickMs >= 0 && (nowMs - _lastTapUpTickMs) <= DoubleTapWindowMs;
        if (isDoubleTap)
        {
            _doubleTapTriggered = true;
            _lastTapUpTickMs = -1;
            _setActive(_preTapActive);
            _openWheel();
            return;
        }

        _preTapActive = _getActive();
        _holdTimer.Start();
    }

    private void OnPointerUp(long nowMs)
    {
        if (!_pressed) return;
        _pressed = false;
        _holdTimer.Stop();

        if (_doubleTapTriggered)
        {
            _doubleTapTriggered = false;
            return;
        }

        if (_holdTriggered || (_downTickMs >= 0 && (nowMs - _downTickMs) >= HoldThresholdMs))
        {
            _holdTriggered = false;
            _lastTapUpTickMs = -1;
            _setActive(false);
            return;
        }

        _lastTapUpTickMs = nowMs;
        _setActive(!_preTapActive);
    }

    private void OnPointerCancel()
    {
        if (!_pressed) return;
        _pressed = false;
        _holdTimer.Stop();
        if (_holdTriggered)
        {
            _holdTriggered = false;
            _setActive(false);
        }
        _doubleTapTriggered = false;
    }
}

/// <summary>
/// Circular Speed Radial Wheel Overlay for Windows (1.5x..8x Fast-Forward, 0.5x..4x Rewind).
/// </summary>
public sealed class WinSpeedRadialOverlay : Grid
{
    private readonly Border _wheelCard;
    private readonly TextBlock _titleText;
    private readonly TextBlock _currentText;
    private readonly Canvas _sectorCanvas;
    private float[] _presets = WinSpeedHotkeyController.FastForwardPresets;
    private Action<float>? _onSelected;
    private Color _accentColor = Color.Parse("#F59E0B");

    public WinSpeedRadialOverlay()
    {
        IsVisible = false;
        Background = new SolidColorBrush(Color.FromArgb(135, 4, 7, 15));
        PointerPressed += (_, e) =>
        {
            if (e.Source == this)
            {
                IsVisible = false;
            }
        };

        _sectorCanvas = new Canvas { Width = 236, Height = 236 };
        _titleText = new TextBlock
        {
            FontSize = 10,
            FontWeight = FontWeight.Bold,
            HorizontalAlignment = HorizontalAlignment.Center,
            TextAlignment = TextAlignment.Center,
        };
        _currentText = new TextBlock
        {
            FontSize = 15,
            FontWeight = FontWeight.Black,
            Foreground = Brushes.White,
            HorizontalAlignment = HorizontalAlignment.Center,
            TextAlignment = TextAlignment.Center,
        };

        var hub = new Border
        {
            Width = 84,
            Height = 84,
            CornerRadius = new CornerRadius(42),
            Background = new SolidColorBrush(Color.FromArgb(245, 11, 17, 32)),
            BorderThickness = new Thickness(1.6),
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center,
            Child = new StackPanel
            {
                Spacing = 2,
                HorizontalAlignment = HorizontalAlignment.Center,
                VerticalAlignment = VerticalAlignment.Center,
                Children = { _titleText, _currentText }
            }
        };

        var wheelHost = new Grid
        {
            Width = 236,
            Height = 236,
            Children = { _sectorCanvas, hub }
        };

        _wheelCard = new Border
        {
            Width = 248,
            Height = 248,
            CornerRadius = new CornerRadius(124),
            Background = new SolidColorBrush(Color.FromArgb(236, 9, 13, 24)),
            BorderThickness = new Thickness(2),
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center,
            Child = wheelHost
        };
        Children.Add(_wheelCard);
    }

    public void Show(string title, float currentSpeed, float[] presets, Color accentColor, Action<float> onSelected)
    {
        _presets = presets;
        _accentColor = accentColor;
        _onSelected = onSelected;
        _titleText.Text = title;
        _titleText.Foreground = new SolidColorBrush(accentColor);
        _currentText.Text = FormatSpeed(currentSpeed);
        _wheelCard.BorderBrush = new SolidColorBrush(accentColor);
        if (_wheelCard.Child is Grid g && g.Children.Count > 1 && g.Children[1] is Border hub)
        {
            hub.BorderBrush = new SolidColorBrush(accentColor);
        }

        _sectorCanvas.Children.Clear();
        const double cx = 118;
        const double cy = 118;
        const double ringR = 80;
        for (int i = 0; i < _presets.Length; i++)
        {
            float preset = _presets[i];
            double angleDeg = -90.0 + i * (360.0 / _presets.Length);
            double rad = angleDeg * Math.PI / 180.0;
            double bx = cx + ringR * Math.Cos(rad) - 27;
            double by = cy + ringR * Math.Sin(rad) - 16;
            bool isCurrent = Math.Abs(preset - currentSpeed) < 0.15f;

            var pill = new Border
            {
                Width = 54,
                Height = 32,
                CornerRadius = new CornerRadius(16),
                Background = new SolidColorBrush(isCurrent
                    ? Color.FromArgb(145, accentColor.R, accentColor.G, accentColor.B)
                    : Color.FromArgb(170, 18, 26, 44)),
                BorderBrush = new SolidColorBrush(isCurrent ? accentColor : Color.FromArgb(90, accentColor.R, accentColor.G, accentColor.B)),
                BorderThickness = new Thickness(isCurrent ? 1.6 : 1.0),
                Cursor = new Cursor(StandardCursorType.Hand),
                Child = new TextBlock
                {
                    Text = FormatSpeed(preset),
                    FontSize = 12,
                    FontWeight = FontWeight.Bold,
                    Foreground = Brushes.White,
                    HorizontalAlignment = HorizontalAlignment.Center,
                    VerticalAlignment = VerticalAlignment.Center,
                }
            };
            pill.PointerPressed += (_, e) =>
            {
                e.Handled = true;
                IsVisible = false;
                _onSelected?.Invoke(preset);
            };
            Canvas.SetLeft(pill, bx);
            Canvas.SetTop(pill, by);
            _sectorCanvas.Children.Add(pill);
        }

        IsVisible = true;
    }

    public static string FormatSpeed(float speed) =>
        Math.Abs(speed % 1.0f) < 0.05f
            ? $"{Math.Round(speed).ToString(CultureInfo.InvariantCulture)}x"
            : $"{speed.ToString("0.0", CultureInfo.InvariantCulture)}x";
}
