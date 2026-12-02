// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Media.Imaging;
using Avalonia.Platform;
using SkiaSharp;
using StormWindos.Core.Configuration;
using StormWindos.Core.Native;

namespace StormWindos.UI.Views.Emulation;

public sealed record ButtonStylePalette(
    string DisplayName,
    SKColor DeckFill,
    SKColor DpadColor,
    SKColor ButtonAFill,
    SKColor ButtonBFill,
    SKColor TriggerFill,
    SKColor StartSelectFill,
    SKColor GlyphColor,
    SKColor GlowColor
);

public enum OverlaySpecialAction
{
    None = 0,
    CtrlAltDel = 1,
    AltTab = 2,
    WinKey = 3,
    SwapDisk = 4,
    VrCenter = 5,
    VrToggle = 6,
    QuickKey = 7,
}

public readonly record struct OverlayHitbox(StormKeyMask Key, Rect Bounds);

public readonly record struct OverlaySpecialHitbox(
    OverlaySpecialAction Action,
    string Label,
    Rect Bounds,
    uint RetroKey = 0
);

/// <summary>
/// Per-System Overlay & Interactive Button Deck renderer using SkiaSharp.
/// Supports all 12 OverlayBezelStyle and 18 OverlayButtonStyle themes, plus platform-tailored
/// layouts for Tandy VIS Remote, Forte VFX1 VR CyberPuck, Soviet Cyrillic PC/XT keypad,
/// Daewoo Zemmix / SpectraVideo SVI joystick, and Windows NT/2000/XP/OS-2 shortcuts.
/// </summary>
public static class WindosOverlayRenderer
{
    public static ButtonStylePalette GetButtonPalette(OverlayButtonStyle style) => style switch
    {
        OverlayButtonStyle.DosAmber => new("DOS Amber CRT", new SKColor(32, 22, 10, 155), SKColor.Parse("#291D0D"), SKColor.Parse("#D97706"), SKColor.Parse("#B45309"), SKColor.Parse("#92400E"), SKColor.Parse("#451A03"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B")),
        OverlayButtonStyle.DosPhosphor => new("DOS Phosphor Green", new SKColor(12, 28, 16, 155), SKColor.Parse("#142619"), SKColor.Parse("#16A34A"), SKColor.Parse("#15803D"), SKColor.Parse("#166534"), SKColor.Parse("#052E16"), SKColor.Parse("#DCFCE7"), SKColor.Parse("#22C55E")),
        OverlayButtonStyle.MsxClassic => new("MSX Classic Blue", new SKColor(22, 28, 44, 155), SKColor.Parse("#1E293B"), SKColor.Parse("#2563EB"), SKColor.Parse("#1D4ED8"), SKColor.Parse("#3B82F6"), SKColor.Parse("#334155"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#38BDF8")),
        OverlayButtonStyle.Msx2Metallic => new("MSX2 Metallic", new SKColor(36, 42, 56, 150), SKColor.Parse("#334155"), SKColor.Parse("#6366F1"), SKColor.Parse("#4F46E5"), SKColor.Parse("#818CF8"), SKColor.Parse("#475569"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#818CF8")),
        OverlayButtonStyle.MsxTurboRBlack => new("Turbo R Crimson", new SKColor(22, 14, 24, 160), SKColor.Parse("#27272A"), SKColor.Parse("#EC4899"), SKColor.Parse("#DB2777"), SKColor.Parse("#9D174D"), SKColor.Parse("#3F3F46"), SKColor.Parse("#FDF2F8"), SKColor.Parse("#EC4899")),
        OverlayButtonStyle.Win3xClassic => new("Windows 3x Slate", new SKColor(30, 58, 92, 145), SKColor.Parse("#1E3A5F"), SKColor.Parse("#0284C7"), SKColor.Parse("#0369A1"), SKColor.Parse("#38BDF8"), SKColor.Parse("#475569"), SKColor.Parse("#F0F9FF"), SKColor.Parse("#38BDF8")),
        OverlayButtonStyle.Win9xBevel => new("Windows 9x Teal", new SKColor(14, 48, 48, 150), SKColor.Parse("#113333"), SKColor.Parse("#10B981"), SKColor.Parse("#059669"), SKColor.Parse("#14B8A6"), SKColor.Parse("#1F2937"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#10B981")),
        OverlayButtonStyle.MatteDark => new("Matte Dark", new SKColor(18, 20, 26, 165), SKColor.Parse("#272A35"), SKColor.Parse("#323644"), SKColor.Parse("#323644"), SKColor.Parse("#272A35"), SKColor.Parse("#1F222D"), SKColor.Parse("#E2E8F0"), SKColor.Parse("#94A3B8")),
        OverlayButtonStyle.CrystalGlass => new("Crystal Glass", new SKColor(255, 255, 255, 90), new SKColor(226, 232, 240, 135), new SKColor(56, 189, 248, 150), new SKColor(168, 85, 247, 150), new SKColor(203, 213, 225, 135), new SKColor(148, 163, 184, 135), SKColor.Parse("#FFFFFF"), SKColor.Parse("#38BDF8")),
        OverlayButtonStyle.Cyberpunk => new("Cyberpunk", new SKColor(16, 12, 28, 160), SKColor.Parse("#1F1A38"), SKColor.Parse("#FCEE09"), SKColor.Parse("#FF007F"), SKColor.Parse("#00F0FF"), SKColor.Parse("#312E81"), SKColor.Parse("#0B0A10"), SKColor.Parse("#FF007F")),
        OverlayButtonStyle.TandyVisRemote => new("Tandy VIS Remote", new SKColor(22, 24, 32, 165), SKColor.Parse("#2D313E"), SKColor.Parse("#D97706"), SKColor.Parse("#10B981"), SKColor.Parse("#475569"), SKColor.Parse("#374151"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B")),
        OverlayButtonStyle.Vfx1CyberPuck => new("Forte VFX1 CyberPuck", new SKColor(10, 14, 30, 170), SKColor.Parse("#182042"), SKColor.Parse("#00E5FF"), SKColor.Parse("#8B5CF6"), SKColor.Parse("#2563EB"), SKColor.Parse("#1E1B4B"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#00E5FF")),
        OverlayButtonStyle.SovietCyrillicKeys => new("Soviet Cyrillic Keys", new SKColor(24, 32, 22, 165), SKColor.Parse("#2F3B2B"), SKColor.Parse("#16A34A"), SKColor.Parse("#D97706"), SKColor.Parse("#4A5542"), SKColor.Parse("#3A4235"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#4ADE80")),
        OverlayButtonStyle.WinNtWorkstation => new("Windows NT Workstation", new SKColor(24, 32, 54, 160), SKColor.Parse("#1E3A8A"), SKColor.Parse("#2563EB"), SKColor.Parse("#0284C7"), SKColor.Parse("#334155"), SKColor.Parse("#475569"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#38BDF8")),
        OverlayButtonStyle.WinXpLuna => new("Windows XP Luna", new SKColor(20, 52, 122, 155), SKColor.Parse("#1D4ED8"), SKColor.Parse("#22C55E"), SKColor.Parse("#F97316"), SKColor.Parse("#3B82F6"), SKColor.Parse("#16A34A"), SKColor.Parse("#FFFFFF"), SKColor.Parse("#60A5FA")),
        OverlayButtonStyle.IbmOs2Warp => new("IBM OS-2 Warp", new SKColor(14, 22, 44, 165), SKColor.Parse("#1E293B"), SKColor.Parse("#E11D48"), SKColor.Parse("#2563EB"), SKColor.Parse("#0EA5E9"), SKColor.Parse("#334155"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#38BDF8")),
        OverlayButtonStyle.ZemmixSpectraPad => new("Zemmix / SpectraVideo Pad", new SKColor(26, 14, 18, 165), SKColor.Parse("#27272A"), SKColor.Parse("#EF4444"), SKColor.Parse("#F97316"), SKColor.Parse("#DC2626"), SKColor.Parse("#3F3F46"), SKColor.Parse("#FFF7ED"), SKColor.Parse("#F97316")),
        _ => new("STORM NEON", new SKColor(14, 16, 32, 150), SKColor.Parse("#1E293B"), SKColor.Parse("#6366F1"), SKColor.Parse("#8B5CF6"), SKColor.Parse("#06B6D4"), SKColor.Parse("#334155"), SKColor.Parse("#FFFFFF"), SKColor.Parse("#22D3EE")),
    };

    public static List<OverlayHitbox> ComputeHitboxes(int width, int height, SystemOverlayProfile profile)
        => ComputeHitboxes(width, height, profile, WindosPlatform.None);

    public static List<OverlayHitbox> ComputeHitboxes(int width, int height, SystemOverlayProfile profile, WindosPlatform platform)
    {
        var boxes = new List<OverlayHitbox>();
        if (!profile.ShowControlsDeck || width < 120 || height < 120) return boxes;

        double s = Math.Clamp(profile.Scale, 0.5, 2.0);
        double deckH = Math.Clamp(height * 0.19 * s, 72, 155);
        double cy = height - deckH * 0.54;

        // D-Pad / Joystick on left
        double dpadR = Math.Clamp(deckH * 0.34, 24, 50);
        double dpadCx = Math.Clamp(width * 0.085, dpadR + 14, 128);
        double arm = dpadR * 0.72;
        boxes.Add(new(StormKeyMask.Up, new Rect(dpadCx - arm * 0.5, cy - dpadR, arm, arm)));
        boxes.Add(new(StormKeyMask.Down, new Rect(dpadCx - arm * 0.5, cy + dpadR - arm, arm, arm)));
        boxes.Add(new(StormKeyMask.Left, new Rect(dpadCx - dpadR, cy - arm * 0.5, arm, arm)));
        boxes.Add(new(StormKeyMask.Right, new Rect(dpadCx + dpadR - arm, cy - arm * 0.5, arm, arm)));

        // A & B on right (guaranteed zero overlap + configurable spacing & separate A/B mode)
        double btnR = Math.Clamp(deckH * 0.21, 16, 32);
        double spacingFactor = Math.Clamp(profile.AbSpacingPercent, 95, 200) / 100.0;
        double distX = btnR * (profile.SeparateABButtons ? 2.65 : 2.35) * spacingFactor;
        double abBaseX = width - Math.Clamp(width * 0.105, btnR * 2.8 + 16, 155);
        double bCx = abBaseX - distX * 0.55;
        double aCx = abBaseX + distX * 0.45;
        double bCy = profile.SeparateABButtons ? cy + btnR * 0.30 : cy + btnR * 0.35;
        double aCy = profile.SeparateABButtons ? cy - btnR * 0.55 : cy - btnR * 0.45;
        boxes.Add(new(StormKeyMask.B, new Rect(bCx - btnR, bCy - btnR, btnR * 2, btnR * 2)));
        boxes.Add(new(StormKeyMask.A, new Rect(aCx - btnR, aCy - btnR, btnR * 2, btnR * 2)));

        // Select & Start pills in lower strip
        double pillW = Math.Clamp(58 * s, 44, 86);
        double pillH = Math.Clamp(18 * s, 14, 24);
        double pillY = height - pillH - 10;
        boxes.Add(new(StormKeyMask.Select, new Rect(Math.Max(14, dpadCx - pillW * 0.5), pillY, pillW, pillH)));
        boxes.Add(new(StormKeyMask.Start, new Rect(Math.Min(width - pillW - 14, abBaseX - pillW * 0.5), pillY, pillW, pillH)));

        // L & R mouse / shoulder / function triggers
        if (profile.ShowLR)
        {
            double trigW = Math.Clamp(72 * s, 52, 102);
            double trigH = Math.Clamp(22 * s, 18, 30);
            double trigY = height - deckH - trigH * 0.4;
            boxes.Add(new(StormKeyMask.L, new Rect(18, trigY, trigW, trigH)));
            boxes.Add(new(StormKeyMask.R, new Rect(width - trigW - 18, trigY, trigW, trigH)));
        }

        return boxes;
    }

    public static List<OverlaySpecialHitbox> ComputeSpecialHitboxes(
        int width, int height, SystemOverlayProfile profile, WindosPlatform platform)
    {
        var list = new List<OverlaySpecialHitbox>();
        if (width < 220 || height < 140) return list;

        double s = Math.Clamp(profile.Scale, 0.5, 2.0);
        double deckH = Math.Clamp(height * 0.19 * s, 72, 155);
        double pillH = Math.Clamp(20 * s, 16, 26);
        double y = height - pillH - 10;
        double centerX = width * 0.5;

        bool isVr = platform == WindosPlatform.ForteVfx1 || profile.ButtonStyle == OverlayButtonStyle.Vfx1CyberPuck;
        bool isWorkstation = platform is WindosPlatform.Windows3x or WindosPlatform.Windows9x or WindosPlatform.WindowsNt
            or WindosPlatform.Windows2000 or WindosPlatform.WindowsXp or WindosPlatform.IbmOs2
            || profile.ButtonStyle is OverlayButtonStyle.WinNtWorkstation or OverlayButtonStyle.WinXpLuna or OverlayButtonStyle.IbmOs2Warp;
        bool isVis = platform == WindosPlatform.TandyVis || profile.ButtonStyle == OverlayButtonStyle.TandyVisRemote;

        if (profile.ShowControlsDeck)
        {
            if (isVr)
            {
                double pw = Math.Clamp(74 * s, 56, 98);
                list.Add(new(OverlaySpecialAction.VrCenter, "HEAD RST", new Rect(centerX - pw - 4, y, pw, pillH)));
                list.Add(new(OverlaySpecialAction.VrToggle, "VR 3D", new Rect(centerX + 4, y, pw, pillH)));
            }
            else if (isWorkstation)
            {
                double pw = Math.Clamp(68 * s, 50, 92);
                double gap = 6;
                double total = pw * 3 + gap * 2;
                double x0 = centerX - total * 0.5;
                list.Add(new(OverlaySpecialAction.CtrlAltDel, "C+A+DEL", new Rect(x0, y, pw, pillH)));
                list.Add(new(OverlaySpecialAction.WinKey, platform == WindosPlatform.IbmOs2 ? "OS/2" : "WIN", new Rect(x0 + pw + gap, y, pw, pillH)));
                list.Add(new(OverlaySpecialAction.SwapDisk, "DISK", new Rect(x0 + (pw + gap) * 2, y, pw, pillH)));
            }
            else if (isVis)
            {
                double pw = Math.Clamp(72 * s, 54, 96);
                list.Add(new(OverlaySpecialAction.SwapDisk, "DISC SWAP", new Rect(centerX - pw * 0.5, y, pw, pillH)));
            }
        }

        if (profile.ShowQuickKeyboard && width >= 360)
        {
            (string Label, OverlaySpecialAction Act, uint Rk)[] keys =
            [
                ("ESC", OverlaySpecialAction.QuickKey, 27),
                ("TAB", OverlaySpecialAction.QuickKey, 9),
                ("SPACE", OverlaySpecialAction.QuickKey, 32),
                ("ENTER", OverlaySpecialAction.QuickKey, 13),
                ("F1", OverlaySpecialAction.QuickKey, 282),
                ("C+A+DEL", OverlaySpecialAction.CtrlAltDel, 0),
                ("DISK", OverlaySpecialAction.SwapDisk, 0),
            ];
            double kw = Math.Clamp(44 * s, 32, 58);
            double kh = Math.Clamp(20 * s, 16, 26);
            double gap = 5;
            double totalW = keys.Length * kw + (keys.Length - 1) * gap;
            double kx = centerX - totalW * 0.5;
            double ky = profile.ShowControlsDeck ? Math.Max(8, height - deckH - kh - 10) : height - kh - 12;
            for (int i = 0; i < keys.Length; i++)
            {
                double wItem = keys[i].Label.Length > 4 ? kw + 12 : kw;
                list.Add(new(keys[i].Act, keys[i].Label, new Rect(kx, ky, wItem, kh), keys[i].Rk));
                kx += wItem + gap;
            }
        }

        return list;
    }

    public static WriteableBitmap RenderOverlayBitmap(
        int width,
        int height,
        Rect screenRect,
        WindosPlatform platform,
        SystemOverlayProfile profile,
        uint pressedMask)
    {
        int w = Math.Max(64, width);
        int h = Math.Max(64, height);
        var wb = new WriteableBitmap(new PixelSize(w, h), new Vector(96, 96), PixelFormat.Bgra8888, AlphaFormat.Premul);

        using var locked = wb.Lock();
        var info = new SKImageInfo(w, h, SKColorType.Bgra8888, SKAlphaType.Premul);
        using var surface = SKSurface.Create(info, locked.Address, locked.RowBytes);
        var canvas = surface.Canvas;
        canvas.Clear(SKColors.Transparent);

        byte alpha = (byte)Math.Clamp((int)(profile.Opacity * 255f), 25, 255);
        var pal = GetButtonPalette(profile.ButtonStyle);

        // 1. Bezel Frame Overlay around screenRect (12 styles)
        DrawBezelOverlay(canvas, screenRect, profile.OverlayLayout, pal, alpha);

        // 2. Interactive / Live Status Button Deck (18 button themes + platform-specific legends)
        if (profile.ShowControlsDeck)
        {
            var hitboxes = ComputeHitboxes(w, h, profile, platform);
            DrawButtonDeck(canvas, w, h, profile, pal, hitboxes, pressedMask, alpha, platform);
        }

        // 3. Special Platform Action Pills & Quick Keyboard Bar
        var specials = ComputeSpecialHitboxes(w, h, profile, platform);
        foreach (var sp in specials)
        {
            var r = new SKRect((float)sp.Bounds.X, (float)sp.Bounds.Y, (float)sp.Bounds.Right, (float)sp.Bounds.Bottom);
            SKColor fill = sp.Action switch
            {
                OverlaySpecialAction.CtrlAltDel => SKColor.Parse("#991B1B"),
                OverlaySpecialAction.VrCenter or OverlaySpecialAction.VrToggle => SKColor.Parse("#0E7490"),
                OverlaySpecialAction.SwapDisk => SKColor.Parse("#1D4ED8"),
                _ => pal.StartSelectFill,
            };
            DrawPillButton(canvas, r, fill.WithAlpha(alpha), pal.GlyphColor.WithAlpha(alpha), sp.Label, pressed: false, pal.GlowColor);
        }

        canvas.Flush();
        return wb;
    }

    public static WriteableBitmap RenderPreviewBitmap(int width, int height, WindosPlatform platform, SystemOverlayProfile profile)
    {
        var wb = new WriteableBitmap(new PixelSize(width, height), new Vector(96, 96), PixelFormat.Bgra8888, AlphaFormat.Premul);
        using var locked = wb.Lock();
        var info = new SKImageInfo(width, height, SKColorType.Bgra8888, SKAlphaType.Premul);
        using var surface = SKSurface.Create(info, locked.Address, locked.RowBytes);
        var canvas = surface.Canvas;
        canvas.Clear(SKColor.Parse("#0B0D16"));

        var pal = GetButtonPalette(profile.ButtonStyle);
        var screenRect = new Rect(18, 10, width - 36, height * 0.50);
        DrawBezelOverlay(canvas, screenRect, profile.OverlayLayout, pal, 240);

        if (profile.ShowControlsDeck)
        {
            var miniProfile = new SystemOverlayProfile
            {
                OverlayLayout = profile.OverlayLayout,
                ButtonStyle = profile.ButtonStyle,
                Opacity = profile.Opacity,
                Scale = 0.72f,
                ShowControlsDeck = true,
                ShowLR = profile.ShowLR,
                ShowQuickKeyboard = false,
                SeparateABButtons = profile.SeparateABButtons,
                AbSpacingPercent = profile.AbSpacingPercent
            };
            var hitboxes = ComputeHitboxes(width, height, miniProfile, platform);
            DrawButtonDeck(canvas, width, height, miniProfile, pal, hitboxes, (uint)(StormKeyMask.A | StormKeyMask.Right), 240, platform);
        }

        canvas.Flush();
        return wb;
    }

    private static void DrawBezelOverlay(SKCanvas canvas, Rect screenRect, OverlayBezelStyle style, ButtonStylePalette pal, byte alpha)
    {
        if (style == OverlayBezelStyle.None) return;

        var r = new SKRect((float)screenRect.X - 4, (float)screenRect.Y - 4, (float)screenRect.Right + 4, (float)screenRect.Bottom + 4);
        var rr = new SKRoundRect(r, 8f, 8f);

        SKColor frameCol = style switch
        {
            OverlayBezelStyle.StormNeonDeck or OverlayBezelStyle.CyberGrid or OverlayBezelStyle.ForteVfx1Hud => pal.GlowColor,
            OverlayBezelStyle.TandyVisDeck => SKColor.Parse("#F59E0B"),
            OverlayBezelStyle.SovietPcTerminal => SKColor.Parse("#4ADE80"),
            OverlayBezelStyle.WorkstationNtBezel => SKColor.Parse("#38BDF8"),
            _ => SKColor.Parse("#94A3B8"),
        };

        float strokeW = style switch
        {
            OverlayBezelStyle.MinimalFrame => 1.0f,
            OverlayBezelStyle.StormNeonDeck or OverlayBezelStyle.CyberGrid or OverlayBezelStyle.ForteVfx1Hud => 2.4f,
            OverlayBezelStyle.CrtMonitor or OverlayBezelStyle.SovietPcTerminal or OverlayBezelStyle.WorkstationNtBezel => 2.2f,
            _ => 1.5f,
        };

        using var stroke = new SKPaint
        {
            Style = SKPaintStyle.Stroke,
            StrokeWidth = strokeW,
            Color = frameCol.WithAlpha(alpha),
            IsAntialias = true
        };
        canvas.DrawRoundRect(rr, stroke);

        switch (style)
        {
            case OverlayBezelStyle.StormNeonDeck:
            case OverlayBezelStyle.ForteVfx1Hud:
            {
                using var glow = new SKPaint
                {
                    Style = SKPaintStyle.Stroke,
                    StrokeWidth = 4.5f,
                    Color = frameCol.WithAlpha((byte)(alpha / 3)),
                    MaskFilter = SKMaskFilter.CreateBlur(SKBlurStyle.Normal, 5f),
                    IsAntialias = true
                };
                canvas.DrawRoundRect(rr, glow);
                if (style == OverlayBezelStyle.ForteVfx1Hud)
                {
                    // VR HUD optical reticle ticks at top/bottom/sides
                    using var hudPaint = new SKPaint { Color = frameCol.WithAlpha(alpha), StrokeWidth = 2f, IsAntialias = true };
                    canvas.DrawLine(r.MidX - 18, r.Top - 3, r.MidX + 18, r.Top - 3, hudPaint);
                    canvas.DrawLine(r.MidX - 18, r.Bottom + 3, r.MidX + 18, r.Bottom + 3, hudPaint);
                    canvas.DrawLine(r.Left - 3, r.MidY - 14, r.Left - 3, r.MidY + 14, hudPaint);
                    canvas.DrawLine(r.Right + 3, r.MidY - 14, r.Right + 3, r.MidY + 14, hudPaint);
                }
                break;
            }
            case OverlayBezelStyle.CyberGrid:
            {
                using var cornerPaint = new SKPaint { Color = frameCol.WithAlpha(alpha), StrokeWidth = 3f, IsAntialias = true };
                float cl = 14f;
                canvas.DrawLine(r.Left, r.Top, r.Left + cl, r.Top, cornerPaint);
                canvas.DrawLine(r.Left, r.Top, r.Left, r.Top + cl, cornerPaint);
                canvas.DrawLine(r.Right - cl, r.Top, r.Right, r.Top, cornerPaint);
                canvas.DrawLine(r.Right, r.Top, r.Right, r.Top + cl, cornerPaint);
                canvas.DrawLine(r.Left, r.Bottom, r.Left + cl, r.Bottom, cornerPaint);
                canvas.DrawLine(r.Left, r.Bottom - cl, r.Left, r.Bottom, cornerPaint);
                canvas.DrawLine(r.Right - cl, r.Bottom, r.Right, r.Bottom, cornerPaint);
                canvas.DrawLine(r.Right, r.Bottom - cl, r.Right, r.Bottom, cornerPaint);
                break;
            }
            case OverlayBezelStyle.CrtMonitor:
            case OverlayBezelStyle.SovietPcTerminal:
            {
                var inner = r;
                inner.Inflate(-3f, -3f);
                using var innerPaint = new SKPaint { Style = SKPaintStyle.Stroke, StrokeWidth = 1f, Color = frameCol.WithAlpha((byte)(alpha * 0.45)), IsAntialias = true };
                canvas.DrawRoundRect(new SKRoundRect(inner, 6f), innerPaint);
                if (style == OverlayBezelStyle.SovietPcTerminal)
                {
                    using var rivet = new SKPaint { Color = frameCol.WithAlpha(alpha), IsAntialias = true };
                    canvas.DrawCircle(r.Left + 6, r.Top + 6, 2f, rivet);
                    canvas.DrawCircle(r.Right - 6, r.Top + 6, 2f, rivet);
                    canvas.DrawCircle(r.Left + 6, r.Bottom - 6, 2f, rivet);
                    canvas.DrawCircle(r.Right - 6, r.Bottom - 6, 2f, rivet);
                }
                break;
            }
            case OverlayBezelStyle.TandyVisDeck:
            {
                using var bar = new SKPaint { Color = SKColor.Parse("#F59E0B").WithAlpha((byte)(alpha * 0.7)), StrokeWidth = 2f, IsAntialias = true };
                canvas.DrawLine(r.Left + 12, r.Bottom + 3, r.Right - 12, r.Bottom + 3, bar);
                break;
            }
            case OverlayBezelStyle.WorkstationNtBezel:
            {
                var outer = r;
                outer.Inflate(3f, 3f);
                using var hi = new SKPaint { Style = SKPaintStyle.Stroke, StrokeWidth = 1.2f, Color = new SKColor(226, 232, 240, (byte)(alpha * 0.6)), IsAntialias = true };
                canvas.DrawRoundRect(new SKRoundRect(outer, 9f), hi);
                break;
            }
        }
    }

    private static void DrawButtonDeck(
        SKCanvas canvas,
        int w,
        int h,
        SystemOverlayProfile profile,
        ButtonStylePalette pal,
        List<OverlayHitbox> hitboxes,
        uint pressedMask,
        byte alpha,
        WindosPlatform platform)
    {
        if (profile.OverlayLayout is OverlayBezelStyle.GlassDeck or OverlayBezelStyle.StormNeonDeck or OverlayBezelStyle.RetroPlastic
            or OverlayBezelStyle.TandyVisDeck or OverlayBezelStyle.ForteVfx1Hud or OverlayBezelStyle.SovietPcTerminal or OverlayBezelStyle.WorkstationNtBezel)
        {
            float deckH = (float)Math.Clamp(h * 0.19 * profile.Scale, 60, 150);
            var deckRect = new SKRect(10, h - deckH - 4, w - 10, h - 4);
            var deckColor = pal.DeckFill.WithAlpha((byte)Math.Clamp((int)(pal.DeckFill.Alpha * (alpha / 255f)), 25, 210));
            using var deckPaint = new SKPaint { Color = deckColor, IsAntialias = true };
            canvas.DrawRoundRect(new SKRoundRect(deckRect, 14f), deckPaint);

            using var rim = new SKPaint
            {
                Style = SKPaintStyle.Stroke,
                StrokeWidth = 1.2f,
                Color = pal.GlowColor.WithAlpha((byte)(alpha * 0.45)),
                IsAntialias = true
            };
            canvas.DrawRoundRect(new SKRoundRect(deckRect, 14f), rim);
        }

        // Draw SVI / Zemmix joystick base ring if applicable
        if (profile.ButtonStyle == OverlayButtonStyle.ZemmixSpectraPad ||
            platform is WindosPlatform.DaewooZemmix or WindosPlatform.SpectraVideoSv318 or WindosPlatform.SpectraVideoSv328)
        {
            var up = hitboxes.FirstOrDefault(b => b.Key == StormKeyMask.Up);
            var down = hitboxes.FirstOrDefault(b => b.Key == StormKeyMask.Down);
            if (up.Bounds.Width > 0 && down.Bounds.Height > 0)
            {
                float cx = (float)(up.Bounds.X + up.Bounds.Width * 0.5);
                float cy = (float)((up.Bounds.Y + down.Bounds.Bottom) * 0.5);
                float rad = (float)((down.Bounds.Bottom - up.Bounds.Y) * 0.55);
                using var ring = new SKPaint { Style = SKPaintStyle.Stroke, StrokeWidth = 2f, Color = pal.GlowColor.WithAlpha((byte)(alpha * 0.55)), IsAntialias = true };
                canvas.DrawCircle(cx, cy, rad, ring);
            }
        }

        var labels = ResolveLabels(profile.ButtonStyle, platform);

        foreach (var box in hitboxes)
        {
            bool pressed = (pressedMask & (uint)box.Key) != 0;
            var r = new SKRect((float)box.Bounds.X, (float)box.Bounds.Y, (float)box.Bounds.Right, (float)box.Bounds.Bottom);

            if (box.Key is StormKeyMask.A or StormKeyMask.B)
            {
                SKColor fill = box.Key == StormKeyMask.A ? pal.ButtonAFill : pal.ButtonBFill;
                if (pressed) fill = pal.GlowColor;
                string lbl = box.Key == StormKeyMask.A ? labels.A : labels.B;
                DrawRoundButton(canvas, r.MidX, r.MidY, r.Width * 0.46f, fill.WithAlpha(alpha), pal.GlyphColor.WithAlpha(alpha), lbl, pressed, pal.GlowColor);
            }
            else if (box.Key is StormKeyMask.Start or StormKeyMask.Select)
            {
                SKColor fill = pressed ? pal.GlowColor : pal.StartSelectFill;
                string label = box.Key == StormKeyMask.Start ? labels.Start : labels.Select;
                DrawPillButton(canvas, r, fill.WithAlpha(alpha), pal.GlyphColor.WithAlpha(alpha), label, pressed, pal.GlowColor);
            }
            else if (box.Key is StormKeyMask.L or StormKeyMask.R)
            {
                SKColor fill = pressed ? pal.GlowColor : pal.TriggerFill;
                string label = box.Key == StormKeyMask.L ? labels.L : labels.R;
                DrawPillButton(canvas, r, fill.WithAlpha(alpha), pal.GlyphColor.WithAlpha(alpha), label, pressed, pal.GlowColor);
            }
            else
            {
                SKColor fill = pressed ? pal.GlowColor : pal.DpadColor;
                string arrow = box.Key switch
                {
                    StormKeyMask.Up => "^",
                    StormKeyMask.Down => "v",
                    StormKeyMask.Left => "<",
                    _ => ">",
                };
                DrawDpadSegment(canvas, r, fill.WithAlpha(alpha), pal.GlyphColor.WithAlpha(alpha), arrow, pressed);
            }
        }
    }

    private static (string A, string B, string L, string R, string Start, string Select) ResolveLabels(
        OverlayButtonStyle style, WindosPlatform platform)
    {
        if (style == OverlayButtonStyle.TandyVisRemote || platform == WindosPlatform.TandyVis)
            return ("1", "2", "PREV", "NEXT", "PLAY", "MENU");

        if (style == OverlayButtonStyle.Vfx1CyberPuck || platform == WindosPlatform.ForteVfx1)
            return ("FIRE", "ALT", "SL", "SR", "MENU", "CNTR");

        if (style == OverlayButtonStyle.SovietCyrillicKeys ||
            platform is WindosPlatform.Iskra1030 or WindosPlatform.Poisk or WindosPlatform.ElektronikaMs1502)
            return ("А", "Б", "F1", "F2", "ВВОД", "ПРБ");

        if (style == OverlayButtonStyle.ZemmixSpectraPad ||
            platform is WindosPlatform.DaewooZemmix or WindosPlatform.SpectraVideoSv318 or WindosPlatform.SpectraVideoSv328)
            return ("T1", "T2", "F1", "F2", "RUN", "MODE");

        if (style is OverlayButtonStyle.WinNtWorkstation or OverlayButtonStyle.WinXpLuna or OverlayButtonStyle.IbmOs2Warp ||
            platform is WindosPlatform.WindowsNt or WindosPlatform.Windows2000 or WindosPlatform.WindowsXp or WindosPlatform.IbmOs2)
            return ("LMB", "RMB", "ALT", "TAB", "ENTER", "ESC");

        return ("A", "B", "L", "R", "START", "SELECT");
    }

    private static void DrawRoundButton(SKCanvas canvas, float cx, float cy, float radius, SKColor fill, SKColor glyphCol, string text, bool pressed, SKColor glow)
    {
        if (pressed)
        {
            using var gp = new SKPaint { Color = glow.WithAlpha(160), MaskFilter = SKMaskFilter.CreateBlur(SKBlurStyle.Normal, 6f), IsAntialias = true };
            canvas.DrawCircle(cx, cy, radius + 3f, gp);
        }
        using (var p = new SKPaint
        {
            Shader = SKShader.CreateRadialGradient(new SKPoint(cx - radius * 0.25f, cy - radius * 0.25f), radius * 1.3f, [fill, new SKColor((byte)(fill.Red * 0.65), (byte)(fill.Green * 0.65), (byte)(fill.Blue * 0.65), fill.Alpha)], SKShaderTileMode.Clamp),
            IsAntialias = true
        })
        {
            canvas.DrawCircle(cx, cy, radius, p);
        }
        using var border = new SKPaint { Style = SKPaintStyle.Stroke, StrokeWidth = 1.4f, Color = new SKColor(255, 255, 255, 140), IsAntialias = true };
        canvas.DrawCircle(cx, cy, radius, border);

        float fontSize = text.Length > 2 ? Math.Max(8f, radius * 0.56f) : Math.Max(10f, radius * 0.90f);
        using var tf = SKTypeface.FromFamilyName("Segoe UI", SKFontStyleWeight.Bold, SKFontStyleWidth.Normal, SKFontStyleSlant.Upright);
        using var font = new SKFont(tf, fontSize);
        using var tp = new SKPaint { Color = glyphCol, IsAntialias = true };
        var fm = font.Metrics;
        float textY = cy - (fm.Ascent + fm.Descent) * 0.5f;
        canvas.DrawText(text, cx, textY, SKTextAlign.Center, font, tp);
    }

    private static void DrawPillButton(SKCanvas canvas, SKRect rect, SKColor fill, SKColor glyphCol, string text, bool pressed, SKColor glow)
    {
        if (pressed)
        {
            using var gp = new SKPaint { Color = glow.WithAlpha(150), MaskFilter = SKMaskFilter.CreateBlur(SKBlurStyle.Normal, 5f), IsAntialias = true };
            canvas.DrawRoundRect(new SKRoundRect(rect, rect.Height * 0.5f), gp);
        }
        using var p = new SKPaint { Color = fill, IsAntialias = true };
        canvas.DrawRoundRect(new SKRoundRect(rect, rect.Height * 0.5f), p);
        using var border = new SKPaint { Style = SKPaintStyle.Stroke, StrokeWidth = 1.1f, Color = new SKColor(255, 255, 255, 130), IsAntialias = true };
        canvas.DrawRoundRect(new SKRoundRect(rect, rect.Height * 0.5f), border);

        using var tf = SKTypeface.FromFamilyName("Segoe UI", SKFontStyleWeight.Bold, SKFontStyleWidth.Normal, SKFontStyleSlant.Upright);
        using var font = new SKFont(tf, Math.Clamp(rect.Height * 0.52f, 8f, 11.5f));
        using var tp = new SKPaint { Color = glyphCol, IsAntialias = true };
        var fm = font.Metrics;
        float textY = rect.MidY - (fm.Ascent + fm.Descent) * 0.5f;
        canvas.DrawText(text, rect.MidX, textY, SKTextAlign.Center, font, tp);
    }

    private static void DrawDpadSegment(SKCanvas canvas, SKRect rect, SKColor fill, SKColor glyphCol, string arrow, bool pressed)
    {
        using var p = new SKPaint { Color = fill, IsAntialias = true };
        canvas.DrawRoundRect(new SKRoundRect(rect, 5f), p);
        using var border = new SKPaint { Style = SKPaintStyle.Stroke, StrokeWidth = pressed ? 1.6f : 1.0f, Color = new SKColor(255, 255, 255, 110), IsAntialias = true };
        canvas.DrawRoundRect(new SKRoundRect(rect, 5f), border);

        using var tf = SKTypeface.FromFamilyName("Consolas", SKFontStyleWeight.Bold, SKFontStyleWidth.Normal, SKFontStyleSlant.Upright);
        using var font = new SKFont(tf, Math.Clamp(rect.Height * 0.56f, 9f, 13f));
        using var tp = new SKPaint { Color = glyphCol, IsAntialias = true };
        var fm = font.Metrics;
        float textY = rect.MidY - (fm.Ascent + fm.Descent) * 0.5f;
        canvas.DrawText(arrow, rect.MidX, textY, SKTextAlign.Center, font, tp);
    }
}
