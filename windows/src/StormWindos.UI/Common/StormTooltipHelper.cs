// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia.Controls;
using Avalonia.Controls.Primitives;

namespace StormWindos.UI.Common;

/// <summary>
/// Unified tooltip helper for STORM WINDOS controls.
/// </summary>
public static class StormTooltipHelper
{
    public const int DefaultShowDelayMs = 350;

    public static T Attach<T>(
        T control,
        string? text,
        PlacementMode placement = PlacementMode.Top,
        int showDelayMs = DefaultShowDelayMs) where T : Control
    {
        if (string.IsNullOrWhiteSpace(text))
        {
            ToolTip.SetTip(control, null);
            return control;
        }

        ToolTip.SetTip(control, text.Trim());
        ToolTip.SetShowDelay(control, showDelayMs);
        ToolTip.SetPlacement(control, placement);
        return control;
    }

    public static void SetTip(
        Control control,
        string? text,
        PlacementMode placement = PlacementMode.Top,
        int showDelayMs = DefaultShowDelayMs)
        => Attach(control, text, placement, showDelayMs);
}
