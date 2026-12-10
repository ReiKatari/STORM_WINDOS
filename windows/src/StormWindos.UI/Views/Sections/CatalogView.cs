// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Globalization;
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
using StormWindos.Core.Library;
using StormWindos.Core.Localization;
using StormWindos.Core.Native;
using StormWindos.Core.Subsystems;
using StormWindos.UI.Common;
using StormWindos.UI.Views.Bento;

namespace StormWindos.UI.Views.Sections;

public sealed class CatalogView : Grid
{
    private const int PageSize = 60;

    private enum CatalogFilterKind
    {
        All = 0,
        Platform = 1,
        Translations = 2,
        Updates = 3,
    }

    private enum CatalogModFilterKind
    {
        None = 0,
        AllMods = 1,
        ModRus = 2,
        Rus = 3,
    }

    private readonly Border _headerIconBox;
    private readonly TextBlock _titleText;
    private readonly Border _headerUpdatesBadge;
    private readonly TextBlock _headerUpdatesBadgeText;
    private readonly TextBlock _subtitleText;
    private readonly AuroraSearchBox _searchBox;
    private readonly Border _refreshBtn;
    private readonly TextBlock _refreshLabel;
    private readonly Border _folderBtn;
    private readonly TextBlock _folderLabel;
    private readonly WrapPanel _chipsPanel;
    private readonly WrapPanel _modChipsPanel;
    private readonly Border _downloadBanner;
    private readonly TextBlock _dlTitleText;
    private readonly ProgressBar _dlProgressBar;
    private readonly TextBlock _dlStatsText;
    private readonly TextBlock _dlSpeedText;
    private readonly TextBlock _dlPercentText;
    private readonly Border _dlCancelBtn;
    private readonly TextBlock _dlCancelLabel;
    private readonly WrapPanel _cardsWrap;
    private readonly TextBlock _emptyLabel;
    private readonly ScrollViewer _scrollViewer;
    private readonly StackPanel _paginationRow;
    private readonly Border _prevPageBtn;
    private readonly TextBlock _prevPageLabel;
    private readonly TextBlock _pageInfoText;
    private readonly Border _nextPageBtn;
    private readonly TextBlock _nextPageLabel;

    private readonly List<(CatalogFilterKind Kind, WindosPlatform? Platform, Color Accent, Border Chip, TextBlock Label)> _chips = [];
    private readonly List<(CatalogModFilterKind ModKind, Color Accent, Border Chip, TextBlock Label)> _modChips = [];
    private readonly SemaphoreSlim _coverSemaphore = new(4, 4);
    private CancellationTokenSource? _coverCts;
    private CatalogFilterKind _activeFilter = CatalogFilterKind.All;
    private WindosPlatform? _activePlatform;
    private CatalogModFilterKind _activeModFilter = CatalogModFilterKind.None;
    private int _currentPage = 1;
    private string _searchQuery = string.Empty;
    private bool _isLoading;
    private bool _isDownloading;
    private CancellationTokenSource? _downloadCts;

    public CatalogView()
    {
        Margin = new Thickness(16, 0, 16, 0);
        RowDefinitions = new RowDefinitions("Auto,Auto,Auto,Auto,*");

        // 1. Top Bar: Icon + Title + Update Badge, Search, Download Folder Picker, Refresh
        var topBar = new Grid
        {
            Margin = new Thickness(0, 8, 0, 8),
            ColumnDefinitions = new ColumnDefinitions("*,Auto,Auto,Auto"),
            ColumnSpacing = 8
        };

        var headerLeft = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 10,
            VerticalAlignment = VerticalAlignment.Center
        };

        _headerIconBox = new Border
        {
            Width = 38,
            Height = 38,
            CornerRadius = new CornerRadius(10),
            BorderThickness = new Thickness(1),
            VerticalAlignment = VerticalAlignment.Center,
            Child = new AuroraVectorIcon
            {
                Kind = AuroraIconKind.WifiGlobe,
                Size = 20,
                HorizontalAlignment = HorizontalAlignment.Center,
                VerticalAlignment = VerticalAlignment.Center
            }
        };
        headerLeft.Children.Add(_headerIconBox);

        var titleCol = new StackPanel { Spacing = 2, VerticalAlignment = VerticalAlignment.Center };
        var titleRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8, VerticalAlignment = VerticalAlignment.Center };
        _titleText = new TextBlock
        {
            Text = WindosLoc.T("CatalogTitle"),
            FontSize = 18,
            FontWeight = FontWeight.Black,
            Foreground = StormThemeBrushes.PrimaryText,
            VerticalAlignment = VerticalAlignment.Center
        };
        titleRow.Children.Add(_titleText);

        _headerUpdatesBadgeText = new TextBlock
        {
            Text = "0",
            FontSize = 10.5,
            FontWeight = FontWeight.Bold,
            Foreground = Brushes.White,
            VerticalAlignment = VerticalAlignment.Center
        };
        _headerUpdatesBadge = new Border
        {
            IsVisible = false,
            Padding = new Thickness(7, 2),
            CornerRadius = new CornerRadius(10),
            Background = new SolidColorBrush(Color.Parse("#10B981")),
            VerticalAlignment = VerticalAlignment.Center,
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = _headerUpdatesBadgeText
        };
        _headerUpdatesBadge.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            OpenUpdatesTab();
        };
        titleRow.Children.Add(_headerUpdatesBadge);
        titleCol.Children.Add(titleRow);

        _subtitleText = new TextBlock
        {
            Text = WindosLoc.T("CatalogSubtitle"),
            FontSize = 11.5,
            Foreground = StormThemeBrushes.SecondaryText,
            TextTrimming = TextTrimming.CharacterEllipsis
        };
        titleCol.Children.Add(_subtitleText);
        headerLeft.Children.Add(titleCol);
        topBar.Children.Add(headerLeft);

        _searchBox = new AuroraSearchBox
        {
            PlaceholderText = WindosLoc.T("CatalogSearchPlaceholder"),
            Width = 250,
            VerticalAlignment = VerticalAlignment.Center
        };
        _searchBox.TextChanged += (_, _) =>
        {
            _searchQuery = _searchBox.Text ?? string.Empty;
            _currentPage = 1;
            RebuildCards();
        };
        topBar.Children.Add(_searchBox);
        Grid.SetColumn(_searchBox, 1);

        (_folderBtn, _folderLabel) = CreateHeaderButton(AuroraIconKind.FolderVault, BuildFolderButtonText(), async () => await PickDownloadFolderAsync());
        topBar.Children.Add(_folderBtn);
        Grid.SetColumn(_folderBtn, 2);

        (_refreshBtn, _refreshLabel) = CreateHeaderButton(AuroraIconKind.ResetCycle, WindosLoc.T("CatalogRefreshBtn"), () => _ = LoadCatalogAsync(forceRefresh: true));
        topBar.Children.Add(_refreshBtn);
        Grid.SetColumn(_refreshBtn, 3);

        Children.Add(topBar);

        // 2. Platform & Section Tabs Row (All + ALL 10 SGW platforms + Translations + Updates)
        _chipsPanel = new WrapPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 0, 0, 4) };
        AddFilterChip(CatalogFilterKind.All, null, AuroraIconKind.FilterFunnel, WindosLoc.T("CatalogFilterAll"), Color.Parse("#38BDF8"));
        foreach (var desc in WindosUiLoc.AllPlatforms)
        {
            var icon = desc.GroupKey switch
            {
                "windows" => AuroraIconKind.DetachWindow,
                "msx" => AuroraIconKind.SoftwareCpu,
                _ => AuroraIconKind.RomCartridge
            };
            AddFilterChip(CatalogFilterKind.Platform, desc.Platform, icon, desc.DisplayName, StormWindosUiState.GetPlatformBadgeColor(desc.Platform));
        }
        AddFilterChip(CatalogFilterKind.Translations, null, AuroraIconKind.AiTranslatorSpark, WindosLoc.T("CatalogFilterTranslations"), Color.Parse("#EC4899"));
        AddFilterChip(CatalogFilterKind.Updates, null, AuroraIconKind.UpdateRocket, string.Format(CultureInfo.InvariantCulture, WindosLoc.T("CatalogFilterUpdatesFmt"), 0), Color.Parse("#10B981"));
        Children.Add(_chipsPanel);
        Grid.SetRow(_chipsPanel, 1);

        // 3. MOD Filter Chips Row (All MODs, MOD - RUS, RUS)
        _modChipsPanel = new WrapPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 0, 0, 6) };
        AddModFilterChip(CatalogModFilterKind.AllMods, WindosUiLoc.T("ModChipAll"), Color.Parse("#F59E0B"));
        AddModFilterChip(CatalogModFilterKind.ModRus, WindosUiLoc.T("ModChipModRus"), Color.Parse("#10B981"));
        AddModFilterChip(CatalogModFilterKind.Rus, WindosUiLoc.T("ModChipRus"), Color.Parse("#EC4899"));
        Children.Add(_modChipsPanel);
        Grid.SetRow(_modChipsPanel, 2);

        // 4. Active Download Banner
        _downloadBanner = new Border
        {
            IsVisible = false,
            Margin = new Thickness(0, 0, 0, 8),
            Padding = new Thickness(14, 10),
            CornerRadius = new CornerRadius(12),
            BorderThickness = new Thickness(1)
        };
        var dlGrid = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), RowDefinitions = new RowDefinitions("Auto,Auto,Auto"), ColumnSpacing = 12, RowSpacing = 6 };
        _dlTitleText = new TextBlock { FontSize = 12.5, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText, TextTrimming = TextTrimming.CharacterEllipsis };
        dlGrid.Children.Add(_dlTitleText);

        (_dlCancelBtn, _dlCancelLabel) = CreateHeaderButton(AuroraIconKind.WindowClose, WindosLoc.T("CatalogCancelBtn"), () => _downloadCts?.Cancel());
        _dlCancelBtn.Height = 28;
        dlGrid.Children.Add(_dlCancelBtn);
        Grid.SetColumn(_dlCancelBtn, 1);
        Grid.SetRowSpan(_dlCancelBtn, 3);

        _dlProgressBar = new ProgressBar { Minimum = 0, Maximum = 100, Value = 0, Height = 7 };
        dlGrid.Children.Add(_dlProgressBar);
        Grid.SetRow(_dlProgressBar, 1);

        var statsRow = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto,Auto"), ColumnSpacing = 10 };
        _dlStatsText = new TextBlock { FontSize = 11, Foreground = StormThemeBrushes.SecondaryText };
        _dlSpeedText = new TextBlock { FontSize = 11, Foreground = StormThemeBrushes.SecondaryText };
        _dlPercentText = new TextBlock { FontSize = 11, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.Accent };
        statsRow.Children.Add(_dlStatsText);
        statsRow.Children.Add(_dlSpeedText);
        Grid.SetColumn(_dlSpeedText, 1);
        statsRow.Children.Add(_dlPercentText);
        Grid.SetColumn(_dlPercentText, 2);
        dlGrid.Children.Add(statsRow);
        Grid.SetRow(statsRow, 2);

        _downloadBanner.Child = dlGrid;
        Children.Add(_downloadBanner);
        Grid.SetRow(_downloadBanner, 3);

        // 5. Responsive Cards Host + Pagination Bar
        _cardsWrap = new WrapPanel { Orientation = Orientation.Horizontal, HorizontalAlignment = HorizontalAlignment.Left };
        _emptyLabel = new TextBlock
        {
            Text = WindosLoc.T("CatalogEmptyMsg"),
            FontSize = 13,
            Foreground = StormThemeBrushes.SecondaryText,
            Margin = new Thickness(4, 20, 4, 20),
            IsVisible = false
        };

        _scrollViewer = new ScrollViewer
        {
            Padding = new Thickness(0, 0, 12, 16),
            HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled,
            VerticalScrollBarVisibility = ScrollBarVisibility.Auto
        };

        (_prevPageBtn, _prevPageLabel) = CreateHeaderButton(AuroraIconKind.RewindVortex, WindosUiLoc.T("CatalogPagePrev"), () =>
        {
            if (_currentPage > 1)
            {
                _currentPage--;
                RebuildCards();
                _scrollViewer.Offset = new Vector(0, 0);
            }
        });
        _pageInfoText = new TextBlock
        {
            FontSize = 12,
            FontWeight = FontWeight.SemiBold,
            Foreground = StormThemeBrushes.SecondaryText,
            VerticalAlignment = VerticalAlignment.Center,
            Margin = new Thickness(8, 0)
        };
        (_nextPageBtn, _nextPageLabel) = CreateHeaderButton(AuroraIconKind.PlayPrism, WindosUiLoc.T("CatalogPageNext"), () =>
        {
            _currentPage++;
            RebuildCards();
            _scrollViewer.Offset = new Vector(0, 0);
        });
        _paginationRow = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 8,
            HorizontalAlignment = HorizontalAlignment.Center,
            Margin = new Thickness(0, 12, 0, 8),
            IsVisible = false
        };
        _paginationRow.Children.Add(_prevPageBtn);
        _paginationRow.Children.Add(_pageInfoText);
        _paginationRow.Children.Add(_nextPageBtn);

        var bodyStack = new StackPanel { Spacing = 8 };
        bodyStack.Children.Add(_emptyLabel);
        bodyStack.Children.Add(_cardsWrap);
        bodyStack.Children.Add(_paginationRow);

        _scrollViewer.Content = bodyStack;
        Children.Add(_scrollViewer);
        Grid.SetRow(_scrollViewer, 4);

        StormWindosUiState.Instance.RomUpdatesChanged += () => Dispatcher.UIThread.Post(() =>
        {
            UpdateChipLabelsAndStyles();
            RebuildCards();
        });
        StormWindosUiState.Instance.Library.LibraryChanged += () => Dispatcher.UIThread.Post(RebuildCards);
        StormWindosUiState.Instance.SettingsSaved += () => Dispatcher.UIThread.Post(() =>
        {
            _folderLabel.Text = BuildFolderButtonText();
        });
        WindosLoc.LanguageChanged += _ => Dispatcher.UIThread.Post(ApplyLocalization);
        StormThemeBrushes.BindTheme(this, ApplyThemeStyles);

        ApplyLocalization();
        ApplyThemeStyles();
    }

    public void OpenUpdatesTab()
    {
        _activeFilter = CatalogFilterKind.Updates;
        _activePlatform = null;
        _currentPage = 1;
        UpdateChipLabelsAndStyles();
        RebuildCards();
        _ = EnsureLoadedAsync();
    }

    public async Task EnsureLoadedAsync(bool forceRefresh = false)
    {
        if (!forceRefresh && StormWindosUiState.Instance.CatalogGames.Count > 0)
        {
            UpdateChipLabelsAndStyles();
            RebuildCards();
            return;
        }
        await LoadCatalogAsync(forceRefresh);
    }

    private async Task LoadCatalogAsync(bool forceRefresh)
    {
        if (_isLoading) return;
        _isLoading = true;
        Dispatcher.UIThread.Post(() =>
        {
            _emptyLabel.Text = WindosLoc.T("CatalogLoadingMsg");
            _emptyLabel.IsVisible = StormWindosUiState.Instance.CatalogGames.Count == 0;
        });

        try
        {
            await StormWindosUiState.Instance.RefreshCatalogAndUpdatesAsync(forceRefresh);
        }
        catch (Exception ex)
        {
            Dispatcher.UIThread.Post(() => StormWindosUiState.Instance.NotifyStatus(ex.Message));
        }
        finally
        {
            _isLoading = false;
            Dispatcher.UIThread.Post(() =>
            {
                UpdateChipLabelsAndStyles();
                RebuildCards();
            });
        }
    }

    private void ApplyLocalization()
    {
        _titleText.Text = WindosLoc.T("CatalogTitle");
        _subtitleText.Text = WindosLoc.T("CatalogSubtitle");
        _searchBox.PlaceholderText = WindosLoc.T("CatalogSearchPlaceholder");
        _refreshLabel.Text = WindosLoc.T("CatalogRefreshBtn");
        _folderLabel.Text = BuildFolderButtonText();
        _dlCancelLabel.Text = WindosLoc.T("CatalogCancelBtn");
        _prevPageLabel.Text = WindosUiLoc.T("CatalogPagePrev");
        _nextPageLabel.Text = WindosUiLoc.T("CatalogPageNext");
        UpdateChipLabelsAndStyles();
        RebuildCards();
    }

    private void ApplyThemeStyles()
    {
        _headerIconBox.Background = StormThemeBrushes.RowSurface;
        _headerIconBox.BorderBrush = StormThemeBrushes.SubtleBorder;
        _titleText.Foreground = StormThemeBrushes.PrimaryText;
        _subtitleText.Foreground = StormThemeBrushes.SecondaryText;
        _emptyLabel.Foreground = StormThemeBrushes.SecondaryText;
        _refreshBtn.Background = StormThemeBrushes.RowSurface;
        _refreshBtn.BorderBrush = StormThemeBrushes.SubtleBorder;
        _refreshLabel.Foreground = StormThemeBrushes.PrimaryText;
        _folderBtn.Background = StormThemeBrushes.RowSurface;
        _folderBtn.BorderBrush = StormThemeBrushes.SubtleBorder;
        _folderLabel.Foreground = StormThemeBrushes.PrimaryText;
        _downloadBanner.Background = StormThemeBrushes.CardSurface;
        _downloadBanner.BorderBrush = new SolidColorBrush(StormThemeBrushes.AccentPrimaryColor);
        _dlProgressBar.Foreground = StormThemeBrushes.Accent;
        _dlTitleText.Foreground = StormThemeBrushes.PrimaryText;
        _dlStatsText.Foreground = StormThemeBrushes.SecondaryText;
        _dlSpeedText.Foreground = StormThemeBrushes.SecondaryText;
        _dlPercentText.Foreground = StormThemeBrushes.Accent;
        _dlCancelBtn.Background = StormThemeBrushes.RowSurface;
        _dlCancelBtn.BorderBrush = StormThemeBrushes.SubtleBorder;
        _dlCancelLabel.Foreground = StormThemeBrushes.PrimaryText;
        _prevPageBtn.Background = StormThemeBrushes.RowSurface;
        _prevPageBtn.BorderBrush = StormThemeBrushes.SubtleBorder;
        _prevPageLabel.Foreground = StormThemeBrushes.PrimaryText;
        _pageInfoText.Foreground = StormThemeBrushes.SecondaryText;
        _nextPageBtn.Background = StormThemeBrushes.RowSurface;
        _nextPageBtn.BorderBrush = StormThemeBrushes.SubtleBorder;
        _nextPageLabel.Foreground = StormThemeBrushes.PrimaryText;
        UpdateChipLabelsAndStyles();
        RebuildCards();
    }

    private string BuildFolderButtonText()
    {
        string dir = SgwCatalogService.ResolveTargetDirectory(StormWindosUiState.Instance.Settings);
        string leaf = Path.GetFileName(dir.TrimEnd(Path.DirectorySeparatorChar, Path.AltDirectorySeparatorChar));
        if (string.IsNullOrWhiteSpace(leaf)) leaf = dir;
        return $"{WindosLoc.T("CatalogFolderLabel")} {leaf}";
    }

    private async Task PickDownloadFolderAsync()
    {
        var top = TopLevel.GetTopLevel(this);
        if (top?.StorageProvider == null) return;

        var folders = await top.StorageProvider.OpenFolderPickerAsync(new FolderPickerOpenOptions
        {
            Title = WindosLoc.T("MenuScanFolder"),
            AllowMultiple = false
        });
        string? folder = folders.Count > 0 ? folders[0].TryGetLocalPath() : null;
        if (!string.IsNullOrWhiteSpace(folder) && Directory.Exists(folder))
        {
            var s = StormWindosUiState.Instance.Settings;
            s.RomDirectories.RemoveAll(d => string.Equals(d, folder, StringComparison.OrdinalIgnoreCase));
            s.RomDirectories.Insert(0, folder);
            StormWindosUiState.Instance.SaveSettings(notify: true);
            _folderLabel.Text = BuildFolderButtonText();
        }
    }

    private void AddFilterChip(CatalogFilterKind kind, WindosPlatform? platform, AuroraIconKind icon, string text, Color accent)
    {
        var chip = new Border
        {
            Height = 28,
            Padding = new Thickness(9, 3),
            Margin = new Thickness(0, 0, 6, 5),
            CornerRadius = new CornerRadius(14),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand)
        };
        var row = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 5, VerticalAlignment = VerticalAlignment.Center };
        row.Children.Add(new AuroraVectorIcon { Kind = icon, Size = 13, VerticalAlignment = VerticalAlignment.Center });
        var tb = new TextBlock { Text = text, FontSize = 11, FontWeight = FontWeight.SemiBold, VerticalAlignment = VerticalAlignment.Center };
        row.Children.Add(tb);
        chip.Child = row;
        chip.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            _activeFilter = kind;
            _activePlatform = platform;
            _currentPage = 1;
            UpdateChipLabelsAndStyles();
            RebuildCards();
        };
        _chipsPanel.Children.Add(chip);
        _chips.Add((kind, platform, accent, chip, tb));
    }

    private void AddModFilterChip(CatalogModFilterKind modKind, string text, Color accent)
    {
        var chip = new Border
        {
            Height = 26,
            Padding = new Thickness(10, 2),
            Margin = new Thickness(0, 0, 8, 4),
            CornerRadius = new CornerRadius(13),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand)
        };
        var tb = new TextBlock { Text = text, FontSize = 10.5, FontWeight = FontWeight.SemiBold, VerticalAlignment = VerticalAlignment.Center };
        chip.Child = tb;
        chip.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            _activeModFilter = _activeModFilter == modKind ? CatalogModFilterKind.None : modKind;
            _currentPage = 1;
            UpdateChipLabelsAndStyles();
            RebuildCards();
        };
        _modChipsPanel.Children.Add(chip);
        _modChips.Add((modKind, accent, chip, tb));
    }

    private void UpdateChipLabelsAndStyles()
    {
        int updateCount = StormWindosUiState.Instance.AvailableRomUpdates.Count;
        _headerUpdatesBadge.IsVisible = updateCount > 0;
        _headerUpdatesBadgeText.Text = updateCount > 99 ? "99+" : updateCount.ToString(CultureInfo.InvariantCulture);

        foreach (var (kind, platform, accent, chip, label) in _chips)
        {
            label.Text = kind switch
            {
                CatalogFilterKind.All => WindosLoc.T("CatalogFilterAll"),
                CatalogFilterKind.Platform when platform.HasValue => WindosUiLoc.GetPlatformDisplayName(platform.Value),
                CatalogFilterKind.Translations => WindosLoc.T("CatalogFilterTranslations"),
                CatalogFilterKind.Updates => string.Format(CultureInfo.InvariantCulture, WindosLoc.T("CatalogFilterUpdatesFmt"), updateCount),
                _ => label.Text
            };

            bool sel = kind == _activeFilter && (kind != CatalogFilterKind.Platform || platform == _activePlatform);
            chip.Background = sel
                ? new SolidColorBrush(Color.FromArgb(80, accent.R, accent.G, accent.B))
                : StormThemeBrushes.RowSurface;
            chip.BorderBrush = sel ? new SolidColorBrush(accent) : StormThemeBrushes.SubtleBorder;
            label.Foreground = sel ? StormThemeBrushes.PrimaryText : StormThemeBrushes.BodyText;
        }

        foreach (var (modKind, accent, chip, label) in _modChips)
        {
            label.Text = modKind switch
            {
                CatalogModFilterKind.AllMods => WindosUiLoc.T("ModChipAll"),
                CatalogModFilterKind.ModRus => WindosUiLoc.T("ModChipModRus"),
                CatalogModFilterKind.Rus => WindosUiLoc.T("ModChipRus"),
                _ => label.Text
            };
            bool sel = modKind == _activeModFilter;
            chip.Background = sel
                ? new SolidColorBrush(Color.FromArgb(80, accent.R, accent.G, accent.B))
                : StormThemeBrushes.RowSurface;
            chip.BorderBrush = sel
                ? new SolidColorBrush(accent)
                : new SolidColorBrush(Color.FromArgb(100, accent.R, accent.G, accent.B));
            label.Foreground = sel ? StormThemeBrushes.PrimaryText : StormThemeBrushes.BodyText;
        }
    }

    private void RebuildCards()
    {
        _coverCts?.Cancel();
        _coverCts?.Dispose();
        _coverCts = new CancellationTokenSource();
        var coverCt = _coverCts.Token;

        _cardsWrap.Children.Clear();

        var state = StormWindosUiState.Instance;
        var allGames = state.CatalogGames;
        var updatesList = state.AvailableRomUpdates.Values.ToList();
        var library = state.Library.AllRoms;

        static bool MatchesUpdate(SgwGameUpdateInfo u, SgwCatalogGame g) =>
            u.RemoteGame.Platform == g.Platform &&
            u.RemoteGame.GameId == g.GameId &&
            u.RemoteGame.IsTranslationRelease == g.IsTranslationRelease &&
            (g.TranslationReleaseId <= 0 || u.RemoteGame.TranslationReleaseId <= 0 || u.RemoteGame.TranslationReleaseId == g.TranslationReleaseId);

        IEnumerable<SgwCatalogGame> filtered = _activeFilter switch
        {
            CatalogFilterKind.All => allGames,
            CatalogFilterKind.Platform when _activePlatform.HasValue => allGames.Where(g => g.Platform == _activePlatform.Value),
            CatalogFilterKind.Translations => allGames.Where(g => g.IsTranslationRelease || g.HasTranslation || g.IsRussianTranslation),
            CatalogFilterKind.Updates => updatesList.GroupBy(u => $"{u.RemoteGame.Platform}|{u.RemoteGame.GameId}|{u.RemoteGame.IsTranslationRelease}|{u.RemoteGame.TranslationReleaseId}").Select(g => g.First().RemoteGame),
            _ => allGames
        };

        if (_activeModFilter != CatalogModFilterKind.None)
        {
            filtered = _activeModFilter switch
            {
                CatalogModFilterKind.AllMods => filtered.Where(g =>
                    g.HasMods || !string.IsNullOrEmpty(RomModTagExtractor.PrimaryModTag(g.TranslationFileName, g.Title))),
                CatalogModFilterKind.ModRus => filtered.Where(g =>
                    (g.HasMods && (g.IsRussianTranslation || g.HasTranslation || g.IsTranslationRelease)) ||
                    RomModTagExtractor.IsRussianModTag(RomModTagExtractor.PrimaryModTag(g.TranslationFileName, g.Title) ?? string.Empty)),
                CatalogModFilterKind.Rus => filtered.Where(g =>
                    g.IsTranslationRelease || g.HasTranslation || g.IsRussianTranslation),
                _ => filtered
            };
        }

        if (!string.IsNullOrWhiteSpace(_searchQuery))
        {
            string q = _searchQuery.Trim();
            filtered = filtered.Where(g => MatchesQuery(g, q));
        }

        var allFiltered = filtered.ToList();
        int totalCount = allFiltered.Count;
        if (totalCount == 0)
        {
            _paginationRow.IsVisible = false;
            string? err = state.CatalogService.LastCatalogError;
            _emptyLabel.Text = _isLoading
                ? WindosLoc.T("CatalogLoadingMsg")
                : (!string.IsNullOrWhiteSpace(err) && allGames.Count == 0 ? err : WindosLoc.T("CatalogEmptyMsg"));
            _emptyLabel.IsVisible = true;
            return;
        }

        int totalPages = Math.Max(1, (totalCount + PageSize - 1) / PageSize);
        if (_currentPage > totalPages) _currentPage = totalPages;
        if (_currentPage < 1) _currentPage = 1;

        var pageList = allFiltered.Skip((_currentPage - 1) * PageSize).Take(PageSize).ToList();
        _emptyLabel.IsVisible = false;

        foreach (var game in pageList)
        {
            var updateInfo = updatesList.FirstOrDefault(u => MatchesUpdate(u, game));
            var status = state.CatalogService.EvaluateGameStatus(game, library, updatesList);
            if (updateInfo != null && status != SgwEntryStatus.UpdateAvailable)
            {
                status = SgwEntryStatus.UpdateAvailable;
            }
            _cardsWrap.Children.Add(BuildCatalogCard(game, updateInfo, status, coverCt));
        }

        _paginationRow.IsVisible = totalPages > 1;
        _prevPageBtn.IsEnabled = _currentPage > 1;
        _prevPageBtn.Opacity = _currentPage > 1 ? 1.0 : 0.45;
        _nextPageBtn.IsEnabled = _currentPage < totalPages;
        _nextPageBtn.Opacity = _currentPage < totalPages ? 1.0 : 0.45;
        _pageInfoText.Text = WindosUiLoc.Format("CatalogPageFmt", _currentPage, totalPages, totalCount);
    }

    private static bool MatchesQuery(SgwCatalogGame g, string q)
    {
        return g.Title.Contains(q, StringComparison.OrdinalIgnoreCase) ||
               g.CodeName.Contains(q, StringComparison.OrdinalIgnoreCase) ||
               g.SerialId.Contains(q, StringComparison.OrdinalIgnoreCase) ||
               g.EffectiveTranslator.Contains(q, StringComparison.OrdinalIgnoreCase) ||
               g.OriginalTitle.Contains(q, StringComparison.OrdinalIgnoreCase);
    }

    private Control BuildCatalogCard(SgwCatalogGame game, SgwGameUpdateInfo? updateInfo, SgwEntryStatus status, CancellationToken coverCt)
    {
        Color platColor = StormWindosUiState.GetPlatformBadgeColor(game.Platform);
        Color stormGreen = Color.Parse("#10B981");

        var card = new AuroraGlassCard
        {
            Width = 368,
            Margin = new Thickness(0, 0, 12, 12),
            Padding = new Thickness(14),
            SpotlightEnabled = true
        };

        var root = new StackPanel { Spacing = 10 };

        // 1. Header Row: Cover + Title + Badges
        var topRow = new Grid { ColumnDefinitions = new ColumnDefinitions("72,*"), ColumnSpacing = 12 };

        var coverBox = new Border
        {
            Width = 72,
            Height = 86,
            CornerRadius = new CornerRadius(10),
            ClipToBounds = true,
            BorderThickness = new Thickness(1),
            BorderBrush = new SolidColorBrush(Color.FromArgb(140, platColor.R, platColor.G, platColor.B)),
            Background = new LinearGradientBrush
            {
                StartPoint = new RelativePoint(0, 0, RelativeUnit.Relative),
                EndPoint = new RelativePoint(1, 1, RelativeUnit.Relative),
                GradientStops =
                {
                    new GradientStop(Color.FromArgb(80, platColor.R, platColor.G, platColor.B), 0.0),
                    new GradientStop(StormThemeBrushes.IsDark ? Color.FromArgb(180, 12, 16, 28) : Color.FromArgb(225, 241, 245, 249), 1.0)
                }
            }
        };

        var coverLayer = new Grid();
        var placeholderIcon = new AuroraVectorIcon
        {
            Kind = game.HasTranslation ? AuroraIconKind.AiTranslatorSpark : AuroraIconKind.RomCartridge,
            Size = 26,
            CustomColorOverride = new SolidColorBrush(game.IsStormTeam ? stormGreen : platColor),
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center
        };
        coverLayer.Children.Add(placeholderIcon);
        var coverImg = new Image { Stretch = Stretch.UniformToFill };
        coverLayer.Children.Add(coverImg);
        coverBox.Child = coverLayer;
        topRow.Children.Add(coverBox);

        LoadCoverAsync(game, coverImg, placeholderIcon, coverCt);

        var infoCol = new StackPanel { Spacing = 5, VerticalAlignment = VerticalAlignment.Center };
        infoCol.Children.Add(new TextBlock
        {
            Text = game.Title,
            FontSize = 13.5,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.PrimaryText,
            MaxLines = 2,
            TextWrapping = TextWrapping.Wrap,
            TextTrimming = TextTrimming.CharacterEllipsis
        });

        var badges = new WrapPanel { Orientation = Orientation.Horizontal };
        badges.Children.Add(BentoRomCard.CreateTagBadge(game.PlatformName, platColor, true));
        if (game.IsStormTeam)
        {
            badges.Children.Add(BentoRomCard.CreateTagBadge("STORM TEAM", stormGreen, true));
        }
        else if (game.HasTranslation || game.IsRussianTranslation)
        {
            badges.Children.Add(BentoRomCard.CreateTagBadge("RUS", Color.Parse("#EC4899"), true));
        }
        if (game.HasRetroAchievements)
        {
            badges.Children.Add(BentoRomCard.CreateTagBadge("RetroAchievements", Color.Parse("#F59E0B"), true));
        }
        infoCol.Children.Add(badges);

        if (updateInfo != null)
        {
            string reasonKey = updateInfo.Kind switch
            {
                SgwUpdateKind.TranslationAvailable => "CatalogReasonRusAvailable",
                SgwUpdateKind.TranslationUpdate => "CatalogReasonTransUpdate",
                _ => game.IsTranslationRelease ? "CatalogReasonTransUpdate" : "CatalogReasonNewVersion",
            };
            infoCol.Children.Add(new TextBlock
            {
                Text = $"{WindosLoc.T(reasonKey)} ({updateInfo.LocalVersion} -> {updateInfo.RemoteVersion})",
                FontSize = 11,
                FontWeight = FontWeight.SemiBold,
                Foreground = new SolidColorBrush(stormGreen),
                TextWrapping = TextWrapping.Wrap
            });
        }

        topRow.Children.Add(infoCol);
        Grid.SetColumn(infoCol, 1);
        root.Children.Add(topRow);

        // 2. Separator
        root.Children.Add(new Border
        {
            Height = 1,
            Background = StormThemeBrushes.SubtleBorder
        });

        // 3. Aligned Metadata Table (Exact 7 SGW Fields, hiding empty rows)
        var metaGrid = new Grid
        {
            ColumnDefinitions = new ColumnDefinitions("142,*"),
            ColumnSpacing = 8,
            RowSpacing = 3
        };

        void AddMetaRow(string label, string? value, IBrush? valueBrush = null)
        {
            if (string.IsNullOrWhiteSpace(value)) return;
            int r = metaGrid.RowDefinitions.Count;
            metaGrid.RowDefinitions.Add(new RowDefinition(GridLength.Auto));

            var lbl = new TextBlock
            {
                Text = label,
                FontSize = 11,
                Foreground = StormThemeBrushes.SecondaryText,
                TextTrimming = TextTrimming.CharacterEllipsis,
                VerticalAlignment = VerticalAlignment.Top
            };
            var val = new TextBlock
            {
                Text = value,
                FontSize = 11,
                FontWeight = FontWeight.SemiBold,
                Foreground = valueBrush ?? StormThemeBrushes.PrimaryText,
                TextWrapping = TextWrapping.Wrap,
                VerticalAlignment = VerticalAlignment.Top
            };
            metaGrid.Children.Add(lbl);
            Grid.SetRow(lbl, r);
            metaGrid.Children.Add(val);
            Grid.SetRow(val, r);
            Grid.SetColumn(val, 1);
        }

        var splitRegions = SgwCatalogService.SplitRegionStrings(game.Regions);
        if (splitRegions.Count > 0)
        {
            AddMetaRow(WindosLoc.T("CatalogMetaRegion"), string.Join(", ", splitRegions.Select(WindosLoc.LocalizeRegion)));
        }
        AddMetaRow(WindosLoc.T("CatalogMetaVersion"), game.CleanVersion);
        AddMetaRow(WindosLoc.T("CatalogMetaCodeName"), game.CodeName);
        AddMetaRow(WindosLoc.T("CatalogMetaTitleId"), game.SerialId);

        string translatorBase = game.EffectiveTranslator;
        if (!string.IsNullOrWhiteSpace(translatorBase))
        {
            string translatorDisplay = translatorBase;
            if (game.IsStormTeam || game.HasTranslation)
            {
                var extras = new List<string>();
                string transType = game.DisplayTranslationType;
                if (!string.IsNullOrWhiteSpace(transType)) extras.Add(transType);
                if (game.TranslationProgress.HasValue) extras.Add($"{game.TranslationProgress.Value}%");
                if (extras.Count > 0)
                {
                    translatorDisplay = $"{translatorBase} ({string.Join(" ", extras)})";
                }
            }
            AddMetaRow(
                WindosLoc.T("CatalogMetaTranslator"),
                translatorDisplay,
                (game.IsStormTeam || game.HasTranslation) ? new SolidColorBrush(stormGreen) : null);
        }

        AddMetaRow(WindosLoc.T("CatalogMetaTranslationVersion"), game.CleanTranslationVersion);
        if (game.FileSizeBytes > 0 || (!string.IsNullOrWhiteSpace(game.SizeText) && game.DisplaySize != "-"))
        {
            AddMetaRow(WindosLoc.T("CatalogMetaSize"), game.DisplaySize);
        }

        root.Children.Add(metaGrid);

        // 4. Expandable Translation Notes / Changelog / Fixes (for STORM TEAM & translated releases)
        string notes = !string.IsNullOrWhiteSpace(game.TranslationNotes)
            ? game.TranslationNotes
            : string.Join("\n", new[] { game.Changelog, game.Fixes }.Where(s => !string.IsNullOrWhiteSpace(s)).Distinct());

        if (!string.IsNullOrWhiteSpace(notes) && (game.IsStormTeam || game.IsTranslationRelease))
        {
            var notesCard = new Border
            {
                CornerRadius = new CornerRadius(8),
                Padding = new Thickness(10, 7),
                Background = StormThemeBrushes.RowSurface,
                BorderBrush = StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(1),
                Cursor = new Cursor(StandardCursorType.Hand)
            };
            var notesStack = new StackPanel { Spacing = 6 };
            var notesHeader = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto") };
            var notesToggleLabel = new TextBlock
            {
                Text = WindosLoc.T("CatalogNotesShow"),
                FontSize = 11,
                FontWeight = FontWeight.SemiBold,
                Foreground = new SolidColorBrush(stormGreen),
                VerticalAlignment = VerticalAlignment.Center
            };
            var chevron = new TextBlock
            {
                Text = "+",
                FontSize = 12,
                FontWeight = FontWeight.Bold,
                Foreground = new SolidColorBrush(stormGreen),
                VerticalAlignment = VerticalAlignment.Center
            };
            notesHeader.Children.Add(notesToggleLabel);
            notesHeader.Children.Add(chevron);
            Grid.SetColumn(chevron, 1);

            var notesBody = new TextBlock
            {
                Text = notes,
                FontSize = 11,
                Foreground = StormThemeBrushes.BodyText,
                TextWrapping = TextWrapping.Wrap,
                IsVisible = false
            };

            notesStack.Children.Add(notesHeader);
            notesStack.Children.Add(notesBody);
            notesCard.Child = notesStack;

            notesCard.PointerPressed += (_, _) =>
            {
                AuroraTactileFeedbackService.Instance.PlayClick();
                bool expanded = !notesBody.IsVisible;
                notesBody.IsVisible = expanded;
                notesToggleLabel.Text = WindosLoc.T(expanded ? "CatalogNotesHide" : "CatalogNotesShow");
                chevron.Text = expanded ? "-" : "+";
            };
            root.Children.Add(notesCard);
        }

        // 5. Action Button Row (UpdateAvailable: green "Обновить", Installed: green-tinted "Установлена", NotInstalled: red "Скачать")
        bool canDownload = !_isDownloading && (game.FileExists || !string.IsNullOrWhiteSpace(game.DownloadUrl));
        Color stormRed = Color.Parse("#EF4444");

        IBrush btnBg;
        IBrush btnBorder;
        IBrush btnFg;
        string btnLabel;

        switch (status)
        {
            case SgwEntryStatus.UpdateAvailable:
                btnBg = new SolidColorBrush(stormGreen);
                btnBorder = new SolidColorBrush(stormGreen);
                btnFg = Brushes.White;
                btnLabel = WindosLoc.T("CatalogUpdateBtn");
                break;
            case SgwEntryStatus.Installed:
                btnBg = new SolidColorBrush(Color.FromArgb(36, stormGreen.R, stormGreen.G, stormGreen.B));
                btnBorder = new SolidColorBrush(stormGreen);
                btnFg = new SolidColorBrush(stormGreen);
                btnLabel = WindosLoc.T("CatalogInstalledBadge");
                break;
            default:
                btnBg = new SolidColorBrush(stormRed);
                btnBorder = new SolidColorBrush(stormRed);
                btnFg = Brushes.White;
                btnLabel = WindosLoc.T("CatalogDownloadBtn");
                break;
        }

        var actionBtn = new Border
        {
            Height = 36,
            HorizontalAlignment = HorizontalAlignment.Stretch,
            CornerRadius = new CornerRadius(9),
            Background = btnBg,
            BorderBrush = btnBorder,
            BorderThickness = new Thickness(1),
            Opacity = canDownload ? 1.0 : 0.5,
            Cursor = canDownload ? new Cursor(StandardCursorType.Hand) : new Cursor(StandardCursorType.Arrow),
            Child = new TextBlock
            {
                Text = btnLabel,
                FontSize = 12,
                FontWeight = FontWeight.Bold,
                Foreground = btnFg,
                HorizontalAlignment = HorizontalAlignment.Center,
                VerticalAlignment = VerticalAlignment.Center
            }
        };

        if (status == SgwEntryStatus.UpdateAvailable && updateInfo != null)
        {
            ToolTip.SetTip(actionBtn, WindosLoc.T("CatalogUpdateTooltip"));
        }

        if (canDownload)
        {
            actionBtn.PointerPressed += async (_, _) =>
            {
                AuroraTactileFeedbackService.Instance.PlayClick();
                await StartCatalogDownloadAsync(game, updateInfo?.LocalRom);
            };
        }

        root.Children.Add(actionBtn);

        card.Content = root;
        return card;
    }

    protected override void OnDetachedFromVisualTree(VisualTreeAttachmentEventArgs e)
    {
        _coverCts?.Cancel();
        _coverCts?.Dispose();
        _coverCts = null;
        _downloadCts?.Cancel();
        base.OnDetachedFromVisualTree(e);
    }

    private void LoadCoverAsync(SgwCatalogGame game, Image targetImage, Control fallback, CancellationToken ct)
    {
        if (game.GameId <= 0 || ct.IsCancellationRequested) return;
        _ = Task.Run(async () =>
        {
            bool acquired = false;
            try
            {
                await _coverSemaphore.WaitAsync(ct).ConfigureAwait(false);
                acquired = true;
                if (ct.IsCancellationRequested) return;
                string? path = await StormWindosUiState.Instance.CatalogService.GetOrDownloadCoverPathAsync(game, ct).ConfigureAwait(false);
                if (ct.IsCancellationRequested || string.IsNullOrWhiteSpace(path)) return;
                await Dispatcher.UIThread.InvokeAsync(() =>
                {
                    if (ct.IsCancellationRequested) return;
                    var bmp = BitmapHelper.LoadBitmapCached(path);
                    if (bmp != null)
                    {
                        targetImage.Source = bmp;
                        fallback.IsVisible = false;
                    }
                });
            }
            catch (OperationCanceledException)
            {
            }
            finally
            {
                if (acquired) _coverSemaphore.Release();
            }
        }, ct);
    }

    private async Task StartCatalogDownloadAsync(SgwCatalogGame game, WindosRomRecord? replacingRom)
    {
        if (_isDownloading) return;
        _isDownloading = true;
        _downloadCts = new CancellationTokenSource();

        _dlTitleText.Text = string.Format(CultureInfo.InvariantCulture, WindosLoc.T("CatalogDownloadingFmt"), game.Title);
        _dlProgressBar.Value = 0;
        _dlProgressBar.IsIndeterminate = game.FileSizeBytes <= 0;
        _dlStatsText.Text = game.DisplaySize;
        _dlSpeedText.Text = string.Empty;
        _dlPercentText.Text = string.Empty;
        _downloadBanner.IsVisible = true;
        RebuildCards();

        var progress = new Progress<SgwDownloadProgress>(p =>
        {
            Dispatcher.UIThread.Post(() =>
            {
                long total = p.TotalBytes > 0 ? p.TotalBytes : game.FileSizeBytes;
                if (total > 1)
                {
                    _dlProgressBar.IsIndeterminate = false;
                    double pct = Math.Clamp((double)p.DownloadedBytes * 100.0 / total, 0.0, 100.0);
                    _dlProgressBar.Value = pct;
                    _dlStatsText.Text = WindosLoc.Format(
                        "ProgressMbOfMbFmt",
                        p.DownloadedBytes / (1024.0 * 1024.0),
                        total / (1024.0 * 1024.0));
                    _dlPercentText.Text = $"{(int)pct}%";
                }
                else if (!string.IsNullOrWhiteSpace(p.StatusText))
                {
                    _dlStatsText.Text = p.StatusText;
                }
                _dlSpeedText.Text = p.SpeedMbPerSec > 0.05
                    ? string.Format(CultureInfo.InvariantCulture, WindosLoc.T("UpdateSpeedMbFmt"), p.SpeedMbPerSec)
                    : string.Empty;
            });
        });

        try
        {
            var res = await StormWindosUiState.Instance.DownloadCatalogGameAsync(game, replacingRom, progress, _downloadCts.Token);
            if (!res.Success)
            {
                string errText = res.HttpStatusCode == 404
                    ? WindosLoc.T("CatalogHttp404Error")
                    : (res.ErrorMessage ?? WindosLoc.T("CommonError"));
                StormWindosUiState.Instance.NotifyStatus(errText);
            }
        }
        catch (OperationCanceledException)
        {
            StormWindosUiState.Instance.NotifyStatus(WindosLoc.T("CatalogCancelBtn"));
        }
        catch (Exception ex)
        {
            StormWindosUiState.Instance.NotifyStatus(ex.Message);
        }
        finally
        {
            _isDownloading = false;
            _downloadBanner.IsVisible = false;
            _downloadCts?.Dispose();
            _downloadCts = null;
            UpdateChipLabelsAndStyles();
            RebuildCards();
        }
    }

    private static (Border Btn, TextBlock Label) CreateHeaderButton(AuroraIconKind icon, string label, Action onClick)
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
        var row = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 6, VerticalAlignment = VerticalAlignment.Center };
        row.Children.Add(new AuroraVectorIcon { Kind = icon, Size = 14, VerticalAlignment = VerticalAlignment.Center });
        var tb = new TextBlock
        {
            Text = label,
            FontSize = 11.5,
            FontWeight = FontWeight.Medium,
            Foreground = StormThemeBrushes.PrimaryText,
            VerticalAlignment = VerticalAlignment.Center
        };
        row.Children.Add(tb);
        btn.Child = row;
        btn.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            onClick();
        };
        return (btn, tb);
    }
}
