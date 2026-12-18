// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Icons;
using StormWindos.Core.Localization;
using StormWindos.Core.Native;
using StormWindos.UI.Common;

namespace StormWindos.UI.Views.Emulation;

/// <summary>
/// Animated 3D PC / IBM / VIS / VFX1 VR / Soviet / MSX / Zemmix / SpectraVideo / Windows / OS-2
/// STORM boot splash overlay matching the STORM ecosystem style.
/// </summary>
public class Windos3DBootOverlay : Border
{
    private readonly TextBlock _platformText;
    private readonly TextBlock _biosLineText;
    private readonly TextBlock _subText;
    private readonly Border _glowCard;
    private readonly Border _emblemBox;
    private readonly Grid _win4Pane;
    private readonly AuroraVectorIcon _heroIcon;
    private readonly ProgressBar _bar;
    private DispatcherTimer? _timer;
    private double _progress;
    private string _lastCoreName = string.Empty;
    private bool _hasPlayed;

    private static string Loc(string key, string en, string ru)
    {
        string val = WindosLoc.Get(key);
        if (!string.Equals(val, key, StringComparison.Ordinal)) return val;
        return string.Equals(WindosLoc.CurrentLanguage, "ru", StringComparison.OrdinalIgnoreCase) ? ru : en;
    }

    public Windos3DBootOverlay()
    {
        Background = new SolidColorBrush(Color.FromArgb(245, 7, 9, 18));
        HorizontalAlignment = HorizontalAlignment.Stretch;
        VerticalAlignment = VerticalAlignment.Stretch;
        IsVisible = false;

        _glowCard = new Border
        {
            Width = 460,
            Padding = new Thickness(30, 24),
            CornerRadius = new CornerRadius(20),
            Background = new SolidColorBrush(Color.FromArgb(228, 12, 16, 30)),
            BorderThickness = new Thickness(1.8),
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center
        };

        var stack = new StackPanel { Spacing = 10, HorizontalAlignment = HorizontalAlignment.Center };

        _heroIcon = new AuroraVectorIcon
        {
            Kind = AuroraIconKind.SoftwareCpu,
            Size = 48,
            HorizontalAlignment = HorizontalAlignment.Center
        };

        _win4Pane = new Grid
        {
            Width = 44,
            Height = 44,
            ColumnDefinitions = new ColumnDefinitions("*,*"),
            RowDefinitions = new RowDefinitions("*,*"),
            ColumnSpacing = 4,
            RowSpacing = 4,
            HorizontalAlignment = HorizontalAlignment.Center,
            IsVisible = false
        };
        Color[] paneCols = [Color.Parse("#F97316"), Color.Parse("#22C55E"), Color.Parse("#38BDF8"), Color.Parse("#EAB308")];
        for (int r = 0; r < 2; r++)
        for (int c = 0; c < 2; c++)
        {
            var pane = new Border
            {
                CornerRadius = new CornerRadius(4),
                Background = new SolidColorBrush(paneCols[r * 2 + c])
            };
            Grid.SetRow(pane, r);
            Grid.SetColumn(pane, c);
            _win4Pane.Children.Add(pane);
        }

        _emblemBox = new Border
        {
            HorizontalAlignment = HorizontalAlignment.Center,
            Padding = new Thickness(10),
            CornerRadius = new CornerRadius(14),
            Background = new SolidColorBrush(Color.FromArgb(80, 30, 41, 59)),
            Child = new StackPanel
            {
                HorizontalAlignment = HorizontalAlignment.Center,
                Children = { _heroIcon, _win4Pane }
            }
        };
        stack.Children.Add(_emblemBox);

        stack.Children.Add(new TextBlock
        {
            Text = "STORM WINDOS 1.10.4",
            FontSize = 24,
            FontWeight = FontWeight.Black,
            Foreground = Brushes.White,
            HorizontalAlignment = HorizontalAlignment.Center
        });

        _platformText = new TextBlock
        {
            Text = "STORM WINDOS",
            FontSize = 14,
            FontWeight = FontWeight.Bold,
            HorizontalAlignment = HorizontalAlignment.Center
        };
        stack.Children.Add(_platformText);

        _biosLineText = new TextBlock
        {
            Text = "640 KB BASE MEMORY OK  |  BIOS READY",
            FontSize = 10.5,
            FontFamily = new FontFamily("Consolas, monospace"),
            Foreground = new SolidColorBrush(Color.Parse("#CBD5E1")),
            HorizontalAlignment = HorizontalAlignment.Center,
            TextAlignment = TextAlignment.Center,
            TextWrapping = TextWrapping.Wrap
        };
        stack.Children.Add(_biosLineText);

        _bar = new ProgressBar
        {
            Width = 310,
            Height = 6,
            Minimum = 0,
            Maximum = 100,
            Value = 0
        };
        stack.Children.Add(_bar);

        _subText = new TextBlock
        {
            Text = WindosLoc.T("BootInitCore"),
            FontSize = 11.5,
            Foreground = new SolidColorBrush(Color.Parse("#94A3B8")),
            HorizontalAlignment = HorizontalAlignment.Center
        };
        stack.Children.Add(_subText);

        _glowCard.Child = stack;
        Child = _glowCard;

        PointerPressed += (_, _) => Dismiss();
        WindosLoc.LanguageChanged += _ => Dispatcher.UIThread.Post(RefreshLanguage);
    }

    private void RefreshLanguage()
    {
        _subText.Text = _hasPlayed
            ? WindosLoc.Format("BootCoreSkipHintFmt", _lastCoreName)
            : WindosLoc.T("BootInitCore");
    }

    private static (string Title, string BiosLine, Color Accent, bool UseWindowsEmblem, AuroraIconKind Icon) ResolvePlatformBootTheme(WindosPlatform platform)
        => platform switch
        {
            WindosPlatform.MsDos => ("MICROSOFT MS-DOS", "80486DX2  |  640 KB BASE RAM OK  |  SOUND BLASTER 16", Color.Parse("#F59E0B"), false, AuroraIconKind.SoftwareCpu),
            WindosPlatform.IbmPcJr => ("IBM PCjr 4860", "8088 + TANDY 3-VOICE AUDIO  |  CARTRIDGE BUS OK", Color.Parse("#FB923C"), false, AuroraIconKind.GamepadController),
            WindosPlatform.TandyVis => ("TANDY VIDEO INFORMATION SYSTEM", "MODULAR MPC CD-ROM  |  16-BIT AUDIO READY", Color.Parse("#FBBF24"), false, AuroraIconKind.RomCartridge),
            WindosPlatform.Msx => ("MICROSOFT MSX", "Z80A 3.58 MHz  |  TMS9918A VDP + AY-3-8910 PSG", Color.Parse("#3B82F6"), false, AuroraIconKind.RomCartridge),
            WindosPlatform.Msx2 => ("MICROSOFT MSX2", "Z80A  |  YAMAHA V9938 VDP 128 KB VRAM OK", Color.Parse("#6366F1"), false, AuroraIconKind.RomCartridge),
            WindosPlatform.Msx2Plus => ("MICROSOFT MSX2+", "V9958 19268 COLORS  |  MSX-MUSIC FM-PAC OK", Color.Parse("#8B5CF6"), false, AuroraIconKind.RomCartridge),
            WindosPlatform.MsxTurboR => ("PANASONIC MSX TURBO R", "ASCII R800 28.6 MHz  |  PCM + MIDI READY", Color.Parse("#EC4899"), false, AuroraIconKind.SpeedGauge),
            WindosPlatform.SpectraVideoSv318 => ("SPECTRAVIDEO SV-318/328", "Z80A + TMS9918  |  SVI-BASIC / SVI DISK READY", Color.Parse("#EA580C"), false, AuroraIconKind.GamepadController),
            WindosPlatform.Windows3x => ("MICROSOFT WINDOWS 3.11", "386 ENHANCED MODE  |  S3 SVGA DRIVER READY", Color.Parse("#06B6D4"), true, AuroraIconKind.LibraryGrid),
            WindosPlatform.Windows9x => ("MICROSOFT WINDOWS 95 / 98", "PROTECTED MODE KERNEL  |  3DFX VOODOO READY", Color.Parse("#10B981"), true, AuroraIconKind.LibraryGrid),
            _ => ("STORM WINDOS", "PC / MSX / WORKSTATION VIRTUALIZATION READY", Color.Parse("#38BDF8"), false, AuroraIconKind.SoftwareCpu),
        };

    public void PlayForPlatform(WindosPlatform platform, string coreName)
    {
        _lastCoreName = coreName;
        _hasPlayed = true;
        var theme = ResolvePlatformBootTheme(platform);
        Color c = theme.Accent;

        _glowCard.BorderBrush = new SolidColorBrush(c);
        _glowCard.BoxShadow = new BoxShadows(new BoxShadow { OffsetX = 0, OffsetY = 0, Blur = 36, Color = Color.FromArgb(145, c.R, c.G, c.B) });
        _emblemBox.BorderBrush = new SolidColorBrush(Color.FromArgb(110, c.R, c.G, c.B));
        _emblemBox.BorderThickness = new Thickness(1.2);
        _heroIcon.Kind = theme.Icon;
        _heroIcon.IsVisible = !theme.UseWindowsEmblem;
        _win4Pane.IsVisible = theme.UseWindowsEmblem;

        _platformText.Foreground = new SolidColorBrush(c);
        _platformText.Text = theme.Title;
        _biosLineText.Text = theme.BiosLine;
        _subText.Text = WindosLoc.Format("BootCoreSkipHintFmt", coreName);
        _bar.Foreground = new SolidColorBrush(c);

        _progress = 0;
        _bar.Value = 0;
        _glowCard.RenderTransform = new ScaleTransform(0.94, 0.94);
        IsVisible = true;

        _timer?.Stop();
        _timer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(20) };
        _timer.Tick += (_, _) =>
        {
            _progress += 3.5;
            double clamped = Math.Min(100, _progress);
            _bar.Value = clamped;
            double s = 0.94 + 0.06 * Math.Min(1.0, clamped / 35.0);
            _glowCard.RenderTransform = new ScaleTransform(s, s);
            if (_progress >= 100)
            {
                Dismiss();
            }
        };
        _timer.Start();
    }

    public void Dismiss()
    {
        _timer?.Stop();
        _hasPlayed = false;
        IsVisible = false;
    }
}
