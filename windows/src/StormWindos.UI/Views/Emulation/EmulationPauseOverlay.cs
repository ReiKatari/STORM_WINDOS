// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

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
using StormWindos.Core.Configuration;
using StormWindos.Core.Engine;
using StormWindos.Core.Localization;
using StormWindos.Core.Native;
using StormWindos.Core.Paths;
using StormWindos.UI.Common;
using StormWindos.UI.Views.Skins;

namespace StormWindos.UI.Views.Emulation;

/// <summary>
/// Full-featured In-Game Quick Pause & Tuning Overlay:
/// 10 Savestate Slots with Screenshot Thumbnails, Rewind, Fast-Forward 1x..8x,
/// Instant Skin/Overlay switcher, Video/Color Correction/Monitor Phosphor, 6-Channel Audio Mixer,
/// Cheats, 3D Hardware Skins, Video, Audio, STORM COMPILER, Reset, Exit.
/// </summary>
public class EmulationPauseOverlay : Border
{
    private readonly StackPanel _bodyPanel;
    private readonly WrapPanel _tabBar;
    private readonly TextBlock _bannerGameTitle;
    private readonly TextBlock _bannerTelemetry;
    private readonly TextBlock _pausedBadgeLabel;
    private readonly TextBlock _resumeBtnLabel;
    private readonly List<TextBlock> _tabLabels = [];
    private readonly List<Border> _bottomPills = [];
    private readonly Border _bottomRewindBtn;
    private readonly TextBlock _bottomRewindLabel;
    private readonly TextBlock _bottomResetLabel;
    private readonly TextBlock _bottomExitLabel;
    private int _activeTab;
    private bool _pendingHardcoreConfirm;
    private bool _fsr3BlockedNotice;
    private DateTime _sessionOpenedUtc = DateTime.UtcNow;

    private static string Loc(string key, string en, string ru)
    {
        string val = WindosLoc.Get(key);
        if (!string.Equals(val, key, StringComparison.Ordinal)) return val;
        return string.Equals(WindosLoc.CurrentLanguage, "ru", StringComparison.OrdinalIgnoreCase) ? ru : en;
    }

    public event Action? ResumeRequested;
    public event Action? StopRequested;
    public event Action<int>? SaveSlotRequested;
    public event Action<int>? LoadSlotRequested;
    public event Action? RewindRequested;
    public event Action? ResetRequested;

    public EmulationPauseOverlay()
    {
        Background = new SolidColorBrush(Color.FromArgb(215, 8, 10, 18));
        HorizontalAlignment = HorizontalAlignment.Stretch;
        VerticalAlignment = VerticalAlignment.Stretch;
        Padding = new Thickness(24, 16);

        var card = new AuroraGlassCard
        {
            MaxWidth = 760,
            HorizontalAlignment = HorizontalAlignment.Stretch,
            VerticalAlignment = VerticalAlignment.Center,
            Padding = new Thickness(20, 16),
            SpotlightEnabled = true
        };

        var root = new Grid { RowDefinitions = new RowDefinitions("Auto,Auto,*,Auto") };

        // STORM DS-Style Top Game Banner with PAUSED Badge + Live Telemetry
        var header = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 12, Margin = new Thickness(0, 0, 0, 10) };
        var titleStack = new StackPanel { Spacing = 4 };
        var titleRow = new WrapPanel { Orientation = Orientation.Horizontal, VerticalAlignment = VerticalAlignment.Center };
        _bannerGameTitle = new TextBlock { Text = "STORM WINDOS", FontSize = 16, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center, Margin = new Thickness(0, 0, 8, 2), TextWrapping = TextWrapping.Wrap };
        _pausedBadgeLabel = new TextBlock { Text = WindosLoc.T("PauseBadge"), FontSize = 10, FontWeight = FontWeight.Black, Foreground = Brushes.White };
        var pausedBadge = new Border
        {
            CornerRadius = new CornerRadius(6),
            Background = new SolidColorBrush(Color.Parse("#EF4444")),
            Padding = new Thickness(8, 2),
            VerticalAlignment = VerticalAlignment.Center,
            Child = _pausedBadgeLabel
        };
        titleRow.Children.Add(_bannerGameTitle);
        titleRow.Children.Add(pausedBadge);
        titleStack.Children.Add(titleRow);
        _bannerTelemetry = new TextBlock { Text = WindosLoc.T("PauseEscResume"), FontSize = 11.5, Foreground = StormThemeBrushes.SecondaryText, TextWrapping = TextWrapping.Wrap };
        titleStack.Children.Add(_bannerTelemetry);
        header.Children.Add(titleStack);

        var resumeBtn = new AuroraVolumetricButton { IsHero = true, Height = 36, MinWidth = 136, Padding = new Thickness(14, 0) };
        _resumeBtnLabel = new TextBlock { Text = WindosLoc.T("PauseBtnResume"), FontSize = 12.5, FontWeight = FontWeight.Bold, Foreground = Brushes.White, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        resumeBtn.Content = _resumeBtnLabel;
        resumeBtn.Click += (_, _) => ResumeRequested?.Invoke();
        StormTooltipHelper.SetTip(resumeBtn, WindosLoc.T("PauseBtnResume"));
        header.Children.Add(resumeBtn);
        Grid.SetColumn(resumeBtn, 1);
        root.Children.Add(header);

        // Tabs (WrapPanel: ZERO horizontal scrolling!)
        _tabBar = new WrapPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 0, 0, 10) };
        AddTab(0, WindosLoc.T("PauseTabSlots"));
        AddTab(1, WindosLoc.T("PauseTabSkins"));
        AddTab(2, WindosLoc.T("PauseTabVideo"));
        AddTab(3, WindosLoc.T("PauseTabAudio"));
        AddTab(4, WindosLoc.T("PauseTabLink"));
        AddTab(5, WindosLoc.T("PauseTabSensors"));
        AddTab(6, WindosLoc.T("PauseTabRam"));
        AddTab(7, Loc("PauseTabRa", "RetroAchievements", "Достижения RA"));
        root.Children.Add(_tabBar);
        Grid.SetRow(_tabBar, 1);

        var scroll = new ScrollViewer
        {
            Padding = new Thickness(0, 0, 10, 0),
            HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled,
            VerticalScrollBarVisibility = ScrollBarVisibility.Auto
        };
        _bodyPanel = new StackPanel { Spacing = 10 };
        scroll.Content = _bodyPanel;
        root.Children.Add(scroll);
        Grid.SetRow(scroll, 2);

        // Bottom bar (WrapPanel-safe)
        var bottom = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), Margin = new Thickness(0, 12, 0, 0), ColumnSpacing = 8 };
        var leftBottom = new WrapPanel { Orientation = Orientation.Horizontal, VerticalAlignment = VerticalAlignment.Center };
        var rwBtn = CreateActionPill(WindosLoc.T("PauseBtnRewind"), Color.Parse("#38BDF8"), () =>
        {
            if (StormWindosUiState.Instance.Emulator.IsHardcoreMode) return;
            RewindRequested?.Invoke();
        });
        _bottomRewindBtn = rwBtn;
        _bottomRewindLabel = (TextBlock)rwBtn.Child!;
        rwBtn.Margin = new Thickness(0, 0, 8, 4);
        var rstBtn = CreateActionPill(WindosLoc.T("PauseBtnReset"), Color.Parse("#F59E0B"), () => ResetRequested?.Invoke());
        _bottomResetLabel = (TextBlock)rstBtn.Child!;
        rstBtn.Margin = new Thickness(0, 0, 8, 4);
        leftBottom.Children.Add(rwBtn);
        leftBottom.Children.Add(rstBtn);
        bottom.Children.Add(leftBottom);

        var exitBtn = CreateActionPill(WindosLoc.T("PauseBtnExitLib"), Color.Parse("#EF4444"), () => StopRequested?.Invoke());
        _bottomExitLabel = (TextBlock)exitBtn.Child!;
        exitBtn.Margin = new Thickness(0, 0, 0, 4);
        bottom.Children.Add(exitBtn);
        Grid.SetColumn(exitBtn, 1);

        _bottomPills.Add(rwBtn);
        _bottomPills.Add(rstBtn);
        _bottomPills.Add(exitBtn);

        root.Children.Add(bottom);
        Grid.SetRow(bottom, 3);

        card.Content = root;
        Child = card;

        WindosLoc.LanguageChanged += _ => Dispatcher.UIThread.Post(RefreshLanguage);
        StormThemeBrushes.BindTheme(this, () =>
        {
            _bannerGameTitle.Foreground = StormThemeBrushes.PrimaryText;
            _bannerTelemetry.Foreground = StormThemeBrushes.SecondaryText;
            foreach (var p in _bottomPills)
            {
                if (p.Child is TextBlock tb) tb.Foreground = StormThemeBrushes.PrimaryText;
            }
            RefreshTab();
        });
        RefreshTab();
    }

    private void RefreshLanguage()
    {
        _pausedBadgeLabel.Text = WindosLoc.T("PauseBadge");
        _resumeBtnLabel.Text = WindosLoc.T("PauseBtnResume");
        if (_tabLabels.Count >= 8)
        {
            _tabLabels[0].Text = WindosLoc.T("PauseTabSlots");
            _tabLabels[1].Text = WindosLoc.T("PauseTabSkins");
            _tabLabels[2].Text = WindosLoc.T("PauseTabVideo");
            _tabLabels[3].Text = WindosLoc.T("PauseTabAudio");
            _tabLabels[4].Text = WindosLoc.T("PauseTabLink");
            _tabLabels[5].Text = WindosLoc.T("PauseTabSensors");
            _tabLabels[6].Text = WindosLoc.T("PauseTabRam");
            _tabLabels[7].Text = Loc("PauseTabRa", "RetroAchievements", "Достижения RA");
        }
        _bottomRewindLabel.Text = WindosLoc.T("PauseBtnRewind");
        _bottomResetLabel.Text = WindosLoc.T("PauseBtnReset");
        _bottomExitLabel.Text = WindosLoc.T("PauseBtnExitLib");
        UpdateBannerTelemetry();
        RefreshTab();
    }

    private void UpdateBannerTelemetry()
    {
        var link = StormWindosUiState.Instance.Emulator.GetLinkStatus();
        string linkTag = link.Mode == StormLinkMode.None ? "" : WindosLoc.Format("PauseLinkTagFmt", link.Mode, link.PlayerCount);
        string hcTag = StormWindosUiState.Instance.Emulator.IsHardcoreMode ? WindosLoc.T("PauseHardcoreTag") : "";
        _bannerTelemetry.Text = $"{DateTime.Now:HH:mm}  |  {WindosUiLoc.GetPlatformDisplayName(StormWindosUiState.Instance.Emulator.ActivePlatform)}  |  {WindosLoc.T("PauseEscResume")}{hcTag}{linkTag}";
    }

    public void RefreshOnOpen()
    {
        _pendingHardcoreConfirm = false;
        _fsr3BlockedNotice = false;
        var rom = StormWindosUiState.Instance.SelectedRom;
        _bannerGameTitle.Text = rom?.GetDisplayTitle() ?? "STORM WINDOS";
        UpdateBannerTelemetry();
        RefreshTab();
    }

    private void AddTab(int idx, string title)
    {
        var tabLabel = new TextBlock { Text = title, FontSize = 11, FontWeight = FontWeight.SemiBold, VerticalAlignment = VerticalAlignment.Center };
        _tabLabels.Add(tabLabel);
        var b = new Border
        {
            Height = 30,
            Margin = new Thickness(0, 0, 6, 6),
            Padding = new Thickness(10, 4),
            CornerRadius = new CornerRadius(8),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = tabLabel
        };
        b.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            _activeTab = idx;
            RefreshTab();
        };
        StormTooltipHelper.SetTip(b, title);
        _tabBar.Children.Add(b);
    }

    private void RefreshTab()
    {
        var accent = StormThemeBrushes.AccentPrimaryColor;
        for (int i = 0; i < _tabBar.Children.Count; i++)
        {
            if (_tabBar.Children[i] is Border b)
            {
                bool sel = i == _activeTab;
                b.Background = sel ? StormThemeBrushes.HoverSurface : StormThemeBrushes.RowSurface;
                b.BorderBrush = sel ? new SolidColorBrush(accent) : StormThemeBrushes.SubtleBorder;
                if (b.Child is TextBlock tb) tb.Foreground = sel ? StormThemeBrushes.PrimaryText : StormThemeBrushes.BodyText;
            }
        }

        bool hc = StormWindosUiState.Instance.Emulator.IsHardcoreMode;
        _bottomRewindBtn.IsEnabled = !hc;
        _bottomRewindBtn.Opacity = hc ? 0.42 : 1.0;
        StormTooltipHelper.SetTip(_bottomRewindBtn, hc ? WindosLoc.T("CoreRewindHardcoreBlocked") : WindosLoc.T("PauseBtnRewind"));

        _bodyPanel.Children.Clear();
        switch (_activeTab)
        {
            case 0: BuildSlotsTab(); break;
            case 1: BuildSkinOverlayTab(); break;
            case 2: BuildVideoTab(); break;
            case 3: BuildAudioMixerTab(); break;
            case 4: BuildLinkTab(); break;
            case 5: BuildSensorsCoreTab(); break;
            case 6: BuildRamFinderTab(); break;
            case 7: BuildRetroAchievementsTab(); break;
        }
    }

    private void BuildSlotsTab()
    {
        bool hc = StormWindosUiState.Instance.Emulator.IsHardcoreMode;
        if (hc)
        {
            _bodyPanel.Children.Add(new Border
            {
                Padding = new Thickness(10, 7),
                CornerRadius = new CornerRadius(8),
                Background = new SolidColorBrush(Color.FromArgb(40, 250, 204, 21)),
                BorderBrush = new SolidColorBrush(Color.Parse("#FACC15")),
                BorderThickness = new Thickness(1),
                Child = new TextBlock
                {
                    Text = WindosLoc.T("CoreLoadHardcoreBlocked"),
                    FontSize = 11.5,
                    FontWeight = FontWeight.SemiBold,
                    Foreground = StormThemeBrushes.PrimaryText,
                    TextWrapping = TextWrapping.Wrap
                }
            });
        }

        var emu = StormWindosUiState.Instance.Emulator;
        var s = StormWindosUiState.Instance.Settings;
        var quickControlsWrap = new WrapPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 0, 0, 6) };
        void AddQuickCtrl(string label, Color col, Action onClick)
        {
            var pill = CreateActionPill(label, col, onClick);
            pill.Margin = new Thickness(0, 0, 6, 6);
            quickControlsWrap.Children.Add(pill);
        }
        AddQuickCtrl(Loc("PauseCtrlAltDelBtn", "Ctrl+Alt+Del", "Ctrl+Alt+Del"), Color.Parse("#EF4444"), () =>
        {
            emu.SendSpecialKey(1);
            StormWindosUiState.Instance.NotifyStatus(Loc("StatusCtrlAltDel", "Sent Ctrl+Alt+Del", "Отправлено Ctrl+Alt+Del"));
        });
        AddQuickCtrl(Loc("PauseAltTabBtn", "Alt+Tab", "Alt+Tab"), Color.Parse("#6366F1"), () => emu.SendSpecialKey(2));
        AddQuickCtrl(Loc("PauseWinKeyBtn", "Win Key", "Клавиша Win"), Color.Parse("#3B82F6"), () => emu.SendSpecialKey(3));
        int diskCount = emu.GetDiskCount();
        string diskLabel = diskCount > 1
            ? $"{Loc("PauseSwapDiskBtn", "Swap Floppy / ISO", "Сменить диск / ISO")} ({diskCount})"
            : Loc("PauseSwapDiskBtn", "Swap Floppy / ISO", "Сменить диск / ISO");
        AddQuickCtrl(diskLabel, Color.Parse("#10B981"), () =>
        {
            emu.SwapDisk();
            StormWindosUiState.Instance.NotifyStatus(Loc("StatusDiskSwapped", "Swapped floppy / ISO disk", "Диск / ISO переключён"));
        });
        AddQuickCtrl(
            s.Depth3dMode == 3
                ? Loc("PauseVfx1StereoOn", "VFX1 VR: Stereo", "VFX1 VR: Стерео")
                : Loc("PauseVfx1StereoOff", "VFX1 VR: 2D", "VFX1 VR: 2D"),
            Color.Parse("#06B6D4"),
            () =>
            {
                s.Depth3dMode = s.Depth3dMode == 3 ? 0 : 3;
                emu.SetVrMode(s.Depth3dMode);
                StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
                StormWindosUiState.Instance.SaveSettings();
                RefreshTab();
            });
        _bodyPanel.Children.Add(quickControlsWrap);

        string romKey = emu.ActiveRomKey;
        var grid = new UniformGrid { Columns = 2 };

        for (int i = 0; i < 10; i++)
        {
            int slot = i;
            string stPath = StormWindosPaths.GetSaveStateFilePath(romKey, slot);
            string thumbPath = StormWindosPaths.GetSaveStateThumbnailPath(romKey, slot);
            bool exists = File.Exists(stPath);

            var card = new Border
            {
                Margin = new Thickness(4),
                Padding = new Thickness(8),
                CornerRadius = new CornerRadius(10),
                Background = StormThemeBrushes.RowSurface,
                BorderBrush = StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(1)
            };

            var row = new Grid { ColumnDefinitions = new ColumnDefinitions("76,*,Auto") };
            var thumb = new Border
            {
                Width = 68,
                Height = 46,
                CornerRadius = new CornerRadius(6),
                Background = new SolidColorBrush(Color.FromArgb(140, 0, 0, 0)),
                ClipToBounds = true,
                Child = new Image
                {
                    Stretch = Stretch.Uniform,
                    Source = BitmapHelper.LoadBitmapCached(thumbPath)
                }
            };
            row.Children.Add(thumb);

            var info = new StackPanel { VerticalAlignment = VerticalAlignment.Center, Margin = new Thickness(8, 0), Spacing = 2 };
            info.Children.Add(new TextBlock { Text = WindosLoc.Format("SlotNumberFmt", slot + 1), FontSize = 12, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText });
            info.Children.Add(new TextBlock
            {
                Text = exists ? $"{File.GetLastWriteTime(stPath):dd.MM.yyyy HH:mm}" : WindosLoc.T("SlotEmptyLabel"),
                FontSize = 10,
                Foreground = StormThemeBrushes.SecondaryText
            });
            row.Children.Add(info);
            Grid.SetColumn(info, 1);

            var btns = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 4, VerticalAlignment = VerticalAlignment.Center };
            btns.Children.Add(CreateMiniBtn(WindosLoc.T("PauseSaveBtn"), Color.Parse("#10B981"), () =>
            {
                SaveSlotRequested?.Invoke(slot);
                RefreshTab();
            }));
            var loadBtn = CreateMiniBtn(WindosLoc.T("PauseLoadBtn"), Color.Parse("#38BDF8"), () =>
            {
                if (!hc)
                {
                    LoadSlotRequested?.Invoke(slot);
                    ResumeRequested?.Invoke();
                }
            });
            if (hc)
            {
                loadBtn.IsEnabled = false;
                loadBtn.Opacity = 0.42;
                StormTooltipHelper.SetTip(loadBtn, WindosLoc.T("CoreLoadHardcoreBlocked"));
            }
            btns.Children.Add(loadBtn);
            row.Children.Add(btns);
            Grid.SetColumn(btns, 2);

            card.Child = row;
            grid.Children.Add(card);
        }
        _bodyPanel.Children.Add(grid);
    }

    private void BuildSkinOverlayTab()
    {
        var s = StormWindosUiState.Instance.Settings;
        var plat = StormWindosUiState.Instance.Emulator.ActivePlatform;
        var prof = s.GetOverlayProfileForPlatform(plat);

        _bodyPanel.Children.Add(new TextBlock { Text = WindosLoc.Format("PauseActivePlatFmt", plat), FontSize = 12, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.Accent });

        var chassisCheck = new AuroraNeonCheckBox { Label = WindosUiLoc.T("SetEnable3dChassis"), IsChecked = s.Enable3dChassis };
        chassisCheck.IsCheckedChanged += (_, v) =>
        {
            s.Enable3dChassis = v;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        };
        _bodyPanel.Children.Add(chassisCheck);

        var skinValues = Enum.GetValues<WindosHardwareSkin>();
        string[] skinNames = skinValues.Select(sk => sk == WindosHardwareSkin.None ? WindosLoc.T("SkinNoneLabel") : WindosConsoleSkinRenderer.GetPalette(sk).DisplayName).ToArray();
        int curSkinIdx = Math.Max(0, Array.IndexOf(skinValues, s.GetSkinForPlatform(plat)));
        _bodyPanel.Children.Add(CreateCombo(Loc("PauseHardwareSkinLabel", "3D Hardware Skin:", "3D корпус устройства:"), skinNames, curSkinIdx, idx =>
        {
            var chosen = skinValues[Math.Clamp(idx, 0, skinValues.Length - 1)];
            s.SetSkinForPlatform(plat, chosen);
            s.Enable3dChassis = chosen != WindosHardwareSkin.None;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        }));

        var bezelValues = Enum.GetValues<OverlayBezelStyle>();
        string[] bezelNames = bezelValues.Select(WindosSkinAndOverlayViews.GetLocalizedBezelName).ToArray();
        int curBezelIdx = Math.Max(0, Array.IndexOf(bezelValues, prof.OverlayLayout));
        _bodyPanel.Children.Add(CreateCombo(WindosLoc.T("StudioOverlayLayoutLabel"), bezelNames, curBezelIdx, idx =>
        {
            prof.OverlayLayout = bezelValues[Math.Clamp(idx, 0, bezelValues.Length - 1)];
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        }));

        var btnValues = Enum.GetValues<OverlayButtonStyle>();
        string[] btnNames = btnValues.Select(WindosSkinAndOverlayViews.GetLocalizedButtonStyleName).ToArray();
        int curBtnIdx = Math.Max(0, Array.IndexOf(btnValues, prof.ButtonStyle));
        _bodyPanel.Children.Add(CreateCombo(WindosLoc.T("StudioBtnStyleLabel"), btnNames, curBtnIdx, idx =>
        {
            prof.ButtonStyle = btnValues[Math.Clamp(idx, 0, btnValues.Length - 1)];
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        }));

        var deckCheck = new AuroraNeonCheckBox { Label = WindosLoc.T("StudioShowButtonsChk"), IsChecked = prof.ShowControlsDeck };
        deckCheck.IsCheckedChanged += (_, v) =>
        {
            prof.ShowControlsDeck = v;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        };
        _bodyPanel.Children.Add(deckCheck);

        var lrCheck = new AuroraNeonCheckBox { Label = WindosLoc.T("StudioShowShouldersChk"), IsChecked = prof.ShowLR };
        lrCheck.IsCheckedChanged += (_, v) =>
        {
            prof.ShowLR = v;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        };
        _bodyPanel.Children.Add(lrCheck);

        var qkCheck = new AuroraNeonCheckBox { Label = Loc("StudioShowQuickKeyboardChk", "Show on-screen quick PC keyboard strip", "Показывать экранную панель быстрых клавиш ПК"), IsChecked = prof.ShowQuickKeyboard };
        qkCheck.IsCheckedChanged += (_, v) =>
        {
            prof.ShowQuickKeyboard = v;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        };
        _bodyPanel.Children.Add(qkCheck);

        var dimCheck = new AuroraNeonCheckBox { Label = WindosLoc.T("SetSkinDimLabel"), IsChecked = s.SkinNightDimming };
        dimCheck.IsCheckedChanged += (_, v) =>
        {
            s.SkinNightDimming = v;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        };
        _bodyPanel.Children.Add(dimCheck);

        _bodyPanel.Children.Add(new Border { Height = 1, Background = StormThemeBrushes.SubtleBorder, Margin = new Thickness(0, 6) });
        _bodyPanel.Children.Add(new WindosBezelGalleryPanel(plat));
    }

    private void BuildVideoTab()
    {
        var s = StormWindosUiState.Instance.Settings;
        _bodyPanel.Children.Add(CreateCombo(WindosLoc.T("SetVidInternalScale"), [WindosLoc.T("SetScale1xShort"), "2x HD", "3x Full HD", "4x Ultra HD"], Math.Clamp(s.ResolutionScale - 1, 0, 3), idx =>
        {
            s.ResolutionScale = idx + 1;
            if (s.ResolutionScale > 1 && s.UpscaleMode == StormUpscaleMode.None) s.UpscaleMode = StormUpscaleMode.Xbrz;
            StormWindosUiState.Instance.SaveSettings();
        }));
        _bodyPanel.Children.Add(CreateCombo(WindosLoc.T("UpscalingAlgorithmLabel"),
        [
            WindosLoc.T("SetUpscalerNearestDesc"),
            WindosLoc.T("SetUpscalerXbrzDesc"),
            WindosLoc.T("SetUpscalerScale2xDesc"),
            WindosLoc.T("SetUpscalerMmpxDesc"),
            WindosLoc.T("SetUpscalerLcdDesc"),
            WindosLoc.T("SetUpscalerCrtDesc")
        ], (int)s.UpscaleMode, idx =>
        {
            s.UpscaleMode = (StormUpscaleMode)idx;
            if (s.UpscaleMode == StormUpscaleMode.None) s.ResolutionScale = 1;
            else if (s.ResolutionScale < 2) s.ResolutionScale = 2;
            StormWindosUiState.Instance.SaveSettings();
        }));
        bool hc = StormWindosUiState.Instance.Emulator.IsHardcoreMode;
        var ocSlider = CreateSlider(hc ? WindosLoc.T("SetCpuOverclockHardcore") : WindosLoc.T("SetCpuOverclockLabel"), 50, 400, hc ? 100 : s.CpuOverclockPct, "%", v =>
        {
            if (hc) return;
            s.CpuOverclockPct = Math.Clamp((int)v, 50, 400);
            StormWindosUiState.Instance.SaveSettings();
        }, v => Math.Clamp(Math.Round(v / 25.0) * 25.0, 50, 400));
        if (hc)
        {
            ocSlider.IsEnabled = false;
            ocSlider.Opacity = 0.45;
            StormTooltipHelper.SetTip(ocSlider, WindosLoc.T("CoreHardcoreActivated"));
        }
        _bodyPanel.Children.Add(ocSlider);
        _bodyPanel.Children.Add(CreateCombo(WindosLoc.T("SetFrameSkipLabel"),
        [
            WindosLoc.T("SetFrameSkip0"),
            WindosLoc.T("SetFrameSkip1"),
            WindosLoc.T("SetFrameSkip2"),
            WindosLoc.T("SetFrameSkip3"),
            WindosLoc.T("SetFrameSkip4")
        ], Math.Clamp(s.FrameSkip, 0, 4), idx =>
        {
            s.FrameSkip = idx;
            StormWindosUiState.Instance.SaveSettings();
        }));
        _bodyPanel.Children.Add(CreateCombo(WindosLoc.T("SetColorModesLabel"),
        [
            WindosLoc.T("SetColorOff"),
            WindosLoc.T("SetColorCurves"),
            WindosLoc.T("SetColorModBal"),
            WindosLoc.T("SetColorModBoost"),
            WindosLoc.T("SetColorReduce"),
            WindosLoc.T("SetColorLow"),
            WindosLoc.T("SetColorModAcc")
        ], Math.Clamp((int)s.ColorCorrectionMode, 0, 6), idx =>
        {
            s.ColorCorrectionMode = (StormColorCorrectionMode)idx;
            StormWindosUiState.Instance.SaveSettings();
        }));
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
        var activePlat = StormWindosUiState.Instance.Emulator.ActivePlatform;
        var activeProf = s.GetOverlayProfileForPlatform(activePlat);
        string activeShaderPath = activeProf.RetroArchShaderPath ?? string.Empty;
        bool hasCustomShader = !string.IsNullOrWhiteSpace(activeShaderPath);
        bool isFsrFilter = s.VideoFilter is StormVideoFilter.Fsr1 or StormVideoFilter.Fsr3;
        bool canTuneFsr = isFsrFilter && !hasCustomShader;

        _bodyPanel.Children.Add(BuildVideoInterlockNote(s, activeProf, isLiteProfile, activeShaderPath, canTuneFsr, out var interlockSummaryText));

        string fsr3OptionLabel = isLiteProfile
            ? $"{WindosLoc.T("FilterFsr3")} [{WindosLoc.T("FsrInterlockLockedTag")}]"
            : WindosLoc.T("FilterFsr3");

        _bodyPanel.Children.Add(CreateCombo(WindosLoc.T("SetVideoFilterLabel"),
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
        ], (int)s.VideoFilter, idx =>
        {
            var filter = (StormVideoFilter)idx;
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
            StormWindosUiState.Instance.SaveSettings();
            Dispatcher.UIThread.Post(RefreshTab);
        }));
        if (isLiteProfile)
        {
            _bodyPanel.Children.Add(new TextBlock
            {
                Text = _fsr3BlockedNotice ? WindosLoc.T("FsrInterlockFsr3RejectedMsg") : WindosLoc.T("FsrInterlockFsr3LockHint"),
                FontSize = 10.5,
                FontWeight = _fsr3BlockedNotice ? FontWeight.SemiBold : FontWeight.Normal,
                Foreground = new SolidColorBrush(StormThemeBrushes.IsDark ? Color.Parse("#FBBF24") : Color.Parse("#B45309")),
                TextWrapping = TextWrapping.Wrap,
                Margin = new Thickness(4, -2, 0, 2)
            });
        }
        var fsrQualityRow = CreateCombo(WindosLoc.T("FsrQualityLabel"),
        [
            WindosLoc.T("FsrQuality0"),
            WindosLoc.T("FsrQuality1"),
            WindosLoc.T("FsrQuality2"),
            WindosLoc.T("FsrQuality3")
        ], Math.Clamp(s.FsrQualityMode, 0, 3), idx =>
        {
            s.FsrQualityMode = idx;
            StormWindosUiState.Instance.SaveSettings();
            if (canTuneFsr && interlockSummaryText != null)
            {
                interlockSummaryText.Text = FormatActiveFsrSummary(s);
            }
        });
        fsrQualityRow.IsEnabled = canTuneFsr;
        fsrQualityRow.Opacity = canTuneFsr ? 1.0 : 0.48;
        _bodyPanel.Children.Add(fsrQualityRow);

        var fsrSharpnessRow = CreateSlider(WindosLoc.T("FsrSharpnessLabel"), 0, 100, s.FsrSharpness, "%", v =>
        {
            s.FsrSharpness = Math.Clamp((int)Math.Round(v), 0, 100);
            StormWindosUiState.Instance.SaveSettings();
            if (canTuneFsr && interlockSummaryText != null)
            {
                interlockSummaryText.Text = FormatActiveFsrSummary(s);
            }
        });
        fsrSharpnessRow.IsEnabled = canTuneFsr;
        fsrSharpnessRow.Opacity = canTuneFsr ? 1.0 : 0.48;
        _bodyPanel.Children.Add(fsrSharpnessRow);

        if (!canTuneFsr)
        {
            _bodyPanel.Children.Add(new TextBlock
            {
                Text = hasCustomShader ? WindosLoc.T("FsrInterlockControlsShaderDisabled") : WindosLoc.T("FsrInterlockRequiresFsrHint"),
                FontSize = 10.5,
                Foreground = hasCustomShader
                    ? new SolidColorBrush(StormThemeBrushes.IsDark ? Color.Parse("#FBBF24") : Color.Parse("#B45309"))
                    : StormThemeBrushes.SecondaryText,
                TextWrapping = TextWrapping.Wrap,
                Margin = new Thickness(4, -2, 0, 2)
            });
        }

        var fgCheck = new AuroraNeonCheckBox { Label = WindosLoc.T("FrameGenToggle"), IsChecked = !isLiteProfile && s.FrameGeneration };
        fgCheck.IsEnabled = !isLiteProfile;
        fgCheck.Opacity = isLiteProfile ? 0.5 : 1.0;
        fgCheck.IsCheckedChanged += (_, v) =>
        {
            if (s.OptimizationProfile == StormOptimizationProfile.Lite)
            {
                s.FrameGeneration = false;
                return;
            }
            s.FrameGeneration = v;
            StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
            StormWindosUiState.Instance.SaveSettings();
            Dispatcher.UIThread.Post(RefreshTab);
        };
        _bodyPanel.Children.Add(fgCheck);
        if (isLiteProfile)
        {
            _bodyPanel.Children.Add(new TextBlock
            {
                Text = WindosLoc.T("FsrInterlockFrameGenLockReason"),
                FontSize = 10.5,
                FontWeight = FontWeight.SemiBold,
                Foreground = new SolidColorBrush(StormThemeBrushes.IsDark ? Color.Parse("#FBBF24") : Color.Parse("#B45309")),
                TextWrapping = TextWrapping.Wrap,
                Margin = new Thickness(24, -4, 0, 2)
            });
        }
        _bodyPanel.Children.Add(new TextBlock
        {
            Text = WindosLoc.T("FrameGenNote"),
            FontSize = 10.5,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap,
            Margin = new Thickness(24, -4, 0, 4)
        });
        _bodyPanel.Children.Add(new TextBlock
        {
            Text = WindosLoc.T("Depth3dSection"),
            FontSize = 11.5,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.Accent,
            Margin = new Thickness(0, 6, 0, 2)
        });
        _bodyPanel.Children.Add(CreateCombo(
            WindosLoc.T("Depth3dModeLabel"),
            [
                WindosLoc.T("Depth3dMode0"),
                WindosLoc.T("Depth3dMode1"),
                WindosLoc.T("Depth3dMode2"),
                WindosLoc.T("Depth3dMode3")
            ],
            Math.Clamp(s.Depth3dMode, 0, 3),
            idx =>
            {
                s.Depth3dMode = Math.Clamp(idx, 0, 3);
                StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
                StormWindosUiState.Instance.SaveSettings();
                Dispatcher.UIThread.Post(RefreshTab);
            }));
        var pauseDepthValues = new[] { 25, 50, 75, 100 };
        int pauseDepthIdx = Array.IndexOf(pauseDepthValues, s.Depth3dStrength);
        if (pauseDepthIdx < 0) pauseDepthIdx = 1;
        var pauseDepthStrengthRow = CreateCombo(
            WindosLoc.T("Depth3dStrengthLabel"),
            ["25%", "50%", "75%", "100%"],
            pauseDepthIdx,
            idx =>
            {
                s.Depth3dStrength = pauseDepthValues[Math.Clamp(idx, 0, 3)];
                StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
                StormWindosUiState.Instance.SaveSettings();
            });
        pauseDepthStrengthRow.IsEnabled = s.Depth3dMode != 0;
        pauseDepthStrengthRow.Opacity = s.Depth3dMode != 0 ? 1.0 : 0.48;
        _bodyPanel.Children.Add(pauseDepthStrengthRow);
        _bodyPanel.Children.Add(CreateCombo(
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
                StormWindosUiState.Instance.SaveSettings();
            }));
        _bodyPanel.Children.Add(CreateSlider(WindosLoc.T("SetGhostingCheck"), 0, 100, s.LcdGhosting, "%", v =>
        {
            s.LcdGhosting = (int)v;
            StormWindosUiState.Instance.SaveSettings();
        }));
        _bodyPanel.Children.Add(CreateSlider(WindosLoc.T("SetFastForwardLabel"), 1, 8, s.FastForwardMultiplier, "x", v =>
        {
            s.FastForwardMultiplier = (float)v;
            StormWindosUiState.Instance.SaveSettings();
        }));

        _bodyPanel.Children.Add(new Border { Height = 1, Background = StormThemeBrushes.SubtleBorder, Margin = new Thickness(0, 8, 0, 4) });
        _bodyPanel.Children.Add(new WindosRetroArchShaderPanel(activePlat, () => Dispatcher.UIThread.Post(RefreshTab)));
    }

    private static string FormatActiveFsrSummary(GbcaAppSettings s)
    {
        string baseText = s.VideoFilter == StormVideoFilter.Fsr3
            ? WindosLoc.T("FsrInterlockActiveFsr3")
            : WindosLoc.T("FsrInterlockActiveFsr1");
        string qualityLabel = WindosLoc.T($"FsrQuality{Math.Clamp(s.FsrQualityMode, 0, 3)}");
        string summary = $"{baseText} | {qualityLabel} | {s.FsrSharpness}%";
        return s.FrameGeneration
            ? $"{summary} + {WindosLoc.T("FsrInterlockFrameGenActive")}"
            : summary;
    }

    private Border BuildVideoInterlockNote(GbcaAppSettings s, SystemOverlayProfile activeProf, bool isLiteProfile, string activeShaderPath, bool canTuneFsr, out TextBlock? summaryText)
    {
        summaryText = null;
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
            bgColor = Color.FromArgb(40, 245, 158, 11);
            textBrush = new SolidColorBrush(StormThemeBrushes.IsDark ? Color.Parse("#FBBF24") : Color.Parse("#B45309"));
            message = WindosLoc.T("FsrInterlockLiteBanner");
            actionLabel = WindosLoc.T("FsrInterlockSwitchBalancedBtn");
            actionCallback = () =>
            {
                s.OptimizationProfile = StormOptimizationProfile.Balanced;
                s.RewindEnabled = true;
                _fsr3BlockedNotice = false;
                StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
                StormWindosUiState.Instance.SaveSettings();
                Dispatcher.UIThread.Post(RefreshTab);
            };
        }
        else if (hasCustomShader)
        {
            borderColor = Color.Parse("#F59E0B");
            bgColor = Color.FromArgb(40, 245, 158, 11);
            textBrush = new SolidColorBrush(StormThemeBrushes.IsDark ? Color.Parse("#FBBF24") : Color.Parse("#B45309"));
            message = string.Format(WindosLoc.T("FsrInterlockShaderBanner"), Path.GetFileName(activeShaderPath));
            actionLabel = WindosLoc.T("FsrInterlockResetShaderBtn");
            actionCallback = () =>
            {
                activeProf.RetroArchShaderPath = string.Empty;
                StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
                StormWindosUiState.Instance.SaveSettings();
                Dispatcher.UIThread.Post(RefreshTab);
            };
        }
        else if (canTuneFsr)
        {
            borderColor = Color.Parse("#10B981");
            bgColor = Color.FromArgb(38, 16, 185, 129);
            textBrush = new SolidColorBrush(StormThemeBrushes.IsDark ? Color.Parse("#34D399") : Color.Parse("#047857"));
            message = FormatActiveFsrSummary(s);
        }
        else
        {
            return new Border
            {
                Padding = new Thickness(10, 6),
                CornerRadius = new CornerRadius(8),
                Background = StormThemeBrushes.RowSurface,
                BorderBrush = StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(1),
                Child = new TextBlock
                {
                    Text = WindosLoc.T("FsrInterlockSelectFsrHint"),
                    FontSize = 10.5,
                    Foreground = StormThemeBrushes.SecondaryText,
                    TextWrapping = TextWrapping.Wrap
                }
            };
        }

        var rowPanel = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 10 };
        summaryText = new TextBlock
        {
            Text = message,
            FontSize = 11,
            FontWeight = FontWeight.SemiBold,
            Foreground = textBrush,
            TextWrapping = TextWrapping.Wrap,
            VerticalAlignment = VerticalAlignment.Center
        };
        rowPanel.Children.Add(summaryText);
        if (!string.IsNullOrEmpty(actionLabel) && actionCallback != null)
        {
            var btn = CreateMiniBtn(actionLabel, borderColor, actionCallback);
            rowPanel.Children.Add(btn);
            Grid.SetColumn(btn, 1);
        }

        return new Border
        {
            Padding = new Thickness(10, 6),
            CornerRadius = new CornerRadius(8),
            Background = new SolidColorBrush(bgColor),
            BorderBrush = new SolidColorBrush(borderColor),
            BorderThickness = new Thickness(1),
            Child = rowPanel
        };
    }

    private void BuildAudioMixerTab()
    {
        var s = StormWindosUiState.Instance.Settings;
        _bodyPanel.Children.Add(CreateSlider(WindosLoc.T("AudMasterVolLabel"), 0.0, 2.0, s.MasterVolume, "x", v =>
        {
            s.MasterVolume = (float)v;
            StormWindosUiState.Instance.SaveSettings();
        }));
        string[] chNames =
        [
            Loc("AudPcCh1", "Channel 1: PC Speaker / PSG", "Канал 1: PC Speaker / PSG"),
            Loc("AudPcCh2", "Channel 2: OPL2 / OPL3 AdLib FM", "Канал 2: OPL2 / OPL3 AdLib FM"),
            Loc("AudPcCh3", "Channel 3: Sound Blaster 16 DAC", "Канал 3: Sound Blaster 16 DAC"),
            Loc("AudPcCh4", "Channel 4: Gravis Ultrasound / MIDI", "Канал 4: Gravis Ultrasound / MIDI"),
            Loc("AudPcCh5", "Channel 5: MSX-MUSIC / SCC+", "Канал 5: MSX-MUSIC / SCC+"),
            Loc("AudPcCh6", "Channel 6: CD-DA / Redbook Audio", "Канал 6: CD-DA / Redbook Аудио")
        ];
        for (int i = 0; i < 6; i++)
        {
            int ch = i;
            _bodyPanel.Children.Add(CreateSlider(chNames[ch], 0.0, 1.5, s.ChannelVolumes[ch], "x", v =>
            {
                s.ChannelVolumes[ch] = (float)v;
                StormWindosUiState.Instance.SaveSettings();
            }));
        }
    }

    private void BuildLinkTab()
    {
        var s = StormWindosUiState.Instance.Settings;
        var emu = StormWindosUiState.Instance.Emulator;
        var st = emu.GetLinkStatus();
        _bodyPanel.Children.Add(new TextBlock
        {
            Text = st.Mode == StormLinkMode.None
                ? WindosLoc.Format("PauseLinkStatusFmt", WindosLoc.T("MpDisconnected"))
                : WindosLoc.Format("PauseLinkActiveFmt", st.Mode, st.PlayerCount, st.Port, st.StatusText),
            FontSize = 12,
            FontWeight = FontWeight.Bold,
            Foreground = st.Connected ? new SolidColorBrush(Color.Parse("#34D399")) : StormThemeBrushes.Accent
        });

        var quickWrap = new WrapPanel { Orientation = Orientation.Horizontal };
        void AddQuick(string label, Color col, Action act)
        {
            var p = CreateActionPill(label, col, act);
            p.Margin = new Thickness(0, 0, 8, 8);
            quickWrap.Children.Add(p);
        }
        void AddQuickAsync(string label, Color col, Func<Task> act)
        {
            var p = CreateActionPill(label, col, async () =>
            {
                await act();
                Avalonia.Threading.Dispatcher.UIThread.Post(RefreshTab);
            });
            p.Margin = new Thickness(0, 0, 8, 8);
            quickWrap.Children.Add(p);
        }
        AddQuickAsync(WindosLoc.T("MpQuickHostLan"), Color.Parse("#10B981"), () => emu.StartLinkAsync(StormLinkMode.LanHost, "", s.MultiplayerPort, 0, s.MultiplayerRoomName));
        AddQuickAsync(WindosLoc.Format("MpQuickJoinLanFmt", s.MultiplayerLastHostIp), Color.Parse("#38BDF8"), () => emu.StartLinkAsync(StormLinkMode.LanClient, s.MultiplayerLastHostIp, s.MultiplayerPort, 0, s.MultiplayerRoomName));
        AddQuickAsync(WindosLoc.T("MpQuickWireless"), Color.Parse("#8B5CF6"), () => emu.StartLinkAsync(StormLinkMode.WirelessHost, "", s.MultiplayerPort, 0, s.MultiplayerRoomName));
        AddQuickAsync(Loc("MpQuickSerial", "Serial / Modem Link", "COM / Модем связь"), Color.Parse("#F59E0B"), () => emu.StartLinkAsync(StormLinkMode.IrHost, "", s.MultiplayerPort, 0, s.MultiplayerRoomName));
        AddQuickAsync(WindosLoc.T("MpQuickLoopback"), Color.Parse("#22C55E"), () => emu.StartLinkAsync(StormLinkMode.LocalLoopback, "", 0, 0, "Loopback"));
        if (st.Mode != StormLinkMode.None)
        {
            AddQuick(WindosLoc.T("MpBtnDisconnect"), Color.Parse("#EF4444"), () => { emu.StopLink(); RefreshTab(); });
        }
        _bodyPanel.Children.Add(quickWrap);
    }

    private void BuildSensorsCoreTab()
    {
        var s = StormWindosUiState.Instance.Settings;
        var emu = StormWindosUiState.Instance.Emulator;

        var headTrackChk = new AuroraNeonCheckBox
        {
            Label = Loc("StudioVrHeadTrackingChk", "Enable Forte VFX1 VR head-tracking tilt", "Включить отслеживание головы Forte VFX1 VR"),
            IsChecked = s.VrHeadTrackingEnabled
        };
        headTrackChk.IsCheckedChanged += (_, v) =>
        {
            s.VrHeadTrackingEnabled = v;
            StormWindosUiState.Instance.SaveSettings();
        };
        _bodyPanel.Children.Add(headTrackChk);

        _bodyPanel.Children.Add(CreateSlider(WindosLoc.T("SetTiltXLabel"), -1.0, 1.0, 0.0, "G", v => emu.SetTilt((float)v, 0f)));
        _bodyPanel.Children.Add(CreateSlider(WindosLoc.T("SetGyroZLabel"), -1.0, 1.0, 0.0, "rad", v => emu.SetGyro((float)v)));

        string[] compProfileKeys = ["auto", "compatibility", "balanced", "performance", "ultra"];
        int curCompilerIdx = Array.IndexOf(compProfileKeys, s.GetEffectiveCompilerProfile());
        if (curCompilerIdx < 0) curCompilerIdx = 0;
        _bodyPanel.Children.Add(CreateCombo(
            Loc("PauseCompilerModeLabel", "STORM COMPILER Mode:", "Режим STORM COMPILER:"),
            [
                WindosUiLoc.T("CompilerProfileAuto"),
                WindosUiLoc.T("CompilerProfileCompatibility"),
                WindosUiLoc.T("CompilerProfileBalanced"),
                WindosUiLoc.T("CompilerProfilePerformance"),
                WindosUiLoc.T("CompilerProfileUltra")
            ],
            curCompilerIdx,
            idx =>
            {
                s.SetCompilerProfile(compProfileKeys[Math.Clamp(idx, 0, compProfileKeys.Length - 1)]);
                StormWindosUiState.Instance.Emulator.ApplySettings(s);
                StormWindosUiState.Instance.SaveSettings();
                RefreshTab();
            }));
        string pauseCompDescKey = curCompilerIdx switch
        {
            1 => "CompilerProfileCompatibilityDesc",
            2 => "CompilerProfileBalancedDesc",
            3 => "CompilerProfilePerformanceDesc",
            4 => "CompilerProfileUltraDesc",
            _ => "CompilerProfileAutoDesc",
        };
        _bodyPanel.Children.Add(new TextBlock
        {
            Text = WindosUiLoc.T(pauseCompDescKey),
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap,
            Margin = new Thickness(2, 0, 0, 4)
        });

        var sysRow = new WrapPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 4, 0, 2) };
        void AddSysPill(string lbl, Color col, Action act)
        {
            var p = CreateActionPill(lbl, col, act);
            p.Margin = new Thickness(0, 0, 8, 6);
            sysRow.Children.Add(p);
        }
        AddSysPill("Ctrl+Alt+Del", Color.Parse("#EF4444"), () => emu.SendSpecialKey(1));
        AddSysPill("Alt+Tab", Color.Parse("#6366F1"), () => emu.SendSpecialKey(2));
        AddSysPill(Loc("PauseWinKeyBtn", "Win Key", "Клавиша Win"), Color.Parse("#3B82F6"), () => emu.SendSpecialKey(3));
        AddSysPill(Loc("PauseSwapDiskBtn", "Swap Floppy / ISO", "Сменить диск / ISO"), Color.Parse("#10B981"), () =>
        {
            emu.SwapDisk();
            StormWindosUiState.Instance.NotifyStatus(Loc("StatusDiskSwapped", "Swapped floppy / ISO disk", "Диск / ISO переключён"));
        });
        _bodyPanel.Children.Add(sysRow);

        bool hc = StormWindosUiState.Instance.Emulator.IsHardcoreMode;
        var row = new WrapPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 6, 0, 0) };
        var patchPill = CreateActionPill(WindosLoc.T("PauseApplyPatchBtn"), Color.Parse("#8B5CF6"), async () =>
        {
            if (hc) return;
            var top = TopLevel.GetTopLevel(this);
            if (top?.StorageProvider == null) return;
            var files = await top.StorageProvider.OpenFilePickerAsync(new FilePickerOpenOptions
            {
                Title = WindosLoc.T("PausePickPatchTitle"),
                AllowMultiple = false,
                FileTypeFilter = [new FilePickerFileType(WindosLoc.T("PausePatchesTitle")) { Patterns = ["*.ips", "*.ups", "*.bps"] }]
            });
            string? path = files.Count > 0 ? files[0].TryGetLocalPath() : null;
            if (!string.IsNullOrWhiteSpace(path)) emu.ApplyPatchFile(path);
        });
        patchPill.Margin = new Thickness(0, 0, 8, 6);
        if (hc)
        {
            patchPill.IsEnabled = false;
            patchPill.Opacity = 0.42;
            StormTooltipHelper.SetTip(patchPill, WindosLoc.T("CorePatchHardcoreBlocked"));
        }
        row.Children.Add(patchPill);

        var cheatPill = CreateActionPill(WindosLoc.T("PauseCheatMgrBtn"), Color.Parse("#10B981"), () =>
        {
            if (hc) return;
            var rom = StormWindosUiState.Instance.SelectedRom;
            if (rom != null) StormWindosUiState.Instance.RequestRomModal(rom, 1);
        });
        cheatPill.Margin = new Thickness(0, 0, 8, 6);
        if (hc)
        {
            cheatPill.IsEnabled = false;
            cheatPill.Opacity = 0.42;
            StormTooltipHelper.SetTip(cheatPill, WindosLoc.T("CheatsHardcoreLocked"));
        }
        row.Children.Add(cheatPill);
        _bodyPanel.Children.Add(row);
    }

    private StormMemoryRegion _ramRegion = StormMemoryRegion.SystemRam;
    private int _ramValSize = 1;
    private string _ramSearchInput = "0";
    private string _ramWriteInput = "99";
    private Func<string> _ramStatusProvider = () => WindosLoc.T("RamTapNewSearch");
    private List<(uint Offset, uint Value)> _ramHits = [];

    private void BuildRamFinderTab()
    {
        var emu = StormWindosUiState.Instance.Emulator;
        if (emu.IsHardcoreMode)
        {
            _bodyPanel.Children.Add(new Border
            {
                Padding = new Thickness(12, 10),
                CornerRadius = new CornerRadius(10),
                Background = new SolidColorBrush(Color.FromArgb(40, 250, 204, 21)),
                BorderBrush = new SolidColorBrush(Color.Parse("#FACC15")),
                BorderThickness = new Thickness(1),
                Child = new TextBlock
                {
                    Text = WindosLoc.T("CoreRamHardcoreBlocked"),
                    FontSize = 12,
                    FontWeight = FontWeight.SemiBold,
                    Foreground = StormThemeBrushes.PrimaryText,
                    TextWrapping = TextWrapping.Wrap
                }
            });
            return;
        }
        bool isX86Pc = emu.ActivePlatform is not (WindosPlatform.Msx or WindosPlatform.Msx2
            or WindosPlatform.Msx2Plus or WindosPlatform.MsxTurboR
            or WindosPlatform.SpectraVideoSv318);
        StormMemoryRegion[] regions =
        [
            StormMemoryRegion.SystemRam,
            StormMemoryRegion.VideoRam,
            StormMemoryRegion.SystemBus
        ];
        string unitKb = WindosLoc.T("UnitKb");
        string[] regionNames = isX86Pc
            ? [$"Conventional / Extended RAM ({unitKb})", "VGA / SVGA VRAM", "PC86 System Bus"]
            : [$"MSX Main RAM (64 {unitKb})", "V9938 / TMS9918 VRAM", "Slot / Mapper Bus"];
        int regIdx = Array.IndexOf(regions, _ramRegion);
        if (regIdx < 0) { regIdx = 0; _ramRegion = regions[0]; }

        _bodyPanel.Children.Add(new TextBlock { Text = _ramStatusProvider(), FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.Accent });

        _bodyPanel.Children.Add(CreateCombo(WindosLoc.T("RamRegionLabel"), regionNames, regIdx, idx => _ramRegion = regions[idx]));
        int szIdx = _ramValSize == 4 ? 2 : (_ramValSize == 2 ? 1 : 0);
        _bodyPanel.Children.Add(CreateCombo(WindosLoc.T("RamSizeLabel"), [WindosLoc.T("Ram8Bit"), WindosLoc.T("Ram16Bit"), WindosLoc.T("Ram32Bit")], szIdx, idx => _ramValSize = idx == 2 ? 4 : (idx == 1 ? 2 : 1)));

        var inputs = new Grid { ColumnDefinitions = new ColumnDefinitions("*,*"), ColumnSpacing = 10 };
        var searchBox = new TextBox { Text = _ramSearchInput, PlaceholderText = WindosLoc.T("RamSearchValueHint"), Height = 30 };
        searchBox.TextChanged += (_, _) => _ramSearchInput = searchBox.Text ?? "0";
        var writeBox = new TextBox { Text = _ramWriteInput, PlaceholderText = WindosLoc.T("RamWriteValueHint"), Height = 30 };
        writeBox.TextChanged += (_, _) => _ramWriteInput = writeBox.Text ?? "99";
        inputs.Children.Add(searchBox);
        inputs.Children.Add(writeBox);
        Grid.SetColumn(writeBox, 1);
        _bodyPanel.Children.Add(inputs);

        var row1 = new WrapPanel { Orientation = Orientation.Horizontal };
        void AddSearchPill(string text, Color col, Action act)
        {
            var p = CreateActionPill(text, col, act);
            p.Margin = new Thickness(0, 0, 6, 6);
            row1.Children.Add(p);
        }
        AddSearchPill(WindosLoc.T("RamBtnNewSearch"), Color.Parse("#10B981"), () =>
        {
            int n = emu.MemSearchReset(_ramRegion, _ramValSize);
            _ramHits = n <= 64 ? emu.MemSearchGetResults(48) : [];
            _ramStatusProvider = () => WindosLoc.Format("RamSnapshotFmt", n);
            RefreshTab();
        });
        AddSearchPill(WindosLoc.T("RamEq"), Color.Parse("#38BDF8"), () => RunRamFilter(StormSearchCmp.Eq));
        AddSearchPill(WindosLoc.T("RamGt"), Color.Parse("#38BDF8"), () => RunRamFilter(StormSearchCmp.Gt));
        AddSearchPill(WindosLoc.T("RamLt"), Color.Parse("#38BDF8"), () => RunRamFilter(StormSearchCmp.Lt));
        AddSearchPill(WindosLoc.T("RamInc"), Color.Parse("#A855F7"), () => RunRamFilter(StormSearchCmp.Increased));
        AddSearchPill(WindosLoc.T("RamDec"), Color.Parse("#F59E0B"), () => RunRamFilter(StormSearchCmp.Decreased));
        _bodyPanel.Children.Add(row1);

        foreach (var hit in _ramHits.Take(24))
        {
            uint baseAddr = isX86Pc
                ? (_ramRegion == StormMemoryRegion.VideoRam ? 0x000A0000u : (_ramRegion == StormMemoryRegion.SystemBus ? 0x00100000u : 0x00000000u))
                : (_ramRegion == StormMemoryRegion.VideoRam ? 0x0000u : (_ramRegion == StormMemoryRegion.SystemBus ? 0x4000u : 0xC000u));
            uint fullAddr = baseAddr + hit.Offset;
            string hexAddr = isX86Pc ? $"0x{fullAddr:X8}" : $"0x{fullAddr:X4}";

            var rCard = new Border
            {
                Padding = new Thickness(10, 6),
                CornerRadius = new CornerRadius(8),
                Background = StormThemeBrushes.RowSurface,
                BorderBrush = StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(1)
            };
            var g = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto") };
            g.Children.Add(new TextBlock
            {
                Text = WindosLoc.Format("RamHitRowFmt", hexAddr, hit.Value, hit.Value),
                FontSize = 11.5,
                FontFamily = new FontFamily("Consolas, monospace"),
                Foreground = StormThemeBrushes.PrimaryText,
                VerticalAlignment = VerticalAlignment.Center
            });
            var wBtn = CreateMiniBtn(WindosLoc.T("RamBtnWrite"), Color.Parse("#10B981"), () =>
            {
                uint wv = uint.TryParse(_ramWriteInput.Trim(), out uint parsed) ? parsed : 0;
                if (emu.WriteMemoryValue(_ramRegion, hit.Offset, wv, _ramValSize))
                {
                    _ramStatusProvider = () => WindosLoc.Format("RamWroteFmt", wv, hexAddr);
                    _ramHits = emu.MemSearchGetResults(48);
                    RefreshTab();
                }
            });
            g.Children.Add(wBtn);
            Grid.SetColumn(wBtn, 1);
            rCard.Child = g;
            _bodyPanel.Children.Add(rCard);
        }
    }

    private void RunRamFilter(StormSearchCmp op)
    {
        uint val = uint.TryParse(_ramSearchInput.Trim(), out uint parsed) ? parsed : 0;
        int n = StormWindosUiState.Instance.Emulator.MemSearchFilter(op, val);
        _ramHits = StormWindosUiState.Instance.Emulator.MemSearchGetResults(48);
        _ramStatusProvider = () => WindosLoc.Format("RamMatchesFmt", n);
        RefreshTab();
    }

    private void BuildRetroAchievementsTab()
    {
        var emu = StormWindosUiState.Instance.Emulator;
        var ra = StormWindosUiState.Instance.RetroAchievements;
        bool hc = emu.IsHardcoreMode;

        Color modeColor = hc ? Color.Parse("#FACC15") : Color.Parse("#38BDF8");
        var modeBanner = new Border
        {
            Padding = new Thickness(12, 9),
            CornerRadius = new CornerRadius(10),
            Background = new SolidColorBrush(Color.FromArgb(35, modeColor.R, modeColor.G, modeColor.B)),
            BorderBrush = new SolidColorBrush(modeColor),
            BorderThickness = new Thickness(1)
        };
        var modeGrid = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 10 };
        var modeCol = new StackPanel { Spacing = 2 };
        modeCol.Children.Add(new TextBlock
        {
            Text = hc ? WindosLoc.T("RaBannerHardcore") : WindosLoc.T("RaBannerCasual"),
            FontSize = 13,
            FontWeight = FontWeight.Bold,
            Foreground = new SolidColorBrush(modeColor)
        });
        modeCol.Children.Add(new TextBlock
        {
            Text = hc
                ? WindosLoc.T("RaUiModeHardcoreLong")
                : WindosLoc.T("RaUiModeCasualLong"),
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        });
        modeGrid.Children.Add(modeCol);

        var toggleBtn = CreateActionPill(
            hc ? WindosLoc.T("RaBadgeCasual") : WindosLoc.T("RaBadgeHardcore"),
            hc ? Color.Parse("#38BDF8") : Color.Parse("#FACC15"),
            () =>
            {
                if (hc)
                {
                    StormWindosUiState.Instance.SetHardcoreModeFromUi(false);
                    _pendingHardcoreConfirm = false;
                    RefreshOnOpen();
                }
                else
                {
                    _pendingHardcoreConfirm = true;
                    RefreshTab();
                }
            });
        modeGrid.Children.Add(toggleBtn);
        Grid.SetColumn(toggleBtn, 1);
        modeBanner.Child = modeGrid;
        _bodyPanel.Children.Add(modeBanner);

        if (_pendingHardcoreConfirm && !hc)
        {
            var confirmCard = new Border
            {
                Padding = new Thickness(12, 9),
                CornerRadius = new CornerRadius(10),
                Background = new SolidColorBrush(Color.FromArgb(45, 245, 158, 11)),
                BorderBrush = new SolidColorBrush(Color.Parse("#F59E0B")),
                BorderThickness = new Thickness(1)
            };
            var cStack = new StackPanel { Spacing = 8 };
            cStack.Children.Add(new TextBlock
            {
                Text = WindosLoc.T("SetRaConfirmTitleMsg"),
                FontSize = 11.5,
                FontWeight = FontWeight.SemiBold,
                Foreground = StormThemeBrushes.PrimaryText,
                TextWrapping = TextWrapping.Wrap
            });
            var cBtns = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8 };
            cBtns.Children.Add(CreateActionPill(WindosLoc.T("SetBtnConfirmRestart"), Color.Parse("#FACC15"), () =>
            {
                _pendingHardcoreConfirm = false;
                StormWindosUiState.Instance.SetHardcoreModeFromUi(true);
                RefreshOnOpen();
            }));
            cBtns.Children.Add(CreateActionPill(WindosLoc.T("ActionCancel"), Color.Parse("#64748B"), () =>
            {
                _pendingHardcoreConfirm = false;
                RefreshTab();
            }));
            cStack.Children.Add(cBtns);
            confirmCard.Child = cStack;
            _bodyPanel.Children.Add(confirmCard);
        }

        if (!string.IsNullOrWhiteSpace(emu.CurrentRichPresence))
        {
            _bodyPanel.Children.Add(new TextBlock
            {
                Text = $"{Loc("PauseRichPresencePrefix", "Rich Presence:", "Статус Rich Presence:")} {emu.CurrentRichPresence}",
                FontSize = 11.5,
                FontWeight = FontWeight.SemiBold,
                Foreground = StormThemeBrushes.AccentSecondary,
                TextWrapping = TextWrapping.Wrap
            });
        }

        var session = ra.ActiveSession;
        if (session == null)
        {
            _bodyPanel.Children.Add(new TextBlock
            {
                Text = ra.IsLoggedIn
                    ? WindosLoc.T("RaUiSelectAnyHint")
                    : WindosLoc.T("RaUiSignInFirst"),
                FontSize = 12,
                Foreground = StormThemeBrushes.SecondaryText,
                TextWrapping = TextWrapping.Wrap
            });
            return;
        }

        _bodyPanel.Children.Add(new TextBlock
        {
            Text = $"{session.GameTitle}  |  {session.UnlockedCount}/{session.TotalCount} ({session.CompletionPercent}%)  |  {session.EarnedPoints}/{session.TotalPoints} {WindosLoc.T("UnitPts")}",
            FontSize = 12.5,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.Accent,
            TextWrapping = TextWrapping.Wrap
        });

        var measured = emu.GetMeasuredProgressSnapshot();
        var primed = emu.GetPrimedAchievementsSnapshot();

        foreach (var ach in session.Achievements)
        {
            bool earned = ach.Unlocked || ach.UnlockedHardcore;
            bool isPrimed = primed.Contains((uint)ach.Id);
            bool hasMeasured = measured.TryGetValue((uint)ach.Id, out var mInfo);

            Color accent = ach.UnlockedHardcore
                ? Color.Parse("#FACC15")
                : (ach.Unlocked ? Color.Parse("#10B981") : (isPrimed ? Color.Parse("#F59E0B") : Color.Parse("#38BDF8")));

            var card = new Border
            {
                Padding = new Thickness(10, 7),
                CornerRadius = new CornerRadius(8),
                Background = StormThemeBrushes.RowSurface,
                BorderBrush = new SolidColorBrush(Color.FromArgb(earned || isPrimed ? (byte)185 : (byte)65, accent.R, accent.G, accent.B)),
                BorderThickness = new Thickness(1)
            };
            var g = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 10 };
            var col = new StackPanel { Spacing = 2 };
            string extraTag = isPrimed ? WindosLoc.T("RaUiChallengeTag") : (hasMeasured ? $" [{(!string.IsNullOrWhiteSpace(mInfo.Formatted) ? mInfo.Formatted : $"{mInfo.Value}/{mInfo.Target}")}]" : string.Empty);
            col.Children.Add(new TextBlock
            {
                Text = ach.Title + extraTag,
                FontSize = 12,
                FontWeight = FontWeight.Bold,
                Foreground = StormThemeBrushes.PrimaryText,
                TextWrapping = TextWrapping.Wrap
            });
            col.Children.Add(new TextBlock
            {
                Text = ach.Description,
                FontSize = 11,
                Foreground = StormThemeBrushes.SecondaryText,
                TextWrapping = TextWrapping.Wrap
            });
            g.Children.Add(col);

            var right = new StackPanel { Spacing = 2, VerticalAlignment = VerticalAlignment.Center };
            right.Children.Add(new TextBlock
            {
                Text = $"{ach.Points} {WindosLoc.T("UnitPts")}",
                FontSize = 11,
                FontWeight = FontWeight.Bold,
                Foreground = new SolidColorBrush(Color.Parse("#FACC15")),
                HorizontalAlignment = HorizontalAlignment.Right
            });
            right.Children.Add(new TextBlock
            {
                Text = ach.UnlockedHardcore ? WindosLoc.T("RaBadgeHardcore") : (ach.Unlocked ? WindosLoc.T("RaBadgeCasual") : WindosLoc.T("RaBadgeLocked")),
                FontSize = 9.5,
                FontWeight = FontWeight.Bold,
                Foreground = new SolidColorBrush(accent),
                HorizontalAlignment = HorizontalAlignment.Right
            });
            g.Children.Add(right);
            Grid.SetColumn(right, 1);

            card.Child = g;
            _bodyPanel.Children.Add(card);
        }
    }

    private static Border CreateMiniBtn(string text, Color accent, Action onClick, string? tooltip = null)
    {
        var b = new Border
        {
            Height = 26,
            Padding = new Thickness(8, 2),
            CornerRadius = new CornerRadius(6),
            Background = new SolidColorBrush(Color.FromArgb(StormThemeBrushes.IsDark ? (byte)45 : (byte)32, accent.R, accent.G, accent.B)),
            BorderBrush = new SolidColorBrush(accent),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new TextBlock { Text = text, FontSize = 10, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center }
        };
        b.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            onClick();
        };
        StormTooltipHelper.SetTip(b, tooltip ?? text);
        return b;
    }

    private static Border CreateActionPill(string text, Color accent, Action onClick, string? tooltip = null)
    {
        var b = new Border
        {
            Height = 32,
            Padding = new Thickness(12, 4),
            CornerRadius = new CornerRadius(8),
            Background = new SolidColorBrush(Color.FromArgb(StormThemeBrushes.IsDark ? (byte)45 : (byte)32, accent.R, accent.G, accent.B)),
            BorderBrush = new SolidColorBrush(accent),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new TextBlock { Text = text, FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center }
        };
        b.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            onClick();
        };
        StormTooltipHelper.SetTip(b, tooltip ?? text);
        return b;
    }

    private static Grid CreateCombo(string label, string[] options, int selectedIdx, Action<int> onChanged, string? tooltip = null)
    {
        var g = new Grid { ColumnDefinitions = new ColumnDefinitions("*,230"), Margin = new Thickness(0, 2) };
        g.Children.Add(new TextBlock { Text = label, FontSize = 11.5, Foreground = StormThemeBrushes.BodyText, VerticalAlignment = VerticalAlignment.Center });
        var combo = new ComboBox { ItemsSource = options, SelectedIndex = Math.Clamp(selectedIdx, 0, Math.Max(0, options.Length - 1)), HorizontalAlignment = HorizontalAlignment.Stretch };
        combo.SelectionChanged += (_, _) =>
        {
            if (combo.SelectedIndex >= 0) onChanged(combo.SelectedIndex);
        };
        StormTooltipHelper.SetTip(g, tooltip ?? label);
        StormTooltipHelper.SetTip(combo, tooltip ?? label);
        g.Children.Add(combo);
        Grid.SetColumn(combo, 1);
        return g;
    }

    private static Grid CreateSlider(string label, double min, double max, double val, string unit, Action<double> onChanged, Func<double, double>? quantize = null, string? tooltip = null)
    {
        double init = quantize != null ? quantize(val) : val;
        var g = new Grid { RowDefinitions = new RowDefinitions("Auto,Auto"), Margin = new Thickness(0, 2) };
        var lbl = new TextBlock { Text = $"{label} {init:0.##} {unit}", FontSize = 11, Foreground = StormThemeBrushes.BodyText };
        g.Children.Add(lbl);
        var sld = new AuroraVolumetricSlider { Minimum = min, Maximum = max, Value = Math.Clamp(init, min, max), Height = 22 };
        sld.ValueChanged += (_, v) =>
        {
            double qv = quantize != null ? quantize(v) : v;
            lbl.Text = $"{label} {qv:0.##} {unit}";
            onChanged(qv);
        };
        StormTooltipHelper.SetTip(g, tooltip ?? label);
        StormTooltipHelper.SetTip(sld, tooltip ?? label);
        g.Children.Add(sld);
        Grid.SetRow(sld, 1);
        return g;
    }
}
