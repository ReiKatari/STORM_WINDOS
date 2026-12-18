// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Media.Imaging;
using Avalonia.Platform;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Services;
using StormWindos.Core.Configuration;
using StormWindos.Core.Engine;
using StormWindos.Core.Localization;
using StormWindos.Core.Native;
using StormWindos.Core.Paths;
using StormWindos.Core.Subsystems;
using StormWindos.UI.Common;

namespace StormWindos.UI.Views.Emulation;

/// <summary>
/// Single-screen PC / MSX / Soviet / Workstation / VR emulation viewport with zero-alloc rendering,
/// SkiaSharp 3D console skin frame, per-system interactive button overlay, 3D boot splash,
/// keyboard + XInput + touch/pointer merging, fullscreen floating exit banner, and quick-action HUD bar.
/// </summary>
public class SingleScreenSessionView : Grid
{
    private readonly Border _hudBar;
    private readonly TextBlock _statsText;
    private readonly TextBlock _ffText;
    private readonly Button _ffBtn;
    private readonly TextBlock _skinLabel;
    private readonly Button _skinBtn;
    private readonly TextBlock _ovLabel;
    private readonly Button _ovBtn;
    private readonly TextBlock _rwLabel;
    private readonly Button _rwBtn;
    private readonly TextBlock _fsLabel;
    private readonly Button _fsBtn;
    private readonly TextBlock _svLabel;
    private readonly Button _svBtn;
    private readonly TextBlock _ldLabel;
    private readonly Button _ldBtn;
    private readonly TextBlock _ssLabel;
    private readonly Button _ssBtn;
    private readonly TextBlock _psLabel;
    private readonly Button _psBtn;
    private readonly TextBlock _exLabel;
    private readonly Button _exBtn;
    private readonly List<TextBlock> _collapsibleHudLabels = [];
    private readonly Grid _stageHost;
    private readonly Image _chassisImage;
    private readonly SkiaLcdViewportControl _lcdViewport;
    private readonly Image _bezelImage;
    private readonly Image _overlayImage;
    private readonly Border _fpsHudOverlay;
    private readonly TextBlock _fpsHudText;
    private readonly Border _fsExitBanner;
    private readonly TextBlock _fsExitBannerText;
    private readonly WinSpeedRadialOverlay _speedRadialOverlay;
    private readonly WinSpeedHotkeyController _rwGestureController;
    private readonly WinSpeedHotkeyController _ffGestureController;
    private bool _lastHudRwActive;
    private bool _lastHudFfActive;
    private readonly Windos3DBootOverlay _bootSplash;
    private readonly EmulationPauseOverlay _pauseOverlay;
    private readonly DispatcherTimer _uiTimer;
    private bool _fgLoopActive;
    private bool _fgLoopScheduled;
    private bool _showFpsHud;

    // Live RetroAchievements HUD overlays
    private readonly Border _raBannerCard;
    private readonly TextBlock _raBannerTitle;
    private readonly TextBlock _raBannerSub;
    private readonly DispatcherTimer _raBannerTimer;

    private readonly Border _raToastCard;
    private readonly TextBlock _raToastBadge;
    private readonly TextBlock _raToastTitle;
    private readonly TextBlock _raToastDesc;
    private readonly DispatcherTimer _raToastTimer;

    private readonly Border _raChallengePill;
    private readonly TextBlock _raChallengeText;
    private readonly Border _raMeasuredPill;
    private readonly TextBlock _raMeasuredText;
    private readonly DispatcherTimer _raMeasuredTimer;
    private readonly Border _raLeaderboardPill;
    private readonly TextBlock _raLeaderboardText;
    private readonly DispatcherTimer _raLeaderboardTimer;

    private int _lcdW;
    private int _lcdH;
    private Rect _lastViewportRect;

    private WindosPlatform _lastSkinPlatform = WindosPlatform.None;
    private string _lastSkinKey = string.Empty;
    private string _lastBezelKey = string.Empty;
    private uint _lastOverlayMask = uint.MaxValue;
    private string _lastOverlayKey = string.Empty;
    private List<OverlayHitbox> _hitboxes = [];
    private List<OverlaySpecialHitbox> _specialHitboxes = [];
    private uint _keyboardMask;
    private uint _pointerOverlayMask;
    private int _activeSlot;
    private bool _isPointerDownOnOverlay;

    private static string Loc(string key, string en, string ru)
    {
        string val = WindosLoc.Get(key);
        if (!string.Equals(val, key, StringComparison.Ordinal)) return val;
        return string.Equals(WindosLoc.CurrentLanguage, "ru", StringComparison.OrdinalIgnoreCase) ? ru : en;
    }

    public SingleScreenSessionView()
    {
        Background = Brushes.Black;
        Focusable = true;
        RowDefinitions = new RowDefinitions("Auto,*");

        // Top HUD Bar (responsive WrapPanel + collapsible labels below 1060px)
        _hudBar = new Border
        {
            MinHeight = 38,
            Background = new SolidColorBrush(Color.FromArgb(230, 12, 16, 28)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(55, 255, 255, 255)),
            BorderThickness = new Thickness(0, 0, 0, 1),
            Padding = new Thickness(10, 4)
        };
        var hudGrid = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 10 };

        var actionsWrap = new WrapPanel { Orientation = Orientation.Horizontal, VerticalAlignment = VerticalAlignment.Center };
        var skinBtn = CreateHudPill(AuroraIconKind.ShaderPrism, WindosLoc.T("HudSkinBtn"), Color.Parse("#8BAC0F"), CyclePlatformSkin);
        _skinBtn = skinBtn.Btn;
        _skinLabel = skinBtn.Label;
        actionsWrap.Children.Add(skinBtn.Btn);

        var ovBtn = CreateHudPill(AuroraIconKind.DualScreenLayout, WindosLoc.T("HudOverlayBtn"), Color.Parse("#7B42F6"), ToggleControlsDeck);
        _ovBtn = ovBtn.Btn;
        _ovLabel = ovBtn.Label;
        _collapsibleHudLabels.Add(ovBtn.Label);
        actionsWrap.Children.Add(ovBtn.Btn);

        var rwBtn = CreateHudPill(AuroraIconKind.RewindVortex, WindosLoc.T("HudRewindBtn"), Color.Parse("#38BDF8"), () => { });
        _rwBtn = rwBtn.Btn;
        _rwLabel = rwBtn.Label;
        _collapsibleHudLabels.Add(rwBtn.Label);
        actionsWrap.Children.Add(rwBtn.Btn);

        var ffPair = CreateHudPill(AuroraIconKind.FastForwardBolt, WindosLoc.Format("HudFastForwardFmt", 1.0f), Color.Parse("#F59E0B"), () => { });
        _ffBtn = ffPair.Btn;
        _ffText = ffPair.Label;
        actionsWrap.Children.Add(ffPair.Btn);

        var fsBtn = CreateHudPill(AuroraIconKind.FullScreenExpand, WindosLoc.T("HudFullscreenBtn"), Color.Parse("#06B6D4"), () => StormWindosUiState.Instance.RequestToggleFullscreen());
        _fsBtn = fsBtn.Btn;
        _fsLabel = fsBtn.Label;
        _collapsibleHudLabels.Add(fsBtn.Label);
        actionsWrap.Children.Add(fsBtn.Btn);

        var svBtn = CreateHudPill(AuroraIconKind.SaveSlotRibbon, WindosLoc.T("HudSaveStateBtn"), Color.Parse("#10B981"), () => PerformQuickSave(_activeSlot));
        _svBtn = svBtn.Btn;
        _svLabel = svBtn.Label;
        _collapsibleHudLabels.Add(svBtn.Label);
        actionsWrap.Children.Add(svBtn.Btn);

        var ldBtn = CreateHudPill(AuroraIconKind.LoadSlotArrow, WindosLoc.T("HudLoadStateBtn"), Color.Parse("#38BDF8"), () => PerformQuickLoad(_activeSlot));
        _ldBtn = ldBtn.Btn;
        _ldLabel = ldBtn.Label;
        _collapsibleHudLabels.Add(ldBtn.Label);
        actionsWrap.Children.Add(ldBtn.Btn);

        var ssBtn = CreateHudPill(AuroraIconKind.ScreenshotCamera, WindosLoc.T("HudScreenshotBtn"), Color.Parse("#EC4899"), TakeScreenshot);
        _ssBtn = ssBtn.Btn;
        _ssLabel = ssBtn.Label;
        _collapsibleHudLabels.Add(ssBtn.Label);
        actionsWrap.Children.Add(ssBtn.Btn);

        var psBtn = CreateHudPill(AuroraIconKind.PauseTwin, WindosLoc.T("HudPauseBtn"), Color.Parse("#F59E0B"), TogglePauseMenu);
        _psBtn = psBtn.Btn;
        _psLabel = psBtn.Label;
        _collapsibleHudLabels.Add(psBtn.Label);
        actionsWrap.Children.Add(psBtn.Btn);

        var exBtn = CreateHudPill(AuroraIconKind.StopOctagon, WindosLoc.T("HudExitBtn"), Color.Parse("#EF4444"), () => StormWindosUiState.Instance.StopEmulation());
        _exBtn = exBtn.Btn;
        _exLabel = exBtn.Label;
        _collapsibleHudLabels.Add(exBtn.Label);
        actionsWrap.Children.Add(exBtn.Btn);

        hudGrid.Children.Add(actionsWrap);

        _statsText = new TextBlock
        {
            Text = "59.7 FPS",
            FontSize = 11,
            FontWeight = FontWeight.SemiBold,
            Foreground = new SolidColorBrush(Color.Parse("#CBD5E1")),
            HorizontalAlignment = HorizontalAlignment.Right,
            VerticalAlignment = VerticalAlignment.Center,
            IsVisible = StormWindosUiState.Instance.Settings.ShowFpsCounter
        };
        hudGrid.Children.Add(_statsText);
        Grid.SetColumn(_statsText, 1);

        _hudBar.Child = hudGrid;
        Children.Add(_hudBar);

        PropertyChanged += (_, ch) =>
        {
            if (ch.Property == BoundsProperty && Bounds.Width > 0)
            {
                bool compact = Bounds.Width < 1060;
                foreach (var lbl in _collapsibleHudLabels) lbl.IsVisible = !compact;
            }
        };

        // Stage Viewport
        _stageHost = new Grid { ClipToBounds = true, Background = new SolidColorBrush(Color.Parse("#070911")) };
        _chassisImage = new Image { Stretch = Stretch.Fill, IsHitTestVisible = false };
        _lcdViewport = new SkiaLcdViewportControl
        {
            HorizontalAlignment = HorizontalAlignment.Left,
            VerticalAlignment = VerticalAlignment.Top,
            IsHitTestVisible = false
        };
        _bezelImage = new Image { Stretch = Stretch.Fill, IsHitTestVisible = false, IsVisible = false };
        _overlayImage = new Image { Stretch = Stretch.Fill, Cursor = new Cursor(StandardCursorType.Hand) };

        _overlayImage.PointerPressed += OnOverlayPointerPressed;
        _overlayImage.PointerMoved += OnOverlayPointerMoved;
        _overlayImage.PointerReleased += OnOverlayPointerReleased;
        _overlayImage.PointerCaptureLost += (_, _) => ReleaseOverlayButtons();

        _stageHost.Children.Add(_chassisImage);
        _stageHost.Children.Add(_lcdViewport);
        _stageHost.Children.Add(_bezelImage);
        _stageHost.Children.Add(_overlayImage);

        // Live RetroAchievements HUD Layer
        var raHudLayer = new Grid { IsHitTestVisible = false, Margin = new Thickness(14) };

        _raBannerTitle = new TextBlock { FontSize = 13, FontWeight = FontWeight.Black, Foreground = Brushes.White, HorizontalAlignment = HorizontalAlignment.Center };
        _raBannerSub = new TextBlock { FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = new SolidColorBrush(Color.Parse("#E2E8F0")), HorizontalAlignment = HorizontalAlignment.Center };
        _raBannerCard = new Border
        {
            IsVisible = false,
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Top,
            Padding = new Thickness(18, 9),
            CornerRadius = new CornerRadius(12),
            Background = new SolidColorBrush(Color.FromArgb(230, 11, 15, 25)),
            BorderThickness = new Thickness(1.5),
            Child = new StackPanel
            {
                Spacing = 2,
                Children = { _raBannerTitle, _raBannerSub }
            }
        };
        raHudLayer.Children.Add(_raBannerCard);

        _raToastBadge = new TextBlock { FontSize = 10, FontWeight = FontWeight.Black };
        _raToastTitle = new TextBlock { FontSize = 12.5, FontWeight = FontWeight.Bold, Foreground = Brushes.White, TextWrapping = TextWrapping.Wrap };
        _raToastDesc = new TextBlock { FontSize = 11, Foreground = new SolidColorBrush(Color.Parse("#CBD5E1")), TextWrapping = TextWrapping.Wrap };
        _raToastCard = new Border
        {
            IsVisible = false,
            MaxWidth = 340,
            HorizontalAlignment = HorizontalAlignment.Right,
            VerticalAlignment = VerticalAlignment.Top,
            Padding = new Thickness(14, 10),
            CornerRadius = new CornerRadius(12),
            Background = new SolidColorBrush(Color.FromArgb(236, 15, 23, 42)),
            BorderBrush = new SolidColorBrush(Color.Parse("#FACC15")),
            BorderThickness = new Thickness(1.5),
            Child = new StackPanel
            {
                Spacing = 3,
                Children =
                {
                    new StackPanel
                    {
                        Orientation = Orientation.Horizontal,
                        Spacing = 6,
                        Children =
                        {
                            new AuroraVectorIcon { Kind = AuroraIconKind.TrophyCrown, Size = 15, VerticalAlignment = VerticalAlignment.Center },
                            _raToastBadge
                        }
                    },
                    _raToastTitle,
                    _raToastDesc
                }
            }
        };
        raHudLayer.Children.Add(_raToastCard);

        var statusBottomStack = new StackPanel
        {
            Spacing = 6,
            HorizontalAlignment = HorizontalAlignment.Left,
            VerticalAlignment = VerticalAlignment.Bottom
        };

        _raChallengeText = new TextBlock { FontSize = 11, FontWeight = FontWeight.Bold, Foreground = new SolidColorBrush(Color.Parse("#FDE047")) };
        _raChallengePill = new Border
        {
            IsVisible = false,
            Padding = new Thickness(10, 5),
            CornerRadius = new CornerRadius(8),
            Background = new SolidColorBrush(Color.FromArgb(220, 30, 27, 15)),
            BorderBrush = new SolidColorBrush(Color.Parse("#FACC15")),
            BorderThickness = new Thickness(1),
            Child = _raChallengeText
        };
        statusBottomStack.Children.Add(_raChallengePill);

        _raMeasuredText = new TextBlock { FontSize = 11, FontWeight = FontWeight.SemiBold, Foreground = new SolidColorBrush(Color.Parse("#BAE6FD")) };
        _raMeasuredPill = new Border
        {
            IsVisible = false,
            Padding = new Thickness(10, 5),
            CornerRadius = new CornerRadius(8),
            Background = new SolidColorBrush(Color.FromArgb(220, 12, 24, 38)),
            BorderBrush = new SolidColorBrush(Color.Parse("#38BDF8")),
            BorderThickness = new Thickness(1),
            Child = _raMeasuredText
        };
        statusBottomStack.Children.Add(_raMeasuredPill);

        _raLeaderboardText = new TextBlock { FontSize = 11, FontWeight = FontWeight.SemiBold, Foreground = new SolidColorBrush(Color.Parse("#DDD6FE")) };
        _raLeaderboardPill = new Border
        {
            IsVisible = false,
            Padding = new Thickness(10, 5),
            CornerRadius = new CornerRadius(8),
            Background = new SolidColorBrush(Color.FromArgb(220, 24, 16, 42)),
            BorderBrush = new SolidColorBrush(Color.Parse("#A855F7")),
            BorderThickness = new Thickness(1),
            Child = _raLeaderboardText
        };
        statusBottomStack.Children.Add(_raLeaderboardPill);

        raHudLayer.Children.Add(statusBottomStack);
        _stageHost.Children.Add(raHudLayer);

        // Toggleable FPS HUD Overlay (F3, STORM DS parity)
        _fpsHudText = new TextBlock
        {
            Text = "60.0 FPS",
            FontSize = 12,
            FontWeight = FontWeight.Bold,
            Foreground = new SolidColorBrush(Color.Parse("#10B981"))
        };
        _fpsHudOverlay = new Border
        {
            IsVisible = false,
            HorizontalAlignment = HorizontalAlignment.Left,
            VerticalAlignment = VerticalAlignment.Top,
            Margin = new Thickness(12),
            Padding = new Thickness(10, 5),
            CornerRadius = new CornerRadius(8),
            Background = new SolidColorBrush(Color.FromArgb(205, 10, 14, 24)),
            BorderBrush = new SolidColorBrush(Color.Parse("#10B981")),
            BorderThickness = new Thickness(1),
            IsHitTestVisible = false,
            Child = _fpsHudText
        };
        _stageHost.Children.Add(_fpsHudOverlay);

        // Fullscreen Mouse-Exit Pill (top center when pointer hovers near top edge in fullscreen, STORM DS parity)
        _fsExitBannerText = new TextBlock
        {
            Text = Loc("FsExitBanner", "Exit Fullscreen (F11)", "Выйти из полноэкранного режима (F11)"),
            FontSize = 11.5,
            FontWeight = FontWeight.SemiBold,
            Foreground = Brushes.White
        };
        _fsExitBanner = new Border
        {
            IsVisible = false,
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Top,
            Margin = new Thickness(0, 10, 0, 0),
            Padding = new Thickness(14, 7),
            CornerRadius = new CornerRadius(14),
            Background = new SolidColorBrush(Color.FromArgb(225, 15, 23, 42)),
            BorderBrush = new SolidColorBrush(Color.Parse("#38BDF8")),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = _fsExitBannerText
        };
        _fsExitBanner.PointerPressed += (_, e) =>
        {
            e.Handled = true;
            StormWindosUiState.Instance.RequestToggleFullscreen();
        };
        _stageHost.Children.Add(_fsExitBanner);

        _stageHost.PointerMoved += (_, e) =>
        {
            if (StormWindosUiState.Instance.IsFullscreen)
            {
                _fsExitBanner.IsVisible = e.GetPosition(_stageHost).Y <= 54;
            }
            else if (_fsExitBanner.IsVisible)
            {
                _fsExitBanner.IsVisible = false;
            }
        };
        _stageHost.PointerExited += (_, _) =>
        {
            if (_fsExitBanner.IsVisible) _fsExitBanner.IsVisible = false;
        };

        _raBannerTimer = new DispatcherTimer { Interval = TimeSpan.FromSeconds(4) };
        _raBannerTimer.Tick += (_, _) => { _raBannerTimer.Stop(); _raBannerCard.IsVisible = false; };

        _raToastTimer = new DispatcherTimer { Interval = TimeSpan.FromSeconds(4.5) };
        _raToastTimer.Tick += (_, _) => { _raToastTimer.Stop(); _raToastCard.IsVisible = false; };

        _raMeasuredTimer = new DispatcherTimer { Interval = TimeSpan.FromSeconds(4) };
        _raMeasuredTimer.Tick += (_, _) => { _raMeasuredTimer.Stop(); _raMeasuredPill.IsVisible = false; };

        _raLeaderboardTimer = new DispatcherTimer { Interval = TimeSpan.FromSeconds(4) };
        _raLeaderboardTimer.Tick += (_, _) => { _raLeaderboardTimer.Stop(); _raLeaderboardPill.IsVisible = false; };

        _stageHost.PropertyChanged += (_, ch) =>
        {
            if (ch.Property == BoundsProperty) InvalidateStageVisuals(force: true);
        };

        _speedRadialOverlay = new WinSpeedRadialOverlay();
        _stageHost.Children.Add(_speedRadialOverlay);

        _rwGestureController = new WinSpeedHotkeyController(
            getActive: () => StormWindosUiState.Instance.Emulator.IsRewind,
            setActive: SetRewindActive,
            openWheel: () =>
            {
                var st = StormWindosUiState.Instance.Settings;
                _speedRadialOverlay.Show(
                    WindosLoc.T("HudRewindBtn"),
                    st.RewindSpeed,
                    WinSpeedHotkeyController.RewindPresets,
                    Color.Parse("#38BDF8"),
                    chosen =>
                    {
                        st.RewindSpeed = Math.Clamp(chosen, 0.5f, 4.0f);
                        StormWindosUiState.Instance.SaveSettings();
                        StormWindosUiState.Instance.NotifyStatus($"{WindosLoc.T("HudRewindBtn")}: {WinSpeedRadialOverlay.FormatSpeed(st.RewindSpeed)}");
                    });
            });
        _rwGestureController.Attach(_rwBtn);

        _ffGestureController = new WinSpeedHotkeyController(
            getActive: () => StormWindosUiState.Instance.Emulator.IsFastForward,
            setActive: SetFastForwardActive,
            openWheel: () =>
            {
                var st = StormWindosUiState.Instance.Settings;
                _speedRadialOverlay.Show(
                    Loc("HudFastForwardTitle", "Fast Forward", "Ускорение"),
                    st.FastForwardMultiplier,
                    WinSpeedHotkeyController.FastForwardPresets,
                    Color.Parse("#F59E0B"),
                    chosen =>
                    {
                        st.FastForwardMultiplier = Math.Clamp(chosen, 1.5f, 8.0f);
                        if (StormWindosUiState.Instance.Emulator.IsFastForward)
                        {
                            StormWindosUiState.Instance.Emulator.SetFastForward(true, st.FastForwardMultiplier);
                            UpdateFastForwardLabel();
                        }
                        StormWindosUiState.Instance.SaveSettings();
                        StormWindosUiState.Instance.NotifyStatus($"{Loc("HudFastForwardTitle", "Fast Forward", "Ускорение")}: {WinSpeedRadialOverlay.FormatSpeed(st.FastForwardMultiplier)}");
                    });
            });
        _ffGestureController.Attach(_ffBtn);

        Children.Add(_stageHost);
        Grid.SetRow(_stageHost, 1);

        // 3D Boot Splash
        _bootSplash = new Windos3DBootOverlay();
        Children.Add(_bootSplash);
        Grid.SetRowSpan(_bootSplash, 2);

        // Pause Overlay
        _pauseOverlay = new EmulationPauseOverlay { IsVisible = false };
        _pauseOverlay.ResumeRequested += () => SetPauseOverlay(false);
        _pauseOverlay.StopRequested += () => StormWindosUiState.Instance.StopEmulation();
        _pauseOverlay.SaveSlotRequested += PerformQuickSave;
        _pauseOverlay.LoadSlotRequested += PerformQuickLoad;
        _pauseOverlay.RewindRequested += PerformRewind;
        _pauseOverlay.ResetRequested += () =>
        {
            StormWindosUiState.Instance.Emulator.Reset();
            SetPauseOverlay(false);
        };
        Children.Add(_pauseOverlay);
        Grid.SetRowSpan(_pauseOverlay, 2);

        _uiTimer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(16) };
        _uiTimer.Tick += OnUiTick;

        StormWindosUiState.Instance.EmulationStarted += OnEmulationStarted;
        StormWindosUiState.Instance.EmulationStopped += OnEmulationStopped;
        WindosLoc.LanguageChanged += _ => Dispatcher.UIThread.Post(RefreshLocalization);
        StormWindosUiState.Instance.SettingsSaved += () => Dispatcher.UIThread.Post(() =>
        {
            _statsText.IsVisible = StormWindosUiState.Instance.Settings.ShowFpsCounter;
            UpdateHardcoreHudButtons();
            EnsureFrameGenLoop();
        });
        StormWindosUiState.Instance.SkinOrOverlayChanged += () =>
        {
            InvalidateStageVisuals(force: true);
            EnsureFrameGenLoop();
        };
        StormWindosUiState.Instance.FullscreenChanged += fs =>
        {
            _hudBar.IsVisible = !fs;
            if (!fs) _fsExitBanner.IsVisible = false;
            InvalidateStageVisuals(force: true);
        };

        var emu = StormWindosUiState.Instance.Emulator;
        emu.XInputHotkeyTriggered += action => Dispatcher.UIThread.Post(() =>
        {
            switch (action)
            {
                case "Pause": TogglePauseMenu(); break;
                case "QuickSave": PerformQuickSave(_activeSlot); break;
                case "QuickLoad": PerformQuickLoad(_activeSlot); break;
                case "Screenshot": TakeScreenshot(); break;
                case "SwapDisk":
                    emu.SwapDisk();
                    StormWindosUiState.Instance.NotifyStatus(Loc("StatusDiskSwapped", "Swapped floppy / ISO disk", "Диск / ISO переключён"));
                    break;
            }
        });
        emu.RaSessionActivated += (session, hardcore) => Dispatcher.UIThread.Post(() =>
        {
            UpdateHardcoreHudButtons();
            ShowStartupBanner(session, hardcore);
        });
        emu.RaAchievementUnlocked += (ach, hardcore) => Dispatcher.UIThread.Post(() => ShowUnlockToast(ach, hardcore));
        emu.RaChallengePrimedChanged += (_, title, isPrimed) => Dispatcher.UIThread.Post(() => UpdateChallengePill(title, isPrimed));
        emu.RaMeasuredProgressUpdated += (_, title, val, target, fmt) => Dispatcher.UIThread.Post(() => ShowMeasuredPill(title, val, target, fmt));
        emu.RaLeaderboardUpdated += (_, title, score, fmt, type) => Dispatcher.UIThread.Post(() => UpdateLeaderboardPill(title, score, fmt, type));

        KeyDown += OnViewKeyDown;
        KeyUp += OnViewKeyUp;
        LostFocus += (_, _) =>
        {
            _keyboardMask = 0;
            _pointerOverlayMask = 0;
            PushMasks();
        };
    }

    private void OnEmulationStarted(WindosRomRecord rom)
    {
        _pauseOverlay.IsVisible = false;
        _keyboardMask = 0;
        _pointerOverlayMask = 0;
        UpdateFastForwardLabel();
        _raBannerCard.IsVisible = false;
        _raToastCard.IsVisible = false;
        _raChallengePill.IsVisible = false;
        _raMeasuredPill.IsVisible = false;
        _raLeaderboardPill.IsVisible = false;
        UpdateHardcoreHudButtons();
        InvalidateStageVisuals(force: true);
        if (StormWindosUiState.Instance.Settings.Show3DBootSplash)
        {
            _bootSplash.PlayForPlatform(rom.Platform, "STORM CORE");
        }
        StormWindosUiState.Instance.Emulator.SetVrMode(StormWindosUiState.Instance.Settings.Depth3dMode);
        if (!_uiTimer.IsEnabled) _uiTimer.Start();
        EnsureFrameGenLoop();
        Focus();
    }

    private void OnEmulationStopped()
    {
        _fgLoopActive = false;
        _fgLoopScheduled = false;
        _uiTimer.Stop();
        _lcdViewport.ResetHistory();
        _raBannerTimer.Stop();
        _raToastTimer.Stop();
        _raMeasuredTimer.Stop();
        _raLeaderboardTimer.Stop();
        _raBannerCard.IsVisible = false;
        _raToastCard.IsVisible = false;
        _raChallengePill.IsVisible = false;
        _raMeasuredPill.IsVisible = false;
        _raLeaderboardPill.IsVisible = false;
        _bootSplash.Dismiss();
        _pauseOverlay.IsVisible = false;
    }

    private void RefreshLocalization()
    {
        ToolTip.SetTip(_skinBtn, WindosLoc.T("HudSkinBtn"));
        if (!StormWindosUiState.Instance.IsEmulationActive)
        {
            _skinLabel.Text = WindosLoc.T("HudSkinBtn");
        }
        else
        {
            var plat = StormWindosUiState.Instance.Emulator.ActivePlatform;
            if (plat == WindosPlatform.None) plat = WindosPlatform.MsDos;
            var palette = WindosConsoleSkinRenderer.ResolvePalette(plat, StormWindosUiState.Instance.Settings);
            _skinLabel.Text = palette.DisplayName == "None" ? WindosLoc.T("SkinNoneLabel") : palette.DisplayName;
        }

        _ovLabel.Text = WindosLoc.T("HudOverlayBtn");
        ToolTip.SetTip(_ovBtn, _ovLabel.Text);
        _rwLabel.Text = WindosLoc.T("HudRewindBtn");
        UpdateFastForwardLabel();
        _fsLabel.Text = WindosLoc.T("HudFullscreenBtn");
        ToolTip.SetTip(_fsBtn, _fsLabel.Text);
        _svLabel.Text = WindosLoc.T("HudSaveStateBtn");
        ToolTip.SetTip(_svBtn, _svLabel.Text);
        _ldLabel.Text = WindosLoc.T("HudLoadStateBtn");
        _ssLabel.Text = WindosLoc.T("HudScreenshotBtn");
        ToolTip.SetTip(_ssBtn, _ssLabel.Text);
        _psLabel.Text = WindosLoc.T("HudPauseBtn");
        ToolTip.SetTip(_psBtn, _psLabel.Text);
        _exLabel.Text = WindosLoc.T("HudExitBtn");
        ToolTip.SetTip(_exBtn, _exLabel.Text);
        _fsExitBannerText.Text = Loc("FsExitBanner", "Exit Fullscreen (F11)", "Выйти из полноэкранного режима (F11)");
        UpdateHardcoreHudButtons();
    }

    private void UpdateFastForwardLabel()
    {
        var emu = StormWindosUiState.Instance.Emulator;
        string txt = WindosLoc.Format("HudFastForwardFmt", emu.IsFastForward ? emu.FastForwardMultiplier : 1.0f);
        _ffText.Text = txt;
        ToolTip.SetTip(_ffBtn, txt);
        UpdateSpeedHotkeyGlows();
    }

    private void UpdateSpeedHotkeyGlows()
    {
        var emu = StormWindosUiState.Instance.Emulator;
        bool rwOn = emu.IsRewind;
        bool ffOn = emu.IsFastForward;
        if (rwOn != _lastHudRwActive)
        {
            _lastHudRwActive = rwOn;
            var rwColor = Color.Parse("#38BDF8");
            _rwBtn.Background = new SolidColorBrush(Color.FromArgb(rwOn ? (byte)135 : (byte)40, rwColor.R, rwColor.G, rwColor.B));
            _rwBtn.BorderBrush = new SolidColorBrush(Color.FromArgb(rwOn ? (byte)255 : (byte)100, rwColor.R, rwColor.G, rwColor.B));
            _rwBtn.BorderThickness = new Thickness(rwOn ? 1.8 : 1.0);
        }
        if (ffOn != _lastHudFfActive)
        {
            _lastHudFfActive = ffOn;
            var ffColor = Color.Parse("#F59E0B");
            _ffBtn.Background = new SolidColorBrush(Color.FromArgb(ffOn ? (byte)135 : (byte)40, ffColor.R, ffColor.G, ffColor.B));
            _ffBtn.BorderBrush = new SolidColorBrush(Color.FromArgb(ffOn ? (byte)255 : (byte)100, ffColor.R, ffColor.G, ffColor.B));
            _ffBtn.BorderThickness = new Thickness(ffOn ? 1.8 : 1.0);
        }
    }

    private void UpdateHardcoreHudButtons()
    {
        bool hc = StormWindosUiState.Instance.Emulator.IsHardcoreMode;
        _rwBtn.IsEnabled = !hc;
        _rwBtn.Opacity = hc ? 0.42 : 1.0;
        ToolTip.SetTip(_rwBtn, hc ? WindosLoc.T("CoreRewindHardcoreBlocked") : WindosLoc.T("HudRewindBtn"));

        _ldBtn.IsEnabled = !hc;
        _ldBtn.Opacity = hc ? 0.42 : 1.0;
        ToolTip.SetTip(_ldBtn, hc ? WindosLoc.T("CoreLoadHardcoreBlocked") : WindosLoc.T("HudLoadStateBtn"));
    }

    private void ShowStartupBanner(RaGameSessionInfo session, bool hardcore)
    {
        Color accent = hardcore ? Color.Parse("#FACC15") : Color.Parse("#38BDF8");
        _raBannerCard.BorderBrush = new SolidColorBrush(accent);
        _raBannerTitle.Foreground = new SolidColorBrush(accent);
        _raBannerTitle.Text = hardcore ? WindosLoc.T("RaBannerHardcore") : WindosLoc.T("RaBannerCasual");
        _raBannerSub.Text = $"{session.GameTitle}  |  {session.UnlockedCount} / {session.TotalCount}";
        _raBannerCard.IsVisible = true;
        _raBannerTimer.Stop();
        _raBannerTimer.Start();
    }

    private void ShowUnlockToast(RaAchievementInfo ach, bool hardcore)
    {
        if (!StormWindosUiState.Instance.Settings.RetroAchievementsNotifications) return;
        Color accent = hardcore ? Color.Parse("#FACC15") : Color.Parse("#38BDF8");
        _raToastCard.BorderBrush = new SolidColorBrush(accent);
        _raToastBadge.Foreground = new SolidColorBrush(accent);
        string modeTag = hardcore ? WindosLoc.T("RaBadgeHardcore") : WindosLoc.T("RaBadgeCasual");
        _raToastBadge.Text = WindosLoc.Format("RaTrophyUnlockedFmt", modeTag, ach.Points);
        _raToastTitle.Text = ach.Title;
        _raToastDesc.Text = ach.Description;
        _raToastCard.IsVisible = true;
        _raToastTimer.Stop();
        _raToastTimer.Start();
        AuroraTactileFeedbackService.Instance.PlayAchievementChime();
    }

    private void UpdateChallengePill(string title, bool isPrimed)
    {
        if (!StormWindosUiState.Instance.Settings.RetroAchievementsChallengeIndicators)
        {
            _raChallengePill.IsVisible = false;
            return;
        }
        var primed = StormWindosUiState.Instance.Emulator.GetPrimedAchievementsSnapshot();
        if (primed.Count == 0 && !isPrimed)
        {
            _raChallengePill.IsVisible = false;
            return;
        }
        _raChallengeText.Text = primed.Count > 1
            ? WindosLoc.Format("RaChallengeManyFmt", primed.Count, title)
            : WindosLoc.Format("RaChallengeSingleFmt", title);
        _raChallengePill.IsVisible = true;
    }

    private void ShowMeasuredPill(string title, int val, int target, string fmt)
    {
        if (!StormWindosUiState.Instance.Settings.RetroAchievementsProgressIndicators) return;
        string progress = !string.IsNullOrWhiteSpace(fmt) ? fmt : $"{val}/{target}";
        _raMeasuredText.Text = $"{title}: {progress}";
        _raMeasuredPill.IsVisible = true;
        _raMeasuredTimer.Stop();
        _raMeasuredTimer.Start();
    }

    private void UpdateLeaderboardPill(string title, int score, string fmt, StormRaEventType type)
    {
        if (!StormWindosUiState.Instance.Settings.RetroAchievementsShowLeaderboardPopups) return;
        string valText = !string.IsNullOrWhiteSpace(fmt) ? fmt : score.ToString();
        _raLeaderboardText.Text = type switch
        {
            StormRaEventType.LboardStarted => WindosLoc.Format("RaLbBannerFmt", title),
            StormRaEventType.LboardUpdated => $"{title}: {valText}",
            StormRaEventType.LboardTriggered => WindosLoc.Format("RaLbSubmittedFmt", title, valText),
            StormRaEventType.LboardCanceled => WindosLoc.Format("RaLbCanceledFmt", title),
            _ => $"{title}: {valText}",
        };
        _raLeaderboardPill.IsVisible = true;
        _raLeaderboardTimer.Stop();
        if (type is StormRaEventType.LboardTriggered or StormRaEventType.LboardCanceled)
        {
            _raLeaderboardTimer.Start();
        }
    }

    private void OnUiTick(object? sender, EventArgs e)
    {
        if (!StormWindosUiState.Instance.IsEmulationActive || StormWindosUiState.Instance.IsPaused) return;

        var emu = StormWindosUiState.Instance.Emulator;
        emu.PollRaEvents();

        if (ShouldRunFgLoop())
        {
            EnsureFrameGenLoop();
        }
        else
        {
            _fgLoopActive = false;
        }

        if (!_fgLoopActive && !_fgLoopScheduled)
        {
            PushFrameToViewport();
        }
        UpdateSpeedHotkeyGlows();

        uint gpMask = emu.Gamepad.PollButtonMask(out _, out _);
        uint visualMask = _keyboardMask | _pointerOverlayMask | gpMask;
        if (visualMask != _lastOverlayMask)
        {
            _lastOverlayMask = visualMask;
            RefreshOverlayBitmapOnly(visualMask);
        }

        var metrics = StormWindosUiState.Instance.LastMetrics;
        if (metrics.Width > 0)
        {
            var st = StormWindosUiState.Instance.Settings;
            _statsText.IsVisible = st.ShowFpsCounter;
            string fgTxt = st.FrameGeneration ? " | FG 120" : string.Empty;
            string jitTxt = st.ShowCompilerTelemetry && metrics.CompilerStats.Mode > 0
                ? $" | COMPILER {metrics.CompilerStats.EffectiveSpeedMhz:0.0}MHz ({metrics.CompilerStats.X86CompiledBlocks + metrics.CompilerStats.MsxSuperblockCompiled})"
                : string.Empty;
            string statLine = $"{metrics.MeasuredFps:0.0} FPS{fgTxt} | {metrics.ActiveCore} ({metrics.Width}x{metrics.Height}){jitTxt}";
            _statsText.Text = statLine;
            if (_showFpsHud)
            {
                _fpsHudText.Text = statLine;
            }
        }
    }

    private static bool ShouldRunFgLoop()
    {
        var st = StormWindosUiState.Instance;
        return st.Settings.FrameGeneration &&
               st.IsEmulationActive &&
               !st.IsPaused &&
               st.Emulator.IsRunning &&
               !st.Emulator.IsPaused;
    }

    private void EnsureFrameGenLoop()
    {
        if (!ShouldRunFgLoop())
        {
            _fgLoopActive = false;
            return;
        }

        if (_fgLoopScheduled) return;
        if (TopLevel.GetTopLevel(this) == null) return;

        _fgLoopActive = true;
        ScheduleNextFgFrame();
    }

    private void ScheduleNextFgFrame()
    {
        if (_fgLoopScheduled) return;
        if (!ShouldRunFgLoop())
        {
            _fgLoopActive = false;
            return;
        }

        var top = TopLevel.GetTopLevel(this);
        if (top == null)
        {
            _fgLoopActive = false;
            return;
        }

        _fgLoopScheduled = true;
        top.RequestAnimationFrame(_ =>
        {
            _fgLoopScheduled = false;
            if (!ShouldRunFgLoop())
            {
                _fgLoopActive = false;
                return;
            }

            _fgLoopActive = true;
            PushFrameToViewport();
            ScheduleNextFgFrame();
        });
    }

    private void PushFrameToViewport()
    {
        var emu = StormWindosUiState.Instance.Emulator;
        var settings = StormWindosUiState.Instance.Settings;
        var effectiveFilter = settings.VideoFilter;
        var activePlat = emu.ActivePlatform == WindosPlatform.None ? WindosPlatform.MsDos : emu.ActivePlatform;
        var prof = settings.GetOverlayProfileForPlatform(activePlat);

        _lcdViewport.UpdateFromSession(
            emu,
            effectiveFilter,
            settings.FsrSharpness,
            settings.FsrQualityMode,
            settings.FrameGeneration,
            settings.Depth3dMode,
            settings.Depth3dStrength,
            (int)settings.MonitorPhosphorMode,
            prof.RetroArchShaderPath,
            prof.RetroArchShaderGeneration);

        if (_lcdViewport.SourceWidth > 0 && _lcdViewport.SourceHeight > 0 &&
            (_lcdW != _lcdViewport.SourceWidth || _lcdH != _lcdViewport.SourceHeight))
        {
            _lcdW = _lcdViewport.SourceWidth;
            _lcdH = _lcdViewport.SourceHeight;
            InvalidateStageVisuals(force: true);
        }
    }

    protected override void OnDetachedFromVisualTree(VisualTreeAttachmentEventArgs e)
    {
        _fgLoopActive = false;
        _fgLoopScheduled = false;
        base.OnDetachedFromVisualTree(e);
    }

    private void InvalidateStageVisuals(bool force)
    {
        int w = (int)Math.Round(_stageHost.Bounds.Width);
        int h = (int)Math.Round(_stageHost.Bounds.Height);
        if (w < 64 || h < 64) return;

        var settings = StormWindosUiState.Instance.Settings;
        var plat = StormWindosUiState.Instance.Emulator.ActivePlatform;
        if (plat == WindosPlatform.None) plat = WindosPlatform.MsDos;

        int natW = _lcdW > 0 ? _lcdW : 640;
        int natH = _lcdH > 0 ? _lcdH : 400;

        var palette = WindosConsoleSkinRenderer.ResolvePalette(plat, settings);
        _skinLabel.Text = (!settings.Enable3dChassis || palette.DisplayName == "None")
            ? WindosLoc.T("SkinNoneLabel")
            : palette.DisplayName;

        var prof = settings.GetOverlayProfileForPlatform(plat);
        var activeBezel = WindosBezelCatalog.FindById(prof.GraphicBezelId);

        var vp = (activeBezel != null && prof.BezelAutoFitScreen)
            ? WindosBezelRenderer.ComputeViewport(w, h, natW, natH, activeBezel, prof, settings.ScaleMode)
            : WindosConsoleSkinRenderer.ComputeScreenViewport(w, h, natW, natH, plat, settings);
        _lastViewportRect = vp;
        int rot = prof.ScreenRect?.RotationDeg ?? 0;
        bool rotSwap = rot == 90 || rot == 270;
        double imgW = rotSwap ? vp.Height : vp.Width;
        double imgH = rotSwap ? vp.Width : vp.Height;
        double imgX = vp.X + (vp.Width - imgW) * 0.5;
        double imgY = vp.Y + (vp.Height - imgH) * 0.5;

        _lcdViewport.Width = imgW;
        _lcdViewport.Height = imgH;
        _lcdViewport.Margin = new Thickness(imgX, imgY, 0, 0);
        _lcdViewport.RenderTransformOrigin = new RelativePoint(0.5, 0.5, RelativeUnit.Relative);
        _lcdViewport.RenderTransform = rot != 0 ? new RotateTransform(rot) : null;
        _lcdViewport.InvalidateVisual();

        if (activeBezel != null)
        {
            _chassisImage.IsVisible = false;
            _bezelImage.IsVisible = true;
            string bezKey = $"{w}x{h}|{plat}|{activeBezel.Id}|{prof.BezelOpacity:0.00}|{prof.BezelAutoFitScreen}|{prof.BezelPortraitAutoAdapt}|{prof.ShowControlsDeck}|{vp.X},{vp.Y},{vp.Width},{vp.Height}";
            if (force || bezKey != _lastBezelKey)
            {
                _lastBezelKey = bezKey;
                _bezelImage.Source = WindosBezelRenderer.RenderBezelBitmap(w, h, vp, activeBezel, prof);
            }
        }
        else
        {
            _bezelImage.IsVisible = false;
            _lastBezelKey = string.Empty;
            bool hideSkin = WindosConsoleSkinRenderer.ShouldHideSkinForScreen(plat, settings);
            _chassisImage.IsVisible = !hideSkin;
            string skinKey = $"{w}x{h}|{plat}|{palette.DisplayName}|{settings.Enable3dChassis}|{settings.SkinNightDimming}|{hideSkin}|{vp.X},{vp.Y},{vp.Width},{vp.Height}";
            if (!hideSkin && (force || skinKey != _lastSkinKey || _lastSkinPlatform != plat))
            {
                _lastSkinKey = skinKey;
                _lastSkinPlatform = plat;
                _chassisImage.Source = WindosConsoleSkinRenderer.RenderChassisBitmap(w, h, vp, plat, palette, settings.SkinNightDimming);
            }
        }

        string ovKey = $"{w}x{h}|{plat}|{prof.OverlayLayout}|{prof.ButtonStyle}|{prof.Opacity:0.00}|{prof.Scale:0.00}|{prof.ShowControlsDeck}|{prof.ShowLR}|{prof.ShowQuickKeyboard}|{prof.SeparateABButtons}|{prof.AbSpacingPercent}|{vp.X},{vp.Y}";
        if (force || ovKey != _lastOverlayKey)
        {
            _lastOverlayKey = ovKey;
            _hitboxes = WindosOverlayRenderer.ComputeHitboxes(w, h, prof, plat);
            _specialHitboxes = WindosOverlayRenderer.ComputeSpecialHitboxes(w, h, prof, plat);
            RefreshOverlayBitmapOnly(_lastOverlayMask == uint.MaxValue ? 0 : _lastOverlayMask);
        }
        StormWindosUiState.Instance.Emulator.SetVrMode(settings.Depth3dMode);
    }

    private void RefreshOverlayBitmapOnly(uint pressedMask)
    {
        int w = (int)Math.Round(_stageHost.Bounds.Width);
        int h = (int)Math.Round(_stageHost.Bounds.Height);
        if (w < 64 || h < 64) return;

        var settings = StormWindosUiState.Instance.Settings;
        var plat = StormWindosUiState.Instance.Emulator.ActivePlatform;
        if (plat == WindosPlatform.None) plat = WindosPlatform.MsDos;
        var prof = settings.GetOverlayProfileForPlatform(plat);
        var vp = _lastViewportRect.Width > 0
            ? _lastViewportRect
            : new Rect(_lcdViewport.Margin.Left, _lcdViewport.Margin.Top, _lcdViewport.Width, _lcdViewport.Height);
        bool showTouch = settings.ShowTouchControls && !(settings.HideTouchOnGamepad && StormWindosUiState.Instance.Emulator.Gamepad.IsConnected);
        _overlayImage.IsVisible = showTouch && prof.ShowControlsDeck;
        _overlayImage.Source = WindosOverlayRenderer.RenderOverlayBitmap(w, h, vp, plat, prof, pressedMask);
    }

    private void ForwardViewportMouse(Point pt, PointerPointProperties props, int wheelDelta = 0)
    {
        var r = _lastViewportRect;
        if (r.Width < 2 || r.Height < 2) return;
        if (!r.Contains(pt) && !_isPointerDownOnOverlay) return;
        double nx = Math.Clamp((pt.X - r.X) / r.Width, 0.0, 1.0);
        double ny = Math.Clamp((pt.Y - r.Y) / r.Height, 0.0, 1.0);
        int absX = (int)Math.Round((nx * 2.0 - 1.0) * 32767.0);
        int absY = (int)Math.Round((ny * 2.0 - 1.0) * 32767.0);
        uint btns = 0;
        if (props.IsLeftButtonPressed) btns |= NativeCoreBindings.MouseLeft;
        if (props.IsRightButtonPressed) btns |= NativeCoreBindings.MouseRight;
        if (props.IsMiddleButtonPressed) btns |= NativeCoreBindings.MouseMiddle;
        StormWindosUiState.Instance.Emulator.SendMouseEvent(0, 0, absX, absY, true, btns, wheelDelta);
    }

    private uint _activeQuickRetroKey;

    private void OnOverlayPointerPressed(object? sender, PointerPressedEventArgs e)
    {
        Focus();
        var pos = e.GetPosition(_overlayImage);
        foreach (var sp in _specialHitboxes)
        {
            if (sp.Bounds.Contains(pos))
            {
                TriggerOverlaySpecialAction(sp);
                e.Handled = true;
                return;
            }
        }
        _isPointerDownOnOverlay = true;
        e.Pointer.Capture(_overlayImage);
        UpdatePointerHit(pos);
        ForwardViewportMouse(pos, e.GetCurrentPoint(_overlayImage).Properties);
    }

    private void TriggerOverlaySpecialAction(OverlaySpecialHitbox sp)
    {
        var emu = StormWindosUiState.Instance.Emulator;
        var settings = StormWindosUiState.Instance.Settings;
        switch (sp.Action)
        {
            case OverlaySpecialAction.CtrlAltDel:
                emu.SendSpecialKey(1);
                StormWindosUiState.Instance.NotifyStatus(Loc("StatusCtrlAltDel", "Sent Ctrl+Alt+Del", "Отправлено Ctrl+Alt+Del"));
                break;
            case OverlaySpecialAction.AltTab:
                emu.SendSpecialKey(2);
                break;
            case OverlaySpecialAction.WinKey:
                emu.SendSpecialKey(3);
                break;
            case OverlaySpecialAction.SwapDisk:
                emu.SwapDisk();
                StormWindosUiState.Instance.NotifyStatus(Loc("StatusDiskSwapped", "Swapped floppy / ISO disk", "Диск / ISO переключён"));
                break;
            case OverlaySpecialAction.VrCenter:
                emu.SetTilt(0f, 0f);
                emu.SetGyro(0f);
                StormWindosUiState.Instance.NotifyStatus(Loc("StatusVrCentered", "Forte VFX1 head tracking recentered", "Центровка Forte VFX1 VR сброшена"));
                break;
            case OverlaySpecialAction.VrToggle:
                ToggleVrStereoMode();
                break;
            case OverlaySpecialAction.QuickKey when sp.RetroKey != 0:
                _activeQuickRetroKey = sp.RetroKey;
                emu.SendRetroKey(sp.RetroKey, pressed: true);
                break;
        }
        AuroraTactileFeedbackService.Instance.PlayClick();
    }

    private void ToggleVrStereoMode()
    {
        var settings = StormWindosUiState.Instance.Settings;
        var emu = StormWindosUiState.Instance.Emulator;
        settings.Depth3dMode = settings.Depth3dMode == 3 ? 0 : 3;
        emu.SetVrMode(settings.Depth3dMode);
        StormWindosUiState.Instance.SaveSettings();
        InvalidateStageVisuals(force: true);
        StormWindosUiState.Instance.NotifyStatus(settings.Depth3dMode == 3
            ? Loc("StatusVrStereoOn", "VFX1 VR Stereo Mode: ON", "Режим VFX1 VR Стерео: ВКЛ")
            : Loc("StatusVrStereoOff", "VFX1 VR Stereo Mode: OFF", "Режим VFX1 VR Стерео: ВЫКЛ"));
    }

    private void OnOverlayPointerMoved(object? sender, PointerEventArgs e)
    {
        var pos = e.GetPosition(_overlayImage);
        if (_isPointerDownOnOverlay) UpdatePointerHit(pos);
        ForwardViewportMouse(pos, e.GetCurrentPoint(_overlayImage).Properties);
    }

    private void OnOverlayPointerReleased(object? sender, PointerReleasedEventArgs e)
    {
        if (_activeQuickRetroKey != 0)
        {
            StormWindosUiState.Instance.Emulator.SendRetroKey(_activeQuickRetroKey, pressed: false);
            _activeQuickRetroKey = 0;
        }
        if (e.Pointer.Captured == _overlayImage)
        {
            e.Pointer.Capture(null);
        }
        ReleaseOverlayButtons();
    }

    private void ReleaseOverlayButtons()
    {
        _isPointerDownOnOverlay = false;
        _pointerOverlayMask = 0;
        PushMasks();
    }

    private void UpdatePointerHit(Point p)
    {
        uint mask = 0;
        foreach (var hb in _hitboxes)
        {
            if (hb.Bounds.Contains(p)) mask |= (uint)hb.Key;
        }
        if (mask != _pointerOverlayMask)
        {
            _pointerOverlayMask = mask;
            PushMasks();
        }
    }

    private void PushMasks()
    {
        StormWindosUiState.Instance.Emulator.SetKeyboardMask(_keyboardMask);
        StormWindosUiState.Instance.Emulator.SetOverlayMask(_pointerOverlayMask);
    }

    private void OnViewKeyDown(object? sender, KeyEventArgs e)
    {
        var curSettings = StormWindosUiState.Instance.Settings;
        if (e.Key == Key.Escape || MatchesBinding(e.Key, curSettings.KeyBindings, "OpenMenu"))
        {
            TogglePauseMenu();
            e.Handled = true;
            return;
        }
        if (_pauseOverlay.IsVisible || e.Source is TextBox || TopLevel.GetTopLevel(this)?.FocusManager?.GetFocusedElement() is TextBox)
        {
            return;
        }
        var settings = StormWindosUiState.Instance.Settings;
        var emu = StormWindosUiState.Instance.Emulator;
        bool ctrl = (e.KeyModifiers & KeyModifiers.Control) != 0;
        bool alt = (e.KeyModifiers & KeyModifiers.Alt) != 0;
        bool shift = (e.KeyModifiers & KeyModifiers.Shift) != 0;

        if (e.Key == Key.Delete && ctrl && (alt || shift))
        {
            emu.SendSpecialKey(1);
            StormWindosUiState.Instance.NotifyStatus(Loc("StatusCtrlAltDel", "Sent Ctrl+Alt+Del", "Отправлено Ctrl+Alt+Del"));
            e.Handled = true;
            return;
        }
        if (e.Key == Key.F3 || MatchesBinding(e.Key, settings.KeyBindings, "ToggleFps"))
        {
            _showFpsHud = !_showFpsHud;
            _fpsHudOverlay.IsVisible = _showFpsHud;
            e.Handled = true;
            return;
        }
        if (e.Key == Key.F4 || (ctrl && e.Key == Key.V) || MatchesBinding(e.Key, settings.KeyBindings, "VrStereo"))
        {
            ToggleVrStereoMode();
            e.Handled = true;
            return;
        }
        if (MatchesBindingOrDefault(e.Key, settings.KeyBindings, "QuickSave", Key.F5))
        {
            PerformQuickSave(_activeSlot);
            StormWindosUiState.Instance.NotifyStatus(Loc("StatusSlotSaved", $"Saved Slot {_activeSlot + 1}", $"Сохранено в слот {_activeSlot + 1}"));
            e.Handled = true;
            return;
        }
        if (e.Key == Key.F6 || MatchesBinding(e.Key, settings.KeyBindings, "QuickSlotPrev"))
        {
            _activeSlot = (_activeSlot + WindosEmulatorSession.SavestateSlotCount - 1) % WindosEmulatorSession.SavestateSlotCount;
            StormWindosUiState.Instance.NotifyStatus(WindosLoc.Format("SlotNumberFmt", _activeSlot + 1));
            e.Handled = true;
            return;
        }
        if (e.Key == Key.F7 || MatchesBinding(e.Key, settings.KeyBindings, "QuickSlotNext"))
        {
            _activeSlot = (_activeSlot + 1) % WindosEmulatorSession.SavestateSlotCount;
            StormWindosUiState.Instance.NotifyStatus(WindosLoc.Format("SlotNumberFmt", _activeSlot + 1));
            e.Handled = true;
            return;
        }
        if (MatchesBindingOrDefault(e.Key, settings.KeyBindings, "QuickLoad", Key.F8))
        {
            PerformQuickLoad(_activeSlot);
            e.Handled = true;
            return;
        }
        if (e.Key == Key.F9 || MatchesBinding(e.Key, settings.KeyBindings, "Reset"))
        {
            emu.Reset();
            StormWindosUiState.Instance.NotifyStatus(Loc("StatusResetDone", "System reset", "Система перезагружена"));
            e.Handled = true;
            return;
        }
        if (e.Key == Key.F11 || MatchesBinding(e.Key, settings.KeyBindings, "Fullscreen"))
        {
            StormWindosUiState.Instance.RequestToggleFullscreen();
            e.Handled = true;
            return;
        }
        if (e.Key == Key.F12)
        {
            TakeScreenshot();
            e.Handled = true;
            return;
        }
        if (e.Key == Key.VolumeMute || MatchesBinding(e.Key, settings.KeyBindings, "MuteVolume") || (ctrl && e.Key == Key.M))
        {
            settings.AudioMuted = !settings.AudioMuted;
            emu.ApplySettings(settings, StormWindosUiState.Instance.RetroAchievements.IsHardcoreMode);
            StormWindosUiState.Instance.SaveSettings();
            StormWindosUiState.Instance.NotifyStatus(settings.AudioMuted
                ? Loc("StatusAudioMuted", "Audio muted", "Звук выключен")
                : Loc("StatusAudioUnmuted", "Audio unmuted", "Звук включён"));
            e.Handled = true;
            return;
        }
        if (e.Key == Key.VolumeUp || MatchesBinding(e.Key, settings.KeyBindings, "VolumeUp") || (ctrl && (e.Key == Key.OemPlus || e.Key == Key.Add)))
        {
            settings.AudioMuted = false;
            settings.MasterVolume = Math.Clamp(settings.MasterVolume + 0.1f, 0f, 2f);
            emu.ApplySettings(settings, StormWindosUiState.Instance.RetroAchievements.IsHardcoreMode);
            StormWindosUiState.Instance.SaveSettings();
            StormWindosUiState.Instance.NotifyStatus($"{Loc("StatusVolume", "Volume", "Громкость")}: {(int)Math.Round(settings.MasterVolume * 100)}%");
            e.Handled = true;
            return;
        }
        if (e.Key == Key.VolumeDown || MatchesBinding(e.Key, settings.KeyBindings, "VolumeDown") || (ctrl && (e.Key == Key.OemMinus || e.Key == Key.Subtract)))
        {
            settings.MasterVolume = Math.Clamp(settings.MasterVolume - 0.1f, 0f, 2f);
            emu.ApplySettings(settings, StormWindosUiState.Instance.RetroAchievements.IsHardcoreMode);
            StormWindosUiState.Instance.SaveSettings();
            StormWindosUiState.Instance.NotifyStatus($"{Loc("StatusVolume", "Volume", "Громкость")}: {(int)Math.Round(settings.MasterVolume * 100)}%");
            e.Handled = true;
            return;
        }

        if (MatchesBinding(e.Key, settings.KeyBindings, "HoldFastForward"))
        {
            if (!emu.IsFastForward)
            {
                emu.SetFastForward(true, settings.FastForwardMultiplier);
                UpdateFastForwardLabel();
            }
            e.Handled = true;
            return;
        }
        if (MatchesBinding(e.Key, settings.KeyBindings, "FastForward"))
        {
            bool toggleMode = string.Equals(settings.FastForwardMode, "toggle", StringComparison.OrdinalIgnoreCase);
            bool next = toggleMode ? !emu.IsFastForward : true;
            if (emu.IsFastForward != next)
            {
                emu.SetFastForward(next, next ? settings.FastForwardMultiplier : 1.0f);
                UpdateFastForwardLabel();
            }
            e.Handled = true;
            return;
        }
        if (MatchesBinding(e.Key, settings.KeyBindings, "Rewind"))
        {
            PerformRewind();
            e.Handled = true;
            return;
        }

        uint rk = MapAvaloniaKeyToRetroK(e.Key);
        if (rk != 0)
        {
            StormWindosUiState.Instance.Emulator.SendRetroKey(rk, pressed: true);
        }

        uint bit = MapKeyToMask(e.Key, settings.KeyBindings);
        if (bit != 0)
        {
            _keyboardMask |= bit;
            PushMasks();
            e.Handled = true;
        }
        else if (rk != 0)
        {
            e.Handled = true;
        }
    }

    private void OnViewKeyUp(object? sender, KeyEventArgs e)
    {
        if (_pauseOverlay.IsVisible || e.Source is TextBox || TopLevel.GetTopLevel(this)?.FocusManager?.GetFocusedElement() is TextBox)
        {
            return;
        }
        var settings = StormWindosUiState.Instance.Settings;
        if (MatchesBinding(e.Key, settings.KeyBindings, "HoldFastForward") ||
            (MatchesBinding(e.Key, settings.KeyBindings, "FastForward") && !string.Equals(settings.FastForwardMode, "toggle", StringComparison.OrdinalIgnoreCase)))
        {
            StormWindosUiState.Instance.Emulator.SetFastForward(false, 1.0f);
            UpdateFastForwardLabel();
            e.Handled = true;
            return;
        }

        uint rk = MapAvaloniaKeyToRetroK(e.Key);
        if (rk != 0)
        {
            StormWindosUiState.Instance.Emulator.SendRetroKey(rk, pressed: false);
        }

        uint bit = MapKeyToMask(e.Key, settings.KeyBindings);
        if (bit != 0)
        {
            _keyboardMask &= ~bit;
            PushMasks();
            e.Handled = true;
        }
        else if (rk != 0)
        {
            e.Handled = true;
        }
    }

    private static uint MapAvaloniaKeyToRetroK(Key key) => key switch
    {
        Key.Back => 8, Key.Tab => 9, Key.Return => 13, Key.Escape => 27, Key.Space => 32,
        >= Key.A and <= Key.Z => (uint)(97 + (key - Key.A)),
        >= Key.D0 and <= Key.D9 => (uint)(48 + (key - Key.D0)),
        >= Key.NumPad0 and <= Key.NumPad9 => (uint)(256 + (key - Key.NumPad0)),
        >= Key.F1 and <= Key.F12 => (uint)(282 + (key - Key.F1)),
        Key.Up => 273, Key.Down => 274, Key.Right => 275, Key.Left => 276,
        Key.Insert => 277, Key.Home => 278, Key.End => 279, Key.PageUp => 280, Key.PageDown => 281,
        Key.Delete => 127,
        Key.RightShift => 303, Key.LeftShift => 304,
        Key.RightCtrl => 305, Key.LeftCtrl => 306,
        Key.RightAlt => 307, Key.LeftAlt => 308,
        Key.OemMinus => 45, Key.OemPlus => 61, Key.OemOpenBrackets => 91, Key.OemCloseBrackets => 93,
        Key.OemSemicolon => 59, Key.OemQuotes => 39, Key.OemComma => 44, Key.OemPeriod => 46, Key.OemQuestion => 47,
        Key.OemPipe => 92, Key.OemTilde => 96,
        _ => 0,
    };

    private static bool MatchesBinding(Key key, Dictionary<string, string> map, string action)
    {
        return map.TryGetValue(action, out string? name) &&
               Enum.TryParse<Key>(name, true, out var parsed) &&
               parsed == key;
    }

    private static bool MatchesBindingOrDefault(Key key, Dictionary<string, string> map, string action, Key fallback)
    {
        if (map.TryGetValue(action, out string? name) && Enum.TryParse<Key>(name, true, out var parsed))
        {
            return parsed == key;
        }
        return key == fallback;
    }

    private static uint MapKeyToMask(Key key, Dictionary<string, string> map)
    {
        if (MatchesBinding(key, map, "Up")) return (uint)StormKeyMask.Up;
        if (MatchesBinding(key, map, "Down")) return (uint)StormKeyMask.Down;
        if (MatchesBinding(key, map, "Left")) return (uint)StormKeyMask.Left;
        if (MatchesBinding(key, map, "Right")) return (uint)StormKeyMask.Right;
        if (MatchesBinding(key, map, "A")) return (uint)StormKeyMask.A;
        if (MatchesBinding(key, map, "B")) return (uint)StormKeyMask.B;
        if (MatchesBinding(key, map, "L")) return (uint)StormKeyMask.L;
        if (MatchesBinding(key, map, "R")) return (uint)StormKeyMask.R;
        if (MatchesBinding(key, map, "Start")) return (uint)StormKeyMask.Start;
        if (MatchesBinding(key, map, "Select")) return (uint)StormKeyMask.Select;
        return 0;
    }

    private void CyclePlatformSkin()
    {
        var s = StormWindosUiState.Instance.Settings;
        var plat = StormWindosUiState.Instance.Emulator.ActivePlatform;
        var cur = s.GetSkinForPlatform(plat);
        var values = Enum.GetValues<WindosHardwareSkin>();
        int idx = Array.IndexOf(values, cur);
        s.SetSkinForPlatform(plat, values[(idx + 1) % values.Length]);
        StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        Focus();
    }

    private void ToggleControlsDeck()
    {
        var plat = StormWindosUiState.Instance.Emulator.ActivePlatform;
        if (plat == WindosPlatform.None) plat = WindosPlatform.MsDos;
        var prof = StormWindosUiState.Instance.Settings.GetOverlayProfileForPlatform(plat);
        prof.ShowControlsDeck = !prof.ShowControlsDeck;
        StormWindosUiState.Instance.NotifySkinOrOverlayChanged();
        Focus();
    }

    private void SetFastForwardActive(bool active)
    {
        var emu = StormWindosUiState.Instance.Emulator;
        float mult = StormWindosUiState.Instance.Settings.FastForwardMultiplier;
        emu.SetFastForward(active, mult);
        UpdateFastForwardLabel();
        Focus();
    }

    private void SetRewindActive(bool active)
    {
        var emu = StormWindosUiState.Instance.Emulator;
        if (active)
        {
            if (emu.IsHardcoreMode ||
                !StormWindosUiState.Instance.RetroAchievements.IsFeatureAllowedInCurrentMode("rewind"))
            {
                emu.SetRewind(false);
                StormWindosUiState.Instance.NotifyStatus(WindosLoc.T("CoreRewindHardcoreBlocked"));
                UpdateFastForwardLabel();
                return;
            }
            if (!emu.SetRewind(true))
            {
                StormWindosUiState.Instance.NotifyStatus(WindosLoc.T("HudRewindBtn"));
            }
        }
        else
        {
            emu.SetRewind(false);
        }
        UpdateFastForwardLabel();
        Focus();
    }

    private void ToggleFastForward() => SetFastForwardActive(!StormWindosUiState.Instance.Emulator.IsFastForward);

    private void TogglePauseMenu() => SetPauseOverlay(!_pauseOverlay.IsVisible);

    private void SetPauseOverlay(bool open)
    {
        _pauseOverlay.IsVisible = open;
        if (open)
        {
            _keyboardMask = 0;
            _pointerOverlayMask = 0;
            PushMasks();
            StormWindosUiState.Instance.Emulator.SetRewind(false);
            _speedRadialOverlay.IsVisible = false;
            UpdateSpeedHotkeyGlows();
        }
        StormWindosUiState.Instance.SetPaused(open);
        if (open)
        {
            _fgLoopActive = false;
            _pauseOverlay.RefreshOnOpen();
        }
        else
        {
            EnsureFrameGenLoop();
            Focus();
        }
    }

    private void PerformQuickSave(int slot)
    {
        _activeSlot = slot;
        var emu = StormWindosUiState.Instance.Emulator;
        if (emu.SaveState(slot))
        {
            byte[] snap = [];
            emu.CopyCurrentFrameBgra(ref snap, out int w, out int h);
            if (snap.Length > 0)
            {
                string thumbPath = StormWindosPaths.GetSaveStateThumbnailPath(emu.ActiveRomKey, slot);
                BitmapHelper.SaveBgraPng(snap, w, h, thumbPath);
            }
            AuroraTactileFeedbackService.Instance.PlayAchievementChime();
        }
    }

    private void PerformQuickLoad(int slot)
    {
        if (StormWindosUiState.Instance.Emulator.IsHardcoreMode ||
            !StormWindosUiState.Instance.RetroAchievements.IsFeatureAllowedInCurrentMode("loadstate"))
        {
            StormWindosUiState.Instance.NotifyStatus(WindosLoc.T("CoreLoadHardcoreBlocked"));
            return;
        }
        _activeSlot = slot;
        if (StormWindosUiState.Instance.Emulator.LoadState(slot))
        {
            PushFrameToViewport();
            if (_pauseOverlay.IsVisible)
            {
                SetPauseOverlay(false);
            }
            AuroraTactileFeedbackService.Instance.PlayClick();
        }
    }

    private void PerformRewind()
    {
        if (StormWindosUiState.Instance.Emulator.IsHardcoreMode ||
            !StormWindosUiState.Instance.RetroAchievements.IsFeatureAllowedInCurrentMode("rewind"))
        {
            StormWindosUiState.Instance.NotifyStatus(WindosLoc.T("CoreRewindHardcoreBlocked"));
            return;
        }
        if (StormWindosUiState.Instance.Emulator.RewindStep())
        {
            PushFrameToViewport();
            StormWindosUiState.Instance.NotifyStatus(WindosLoc.T("HudRewindDone"));
        }
    }

    private void TakeScreenshot()
    {
        try
        {
            byte[] snap = [];
            int bytes = StormWindosUiState.Instance.Emulator.CopyCurrentFrameBgra(ref snap, out int w, out int h);
            if (bytes <= 0) return;
            string key = StormWindosPaths.SanitizeFileKey(StormWindosUiState.Instance.Emulator.ActiveRomKey);
            string file = Path.Combine(StormWindosPaths.ScreenshotsDirectory, $"{key}_{DateTime.Now:yyyyMMdd_HHmmss}.png");
            BitmapHelper.SaveBgraPng(snap, w, h, file);
            AuroraTactileFeedbackService.Instance.PlayAchievementChime();
            StormWindosUiState.Instance.NotifyStatus(WindosLoc.Format("HudScreenshotSavedFmt", Path.GetFileName(file)));
        }
        catch (Exception ex)
        {
            StormWindosUiState.Instance.NotifyStatus(WindosLoc.Format("HudScreenshotErrFmt", ex.Message));
        }
    }

    private static (TextBlock Label, Button Btn) CreateHudPill(AuroraIconKind icon, string text, Color accent, Action onClick)
    {
        var btn = new Button
        {
            Height = 28,
            Margin = new Thickness(0, 2, 6, 2),
            Padding = new Thickness(8, 2),
            Background = new SolidColorBrush(Color.FromArgb(40, accent.R, accent.G, accent.B)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(100, accent.R, accent.G, accent.B)),
            BorderThickness = new Thickness(1),
            CornerRadius = new CornerRadius(7),
            Cursor = new Cursor(StandardCursorType.Hand),
            VerticalAlignment = VerticalAlignment.Center
        };
        ToolTip.SetTip(btn, text);
        var s = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 5, VerticalAlignment = VerticalAlignment.Center };
        s.Children.Add(new AuroraVectorIcon { Kind = icon, Size = 13, VerticalAlignment = VerticalAlignment.Center });
        var tb = new TextBlock { Text = text, FontSize = 11, FontWeight = FontWeight.Medium, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center };
        s.Children.Add(tb);
        btn.Content = s;
        btn.Click += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            onClick();
        };
        return (tb, btn);
    }
}
