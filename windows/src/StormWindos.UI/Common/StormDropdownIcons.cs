// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia.Controls;
using Avalonia.Controls.Templates;
using Avalonia.Layout;
using Avalonia.Media.Imaging;
using Avalonia.Platform;

namespace StormWindos.UI.Common;

public sealed record DropdownOptionItem(string Label, string IconFile)
{
    public override string ToString() => Label;
}

public static class StormDropdownIcons
{
    private static readonly Dictionary<string, Bitmap?> Cache = new(StringComparer.OrdinalIgnoreCase);

    public static string GetSgwRegionIconFile(string? regionCode)
    {
        string norm = (regionCode ?? string.Empty).Trim().ToUpperInvariant();
        return norm switch
        {
            "" or "ALL" => "ic_reg_all.png",
            "US" or "USA" or "U" => "ic_reg_usa.png",
            "EU" or "EUR" or "EUROPE" or "E" => "ic_reg_eur.png",
            "JP" or "JPN" or "JAPAN" or "J" => "ic_reg_jpn.png",
            "WW" or "WORLD" or "W" or "WLD" => "ic_reg_ww.png",
            "BR" or "BRA" or "BRAZIL" => "ic_reg_bra.png",
            "KR" or "KOR" or "KOREA" => "ic_reg_kor.png",
            _ => "ic_reg_ww.png",
        };
    }

    public static string GetSgwSourceIconFile(string? sourceKey)
    {
        string norm = (sourceKey ?? string.Empty).Trim().ToUpperInvariant();
        if (string.IsNullOrEmpty(norm) || norm == "ALL") return "ic_src_all.png";
        if (norm is "STORM_TEAM" or "STORM TEAM" || norm.Contains("STORM TEAM", StringComparison.Ordinal) || norm.Contains("STORM_TEAM", StringComparison.Ordinal))
        {
            return "ic_src_storm_team.png";
        }
        if (norm == "TRANSLATIONS") return "ic_cat_translations.png";
        if (norm == "INSTALLED") return "ic_src_installed.png";
        return "ic_src_other_team.png";
    }

    public static Bitmap? Load(string iconFile)
    {
        if (string.IsNullOrWhiteSpace(iconFile)) return null;
        if (Cache.TryGetValue(iconFile, out var cached)) return cached;
        try
        {
            var uri = new Uri($"avares://StormWindos.UI/Assets/Icons/Dropdowns/{iconFile}");
            if (AssetLoader.Exists(uri))
            {
                using var stream = AssetLoader.Open(uri);
                var bmp = new Bitmap(stream);
                Cache[iconFile] = bmp;
                return bmp;
            }
        }
        catch { }
        Cache[iconFile] = null;
        return null;
    }

    public static readonly IDataTemplate ItemTemplate = new FuncDataTemplate<DropdownOptionItem>((item, _) =>
    {
        var row = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 8,
            VerticalAlignment = VerticalAlignment.Center,
        };
        if (item != null)
        {
            var bmp = Load(item.IconFile);
            if (bmp != null)
            {
                row.Children.Add(new Image
                {
                    Source = bmp,
                    Width = 18,
                    Height = 18,
                    Stretch = Avalonia.Media.Stretch.Uniform,
                    VerticalAlignment = VerticalAlignment.Center,
                });
            }
            row.Children.Add(new TextBlock
            {
                Text = item.Label,
                VerticalAlignment = VerticalAlignment.Center,
                TextTrimming = Avalonia.Media.TextTrimming.CharacterEllipsis,
            });
        }
        return row;
    }, supportsRecycling: false);
}
