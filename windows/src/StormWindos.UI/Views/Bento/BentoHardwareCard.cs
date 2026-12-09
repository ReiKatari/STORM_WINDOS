// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Controls.Primitives;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Controls;
using Storm.AuroraFluid.Kit.Icons;
using StormWindos.Core.Configuration;
using StormWindos.Core.Localization;
using StormWindos.Core.Native;
using StormWindos.UI.Common;
using StormWindos.UI.Views.Emulation;

namespace StormWindos.UI.Views.Bento;

public class BentoHardwareCard : AuroraGlassCard
{
    private readonly TextBlock _pcSkinVal;
    private readonly TextBlock _msxSkinVal;
    private readonly TextBlock _winSkinVal;
    private readonly TextBlock _coreVal;
    private readonly TextBlock _headerTitle;
    private readonly TextBlock _verLine;
    private readonly TextBlock _skinsBtnText;
    private readonly List<TextBlock> _statLabels = [];

    public BentoHardwareCard()
    {
        MinHeight = 168;
        Margin = new Thickness(0, 0, 0, 8);
        SpotlightEnabled = true;

        var stack = new StackPanel { Margin = new Thickness(14), Spacing = 7 };

        var headerRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8, VerticalAlignment = VerticalAlignment.Center };
        headerRow.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.ShaderPrism, Size = 18, VerticalAlignment = VerticalAlignment.Center });
        _headerTitle = new TextBlock
        {
            Text = WindosLoc.T("BentoHardwareHeader"),
            FontSize = 10.5,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.Accent,
            VerticalAlignment = VerticalAlignment.Center
        };
        headerRow.Children.Add(_headerTitle);
        stack.Children.Add(headerRow);

        _verLine = new TextBlock
        {
            Text = FormatHeaderVersionLine(),
            FontSize = 12,
            FontWeight = FontWeight.SemiBold,
            Foreground = StormThemeBrushes.PrimaryText,
            TextTrimming = TextTrimming.CharacterEllipsis
        };
        stack.Children.Add(_verLine);

        var grid = new UniformGrid { Columns = 2, Rows = 2 };
        grid.Children.Add(CreateStat(WindosLoc.T("BentoCoresPrefix"), out _coreVal, "#10B981"));
        grid.Children.Add(CreateStat(WindosUiLoc.T("BentoSkinStatPc"), out _pcSkinVal, "#F59E0B"));
        grid.Children.Add(CreateStat(WindosUiLoc.T("BentoSkinStatMsx"), out _msxSkinVal, "#3B82F6"));
        grid.Children.Add(CreateStat(WindosUiLoc.T("BentoSkinStatWin"), out _winSkinVal, "#06B6D4"));
        stack.Children.Add(grid);

        var skinsBtn = new AuroraVolumetricButton { Height = 32, HorizontalAlignment = HorizontalAlignment.Stretch, Padding = new Thickness(8, 2) };
        var bStack = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 6, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        bStack.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.ThemePalette, Size = 14, VerticalAlignment = VerticalAlignment.Center });
        _skinsBtnText = new TextBlock { Text = WindosLoc.T("BentoConfigureSkinsBtn"), FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
        bStack.Children.Add(_skinsBtnText);
        skinsBtn.Content = bStack;
        skinsBtn.Click += (_, _) => StormWindosUiState.Instance.SetNavSection(NavSectionKind.SkinsAndOverlays);
        stack.Children.Add(skinsBtn);

        Content = stack;

        void OnLanguageChanged(string _) => ApplyLocalization();
        AttachedToVisualTree += (_, _) =>
        {
            WindosLoc.LanguageChanged -= OnLanguageChanged;
            WindosLoc.LanguageChanged += OnLanguageChanged;
            ApplyLocalization();
        };
        DetachedFromVisualTree += (_, _) => WindosLoc.LanguageChanged -= OnLanguageChanged;

        StormWindosUiState.Instance.SkinOrOverlayChanged += RefreshStats;
        StormWindosUiState.Instance.SettingsSaved += RefreshStats;
        StormThemeBrushes.BindTheme(this, () =>
        {
            _headerTitle.Foreground = StormThemeBrushes.Accent;
            _verLine.Foreground = StormThemeBrushes.PrimaryText;
            _skinsBtnText.Foreground = StormThemeBrushes.PrimaryText;
            foreach (var lbl in _statLabels) lbl.Foreground = StormThemeBrushes.SecondaryText;
            RefreshStats();
        });
        RefreshStats();
    }

    private static string FormatHeaderVersionLine()
    {
        if (!NativeCoreBindings.IsAvailable)
        {
            return WindosLoc.T("BentoCoreNotLoaded");
        }
        return WindosUiLoc.Format("BentoCatalogStatsFmt", $"storm_windos_core {NativeCoreBindings.GetVersionString().TrimStart('v', 'V')}");
    }

    public void ApplyLocalization()
    {
        if (!Dispatcher.UIThread.CheckAccess())
        {
            Dispatcher.UIThread.Post(ApplyLocalization);
            return;
        }
        _headerTitle.Text = WindosLoc.T("BentoHardwareHeader");
        _verLine.Text = FormatHeaderVersionLine();
        if (_statLabels.Count >= 4)
        {
            _statLabels[0].Text = WindosLoc.T("BentoCoresPrefix");
            _statLabels[1].Text = WindosUiLoc.T("BentoSkinStatPc");
            _statLabels[2].Text = WindosUiLoc.T("BentoSkinStatMsx");
            _statLabels[3].Text = WindosUiLoc.T("BentoSkinStatWin");
        }
        _skinsBtnText.Text = WindosLoc.T("BentoConfigureSkinsBtn");
        RefreshStats();
    }

    private void RefreshStats()
    {
        var s = StormWindosUiState.Instance.Settings;
        string prof = s.GetEffectiveCompilerProfile();
        string profLabel = prof switch
        {
            "compatibility" => WindosUiLoc.T("CompilerProfileCompatibility"),
            "balanced" => WindosUiLoc.T("CompilerProfileBalanced"),
            "performance" => WindosUiLoc.T("CompilerProfilePerformance"),
            "ultra" => WindosUiLoc.T("CompilerProfileUltra"),
            _ => WindosUiLoc.T("CompilerProfileAuto"),
        };
        _coreVal.Text = $"STORM COMPILER ({profLabel})";
        _pcSkinVal.Text = FormatSkinShortName(s.DosConsoleSkin);
        _msxSkinVal.Text = FormatSkinShortName(s.MsxConsoleSkin);
        _winSkinVal.Text = FormatSkinShortName(s.Win9xConsoleSkin);
    }

    private static string FormatSkinShortName(WindosHardwareSkin skin)
    {
        if (skin == WindosHardwareSkin.None)
        {
            return WindosLoc.T("SkinNoneLabel");
        }
        string display = WindosConsoleSkinRenderer.GetPalette(skin).DisplayName;
        return string.IsNullOrWhiteSpace(display) ? skin.ToString() : display;
    }

    private Grid CreateStat(string label, out TextBlock valBlock, string hexColor)
    {
        var row = new Grid
        {
            ColumnDefinitions = new ColumnDefinitions("Auto,*"),
            ColumnSpacing = 4,
            Margin = new Thickness(0, 2, 6, 2)
        };
        var lbl = new TextBlock { Text = label, FontSize = 10.5, Foreground = StormThemeBrushes.SecondaryText, VerticalAlignment = VerticalAlignment.Center };
        _statLabels.Add(lbl);
        row.Children.Add(lbl);

        valBlock = new TextBlock
        {
            Text = "-",
            FontSize = 10.5,
            FontWeight = FontWeight.SemiBold,
            Foreground = new SolidColorBrush(Color.Parse(hexColor)),
            TextTrimming = TextTrimming.CharacterEllipsis,
            VerticalAlignment = VerticalAlignment.Center
        };
        row.Children.Add(valBlock);
        Grid.SetColumn(valBlock, 1);
        return row;
    }
}
