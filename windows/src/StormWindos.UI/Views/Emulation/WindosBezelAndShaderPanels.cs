// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Globalization;
using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Platform.Storage;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Controls;
using Storm.AuroraFluid.Kit.Services;
using StormWindos.Core.Configuration;
using StormWindos.Core.Localization;
using StormWindos.Core.Native;
using StormWindos.UI.Common;

namespace StormWindos.UI.Views.Emulation;

/// <summary>
/// Shared Graphic System Bezel Gallery (Off default, per-platform variants, Online Community Catalog,
/// PNG/WebP/CFG import, Horizontal/Vertical auto-adaptation toggles & Opacity slider).
/// </summary>
public sealed class WindosBezelGalleryPanel : StackPanel
{
    private readonly WindosPlatform _platform;
    private readonly Action? _onChanged;
    private bool _showOnline;

    public WindosBezelGalleryPanel(WindosPlatform platform, Action? onChanged = null)
    {
        _platform = platform;
        _onChanged = onChanged;
        Spacing = 10;
        Rebuild();
    }

    private static string Loc(string key, string en, string ru)
    {
        string v = WindosUiLoc.T(key);
        if (!string.Equals(v, key, StringComparison.Ordinal)) return v;
        v = WindosLoc.Get(key);
        if (!string.Equals(v, key, StringComparison.Ordinal)) return v;
        return string.Equals(WindosLoc.CurrentLanguage, "ru", StringComparison.OrdinalIgnoreCase) ? ru : en;
    }

    private void Rebuild()
    {
        Children.Clear();
        var s = StormWindosUiState.Instance.Settings;
        var prof = s.GetOverlayProfileForPlatform(_platform);

        // Header + Mode switcher + Import button
        var hdr = new WrapPanel { Orientation = Orientation.Horizontal };
        hdr.Children.Add(new TextBlock
        {
            Text = Loc("BezelGalleryTitle", "System Graphic Bezels (Landscape & Portrait Auto-Fit)", "Графические безели системы (альбомный / портретный авто-подбор)"),
            FontSize = 12,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.Accent,
            VerticalAlignment = VerticalAlignment.Center,
            Margin = new Thickness(0, 0, 12, 4),
        });

        var localBtn = new AuroraVolumetricButton { IsHero = !_showOnline, Height = 28, Margin = new Thickness(0, 0, 6, 4), Padding = new Thickness(10, 0) };
        localBtn.Content = new TextBlock { Text = Loc("BezelTabLocal", "Built-in & Local", "Встроенные"), FontSize = 11, FontWeight = FontWeight.SemiBold, Foreground = !_showOnline ? Brushes.White : StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
        localBtn.Click += (_, _) => { _showOnline = false; Rebuild(); };
        hdr.Children.Add(localBtn);

        var onlineBtn = new AuroraVolumetricButton { IsHero = _showOnline, Height = 28, Margin = new Thickness(0, 0, 6, 4), Padding = new Thickness(10, 0) };
        onlineBtn.Content = new TextBlock { Text = Loc("BezelTabOnline", "Online Catalog", "Онлайн-каталог"), FontSize = 11, FontWeight = FontWeight.SemiBold, Foreground = _showOnline ? Brushes.White : StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
        onlineBtn.Click += (_, _) => { _showOnline = true; Rebuild(); };
        hdr.Children.Add(onlineBtn);

        var importBtn = new AuroraVolumetricButton { Height = 28, Margin = new Thickness(0, 0, 0, 4), Padding = new Thickness(10, 0) };
        importBtn.Content = new TextBlock { Text = Loc("BezelImportBtn", "+ Import PNG / WebP / CFG", "+ Импорт PNG / WebP / CFG"), FontSize = 11, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
        importBtn.Click += async (_, _) =>
        {
            var top = TopLevel.GetTopLevel(this);
            if (top?.StorageProvider == null) return;
            var picked = await top.StorageProvider.OpenFilePickerAsync(new FilePickerOpenOptions
            {
                Title = Loc("BezelImportBtn", "Import Graphic Bezel", "Импорт графического безела"),
                AllowMultiple = false,
                FileTypeFilter =
                [
                    new FilePickerFileType("Bezels") { Patterns = ["*.png", "*.webp", "*.jpg", "*.cfg"] },
                ],
            });
            string? file = picked.Count > 0 ? picked[0].TryGetLocalPath() : null;
            if (!string.IsNullOrWhiteSpace(file))
            {
                var entry = WindosBezelCatalog.ImportCustomBezel(file, _platform);
                if (entry != null)
                {
                    prof.GraphicBezelId = entry.Id;
                    StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
                    StormWindosUiState.Instance.SaveSettings();
                    _onChanged?.Invoke();
                    Rebuild();
                }
            }
        };
        hdr.Children.Add(importBtn);
        Children.Add(hdr);

        // Toggles + Opacity
        var autoFitChk = new AuroraNeonCheckBox { Label = Loc("BezelAutoFitTitle", "Auto-fit game screen into transparent cutout", "Автоподстройка экрана под окно безела"), IsChecked = prof.BezelAutoFitScreen };
        autoFitChk.IsCheckedChanged += (_, v) =>
        {
            prof.BezelAutoFitScreen = v;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
            StormWindosUiState.Instance.SaveSettings();
        };
        Children.Add(autoFitChk);

        var portAdaptChk = new AuroraNeonCheckBox { Label = Loc("BezelPortraitAdaptTitle", "Auto-adapt 16:9 bezels for vertical orientation (no squish)", "Автоадаптация горизонтальных безелей под вертикальный вид"), IsChecked = prof.BezelPortraitAutoAdapt };
        portAdaptChk.IsCheckedChanged += (_, v) =>
        {
            prof.BezelPortraitAutoAdapt = v;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
            StormWindosUiState.Instance.SaveSettings();
        };
        Children.Add(portAdaptChk);

        // Opacity Row
        var opRow = new Grid { ColumnDefinitions = new ColumnDefinitions("Auto,*,Auto"), ColumnSpacing = 10 };
        opRow.Children.Add(new TextBlock { Text = Loc("BezelOpacityLabel", "Bezel Opacity:", "Прозрачность безела:"), FontSize = 11.5, Foreground = StormThemeBrushes.BodyText, VerticalAlignment = VerticalAlignment.Center });
        var opSlider = new Slider { Minimum = 20, Maximum = 100, Value = Math.Round(prof.BezelOpacity * 100f) };
        var opVal = new TextBlock { Text = $"{(int)Math.Round(prof.BezelOpacity * 100f)}%", FontSize = 11.5, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.Accent, VerticalAlignment = VerticalAlignment.Center };
        opSlider.PropertyChanged += (_, ch) =>
        {
            if (ch.Property == Slider.ValueProperty)
            {
                int pct = Math.Clamp((int)Math.Round(opSlider.Value), 20, 100);
                prof.BezelOpacity = pct / 100f;
                opVal.Text = $"{pct}%";
                StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
            }
        };
        opRow.Children.Add(opSlider); Grid.SetColumn(opSlider, 1);
        opRow.Children.Add(opVal); Grid.SetColumn(opVal, 2);
        Children.Add(opRow);

        if (!_showOnline)
        {
            var wrap = new WrapPanel { Orientation = Orientation.Horizontal };
            bool isOff = string.IsNullOrWhiteSpace(prof.GraphicBezelId);
            wrap.Children.Add(CreateBezelCard(null, isOff, () =>
            {
                prof.GraphicBezelId = string.Empty;
                StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
                StormWindosUiState.Instance.SaveSettings();
                _onChanged?.Invoke();
                Rebuild();
            }));

            foreach (var entry in WindosBezelCatalog.ListForPlatform(_platform))
            {
                bool active = string.Equals(prof.GraphicBezelId, entry.Id, StringComparison.Ordinal);
                var captured = entry;
                wrap.Children.Add(CreateBezelCard(captured, active, () =>
                {
                    prof.GraphicBezelId = captured.Id;
                    StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
                    StormWindosUiState.Instance.SaveSettings();
                    _onChanged?.Invoke();
                    Rebuild();
                }));
            }
            Children.Add(wrap);
        }
        else
        {
            var onlineWrap = new StackPanel { Spacing = 6 };
            var installedIds = WindosBezelCatalog.ListForPlatform(null).Select(e => e.Id).ToHashSet(StringComparer.Ordinal);
            foreach (var item in WindosBezelCatalog.ListOnlineCatalog(_platform))
            {
                var captured = item;
                bool installed = installedIds.Contains(captured.Id);
                var row = new Border
                {
                    Padding = new Thickness(12, 8),
                    CornerRadius = new CornerRadius(9),
                    Background = StormThemeBrushes.RowSurface,
                    BorderBrush = string.Equals(prof.GraphicBezelId, captured.Id, StringComparison.Ordinal) ? new SolidColorBrush(StormThemeBrushes.AccentPrimaryColor) : StormThemeBrushes.SubtleBorder,
                    BorderThickness = new Thickness(1),
                };
                var rg = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 10 };
                var info = new StackPanel { Spacing = 2 };
                info.Children.Add(new TextBlock { Text = captured.Name, FontSize = 12, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText });
                info.Children.Add(new TextBlock { Text = $"{captured.Source} - {(captured.Portrait ? "Portrait" : "Landscape 16:9")}", FontSize = 10, Foreground = StormThemeBrushes.SecondaryText });
                rg.Children.Add(info);

                var btn = new AuroraVolumetricButton { IsHero = !installed, Height = 28, Padding = new Thickness(10, 0) };
                var btnLbl = new TextBlock { Text = installed ? Loc("BezelApplyBtn", "Apply", "Применить") : Loc("BezelDownloadBtn", "Download", "Скачать"), FontSize = 11, FontWeight = FontWeight.Bold, Foreground = installed ? StormThemeBrushes.PrimaryText : Brushes.White, VerticalAlignment = VerticalAlignment.Center };
                btn.Content = btnLbl;
                btn.Click += async (_, _) =>
                {
                    if (installed)
                    {
                        prof.GraphicBezelId = captured.Id;
                        StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
                        StormWindosUiState.Instance.SaveSettings();
                        _onChanged?.Invoke();
                        Rebuild();
                    }
                    else
                    {
                        btn.IsEnabled = false;
                        btnLbl.Text = "...";
                        var dl = await WindosBezelCatalog.DownloadOnlineBezelAsync(captured);
                        if (dl != null)
                        {
                            prof.GraphicBezelId = dl.Id;
                            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
                            StormWindosUiState.Instance.SaveSettings();
                            _onChanged?.Invoke();
                        }
                        Rebuild();
                    }
                };
                rg.Children.Add(btn); Grid.SetColumn(btn, 1);
                row.Child = rg;
                onlineWrap.Children.Add(row);
            }
            Children.Add(onlineWrap);
        }
    }

    private Border CreateBezelCard(WindosBezelEntry? entry, bool selected, Action onSelect)
    {
        var border = new Border
        {
            Width = 158,
            Margin = new Thickness(0, 0, 8, 8),
            Padding = new Thickness(7),
            CornerRadius = new CornerRadius(10),
            Background = selected ? StormThemeBrushes.HoverSurface : StormThemeBrushes.RowSurface,
            BorderBrush = selected ? new SolidColorBrush(StormThemeBrushes.AccentPrimaryColor) : StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(selected ? 2 : 1),
            Cursor = new Cursor(StandardCursorType.Hand),
        };
        var sp = new StackPanel { Spacing = 5 };
        if (entry != null)
        {
            sp.Children.Add(new Border
            {
                Height = 82,
                CornerRadius = new CornerRadius(6),
                ClipToBounds = true,
                Background = new SolidColorBrush(Color.Parse("#0A0D14")),
                Child = new Image
                {
                    Stretch = Stretch.Uniform,
                    Source = WindosBezelRenderer.RenderThumbnailBitmap(entry, 224, 126),
                },
            });
            sp.Children.Add(new TextBlock { Text = entry.Name, FontSize = 10.5, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText, TextTrimming = TextTrimming.CharacterEllipsis, MaxLines = 2, TextWrapping = TextWrapping.Wrap });
            sp.Children.Add(new TextBlock { Text = entry.Source + (entry.HasPortraitAsset ? " + Portrait" : ""), FontSize = 9, Foreground = StormThemeBrushes.SecondaryText, TextTrimming = TextTrimming.CharacterEllipsis });
        }
        else
        {
            sp.Children.Add(new Border
            {
                Height = 82,
                CornerRadius = new CornerRadius(6),
                Background = new SolidColorBrush(Color.Parse("#0B0D16")),
                BorderBrush = new SolidColorBrush(Color.Parse("#334155")),
                BorderThickness = new Thickness(1),
                Child = new TextBlock { Text = Loc("SkinNoneUpper", "OFF", "ВЫКЛ."), FontSize = 11, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.SecondaryText, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center },
            });
            sp.Children.Add(new TextBlock { Text = Loc("BezelOffName", "No Graphic Bezel (Off)", "Без безела (выкл.)"), FontSize = 10.5, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText, TextWrapping = TextWrapping.Wrap });
            sp.Children.Add(new TextBlock { Text = Loc("BezelOffDesc", "Borderless game video", "Экран без рамки"), FontSize = 9, Foreground = StormThemeBrushes.SecondaryText });
        }
        border.Child = sp;
        border.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            onSelect();
        };
        return border;
    }
}

/// <summary>
/// RetroArch-style Multi-Pass Shader Editor Panel (Apply Changes, Shader Passes 0..8,
/// Shader #N including dot.glsl, Filter, Scale, dynamic #pragma parameter sliders,
/// Online RetroArch Catalog, and .glsl/.glslp/.slang/.slangp/.zip import).
/// </summary>
public sealed class WindosRetroArchShaderPanel : StackPanel
{
    private readonly WindosPlatform _platform;
    private readonly Action? _onApplied;
    private WinShaderChainConfig _chain;
    private bool _showOnlineCatalog;
    private List<WinOnlineShaderEntry>? _onlineEntries;
    private string _activeCategory = "all";
    private string _searchQuery = string.Empty;
    private string? _stagedPresetPath;

    public WindosRetroArchShaderPanel(WindosPlatform platform, Action? onApplied = null)
    {
        _platform = platform;
        _onApplied = onApplied;
        Spacing = 10;
        var prof = StormWindosUiState.Instance.Settings.GetOverlayProfileForPlatform(platform);
        _chain = RetroArchShaderEngine.ParseChain(prof.RetroArchShaderPath);
        _stagedPresetPath = prof.RetroArchShaderPath;
        Rebuild();
    }

    private static string Loc(string key, string en, string ru)
    {
        string v = WindosUiLoc.T(key);
        if (!string.Equals(v, key, StringComparison.Ordinal)) return v;
        v = WindosLoc.Get(key);
        if (!string.Equals(v, key, StringComparison.Ordinal)) return v;
        return string.Equals(WindosLoc.CurrentLanguage, "ru", StringComparison.OrdinalIgnoreCase) ? ru : en;
    }

    private void ApplyChainNow()
    {
        var s = StormWindosUiState.Instance.Settings;
        var prof = s.GetOverlayProfileForPlatform(_platform);
        if (_chain.Passes.Count == 0)
        {
            prof.RetroArchShaderPath = string.Empty;
        }
        else
        {
            string outPath = RetroArchShaderEngine.WriteChainPreset(_chain, RetroArchShaderEngine.ActivePresetPathFor(_platform));
            prof.RetroArchShaderPath = outPath;
        }
        prof.RetroArchShaderGeneration++;
        StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        StormWindosUiState.Instance.SaveSettings();
        _onApplied?.Invoke();
        StormWindosUiState.Instance.NotifyStatus(Loc("ShaderAppliedMsg", "RetroArch shader pipeline applied", "Пайплайн шейдеров RetroArch применён"));
    }

    private void SetPassCount(int count)
    {
        int clamped = Math.Clamp(count, 0, 8);
        var passes = RetroArchShaderEngine.ListAvailablePassShaders();
        var defaultPass = passes.FirstOrDefault(p => p.FileName.Equals("dot.glsl", StringComparison.OrdinalIgnoreCase)) ?? passes.FirstOrDefault();
        while (_chain.Passes.Count > clamped) _chain.Passes.RemoveAt(_chain.Passes.Count - 1);
        while (_chain.Passes.Count < clamped && defaultPass != null)
        {
            _chain.Passes.Add(new WinShaderPassConfig
            {
                ShaderPath = defaultPass.AbsolutePath,
                DisplayName = defaultPass.FileName,
                Filter = WinShaderFilterMode.Nearest,
                Scale = WinShaderScaleMode.Default,
            });
        }
        Rebuild();
    }

    private void Rebuild()
    {
        Children.Clear();

        // Live Before/After Split-Slider Preview BEFORE applying
        var accentColor = StormThemeBrushes.AccentPrimaryColor;
        var previewCtrl = new StormShaderPreviewControl { Height = 155, HorizontalAlignment = HorizontalAlignment.Stretch };
        string previewPath = _stagedPresetPath ?? _chain.Passes.FirstOrDefault()?.ShaderPath ?? string.Empty;
        previewCtrl.SetPreviewState(StormShaderPreviewControl.ResolveModeFromPath(previewPath), previewPath, accentColor);
        var previewGrid = new Grid { Height = 155, HorizontalAlignment = HorizontalAlignment.Stretch };
        previewGrid.Children.Add(previewCtrl);
        static Border BuildPreviewBadge(string t, HorizontalAlignment align) => new()
        {
            HorizontalAlignment = align,
            VerticalAlignment = VerticalAlignment.Top,
            Margin = new Thickness(8),
            Padding = new Thickness(7, 3),
            CornerRadius = new CornerRadius(6),
            IsHitTestVisible = false,
            Background = new SolidColorBrush(Color.FromArgb(195, 7, 10, 18)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(90, 255, 255, 255)),
            BorderThickness = new Thickness(1),
            Child = new TextBlock { Text = t, FontSize = 10, FontWeight = FontWeight.Bold, Foreground = Brushes.White }
        };
        previewGrid.Children.Add(BuildPreviewBadge(WindosLoc.T("ShaderPreviewBefore"), HorizontalAlignment.Left));
        previewGrid.Children.Add(BuildPreviewBadge(WindosLoc.T("ShaderPreviewAfter"), HorizontalAlignment.Right));
        Children.Add(new Border
        {
            CornerRadius = new CornerRadius(12),
            ClipToBounds = true,
            BorderBrush = StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1),
            Background = Brushes.Black,
            Child = previewGrid,
        });

        // Category Filter Dropdown + Search
        (string Key, string Label)[] cats =
        [
            ("all", WindosLoc.T("ShaderCatAll")),
            ("crt", WindosLoc.T("ShaderCatCrt")),
            ("handheld", WindosLoc.T("ShaderCatHandheld")),
            ("pixel", WindosLoc.T("ShaderCatPixel")),
            ("upscale", WindosLoc.T("ShaderCatUpscale")),
            ("custom", WindosLoc.T("ShaderCatCustom")),
        ];
        int catIdx = Math.Max(0, Array.FindIndex(cats, c => string.Equals(c.Key, _activeCategory, StringComparison.Ordinal)));
        var catCombo = new ComboBox
        {
            HorizontalAlignment = HorizontalAlignment.Stretch,
            ItemsSource = cats.Select(c => new DropdownOptionItem(c.Label, "ic_cat_all_games.png")).ToArray(),
            ItemTemplate = StormDropdownIcons.ItemTemplate,
            SelectedIndex = catIdx
        };
        catCombo.SelectionChanged += (_, _) =>
        {
            if (catCombo.SelectedIndex >= 0 && catCombo.SelectedIndex < cats.Length)
            {
                string next = cats[catCombo.SelectedIndex].Key;
                if (!string.Equals(_activeCategory, next, StringComparison.Ordinal))
                {
                    _activeCategory = next;
                    Rebuild();
                }
            }
        };
        Children.Add(catCombo);

        var searchBox = new AuroraSearchBox { Text = _searchQuery, PlaceholderText = WindosLoc.T("ShaderSearchHint"), HorizontalAlignment = HorizontalAlignment.Stretch };
        searchBox.TextChanged += (_, _) => { _searchQuery = searchBox.Text ?? string.Empty; Rebuild(); };
        Children.Add(searchBox);

        // Apply Changes Action Card
        var applyBtn = new AuroraVolumetricButton { IsHero = true, Height = 36, HorizontalAlignment = HorizontalAlignment.Stretch };
        applyBtn.Content = new TextBlock
        {
            Text = Loc("ShaderApplyChanges", "Apply Changes (Instant Hot-Reload)", "Применить изменения (мгновенно)"),
            FontSize = 12,
            FontWeight = FontWeight.Bold,
            Foreground = Brushes.White,
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center,
        };
        applyBtn.Click += (_, _) => ApplyChainNow();
        Children.Add(applyBtn);

        // Quick Actions Bar: Preset loader | Online RetroArch Catalog | Import | Clear
        var toolbar = new WrapPanel { Orientation = Orientation.Horizontal };
        var allPresets = RetroArchShaderEngine.ListAvailablePresets();
        string qLow = _searchQuery.Trim().ToLowerInvariant();
        var presets = allPresets.Where(p =>
        {
            string mode = StormShaderPreviewControl.ResolveModeFromPath(p);
            bool catOk = _activeCategory == "all" ||
                (_activeCategory == "crt" && mode == "crt") ||
                (_activeCategory == "handheld" && (mode == "lcd" || mode == "rgb")) ||
                (_activeCategory == "pixel" && (mode == "nearest" || mode == "sharp")) ||
                (_activeCategory == "upscale" && (mode == "xbrz" || mode == "sharp")) ||
                (_activeCategory == "custom" && p.Contains("custom", StringComparison.OrdinalIgnoreCase));
            bool qOk = string.IsNullOrEmpty(qLow) || Path.GetFileName(p).ToLowerInvariant().Contains(qLow);
            return catOk && qOk;
        }).ToList();
        int selectedPresetIdx = !string.IsNullOrEmpty(_stagedPresetPath)
            ? presets.FindIndex(p => RetroArchShaderEngine.PathsEqual(p, _stagedPresetPath))
            : -1;
        var presetCombo = new ComboBox
        {
            MinWidth = 210,
            Margin = new Thickness(0, 0, 8, 4),
            ItemsSource = new[] { Loc("ShaderPickPreset", "Load Preset...", "Загрузить пресет...") }
                .Concat(presets.Select(Path.GetFileNameWithoutExtension))
                .ToArray(),
            SelectedIndex = selectedPresetIdx >= 0 ? selectedPresetIdx + 1 : 0,
        };
        presetCombo.SelectionChanged += (_, _) =>
        {
            if (presetCombo.SelectedIndex > 0 && presetCombo.SelectedIndex - 1 < presets.Count)
            {
                _stagedPresetPath = presets[presetCombo.SelectedIndex - 1];
                _chain = RetroArchShaderEngine.ParseChain(_stagedPresetPath);
                previewCtrl.SetPreviewState(StormShaderPreviewControl.ResolveModeFromPath(_stagedPresetPath), _stagedPresetPath, accentColor);
                Rebuild();
            }
        };
        toolbar.Children.Add(presetCombo);

        var onlineBtn = new AuroraVolumetricButton { IsHero = _showOnlineCatalog, Height = 30, Margin = new Thickness(0, 0, 6, 4), Padding = new Thickness(10, 0) };
        onlineBtn.Content = new TextBlock { Text = Loc("ShaderBtnOnline", "Online RetroArch Catalog", "Каталог RetroArch"), FontSize = 11, FontWeight = FontWeight.SemiBold, Foreground = _showOnlineCatalog ? Brushes.White : StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
        onlineBtn.Click += async (_, _) =>
        {
            _showOnlineCatalog = !_showOnlineCatalog;
            if (_showOnlineCatalog && _onlineEntries == null)
            {
                _onlineEntries = await RetroArchShaderEngine.FetchOnlineCatalogAsync();
            }
            Rebuild();
        };
        toolbar.Children.Add(onlineBtn);

        var importBtn = new AuroraVolumetricButton { Height = 30, Margin = new Thickness(0, 0, 6, 4), Padding = new Thickness(10, 0) };
        importBtn.Content = new TextBlock { Text = Loc("ShaderBtnImport", "+ Import .glsl/.slang/.zip", "+ Импорт .glsl/.slang/.zip"), FontSize = 11, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
        importBtn.Click += async (_, _) =>
        {
            var top = TopLevel.GetTopLevel(this);
            if (top?.StorageProvider == null) return;
            var picked = await top.StorageProvider.OpenFilePickerAsync(new FilePickerOpenOptions
            {
                Title = Loc("ShaderBtnImport", "Import RetroArch Shader", "Импорт шейдера RetroArch"),
                AllowMultiple = false,
                FileTypeFilter = [new FilePickerFileType("Shaders") { Patterns = ["*.glsl", "*.glslp", "*.slang", "*.slangp", "*.zip"] }],
            });
            string? file = picked.Count > 0 ? picked[0].TryGetLocalPath() : null;
            if (!string.IsNullOrWhiteSpace(file))
            {
                string? importedPreset = RetroArchShaderEngine.ImportCustomShader(file);
                if (!string.IsNullOrWhiteSpace(importedPreset))
                {
                    _chain = RetroArchShaderEngine.ParseChain(importedPreset);
                    ApplyChainNow();
                    Rebuild();
                }
            }
        };
        toolbar.Children.Add(importBtn);

        var clearBtn = new AuroraVolumetricButton { Height = 30, Margin = new Thickness(0, 0, 0, 4), Padding = new Thickness(10, 0) };
        clearBtn.Content = new TextBlock { Text = Loc("ShaderOffName", "Off", "Отключить"), FontSize = 11, FontWeight = FontWeight.SemiBold, Foreground = new SolidColorBrush(Color.Parse("#EF4444")), VerticalAlignment = VerticalAlignment.Center };
        clearBtn.Click += (_, _) => { _stagedPresetPath = string.Empty; _chain = new WinShaderChainConfig(); ApplyChainNow(); Rebuild(); };
        toolbar.Children.Add(clearBtn);
        Children.Add(toolbar);

        // Deduplicated Shader Gallery List (strict single-row selection by normalized slangPath)
        var galleryBorder = new Border
        {
            MaxHeight = 190,
            Padding = new Thickness(6),
            CornerRadius = new CornerRadius(10),
            Background = StormThemeBrushes.RowSurface,
            BorderBrush = StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1),
        };
        var galleryStack = new StackPanel { Spacing = 4 };
        string? highlightedPreset = selectedPresetIdx >= 0 ? presets[selectedPresetIdx] : null;
        foreach (string p in presets)
        {
            string capturedPath = p;
            bool isRowSelected = highlightedPreset != null && RetroArchShaderEngine.PathsEqual(capturedPath, highlightedPreset);
            var rowBorder = new Border
            {
                Padding = new Thickness(10, 6),
                CornerRadius = new CornerRadius(8),
                Background = isRowSelected ? StormThemeBrushes.HoverSurface : Brushes.Transparent,
                BorderBrush = isRowSelected ? new SolidColorBrush(accentColor) : StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(isRowSelected ? 1.5 : 1),
                Cursor = new Cursor(StandardCursorType.Hand),
            };
            var rowGrid = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 8 };
            rowGrid.Children.Add(new TextBlock
            {
                Text = Path.GetFileNameWithoutExtension(capturedPath),
                FontSize = 11.5,
                FontWeight = isRowSelected ? FontWeight.Bold : FontWeight.Medium,
                Foreground = isRowSelected ? new SolidColorBrush(accentColor) : StormThemeBrushes.PrimaryText,
                VerticalAlignment = VerticalAlignment.Center,
                TextTrimming = TextTrimming.CharacterEllipsis,
            });
            var relTag = new TextBlock
            {
                Text = Path.GetFileName(capturedPath),
                FontSize = 10,
                Foreground = StormThemeBrushes.SecondaryText,
                VerticalAlignment = VerticalAlignment.Center,
            };
            rowGrid.Children.Add(relTag);
            Grid.SetColumn(relTag, 1);
            rowBorder.Child = rowGrid;
            rowBorder.PointerPressed += (_, _) =>
            {
                AuroraTactileFeedbackService.Instance.PlayClick();
                _stagedPresetPath = capturedPath;
                _chain = RetroArchShaderEngine.ParseChain(capturedPath);
                previewCtrl.SetPreviewState(StormShaderPreviewControl.ResolveModeFromPath(capturedPath), capturedPath, accentColor);
                Rebuild();
            };
            galleryStack.Children.Add(rowBorder);
        }
        galleryBorder.Child = new ScrollViewer
        {
            Content = galleryStack,
            VerticalScrollBarVisibility = Avalonia.Controls.Primitives.ScrollBarVisibility.Auto,
        };
        Children.Add(galleryBorder);

        if (_showOnlineCatalog)
        {
            var catCard = new Border { Padding = new Thickness(10), CornerRadius = new CornerRadius(10), Background = StormThemeBrushes.RowSurface, BorderBrush = StormThemeBrushes.SubtleBorder, BorderThickness = new Thickness(1) };
            var catStack = new StackPanel { Spacing = 6 };
            foreach (var item in (_onlineEntries ?? []).Take(24))
            {
                var cap = item;
                var r = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 8 };
                r.Children.Add(new TextBlock { Text = $"{cap.Name}  [{cap.Format}]", FontSize = 11, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center });
                var dlBtn = new AuroraVolumetricButton { Height = 26, Padding = new Thickness(10, 0) };
                var dlLbl = new TextBlock { Text = Loc("BezelDownloadBtn", "Download", "Скачать"), FontSize = 10.5, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
                dlBtn.Content = dlLbl;
                dlBtn.Click += async (_, _) =>
                {
                    dlBtn.IsEnabled = false;
                    dlLbl.Text = "...";
                    string? localPreset = await RetroArchShaderEngine.DownloadOnlinePresetAsync(cap);
                    if (!string.IsNullOrWhiteSpace(localPreset))
                    {
                        _chain = RetroArchShaderEngine.ParseChain(localPreset);
                        ApplyChainNow();
                        _showOnlineCatalog = false;
                    }
                    Rebuild();
                };
                r.Children.Add(dlBtn); Grid.SetColumn(dlBtn, 1);
                catStack.Children.Add(r);
            }
            catCard.Child = catStack;
            Children.Add(catCard);
        }

        // Shader Passes Stepper (0..8)
        var passRow = new Border { Padding = new Thickness(12, 8), CornerRadius = new CornerRadius(10), Background = StormThemeBrushes.RowSurface, BorderBrush = StormThemeBrushes.SubtleBorder, BorderThickness = new Thickness(1) };
        var pg = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto,Auto,Auto"), ColumnSpacing = 8 };
        pg.Children.Add(new TextBlock { Text = Loc("ShaderPassesTitle", "Shader Passes", "Проходы шейдера"), FontSize = 12.5, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center });
        var minusBtn = new AuroraVolumetricButton { Width = 32, Height = 28, IsEnabled = _chain.Passes.Count > 0 };
        minusBtn.Content = new TextBlock { Text = "-", FontSize = 15, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        minusBtn.Click += (_, _) => SetPassCount(_chain.Passes.Count - 1);
        pg.Children.Add(minusBtn); Grid.SetColumn(minusBtn, 1);
        var countLbl = new TextBlock { Text = _chain.Passes.Count.ToString(), FontSize = 14, FontWeight = FontWeight.Black, Foreground = StormThemeBrushes.Accent, VerticalAlignment = VerticalAlignment.Center, Margin = new Thickness(6, 0) };
        pg.Children.Add(countLbl); Grid.SetColumn(countLbl, 2);
        var plusBtn = new AuroraVolumetricButton { Width = 32, Height = 28, IsEnabled = _chain.Passes.Count < 8 };
        plusBtn.Content = new TextBlock { Text = "+", FontSize = 15, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        plusBtn.Click += (_, _) => SetPassCount(_chain.Passes.Count + 1);
        pg.Children.Add(plusBtn); Grid.SetColumn(plusBtn, 3);
        passRow.Child = pg;
        Children.Add(passRow);

        var allChoices = RetroArchShaderEngine.ListAvailablePassShaders();
        string[] choiceLabels = allChoices.Select(c => $"{c.FileName}  [{c.Category} - {c.Format}]").ToArray();
        string[] filterLabels = [Loc("FilterDontCare", "Don't Care", "Не важно"), Loc("FilterNearest", "Nearest", "Ближайший"), Loc("FilterLinear", "Linear", "Линейный")];
        string[] scaleLabels = [Loc("ScaleDefault", "Default", "По умолчанию"), "1x", "2x", "3x", "4x", "5x", Loc("ScaleViewport", "Viewport", "Весь экран")];

        for (int i = 0; i < _chain.Passes.Count; i++)
        {
            int idx = i;
            var pass = _chain.Passes[idx];
            var passCard = new Border { Padding = new Thickness(10), CornerRadius = new CornerRadius(10), Background = StormThemeBrushes.RowSurface, BorderBrush = StormThemeBrushes.SubtleBorder, BorderThickness = new Thickness(1) };
            var ps = new StackPanel { Spacing = 6 };

            int selShaderIdx = Math.Max(0, allChoices.FindIndex(c => string.Equals(c.AbsolutePath, pass.ShaderPath, StringComparison.OrdinalIgnoreCase) || string.Equals(c.FileName, pass.DisplayName, StringComparison.OrdinalIgnoreCase)));
            ps.Children.Add(MakeComboRow(string.Format(Loc("ShaderPassNumFmt", "Shader #{0}", "Шейдер #{0}"), idx), choiceLabels, selShaderIdx, chIdx =>
            {
                var chosen = allChoices[Math.Clamp(chIdx, 0, allChoices.Count - 1)];
                pass.ShaderPath = chosen.AbsolutePath;
                pass.DisplayName = chosen.FileName;
                Rebuild();
            }));
            ps.Children.Add(MakeComboRow(string.Format(Loc("ShaderPassFilterFmt", "Shader #{0} Filter", "Шейдер #{0} Фильтр"), idx), filterLabels, (int)pass.Filter, fIdx =>
            {
                pass.Filter = (WinShaderFilterMode)Math.Clamp(fIdx, 0, 2);
            }));
            ps.Children.Add(MakeComboRow(string.Format(Loc("ShaderPassScaleFmt", "Shader #{0} Scale", "Шейдер #{0} Масштаб"), idx), scaleLabels, (int)pass.Scale, scIdx =>
            {
                pass.Scale = (WinShaderScaleMode)Math.Clamp(scIdx, 0, 6);
            }));
            passCard.Child = ps;
            Children.Add(passCard);
        }

        // Dynamic #pragma parameter sliders (e.g. dot.glsl: Gamma, Shine, Blend, Soft)
        var defs = RetroArchShaderEngine.CollectChainParameters(_chain);
        if (defs.Count > 0)
        {
            var paramCard = new Border { Padding = new Thickness(12), CornerRadius = new CornerRadius(10), Background = StormThemeBrushes.RowSurface, BorderBrush = StormThemeBrushes.SubtleBorder, BorderThickness = new Thickness(1) };
            var pStack = new StackPanel { Spacing = 6 };
            var pHdr = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto") };
            pHdr.Children.Add(new TextBlock { Text = Loc("ShaderParamsTitle", "Shader Parameters", "Параметры шейдера"), FontSize = 12, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.Accent, VerticalAlignment = VerticalAlignment.Center });
            var rst = new AuroraVolumetricButton { Height = 24, Padding = new Thickness(8, 0) };
            rst.Content = new TextBlock { Text = Loc("ResetDefaults", "Reset", "Сбросить"), FontSize = 10.5, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
            rst.Click += (_, _) => { _chain.Parameters.Clear(); Rebuild(); };
            pHdr.Children.Add(rst); Grid.SetColumn(rst, 1);
            pStack.Children.Add(pHdr);

            foreach (var d in defs)
            {
                var capDef = d;
                float val = _chain.Parameters.TryGetValue(capDef.Id, out float ov) ? ov : capDef.DefaultValue;
                var row = new Grid { ColumnDefinitions = new ColumnDefinitions("190,*,56"), ColumnSpacing = 8 };
                row.Children.Add(new TextBlock { Text = capDef.Label, FontSize = 11.5, Foreground = StormThemeBrushes.BodyText, VerticalAlignment = VerticalAlignment.Center, TextTrimming = TextTrimming.CharacterEllipsis });
                var sl = new Slider { Minimum = capDef.MinValue, Maximum = Math.Max(capDef.MinValue + 0.01f, capDef.MaxValue), Value = val };
                var vTxt = new TextBlock { Text = val.ToString("0.00", CultureInfo.InvariantCulture), FontSize = 11.5, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.Accent, VerticalAlignment = VerticalAlignment.Center, HorizontalAlignment = HorizontalAlignment.Right };
                sl.PropertyChanged += (_, ch) =>
                {
                    if (ch.Property == Slider.ValueProperty)
                    {
                        float nv = (float)sl.Value;
                        if (capDef.Step > 0f) nv = MathF.Round((nv - capDef.MinValue) / capDef.Step) * capDef.Step + capDef.MinValue;
                        nv = Math.Clamp(nv, capDef.MinValue, capDef.MaxValue);
                        _chain.Parameters[capDef.Id] = nv;
                        vTxt.Text = nv.ToString("0.00", CultureInfo.InvariantCulture);
                    }
                };
                row.Children.Add(sl); Grid.SetColumn(sl, 1);
                row.Children.Add(vTxt); Grid.SetColumn(vTxt, 2);
                pStack.Children.Add(row);
            }
            paramCard.Child = pStack;
            Children.Add(paramCard);
        }
    }

    private static Grid MakeComboRow(string label, string[] items, int selectedIdx, Action<int> onChanged)
    {
        var g = new Grid { ColumnDefinitions = new ColumnDefinitions("*,240"), ColumnSpacing = 10 };
        g.Children.Add(new TextBlock { Text = label, FontSize = 11.5, Foreground = StormThemeBrushes.BodyText, VerticalAlignment = VerticalAlignment.Center });
        var cb = new ComboBox { ItemsSource = items, SelectedIndex = Math.Clamp(selectedIdx, 0, Math.Max(0, items.Length - 1)), HorizontalAlignment = HorizontalAlignment.Stretch };
        cb.SelectionChanged += (_, _) => { if (cb.SelectedIndex >= 0) onChanged(cb.SelectedIndex); };
        g.Children.Add(cb); Grid.SetColumn(cb, 1);
        return g;
    }
}
