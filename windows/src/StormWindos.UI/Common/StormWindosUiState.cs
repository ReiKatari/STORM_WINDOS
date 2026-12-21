// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia.Media;
using StormWindos.Core.Configuration;
using StormWindos.Core.Engine;
using StormWindos.Core.Library;
using StormWindos.Core.Localization;
using StormWindos.Core.Native;
using StormWindos.Core.Subsystems;

namespace StormWindos.UI.Common;

public enum NavSectionKind
{
    Library = 0,
    Favorites = 1,
    Recent = 2,
    SkinsAndOverlays = 3,
    Achievements = 4,
    Settings = 5,
    Catalog = 6,
    Netplay = 7,
    PlayerStats = 8,
}

public enum GbcaViewMode
{
    BentoCards = 0,
    CollectorTable = 1,
}

public sealed class StormWindosUiState
{
    private static readonly Lazy<StormWindosUiState> s_instance = new(() => new StormWindosUiState());
    public static StormWindosUiState Instance => s_instance.Value;

    public GbcaAppSettings Settings { get; }
    public WindosRomLibrary Library { get; }
    public WindosEmulatorSession Emulator { get; }
    public WindosCheatService Cheats { get; }
    public RetroAchievementsService RetroAchievements { get; }
    public SgwCatalogService CatalogService { get; }

    public IReadOnlyList<SgwCatalogGame> CatalogGames { get; private set; } = [];
    public IReadOnlyDictionary<string, SgwGameUpdateInfo> AvailableRomUpdates { get; private set; } =
        new Dictionary<string, SgwGameUpdateInfo>(StringComparer.OrdinalIgnoreCase);

    public NavSectionKind ActiveNavSection { get; private set; } = NavSectionKind.Library;
    public GbcaPlatformFilter ActiveFilter { get; private set; } = GbcaPlatformFilter.All;
    public string? ActivePlatformGroupFilter { get; private set; }
    public WindosPlatform? ActivePlatformFilter { get; private set; }
    public bool IsFavoritesFilterActive { get; private set; }
    public bool IsExoFilterActive { get; private set; }
    public bool IsWithAchievementsFilterActive { get; private set; }
    public string? ActiveModFilter { get; private set; }
    public GbcaSortMode ActiveSort { get; private set; } = GbcaSortMode.Title;
    public GbcaViewMode ActiveViewMode { get; private set; } = GbcaViewMode.BentoCards;
    public string SearchQuery { get; private set; } = string.Empty;

    private readonly object _metricsLock = new();
    private GbcaFrameMetrics _lastMetrics;

    public WindosRomRecord? SelectedRom { get; private set; }
    public bool IsEmulationActive { get; private set; }
    public bool IsPaused { get; private set; }
    public bool IsHiddenToTray { get; private set; }
    public bool IsFullscreen { get; private set; }
    public GbcaFrameMetrics LastMetrics
    {
        get { lock (_metricsLock) return _lastMetrics; }
        set { lock (_metricsLock) _lastMetrics = value; }
    }

    public event Action? StateChanged;
    public event Action<WindosRomRecord?>? RomSelected;
    public event Action<WindosRomRecord>? EmulationStarted;
    public event Action? EmulationStopped;
    public event Action<NavSectionKind>? NavSectionChanged;
    public event Action? FilterChanged;
    public event Action? SkinOrOverlayChanged;
    public event Action? TvCalibrationChanged;
    public event Action? TvCalibrationPreviewRequested;
    public void NotifyTvCalibrationChanged() => TvCalibrationChanged?.Invoke();
    public void RequestTvCalibrationPreview() => TvCalibrationPreviewRequested?.Invoke();
    public event Action? UiScaleChanged;
    public event Action? FullscreenToggled;
    public event Action<bool>? FullscreenChanged;
    public event Action<bool>? UpdateCheckRequested;
    public event Action<WindosRomRecord, int>? RomModalRequested;
    public event Action<WindosRomRecord>? CoverViewerRequested;
    public event Action<bool>? HiddenToTrayChanged;
    public event Action? SettingsSaved;
    public event Action<string>? StatusNotification;
    public event Action? RomUpdatesChanged;
    public event Action<int>? SettingsTabRequested;
    public event Action? CatalogUpdatesRequested;
    public event Action<WindosRomRecord>? DeleteRomRequested;

    public void RequestDeleteRom(WindosRomRecord rom)
    {
        if (rom == null || rom.IsCloudSgw) return;
        DeleteRomRequested?.Invoke(rom);
    }

    private StormWindosUiState()
    {
        Settings = WindosSettingsStore.Load();
        Library = new WindosRomLibrary();
        Emulator = new WindosEmulatorSession();
        Cheats = new WindosCheatService();
        RetroAchievements = new RetroAchievementsService();
        CatalogService = new SgwCatalogService();

        Library.SyncFavoritesAndRecents(Settings);
        SyncServicesFromSettings();

        Library.LibraryChanged += () =>
        {
            Library.SyncFavoritesAndRecents(Settings);
            if (Settings.ShowLibretroCovers)
            {
                _ = Library.PreloadAllMissingCoversAsync();
            }
            void NotifyOnUi()
            {
                if (SelectedRom == null && Library.AllRoms.Count > 0)
                {
                    SelectRom(Library.AllRoms[0]);
                }
                RecomputeLibraryUpdates();
                StateChanged?.Invoke();
            }
            if (Avalonia.Threading.Dispatcher.UIThread.CheckAccess())
            {
                NotifyOnUi();
            }
            else
            {
                Avalonia.Threading.Dispatcher.UIThread.Post(NotifyOnUi);
            }
        };

        Emulator.FrameCompleted += metrics => LastMetrics = metrics;
        Emulator.StatusMessage += msg => NotifyStatus(msg);
    }

    public void SyncServicesFromSettings()
    {
        RetroAchievements.Username = Settings.RetroAchievementsUsername;
        RetroAchievements.Token = Settings.RetroAchievementsToken;
        RetroAchievements.IsHardcoreMode = Settings.RetroAchievementsHardcoreMode;
        RetroAchievements.IsRichPresenceEnabled = Settings.RetroAchievementsRichPresence;
        RetroAchievements.Points = Settings.RetroAchievementsPoints;
        RetroAchievements.SoftcorePoints = Settings.RetroAchievementsSoftcorePoints;
        RetroAchievements.Rank = Settings.RetroAchievementsRank;
        RetroAchievements.IsEnabled = Settings.RetroAchievementsEnabled;
        RetroAchievements.IsEncoreMode = Settings.RetroAchievementsEncoreMode;
        RetroAchievements.IsUnofficialEnabled = Settings.RetroAchievementsUnofficial;
        RetroAchievements.NotificationsEnabled = Settings.RetroAchievementsNotifications;
        RetroAchievements.LeaderboardsEnabled = Settings.RetroAchievementsLeaderboards;
        RetroAchievements.ShowLeaderboardPopups = Settings.RetroAchievementsShowLeaderboardPopups;
    }

    public void SetHardcoreModeFromUi(bool enabled)
    {
        Settings.RetroAchievementsHardcoreMode = enabled;
        if (enabled)
        {
            Settings.RetroAchievementsRichPresence = true;
            Settings.RetroAchievementsLeaderboards = true;
            Settings.RetroAchievementsUnofficial = false;
        }
        SyncServicesFromSettings();
        WindosSettingsStore.Save(Settings);
        if (IsEmulationActive)
        {
            Emulator.SetHardcoreMode(enabled, Settings, Cheats, RetroAchievements);
        }
        SettingsSaved?.Invoke();
        StateChanged?.Invoke();
    }

    public void SaveSettings(bool notify = false)
    {
        WindosSettingsStore.Save(Settings);
        SyncServicesFromSettings();
        if (IsEmulationActive)
        {
            Emulator.ApplySettings(Settings, RetroAchievements.IsHardcoreMode);
        }
        SettingsSaved?.Invoke();
        SkinOrOverlayChanged?.Invoke();
        if (notify) NotifyStatus(WindosLoc.T("UiConfigSaved"));
    }

    public void NotifyStatus(string message) => StatusNotification?.Invoke(message ?? string.Empty);

    public void SelectRom(WindosRomRecord? rom)
    {
        SelectedRom = rom;
        if (Avalonia.Threading.Dispatcher.UIThread.CheckAccess())
        {
            RomSelected?.Invoke(rom);
        }
        else
        {
            Avalonia.Threading.Dispatcher.UIThread.Post(() => RomSelected?.Invoke(rom));
        }
        if (rom != null && Settings.ShowLibretroCovers && string.IsNullOrWhiteSpace(rom.CoverLocalPath))
        {
            _ = Library.EnsureCoverArtAsync(rom);
        }
    }

    public void RequestSettingsTab(int tabIndex)
    {
        if (Avalonia.Threading.Dispatcher.UIThread.CheckAccess())
        {
            SettingsTabRequested?.Invoke(tabIndex);
        }
        else
        {
            Avalonia.Threading.Dispatcher.UIThread.Post(() => SettingsTabRequested?.Invoke(tabIndex));
        }
    }

    public void SetNavSection(NavSectionKind section)
    {
        ActiveNavSection = section;
        if (section == NavSectionKind.Favorites)
        {
            ActiveFilter = GbcaPlatformFilter.Favorites;
            ActivePlatformGroupFilter = null;
            ActivePlatformFilter = null;
            IsFavoritesFilterActive = true;
            IsExoFilterActive = false;
            IsWithAchievementsFilterActive = false;
            FilterChanged?.Invoke();
        }
        else if (section is NavSectionKind.Library or NavSectionKind.Recent && (ActiveFilter == GbcaPlatformFilter.Favorites || IsFavoritesFilterActive))
        {
            ActiveFilter = GbcaPlatformFilter.All;
            IsFavoritesFilterActive = false;
            FilterChanged?.Invoke();
        }
        NavSectionChanged?.Invoke(section);
        StateChanged?.Invoke();
    }

    public void SetFilter(GbcaPlatformFilter filter)
    {
        ActiveFilter = filter;
        IsFavoritesFilterActive = filter == GbcaPlatformFilter.Favorites;
        IsExoFilterActive = false;
        IsWithAchievementsFilterActive = false;
        ActivePlatformGroupFilter = null;
        ActivePlatformFilter = filter switch
        {
            GbcaPlatformFilter.MsDos => WindosPlatform.MsDos,
            GbcaPlatformFilter.Msx => WindosPlatform.Msx,
            GbcaPlatformFilter.Msx2 => WindosPlatform.Msx2,
            GbcaPlatformFilter.Msx2Plus => WindosPlatform.Msx2Plus,
            GbcaPlatformFilter.MsxTurboR => WindosPlatform.MsxTurboR,
            GbcaPlatformFilter.Windows3x => WindosPlatform.Windows3x,
            GbcaPlatformFilter.Windows9x => WindosPlatform.Windows9x,
            _ => null
        };
        if (filter == GbcaPlatformFilter.All)
        {
            ActiveModFilter = null;
        }
        FilterChanged?.Invoke();
        StateChanged?.Invoke();
    }

    public void SetPlatformGroupFilter(string? groupKey)
    {
        if (string.IsNullOrWhiteSpace(groupKey) ||
            string.Equals(ActivePlatformGroupFilter, groupKey, StringComparison.OrdinalIgnoreCase))
        {
            ActivePlatformGroupFilter = null;
            ActivePlatformFilter = null;
        }
        else
        {
            ActivePlatformGroupFilter = groupKey;
            ActivePlatformFilter = null;
        }
        FilterChanged?.Invoke();
        StateChanged?.Invoke();
    }

    public void SetPlatformFilter(
        WindosPlatform? platform,
        bool favoritesOnly = false,
        bool exoOnly = false,
        bool? withAchievementsOnly = null,
        string? platformGroup = null)
    {
        ActivePlatformFilter = platform;
        ActivePlatformGroupFilter = platform.HasValue
            ? WindosUiLoc.GetPlatformGroupKey(platform.Value)
            : platformGroup;
        IsFavoritesFilterActive = favoritesOnly;
        IsExoFilterActive = exoOnly;
        if (withAchievementsOnly.HasValue)
        {
            IsWithAchievementsFilterActive = withAchievementsOnly.Value;
        }
        ActiveFilter = favoritesOnly
            ? GbcaPlatformFilter.Favorites
            : platform switch
            {
                WindosPlatform.MsDos => GbcaPlatformFilter.MsDos,
                WindosPlatform.Msx => GbcaPlatformFilter.Msx,
                WindosPlatform.Msx2 => GbcaPlatformFilter.Msx2,
                WindosPlatform.Msx2Plus => GbcaPlatformFilter.Msx2Plus,
                WindosPlatform.MsxTurboR => GbcaPlatformFilter.MsxTurboR,
                WindosPlatform.Windows3x => GbcaPlatformFilter.Windows3x,
                WindosPlatform.Windows9x => GbcaPlatformFilter.Windows9x,
                _ => GbcaPlatformFilter.All
            };
        if (platform == null && string.IsNullOrWhiteSpace(ActivePlatformGroupFilter) &&
            !favoritesOnly && !exoOnly && !IsWithAchievementsFilterActive)
        {
            ActiveModFilter = null;
        }
        FilterChanged?.Invoke();
        StateChanged?.Invoke();
    }

    public void ToggleExoFilter()
    {
        IsExoFilterActive = !IsExoFilterActive;
        FilterChanged?.Invoke();
        StateChanged?.Invoke();
    }

    public void ToggleWithAchievementsFilter()
    {
        IsWithAchievementsFilterActive = !IsWithAchievementsFilterActive;
        FilterChanged?.Invoke();
        StateChanged?.Invoke();
    }

    public void SetModFilter(string? modFilter)
    {
        ActiveModFilter = string.Equals(ActiveModFilter, modFilter, StringComparison.OrdinalIgnoreCase)
            ? null
            : (string.IsNullOrWhiteSpace(modFilter) ? null : modFilter);
        FilterChanged?.Invoke();
        StateChanged?.Invoke();
    }

    public void SetSort(GbcaSortMode sort)
    {
        ActiveSort = sort;
        FilterChanged?.Invoke();
        StateChanged?.Invoke();
    }

    public void SetViewMode(GbcaViewMode mode)
    {
        ActiveViewMode = mode;
        StateChanged?.Invoke();
    }

    public void SetSearchQuery(string query)
    {
        SearchQuery = query ?? string.Empty;
        FilterChanged?.Invoke();
        StateChanged?.Invoke();
    }

    public void ToggleFavorite(WindosRomRecord rom)
    {
        Library.ToggleFavorite(rom, Settings);
        WindosSettingsStore.Save(Settings);
        StateChanged?.Invoke();
    }

    public bool DeleteLocalRom(WindosRomRecord rom)
    {
        if (rom == null || rom.IsCloudSgw) return false;
        if (IsEmulationActive && string.Equals(Emulator.ActiveRomKey, Path.GetFileNameWithoutExtension(rom.FilePath), StringComparison.OrdinalIgnoreCase))
        {
            StopEmulation();
        }
        bool ok = Library.DeleteRom(rom);
        if (ok)
        {
            if (SelectedRom != null && string.Equals(SelectedRom.FilePath, rom.FilePath, StringComparison.OrdinalIgnoreCase))
            {
                SelectRom(Library.AllRoms.FirstOrDefault());
            }
            StateChanged?.Invoke();
        }
        return ok;
    }

    public bool StartEmulation(WindosRomRecord? rom = null)
    {
        var target = rom ?? SelectedRom;
        if (target == null)
        {
            NotifyStatus(WindosLoc.T("UiSelectOrDropRom"));
            return false;
        }

        if (target.IsCloudSgw && !File.Exists(target.FilePath))
        {
            string cacheDir = Path.Combine(StormWindos.Core.Paths.StormWindosPaths.CacheDirectory, "sgw_stream_cache");
            Directory.CreateDirectory(cacheDir);
            string safeName = StormWindos.Core.Paths.StormWindosPaths.SanitizeFileKey(
                string.IsNullOrWhiteSpace(target.FileName) ? $"{target.Title}.zip" : target.FileName);
            string cachedFile = Path.Combine(cacheDir, $"{target.SgwGameId}_{safeName}");
            if (File.Exists(cachedFile) && new FileInfo(cachedFile).Length > 0)
            {
                target.FilePath = cachedFile;
            }
            else
            {
                NotifyStatus($"{WindosLoc.T("CatalogDoneMsgFmt").Replace("{0}", target.GetDisplayTitle())}...");
                _ = Task.Run(async () =>
                {
                    try
                    {
                        using var http = new HttpClient { Timeout = TimeSpan.FromMinutes(10) };
                        http.DefaultRequestHeaders.UserAgent.ParseAdd(SgwCatalogService.UserAgentHeader);
                        using var resp = await http.GetAsync(target.SgwDownloadUrl, HttpCompletionOption.ResponseHeadersRead).ConfigureAwait(false);
                        resp.EnsureSuccessStatusCode();
                        string tmp = cachedFile + ".part";
                        await using (var src = await resp.Content.ReadAsStreamAsync().ConfigureAwait(false))
                        await using (var dst = File.Create(tmp))
                        {
                            await src.CopyToAsync(dst).ConfigureAwait(false);
                        }
                        File.Move(tmp, cachedFile, overwrite: true);
                        target.FilePath = cachedFile;
                        await Avalonia.Threading.Dispatcher.UIThread.InvokeAsync(() => StartEmulation(target));
                    }
                    catch (Exception ex)
                    {
                        await Avalonia.Threading.Dispatcher.UIThread.InvokeAsync(() =>
                            NotifyStatus($"{WindosLoc.Format("UiLaunchFailedFmt", target.FileName)}: {ex.Message}"));
                    }
                });
                return false;
            }
        }

        SelectRom(target);
        bool ok = Emulator.LoadAndStartRom(target, Settings, Cheats, RetroAchievements);
        if (!ok)
        {
            NotifyStatus(WindosLoc.Format("UiLaunchFailedFmt", target.FileName));
            return false;
        }

        Library.RecordPlay(target, Settings);
        string raHash = !string.IsNullOrWhiteSpace(Emulator.LoadedRaHash)
            ? Emulator.LoadedRaHash
            : target.RaHash;
        if (string.IsNullOrWhiteSpace(raHash))
        {
            raHash = RetroAchievements.ComputeRomHash(target.FilePath, target.Platform);
        }
        if (!string.IsNullOrWhiteSpace(raHash))
        {
            target.RaHash = raHash;
        }
        if (RetroAchievements.IsEnabled && RetroAchievements.IsLoggedIn && !string.IsNullOrWhiteSpace(raHash))
        {
            _ = Task.Run(async () =>
            {
                var session = await RetroAchievements.FetchGameSessionAsync(raHash).ConfigureAwait(false);
                if (session != null && IsEmulationActive)
                {
                    await Emulator.ActivateRaSessionAsync(session, raHash).ConfigureAwait(false);
                    NotifyStatus(WindosLoc.Format("UiRaSummaryFmt", session.GameTitle, session.UnlockedCount, session.TotalCount, session.EarnedPoints));
                }
            });
        }

        WindosSettingsStore.Save(Settings);
        IsEmulationActive = true;
        IsPaused = false;
        EmulationStarted?.Invoke(target);
        StateChanged?.Invoke();
        return true;
    }

    public void StartRomFromPath(string romPath)
    {
        var rec = Library.ImportSingleFile(romPath);
        if (rec != null)
        {
            StartEmulation(rec);
        }
        else
        {
            NotifyStatus(WindosLoc.Format("UiUnsupportedFileFmt", Path.GetFileName(romPath)));
        }
    }

    public void StopEmulation()
    {
        Emulator.Stop();
        IsEmulationActive = false;
        IsPaused = false;
        EmulationStopped?.Invoke();
        StateChanged?.Invoke();
    }

    public void TogglePause()
    {
        if (!IsEmulationActive) return;
        IsPaused = !IsPaused;
        Emulator.SetPaused(IsPaused);
        StateChanged?.Invoke();
    }

    public void SetPaused(bool paused)
    {
        if (!IsEmulationActive) return;
        IsPaused = paused;
        Emulator.SetPaused(paused);
        StateChanged?.Invoke();
    }

    public void SetHiddenToTray(bool hidden)
    {
        if (IsHiddenToTray == hidden) return;
        IsHiddenToTray = hidden;
        if (IsEmulationActive)
        {
            Emulator.SetPaused(hidden || IsPaused);
        }
        HiddenToTrayChanged?.Invoke(hidden);
        StateChanged?.Invoke();
    }

    public void ApplyLiveCheats()
    {
        if (!IsEmulationActive || Emulator.NativeContext == nint.Zero) return;
        bool allowed = !Emulator.IsHardcoreMode && RetroAchievements.IsFeatureAllowedInCurrentMode("cheats");
        Cheats.ApplyToNative(Emulator.NativeContext, allowed);
    }

    public void NotifySkinOrOverlayChanged()
    {
        WindosSettingsStore.Save(Settings);
        if (IsEmulationActive)
        {
            Emulator.ApplySettings(Settings, RetroAchievements.IsHardcoreMode);
        }
        SkinOrOverlayChanged?.Invoke();
        StateChanged?.Invoke();
    }

    public void NotifyUiScaleChanged() => UiScaleChanged?.Invoke();
    public void RequestToggleFullscreen() => FullscreenToggled?.Invoke();

    public void SetFullscreen(bool active)
    {
        IsFullscreen = active;
        FullscreenChanged?.Invoke(active);
    }

    public void RequestUpdateCheck(bool manual = true) => UpdateCheckRequested?.Invoke(manual);
    public void RequestCatalogUpdates()
    {
        SetNavSection(NavSectionKind.Catalog);
        CatalogUpdatesRequested?.Invoke();
    }
    public void RequestRomModal(WindosRomRecord rom, int tabIndex = 0) => RomModalRequested?.Invoke(rom, tabIndex);
    public void RequestCoverViewer(WindosRomRecord rom) => CoverViewerRequested?.Invoke(rom);

    public SgwGameUpdateInfo? GetUpdateForRom(WindosRomRecord? rom)
    {
        if (rom == null || string.IsNullOrWhiteSpace(rom.FilePath)) return null;
        return AvailableRomUpdates.TryGetValue(rom.FilePath, out var info) ? info : null;
    }

    public void RecomputeLibraryUpdates()
    {
        if (CatalogGames.Count == 0)
        {
            AvailableRomUpdates = new Dictionary<string, SgwGameUpdateInfo>(StringComparer.OrdinalIgnoreCase);
            RomUpdatesChanged?.Invoke();
            return;
        }
        AvailableRomUpdates = CatalogService.FindUpdatesForLibrary(Library.AllRoms, CatalogGames);
        RomUpdatesChanged?.Invoke();
    }

    public async Task RefreshCatalogAndUpdatesAsync(bool forceRefresh = false, CancellationToken ct = default)
    {
        var games = await CatalogService.GetCatalogAsync(forceRefresh, ct).ConfigureAwait(false);
        CatalogGames = games;
        var updates = CatalogService.FindUpdatesForLibrary(Library.AllRoms, games);
        AvailableRomUpdates = updates;
        await Avalonia.Threading.Dispatcher.UIThread.InvokeAsync(() =>
        {
            RomUpdatesChanged?.Invoke();
            StateChanged?.Invoke();
        });
    }

    public async Task<SgwDownloadResult> DownloadCatalogGameAsync(
        SgwCatalogGame game,
        WindosRomRecord? replacingRom = null,
        IProgress<SgwDownloadProgress>? progress = null,
        CancellationToken ct = default)
    {
        if (replacingRom != null && IsEmulationActive &&
            string.Equals(Emulator.ActiveRomKey, replacingRom.FileName, StringComparison.OrdinalIgnoreCase))
        {
            await Avalonia.Threading.Dispatcher.UIThread.InvokeAsync(StopEmulation);
        }

        bool wasSelected = replacingRom != null && SelectedRom != null &&
                           string.Equals(SelectedRom.FilePath, replacingRom.FilePath, StringComparison.OrdinalIgnoreCase);

        var res = await CatalogService.DownloadOrUpdateRomAsync(game, Settings, Library, replacingRom, progress, ct).ConfigureAwait(false);
        if (res.Success)
        {
            var refreshedUpdates = CatalogGames.Count > 0
                ? CatalogService.FindUpdatesForLibrary(Library.AllRoms, CatalogGames)
                : new Dictionary<string, SgwGameUpdateInfo>(StringComparer.OrdinalIgnoreCase);
            AvailableRomUpdates = refreshedUpdates;

            await Avalonia.Threading.Dispatcher.UIThread.InvokeAsync(() =>
            {
                if (wasSelected && res.NewRecord != null)
                {
                    SelectRom(res.NewRecord);
                }
                RomUpdatesChanged?.Invoke();
                StateChanged?.Invoke();
                NotifyStatus(string.Format(System.Globalization.CultureInfo.InvariantCulture,
                    StormWindos.Core.Localization.WindosLoc.T("CatalogDoneMsgFmt"),
                    res.NewRecord?.GetDisplayTitle() ?? game.Title));
            });
        }
        return res;
    }

    public (int TotalModCount, List<(string Tag, int Count)> Options) GetAvailableModOptions()
        => RomModTagExtractor.CollectAvailableModOptions(Library.AllRoms);

    public IReadOnlyList<WindosRomRecord> GetFilteredRoms()
    {
        var localList = Library.Query(SearchQuery, GbcaPlatformFilter.All, ActiveSort).ToList();
        var list = localList;
        if (Settings.SgwDirectPlayEnabled && CatalogGames.Count > 0)
        {
            var localNames = new HashSet<string>(localList.Select(r => r.FileName.ToLowerInvariant()), StringComparer.Ordinal);
            var localTitles = new HashSet<string>(localList.Select(r => $"{r.Platform}:{r.GetCleanTitleBeforeYear().ToLowerInvariant()}"), StringComparer.Ordinal);
            string qLow = SearchQuery.Trim().ToLowerInvariant();
            foreach (var g in CatalogGames)
            {
                if (string.IsNullOrWhiteSpace(g.DownloadUrl)) continue;
                string fn = string.IsNullOrWhiteSpace(g.TranslationFileName) ? $"{g.Title}.zip" : g.TranslationFileName;
                if (localNames.Contains(fn.ToLowerInvariant())) continue;
                string tk = $"{g.Platform}:{g.Title.ToLowerInvariant()}";
                if (localTitles.Contains(tk)) continue;
                if (!string.IsNullOrEmpty(qLow) &&
                    !g.Title.Contains(qLow, StringComparison.OrdinalIgnoreCase) &&
                    !fn.Contains(qLow, StringComparison.OrdinalIgnoreCase)) continue;
                localTitles.Add(tk);
                list.Add(new WindosRomRecord
                {
                    FilePath = string.Empty,
                    FileName = fn,
                    Platform = g.Platform,
                    Title = g.Title,
                    RomSize = (uint)Math.Clamp(g.FileSizeBytes, 0L, uint.MaxValue),
                    IsCloudSgw = true,
                    SgwGameId = g.GameId,
                    SgwDownloadUrl = g.DownloadUrl,
                    SgwCoverUrl = g.CoverUrl,
                    SgwTranslatorTeam = g.EffectiveTranslator,
                });
            }
        }
        if (ActivePlatformFilter.HasValue)
        {
            var plat = ActivePlatformFilter.Value;
            list = list.Where(r => r.Platform == plat).ToList();
        }
        else if (!string.IsNullOrWhiteSpace(ActivePlatformGroupFilter))
        {
            var groupKey = ActivePlatformGroupFilter;
            list = list.Where(r => string.Equals(WindosUiLoc.GetPlatformGroupKey(r.Platform), groupKey, StringComparison.OrdinalIgnoreCase)).ToList();
        }
        if (IsFavoritesFilterActive || ActiveNavSection == NavSectionKind.Favorites)
        {
            list = list.Where(r => r.IsFavorite).ToList();
        }
        if (IsExoFilterActive)
        {
            list = list.Where(r => r.IsExoCollection).ToList();
        }
        if (IsWithAchievementsFilterActive)
        {
            list = list.Where(r => r.RaGameId > 0 || !string.IsNullOrWhiteSpace(r.RaHash)).ToList();
        }
        if (!string.IsNullOrWhiteSpace(ActiveModFilter))
        {
            list = list.Where(r => RomModTagExtractor.MatchesFilter(r.FileName, r.Title, ActiveModFilter)).ToList();
        }
        if (ActiveNavSection == NavSectionKind.Recent)
        {
            return list.Where(r => r.PlayCount > 0).OrderByDescending(r => r.LastPlayedUtc).ToList();
        }
        return list;
    }

    public string ResolveEffectiveCoreName(WindosPlatform platform)
    {
        _ = platform;
        return "STORM CORE";
    }

    public static Color GetPlatformBadgeColor(WindosPlatform platform) => platform switch
    {
        WindosPlatform.MsDos => Color.Parse("#F59E0B"),
        WindosPlatform.IbmPcJr => Color.Parse("#FB923C"),
        WindosPlatform.TandyVis => Color.Parse("#14B8A6"),
        WindosPlatform.Windows3x => Color.Parse("#06B6D4"),
        WindosPlatform.Windows9x => Color.Parse("#10B981"),
        WindosPlatform.Msx => Color.Parse("#3B82F6"),
        WindosPlatform.Msx2 => Color.Parse("#6366F1"),
        WindosPlatform.Msx2Plus => Color.Parse("#8B5CF6"),
        WindosPlatform.MsxTurboR => Color.Parse("#EC4899"),
        WindosPlatform.SpectraVideoSv318 => Color.Parse("#2DD4BF"),
        _ => Color.Parse("#64748B"),
    };
}
