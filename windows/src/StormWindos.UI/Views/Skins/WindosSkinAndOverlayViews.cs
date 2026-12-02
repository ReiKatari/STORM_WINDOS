// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Controls.Primitives;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Controls;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Services;
using StormWindos.Core.Configuration;
using StormWindos.Core.Localization;
using StormWindos.Core.Native;
using StormWindos.UI.Common;
using StormWindos.UI.Views.Emulation;

namespace StormWindos.UI.Views.Skins;

/// <summary>
/// Dedicated per-system 3D Skin and Overlay customization studio for all 21 PC, MSX,
/// Soviet, Workstation, Zemmix, SpectraVideo, VIS, and VFX1 VR platforms,
/// with live SkiaSharp mini-renders for all 50 chassis skins, 12 bezel layouts, and 18 button styles.
/// </summary>
public class WindosSkinAndOverlayViews : Grid
{
    private sealed record PlatformChipSpec(WindosPlatform Platform, string Code, Color Color);

    private static readonly PlatformChipSpec[] s_platforms =
    [
        new(WindosPlatform.MsDos, "Microsoft MS-DOS", Color.Parse("#F59E0B")),
        new(WindosPlatform.IbmPc, "IBM PC", Color.Parse("#D97706")),
        new(WindosPlatform.IbmPcJr, "IBM PCjr", Color.Parse("#FB923C")),
        new(WindosPlatform.TandyVis, "Tandy Memorex VIS", Color.Parse("#FBBF24")),
        new(WindosPlatform.ForteVfx1, "Forte VFX1", Color.Parse("#00E5FF")),
        new(WindosPlatform.Iskra1030, "Искра-1030", Color.Parse("#22C55E")),
        new(WindosPlatform.Poisk, "Поиск", Color.Parse("#84CC16")),
        new(WindosPlatform.ElektronikaMs1502, "Электроника МС 1502", Color.Parse("#4ADE80")),
        new(WindosPlatform.Msx, "Microsoft MSX", Color.Parse("#3B82F6")),
        new(WindosPlatform.Msx2, "Microsoft MSX2", Color.Parse("#6366F1")),
        new(WindosPlatform.Msx2Plus, "Microsoft MSX2+", Color.Parse("#8B5CF6")),
        new(WindosPlatform.MsxTurboR, "Microsoft MSX Turbo R", Color.Parse("#EC4899")),
        new(WindosPlatform.DaewooZemmix, "Daewoo Zemmix", Color.Parse("#EF4444")),
        new(WindosPlatform.SpectraVideoSv318, "SpectraVideo SV-318", Color.Parse("#EA580C")),
        new(WindosPlatform.SpectraVideoSv328, "SpectraVideo SV-328", Color.Parse("#F97316")),
        new(WindosPlatform.Windows3x, "Microsoft Windows 3x", Color.Parse("#06B6D4")),
        new(WindosPlatform.Windows9x, "Microsoft Windows 9x", Color.Parse("#10B981")),
        new(WindosPlatform.WindowsNt, "Microsoft Windows NT", Color.Parse("#2563EB")),
        new(WindosPlatform.Windows2000, "Microsoft Windows 2000", Color.Parse("#0D9488")),
        new(WindosPlatform.WindowsXp, "Microsoft Windows XP", Color.Parse("#3B82F6")),
        new(WindosPlatform.IbmOs2, "IBM OS-2", Color.Parse("#E11D48")),
    ];

    private readonly WrapPanel _tabsRow;
    private readonly StackPanel _bodyStack;
    private readonly TextBlock _titleText;
    private readonly TextBlock _subtitleText;
    private Image? _overlayLivePreview;
    private Grid? _ovGrid;
    private Border? _previewFrame;
    private int _selectedSystemTab;
    private HardwareSkinCategory _selectedSkinCategory = HardwareSkinCategory.All;

    private static string Loc(string key, string en, string ru)
    {
        string val = WindosLoc.Get(key);
        if (!string.Equals(val, key, StringComparison.Ordinal)) return val;
        return string.Equals(WindosLoc.CurrentLanguage, "ru", StringComparison.OrdinalIgnoreCase) ? ru : en;
    }

    public WindosSkinAndOverlayViews()
    {
        Margin = new Thickness(16, 8, 16, 12);
        RowDefinitions = new RowDefinitions("Auto,*");

        var headerCard = new AuroraGlassCard { Padding = new Thickness(16, 12), Margin = new Thickness(0, 0, 0, 10), SpotlightEnabled = true };
        var hGrid = new Grid { RowDefinitions = new RowDefinitions("Auto,Auto"), RowSpacing = 10 };
        var titleCol = new StackPanel { Spacing = 3 };
        _titleText = new TextBlock { Text = WindosLoc.T("StudioTitle"), FontSize = 14.5, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.Accent, TextWrapping = TextWrapping.Wrap };
        _subtitleText = new TextBlock { Text = WindosLoc.T("StudioSubtitle"), FontSize = 11.5, Foreground = StormThemeBrushes.SecondaryText, TextWrapping = TextWrapping.Wrap };
        titleCol.Children.Add(_titleText);
        titleCol.Children.Add(_subtitleText);
        hGrid.Children.Add(titleCol);

        _tabsRow = new WrapPanel { Orientation = Orientation.Horizontal };
        for (int i = 0; i < s_platforms.Length; i++)
        {
            AddSystemTab(i, s_platforms[i].Code, s_platforms[i].Color);
        }
        hGrid.Children.Add(_tabsRow);
        Grid.SetRow(_tabsRow, 1);

        headerCard.Content = hGrid;
        Children.Add(headerCard);

        var scroll = new ScrollViewer
        {
            Padding = new Thickness(0, 0, 14, 0),
            HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled
        };
        _bodyStack = new StackPanel { Spacing = 14 };
        scroll.Content = _bodyStack;
        Children.Add(scroll);
        Grid.SetRow(scroll, 1);

        PropertyChanged += (_, ch) =>
        {
            if (ch.Property == BoundsProperty && Bounds.Width > 0)
            {
                ApplyOvGridLayout();
            }
        };

        WindosLoc.LanguageChanged += _ => Dispatcher.UIThread.Post(() =>
        {
            _titleText.Text = WindosLoc.T("StudioTitle");
            _subtitleText.Text = WindosLoc.T("StudioSubtitle");
            RefreshBody();
        });
        StormThemeBrushes.BindTheme(this, RefreshBody);
        RefreshBody();
    }

    private void ApplyOvGridLayout()
    {
        if (_ovGrid == null || _previewFrame == null) return;
        bool stackVert = Bounds.Width > 0 && Bounds.Width < 860;
        if (stackVert)
        {
            _ovGrid.ColumnDefinitions = new ColumnDefinitions("*");
            _ovGrid.RowDefinitions = new RowDefinitions("Auto,Auto");
            Grid.SetColumn(_previewFrame, 0);
            Grid.SetRow(_previewFrame, 1);
        }
        else
        {
            _ovGrid.ColumnDefinitions = new ColumnDefinitions("*,300");
            _ovGrid.RowDefinitions = new RowDefinitions("Auto");
            Grid.SetColumn(_previewFrame, 1);
            Grid.SetRow(_previewFrame, 0);
        }
    }

    private void AddSystemTab(int idx, string code, Color color)
    {
        var b = new Border
        {
            Height = 30,
            Margin = new Thickness(0, 0, 6, 6),
            Padding = new Thickness(12, 3),
            CornerRadius = new CornerRadius(9),
            BorderThickness = new Thickness(1.3),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new TextBlock { Text = code, FontSize = 11.5, FontWeight = FontWeight.Bold, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center, HorizontalAlignment = HorizontalAlignment.Center }
        };
        b.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            _selectedSystemTab = idx;
            RefreshBody();
        };
        _tabsRow.Children.Add(b);
    }

    public static string GetLocalizedBezelName(OverlayBezelStyle bezel) => bezel switch
    {
        OverlayBezelStyle.None => WindosLoc.T("SkinNoneLabel"),
        OverlayBezelStyle.MinimalFrame => Loc("BezelMinimalFrame", "Minimal Frame", "Минимальная рамка"),
        OverlayBezelStyle.ClassicBezel => Loc("BezelClassic", "Classic Bezel", "Классическая рамка"),
        OverlayBezelStyle.GlassDeck => Loc("BezelGlassDeck", "Glass Deck", "Стеклянная панель"),
        OverlayBezelStyle.RetroPlastic => Loc("BezelRetroPlastic", "Retro Plastic", "Ретро-пластик"),
        OverlayBezelStyle.StormNeonDeck => Loc("BezelStormNeon", "STORM NEON DECK", "STORM НЕОН-ПАНЕЛЬ"),
        OverlayBezelStyle.CyberGrid => Loc("BezelCyberGrid", "Cyber Grid", "Кибер-сетка"),
        OverlayBezelStyle.CrtMonitor => Loc("BezelCrtMonitor", "CRT Monitor", "ЭЛТ-монитор"),
        OverlayBezelStyle.TandyVisDeck => Loc("BezelTandyVis", "Tandy VIS AV Deck", "Панель Tandy VIS"),
        OverlayBezelStyle.ForteVfx1Hud => Loc("BezelVfx1Hud", "Forte VFX1 VR HUD", "Визор Forte VFX1 VR"),
        OverlayBezelStyle.SovietPcTerminal => Loc("BezelSovietTerminal", "Soviet PC Terminal", "Советский ПЭВМ терминал"),
        OverlayBezelStyle.WorkstationNtBezel => Loc("BezelWorkstationNt", "Workstation NT / OS-2", "Рабочая станция NT / OS-2"),
        _ => bezel.ToString(),
    };

    public static string GetLocalizedButtonStyleName(OverlayButtonStyle style) => style switch
    {
        OverlayButtonStyle.DosAmber => Loc("BtnStyleDosAmber", "DOS Amber CRT", "DOS Янтарный ЭЛТ"),
        OverlayButtonStyle.DosPhosphor => Loc("BtnStyleDosPhosphor", "DOS Phosphor Green", "DOS Зелёный фосфор"),
        OverlayButtonStyle.MsxClassic => Loc("BtnStyleMsxClassic", "MSX Classic Blue", "MSX Классический синий"),
        OverlayButtonStyle.Msx2Metallic => Loc("BtnStyleMsx2Metallic", "MSX2 Metallic", "MSX2 Металлик"),
        OverlayButtonStyle.MsxTurboRBlack => Loc("BtnStyleTurboR", "Turbo R Crimson", "Turbo R Малиновый"),
        OverlayButtonStyle.Win3xClassic => Loc("BtnStyleWin3x", "Windows 3x Slate", "Windows 3x Грифель"),
        OverlayButtonStyle.Win9xBevel => Loc("BtnStyleWin9x", "Windows 9x Teal", "Windows 9x Бирюза"),
        OverlayButtonStyle.StormNeon => Loc("BtnStyleStormNeon", "STORM NEON", "STORM НЕОН"),
        OverlayButtonStyle.MatteDark => Loc("BtnStyleMatteDark", "Matte Dark", "Матовый тёмный"),
        OverlayButtonStyle.CrystalGlass => Loc("BtnStyleCrystalGlass", "Crystal Glass", "Кристальное стекло"),
        OverlayButtonStyle.Cyberpunk => Loc("BtnStyleCyberpunk", "Cyberpunk", "Киберпанк"),
        OverlayButtonStyle.TandyVisRemote => Loc("BtnStyleTandyVis", "Tandy VIS Remote", "Пульт Tandy VIS"),
        OverlayButtonStyle.Vfx1CyberPuck => Loc("BtnStyleVfx1Puck", "Forte VFX1 CyberPuck", "Киберпак Forte VFX1"),
        OverlayButtonStyle.SovietCyrillicKeys => Loc("BtnStyleSovietCyrillic", "Soviet Cyrillic Keypad", "Советская кириллица"),
        OverlayButtonStyle.WinNtWorkstation => Loc("BtnStyleWinNt", "Windows NT Workstation", "Рабочая станция NT"),
        OverlayButtonStyle.WinXpLuna => Loc("BtnStyleWinXpLuna", "Windows XP Luna", "Windows XP Луна"),
        OverlayButtonStyle.IbmOs2Warp => Loc("BtnStyleOs2Warp", "IBM OS-2 Warp", "IBM OS-2 Warp"),
        OverlayButtonStyle.ZemmixSpectraPad => Loc("BtnStyleZemmixSvi", "Zemmix / SpectraVideo Pad", "Геймпад Zemmix / SVI"),
        _ => style.ToString(),
    };

    private static string GetCategoryLabel(HardwareSkinCategory cat, int count) => cat switch
    {
        HardwareSkinCategory.All => $"{Loc("CatAllSkins", "All Skins", "Все корпусы")} ({count})",
        HardwareSkinCategory.DosAndPc => $"{Loc("CatDosPc", "DOS & IBM PC", "DOS и IBM PC")} ({count})",
        HardwareSkinCategory.SovietPcs => $"{Loc("CatSovietPcs", "Soviet PCs", "Советские ПЭВМ")} ({count})",
        HardwareSkinCategory.MsxFamily => $"{Loc("CatMsxFamily", "MSX Family", "Семейство MSX")} ({count})",
        HardwareSkinCategory.ZemmixAndSvi => $"{Loc("CatZemmixSvi", "Zemmix & SVI", "Zemmix и SVI")} ({count})",
        HardwareSkinCategory.WindowsAndOs2 => $"{Loc("CatWinOs2", "Windows & OS-2", "Windows и OS-2")} ({count})",
        HardwareSkinCategory.VrVisAndStorm => $"{Loc("CatVrVisStorm", "VR / VIS / STORM", "VR / VIS / STORM")} ({count})",
        _ => cat.ToString(),
    };

    public void RefreshBody()
    {
        _titleText.Foreground = StormThemeBrushes.Accent;
        _subtitleText.Foreground = StormThemeBrushes.SecondaryText;
        for (int i = 0; i < _tabsRow.Children.Count && i < s_platforms.Length; i++)
        {
            if (_tabsRow.Children[i] is Border b)
            {
                bool sel = i == _selectedSystemTab;
                Color c = s_platforms[i].Color;
                b.Background = sel ? new SolidColorBrush(Color.FromArgb(200, c.R, c.G, c.B)) : StormThemeBrushes.RowSurface;
                b.BorderBrush = new SolidColorBrush(sel ? c : Color.FromArgb(80, c.R, c.G, c.B));
                if (b.Child is TextBlock tb) tb.Foreground = sel ? Brushes.White : StormThemeBrushes.BodyText;
            }
        }

        _bodyStack.Children.Clear();
        var s = StormWindosUiState.Instance.Settings;
        var platSpec = s_platforms[Math.Clamp(_selectedSystemTab, 0, s_platforms.Length - 1)];
        WindosPlatform plat = platSpec.Platform;

        // 1. 3D Console Skins Catalog with Category Filter + Live SkiaSharp Mini-Renders (All 50 + None)
        var skinCard = new AuroraGlassCard { Padding = new Thickness(16), SpotlightEnabled = true };
        var skinStack = new StackPanel { Spacing = 10 };
        skinStack.Children.Add(new TextBlock
        {
            Text = WindosLoc.Format("StudioPickSkinFmt", platSpec.Code),
            FontSize = 11.5,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.Accent
        });

        var enableChassisCheck = new AuroraNeonCheckBox { Label = WindosUiLoc.T("SetEnable3dChassis"), IsChecked = s.Enable3dChassis };
        enableChassisCheck.IsCheckedChanged += (_, v) =>
        {
            s.Enable3dChassis = v;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
            RefreshBody();
        };
        skinStack.Children.Add(enableChassisCheck);

        var allSkins = Enum.GetValues<WindosHardwareSkin>();
        var catWrap = new WrapPanel { Orientation = Orientation.Horizontal };
        foreach (var cat in Enum.GetValues<HardwareSkinCategory>())
        {
            int catCount = cat == HardwareSkinCategory.All
                ? allSkins.Length
                : allSkins.Count(sk => sk == WindosHardwareSkin.None || WindosConsoleSkinRenderer.GetCategory(sk) == cat);
            bool activeCat = _selectedSkinCategory == cat;
            var cBtn = new AuroraVolumetricButton
            {
                IsHero = activeCat,
                Height = 28,
                Margin = new Thickness(0, 0, 6, 6),
                Padding = new Thickness(10, 0)
            };
            cBtn.Content = new TextBlock
            {
                Text = GetCategoryLabel(cat, catCount),
                FontSize = 11,
                FontWeight = activeCat ? FontWeight.Bold : FontWeight.SemiBold,
                Foreground = activeCat ? Brushes.White : StormThemeBrushes.PrimaryText,
                VerticalAlignment = VerticalAlignment.Center
            };
            cBtn.Click += (_, _) =>
            {
                _selectedSkinCategory = cat;
                RefreshBody();
            };
            catWrap.Children.Add(cBtn);
        }
        skinStack.Children.Add(catWrap);

        var skinsWrap = new WrapPanel { Orientation = Orientation.Horizontal };
        var currentSkin = s.GetSkinForPlatform(plat);
        foreach (var skin in allSkins)
        {
            if (_selectedSkinCategory != HardwareSkinCategory.All &&
                skin != WindosHardwareSkin.None &&
                WindosConsoleSkinRenderer.GetCategory(skin) != _selectedSkinCategory)
            {
                continue;
            }
            var pal = WindosConsoleSkinRenderer.GetPalette(skin);
            bool active = skin == WindosHardwareSkin.None
                ? (!s.Enable3dChassis || currentSkin == WindosHardwareSkin.None)
                : (s.Enable3dChassis && currentSkin == skin);
            skinsWrap.Children.Add(CreateSkinTile(plat, pal, active, () =>
            {
                s.SetSkinForPlatform(plat, skin);
                s.Enable3dChassis = skin != WindosHardwareSkin.None;
                StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
                RefreshBody();
            }));
        }
        skinStack.Children.Add(skinsWrap);

        var nightCheck = new AuroraNeonCheckBox { Label = WindosLoc.T("StudioSkinDimmingLong"), IsChecked = s.SkinNightDimming };
        nightCheck.IsCheckedChanged += (_, v) =>
        {
            s.SkinNightDimming = v;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        };
        skinStack.Children.Add(nightCheck);
        skinCard.Content = skinStack;
        _bodyStack.Children.Add(skinCard);

        // 2. Per-System Overlay Profile & Live SkiaSharp Preview (All 12 Bezels + All 18 Button Styles)
        var prof = s.GetOverlayProfileForPlatform(plat);
        var overlayCard = new AuroraGlassCard { Padding = new Thickness(16), SpotlightEnabled = true };
        _ovGrid = new Grid { ColumnDefinitions = new ColumnDefinitions("*,300"), ColumnSpacing = 16, RowSpacing = 12 };

        var controlsCol = new StackPanel { Spacing = 8 };
        controlsCol.Children.Add(new TextBlock
        {
            Text = WindosLoc.Format("StudioOverlayProfileFmt", platSpec.Code),
            FontSize = 11.5,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.Accent
        });

        var bezelValues = Enum.GetValues<OverlayBezelStyle>();
        string[] bezelLabels = bezelValues.Select(GetLocalizedBezelName).ToArray();
        int bezelIdx = Math.Max(0, Array.IndexOf(bezelValues, prof.OverlayLayout));
        controlsCol.Children.Add(CreateCombo(WindosLoc.T("StudioOverlayLayoutLabel"), bezelLabels, bezelIdx, idx =>
        {
            prof.OverlayLayout = bezelValues[Math.Clamp(idx, 0, bezelValues.Length - 1)];
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
            UpdateOverlayPreview(plat, prof);
        }));

        var btnStyleValues = Enum.GetValues<OverlayButtonStyle>();
        string[] btnStyleLabels = btnStyleValues.Select(GetLocalizedButtonStyleName).ToArray();
        int btnStyleIdx = Math.Max(0, Array.IndexOf(btnStyleValues, prof.ButtonStyle));
        controlsCol.Children.Add(CreateCombo(WindosLoc.T("StudioBtnStyleLabel"), btnStyleLabels, btnStyleIdx, idx =>
        {
            prof.ButtonStyle = btnStyleValues[Math.Clamp(idx, 0, btnStyleValues.Length - 1)];
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
            UpdateOverlayPreview(plat, prof);
        }));

        controlsCol.Children.Add(CreateCombo(WindosLoc.T("SystemLcdFilterLabel"),
        [
            WindosLoc.T("FilterNearest"),
            WindosLoc.T("FilterBilinear"),
            WindosLoc.T("FilterLcdGrid"),
            WindosLoc.T("FilterRgbSubpixel"),
            WindosLoc.T("FilterXbrzLite"),
            WindosLoc.T("FilterCrtScanlines"),
            WindosLoc.T("FilterSharpBilinear"),
            WindosLoc.T("FilterFsr1"),
            WindosLoc.T("FilterFsr3")
        ], (int)prof.LcdFilter, idx =>
        {
            prof.LcdFilter = (StormVideoFilter)idx;
            s.VideoFilter = prof.LcdFilter;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        }));

        controlsCol.Children.Add(CreateCombo(
            Loc("StudioPhosphorLabel", "Monitor Phosphor:", "Фосфор монитора:"),
            [
                Loc("PhosphorColor", "Full Color RGB", "Цветной RGB"),
                Loc("PhosphorP31Green", "P31 Green (IBM 5151 / MS 1502)", "P31 Зелёный (IBM 5151 / МС 1502)"),
                Loc("PhosphorP39Amber", "P39 Amber CRT", "P39 Янтарный ЭЛТ"),
                Loc("PhosphorSovietWhite", "Soviet Paper White (P4)", "Советский белый фосфор (P4)")
            ],
            Math.Clamp((int)s.MonitorPhosphorMode, 0, 3),
            idx =>
            {
                s.MonitorPhosphorMode = Math.Clamp(idx, 0, 3);
                StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
            }));

        controlsCol.Children.Add(CreateSlider(WindosLoc.T("StudioOverlayOpacityLabel"), 0.15, 1.0, prof.Opacity, "", v =>
        {
            prof.Opacity = (float)v;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
            UpdateOverlayPreview(plat, prof);
        }));

        controlsCol.Children.Add(CreateSlider(WindosLoc.T("StudioOverlayScaleLabel"), 0.6, 1.6, prof.Scale, "x", v =>
        {
            prof.Scale = (float)v;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
            UpdateOverlayPreview(plat, prof);
        }));

        var deckCheck = new AuroraNeonCheckBox { Label = WindosLoc.T("StudioShowButtonsChk"), IsChecked = prof.ShowControlsDeck };
        deckCheck.IsCheckedChanged += (_, v) =>
        {
            prof.ShowControlsDeck = v;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
            UpdateOverlayPreview(plat, prof);
        };
        controlsCol.Children.Add(deckCheck);

        var lrCheck = new AuroraNeonCheckBox { Label = WindosLoc.T("StudioShowShouldersChk"), IsChecked = prof.ShowLR };
        lrCheck.IsCheckedChanged += (_, v) =>
        {
            prof.ShowLR = v;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
            UpdateOverlayPreview(plat, prof);
        };
        controlsCol.Children.Add(lrCheck);

        var quickKbCheck = new AuroraNeonCheckBox
        {
            Label = Loc("StudioShowQuickKeyboardChk", "Show on-screen quick PC keyboard strip", "Показывать экранную панель быстрых клавиш ПК"),
            IsChecked = prof.ShowQuickKeyboard
        };
        quickKbCheck.IsCheckedChanged += (_, v) =>
        {
            prof.ShowQuickKeyboard = v;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
            UpdateOverlayPreview(plat, prof);
        };
        controlsCol.Children.Add(quickKbCheck);

        var sepAbCheck = new AuroraNeonCheckBox { Label = WindosLoc.T("StudioSeparateABChk"), IsChecked = prof.SeparateABButtons };
        sepAbCheck.IsCheckedChanged += (_, v) =>
        {
            prof.SeparateABButtons = v;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
            UpdateOverlayPreview(plat, prof);
        };
        controlsCol.Children.Add(sepAbCheck);

        controlsCol.Children.Add(CreateSlider(WindosLoc.T("StudioAbSpacingLabel"), 95, 200, prof.AbSpacingPercent, "%", v =>
        {
            prof.AbSpacingPercent = (int)Math.Round(v);
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
            UpdateOverlayPreview(plat, prof);
        }));

        var vrTrackCheck = new AuroraNeonCheckBox
        {
            Label = Loc("StudioVrHeadTrackingChk", "Enable Forte VFX1 VR head-tracking tilt", "Включить отслеживание головы Forte VFX1 VR"),
            IsChecked = s.VrHeadTrackingEnabled
        };
        vrTrackCheck.IsCheckedChanged += (_, v) =>
        {
            s.VrHeadTrackingEnabled = v;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        };
        controlsCol.Children.Add(vrTrackCheck);

        _ovGrid.Children.Add(controlsCol);

        _overlayLivePreview = new Image { Width = 280, Height = 165, Stretch = Stretch.Uniform };
        _previewFrame = new Border
        {
            CornerRadius = new CornerRadius(12),
            Background = StormThemeBrushes.RowSurface,
            BorderBrush = StormThemeBrushes.StrongBorder,
            BorderThickness = new Thickness(1),
            Padding = new Thickness(10),
            VerticalAlignment = VerticalAlignment.Center,
            Child = new StackPanel
            {
                Spacing = 8,
                HorizontalAlignment = HorizontalAlignment.Center,
                Children =
                {
                    new TextBlock { Text = WindosLoc.T("StudioOverlayPreviewHdr"), FontSize = 10, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.SecondaryText, HorizontalAlignment = HorizontalAlignment.Center },
                    _overlayLivePreview
                }
            }
        };
        _ovGrid.Children.Add(_previewFrame);
        Grid.SetColumn(_previewFrame, 1);
        ApplyOvGridLayout();

        overlayCard.Content = _ovGrid;
        _bodyStack.Children.Add(overlayCard);
        UpdateOverlayPreview(plat, prof);

        // 3. Per-System Screen Size, Position, Rotation & RetroArch Shader Preset
        var scr = prof.ScreenRect ?? new ScreenRectSettings();
        prof.ScreenRect = scr;

        var screenCard = new AuroraGlassCard { Padding = new Thickness(16), SpotlightEnabled = true };
        var screenStack = new StackPanel { Spacing = 8 };
        screenStack.Children.Add(new TextBlock
        {
            Text = WindosLoc.Format("StudioScreenShaderHdrFmt", platSpec.Code),
            FontSize = 11.5,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.Accent
        });

        var presetRow = new WrapPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 2, 0, 4) };
        (int Id, string Label)[] screenPresets =
        [
            (0, WindosLoc.T("StudioPresetInsideSkin")),
            (1, WindosLoc.T("StudioPresetMaxAspect")),
            (2, WindosLoc.T("StudioPresetFullscreen")),
            (3, WindosLoc.T("StudioPresetPixelPerfect"))
        ];
        foreach (var pr in screenPresets)
        {
            bool activePreset = !scr.UseCustom && scr.ScreenPreset == pr.Id;
            var pBtn = new AuroraVolumetricButton { IsHero = activePreset, Height = 30, Margin = new Thickness(0, 0, 8, 6), Padding = new Thickness(12, 0) };
            pBtn.Content = new TextBlock
            {
                Text = pr.Label,
                FontSize = 11,
                FontWeight = activePreset ? FontWeight.Bold : FontWeight.SemiBold,
                Foreground = activePreset ? Brushes.White : StormThemeBrushes.PrimaryText,
                VerticalAlignment = VerticalAlignment.Center
            };
            pBtn.Click += (_, _) =>
            {
                scr.UseCustom = false;
                scr.ScreenPreset = pr.Id;
                StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
                RefreshBody();
            };
            presetRow.Children.Add(pBtn);
        }
        screenStack.Children.Add(presetRow);

        var hideSkinFs = new AuroraNeonCheckBox { Label = WindosLoc.T("StudioAutoHideSkinFs"), IsChecked = scr.HideSkinInFullscreen };
        hideSkinFs.IsCheckedChanged += (_, v) =>
        {
            scr.HideSkinInFullscreen = v;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        };
        screenStack.Children.Add(hideSkinFs);

        var customCheck = new AuroraNeonCheckBox { Label = WindosLoc.T("StudioCustomRectChk"), IsChecked = scr.UseCustom };
        customCheck.IsCheckedChanged += (_, v) =>
        {
            scr.UseCustom = v;
            if (v) scr.ScreenPreset = 4;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        };
        screenStack.Children.Add(customCheck);

        screenStack.Children.Add(CreateSlider(WindosLoc.T("StudioScreenW"), 25, 100, Math.Round(scr.WidthFraction * 100), "%", v =>
        {
            scr.UseCustom = true;
            scr.WidthFraction = (float)(v / 100.0);
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        }));
        screenStack.Children.Add(CreateSlider(WindosLoc.T("StudioScreenH"), 20, 100, Math.Round(scr.HeightFraction * 100), "%", v =>
        {
            scr.UseCustom = true;
            scr.HeightFraction = (float)(v / 100.0);
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        }));
        screenStack.Children.Add(CreateSlider(WindosLoc.T("StudioScreenPosX"), 10, 90, Math.Round(scr.CenterX * 100), "%", v =>
        {
            scr.UseCustom = true;
            scr.CenterX = (float)(v / 100.0);
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        }));
        screenStack.Children.Add(CreateSlider(WindosLoc.T("StudioScreenPosY"), 10, 90, Math.Round(scr.CenterY * 100), "%", v =>
        {
            scr.UseCustom = true;
            scr.CenterY = (float)(v / 100.0);
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        }));

        int[] rotAngles = [0, 90, 180, 270];
        int rotIdx = Math.Max(0, Array.IndexOf(rotAngles, scr.RotationDeg));
        screenStack.Children.Add(CreateCombo(WindosLoc.T("StudioScreenRotLabel"), [WindosLoc.T("StudioDeg0"), WindosLoc.T("StudioDeg90"), WindosLoc.T("StudioDeg180"), WindosLoc.T("StudioDeg270")], rotIdx, idx =>
        {
            scr.RotationDeg = rotAngles[Math.Clamp(idx, 0, rotAngles.Length - 1)];
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        }));

        var shaderFiles = DiscoverRetroArchShaders();
        var shaderLabels = new List<string> { WindosLoc.T("StudioShaderOffBuiltin") };
        shaderLabels.AddRange(shaderFiles.Select(Path.GetFileNameWithoutExtension)!);
        int shaderIdx = 0;
        if (!string.IsNullOrWhiteSpace(prof.RetroArchShaderPath))
        {
            int found = shaderFiles.FindIndex(f => string.Equals(f, prof.RetroArchShaderPath, StringComparison.OrdinalIgnoreCase)
                || string.Equals(Path.GetFileName(f), Path.GetFileName(prof.RetroArchShaderPath), StringComparison.OrdinalIgnoreCase));
            if (found >= 0) shaderIdx = found + 1;
        }
        screenStack.Children.Add(CreateCombo(WindosLoc.T("StudioShaderLabel"), shaderLabels.ToArray(), shaderIdx, idx =>
        {
            prof.RetroArchShaderPath = idx == 0 ? string.Empty : shaderFiles[idx - 1];
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        }));

        var resetBtn = new AuroraVolumetricButton { Height = 32, Width = 240, HorizontalAlignment = HorizontalAlignment.Left };
        resetBtn.Content = new TextBlock { Text = WindosLoc.T("StudioResetGeoBtn"), FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        resetBtn.Click += (_, _) =>
        {
            prof.ScreenRect = new ScreenRectSettings();
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
            RefreshBody();
        };
        screenStack.Children.Add(resetBtn);

        screenCard.Content = screenStack;
        _bodyStack.Children.Add(screenCard);

        // 4. Graphic System Bezels Gallery (Horizontal / Vertical Auto-Fit, Online Catalog, Import)
        var bezelCard = new AuroraGlassCard { Padding = new Thickness(16), SpotlightEnabled = true };
        bezelCard.Content = new WindosBezelGalleryPanel(plat);
        _bodyStack.Children.Add(bezelCard);

        // 5. Full RetroArch Multi-Pass Shader Pass Editor (dot.glsl + All Shaders + Online Catalog)
        var shaderEditorCard = new AuroraGlassCard { Padding = new Thickness(16), SpotlightEnabled = true };
        shaderEditorCard.Content = new WindosRetroArchShaderPanel(plat);
        _bodyStack.Children.Add(shaderEditorCard);
    }

    private static List<string> DiscoverRetroArchShaders() => RetroArchShaderEngine.ListAvailablePresets();

    private void UpdateOverlayPreview(WindosPlatform plat, SystemOverlayProfile prof)
    {
        if (_overlayLivePreview != null)
        {
            _overlayLivePreview.Source = WindosOverlayRenderer.RenderPreviewBitmap(280, 165, plat, prof);
        }
    }

    private static Border CreateSkinTile(WindosPlatform plat, ConsoleSkinPalette pal, bool isSelected, Action onSelect)
    {
        var accent = StormThemeBrushes.AccentPrimaryColor;
        var tile = new Border
        {
            Width = 176,
            Margin = new Thickness(0, 0, 10, 10),
            Padding = new Thickness(8),
            CornerRadius = new CornerRadius(12),
            Background = isSelected ? StormThemeBrushes.HoverSurface : StormThemeBrushes.RowSurface,
            BorderBrush = isSelected ? new SolidColorBrush(accent) : StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(isSelected ? 2 : 1),
            Cursor = new Cursor(StandardCursorType.Hand)
        };

        var stack = new StackPanel { Spacing = 6 };
        var imgBorder = new Border
        {
            Width = 158,
            Height = 108,
            CornerRadius = new CornerRadius(8),
            ClipToBounds = true,
            Child = new Image
            {
                Width = 158,
                Height = 108,
                Stretch = Stretch.UniformToFill,
                Source = WindosConsoleSkinRenderer.RenderPreviewBitmap(158, 108, plat, pal)
            }
        };
        stack.Children.Add(imgBorder);
        stack.Children.Add(new TextBlock
        {
            Text = pal.DisplayName == "None" ? WindosLoc.T("SkinNoneLabel") : pal.DisplayName,
            FontSize = 11.5,
            FontWeight = isSelected ? FontWeight.Bold : FontWeight.SemiBold,
            Foreground = StormThemeBrushes.PrimaryText,
            HorizontalAlignment = HorizontalAlignment.Center,
            TextTrimming = TextTrimming.CharacterEllipsis
        });

        tile.Child = stack;
        tile.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            onSelect();
        };
        return tile;
    }

    private static Grid CreateCombo(string label, string[] options, int selectedIdx, Action<int> onChanged)
    {
        var g = new Grid { ColumnDefinitions = new ColumnDefinitions("*,220"), Margin = new Thickness(0, 2) };
        g.Children.Add(new TextBlock { Text = label, FontSize = 11.5, Foreground = StormThemeBrushes.BodyText, VerticalAlignment = VerticalAlignment.Center });
        var combo = new ComboBox { ItemsSource = options, SelectedIndex = Math.Clamp(selectedIdx, 0, Math.Max(0, options.Length - 1)), HorizontalAlignment = HorizontalAlignment.Stretch };
        combo.SelectionChanged += (_, _) =>
        {
            if (combo.SelectedIndex >= 0) onChanged(combo.SelectedIndex);
        };
        g.Children.Add(combo);
        Grid.SetColumn(combo, 1);
        return g;
    }

    private static Grid CreateSlider(string label, double min, double max, double val, string unit, Action<double> onChanged)
    {
        var g = new Grid { RowDefinitions = new RowDefinitions("Auto,Auto"), Margin = new Thickness(0, 2) };
        var lbl = new TextBlock { Text = $"{label} {val:0.00} {unit}".Trim(), FontSize = 11, Foreground = StormThemeBrushes.BodyText };
        g.Children.Add(lbl);
        var sld = new AuroraVolumetricSlider { Minimum = min, Maximum = max, Value = Math.Clamp(val, min, max), Height = 22 };
        sld.ValueChanged += (_, v) =>
        {
            lbl.Text = $"{label} {v:0.00} {unit}".Trim();
            onChanged(v);
        };
        g.Children.Add(sld);
        Grid.SetRow(sld, 1);
        return g;
    }
}
