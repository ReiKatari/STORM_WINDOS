// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Storm.AuroraFluid.Kit.Controls;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Services;
using StormWindos.Core.Configuration;
using StormWindos.Core.Library;
using StormWindos.Core.Localization;
using StormWindos.Core.Native;
using StormWindos.Core.Paths;
using StormWindos.Core.Subsystems;
using StormWindos.UI.Common;
using StormWindos.UI.Views.Bento;

namespace StormWindos.UI.Views.Modals;

public class RomDetailsModal : AuroraGlassCard
{
    private readonly WindosRomRecord _rom;
    private readonly WrapPanel _tabBar;
    private readonly ContentControl _tabContent;
    private readonly TextBlock _headerTitle;
    private readonly List<TextBlock> _tabLabels = [];
    private int _selectedTab;

    public event Action? CloseRequested;

    public RomDetailsModal(WindosRomRecord rom, int initialTab = 0)
    {
        _rom = rom;
        _selectedTab = initialTab;
        MaxWidth = 660;
        MaxHeight = 560;
        Margin = new Thickness(24, 18);
        HorizontalAlignment = HorizontalAlignment.Stretch;
        VerticalAlignment = VerticalAlignment.Center;
        Padding = new Thickness(20);
        SpotlightEnabled = true;

        var mainGrid = new Grid { RowDefinitions = new RowDefinitions("Auto,Auto,*") };

        var header = new Grid { ColumnDefinitions = new ColumnDefinitions("Auto,*,Auto"), ColumnSpacing = 8, Margin = new Thickness(0, 0, 0, 10) };
        header.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.RomCartridge, Size = 20, VerticalAlignment = VerticalAlignment.Center });
        _headerTitle = new TextBlock
        {
            Text = $"{_rom.GetCleanTitleBeforeYear()} ({_rom.PlatformFullName})",
            FontSize = 14,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.Accent,
            VerticalAlignment = VerticalAlignment.Center,
            TextTrimming = TextTrimming.CharacterEllipsis
        };
        header.Children.Add(_headerTitle);
        Grid.SetColumn(_headerTitle, 1);

        var closeBtn = new Button
        {
            Width = 30,
            Height = 30,
            Background = Brushes.Transparent,
            BorderThickness = new Thickness(0),
            Cursor = new Cursor(StandardCursorType.Hand),
            Content = new AuroraVectorIcon { Kind = AuroraIconKind.WindowClose, Size = 13 }
        };
        closeBtn.Click += (_, _) => CloseRequested?.Invoke();
        StormTooltipHelper.SetTip(closeBtn, WindosLoc.T("ActionClose"));
        header.Children.Add(closeBtn);
        Grid.SetColumn(closeBtn, 2);
        mainGrid.Children.Add(header);

        _tabBar = new WrapPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 0, 0, 12) };
        AddTabHeader(0, AuroraIconKind.InfoCrystal, WindosLoc.T("RomDetailsTabInfo"));
        AddTabHeader(1, AuroraIconKind.CheatMatrix, WindosLoc.T("InspectorBtnCheats"));
        AddTabHeader(2, AuroraIconKind.SaveSlotRibbon, WindosLoc.T("RomDetailsTabSaves"));
        AddTabHeader(3, AuroraIconKind.SettingsCore, WindosLoc.T("MenuSettings"));
        mainGrid.Children.Add(_tabBar);
        Grid.SetRow(_tabBar, 1);

        _tabContent = new ContentControl();
        mainGrid.Children.Add(_tabContent);
        Grid.SetRow(_tabContent, 2);

        Content = mainGrid;

        WindosLoc.LanguageChanged += _ => Avalonia.Threading.Dispatcher.UIThread.Post(() =>
        {
            if (_tabLabels.Count >= 4)
            {
                _tabLabels[0].Text = WindosLoc.T("RomDetailsTabInfo");
                _tabLabels[1].Text = WindosLoc.T("InspectorBtnCheats");
                _tabLabels[2].Text = WindosLoc.T("RomDetailsTabSaves");
                _tabLabels[3].Text = WindosLoc.T("MenuSettings");
            }
            LoadTab(_selectedTab);
        });

        StormThemeBrushes.BindTheme(this, () =>
        {
            _headerTitle.Foreground = StormThemeBrushes.Accent;
            LoadTab(_selectedTab);
        });
        LoadTab(_selectedTab);
    }

    private void AddTabHeader(int idx, AuroraIconKind icon, string title)
    {
        var btn = new Border
        {
            Height = 32,
            Margin = new Thickness(0, 0, 6, 4),
            Padding = new Thickness(10, 4),
            CornerRadius = new CornerRadius(8),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand)
        };
        var s = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 6, VerticalAlignment = VerticalAlignment.Center };
        s.Children.Add(new AuroraVectorIcon { Kind = icon, Size = 14, VerticalAlignment = VerticalAlignment.Center });
        var lbl = new TextBlock { Text = title, FontSize = 11.5, FontWeight = FontWeight.Medium, VerticalAlignment = VerticalAlignment.Center };
        _tabLabels.Add(lbl);
        s.Children.Add(lbl);
        btn.Child = s;
        btn.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            LoadTab(idx);
        };
        StormTooltipHelper.SetTip(btn, title);
        _tabBar.Children.Add(btn);
    }

    private void LoadTab(int index)
    {
        _selectedTab = index;
        var accent = StormThemeBrushes.AccentPrimaryColor;

        for (int i = 0; i < _tabBar.Children.Count; i++)
        {
            if (_tabBar.Children[i] is Border b)
            {
                bool sel = i == index;
                b.Background = sel ? StormThemeBrushes.HoverSurface : Brushes.Transparent;
                b.BorderBrush = sel ? new SolidColorBrush(accent) : StormThemeBrushes.SubtleBorder;
                if (b.Child is StackPanel sp && sp.Children.Count > 1 && sp.Children[1] is TextBlock tb)
                {
                    tb.Foreground = sel ? StormThemeBrushes.PrimaryText : StormThemeBrushes.BodyText;
                }
            }
        }

        var scroll = new ScrollViewer { Padding = new Thickness(0, 0, 8, 0) };
        var stack = new StackPanel { Spacing = 8 };
        switch (index)
        {
            case 0: BuildInfoTab(stack); break;
            case 1: BuildCheatsTab(stack); break;
            case 2: BuildSavesTab(stack); break;
            case 3: BuildConfigTab(stack); break;
        }
        scroll.Content = stack;
        _tabContent.Content = scroll;
    }

    private void BuildInfoTab(StackPanel stack)
    {
        string sourceName = !string.IsNullOrWhiteSpace(_rom.FileName) ? _rom.FileName : _rom.FilePath;
        string ext = Path.GetExtension(sourceName).ToUpperInvariant();
        if (string.IsNullOrWhiteSpace(ext)) ext = "-";

        stack.Children.Add(CreateMetaRow(WindosLoc.T("RomFieldTitle"), _rom.GetCleanTitleBeforeYear()));
        stack.Children.Add(CreateMetaRow(WindosLoc.T("RomFieldFile"), _rom.FilePath));
        stack.Children.Add(CreateMetaRow(WindosLoc.T("RomFieldExtension"), ext));
        stack.Children.Add(CreateMetaRow(WindosLoc.T("RomFieldPlatform"), _rom.PlatformFullName));
        stack.Children.Add(CreateMetaRow(WindosLoc.T("RomFieldHeader"), string.IsNullOrWhiteSpace(_rom.Title) ? "-" : _rom.Title));
        stack.Children.Add(CreateMetaRow(WindosLoc.T("RomFieldCode"), string.IsNullOrWhiteSpace(_rom.GameCode) ? "-" : _rom.GameCode));
        stack.Children.Add(CreateMetaRow(WindosLoc.T("RomFieldRegion"), WindosLoc.LocalizeRegion(_rom.Region)));
        stack.Children.Add(CreateMetaRow(WindosLoc.T("RomFieldSize"), $"{BentoRomCard.FormatRomSize(_rom.RomSize)} ({_rom.RomSize} {WindosLoc.T("UnitBytes")})"));
        stack.Children.Add(CreateMetaRow("CRC32:", _rom.Crc32Hex));
        stack.Children.Add(CreateMetaRow("MD5:", _rom.Md5));

        string raHash = !string.IsNullOrWhiteSpace(_rom.RaHash)
            ? _rom.RaHash
            : StormWindosUiState.Instance.RetroAchievements.ComputeRomHash(_rom.FilePath, _rom.Platform);
        _rom.RaHash = raHash;
        stack.Children.Add(CreateMetaRow(WindosLoc.T("RomFieldRaHash"), string.IsNullOrWhiteSpace(raHash) ? "-" : raHash));

        var badges = new WrapPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 6, 0, 0) };
        BentoRomCard.AddHardwareBadges(badges, _rom.HardwareFlags);
        if (badges.Children.Count > 0) stack.Children.Add(badges);

        var sgwUpdate = StormWindosUiState.Instance.GetUpdateForRom(_rom);
        if (sgwUpdate != null)
        {
            var updCard = new Border
            {
                Margin = new Thickness(0, 8, 0, 0),
                Padding = new Thickness(12, 10),
                CornerRadius = new CornerRadius(10),
                Background = new SolidColorBrush(Color.FromArgb(30, 16, 185, 129)),
                BorderBrush = new SolidColorBrush(Color.Parse("#10B981")),
                BorderThickness = new Thickness(1)
            };
            var updStack = new StackPanel { Spacing = 6 };
            updStack.Children.Add(new TextBlock
            {
                Text = $"{sgwUpdate.RemoteGame.Title} ({sgwUpdate.LocalVersion} -> {sgwUpdate.RemoteVersion})",
                FontSize = 12,
                FontWeight = FontWeight.Bold,
                Foreground = StormThemeBrushes.PrimaryText,
                TextWrapping = TextWrapping.Wrap
            });
            updStack.Children.Add(new TextBlock
            {
                Text = WindosLoc.T("SgwSaveMigrationNote"),
                FontSize = 11,
                Foreground = StormThemeBrushes.SecondaryText,
                TextWrapping = TextWrapping.Wrap
            });
            var updBtnLabel = new TextBlock
            {
                Text = WindosLoc.T("BtnUpdateFromSgw"),
                FontSize = 12,
                FontWeight = FontWeight.Bold,
                Foreground = Brushes.White,
                HorizontalAlignment = HorizontalAlignment.Center,
                VerticalAlignment = VerticalAlignment.Center
            };
            var updBtn = new AuroraVolumetricButton
            {
                IsHero = true,
                Height = 36,
                HorizontalAlignment = HorizontalAlignment.Stretch,
                Content = updBtnLabel
            };
            updBtn.Click += async (_, _) =>
            {
                updBtn.IsEnabled = false;
                var progress = new Progress<SgwDownloadProgress>(p =>
                {
                    Avalonia.Threading.Dispatcher.UIThread.Post(() =>
                    {
                        if (p.TotalBytes > 1)
                        {
                            int pct = (int)Math.Clamp((double)p.DownloadedBytes * 100.0 / p.TotalBytes, 0.0, 100.0);
                            updBtnLabel.Text = $"{pct}%";
                        }
                        else if (!string.IsNullOrWhiteSpace(p.StatusText))
                        {
                            updBtnLabel.Text = p.StatusText;
                        }
                    });
                });
                var res = await StormWindosUiState.Instance.DownloadCatalogGameAsync(sgwUpdate.RemoteGame, _rom, progress);
                Avalonia.Threading.Dispatcher.UIThread.Post(() =>
                {
                    if (res.Success)
                    {
                        CloseRequested?.Invoke();
                    }
                    else
                    {
                        updBtn.IsEnabled = true;
                        updBtnLabel.Text = WindosLoc.T("BtnUpdateFromSgw");
                        if (!string.IsNullOrWhiteSpace(res.ErrorMessage))
                        {
                            StormWindosUiState.Instance.NotifyStatus(res.ErrorMessage);
                        }
                    }
                });
            };
            updStack.Children.Add(updBtn);
            updCard.Child = updStack;
            stack.Children.Add(updCard);
        }
    }

    private void BuildCheatsTab(StackPanel stack)
    {
        bool cheatsBlocked = StormWindosUiState.Instance.IsEmulationActive && StormWindosUiState.Instance.Emulator.IsHardcoreMode;
        if (cheatsBlocked)
        {
            stack.Children.Add(new Border
            {
                Padding = new Thickness(10, 7),
                CornerRadius = new CornerRadius(8),
                Background = new SolidColorBrush(Color.FromArgb(40, 250, 204, 21)),
                BorderBrush = new SolidColorBrush(Color.Parse("#FACC15")),
                BorderThickness = new Thickness(1),
                Child = new TextBlock
                {
                    Text = WindosLoc.T("CheatsHardcoreLocked"),
                    FontSize = 11.5,
                    FontWeight = FontWeight.SemiBold,
                    Foreground = StormThemeBrushes.PrimaryText,
                    TextWrapping = TextWrapping.Wrap
                }
            });
        }

        string romKey = !string.IsNullOrWhiteSpace(_rom.FileName) ? _rom.FileName : _rom.GameCode;
        var cheats = StormWindosUiState.Instance.Cheats;
        cheats.LoadCheatsForRom(romKey);

        var listPanel = new StackPanel { Spacing = 6, IsEnabled = !cheatsBlocked };
        void RebuildList()
        {
            listPanel.Children.Clear();
            var list = cheats.Cheats;
            if (list.Count == 0)
            {
                listPanel.Children.Add(new TextBlock { Text = WindosLoc.T("CheatsNoneAdded"), FontSize = 11.5, Foreground = StormThemeBrushes.SecondaryText });
                return;
            }

            for (int i = 0; i < list.Count; i++)
            {
                int idx = i;
                var item = list[idx];
                var row = new Border
                {
                    Padding = new Thickness(10, 6),
                    CornerRadius = new CornerRadius(8),
                    Background = StormThemeBrushes.RowSurface,
                    BorderBrush = StormThemeBrushes.SubtleBorder,
                    BorderThickness = new Thickness(1)
                };
                var rg = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto") };
                var cb = new AuroraNeonCheckBox { Label = $"{item.Name} ({item.Code})", IsChecked = item.Enabled };
                cb.IsCheckedChanged += (_, _) =>
                {
                    cheats.ToggleCheat(idx, romKey);
                    StormWindosUiState.Instance.ApplyLiveCheats();
                };
                rg.Children.Add(cb);

                var del = new Button { Width = 28, Height = 28, Background = Brushes.Transparent, BorderThickness = new Thickness(0), Cursor = new Cursor(StandardCursorType.Hand), Content = new AuroraVectorIcon { Kind = AuroraIconKind.TrashClean, Size = 13 } };
                StormTooltipHelper.SetTip(del, WindosLoc.T("BtnRemoveFolder"));
                del.Click += (_, _) =>
                {
                    cheats.RemoveCheat(idx, romKey);
                    StormWindosUiState.Instance.ApplyLiveCheats();
                    RebuildList();
                };
                rg.Children.Add(del);
                Grid.SetColumn(del, 1);

                row.Child = rg;
                listPanel.Children.Add(row);
            }
        }
        RebuildList();
        stack.Children.Add(listPanel);

        var nameBox = new TextBox { PlaceholderText = WindosLoc.T("CheatNamePlaceholder"), Height = 32, IsEnabled = !cheatsBlocked };
        var codeBox = new TextBox { PlaceholderText = WindosLoc.T("CheatCodePlaceholder"), MinHeight = 64, MaxHeight = 156, AcceptsReturn = true, TextWrapping = TextWrapping.Wrap, IsEnabled = !cheatsBlocked };
        var addToCodeBtn = new AuroraVolumetricButton { Height = 32, MinWidth = 150, Padding = new Thickness(12, 0), IsEnabled = !cheatsBlocked };
        addToCodeBtn.Content = new TextBlock { Text = WindosLoc.T("CheatAddToCode"), FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        StormTooltipHelper.SetTip(addToCodeBtn, WindosLoc.T("CheatAddToCode"));
        addToCodeBtn.Click += (_, _) =>
        {
            string cur = codeBox.Text ?? string.Empty;
            if (cur.Length > 0 && !cur.EndsWith("\n")) cur += "\n";
            codeBox.Text = cur;
            codeBox.CaretIndex = cur.Length;
            codeBox.Focus();
        };
        var addBtn = new AuroraVolumetricButton { Height = 32, Width = 180, HorizontalAlignment = HorizontalAlignment.Left, IsEnabled = !cheatsBlocked };
        addBtn.Content = new TextBlock { Text = WindosLoc.T("BtnAddCheatCode"), FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        StormTooltipHelper.SetTip(addBtn, WindosLoc.T("BtnAddCheatCode"));
        addBtn.Click += (_, _) =>
        {
            string n = (nameBox.Text ?? string.Empty).Trim();
            string c = (codeBox.Text ?? string.Empty).Trim();
            if (string.IsNullOrWhiteSpace(n) || string.IsNullOrWhiteSpace(c)) return;
            cheats.AddCheat(new WindosCheatEntry { Name = n, Code = c, Enabled = true }, romKey);
            StormWindosUiState.Instance.ApplyLiveCheats();
            nameBox.Text = string.Empty;
            codeBox.Text = string.Empty;
            RebuildList();
        };
        stack.Children.Add(nameBox);
        stack.Children.Add(codeBox);
        var btnRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8 };
        btnRow.Children.Add(addToCodeBtn);
        btnRow.Children.Add(addBtn);
        stack.Children.Add(btnRow);
    }

    private void BuildSavesTab(StackPanel stack)
    {
        string key = !string.IsNullOrWhiteSpace(_rom.FileName) ? _rom.FileName : _rom.GameCode;
        string savPath = StormWindosPaths.GetSaveFilePath(key);
        stack.Children.Add(CreateMetaRow(WindosLoc.T("RomFieldSavSave"), savPath));
        stack.Children.Add(CreateMetaRow(WindosLoc.T("RomFieldSavSize"), File.Exists(savPath) ? $"{new FileInfo(savPath).Length / 1024.0:0.1} {WindosLoc.T("UnitKb")}" : WindosLoc.T("RomSavNotCreated")));

        for (int i = 0; i < 10; i++)
        {
            int slot = i;
            string slotPath = StormWindosPaths.GetSaveStateFilePath(key, slot);
            string thumbPath = StormWindosPaths.GetSaveStateThumbnailPath(key, slot);
            bool exists = File.Exists(slotPath);
            var row = new Border
            {
                Padding = new Thickness(10, 6),
                CornerRadius = new CornerRadius(8),
                Background = StormThemeBrushes.RowSurface,
                BorderBrush = StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(1)
            };
            var g = new Grid { ColumnDefinitions = new ColumnDefinitions("Auto,78,*,Auto"), ColumnSpacing = 10 };

            var thumbBox = new Border
            {
                Width = 64,
                Height = 42,
                CornerRadius = new CornerRadius(6),
                Background = StormThemeBrushes.CardSurface,
                BorderBrush = StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(1),
                ClipToBounds = true,
                Child = new Image
                {
                    Stretch = Stretch.Uniform,
                    Source = File.Exists(thumbPath) ? BitmapHelper.LoadBitmapCached(thumbPath) : null
                }
            };
            g.Children.Add(thumbBox);

            var slotLbl = new TextBlock { Text = WindosLoc.Format("SlotNumberFmt", slot + 1), FontSize = 11.5, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
            g.Children.Add(slotLbl);
            Grid.SetColumn(slotLbl, 1);

            var dt = new TextBlock
            {
                Text = exists ? $"{new FileInfo(slotPath).Length / 1024.0:0.1} {WindosLoc.T("UnitKb")} | {File.GetLastWriteTime(slotPath):dd.MM.yyyy HH:mm}" : WindosLoc.T("SlotEmptyLabel"),
                FontSize = 11,
                Foreground = StormThemeBrushes.SecondaryText,
                VerticalAlignment = VerticalAlignment.Center,
                TextTrimming = TextTrimming.CharacterEllipsis
            };
            g.Children.Add(dt);
            Grid.SetColumn(dt, 2);

            if (exists)
            {
                var delBtn = new Button { Width = 28, Height = 28, Background = Brushes.Transparent, BorderThickness = new Thickness(0), Cursor = new Cursor(StandardCursorType.Hand), Content = new AuroraVectorIcon { Kind = AuroraIconKind.TrashClean, Size = 13 } };
                StormTooltipHelper.SetTip(delBtn, WindosLoc.T("BtnRemoveFolder"));
                delBtn.Click += (_, _) =>
                {
                    try { File.Delete(slotPath); } catch { }
                    try { if (File.Exists(thumbPath)) File.Delete(thumbPath); } catch { }
                    LoadTab(2);
                };
                g.Children.Add(delBtn);
                Grid.SetColumn(delBtn, 3);
            }
            row.Child = g;
            stack.Children.Add(row);
        }
    }

    private void BuildConfigTab(StackPanel stack)
    {
        var ui = StormWindosUiState.Instance;
        string globalLbl = WindosUiLoc.T("ScaleDefault");

        StormVideoFilter? pendingFilter = _rom.OverrideVideoFilter;
        WindosScaleMode? pendingScale = _rom.OverrideScaleMode;
        float? pendingFastForward = _rom.OverrideFastForwardMultiplier;
        bool? pendingRewind = _rom.OverrideRewindEnabled;

        stack.Children.Add(new TextBlock
        {
            Text = _rom.GetCleanTitleBeforeYear(),
            FontSize = 12,
            FontWeight = FontWeight.SemiBold,
            Foreground = StormThemeBrushes.PrimaryText,
            TextTrimming = TextTrimming.CharacterEllipsis,
            Margin = new Thickness(0, 0, 0, 4)
        });

        ComboBox AddComboRow(string label, string[] items, int selectedIdx, Action<int> onPick)
        {
            var g = new Grid { ColumnDefinitions = new ColumnDefinitions("210,*"), ColumnSpacing = 8, Margin = new Thickness(0, 2) };
            var lbl = new TextBlock
            {
                Text = label,
                FontSize = 11.5,
                Foreground = StormThemeBrushes.SecondaryText,
                VerticalAlignment = VerticalAlignment.Center,
                TextTrimming = TextTrimming.CharacterEllipsis
            };
            g.Children.Add(lbl);
            var cb = new ComboBox
            {
                ItemsSource = items,
                SelectedIndex = Math.Clamp(selectedIdx, 0, Math.Max(0, items.Length - 1)),
                HorizontalAlignment = HorizontalAlignment.Stretch,
                FontSize = 11.5
            };
            cb.SelectionChanged += (_, _) =>
            {
                if (cb.SelectedIndex >= 0) onPick(cb.SelectedIndex);
            };
            StormTooltipHelper.SetTip(cb, label);
            StormTooltipHelper.SetTip(g, label);
            g.Children.Add(cb);
            Grid.SetColumn(cb, 1);
            stack.Children.Add(g);
            return cb;
        }

        string[] filterNames =
        [
            globalLbl,
            WindosLoc.T("FilterNearest"),
            WindosLoc.T("FilterBilinear"),
            WindosLoc.T("FilterLcdGrid"),
            WindosLoc.T("FilterRgbSubpixel"),
            WindosLoc.T("FilterXbrzLite"),
            WindosLoc.T("FilterCrtScanlines"),
            WindosLoc.T("FilterSharpBilinear"),
            WindosLoc.T("FilterFsr1"),
            WindosLoc.T("FilterFsr3"),
        ];
        int filterIdx = pendingFilter.HasValue ? (int)pendingFilter.Value + 1 : 0;
        AddComboRow(WindosLoc.T("SetVideoFilterLabel"), filterNames, filterIdx, idx =>
        {
            pendingFilter = idx == 0 ? null : (StormVideoFilter)(idx - 1);
        });

        string[] scaleNames =
        [
            globalLbl,
            WindosLoc.T("SetAspectKeep"),
            WindosLoc.T("SetAspectInt"),
            WindosLoc.T("SetAspectStretch"),
        ];
        int scaleIdx = pendingScale.HasValue ? (int)pendingScale.Value + 1 : 0;
        AddComboRow(WindosLoc.T("SetAspectModeLabel"), scaleNames, scaleIdx, idx =>
        {
            pendingScale = idx == 0 ? null : (WindosScaleMode)(idx - 1);
        });

        float[] ffVals = [1.5f, 2.0f, 3.0f, 4.0f, 6.0f, 8.0f];
        string[] ffNames = [globalLbl, "1.5x", "2.0x", "3.0x", "4.0x", "6.0x", "8.0x"];
        int ffIdx = pendingFastForward.HasValue
            ? Array.FindIndex(ffVals, v => Math.Abs(v - pendingFastForward.Value) < 0.05f) + 1
            : 0;
        AddComboRow(WindosLoc.T("SetFastForwardLabel"), ffNames, Math.Max(0, ffIdx), idx =>
        {
            pendingFastForward = idx == 0 ? null : ffVals[idx - 1];
        });

        string[] boolOpts = [globalLbl, WindosLoc.T("HudRewindBtn"), WindosLoc.T("CommonOffState")];
        int rewindIdx = pendingRewind.HasValue ? (pendingRewind.Value ? 1 : 2) : 0;
        AddComboRow(WindosLoc.T("SetRewindEnable"), boolOpts, rewindIdx, idx =>
        {
            pendingRewind = idx == 0 ? null : (idx == 1);
        });

        var btnRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 10, Margin = new Thickness(0, 12, 0, 4) };
        var saveBtn = new AuroraVolumetricButton
        {
            IsHero = true,
            Height = 34,
            Padding = new Thickness(16, 4),
            Content = new TextBlock { Text = WindosLoc.T("SaveSettingsBtn"), FontSize = 12, FontWeight = FontWeight.Bold, Foreground = Brushes.White }
        };
        saveBtn.Click += (_, _) =>
        {
            _rom.OverrideVideoFilter = pendingFilter;
            _rom.OverrideScaleMode = pendingScale;
            _rom.OverrideFastForwardMultiplier = pendingFastForward;
            _rom.OverrideRewindEnabled = pendingRewind;
            ui.Library.SaveMetadataChanges();
            if (ui.IsEmulationActive && string.Equals(ui.Emulator.ActiveRomKey, Path.GetFileNameWithoutExtension(_rom.FilePath), StringComparison.OrdinalIgnoreCase))
            {
                ui.Emulator.ApplyRomOverrides(_rom, ui.Settings, ui.RetroAchievements.IsHardcoreMode);
            }
            ui.NotifyStatus(WindosLoc.T("UiConfigSaved"));
        };
        StormTooltipHelper.SetTip(saveBtn, WindosLoc.T("SaveSettingsBtn"));

        var resetBtn = new AuroraVolumetricButton
        {
            Height = 34,
            Padding = new Thickness(14, 4),
            Content = new TextBlock { Text = WindosUiLoc.T("ResetDefaults"), FontSize = 12, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText }
        };
        resetBtn.Click += (_, _) =>
        {
            _rom.OverrideVideoFilter = null;
            _rom.OverrideScaleMode = null;
            _rom.OverrideFastForwardMultiplier = null;
            _rom.OverrideRewindEnabled = null;
            ui.Library.SaveMetadataChanges();
            if (ui.IsEmulationActive && string.Equals(ui.Emulator.ActiveRomKey, Path.GetFileNameWithoutExtension(_rom.FilePath), StringComparison.OrdinalIgnoreCase))
            {
                ui.Emulator.ApplyRomOverrides(_rom, ui.Settings, ui.RetroAchievements.IsHardcoreMode);
            }
            ui.NotifyStatus(WindosLoc.T("UiConfigSaved"));
            LoadTab(3);
        };
        StormTooltipHelper.SetTip(resetBtn, WindosUiLoc.T("ResetDefaults"));

        btnRow.Children.Add(saveBtn);
        btnRow.Children.Add(resetBtn);
        stack.Children.Add(btnRow);
    }

    private static Grid CreateMetaRow(string label, string val)
    {
        var g = new Grid { ColumnDefinitions = new ColumnDefinitions("190,*"), Margin = new Thickness(0, 2) };
        g.Children.Add(new TextBlock { Text = label, FontSize = 11, Foreground = StormThemeBrushes.SecondaryText });
        var vt = new TextBlock { Text = val, FontSize = 11, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, TextTrimming = TextTrimming.CharacterEllipsis };
        StormTooltipHelper.SetTip(vt, $"{label} {val}");
        g.Children.Add(vt);
        Grid.SetColumn(vt, 1);
        return g;
    }
}
