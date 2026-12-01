// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Media.Imaging;
using Avalonia.Platform;
using SkiaSharp;
using StormWindos.Core.Configuration;
using StormWindos.Core.Localization;
using StormWindos.Core.Native;
using StormWindos.UI.Common;

namespace StormWindos.UI.Views.Emulation;

public enum HardwareShellForm
{
    DosCrt = 0,
    DosLaptop = 1,
    MsxDesktop = 2,
    MsxTower = 3,
    WindowsCrt = 4,
    Aurora = 5,
}

public sealed record ConsoleSkinPalette(
    string DisplayName,
    SKColor BodyTop,
    SKColor BodyBottom,
    SKColor BezelOuter,
    SKColor BezelInner,
    SKColor AccentColor,
    SKColor SecondaryTrim,
    SKColor TextColor,
    SKColor PowerLedColor,
    HardwareShellForm Form,
    bool IsTranslucent,
    bool IsMetallic,
    string BrandTitle
)
{
    public bool IsNeon => Form == HardwareShellForm.Aurora;
}

/// <summary>
/// SkiaSharp photorealistic 3D chassis renderer for 31 custom PC, MSX and Windows workstation skins + None.
/// </summary>
public static class WindosConsoleSkinRenderer
{
    public static ConsoleSkinPalette GetPalette(WindosHardwareSkin skin) => skin switch
    {
        // MS-DOS & Classic x86 PCs (9)
        WindosHardwareSkin.DosClassicCrt => new("DOS Classic CRT Monitor", SKColor.Parse("#D6D1C2"), SKColor.Parse("#A69F8F"), SKColor.Parse("#7C776B"), SKColor.Parse("#23252A"), SKColor.Parse("#38BDF8"), SKColor.Parse("#475569"), SKColor.Parse("#E2E8F0"), SKColor.Parse("#22C55E"), HardwareShellForm.DosCrt, false, false, "IBM PC MS-DOS"),
        WindosHardwareSkin.DosIbm5150 => new("IBM PC 5150", SKColor.Parse("#DFD8C8"), SKColor.Parse("#B3AA95"), SKColor.Parse("#595650"), SKColor.Parse("#1F2024"), SKColor.Parse("#F59E0B"), SKColor.Parse("#334155"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), HardwareShellForm.DosCrt, false, false, "IBM 5150 PC-DOS"),
        WindosHardwareSkin.DosIbmXt5160 => new("IBM PC XT 5160", SKColor.Parse("#D8D0BD"), SKColor.Parse("#A89E8A"), SKColor.Parse("#54524D"), SKColor.Parse("#1E1F23"), SKColor.Parse("#EF4444"), SKColor.Parse("#4B5563"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), HardwareShellForm.DosCrt, false, false, "IBM XT 5160"),
        WindosHardwareSkin.DosIbmAt5170 => new("IBM PC AT 5170", SKColor.Parse("#CECABD"), SKColor.Parse("#9B9587"), SKColor.Parse("#4B5563"), SKColor.Parse("#181A20"), SKColor.Parse("#38BDF8"), SKColor.Parse("#1E293B"), SKColor.Parse("#F1F5F9"), SKColor.Parse("#F59E0B"), HardwareShellForm.DosCrt, false, false, "IBM AT 80286"),
        WindosHardwareSkin.DosCompaqPortable => new("Compaq Portable", SKColor.Parse("#BFB8A8"), SKColor.Parse("#8D8576"), SKColor.Parse("#3F3E3A"), SKColor.Parse("#17191C"), SKColor.Parse("#10B981"), SKColor.Parse("#334155"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#22C55E"), HardwareShellForm.DosLaptop, false, false, "COMPAQ PORTABLE"),
        WindosHardwareSkin.DosTurbo486Dx => new("Turbo 486DX2-66", SKColor.Parse("#E2E8F0"), SKColor.Parse("#94A3B8"), SKColor.Parse("#475569"), SKColor.Parse("#111827"), SKColor.Parse("#22C55E"), SKColor.Parse("#2563EB"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), HardwareShellForm.DosCrt, false, true, "TURBO 486DX2-66"),
        WindosHardwareSkin.DosPentiumMmx => new("Pentium MMX Workstation", SKColor.Parse("#CBD5E1"), SKColor.Parse("#64748B"), SKColor.Parse("#334155"), SKColor.Parse("#0F172A"), SKColor.Parse("#06B6D4"), SKColor.Parse("#6366F1"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#38BDF8"), HardwareShellForm.DosCrt, false, true, "PENTIUM MMX"),
        WindosHardwareSkin.DosThinkPadRetro => new("Retro ThinkPad 701", SKColor.Parse("#27272A"), SKColor.Parse("#111114"), SKColor.Parse("#3F3F46"), SKColor.Parse("#09090B"), SKColor.Parse("#EF4444"), SKColor.Parse("#52525B"), SKColor.Parse("#F4F4F5"), SKColor.Parse("#22C55E"), HardwareShellForm.DosLaptop, false, false, "THINKPAD DOS"),
        WindosHardwareSkin.DosAmberTerminal => new("Amber Phosphor CRT", SKColor.Parse("#3A2B18"), SKColor.Parse("#1D140A"), SKColor.Parse("#D97706"), SKColor.Parse("#120D06"), SKColor.Parse("#F59E0B"), SKColor.Parse("#78350F"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B"), HardwareShellForm.DosCrt, false, false, "AMBER PHOSPHOR CRT"),

        // MSX1 (6)
        WindosHardwareSkin.MsxSonyHitBit75 => new("Sony HitBit HB-75", SKColor.Parse("#2B2F3A"), SKColor.Parse("#14171E"), SKColor.Parse("#475569"), SKColor.Parse("#0F1117"), SKColor.Parse("#38BDF8"), SKColor.Parse("#1E293B"), SKColor.Parse("#E2E8F0"), SKColor.Parse("#EF4444"), HardwareShellForm.MsxDesktop, false, true, "SONY HITBIT MSX"),
        WindosHardwareSkin.MsxPhilipsVg8020 => new("Philips VG-8020", SKColor.Parse("#475569"), SKColor.Parse("#1E293B"), SKColor.Parse("#64748B"), SKColor.Parse("#111827"), SKColor.Parse("#F59E0B"), SKColor.Parse("#334155"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), HardwareShellForm.MsxDesktop, false, false, "PHILIPS VG-8020 MSX"),
        WindosHardwareSkin.MsxYamahaCx5m => new("Yamaha CX5M Music PC", SKColor.Parse("#1F242D"), SKColor.Parse("#0D1017"), SKColor.Parse("#52525B"), SKColor.Parse("#0A0C10"), SKColor.Parse("#A855F7"), SKColor.Parse("#27272A"), SKColor.Parse("#F3E8FF"), SKColor.Parse("#22C55E"), HardwareShellForm.MsxDesktop, false, true, "YAMAHA CX5M FM"),
        WindosHardwareSkin.MsxCanonV20 => new("Canon V-20", SKColor.Parse("#272C36"), SKColor.Parse("#151820"), SKColor.Parse("#4B5563"), SKColor.Parse("#0F1218"), SKColor.Parse("#EF4444"), SKColor.Parse("#374151"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), HardwareShellForm.MsxDesktop, false, false, "CANON V-20 MSX"),
        WindosHardwareSkin.MsxToshibaHx10 => new("Toshiba HX-10", SKColor.Parse("#374151"), SKColor.Parse("#181C24"), SKColor.Parse("#6B7280"), SKColor.Parse("#101319"), SKColor.Parse("#10B981"), SKColor.Parse("#1F2937"), SKColor.Parse("#F0FDF4"), SKColor.Parse("#22C55E"), HardwareShellForm.MsxDesktop, false, false, "TOSHIBA HX-10"),
        WindosHardwareSkin.MsxCasioPv7 => new("Casio PV-7", SKColor.Parse("#991B1B"), SKColor.Parse("#450A0A"), SKColor.Parse("#DC2626"), SKColor.Parse("#14090A"), SKColor.Parse("#FCA5A5"), SKColor.Parse("#7F1D1D"), SKColor.Parse("#FEF2F2"), SKColor.Parse("#EF4444"), HardwareShellForm.MsxDesktop, false, false, "CASIO PV-7 MSX"),

        // MSX2 (5)
        WindosHardwareSkin.Msx2PhilipsNms8250 => new("Philips NMS-8250 MSX2", SKColor.Parse("#3B4252"), SKColor.Parse("#1E2430"), SKColor.Parse("#64748B"), SKColor.Parse("#0F131A"), SKColor.Parse("#60A5FA"), SKColor.Parse("#2E3440"), SKColor.Parse("#E5E9F0"), SKColor.Parse("#22C55E"), HardwareShellForm.MsxTower, false, true, "PHILIPS NMS-8250 MSX2"),
        WindosHardwareSkin.Msx2PhilipsNms8280 => new("Philips NMS-8280", SKColor.Parse("#232732"), SKColor.Parse("#0F1218"), SKColor.Parse("#475569"), SKColor.Parse("#0B0E14"), SKColor.Parse("#38BDF8"), SKColor.Parse("#1E293B"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#38BDF8"), HardwareShellForm.MsxTower, false, true, "PHILIPS NMS-8280 MSX2"),
        WindosHardwareSkin.Msx2SonyHbF1Xd => new("Sony HB-F1XD", SKColor.Parse("#18181B"), SKColor.Parse("#09090B"), SKColor.Parse("#3F3F46"), SKColor.Parse("#050507"), SKColor.Parse("#818CF8"), SKColor.Parse("#27272A"), SKColor.Parse("#E4E4E7"), SKColor.Parse("#EF4444"), HardwareShellForm.MsxDesktop, false, true, "SONY HB-F1XD MSX2"),
        WindosHardwareSkin.Msx2PanasonicFsA1F => new("Panasonic FS-A1F", SKColor.Parse("#334155"), SKColor.Parse("#161D29"), SKColor.Parse("#64748B"), SKColor.Parse("#0E131B"), SKColor.Parse("#F59E0B"), SKColor.Parse("#1E293B"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), HardwareShellForm.MsxDesktop, false, false, "PANASONIC FS-A1F"),
        WindosHardwareSkin.Msx2SanyoPhc23 => new("Sanyo Wavy PHC-23", SKColor.Parse("#2E2A3B"), SKColor.Parse("#16131E"), SKColor.Parse("#5B4E78"), SKColor.Parse("#0F0D15"), SKColor.Parse("#EC4899"), SKColor.Parse("#312E81"), SKColor.Parse("#FDF2F8"), SKColor.Parse("#EC4899"), HardwareShellForm.MsxDesktop, false, false, "SANYO WAVY MSX2"),

        // MSX2+ (4)
        WindosHardwareSkin.Msx2PlusSonyHbF1Xdj => new("Sony HB-F1XDJ MSX2+", SKColor.Parse("#1E1B2E"), SKColor.Parse("#0B0914"), SKColor.Parse("#6366F1"), SKColor.Parse("#07060D"), SKColor.Parse("#A855F7"), SKColor.Parse("#312E81"), SKColor.Parse("#EDE9FE"), SKColor.Parse("#A855F7"), HardwareShellForm.MsxDesktop, false, true, "SONY HB-F1XDJ MSX2+"),
        WindosHardwareSkin.Msx2PlusPanasonicFsA1Wsx => new("Panasonic FS-A1WSX", SKColor.Parse("#272A36"), SKColor.Parse("#11131A"), SKColor.Parse("#4F46E5"), SKColor.Parse("#0B0D13"), SKColor.Parse("#38BDF8"), SKColor.Parse("#1E293B"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#22C55E"), HardwareShellForm.MsxDesktop, false, true, "PANASONIC FS-A1WSX"),
        WindosHardwareSkin.Msx2PlusSanyoWavy70Fd => new("Sanyo Wavy 70FD", SKColor.Parse("#242938"), SKColor.Parse("#10141F"), SKColor.Parse("#8B5CF6"), SKColor.Parse("#0A0D14"), SKColor.Parse("#C084FC"), SKColor.Parse("#3B0764"), SKColor.Parse("#F3E8FF"), SKColor.Parse("#EC4899"), HardwareShellForm.MsxDesktop, false, false, "SANYO WAVY 70FD"),
        WindosHardwareSkin.Msx2PlusAuroraEdition => new("STORM Aurora MSX2+", SKColor.Parse("#120D29"), SKColor.Parse("#060414"), SKColor.Parse("#8B5CF6"), SKColor.Parse("#080512"), SKColor.Parse("#00E5FF"), SKColor.Parse("#8B5CF6"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#00E5FF"), HardwareShellForm.Aurora, false, false, "STORM AURORA MSX2+"),

        // MSX Turbo R (3)
        WindosHardwareSkin.MsxTurboRFsA1St => new("Panasonic FS-A1ST", SKColor.Parse("#1E2028"), SKColor.Parse("#0B0C11"), SKColor.Parse("#EC4899"), SKColor.Parse("#08090D"), SKColor.Parse("#EC4899"), SKColor.Parse("#334155"), SKColor.Parse("#FDF2F8"), SKColor.Parse("#EC4899"), HardwareShellForm.MsxTower, false, true, "PANASONIC FS-A1ST R800"),
        WindosHardwareSkin.MsxTurboRFsA1Gt => new("Panasonic FS-A1GT MIDI", SKColor.Parse("#171923"), SKColor.Parse("#08090F"), SKColor.Parse("#F43F5E"), SKColor.Parse("#050609"), SKColor.Parse("#22D3EE"), SKColor.Parse("#EC4899"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22D3EE"), HardwareShellForm.MsxTower, false, true, "PANASONIC FS-A1GT TURBO R"),
        WindosHardwareSkin.MsxTurboRAurora => new("STORM Aurora Turbo R", SKColor.Parse("#1A0A22"), SKColor.Parse("#08030E"), SKColor.Parse("#EC4899"), SKColor.Parse("#0B0410"), SKColor.Parse("#EC4899"), SKColor.Parse("#00E5FF"), SKColor.Parse("#FCE7F3"), SKColor.Parse("#EC4899"), HardwareShellForm.Aurora, false, false, "STORM TURBO R AURORA"),

        // Microsoft Windows 3x / 9x & STORM (4)
        WindosHardwareSkin.Win3xWorkstation => new("Windows 3.1 Workstation", SKColor.Parse("#CBD5E1"), SKColor.Parse("#94A3B8"), SKColor.Parse("#0284C7"), SKColor.Parse("#1E293B"), SKColor.Parse("#38BDF8"), SKColor.Parse("#0369A1"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), HardwareShellForm.WindowsCrt, false, true, "MICROSOFT WINDOWS 3.11"),
        WindosHardwareSkin.Win95DesktopTower => new("Windows 95 Desktop", SKColor.Parse("#D4D0C8"), SKColor.Parse("#9A958C"), SKColor.Parse("#008080"), SKColor.Parse("#14191D"), SKColor.Parse("#06B6D4"), SKColor.Parse("#0E7490"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), HardwareShellForm.WindowsCrt, false, false, "MICROSOFT WINDOWS 95"),
        WindosHardwareSkin.Win98SeMultimedia => new("Windows 98 SE MMX", SKColor.Parse("#334155"), SKColor.Parse("#0F172A"), SKColor.Parse("#10B981"), SKColor.Parse("#090D16"), SKColor.Parse("#10B981"), SKColor.Parse("#38BDF8"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#10B981"), HardwareShellForm.WindowsCrt, false, true, "MICROSOFT WINDOWS 98 SE"),
        WindosHardwareSkin.StormAuroraWindos => new("STORM WINDOS Aurora PC", SKColor.Parse("#0C1426"), SKColor.Parse("#040812"), SKColor.Parse("#00E5FF"), SKColor.Parse("#060A14"), SKColor.Parse("#00E5FF"), SKColor.Parse("#10B981"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#00E5FF"), HardwareShellForm.Aurora, false, false, "STORM WINDOS AURORA"),

        _ => new("None", SKColors.Transparent, SKColors.Transparent, SKColor.Parse("#11131A"), SKColor.Parse("#11131A"), SKColor.Parse("#38BDF8"), SKColor.Parse("#38BDF8"), SKColors.White, SKColor.Parse("#22C55E"), HardwareShellForm.DosCrt, false, false, "STORM WINDOS"),
    };

    public static bool IsSkinNone(WindosPlatform platform, GbcaAppSettings settings) =>
        settings.GetSkinForPlatform(platform) == WindosHardwareSkin.None;

    public static bool ShouldHideSkinForScreen(WindosPlatform platform, GbcaAppSettings settings)
    {
        if (IsSkinNone(platform, settings)) return true;
        var sr = settings.GetOverlayProfileForPlatform(platform).ScreenRect;
        if (sr == null) return false;
        if (sr.ScreenPreset == 2) return true;
        if (!sr.HideSkinInFullscreen) return false;
        if (StormWindosUiState.Instance.IsFullscreen) return true;
        if (sr.UseCustom && (sr.WidthFraction >= 0.94f || sr.HeightFraction >= 0.92f)) return true;
        return false;
    }

    public static ConsoleSkinPalette ResolvePalette(WindosPlatform platform, GbcaAppSettings settings) =>
        GetPalette(settings.GetSkinForPlatform(platform));

    public static Rect ComputeScreenViewport(
        double width,
        double height,
        int nativeW,
        int nativeH,
        WindosPlatform platform,
        GbcaAppSettings settings)
    {
        var overlay = settings.GetOverlayProfileForPlatform(platform);
        var custom = overlay.ScreenRect;
        bool rotated = custom != null && (custom.RotationDeg == 90 || custom.RotationDeg == 270);
        double srcW = Math.Max(1, rotated ? nativeH : nativeW);
        double srcH = Math.Max(1, rotated ? nativeW : nativeH);
        double aspect = srcW / srcH;

        int preset = custom?.ScreenPreset ?? 0;

        if (custom != null && (custom.UseCustom || preset == 4))
        {
            double boxW = Math.Max(80, width * Math.Clamp(custom.WidthFraction, 0.25f, 1.0f));
            double boxH = Math.Max(64, height * Math.Clamp(custom.HeightFraction, 0.20f, 1.0f));
            double cDrawW, cDrawH;
            if (settings.ScaleMode == WindosScaleMode.StretchFill)
            {
                cDrawW = boxW;
                cDrawH = boxH;
            }
            else if (settings.ScaleMode == WindosScaleMode.IntegerPixelPerfect)
            {
                int k = Math.Max(1, (int)Math.Floor(Math.Min(boxW / srcW, boxH / srcH)));
                cDrawW = Math.Min(boxW, srcW * k);
                cDrawH = Math.Min(boxH, srcH * k);
            }
            else
            {
                if (boxW / boxH > aspect) { cDrawH = boxH; cDrawW = cDrawH * aspect; }
                else { cDrawW = boxW; cDrawH = cDrawW / aspect; }
            }
            double cx = width * Math.Clamp(custom.CenterX, 0.10f, 0.90f);
            double cy = height * Math.Clamp(custom.CenterY, 0.10f, 0.90f);
            double left = Math.Clamp(cx - cDrawW * 0.5, 0, Math.Max(0, width - cDrawW));
            double top = Math.Clamp(cy - cDrawH * 0.5, 0, Math.Max(0, height - cDrawH));
            return new Rect(Math.Round(left), Math.Round(top), Math.Round(cDrawW), Math.Round(cDrawH));
        }

        if (preset == 2) return new Rect(0, 0, Math.Round(width), Math.Round(height));

        if (preset == 1)
        {
            double mW, mH;
            if (width / height > aspect) { mH = height; mW = mH * aspect; }
            else { mW = width; mH = mW / aspect; }
            return new Rect(Math.Round((width - mW) * 0.5), Math.Round((height - mH) * 0.5), Math.Round(mW), Math.Round(mH));
        }

        if (preset == 3)
        {
            int k = Math.Max(1, (int)Math.Floor(Math.Min(width / srcW, height / srcH)));
            double pW = Math.Min(width, srcW * k);
            double pH = Math.Min(height, srcH * k);
            return new Rect(Math.Round((width - pW) * 0.5), Math.Round((height - pH) * 0.5), Math.Round(pW), Math.Round(pH));
        }

        bool none = IsSkinNone(platform, settings);
        double deckReserve = overlay.ShowControlsDeck ? Math.Clamp(height * 0.16, 60, 125) : 14;
        double padX = none ? 14 : Math.Clamp(width * 0.06, 22, 90);
        double padTop = none ? 12 : Math.Clamp(height * 0.05, 18, 46);
        double padBottom = none ? (overlay.ShowControlsDeck ? deckReserve : 12) : Math.Max(deckReserve, 44);

        double availW = Math.Max(80, width - padX * 2);
        double availH = Math.Max(64, height - padTop - padBottom);

        double drawW, drawH;
        if (settings.ScaleMode == WindosScaleMode.StretchFill && none)
        {
            drawW = availW; drawH = availH;
        }
        else if (settings.ScaleMode == WindosScaleMode.IntegerPixelPerfect)
        {
            int k = Math.Max(1, (int)Math.Floor(Math.Min(availW / srcW, availH / srcH)));
            drawW = Math.Min(availW, srcW * k);
            drawH = Math.Min(availH, srcH * k);
        }
        else
        {
            if (availW / availH > aspect) { drawH = availH; drawW = drawH * aspect; }
            else { drawW = availW; drawH = drawW / aspect; }
        }

        double x = Math.Round((width - drawW) * 0.5);
        double y = Math.Round(padTop + (availH - drawH) * 0.5);
        return new Rect(x, y, Math.Round(drawW), Math.Round(drawH));
    }

    public static WriteableBitmap RenderChassisBitmap(
        int width, int height, Rect screenRect, WindosPlatform platform, ConsoleSkinPalette palette, bool nightDimming)
    {
        int w = Math.Max(64, width);
        int h = Math.Max(64, height);
        var wb = new WriteableBitmap(new PixelSize(w, h), new Vector(96, 96), PixelFormat.Bgra8888, AlphaFormat.Premul);
        using var locked = wb.Lock();
        var info = new SKImageInfo(w, h, SKColorType.Bgra8888, SKAlphaType.Premul);
        using var surface = SKSurface.Create(info, locked.Address, locked.RowBytes);
        var canvas = surface.Canvas;
        canvas.Clear(SKColors.Transparent);
        DrawChassis(canvas, w, h, screenRect, platform, palette, nightDimming, isPreview: false);
        canvas.Flush();
        return wb;
    }

    public static WriteableBitmap RenderPreviewBitmap(int width, int height, WindosPlatform platform, ConsoleSkinPalette palette)
    {
        var wb = new WriteableBitmap(new PixelSize(width, height), new Vector(96, 96), PixelFormat.Bgra8888, AlphaFormat.Premul);
        using var locked = wb.Lock();
        var info = new SKImageInfo(width, height, SKColorType.Bgra8888, SKAlphaType.Premul);
        using var surface = SKSurface.Create(info, locked.Address, locked.RowBytes);
        var canvas = surface.Canvas;
        canvas.Clear(SKColor.Parse("#0B0D16"));

        double padX = width * 0.17;
        double padY = height * 0.16;
        var screenRect = new Rect(padX, padY, width - padX * 2, height - padY * 2.25);
        DrawChassis(canvas, width, height, screenRect, platform, palette, nightDimming: false, isPreview: true);
        canvas.Flush();
        return wb;
    }

    private static void DrawChassis(
        SKCanvas canvas, int w, int h, Rect screenRect, WindosPlatform platform, ConsoleSkinPalette p, bool nightDimming, bool isPreview)
    {
        if (p.DisplayName == "None")
        {
            if (isPreview)
            {
                using var nonePaint = new SKPaint { Color = SKColor.Parse("#334155"), Style = SKPaintStyle.Stroke, StrokeWidth = 2, IsAntialias = true };
                canvas.DrawRoundRect(new SKRoundRect(new SKRect(12, 12, w - 12, h - 12), 10), nonePaint);
                using var txtFont = new SKFont(SKTypeface.Default, 11.5f);
                using var txtPaint = new SKPaint { Color = SKColor.Parse("#E2E8F0"), IsAntialias = true };
                canvas.DrawText(WindosLoc.T("SkinNoneUpper"), w * 0.5f, h * 0.54f, SKTextAlign.Center, txtFont, txtPaint);
            }
            return;
        }

        float sx = (float)screenRect.X;
        float sy = (float)screenRect.Y;
        float sw = (float)screenRect.Width;
        float sh = (float)screenRect.Height;

        float margin = isPreview ? 6f : 10f;
        float bezelPadX = isPreview ? 11f : Math.Clamp(sw * 0.055f, 16f, 44f);
        float bezelPadTop = isPreview ? 9f : Math.Clamp(sh * 0.06f, 14f, 30f);
        float bezelPadBottom = isPreview ? 13f : Math.Clamp(sh * 0.09f, 20f, 38f);
        float extraSide = isPreview ? 9f : 22f;

        float shellLeft = Math.Max(margin, sx - bezelPadX - extraSide);
        float shellTop = Math.Max(margin, sy - bezelPadTop - (isPreview ? 5f : 14f));
        float shellRight = Math.Min(w - margin, sx + sw + bezelPadX + extraSide);
        float shellBottom = Math.Min(h - margin, sy + sh + bezelPadBottom + (isPreview ? 16f : 26f));

        float r = p.Form is HardwareShellForm.DosLaptop or HardwareShellForm.Aurora ? 16f : 12f;
        var shellRect = new SKRect(shellLeft, shellTop, shellRight, shellBottom);
        var shellRr = new SKRoundRect(shellRect, r);

        // 1. 3D Drop Shadow
        using (var shadowPaint = new SKPaint { Color = new SKColor(0, 0, 0, 155), MaskFilter = SKMaskFilter.CreateBlur(SKBlurStyle.Normal, isPreview ? 4f : 14f), IsAntialias = true })
        {
            var shRect = shellRect;
            shRect.Offset(0, isPreview ? 2.5f : 8f);
            canvas.DrawRoundRect(new SKRoundRect(shRect, r), shadowPaint);
        }

        // 2. CRT / Workstation Outer Shell Gradient
        using (var bodyPaint = new SKPaint
        {
            IsAntialias = true,
            Shader = SKShader.CreateLinearGradient(
                new SKPoint(shellLeft, shellTop),
                new SKPoint(shellRight, shellBottom),
                p.IsMetallic ? new SKColor[] { p.BodyTop, MixColor(p.BodyTop, SKColors.White, 0.20f), p.BodyBottom } : new SKColor[] { p.BodyTop, p.BodyBottom },
                (float[]?)null,
                SKShaderTileMode.Clamp)
        })
        {
            canvas.DrawRoundRect(shellRr, bodyPaint);
        }

        // 3. Outer Bevel & Top Ventilation Louvers (CRT / MSX style)
        using (var rimPaint = new SKPaint
        {
            Style = SKPaintStyle.Stroke,
            StrokeWidth = p.IsNeon ? 2.2f : 1.5f,
            IsAntialias = true,
            Color = p.IsNeon ? p.AccentColor : new SKColor(255, 255, 255, 110)
        })
        {
            var inset = shellRect;
            inset.Inflate(-1.5f, -1.5f);
            canvas.DrawRoundRect(new SKRoundRect(inset, r - 1f), rimPaint);
        }

        using (var ventPaint = new SKPaint { Color = new SKColor(0, 0, 0, 75), StrokeWidth = isPreview ? 1.1f : 2.0f, IsAntialias = true })
        {
            float vxStart = shellLeft + (isPreview ? 16f : 36f);
            float vxEnd = shellRight - (isPreview ? 16f : 36f);
            float vy = shellTop + (isPreview ? 4.5f : 9f);
            for (float vx = vxStart; vx < vxEnd; vx += (isPreview ? 5f : 9f))
            {
                canvas.DrawLine(vx, vy, vx, vy + (isPreview ? 3f : 6f), ventPaint);
            }
        }

        // 4. Recessed Monitor Bezel
        var bezelRect = new SKRect(sx - bezelPadX, sy - bezelPadTop, sx + sw + bezelPadX, sy + sh + bezelPadBottom);
        var bezelRr = new SKRoundRect(bezelRect, 10f);
        using (var bezelPaint = new SKPaint { Color = p.BezelInner, IsAntialias = true })
        {
            canvas.DrawRoundRect(bezelRr, bezelPaint);
        }
        using (var bezelRim = new SKPaint
        {
            Color = p.IsNeon ? p.AccentColor : p.BezelOuter,
            Style = SKPaintStyle.Stroke,
            StrokeWidth = p.IsNeon ? 2.2f : 1.6f,
            IsAntialias = true
        })
        {
            canvas.DrawRoundRect(bezelRr, bezelRim);
        }

        // Windows 4-pane accent badge on Windows skins or Floppy slot slit on PC/MSX bottom trim
        if (p.Form == HardwareShellForm.WindowsCrt || p.Form == HardwareShellForm.Aurora)
        {
            float bx = bezelRect.Left + (isPreview ? 7f : 16f);
            float by = bezelRect.Bottom - (isPreview ? 7.5f : bezelPadBottom * 0.42f);
            float sq = isPreview ? 2.4f : 4.6f;
            SKColor[] panes = [SKColor.Parse("#F97316"), SKColor.Parse("#22C55E"), SKColor.Parse("#38BDF8"), SKColor.Parse("#EAB308")];
            for (int row = 0; row < 2; row++)
            for (int col = 0; col < 2; col++)
            {
                using var qp = new SKPaint { Color = panes[row * 2 + col], IsAntialias = true };
                canvas.DrawRect(bx + col * (sq + 1.5f), by - sq + row * (sq + 1.5f), sq, sq, qp);
            }
        }

        // 5. Power & Turbo / FDD Activity LEDs
        float ledX = bezelRect.Right - (isPreview ? 8f : 18f);
        float ledY = bezelRect.Bottom - (isPreview ? 5.5f : bezelPadBottom * 0.36f);
        SKColor ledCol = nightDimming ? p.PowerLedColor.WithAlpha(110) : p.PowerLedColor;
        using (var glowPaint = new SKPaint { Color = ledCol.WithAlpha(nightDimming ? (byte)55 : (byte)165), MaskFilter = SKMaskFilter.CreateBlur(SKBlurStyle.Normal, isPreview ? 2.5f : 6f), IsAntialias = true })
        {
            canvas.DrawCircle(ledX, ledY, isPreview ? 3f : 5.5f, glowPaint);
        }
        using (var ledCore = new SKPaint { Color = ledCol, IsAntialias = true })
        {
            canvas.DrawCircle(ledX, ledY, isPreview ? 1.5f : 2.8f, ledCore);
            ledCore.Color = SKColor.Parse("#F59E0B").WithAlpha(190);
            canvas.DrawCircle(ledX - (isPreview ? 7f : 14f), ledY, isPreview ? 1.2f : 2.3f, ledCore);
        }

        // 6. Authentic Chassis Brand Badge (PC / MSX / Windows)
        float brandSize = isPreview ? 6.5f : Math.Clamp(bezelPadBottom * 0.42f, 10.5f, 15f);
        float brandY = bezelRect.Bottom - (isPreview ? 3.5f : bezelPadBottom * 0.25f);
        using (var brandTypeface = SKTypeface.FromFamilyName("Segoe UI", SKFontStyleWeight.Bold, SKFontStyleWidth.Normal, SKFontStyleSlant.Upright))
        using (var brandFont = new SKFont(brandTypeface, brandSize))
        using (var brandPaint = new SKPaint { Color = p.TextColor, IsAntialias = true })
        {
            canvas.DrawText(p.BrandTitle, bezelRect.MidX, brandY, SKTextAlign.Center, brandFont, brandPaint);
        }

        // 7. Recessed Screen Cutout / Preview Screen Mockup
        var lcdRect = new SKRect(sx, sy, sx + sw, sy + sh);
        if (isPreview)
        {
            using var lcdFill = new SKPaint
            {
                Shader = SKShader.CreateLinearGradient(
                    new SKPoint(lcdRect.Left, lcdRect.Top),
                    new SKPoint(lcdRect.Right, lcdRect.Bottom),
                    new SKColor[] { SKColor.Parse("#1E3A5F"), SKColor.Parse("#0F172A") },
                    (float[]?)null,
                    SKShaderTileMode.Clamp),
                IsAntialias = true
            };
            canvas.DrawRect(lcdRect, lcdFill);
            using var dotFont = new SKFont(SKTypeface.Default, 8.2f);
            using var dotPaint = new SKPaint { Color = p.AccentColor, IsAntialias = true };
            canvas.DrawText(platform.ToString().ToUpperInvariant(), lcdRect.MidX, lcdRect.MidY + 3f, SKTextAlign.Center, dotFont, dotPaint);
        }
        else
        {
            using var lcdCutout = new SKPaint { Color = SKColor.Parse("#05060A"), IsAntialias = false };
            canvas.DrawRect(lcdRect, lcdCutout);
        }

        if (nightDimming && !isPreview)
        {
            using var dimPaint = new SKPaint { Color = new SKColor(4, 6, 12, 105), IsAntialias = true };
            canvas.DrawRoundRect(shellRr, dimPaint);
        }
    }

    private static SKColor MixColor(SKColor a, SKColor b, float t) => new(
        (byte)(a.Red + (b.Red - a.Red) * t),
        (byte)(a.Green + (b.Green - a.Green) * t),
        (byte)(a.Blue + (b.Blue - a.Blue) * t),
        a.Alpha);
}
