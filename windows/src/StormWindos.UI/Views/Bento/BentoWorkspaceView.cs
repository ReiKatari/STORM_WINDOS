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
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Services;
using Storm.AuroraFluid.Kit.Themes;
using StormWindos.Core.Library;
using StormWindos.Core.Configuration;
using StormWindos.Core.Localization;
using StormWindos.Core.Native;
using StormWindos.UI.Common;

namespace StormWindos.UI.Views.Bento;

public class BentoWorkspaceView : Grid
{
    private readonly StackPanel _chipsPanel;
    private readonly WrapPanel _subChipsPanel;
    private readonly WrapPanel _modChipsPanel;
    private readonly WrapPanel _romsWrapPanel;
    private readonly ScrollViewer _workspaceScroll;
    private readonly StackPanel _workspaceStack;
    private readonly CollectorTableView _collectorTable;
    private readonly BentoHeroCard _heroCard;
    private readonly BentoHardwareCard _hwCard;
    private readonly Border _viewToggleBtn;
    private readonly TextBlock _viewToggleLabel;
    private readonly Border _scanBtn;
    private readonly TextBlock _scanLabel;
    private readonly Border _sgwUpdatesBanner;
    private readonly TextBlock _sgwUpdatesBannerText;
    private readonly TextBlock _sgwUpdatesOpenLabel;
    private readonly Border _quickJumpRail;
    private readonly StackPanel _quickJumpStack;
    private readonly Border _quickJumpBubble;
    private readonly TextBlock _quickJumpBubbleText;
    private readonly List<(string Bucket, BentoRomCard FirstCard, Border ItemBorder, TextBlock ItemLabel)> _quickJumpItems = [];
    private enum ChipKind
    {
        All,
        Family,
        Exo,
        Favorites,
        WithAchievements,
    }

    private readonly List<(ChipKind Kind, string? GroupKey, Color Accent, Border Chip, TextBlock Label)> _chips = [];
    private readonly List<(WindosPlatform Platform, Color Accent, Border Chip, TextBlock Label)> _subChips = [];
    private string _lastSubChipsGroup = string.Empty;
    private readonly List<(string ModFilter, Border Chip, TextBlock Label)> _modChips = [];
    private string _lastModChipsKey = string.Empty;
    private DispatcherTimer? _smoothScrollTimer;
    private double _scrollStartY;
    private double _scrollTargetY;
    private long _scrollStartTick;
    private bool _isDraggingRail;
    private int _activeRailIndex = -1;

    public BentoWorkspaceView()
    {
        Margin = new Thickness(16, 0, 16, 0);
        RowDefinitions = new RowDefinitions("Auto,Auto,Auto,*");

        var controlsBar = new Grid
        {
            Margin = new Thickness(0, 8, 0, 6),
            ColumnDefinitions = new ColumnDefinitions("*,Auto"),
            ColumnSpacing = 8
        };

        _chipsPanel = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 6,
            VerticalAlignment = VerticalAlignment.Center
        };
        AddChip(ChipKind.All, null, AuroraIconKind.FilterFunnel, WindosLoc.T("FilterAll"), Color.Parse("#38BDF8"));
        AddChip(ChipKind.Family, "pc", AuroraIconKind.RomCartridge, WindosUiLoc.T("FilterFamilyPc"), Color.Parse("#F59E0B"));
        AddChip(ChipKind.Family, "windows", AuroraIconKind.DetachWindow, WindosUiLoc.T("FilterFamilyWindows"), Color.Parse("#0EA5E9"));
        AddChip(ChipKind.Family, "msx", AuroraIconKind.SoftwareCpu, WindosUiLoc.T("FilterFamilyMsx"), Color.Parse("#6366F1"));
        AddChip(ChipKind.Family, "soviet", AuroraIconKind.TurnipDriver, WindosUiLoc.T("FilterFamilySoviet"), Color.Parse("#EF4444"));
        AddChip(ChipKind.Exo, null, AuroraIconKind.FolderVault, WindosUiLoc.T("FilterExo"), Color.Parse("#8B5CF6"));
        AddChip(ChipKind.Favorites, null, AuroraIconKind.StarFavorite, WindosLoc.T("FilterFavorites"), Color.Parse("#F43F5E"));
        AddChip(ChipKind.WithAchievements, null, AuroraIconKind.TrophyCrown, WindosUiLoc.T("FilterWithAchievements"), Color.Parse("#06B6D4"));

        var chipsScroller = new ScrollViewer
        {
            HorizontalScrollBarVisibility = ScrollBarVisibility.Auto,
            VerticalScrollBarVisibility = ScrollBarVisibility.Disabled,
            VerticalAlignment = VerticalAlignment.Center,
            Content = _chipsPanel
        };
        controlsBar.Children.Add(chipsScroller);

        var rightStack = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8, VerticalAlignment = VerticalAlignment.Center };
        (_viewToggleBtn, _viewToggleLabel) = CreateActionButton(AuroraIconKind.LibraryGrid, WindosLoc.T("ViewTable"), () =>
        {
            var next = StormWindosUiState.Instance.ActiveViewMode == GbcaViewMode.BentoCards
                ? GbcaViewMode.CollectorTable
                : GbcaViewMode.BentoCards;
            StormWindosUiState.Instance.SetViewMode(next);
        });
        (_scanBtn, _scanLabel) = CreateActionButton(AuroraIconKind.FolderVault, WindosLoc.T("BtnAddFolder"), async () => await PickAndScanFolderAsync());
        rightStack.Children.Add(_viewToggleBtn);
        rightStack.Children.Add(_scanBtn);
        controlsBar.Children.Add(rightStack);
        Grid.SetColumn(rightStack, 1);

        Children.Add(controlsBar);
        Grid.SetRow(controlsBar, 0);

        _subChipsPanel = new WrapPanel
        {
            Orientation = Orientation.Horizontal,
            VerticalAlignment = VerticalAlignment.Center,
            Margin = new Thickness(0, 0, 0, 4),
            IsVisible = false
        };
        Children.Add(_subChipsPanel);
        Grid.SetRow(_subChipsPanel, 1);

        _modChipsPanel = new WrapPanel
        {
            Orientation = Orientation.Horizontal,
            VerticalAlignment = VerticalAlignment.Center,
            Margin = new Thickness(0, 0, 0, 4),
            IsVisible = false
        };
        Children.Add(_modChipsPanel);
        Grid.SetRow(_modChipsPanel, 2);

        var topBento = new Grid
        {
            Margin = new Thickness(0, 0, 0, 10),
            ColumnDefinitions = new ColumnDefinitions("*,330"),
            RowDefinitions = new RowDefinitions("Auto")
        };
        _heroCard = new BentoHeroCard();
        _hwCard = new BentoHardwareCard();
        topBento.Children.Add(_heroCard);
        topBento.Children.Add(_hwCard);
        Grid.SetColumn(_hwCard, 1);

        _romsWrapPanel = new WrapPanel { Orientation = Orientation.Horizontal, HorizontalAlignment = HorizontalAlignment.Left };
        _collectorTable = new CollectorTableView { IsVisible = false, MinHeight = 340 };

        _sgwUpdatesBannerText = new TextBlock
        {
            FontSize = 12,
            FontWeight = FontWeight.SemiBold,
            VerticalAlignment = VerticalAlignment.Center,
            TextWrapping = TextWrapping.Wrap
        };
        _sgwUpdatesOpenLabel = new TextBlock
        {
            Text = WindosLoc.T("CatalogBannerOpenUpdates"),
            FontSize = 11.5,
            FontWeight = FontWeight.Bold,
            Foreground = Brushes.White,
            VerticalAlignment = VerticalAlignment.Center
        };
        var openUpdatesBtn = new Border
        {
            Padding = new Thickness(12, 5),
            CornerRadius = new CornerRadius(8),
            Background = new SolidColorBrush(Color.Parse("#10B981")),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = _sgwUpdatesOpenLabel
        };
        openUpdatesBtn.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            StormWindosUiState.Instance.RequestCatalogUpdates();
        };
        var bannerGrid = new Grid
        {
            ColumnDefinitions = new ColumnDefinitions("Auto,*,Auto"),
            ColumnSpacing = 10
        };
        bannerGrid.Children.Add(new AuroraVectorIcon
        {
            Kind = AuroraIconKind.UpdateRocket,
            Size = 18,
            CustomColorOverride = new SolidColorBrush(Color.Parse("#10B981")),
            VerticalAlignment = VerticalAlignment.Center
        });
        bannerGrid.Children.Add(_sgwUpdatesBannerText);
        Grid.SetColumn(_sgwUpdatesBannerText, 1);
        bannerGrid.Children.Add(openUpdatesBtn);
        Grid.SetColumn(openUpdatesBtn, 2);
        _sgwUpdatesBanner = new Border
        {
            IsVisible = false,
            Margin = new Thickness(0, 0, 0, 8),
            Padding = new Thickness(12, 8),
            CornerRadius = new CornerRadius(10),
            Background = new SolidColorBrush(Color.FromArgb(28, 16, 185, 129)),
            BorderBrush = new SolidColorBrush(Color.Parse("#10B981")),
            BorderThickness = new Thickness(1),
            Child = bannerGrid
        };

        _workspaceStack = new StackPanel { Spacing = 4 };
        _workspaceStack.Children.Add(_sgwUpdatesBanner);
        _workspaceStack.Children.Add(topBento);
        _workspaceStack.Children.Add(_romsWrapPanel);
        _workspaceStack.Children.Add(_collectorTable);

        _workspaceScroll = new ScrollViewer
        {
            Padding = new Thickness(0, 0, 10, 12),
            HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled,
            VerticalScrollBarVisibility = ScrollBarVisibility.Auto,
            Content = _workspaceStack
        };

        _quickJumpStack = new StackPanel
        {
            Orientation = Orientation.Vertical,
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center
        };
        _quickJumpRail = new Border
        {
            IsVisible = false,
            Width = 24,
            Margin = new Thickness(4, 6, 0, 10),
            Padding = new Thickness(2, 6),
            CornerRadius = new CornerRadius(12),
            BorderThickness = new Thickness(1),
            HorizontalAlignment = HorizontalAlignment.Right,
            VerticalAlignment = VerticalAlignment.Center,
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = _quickJumpStack
        };
        _quickJumpRail.PointerPressed += OnQuickJumpPointerPressed;
        _quickJumpRail.PointerMoved += OnQuickJumpPointerMoved;
        _quickJumpRail.PointerReleased += OnQuickJumpPointerReleased;
        _quickJumpRail.PointerCaptureLost += (_, _) => EndRailDrag();

        _quickJumpBubbleText = new TextBlock
        {
            FontSize = 16,
            FontWeight = FontWeight.Black,
            Foreground = Brushes.White,
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center,
            TextAlignment = TextAlignment.Center
        };
        _quickJumpBubble = new Border
        {
            IsVisible = false,
            IsHitTestVisible = false,
            Width = 38,
            Height = 38,
            CornerRadius = new CornerRadius(12),
            Margin = new Thickness(0, 0, 32, 0),
            HorizontalAlignment = HorizontalAlignment.Right,
            VerticalAlignment = VerticalAlignment.Center,
            Child = _quickJumpBubbleText
        };

        var workspaceBodyGrid = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto") };
        workspaceBodyGrid.Children.Add(_workspaceScroll);
        workspaceBodyGrid.Children.Add(_quickJumpBubble);
        workspaceBodyGrid.Children.Add(_quickJumpRail);
        Grid.SetColumn(_quickJumpRail, 1);

        Children.Add(workspaceBodyGrid);
        Grid.SetRow(workspaceBodyGrid, 3);

        PropertyChanged += (_, ch) =>
        {
            if (ch.Property == BoundsProperty && Bounds.Width > 0)
            {
                bool stacked = Bounds.Width < 880;
                if (stacked)
                {
                    topBento.ColumnDefinitions = new ColumnDefinitions("*");
                    topBento.RowDefinitions = new RowDefinitions("Auto,Auto");
                    Grid.SetColumn(_hwCard, 0);
                    Grid.SetRow(_hwCard, 1);
                    _heroCard.Margin = new Thickness(0, 0, 0, 8);
                }
                else
                {
                    topBento.ColumnDefinitions = new ColumnDefinitions("*,330");
                    topBento.RowDefinitions = new RowDefinitions("Auto");
                    Grid.SetColumn(_hwCard, 1);
                    Grid.SetRow(_hwCard, 0);
                    _heroCard.Margin = new Thickness(0, 0, 8, 8);
                }
                double reserve = stacked ? 68 : 250;
                _collectorTable.Height = Math.Max(340, Bounds.Height - reserve);
                UpdateQuickJumpLayoutDensity();
            }
        };

        StormWindosUiState.Instance.Library.LibraryChanged += () => Dispatcher.UIThread.Post(RefreshGrid);
        StormWindosUiState.Instance.FilterChanged += RefreshGrid;
        StormWindosUiState.Instance.SettingsSaved += RefreshGrid;
        StormWindosUiState.Instance.EmulationStopped += RefreshGrid;
        StormWindosUiState.Instance.StateChanged += RefreshGrid;
        StormWindosUiState.Instance.RomUpdatesChanged += () => Dispatcher.UIThread.Post(RefreshUpdateBanner);
        StormWindosUiState.Instance.RomSelected += UpdateSelectionVisual;
        WindosLoc.LanguageChanged += _ => Dispatcher.UIThread.Post(ApplyLocalization);
        StormThemeBrushes.BindTheme(this, () =>
        {
            UpdateChipStyles();
            UpdateActionButtonBrushes();
            RefreshUpdateBanner();
            RefreshGrid();
        });

        UpdateChipStyles();
        UpdateActionButtonBrushes();
        RefreshUpdateBanner();
        RefreshGrid();
    }

    private void ApplyLocalization()
    {
        foreach (var item in _chips)
        {
            item.Label.Text = item.Kind switch
            {
                ChipKind.All => WindosLoc.T("FilterAll"),
                ChipKind.Family => item.GroupKey switch
                {
                    "pc" => WindosUiLoc.T("FilterFamilyPc"),
                    "windows" => WindosUiLoc.T("FilterFamilyWindows"),
                    "msx" => WindosUiLoc.T("FilterFamilyMsx"),
                    "soviet" => WindosUiLoc.T("FilterFamilySoviet"),
                    _ => item.Label.Text
                },
                ChipKind.Exo => WindosUiLoc.T("FilterExo"),
                ChipKind.Favorites => WindosLoc.T("FilterFavorites"),
                ChipKind.WithAchievements => WindosUiLoc.T("FilterWithAchievements"),
                _ => item.Label.Text
            };
        }
        _scanLabel.Text = WindosLoc.T("BtnAddFolder");
        bool isTable = StormWindosUiState.Instance.ActiveViewMode == GbcaViewMode.CollectorTable;
        _viewToggleLabel.Text = isTable ? WindosLoc.T("ViewGrid") : WindosLoc.T("ViewTable");
        RefreshUpdateBanner();
        _heroCard.ApplyLocalization();
        _hwCard.ApplyLocalization();
        _collectorTable.ApplyLocalization();
        RefreshGrid();
    }

    private void AddChip(ChipKind kind, string? groupKey, AuroraIconKind icon, string label, Color accent)
    {
        var chip = new Border
        {
            Height = 28,
            Padding = new Thickness(9, 3),
            CornerRadius = new CornerRadius(14),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand)
        };
        var stack = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 5, VerticalAlignment = VerticalAlignment.Center };
        stack.Children.Add(new AuroraVectorIcon { Kind = icon, Size = 13, VerticalAlignment = VerticalAlignment.Center });
        var tb = new TextBlock { Text = label, FontSize = 11, FontWeight = FontWeight.SemiBold, VerticalAlignment = VerticalAlignment.Center };
        stack.Children.Add(tb);
        chip.Child = stack;

        chip.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            var state = StormWindosUiState.Instance;
            switch (kind)
            {
                case ChipKind.All:
                    state.SetPlatformFilter(null, favoritesOnly: false, exoOnly: false, withAchievementsOnly: false, platformGroup: null);
                    break;
                case ChipKind.Family:
                    state.SetPlatformGroupFilter(groupKey);
                    break;
                case ChipKind.Exo:
                    state.ToggleExoFilter();
                    break;
                case ChipKind.Favorites:
                    state.SetPlatformFilter(
                        state.ActivePlatformFilter,
                        favoritesOnly: !state.IsFavoritesFilterActive,
                        exoOnly: state.IsExoFilterActive,
                        withAchievementsOnly: state.IsWithAchievementsFilterActive,
                        platformGroup: state.ActivePlatformGroupFilter);
                    break;
                case ChipKind.WithAchievements:
                    state.ToggleWithAchievementsFilter();
                    break;
            }
            RebuildSubChipsIfNeeded();
            UpdateChipStyles();
        };

        _chipsPanel.Children.Add(chip);
        _chips.Add((kind, groupKey, accent, chip, tb));
    }

    private void RebuildSubChipsIfNeeded()
    {
        var state = StormWindosUiState.Instance;
        string group = state.ActivePlatformGroupFilter ?? string.Empty;
        if (string.Equals(group, _lastSubChipsGroup, StringComparison.Ordinal))
        {
            return;
        }
        _lastSubChipsGroup = group;
        _subChipsPanel.Children.Clear();
        _subChips.Clear();

        if (string.IsNullOrWhiteSpace(group))
        {
            _subChipsPanel.IsVisible = false;
            return;
        }

        var systems = WindosUiLoc.AllPlatforms
            .Where(d => string.Equals(d.GroupKey, group, StringComparison.OrdinalIgnoreCase))
            .ToList();
        if (systems.Count == 0)
        {
            _subChipsPanel.IsVisible = false;
            return;
        }

        _subChipsPanel.IsVisible = true;
        foreach (var desc in systems)
        {
            var captured = desc.Platform;
            var accent = StormWindosUiState.GetPlatformBadgeColor(captured);
            var chip = new Border
            {
                Height = 26,
                Padding = new Thickness(9, 2),
                Margin = new Thickness(0, 0, 6, 4),
                CornerRadius = new CornerRadius(13),
                BorderThickness = new Thickness(1),
                Cursor = new Cursor(StandardCursorType.Hand)
            };
            var tb = new TextBlock
            {
                Text = desc.DisplayName,
                FontSize = 10.5,
                FontWeight = FontWeight.SemiBold,
                VerticalAlignment = VerticalAlignment.Center
            };
            chip.Child = tb;
            chip.PointerPressed += (_, _) =>
            {
                AuroraTactileFeedbackService.Instance.PlayClick();
                var st = StormWindosUiState.Instance;
                st.SetPlatformFilter(
                    st.ActivePlatformFilter == captured ? null : captured,
                    favoritesOnly: st.IsFavoritesFilterActive,
                    exoOnly: st.IsExoFilterActive,
                    withAchievementsOnly: st.IsWithAchievementsFilterActive,
                    platformGroup: group);
                UpdateChipStyles();
            };
            _subChipsPanel.Children.Add(chip);
            _subChips.Add((captured, accent, chip, tb));
        }
    }

    private void UpdateChipStyles()
    {
        var state = StormWindosUiState.Instance;
        string? activeMod = state.ActiveModFilter;
        foreach (var item in _chips)
        {
            bool sel = item.Kind switch
            {
                ChipKind.All => string.IsNullOrWhiteSpace(state.ActivePlatformGroupFilter) &&
                                state.ActivePlatformFilter == null &&
                                !state.IsFavoritesFilterActive &&
                                !state.IsExoFilterActive &&
                                !state.IsWithAchievementsFilterActive &&
                                string.IsNullOrEmpty(activeMod),
                ChipKind.Family => string.Equals(state.ActivePlatformGroupFilter, item.GroupKey, StringComparison.OrdinalIgnoreCase),
                ChipKind.Exo => state.IsExoFilterActive,
                ChipKind.Favorites => state.IsFavoritesFilterActive,
                ChipKind.WithAchievements => state.IsWithAchievementsFilterActive,
                _ => false
            };
            item.Chip.Background = sel
                ? new SolidColorBrush(Color.FromArgb(80, item.Accent.R, item.Accent.G, item.Accent.B))
                : StormThemeBrushes.RowSurface;
            item.Chip.BorderBrush = sel
                ? new SolidColorBrush(item.Accent)
                : StormThemeBrushes.SubtleBorder;
            item.Label.Foreground = sel ? StormThemeBrushes.PrimaryText : StormThemeBrushes.BodyText;
        }

        foreach (var sub in _subChips)
        {
            bool sel = state.ActivePlatformFilter == sub.Platform;
            sub.Chip.Background = sel
                ? new SolidColorBrush(Color.FromArgb(85, sub.Accent.R, sub.Accent.G, sub.Accent.B))
                : StormThemeBrushes.RowSurface;
            sub.Chip.BorderBrush = sel
                ? new SolidColorBrush(sub.Accent)
                : new SolidColorBrush(Color.FromArgb(95, sub.Accent.R, sub.Accent.G, sub.Accent.B));
            sub.Label.Foreground = sel ? StormThemeBrushes.PrimaryText : StormThemeBrushes.BodyText;
        }

        foreach (var item in _modChips)
        {
            bool sel = string.Equals(item.ModFilter, activeMod, StringComparison.OrdinalIgnoreCase);
            bool isRus = item.ModFilter == RomModTagExtractor.AnyModSentinel || RomModTagExtractor.IsRussianModTag(item.ModFilter);
            Color modAccent = isRus ? Color.Parse("#10B981") : Color.Parse("#F59E0B");
            item.Label.Foreground = sel ? StormThemeBrushes.PrimaryText : StormThemeBrushes.BodyText;
            item.Chip.Background = sel
                ? new SolidColorBrush(Color.FromArgb(80, modAccent.R, modAccent.G, modAccent.B))
                : StormThemeBrushes.RowSurface;
            item.Chip.BorderBrush = sel
                ? new SolidColorBrush(modAccent)
                : new SolidColorBrush(Color.FromArgb(100, modAccent.R, modAccent.G, modAccent.B));
        }
    }

    private void RebuildModChipsIfNeeded()
    {
        var (totalModCount, options) = StormWindosUiState.Instance.GetAvailableModOptions();
        string key = $"{WindosLoc.CurrentLanguage}|{totalModCount}|{string.Join(",", options.Select(o => $"{o.Tag}:{o.Count}"))}";
        if (key == _lastModChipsKey) return;
        _lastModChipsKey = key;

        _modChipsPanel.Children.Clear();
        _modChips.Clear();

        if (options.Count == 0)
        {
            _modChipsPanel.IsVisible = false;
            return;
        }

        _modChipsPanel.IsVisible = true;
        AddModChip(RomModTagExtractor.AnyModSentinel, $"{WindosLoc.T("ModFilterAll")} ({totalModCount})");
        foreach (var (tag, count) in options)
        {
            AddModChip(tag, $"{tag} ({count})");
        }
    }

    private void AddModChip(string modFilter, string label)
    {
        var chip = new Border
        {
            Height = 28,
            Padding = new Thickness(10, 3),
            Margin = new Thickness(0, 0, 8, 4),
            CornerRadius = new CornerRadius(14),
            Background = StormThemeBrushes.RowSurface,
            BorderBrush = StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand)
        };
        var tb = new TextBlock
        {
            Text = label,
            FontSize = 11,
            FontWeight = FontWeight.SemiBold,
            Foreground = StormThemeBrushes.BodyText,
            VerticalAlignment = VerticalAlignment.Center
        };
        chip.Child = tb;

        chip.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            StormWindosUiState.Instance.SetModFilter(modFilter);
            UpdateChipStyles();
        };

        _modChipsPanel.Children.Add(chip);
        _modChips.Add((modFilter, chip, tb));
    }

    private static (Border Button, TextBlock Label) CreateActionButton(AuroraIconKind icon, string label, Action onClick)
    {
        var btn = new Border
        {
            Height = 32,
            Padding = new Thickness(10, 4),
            CornerRadius = new CornerRadius(8),
            Background = StormThemeBrushes.RowSurface,
            BorderBrush = StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand)
        };
        var stack = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 6, VerticalAlignment = VerticalAlignment.Center };
        stack.Children.Add(new AuroraVectorIcon { Kind = icon, Size = 14, VerticalAlignment = VerticalAlignment.Center });
        var tb = new TextBlock { Text = label, FontSize = 11.5, FontWeight = FontWeight.Medium, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
        stack.Children.Add(tb);
        btn.Child = stack;
        btn.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            onClick();
        };
        return (btn, tb);
    }

    private void RefreshUpdateBanner()
    {
        int count = StormWindosUiState.Instance.AvailableRomUpdates.Count;
        _sgwUpdatesBanner.IsVisible = count > 0;
        if (count > 0)
        {
            _sgwUpdatesBannerText.Foreground = StormThemeBrushes.PrimaryText;
            _sgwUpdatesBannerText.Text = string.Format(
                System.Globalization.CultureInfo.InvariantCulture,
                WindosLoc.T("CatalogBannerUpdatesFmt"),
                count);
            _sgwUpdatesOpenLabel.Text = WindosLoc.T("CatalogBannerOpenUpdates");
        }
    }

    private void UpdateActionButtonBrushes()
    {
        _viewToggleBtn.Background = StormThemeBrushes.RowSurface;
        _viewToggleBtn.BorderBrush = StormThemeBrushes.SubtleBorder;
        _viewToggleLabel.Foreground = StormThemeBrushes.PrimaryText;
        _scanBtn.Background = StormThemeBrushes.RowSurface;
        _scanBtn.BorderBrush = StormThemeBrushes.SubtleBorder;
        _scanLabel.Foreground = StormThemeBrushes.PrimaryText;
        _quickJumpRail.Background = StormThemeBrushes.CardSurface;
        _quickJumpRail.BorderBrush = StormThemeBrushes.SubtleBorder;
        _quickJumpBubble.Background = StormThemeBrushes.Accent;
        UpdateQuickJumpHighlight();
    }

    private void UpdateSelectionVisual(WindosRomRecord? selected)
    {
        if (!Dispatcher.UIThread.CheckAccess())
        {
            Dispatcher.UIThread.Post(() => UpdateSelectionVisual(selected));
            return;
        }
        foreach (var child in _romsWrapPanel.Children)
        {
            if (child is BentoRomCard card)
            {
                bool isSel = selected != null && string.Equals(selected.FilePath, card.Rom.FilePath, StringComparison.OrdinalIgnoreCase);
                card.UpdateSelectedState(isSel);
            }
        }
    }

    private async Task PickAndScanFolderAsync()
    {
        var top = TopLevel.GetTopLevel(this);
        if (top?.StorageProvider == null)
        {
            await StormWindosUiState.Instance.Library.ScanDirectoriesAsync(StormWindosUiState.Instance.Settings.RomDirectories);
            return;
        }

        var folders = await top.StorageProvider.OpenFolderPickerAsync(new FolderPickerOpenOptions
        {
            Title = WindosLoc.T("PickRomFolderTitle"),
            AllowMultiple = false
        });
        string? folderPath = folders.Count > 0 ? folders[0].TryGetLocalPath() : null;
        if (!string.IsNullOrWhiteSpace(folderPath) && Directory.Exists(folderPath))
        {
            if (!StormWindosUiState.Instance.Settings.RomDirectories.Contains(folderPath, StringComparer.OrdinalIgnoreCase))
            {
                StormWindosUiState.Instance.Settings.RomDirectories.Add(folderPath);
                StormWindosUiState.Instance.SaveSettings();
            }
            await StormWindosUiState.Instance.Library.ScanDirectoriesAsync(StormWindosUiState.Instance.Settings.RomDirectories);
            StormWindosUiState.Instance.NotifyStatus(WindosLoc.Format("FolderAddedFmt", folderPath));
        }
    }

    private void RefreshGrid()
    {
        if (!Dispatcher.UIThread.CheckAccess())
        {
            Dispatcher.UIThread.Post(RefreshGrid);
            return;
        }
        RebuildSubChipsIfNeeded();
        RebuildModChipsIfNeeded();
        UpdateChipStyles();
        bool isTable = StormWindosUiState.Instance.ActiveViewMode == GbcaViewMode.CollectorTable;
        _viewToggleLabel.Text = isTable ? WindosLoc.T("ViewGrid") : WindosLoc.T("ViewTable");
        _romsWrapPanel.IsVisible = !isTable;
        _collectorTable.IsVisible = isTable;

        if (!isTable)
        {
            _romsWrapPanel.Children.Clear();
            var cards = new List<BentoRomCard>();
            foreach (var rom in StormWindosUiState.Instance.GetFilteredRoms())
            {
                var card = new BentoRomCard(rom);
                cards.Add(card);
                _romsWrapPanel.Children.Add(card);
            }
            if (cards.Count == 0)
            {
                var emptyBox = new Border
                {
                    Margin = new Thickness(0, 24, 0, 0),
                    Padding = new Thickness(24),
                    CornerRadius = new CornerRadius(14),
                    Background = StormThemeBrushes.GlassPanel,
                    BorderBrush = StormThemeBrushes.SubtleBorder,
                    BorderThickness = new Thickness(1)
                };
                var es = new StackPanel { Spacing = 10, HorizontalAlignment = HorizontalAlignment.Center };
                var addBtn = CreateActionButton(AuroraIconKind.FolderVault, WindosLoc.T("BtnAddFolder"), async () => await PickAndScanFolderAsync());
                es.Children.Add(addBtn.Button);
                var drvWrap = new WrapPanel { Orientation = Orientation.Horizontal, HorizontalAlignment = HorizontalAlignment.Center };
                foreach (var drv in DriveInfo.GetDrives().Where(d => d.IsReady && (d.DriveType == DriveType.Fixed || d.DriveType == DriveType.Removable)).Take(5))
                {
                    string rootPath = drv.RootDirectory.FullName;
                    var db = CreateActionButton(AuroraIconKind.ImportBox, $"{WindosLoc.T("EmptyQuickScanVolumes")}: {drv.Name}", async () =>
                    {
                        var settings = StormWindosUiState.Instance.Settings;
                        if (!settings.RomDirectories.Contains(rootPath, StringComparer.OrdinalIgnoreCase))
                        {
                            settings.RomDirectories.Add(rootPath);
                            StormWindosUiState.Instance.SaveSettings();
                        }
                        await StormWindosUiState.Instance.Library.ScanDirectoriesAsync(settings.RomDirectories);
                    });
                    db.Button.Margin = new Thickness(4);
                    drvWrap.Children.Add(db.Button);
                }
                es.Children.Add(drvWrap);
                emptyBox.Child = es;
                _romsWrapPanel.Children.Add(emptyBox);
            }
            RebuildQuickJumpRail(cards);
        }
        else
        {
            _quickJumpRail.IsVisible = false;
            _quickJumpBubble.IsVisible = false;
            _collectorTable.RefreshRows();
        }
    }

    private void RebuildQuickJumpRail(List<BentoRomCard> cards)
    {
        _quickJumpStack.Children.Clear();
        _quickJumpItems.Clear();
        _activeRailIndex = -1;

        if (cards.Count < 2)
        {
            _quickJumpRail.IsVisible = false;
            return;
        }

        var bucketFirstCard = new Dictionary<string, BentoRomCard>(StringComparer.Ordinal);
        foreach (var card in cards)
        {
            string bucket = ResolveJumpBucket(card.Rom.GetDisplayTitle());
            if (!bucketFirstCard.ContainsKey(bucket))
            {
                bucketFirstCard[bucket] = card;
            }
        }

        var orderedBuckets = bucketFirstCard.Keys
            .OrderBy(GetBucketSortRank)
            .ToList();

        if (orderedBuckets.Count <= 1)
        {
            _quickJumpRail.IsVisible = false;
            return;
        }

        foreach (string bucket in orderedBuckets)
        {
            var tb = new TextBlock
            {
                Text = bucket,
                FontSize = 9.5,
                FontWeight = FontWeight.Bold,
                Foreground = StormThemeBrushes.SecondaryText,
                HorizontalAlignment = HorizontalAlignment.Center,
                VerticalAlignment = VerticalAlignment.Center,
                TextAlignment = TextAlignment.Center
            };
            var itemBorder = new Border
            {
                Width = 18,
                Height = 14,
                CornerRadius = new CornerRadius(5),
                Background = Brushes.Transparent,
                Child = tb
            };
            _quickJumpStack.Children.Add(itemBorder);
            _quickJumpItems.Add((bucket, bucketFirstCard[bucket], itemBorder, tb));
        }

        _quickJumpRail.IsVisible = true;
        UpdateQuickJumpLayoutDensity();
        UpdateQuickJumpHighlight();
    }

    private void UpdateQuickJumpLayoutDensity()
    {
        if (_quickJumpItems.Count == 0) return;
        double availH = Math.Max(180, (Bounds.Height > 0 ? Bounds.Height - 90 : 520));
        double itemH = Math.Clamp((availH - 12) / _quickJumpItems.Count, 9.0, 15.0);
        double fontSize = itemH >= 13.0 ? 9.5 : (itemH >= 11.0 ? 8.5 : 7.5);
        foreach (var item in _quickJumpItems)
        {
            item.ItemBorder.Height = itemH;
            item.ItemLabel.FontSize = fontSize;
        }
    }

    private void OnQuickJumpPointerPressed(object? sender, PointerPressedEventArgs e)
    {
        if (_quickJumpItems.Count == 0) return;
        var pt = e.GetCurrentPoint(_quickJumpStack);
        if (!pt.Properties.IsLeftButtonPressed) return;
        _isDraggingRail = true;
        e.Pointer.Capture(_quickJumpRail);
        e.Handled = true;
        AuroraTactileFeedbackService.Instance.PlayClick();
        JumpToRailPoint(pt.Position);
    }

    private void OnQuickJumpPointerMoved(object? sender, PointerEventArgs e)
    {
        if (!_isDraggingRail || _quickJumpItems.Count == 0) return;
        var pos = e.GetPosition(_quickJumpStack);
        JumpToRailPoint(pos);
    }

    private void OnQuickJumpPointerReleased(object? sender, PointerReleasedEventArgs e)
    {
        if (_isDraggingRail)
        {
            e.Pointer.Capture(null);
            EndRailDrag();
        }
    }

    private void EndRailDrag()
    {
        _isDraggingRail = false;
        _quickJumpBubble.IsVisible = false;
    }

    private void JumpToRailPoint(Point posInStack)
    {
        if (_quickJumpItems.Count == 0 || _quickJumpStack.Bounds.Height <= 0) return;
        double ratio = Math.Clamp(posInStack.Y / _quickJumpStack.Bounds.Height, 0.0, 0.9999);
        int idx = Math.Clamp((int)(ratio * _quickJumpItems.Count), 0, _quickJumpItems.Count - 1);
        var chosen = _quickJumpItems[idx];

        _activeRailIndex = idx;
        UpdateQuickJumpHighlight();

        _quickJumpBubbleText.Text = chosen.Bucket;
        _quickJumpBubble.Background = StormThemeBrushes.Accent;
        _quickJumpBubble.IsVisible = true;

        var rel = chosen.FirstCard.TranslatePoint(new Point(0, 0), _workspaceStack);
        if (rel.HasValue)
        {
            double maxOffset = Math.Max(0, _workspaceScroll.Extent.Height - _workspaceScroll.Viewport.Height);
            double targetY = Math.Clamp(rel.Value.Y - 8.0, 0.0, maxOffset);
            AnimateScrollToY(targetY);
        }
    }

    private void UpdateQuickJumpHighlight()
    {
        var accent = StormThemeBrushes.AccentPrimaryColor;
        var activeBg = new SolidColorBrush(Color.FromArgb(65, accent.R, accent.G, accent.B));
        for (int i = 0; i < _quickJumpItems.Count; i++)
        {
            bool active = i == _activeRailIndex;
            _quickJumpItems[i].ItemBorder.Background = active ? activeBg : Brushes.Transparent;
            _quickJumpItems[i].ItemLabel.Foreground = active
                ? StormThemeBrushes.Accent
                : StormThemeBrushes.SecondaryText;
        }
    }

    private void AnimateScrollToY(double targetY)
    {
        _scrollStartY = _workspaceScroll.Offset.Y;
        _scrollTargetY = targetY;
        if (Math.Abs(_scrollTargetY - _scrollStartY) < 1.5)
        {
            _workspaceScroll.Offset = new Vector(_workspaceScroll.Offset.X, _scrollTargetY);
            return;
        }

        _scrollStartTick = Environment.TickCount64;
        if (_smoothScrollTimer == null)
        {
            _smoothScrollTimer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(16) };
            _smoothScrollTimer.Tick += (_, _) =>
            {
                double elapsedMs = Environment.TickCount64 - _scrollStartTick;
                double t = Math.Clamp(elapsedMs / 180.0, 0.0, 1.0);
                double eased = 1.0 - Math.Pow(1.0 - t, 3.0);
                double curY = _scrollStartY + (_scrollTargetY - _scrollStartY) * eased;
                _workspaceScroll.Offset = new Vector(_workspaceScroll.Offset.X, curY);
                if (t >= 1.0)
                {
                    _smoothScrollTimer?.Stop();
                }
            };
        }
        _smoothScrollTimer.Start();
    }

    private static string ResolveJumpBucket(string? rawTitle)
    {
        if (string.IsNullOrWhiteSpace(rawTitle)) return "#";
        foreach (char rawChar in rawTitle.TrimStart())
        {
            char ch = char.ToUpperInvariant(rawChar);
            if (ch == 'Ё') ch = 'Е';
            if (ch is >= '0' and <= '9') return ch.ToString();
            if (ch is >= 'A' and <= 'Z') return ch.ToString();
            if (ch is >= 'А' and <= 'Я') return ch.ToString();
            if (char.IsLetterOrDigit(ch)) return "#";
            return "#";
        }
        return "#";
    }

    private static int GetBucketSortRank(string bucket)
    {
        if (string.IsNullOrEmpty(bucket) || bucket == "#") return 0;
        char c = bucket[0];
        if (c is >= '0' and <= '9') return 100 + (c - '0');
        if (c is >= 'A' and <= 'Z') return 200 + (c - 'A');
        if (c is >= 'А' and <= 'Я') return 300 + (c - 'А');
        return 400 + c;
    }
}
