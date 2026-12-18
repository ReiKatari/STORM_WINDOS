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
    Ibm5150Mono = 6,
    PcJrConsole = 7,
    TandyVisCd = 8,
    ForteVfx1Visor = 9,
    SovietDesktop = 10,
    WorkstationTower = 11,
    ZemmixConsole = 12,
    SpectraVideoHome = 13,
}

public enum HardwareSkinCategory
{
    All = 0,
    DosAndPc = 1,
    SovietPcs = 2,
    MsxFamily = 3,
    ZemmixAndSvi = 4,
    WindowsAndOs2 = 5,
    VrVisAndStorm = 6,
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
    public bool IsNeon => Form is HardwareShellForm.Aurora or HardwareShellForm.ForteVfx1Visor;
}

/// <summary>
/// SkiaSharp procedural 3D hardware bezel renderer for WindosHardwareSkin variants + None.
/// Covers MS-DOS, IBM PCjr, Tandy Memorex VIS, MSX/MSX2/MSX2+/Turbo R, SpectraVideo SVI, Windows 3x/9x, and STORM editions.
/// </summary>
public static class WindosConsoleSkinRenderer
{
    public static WindosPlatform? GetPlatform(WindosHardwareSkin skin) => skin switch
    {
        WindosHardwareSkin.DosClassicCrt or WindosHardwareSkin.DosIbm5150 or WindosHardwareSkin.DosIbmXt5160 or
        WindosHardwareSkin.DosIbmAt5170 or WindosHardwareSkin.DosCompaqPortable or WindosHardwareSkin.DosTurbo486Dx or
        WindosHardwareSkin.DosPentiumMmx or WindosHardwareSkin.DosThinkPadRetro or WindosHardwareSkin.DosAmberTerminal or
        WindosHardwareSkin.IbmPc5150Mono or WindosHardwareSkin.ForteVfx1Headset or WindosHardwareSkin.SovietIskra1030 or
        WindosHardwareSkin.SovietPoisk1 or WindosHardwareSkin.SovietElektronikaMs1502 or WindosHardwareSkin.StormRussianRetro
            => WindosPlatform.MsDos,

        WindosHardwareSkin.IbmPcJrHome or WindosHardwareSkin.PcJrChicletCream or WindosHardwareSkin.PcJr4863Rgb or
        WindosHardwareSkin.PcJrTandy1000 or WindosHardwareSkin.PcJrTwinCartridge or WindosHardwareSkin.PcJrSierraIvory or
        WindosHardwareSkin.PcJrIrStealth or WindosHardwareSkin.PcJrCobalt8088 or WindosHardwareSkin.PcJrStormAmber or
        WindosHardwareSkin.PcJrStormNeon
            => WindosPlatform.IbmPcJr,

        WindosHardwareSkin.TandyVisModular or WindosHardwareSkin.VisMemorexMd2500 or WindosHardwareSkin.VisRadioShackAv or
        WindosHardwareSkin.VisLaserEmerald or WindosHardwareSkin.VisZenithSlate or WindosHardwareSkin.VisLivingRoomSilver or
        WindosHardwareSkin.VisMemorexBronze or WindosHardwareSkin.VisMidnightIr or WindosHardwareSkin.VisStormGold or
        WindosHardwareSkin.VisStormAurora
            => WindosPlatform.TandyVis,

        WindosHardwareSkin.MsxSonyHitBit75 or WindosHardwareSkin.MsxPhilipsVg8020 or WindosHardwareSkin.MsxYamahaCx5m or
        WindosHardwareSkin.MsxCanonV20 or WindosHardwareSkin.MsxToshibaHx10 or WindosHardwareSkin.MsxCasioPv7 or
        WindosHardwareSkin.MsxSanyoMpc100 or WindosHardwareSkin.MsxMitsubishiMlf80 or WindosHardwareSkin.MsxGoldstarFc200 or
        WindosHardwareSkin.MsxStormCyber
            => WindosPlatform.Msx,

        WindosHardwareSkin.Msx2PhilipsNms8250 or WindosHardwareSkin.Msx2PhilipsNms8280 or WindosHardwareSkin.Msx2SonyHbF1Xd or
        WindosHardwareSkin.Msx2PanasonicFsA1F or WindosHardwareSkin.Msx2SanyoPhc23 or WindosHardwareSkin.DaewooZemmixV or
        WindosHardwareSkin.DaewooZemmixSuperV or WindosHardwareSkin.DaewooZemmixTurbo or WindosHardwareSkin.Msx2SonyHbF900 or
        WindosHardwareSkin.Msx2StormViolet
            => WindosPlatform.Msx2,

        WindosHardwareSkin.Msx2PlusSonyHbF1Xdj or WindosHardwareSkin.Msx2PlusPanasonicFsA1Wsx or
        WindosHardwareSkin.Msx2PlusSanyoWavy70Fd or WindosHardwareSkin.Msx2PlusAuroraEdition or
        WindosHardwareSkin.Msx2PlusPanasonicFx or WindosHardwareSkin.Msx2PlusSanyoWavy35 or
        WindosHardwareSkin.Msx2PlusV9958Cobalt or WindosHardwareSkin.Msx2PlusToshibaFsA1 or
        WindosHardwareSkin.Msx2PlusYjkNeon or WindosHardwareSkin.Msx2PlusStormCyber
            => WindosPlatform.Msx2Plus,

        WindosHardwareSkin.MsxTurboRFsA1St or WindosHardwareSkin.MsxTurboRFsA1Gt or WindosHardwareSkin.MsxTurboRAurora or
        WindosHardwareSkin.MsxTurboRR800Carbon or WindosHardwareSkin.MsxTurboRStormViolet or
        WindosHardwareSkin.MsxTurboRMidiChampagne or WindosHardwareSkin.MsxTurboRTitanium or
        WindosHardwareSkin.MsxTurboRPcmCrimson or WindosHardwareSkin.MsxTurboRAsciiObsidian or
        WindosHardwareSkin.MsxTurboRGunmetalLab
            => WindosPlatform.MsxTurboR,

        WindosHardwareSkin.Sv318Classic or WindosHardwareSkin.Sv328Professional or WindosHardwareSkin.Svi318Mk2 or
        WindosHardwareSkin.Svi328Mk2Black or WindosHardwareSkin.Svi728Msx or WindosHardwareSkin.Svi738Xpress or
        WindosHardwareSkin.Svi601Expander or WindosHardwareSkin.SviNordicAmber or WindosHardwareSkin.SviStormEmber or
        WindosHardwareSkin.SviStormCyber
            => WindosPlatform.SpectraVideoSv318,

        WindosHardwareSkin.Win3xWorkstation or WindosHardwareSkin.Win3xProgmanTeal or WindosHardwareSkin.Win3xThinkPad700C or
        WindosHardwareSkin.Win3xCompaqDeskpro or WindosHardwareSkin.Win3xAstBravo or WindosHardwareSkin.Win3xDell486 or
        WindosHardwareSkin.Win3xGateway2000 or WindosHardwareSkin.Win3xWorkgroups or WindosHardwareSkin.Win3xHotdogStand or
        WindosHardwareSkin.Win3xStormTeal
            => WindosPlatform.Windows3x,

        WindosHardwareSkin.Win95DesktopTower or WindosHardwareSkin.Win98SeMultimedia or WindosHardwareSkin.StormAuroraWindos or
        WindosHardwareSkin.Win95Osr2Tower or WindosHardwareSkin.Win98GoldEdition or WindosHardwareSkin.Win9xVoodoo2Rig or
        WindosHardwareSkin.Win9xTrinitronFd or WindosHardwareSkin.Win9xCompaqPresario or WindosHardwareSkin.Win9xAwe64Studio or
        WindosHardwareSkin.DosPentiumMmx
            => WindosPlatform.Windows9x,

        _ => null,
    };

    public static IReadOnlyList<WindosHardwareSkin> GetSkinsForPlatform(WindosPlatform platform)
    {
        var list = new List<WindosHardwareSkin> { WindosHardwareSkin.None };
        foreach (var sk in Enum.GetValues<WindosHardwareSkin>())
        {
            if (sk != WindosHardwareSkin.None && GetPlatform(sk) == platform)
            {
                list.Add(sk);
            }
        }
        return list;
    }

    public static HardwareSkinCategory GetCategory(WindosHardwareSkin skin) => skin switch
    {
        WindosHardwareSkin.DosClassicCrt or WindosHardwareSkin.DosIbm5150 or WindosHardwareSkin.DosIbmXt5160 or
        WindosHardwareSkin.DosIbmAt5170 or WindosHardwareSkin.DosCompaqPortable or WindosHardwareSkin.DosTurbo486Dx or
        WindosHardwareSkin.DosPentiumMmx or WindosHardwareSkin.DosThinkPadRetro or WindosHardwareSkin.DosAmberTerminal or
        WindosHardwareSkin.IbmPc5150Mono or WindosHardwareSkin.IbmPcJrHome or WindosHardwareSkin.PcJrChicletCream or
        WindosHardwareSkin.PcJr4863Rgb or WindosHardwareSkin.PcJrTandy1000 or WindosHardwareSkin.PcJrTwinCartridge or
        WindosHardwareSkin.PcJrSierraIvory or WindosHardwareSkin.PcJrIrStealth or WindosHardwareSkin.PcJrCobalt8088 or
        WindosHardwareSkin.PcJrStormAmber
            => HardwareSkinCategory.DosAndPc,

        WindosHardwareSkin.SovietIskra1030 or WindosHardwareSkin.SovietPoisk1 or
        WindosHardwareSkin.SovietElektronikaMs1502 or WindosHardwareSkin.StormRussianRetro
            => HardwareSkinCategory.SovietPcs,

        WindosHardwareSkin.MsxSonyHitBit75 or WindosHardwareSkin.MsxPhilipsVg8020 or WindosHardwareSkin.MsxYamahaCx5m or
        WindosHardwareSkin.MsxCanonV20 or WindosHardwareSkin.MsxToshibaHx10 or WindosHardwareSkin.MsxCasioPv7 or
        WindosHardwareSkin.MsxSanyoMpc100 or WindosHardwareSkin.MsxMitsubishiMlf80 or WindosHardwareSkin.MsxGoldstarFc200 or
        WindosHardwareSkin.Msx2PhilipsNms8250 or WindosHardwareSkin.Msx2PhilipsNms8280 or WindosHardwareSkin.Msx2SonyHbF1Xd or
        WindosHardwareSkin.Msx2PanasonicFsA1F or WindosHardwareSkin.Msx2SanyoPhc23 or WindosHardwareSkin.Msx2SonyHbF900 or
        WindosHardwareSkin.Msx2PlusSonyHbF1Xdj or WindosHardwareSkin.Msx2PlusPanasonicFsA1Wsx or
        WindosHardwareSkin.Msx2PlusSanyoWavy70Fd or WindosHardwareSkin.Msx2PlusPanasonicFx or WindosHardwareSkin.Msx2PlusSanyoWavy35 or
        WindosHardwareSkin.Msx2PlusV9958Cobalt or WindosHardwareSkin.Msx2PlusToshibaFsA1 or
        WindosHardwareSkin.MsxTurboRFsA1St or WindosHardwareSkin.MsxTurboRFsA1Gt or
        WindosHardwareSkin.MsxTurboRR800Carbon or WindosHardwareSkin.MsxTurboRMidiChampagne or
        WindosHardwareSkin.MsxTurboRTitanium or WindosHardwareSkin.MsxTurboRPcmCrimson or
        WindosHardwareSkin.MsxTurboRAsciiObsidian or WindosHardwareSkin.MsxTurboRGunmetalLab
            => HardwareSkinCategory.MsxFamily,

        WindosHardwareSkin.DaewooZemmixV or WindosHardwareSkin.DaewooZemmixSuperV or WindosHardwareSkin.DaewooZemmixTurbo or
        WindosHardwareSkin.Sv318Classic or WindosHardwareSkin.Sv328Professional or WindosHardwareSkin.Svi318Mk2 or
        WindosHardwareSkin.Svi328Mk2Black or WindosHardwareSkin.Svi728Msx or WindosHardwareSkin.Svi738Xpress or
        WindosHardwareSkin.Svi601Expander or WindosHardwareSkin.SviNordicAmber
            => HardwareSkinCategory.ZemmixAndSvi,

        WindosHardwareSkin.Win3xWorkstation or WindosHardwareSkin.Win3xProgmanTeal or WindosHardwareSkin.Win3xThinkPad700C or
        WindosHardwareSkin.Win3xCompaqDeskpro or WindosHardwareSkin.Win3xAstBravo or WindosHardwareSkin.Win3xDell486 or
        WindosHardwareSkin.Win3xGateway2000 or WindosHardwareSkin.Win3xWorkgroups or WindosHardwareSkin.Win3xHotdogStand or
        WindosHardwareSkin.Win95DesktopTower or WindosHardwareSkin.Win98SeMultimedia or WindosHardwareSkin.Win95Osr2Tower or
        WindosHardwareSkin.Win98GoldEdition or WindosHardwareSkin.Win9xVoodoo2Rig or WindosHardwareSkin.Win9xTrinitronFd or
        WindosHardwareSkin.Win9xCompaqPresario or WindosHardwareSkin.Win9xAwe64Studio
            => HardwareSkinCategory.WindowsAndOs2,

        WindosHardwareSkin.TandyVisModular or WindosHardwareSkin.VisMemorexMd2500 or WindosHardwareSkin.VisRadioShackAv or
        WindosHardwareSkin.VisLaserEmerald or WindosHardwareSkin.VisZenithSlate or WindosHardwareSkin.VisLivingRoomSilver or
        WindosHardwareSkin.VisMemorexBronze or WindosHardwareSkin.VisMidnightIr or WindosHardwareSkin.VisStormGold or
        WindosHardwareSkin.VisStormAurora or WindosHardwareSkin.ForteVfx1Headset or
        WindosHardwareSkin.PcJrStormNeon or WindosHardwareSkin.MsxStormCyber or WindosHardwareSkin.Msx2StormViolet or
        WindosHardwareSkin.Msx2PlusAuroraEdition or WindosHardwareSkin.Msx2PlusYjkNeon or WindosHardwareSkin.Msx2PlusStormCyber or
        WindosHardwareSkin.MsxTurboRAurora or WindosHardwareSkin.MsxTurboRStormViolet or
        WindosHardwareSkin.SviStormEmber or WindosHardwareSkin.SviStormCyber or WindosHardwareSkin.Win3xStormTeal or
        WindosHardwareSkin.StormAuroraWindos
            => HardwareSkinCategory.VrVisAndStorm,

        _ => HardwareSkinCategory.All,
    };

    public static ConsoleSkinPalette GetPalette(WindosHardwareSkin skin) => skin switch
    {
        // MS-DOS & Classic x86 PCs (1..9)
        WindosHardwareSkin.DosClassicCrt => new("DOS Classic CRT Monitor", SKColor.Parse("#D6D1C2"), SKColor.Parse("#A69F8F"), SKColor.Parse("#7C776B"), SKColor.Parse("#23252A"), SKColor.Parse("#38BDF8"), SKColor.Parse("#475569"), SKColor.Parse("#E2E8F0"), SKColor.Parse("#22C55E"), HardwareShellForm.DosCrt, false, false, "IBM PC MS-DOS"),
        WindosHardwareSkin.DosIbm5150 => new("IBM PC 5150", SKColor.Parse("#DFD8C8"), SKColor.Parse("#B3AA95"), SKColor.Parse("#595650"), SKColor.Parse("#1F2024"), SKColor.Parse("#F59E0B"), SKColor.Parse("#334155"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), HardwareShellForm.DosCrt, false, false, "IBM 5150 PC-DOS"),
        WindosHardwareSkin.DosIbmXt5160 => new("IBM PC XT 5160", SKColor.Parse("#D8D0BD"), SKColor.Parse("#A89E8A"), SKColor.Parse("#54524D"), SKColor.Parse("#1E1F23"), SKColor.Parse("#EF4444"), SKColor.Parse("#4B5563"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), HardwareShellForm.DosCrt, false, false, "IBM XT 5160"),
        WindosHardwareSkin.DosIbmAt5170 => new("IBM PC AT 5170", SKColor.Parse("#CECABD"), SKColor.Parse("#9B9587"), SKColor.Parse("#4B5563"), SKColor.Parse("#181A20"), SKColor.Parse("#38BDF8"), SKColor.Parse("#1E293B"), SKColor.Parse("#F1F5F9"), SKColor.Parse("#F59E0B"), HardwareShellForm.DosCrt, false, false, "IBM AT 80286"),
        WindosHardwareSkin.DosCompaqPortable => new("Compaq Portable", SKColor.Parse("#BFB8A8"), SKColor.Parse("#8D8576"), SKColor.Parse("#3F3E3A"), SKColor.Parse("#17191C"), SKColor.Parse("#10B981"), SKColor.Parse("#334155"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#22C55E"), HardwareShellForm.DosLaptop, false, false, "COMPAQ PORTABLE"),
        WindosHardwareSkin.DosTurbo486Dx => new("Turbo 486DX2-66", SKColor.Parse("#E2E8F0"), SKColor.Parse("#94A3B8"), SKColor.Parse("#475569"), SKColor.Parse("#111827"), SKColor.Parse("#22C55E"), SKColor.Parse("#2563EB"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), HardwareShellForm.DosCrt, false, true, "TURBO 486DX2-66"),
        WindosHardwareSkin.DosPentiumMmx => new("Pentium MMX Workstation", SKColor.Parse("#CBD5E1"), SKColor.Parse("#64748B"), SKColor.Parse("#334155"), SKColor.Parse("#0F172A"), SKColor.Parse("#06B6D4"), SKColor.Parse("#6366F1"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#38BDF8"), HardwareShellForm.DosCrt, false, true, "PENTIUM MMX"),
        WindosHardwareSkin.DosThinkPadRetro => new("Retro ThinkPad 701", SKColor.Parse("#27272A"), SKColor.Parse("#111114"), SKColor.Parse("#3F3F46"), SKColor.Parse("#09090B"), SKColor.Parse("#EF4444"), SKColor.Parse("#52525B"), SKColor.Parse("#F4F4F5"), SKColor.Parse("#22C55E"), HardwareShellForm.DosLaptop, false, false, "THINKPAD DOS"),
        WindosHardwareSkin.DosAmberTerminal => new("Amber Phosphor CRT", SKColor.Parse("#3A2B18"), SKColor.Parse("#1D140A"), SKColor.Parse("#D97706"), SKColor.Parse("#120D06"), SKColor.Parse("#F59E0B"), SKColor.Parse("#78350F"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B"), HardwareShellForm.DosCrt, false, false, "AMBER PHOSPHOR CRT"),

        // MSX1 (10..15)
        WindosHardwareSkin.MsxSonyHitBit75 => new("Sony HitBit HB-75", SKColor.Parse("#2B2F3A"), SKColor.Parse("#14171E"), SKColor.Parse("#475569"), SKColor.Parse("#0F1117"), SKColor.Parse("#38BDF8"), SKColor.Parse("#1E293B"), SKColor.Parse("#E2E8F0"), SKColor.Parse("#EF4444"), HardwareShellForm.MsxDesktop, false, true, "SONY HITBIT MSX"),
        WindosHardwareSkin.MsxPhilipsVg8020 => new("Philips VG-8020", SKColor.Parse("#475569"), SKColor.Parse("#1E293B"), SKColor.Parse("#64748B"), SKColor.Parse("#111827"), SKColor.Parse("#F59E0B"), SKColor.Parse("#334155"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), HardwareShellForm.MsxDesktop, false, false, "PHILIPS VG-8020 MSX"),
        WindosHardwareSkin.MsxYamahaCx5m => new("Yamaha CX5M Music PC", SKColor.Parse("#1F242D"), SKColor.Parse("#0D1017"), SKColor.Parse("#52525B"), SKColor.Parse("#0A0C10"), SKColor.Parse("#A855F7"), SKColor.Parse("#27272A"), SKColor.Parse("#F3E8FF"), SKColor.Parse("#22C55E"), HardwareShellForm.MsxDesktop, false, true, "YAMAHA CX5M FM"),
        WindosHardwareSkin.MsxCanonV20 => new("Canon V-20", SKColor.Parse("#272C36"), SKColor.Parse("#151820"), SKColor.Parse("#4B5563"), SKColor.Parse("#0F1218"), SKColor.Parse("#EF4444"), SKColor.Parse("#374151"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), HardwareShellForm.MsxDesktop, false, false, "CANON V-20 MSX"),
        WindosHardwareSkin.MsxToshibaHx10 => new("Toshiba HX-10", SKColor.Parse("#374151"), SKColor.Parse("#181C24"), SKColor.Parse("#6B7280"), SKColor.Parse("#101319"), SKColor.Parse("#10B981"), SKColor.Parse("#1F2937"), SKColor.Parse("#F0FDF4"), SKColor.Parse("#22C55E"), HardwareShellForm.MsxDesktop, false, false, "TOSHIBA HX-10"),
        WindosHardwareSkin.MsxCasioPv7 => new("Casio PV-7", SKColor.Parse("#991B1B"), SKColor.Parse("#450A0A"), SKColor.Parse("#DC2626"), SKColor.Parse("#14090A"), SKColor.Parse("#FCA5A5"), SKColor.Parse("#7F1D1D"), SKColor.Parse("#FEF2F2"), SKColor.Parse("#EF4444"), HardwareShellForm.MsxDesktop, false, false, "CASIO PV-7 MSX"),

        // MSX2 (16..20)
        WindosHardwareSkin.Msx2PhilipsNms8250 => new("Philips NMS-8250 MSX2", SKColor.Parse("#3B4252"), SKColor.Parse("#1E2430"), SKColor.Parse("#64748B"), SKColor.Parse("#0F131A"), SKColor.Parse("#60A5FA"), SKColor.Parse("#2E3440"), SKColor.Parse("#E5E9F0"), SKColor.Parse("#22C55E"), HardwareShellForm.MsxTower, false, true, "PHILIPS NMS-8250 MSX2"),
        WindosHardwareSkin.Msx2PhilipsNms8280 => new("Philips NMS-8280", SKColor.Parse("#232732"), SKColor.Parse("#0F1218"), SKColor.Parse("#475569"), SKColor.Parse("#0B0E14"), SKColor.Parse("#38BDF8"), SKColor.Parse("#1E293B"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#38BDF8"), HardwareShellForm.MsxTower, false, true, "PHILIPS NMS-8280 MSX2"),
        WindosHardwareSkin.Msx2SonyHbF1Xd => new("Sony HB-F1XD", SKColor.Parse("#18181B"), SKColor.Parse("#09090B"), SKColor.Parse("#3F3F46"), SKColor.Parse("#050507"), SKColor.Parse("#818CF8"), SKColor.Parse("#27272A"), SKColor.Parse("#E4E4E7"), SKColor.Parse("#EF4444"), HardwareShellForm.MsxDesktop, false, true, "SONY HB-F1XD MSX2"),
        WindosHardwareSkin.Msx2PanasonicFsA1F => new("Panasonic FS-A1F", SKColor.Parse("#334155"), SKColor.Parse("#161D29"), SKColor.Parse("#64748B"), SKColor.Parse("#0E131B"), SKColor.Parse("#F59E0B"), SKColor.Parse("#1E293B"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), HardwareShellForm.MsxDesktop, false, false, "PANASONIC FS-A1F"),
        WindosHardwareSkin.Msx2SanyoPhc23 => new("Sanyo Wavy PHC-23", SKColor.Parse("#2E2A3B"), SKColor.Parse("#16131E"), SKColor.Parse("#5B4E78"), SKColor.Parse("#0F0D15"), SKColor.Parse("#EC4899"), SKColor.Parse("#312E81"), SKColor.Parse("#FDF2F8"), SKColor.Parse("#EC4899"), HardwareShellForm.MsxDesktop, false, false, "SANYO WAVY MSX2"),

        // MSX2+ (21..24)
        WindosHardwareSkin.Msx2PlusSonyHbF1Xdj => new("Sony HB-F1XDJ MSX2+", SKColor.Parse("#1E1B2E"), SKColor.Parse("#0B0914"), SKColor.Parse("#6366F1"), SKColor.Parse("#07060D"), SKColor.Parse("#A855F7"), SKColor.Parse("#312E81"), SKColor.Parse("#EDE9FE"), SKColor.Parse("#A855F7"), HardwareShellForm.MsxDesktop, false, true, "SONY HB-F1XDJ MSX2+"),
        WindosHardwareSkin.Msx2PlusPanasonicFsA1Wsx => new("Panasonic FS-A1WSX", SKColor.Parse("#272A36"), SKColor.Parse("#11131A"), SKColor.Parse("#4F46E5"), SKColor.Parse("#0B0D13"), SKColor.Parse("#38BDF8"), SKColor.Parse("#1E293B"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#22C55E"), HardwareShellForm.MsxDesktop, false, true, "PANASONIC FS-A1WSX"),
        WindosHardwareSkin.Msx2PlusSanyoWavy70Fd => new("Sanyo Wavy 70FD", SKColor.Parse("#242938"), SKColor.Parse("#10141F"), SKColor.Parse("#8B5CF6"), SKColor.Parse("#0A0D14"), SKColor.Parse("#C084FC"), SKColor.Parse("#3B0764"), SKColor.Parse("#F3E8FF"), SKColor.Parse("#EC4899"), HardwareShellForm.MsxDesktop, false, false, "SANYO WAVY 70FD"),
        WindosHardwareSkin.Msx2PlusAuroraEdition => new("STORM AURORA MSX2+", SKColor.Parse("#120D29"), SKColor.Parse("#060414"), SKColor.Parse("#8B5CF6"), SKColor.Parse("#080512"), SKColor.Parse("#00E5FF"), SKColor.Parse("#8B5CF6"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#00E5FF"), HardwareShellForm.Aurora, false, false, "STORM AURORA MSX2+"),

        // MSX Turbo R (25..27)
        WindosHardwareSkin.MsxTurboRFsA1St => new("Panasonic FS-A1ST", SKColor.Parse("#1E2028"), SKColor.Parse("#0B0C11"), SKColor.Parse("#EC4899"), SKColor.Parse("#08090D"), SKColor.Parse("#EC4899"), SKColor.Parse("#334155"), SKColor.Parse("#FDF2F8"), SKColor.Parse("#EC4899"), HardwareShellForm.MsxTower, false, true, "PANASONIC FS-A1ST R800"),
        WindosHardwareSkin.MsxTurboRFsA1Gt => new("Panasonic FS-A1GT MIDI", SKColor.Parse("#171923"), SKColor.Parse("#08090F"), SKColor.Parse("#F43F5E"), SKColor.Parse("#050609"), SKColor.Parse("#22D3EE"), SKColor.Parse("#EC4899"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22D3EE"), HardwareShellForm.MsxTower, false, true, "PANASONIC FS-A1GT TURBO R"),
        WindosHardwareSkin.MsxTurboRAurora => new("STORM AURORA TURBO R", SKColor.Parse("#1A0A22"), SKColor.Parse("#08030E"), SKColor.Parse("#EC4899"), SKColor.Parse("#0B0410"), SKColor.Parse("#EC4899"), SKColor.Parse("#00E5FF"), SKColor.Parse("#FCE7F3"), SKColor.Parse("#EC4899"), HardwareShellForm.Aurora, false, false, "STORM TURBO R AURORA"),

        // Microsoft Windows 3x / 9x & STORM (28..31)
        WindosHardwareSkin.Win3xWorkstation => new("Windows 3.1 Workstation", SKColor.Parse("#CBD5E1"), SKColor.Parse("#94A3B8"), SKColor.Parse("#0284C7"), SKColor.Parse("#1E293B"), SKColor.Parse("#38BDF8"), SKColor.Parse("#0369A1"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), HardwareShellForm.WindowsCrt, false, true, "MICROSOFT WINDOWS 3.11"),
        WindosHardwareSkin.Win95DesktopTower => new("Windows 95 Desktop", SKColor.Parse("#D4D0C8"), SKColor.Parse("#9A958C"), SKColor.Parse("#008080"), SKColor.Parse("#14191D"), SKColor.Parse("#06B6D4"), SKColor.Parse("#0E7490"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), HardwareShellForm.WindowsCrt, false, false, "MICROSOFT WINDOWS 95"),
        WindosHardwareSkin.Win98SeMultimedia => new("Windows 98 SE MMX", SKColor.Parse("#334155"), SKColor.Parse("#0F172A"), SKColor.Parse("#10B981"), SKColor.Parse("#090D16"), SKColor.Parse("#10B981"), SKColor.Parse("#38BDF8"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#10B981"), HardwareShellForm.WindowsCrt, false, true, "MICROSOFT WINDOWS 98 SE"),
        WindosHardwareSkin.StormAuroraWindos => new("STORM WINDOS AURORA PC", SKColor.Parse("#0C1426"), SKColor.Parse("#040812"), SKColor.Parse("#00E5FF"), SKColor.Parse("#060A14"), SKColor.Parse("#00E5FF"), SKColor.Parse("#10B981"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#00E5FF"), HardwareShellForm.Aurora, false, false, "STORM WINDOS AURORA"),

        // Wave 2 Expanded PC / VR / Soviet / Workstation / Zemmix / SVI / STORM (32..50)
        WindosHardwareSkin.IbmPc5150Mono => new("IBM 5150 Mono MDA", SKColor.Parse("#DDD6C4"), SKColor.Parse("#A79F8A"), SKColor.Parse("#4B4942"), SKColor.Parse("#111C13"), SKColor.Parse("#22C55E"), SKColor.Parse("#334155"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#EF4444"), HardwareShellForm.Ibm5150Mono, false, false, "IBM 5151 MDA PHOSPHOR"),
        WindosHardwareSkin.IbmPcJrHome => new("IBM PCjr 4860 Home", SKColor.Parse("#EAE4D6"), SKColor.Parse("#BEB6A2"), SKColor.Parse("#716D63"), SKColor.Parse("#181A20"), SKColor.Parse("#F97316"), SKColor.Parse("#38BDF8"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), HardwareShellForm.PcJrConsole, false, false, "IBM PCjr 4860"),
        WindosHardwareSkin.TandyVisModular => new("Tandy VIS Modular CD", SKColor.Parse("#2B2E36"), SKColor.Parse("#111318"), SKColor.Parse("#525866"), SKColor.Parse("#0B0D12"), SKColor.Parse("#F59E0B"), SKColor.Parse("#10B981"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#22C55E"), HardwareShellForm.TandyVisCd, false, true, "TANDY VIS MODULAR"),
        WindosHardwareSkin.ForteVfx1Headset => new("Forte VFX1 CyberPuck VR", SKColor.Parse("#1A1F33"), SKColor.Parse("#080A12"), SKColor.Parse("#00E5FF"), SKColor.Parse("#05070E"), SKColor.Parse("#00E5FF"), SKColor.Parse("#8B5CF6"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#00E5FF"), HardwareShellForm.ForteVfx1Visor, true, true, "FORTE VFX1 HEADGEAR"),
        WindosHardwareSkin.SovietIskra1030 => new("Iskra-1030M (USSR)", SKColor.Parse("#C9C3B0"), SKColor.Parse("#8D8773"), SKColor.Parse("#4A4E45"), SKColor.Parse("#121A14"), SKColor.Parse("#22C55E"), SKColor.Parse("#B45309"), SKColor.Parse("#F1F5F9"), SKColor.Parse("#EF4444"), HardwareShellForm.SovietDesktop, false, false, "ISKRA-1030M PC/XT"),
        WindosHardwareSkin.SovietPoisk1 => new("Poisk-1 Compact", SKColor.Parse("#D6D1C4"), SKColor.Parse("#9C9688"), SKColor.Parse("#57534E"), SKColor.Parse("#14171B"), SKColor.Parse("#EAB308"), SKColor.Parse("#475569"), SKColor.Parse("#FEF9C3"), SKColor.Parse("#22C55E"), HardwareShellForm.SovietDesktop, false, false, "POISK-1 K1810VM88"),
        WindosHardwareSkin.SovietElektronikaMs1502 => new("Elektronika MS 1502", SKColor.Parse("#A7B89C"), SKColor.Parse("#6B7C62"), SKColor.Parse("#384735"), SKColor.Parse("#0D1910"), SKColor.Parse("#4ADE80"), SKColor.Parse("#D97706"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#22C55E"), HardwareShellForm.SovietDesktop, false, false, "ELEKTRONIKA MS 1502"),
        WindosHardwareSkin.WinNtWorkstation => new("Windows NT 4.0 Workstation", SKColor.Parse("#D6D2C9"), SKColor.Parse("#8D8980"), SKColor.Parse("#1E3A8A"), SKColor.Parse("#111827"), SKColor.Parse("#38BDF8"), SKColor.Parse("#1D4ED8"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), HardwareShellForm.WorkstationTower, false, true, "WINDOWS NT 4.0"),
        WindosHardwareSkin.Win2000ProDeck => new("Windows 2000 Pro", SKColor.Parse("#CBD5E1"), SKColor.Parse("#748296"), SKColor.Parse("#0F766E"), SKColor.Parse("#0E1726"), SKColor.Parse("#2DD4BF"), SKColor.Parse("#2563EB"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#10B981"), HardwareShellForm.WorkstationTower, false, true, "WINDOWS 2000 PRO"),
        WindosHardwareSkin.WinXpLunaStation => new("Windows XP Luna", SKColor.Parse("#245EDC"), SKColor.Parse("#14368A"), SKColor.Parse("#3B82F6"), SKColor.Parse("#0A1426"), SKColor.Parse("#22C55E"), SKColor.Parse("#F97316"), SKColor.Parse("#FFFFFF"), SKColor.Parse("#22C55E"), HardwareShellForm.WorkstationTower, false, true, "WINDOWS XP LUNA"),
        WindosHardwareSkin.WinXpSilverRoyale => new("Windows XP Silver Royale", SKColor.Parse("#E2E8F0"), SKColor.Parse("#94A3B8"), SKColor.Parse("#64748B"), SKColor.Parse("#0F172A"), SKColor.Parse("#38BDF8"), SKColor.Parse("#475569"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#38BDF8"), HardwareShellForm.WorkstationTower, false, true, "WINDOWS XP ROYALE"),
        WindosHardwareSkin.IbmOs2WarpDeck => new("IBM OS-2 Warp 4", SKColor.Parse("#1E293B"), SKColor.Parse("#0A101E"), SKColor.Parse("#2563EB"), SKColor.Parse("#060A13"), SKColor.Parse("#F43F5E"), SKColor.Parse("#38BDF8"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#38BDF8"), HardwareShellForm.WorkstationTower, false, true, "IBM OS/2 WARP 4"),
        WindosHardwareSkin.DaewooZemmixV => new("Daewoo Zemmix V", SKColor.Parse("#F1F5F9"), SKColor.Parse("#CBD5E1"), SKColor.Parse("#DC2626"), SKColor.Parse("#111827"), SKColor.Parse("#EF4444"), SKColor.Parse("#F59E0B"), SKColor.Parse("#FEF2F2"), SKColor.Parse("#EF4444"), HardwareShellForm.ZemmixConsole, false, false, "DAEWOO ZEMMIX V"),
        WindosHardwareSkin.DaewooZemmixSuperV => new("Daewoo Zemmix Super V", SKColor.Parse("#E2E8F0"), SKColor.Parse("#94A3B8"), SKColor.Parse("#1D4ED8"), SKColor.Parse("#0F172A"), SKColor.Parse("#3B82F6"), SKColor.Parse("#F59E0B"), SKColor.Parse("#EFF6FF"), SKColor.Parse("#38BDF8"), HardwareShellForm.ZemmixConsole, false, true, "ZEMMIX SUPER V"),
        WindosHardwareSkin.DaewooZemmixTurbo => new("Daewoo Zemmix Turbo", SKColor.Parse("#18181B"), SKColor.Parse("#09090B"), SKColor.Parse("#E11D48"), SKColor.Parse("#050507"), SKColor.Parse("#F43F5E"), SKColor.Parse("#06B6D4"), SKColor.Parse("#FFE4E6"), SKColor.Parse("#F43F5E"), HardwareShellForm.ZemmixConsole, false, true, "ZEMMIX TURBO MSX2+"),
        WindosHardwareSkin.Sv318Classic => new("SpectraVideo SV-318", SKColor.Parse("#202229"), SKColor.Parse("#0C0D12"), SKColor.Parse("#EA580C"), SKColor.Parse("#08090C"), SKColor.Parse("#F97316"), SKColor.Parse("#334155"), SKColor.Parse("#FFF7ED"), SKColor.Parse("#F97316"), HardwareShellForm.SpectraVideoHome, false, false, "SPECTRAVIDEO SV-318"),
        WindosHardwareSkin.Sv328Professional => new("SpectraVideo SV-328", SKColor.Parse("#16181F"), SKColor.Parse("#08090D"), SKColor.Parse("#F59E0B"), SKColor.Parse("#050608"), SKColor.Parse("#FB923C"), SKColor.Parse("#1E293B"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#22C55E"), HardwareShellForm.SpectraVideoHome, false, true, "SPECTRAVIDEO SV-328"),
        WindosHardwareSkin.StormQuantumPc86 => new("STORM QUANTUM PC86", SKColor.Parse("#0F172A"), SKColor.Parse("#040711"), SKColor.Parse("#00E5FF"), SKColor.Parse("#050814"), SKColor.Parse("#00E5FF"), SKColor.Parse("#A855F7"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#00E5FF"), HardwareShellForm.Aurora, true, true, "STORM QUANTUM PC86"),
        WindosHardwareSkin.StormRussianRetro => new("STORM RUSSIAN RETRO", SKColor.Parse("#1D261F"), SKColor.Parse("#0A0F0B"), SKColor.Parse("#10B981"), SKColor.Parse("#070C08"), SKColor.Parse("#F59E0B"), SKColor.Parse("#EF4444"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#22C55E"), HardwareShellForm.SovietDesktop, false, true, "STORM RUSSIAN RETRO"),

        // IBM PCjr (51..59)
        WindosHardwareSkin.PcJrChicletCream => new("IBM PCjr Chiclet Cream", SKColor.Parse("#E8E2D4"), SKColor.Parse("#A29B8B"), SKColor.Parse("#EA580C"), SKColor.Parse("#181A20"), SKColor.Parse("#EA580C"), SKColor.Parse("#64748B"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#F97316"), HardwareShellForm.PcJrConsole, false, false, "IBM PCjr CHICLET"),
        WindosHardwareSkin.PcJr4863Rgb => new("IBM 4863 Color RGB", SKColor.Parse("#D6CFC0"), SKColor.Parse("#7A7467"), SKColor.Parse("#0284C7"), SKColor.Parse("#141920"), SKColor.Parse("#38BDF8"), SKColor.Parse("#475569"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), HardwareShellForm.DosCrt, false, false, "IBM 4863 RGB"),
        WindosHardwareSkin.PcJrTandy1000 => new("Tandy 1000 3-Voice Cream", SKColor.Parse("#DAD3C2"), SKColor.Parse("#8C8576"), SKColor.Parse("#16A34A"), SKColor.Parse("#151A16"), SKColor.Parse("#22C55E"), SKColor.Parse("#334155"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#22C55E"), HardwareShellForm.PcJrConsole, false, false, "TANDY 3-VOICE"),
        WindosHardwareSkin.PcJrTwinCartridge => new("PCjr Twin-Cartridge Slate", SKColor.Parse("#343842"), SKColor.Parse("#1A1D24"), SKColor.Parse("#F97316"), SKColor.Parse("#101218"), SKColor.Parse("#F97316"), SKColor.Parse("#475569"), SKColor.Parse("#FFF7ED"), SKColor.Parse("#EF4444"), HardwareShellForm.PcJrConsole, false, true, "PCjr DUAL CARTRIDGE"),
        WindosHardwareSkin.PcJrSierraIvory => new("Sierra 16-Color Ivory", SKColor.Parse("#E6DFCF"), SKColor.Parse("#9C9484"), SKColor.Parse("#2563EB"), SKColor.Parse("#141822"), SKColor.Parse("#3B82F6"), SKColor.Parse("#64748B"), SKColor.Parse("#EFF6FF"), SKColor.Parse("#22C55E"), HardwareShellForm.DosCrt, false, false, "PCjr 16-COLOR"),
        WindosHardwareSkin.PcJrIrStealth => new("PCjr Infrared Stealth", SKColor.Parse("#1E212B"), SKColor.Parse("#0F1117"), SKColor.Parse("#EF4444"), SKColor.Parse("#090B0F"), SKColor.Parse("#EF4444"), SKColor.Parse("#3F3F46"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), HardwareShellForm.PcJrConsole, false, true, "PCjr INFRARED PRO"),
        WindosHardwareSkin.PcJrCobalt8088 => new("IBM Cobalt 8088", SKColor.Parse("#1A2842"), SKColor.Parse("#0E1626"), SKColor.Parse("#38BDF8"), SKColor.Parse("#090F1A"), SKColor.Parse("#38BDF8"), SKColor.Parse("#1D4ED8"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#38BDF8"), HardwareShellForm.PcJrConsole, false, true, "IBM 8088 PCjr"),
        WindosHardwareSkin.PcJrStormAmber => new("STORM PCjr AmberCRT", SKColor.Parse("#302418"), SKColor.Parse("#18110B"), SKColor.Parse("#F59E0B"), SKColor.Parse("#100B06"), SKColor.Parse("#F59E0B"), SKColor.Parse("#78350F"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B"), HardwareShellForm.PcJrConsole, false, false, "STORM PCjr AMBER"),
        WindosHardwareSkin.PcJrStormNeon => new("STORM PCjr CYBER", SKColor.Parse("#121528"), SKColor.Parse("#080A16"), SKColor.Parse("#00E5FF"), SKColor.Parse("#060812"), SKColor.Parse("#00E5FF"), SKColor.Parse("#EC4899"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#00E5FF"), HardwareShellForm.Aurora, true, true, "STORM PCjr NEON"),

        // Tandy Memorex VIS (60..68)
        WindosHardwareSkin.VisMemorexMd2500 => new("Memorex MD-2500 Graphite", SKColor.Parse("#2C303A"), SKColor.Parse("#151820"), SKColor.Parse("#38BDF8"), SKColor.Parse("#0D1016"), SKColor.Parse("#38BDF8"), SKColor.Parse("#475569"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#38BDF8"), HardwareShellForm.TandyVisCd, false, true, "MEMOREX MD-2500"),
        WindosHardwareSkin.VisRadioShackAv => new("RadioShack Hi-Fi Black", SKColor.Parse("#181A20"), SKColor.Parse("#0B0C10"), SKColor.Parse("#EF4444"), SKColor.Parse("#07080B"), SKColor.Parse("#EF4444"), SKColor.Parse("#334155"), SKColor.Parse("#FEF2F2"), SKColor.Parse("#EF4444"), HardwareShellForm.TandyVisCd, false, true, "RADIOSHACK VIS"),
        WindosHardwareSkin.VisLaserEmerald => new("Tandy VIS Laser Emerald", SKColor.Parse("#142A26"), SKColor.Parse("#0A1614"), SKColor.Parse("#10B981"), SKColor.Parse("#06100E"), SKColor.Parse("#10B981"), SKColor.Parse("#047857"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#22C55E"), HardwareShellForm.TandyVisCd, false, true, "VIS OPTICAL CD"),
        WindosHardwareSkin.VisZenithSlate => new("Zenith Modular Slate", SKColor.Parse("#383E4B"), SKColor.Parse("#1D2129"), SKColor.Parse("#FBBF24"), SKColor.Parse("#11141A"), SKColor.Parse("#FBBF24"), SKColor.Parse("#64748B"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B"), HardwareShellForm.TandyVisCd, false, true, "ZENITH VIS"),
        WindosHardwareSkin.VisLivingRoomSilver => new("VIS Living Room Silver", SKColor.Parse("#949CA8"), SKColor.Parse("#4F5560"), SKColor.Parse("#0EA5E9"), SKColor.Parse("#1E242C"), SKColor.Parse("#38BDF8"), SKColor.Parse("#CBD5E1"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), HardwareShellForm.TandyVisCd, false, true, "VIS TV SILVER"),
        WindosHardwareSkin.VisMemorexBronze => new("Memorex Walnut & Bronze", SKColor.Parse("#4A3122"), SKColor.Parse("#24160F"), SKColor.Parse("#F59E0B"), SKColor.Parse("#160E09"), SKColor.Parse("#F59E0B"), SKColor.Parse("#92400E"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B"), HardwareShellForm.TandyVisCd, false, false, "MEMOREX BRONZE"),
        WindosHardwareSkin.VisMidnightIr => new("Tandy VIS Infrared Pro", SKColor.Parse("#161926"), SKColor.Parse("#0B0D14"), SKColor.Parse("#8B5CF6"), SKColor.Parse("#070910"), SKColor.Parse("#A78BFA"), SKColor.Parse("#312E81"), SKColor.Parse("#EDE9FE"), SKColor.Parse("#8B5CF6"), HardwareShellForm.TandyVisCd, false, true, "VIS IR REMOTE"),
        WindosHardwareSkin.VisStormGold => new("STORM VIS GOLD EDITION", SKColor.Parse("#241D12"), SKColor.Parse("#120D07"), SKColor.Parse("#F59E0B"), SKColor.Parse("#0D0905"), SKColor.Parse("#FBBF24"), SKColor.Parse("#B45309"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B"), HardwareShellForm.TandyVisCd, false, true, "STORM VIS GOLD"),
        WindosHardwareSkin.VisStormAurora => new("STORM VIS CYBER DECK", SKColor.Parse("#111428"), SKColor.Parse("#070914"), SKColor.Parse("#00E5FF"), SKColor.Parse("#050710"), SKColor.Parse("#00E5FF"), SKColor.Parse("#F59E0B"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#00E5FF"), HardwareShellForm.Aurora, true, true, "STORM VIS CYBER"),

        // MSX1 expanded (69..72)
        WindosHardwareSkin.MsxSanyoMpc100 => new("Sanyo MPC-100 Ivory", SKColor.Parse("#D4CEC0"), SKColor.Parse("#888276"), SKColor.Parse("#2563EB"), SKColor.Parse("#181C24"), SKColor.Parse("#3B82F6"), SKColor.Parse("#475569"), SKColor.Parse("#EFF6FF"), SKColor.Parse("#22C55E"), HardwareShellForm.MsxDesktop, false, false, "SANYO MPC-100"),
        WindosHardwareSkin.MsxMitsubishiMlf80 => new("Mitsubishi ML-F80 Silver", SKColor.Parse("#7B8391"), SKColor.Parse("#414752"), SKColor.Parse("#F59E0B"), SKColor.Parse("#161A20"), SKColor.Parse("#F59E0B"), SKColor.Parse("#94A3B8"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#F59E0B"), HardwareShellForm.MsxDesktop, false, true, "MITSUBISHI MSX"),
        WindosHardwareSkin.MsxGoldstarFc200 => new("GoldStar FC-200 Compact", SKColor.Parse("#272C38"), SKColor.Parse("#12151C"), SKColor.Parse("#22C55E"), SKColor.Parse("#0B0D12"), SKColor.Parse("#22C55E"), SKColor.Parse("#334155"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#22C55E"), HardwareShellForm.MsxDesktop, false, false, "GOLDSTAR FC-200"),
        WindosHardwareSkin.MsxStormCyber => new("STORM MSX1 NEON DECK", SKColor.Parse("#14112B"), SKColor.Parse("#090717"), SKColor.Parse("#00E5FF"), SKColor.Parse("#070512"), SKColor.Parse("#00E5FF"), SKColor.Parse("#EC4899"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#00E5FF"), HardwareShellForm.Aurora, true, true, "STORM MSX1 NEON"),

        // MSX2 expanded (73..74)
        WindosHardwareSkin.Msx2SonyHbF900 => new("Sony HB-F900 Video Pro", SKColor.Parse("#2D313B"), SKColor.Parse("#171A21"), SKColor.Parse("#60A5FA"), SKColor.Parse("#0D1016"), SKColor.Parse("#60A5FA"), SKColor.Parse("#334155"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#38BDF8"), HardwareShellForm.MsxTower, false, true, "SONY HB-F900"),
        WindosHardwareSkin.Msx2StormViolet => new("STORM MSX2 ULTRA VIOLET", SKColor.Parse("#191230"), SKColor.Parse("#0C081A"), SKColor.Parse("#A855F7"), SKColor.Parse("#080512"), SKColor.Parse("#C084FC"), SKColor.Parse("#6366F1"), SKColor.Parse("#F3E8FF"), SKColor.Parse("#A855F7"), HardwareShellForm.Aurora, true, true, "STORM MSX2 ULTRA"),

        // MSX2+ expanded (75..80)
        WindosHardwareSkin.Msx2PlusPanasonicFx => new("Panasonic FS-A1FX", SKColor.Parse("#181B22"), SKColor.Parse("#0B0D12"), SKColor.Parse("#22C55E"), SKColor.Parse("#07090C"), SKColor.Parse("#22C55E"), SKColor.Parse("#334155"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#22C55E"), HardwareShellForm.MsxDesktop, false, true, "FS-A1FX MSX2+"),
        WindosHardwareSkin.Msx2PlusSanyoWavy35 => new("Sanyo Wavy PHC-35J", SKColor.Parse("#333642"), SKColor.Parse("#1A1C24"), SKColor.Parse("#FB7185"), SKColor.Parse("#0E1016"), SKColor.Parse("#FB7185"), SKColor.Parse("#475569"), SKColor.Parse("#FFE4E6"), SKColor.Parse("#F43F5E"), HardwareShellForm.MsxDesktop, false, false, "SANYO PHC-35J"),
        WindosHardwareSkin.Msx2PlusV9958Cobalt => new("V9958 Cobalt Studio", SKColor.Parse("#172542"), SKColor.Parse("#0C1426"), SKColor.Parse("#60A5FA"), SKColor.Parse("#080E1A"), SKColor.Parse("#60A5FA"), SKColor.Parse("#1E40AF"), SKColor.Parse("#DBEAFE"), SKColor.Parse("#38BDF8"), HardwareShellForm.MsxTower, false, true, "V9958 STUDIO"),
        WindosHardwareSkin.Msx2PlusToshibaFsA1 => new("Panasonic FS-A1WX Gold", SKColor.Parse("#2B261E"), SKColor.Parse("#14110C"), SKColor.Parse("#F59E0B"), SKColor.Parse("#0D0B08"), SKColor.Parse("#FBBF24"), SKColor.Parse("#78350F"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B"), HardwareShellForm.MsxDesktop, false, true, "FS-A1WX GOLD"),
        WindosHardwareSkin.Msx2PlusYjkNeon => new("MSX2+ YJK Neon", SKColor.Parse("#1A112B"), SKColor.Parse("#0E091A"), SKColor.Parse("#E879F9"), SKColor.Parse("#090512"), SKColor.Parse("#E879F9"), SKColor.Parse("#8B5CF6"), SKColor.Parse("#FAE8FF"), SKColor.Parse("#E879F9"), HardwareShellForm.Aurora, true, true, "V9958 YJK NEON"),
        WindosHardwareSkin.Msx2PlusStormCyber => new("STORM MSX2+ CYBER", SKColor.Parse("#10172C"), SKColor.Parse("#070A16"), SKColor.Parse("#00E5FF"), SKColor.Parse("#050812"), SKColor.Parse("#00E5FF"), SKColor.Parse("#A855F7"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#00E5FF"), HardwareShellForm.Aurora, true, true, "STORM MSX2+"),

        // MSX Turbo R expanded (81..87)
        WindosHardwareSkin.MsxTurboRR800Carbon => new("R800 Carbon Edition", SKColor.Parse("#1E1F24"), SKColor.Parse("#111216"), SKColor.Parse("#FB923C"), SKColor.Parse("#0A0B0E"), SKColor.Parse("#FB923C"), SKColor.Parse("#3F3F46"), SKColor.Parse("#FFF7ED"), SKColor.Parse("#FB923C"), HardwareShellForm.MsxTower, false, true, "R800 28.6 MHZ"),
        WindosHardwareSkin.MsxTurboRStormViolet => new("STORM TURBO R VIOLET", SKColor.Parse("#1A1230"), SKColor.Parse("#0F0A1F"), SKColor.Parse("#F59E0B"), SKColor.Parse("#090614"), SKColor.Parse("#F59E0B"), SKColor.Parse("#8B5CF6"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B"), HardwareShellForm.Aurora, true, true, "STORM TURBO R"),
        WindosHardwareSkin.MsxTurboRMidiChampagne => new("FS-A1GT MIDI Champagne", SKColor.Parse("#3E382E"), SKColor.Parse("#1F1C16"), SKColor.Parse("#EC4899"), SKColor.Parse("#12100C"), SKColor.Parse("#EC4899"), SKColor.Parse("#78716C"), SKColor.Parse("#FDF2F8"), SKColor.Parse("#EC4899"), HardwareShellForm.MsxTower, false, true, "A1GT MIDI PRO"),
        WindosHardwareSkin.MsxTurboRTitanium => new("R800 28MHz Titanium", SKColor.Parse("#475569"), SKColor.Parse("#1E293B"), SKColor.Parse("#38BDF8"), SKColor.Parse("#0F172A"), SKColor.Parse("#38BDF8"), SKColor.Parse("#64748B"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#38BDF8"), HardwareShellForm.MsxTower, false, true, "R800 TITANIUM"),
        WindosHardwareSkin.MsxTurboRPcmCrimson => new("Turbo R PCM Crimson", SKColor.Parse("#3A1620"), SKColor.Parse("#1C090E"), SKColor.Parse("#F43F5E"), SKColor.Parse("#100508"), SKColor.Parse("#F43F5E"), SKColor.Parse("#881337"), SKColor.Parse("#FFE4E6"), SKColor.Parse("#F43F5E"), HardwareShellForm.MsxDesktop, false, true, "TURBO R PCM"),
        WindosHardwareSkin.MsxTurboRAsciiObsidian => new("ASCII R800 Obsidian", SKColor.Parse("#15171E"), SKColor.Parse("#090A0F"), SKColor.Parse("#E879F9"), SKColor.Parse("#050609"), SKColor.Parse("#E879F9"), SKColor.Parse("#312E81"), SKColor.Parse("#FAE8FF"), SKColor.Parse("#E879F9"), HardwareShellForm.MsxTower, false, true, "ASCII R800"),
        WindosHardwareSkin.MsxTurboRGunmetalLab => new("Turbo R Gunmetal DevLab", SKColor.Parse("#282D35"), SKColor.Parse("#14171D"), SKColor.Parse("#22C55E"), SKColor.Parse("#0C0E12"), SKColor.Parse("#22C55E"), SKColor.Parse("#475569"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#22C55E"), HardwareShellForm.MsxDesktop, false, true, "TURBO R DEVLAB"),

        // SpectraVideo SV-318/328 expanded (88..95)
        WindosHardwareSkin.Svi318Mk2 => new("SpectraVideo SVI-318 MKII", SKColor.Parse("#272930"), SKColor.Parse("#131519"), SKColor.Parse("#F97316"), SKColor.Parse("#0B0C10"), SKColor.Parse("#F97316"), SKColor.Parse("#475569"), SKColor.Parse("#FFF7ED"), SKColor.Parse("#F97316"), HardwareShellForm.SpectraVideoHome, false, false, "SVI-318 MKII"),
        WindosHardwareSkin.Svi328Mk2Black => new("SpectraVideo SVI-328 Black", SKColor.Parse("#181A20"), SKColor.Parse("#0A0B0F"), SKColor.Parse("#F59E0B"), SKColor.Parse("#06070A"), SKColor.Parse("#F59E0B"), SKColor.Parse("#334155"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B"), HardwareShellForm.SpectraVideoHome, false, true, "SVI-328 PRO"),
        WindosHardwareSkin.Svi728Msx => new("SpectraVideo SVI-728", SKColor.Parse("#333742"), SKColor.Parse("#181A22"), SKColor.Parse("#38BDF8"), SKColor.Parse("#0D1016"), SKColor.Parse("#38BDF8"), SKColor.Parse("#475569"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#38BDF8"), HardwareShellForm.SpectraVideoHome, false, true, "SVI-728 SYSTEM"),
        WindosHardwareSkin.Svi738Xpress => new("SVI-738 X'Press Portable", SKColor.Parse("#3C3E45"), SKColor.Parse("#1E2026"), SKColor.Parse("#22C55E"), SKColor.Parse("#101217"), SKColor.Parse("#22C55E"), SKColor.Parse("#64748B"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#22C55E"), HardwareShellForm.DosLaptop, false, true, "SVI-738 XPRESS"),
        WindosHardwareSkin.Svi601Expander => new("SVI-601 Super Expander", SKColor.Parse("#242833"), SKColor.Parse("#12151C"), SKColor.Parse("#A855F7"), SKColor.Parse("#0A0C12"), SKColor.Parse("#A855F7"), SKColor.Parse("#3B0764"), SKColor.Parse("#F3E8FF"), SKColor.Parse("#A855F7"), HardwareShellForm.SpectraVideoHome, false, true, "SVI-601 EXPANDER"),
        WindosHardwareSkin.SviNordicAmber => new("SVI Nordic Amber", SKColor.Parse("#38291B"), SKColor.Parse("#1A130B"), SKColor.Parse("#F59E0B"), SKColor.Parse("#110C07"), SKColor.Parse("#FBBF24"), SKColor.Parse("#78350F"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B"), HardwareShellForm.SpectraVideoHome, false, false, "SVI NORDIC"),
        WindosHardwareSkin.SviStormEmber => new("STORM SVI EMBER FORGE", SKColor.Parse("#2B1410"), SKColor.Parse("#140907"), SKColor.Parse("#EA580C"), SKColor.Parse("#0D0504"), SKColor.Parse("#FB923C"), SKColor.Parse("#7C2D12"), SKColor.Parse("#FFF7ED"), SKColor.Parse("#EA580C"), HardwareShellForm.Aurora, false, true, "STORM SVI EMBER"),
        WindosHardwareSkin.SviStormCyber => new("STORM SVI CYBER WEDGE", SKColor.Parse("#121528"), SKColor.Parse("#070914"), SKColor.Parse("#00E5FF"), SKColor.Parse("#050710"), SKColor.Parse("#00E5FF"), SKColor.Parse("#EA580C"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#00E5FF"), HardwareShellForm.Aurora, true, true, "STORM SVI NEON"),

        // Windows 3x expanded (96..104)
        WindosHardwareSkin.Win3xProgmanTeal => new("Program Manager Teal", SKColor.Parse("#1D3B3F"), SKColor.Parse("#102528"), SKColor.Parse("#2DD4BF"), SKColor.Parse("#091618"), SKColor.Parse("#2DD4BF"), SKColor.Parse("#115E59"), SKColor.Parse("#CCFBF1"), SKColor.Parse("#2DD4BF"), HardwareShellForm.WindowsCrt, false, true, "PROGMAN 3.1"),
        WindosHardwareSkin.Win3xThinkPad700C => new("IBM ThinkPad 700C", SKColor.Parse("#1A1C20"), SKColor.Parse("#0E1013"), SKColor.Parse("#EF4444"), SKColor.Parse("#08090B"), SKColor.Parse("#EF4444"), SKColor.Parse("#334155"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), HardwareShellForm.DosLaptop, false, false, "THINKPAD 700C"),
        WindosHardwareSkin.Win3xCompaqDeskpro => new("Compaq Deskpro 486", SKColor.Parse("#C5BFB0"), SKColor.Parse("#8E887B"), SKColor.Parse("#0D9488"), SKColor.Parse("#1A1D20"), SKColor.Parse("#14B8A6"), SKColor.Parse("#475569"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), HardwareShellForm.WindowsCrt, false, false, "DESKPRO 486"),
        WindosHardwareSkin.Win3xAstBravo => new("AST Bravo 486DX2", SKColor.Parse("#CEC7B6"), SKColor.Parse("#918B7D"), SKColor.Parse("#0284C7"), SKColor.Parse("#181D24"), SKColor.Parse("#38BDF8"), SKColor.Parse("#475569"), SKColor.Parse("#F0F9FF"), SKColor.Parse("#38BDF8"), HardwareShellForm.WindowsCrt, false, false, "AST BRAVO 486"),
        WindosHardwareSkin.Win3xDell486 => new("Dell Dimension 486", SKColor.Parse("#334155"), SKColor.Parse("#182230"), SKColor.Parse("#38BDF8"), SKColor.Parse("#0D131C"), SKColor.Parse("#38BDF8"), SKColor.Parse("#1E293B"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#22C55E"), HardwareShellForm.WindowsCrt, false, true, "DELL 486DX"),
        WindosHardwareSkin.Win3xGateway2000 => new("Gateway 2000 CrystalScan", SKColor.Parse("#DAD4C8"), SKColor.Parse("#948E82"), SKColor.Parse("#16A34A"), SKColor.Parse("#161C18"), SKColor.Parse("#22C55E"), SKColor.Parse("#475569"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#22C55E"), HardwareShellForm.WindowsCrt, false, false, "GATEWAY 2000"),
        WindosHardwareSkin.Win3xWorkgroups => new("Workgroups 3.11 Slate", SKColor.Parse("#263344"), SKColor.Parse("#121A24"), SKColor.Parse("#22D3EE"), SKColor.Parse("#0B1018"), SKColor.Parse("#22D3EE"), SKColor.Parse("#1E3A5F"), SKColor.Parse("#ECFEFF"), SKColor.Parse("#22D3EE"), HardwareShellForm.WindowsCrt, false, true, "WFW 3.11"),
        WindosHardwareSkin.Win3xHotdogStand => new("Hotdog Stand Retro", SKColor.Parse("#991B1B"), SKColor.Parse("#520A0A"), SKColor.Parse("#FACC15"), SKColor.Parse("#1A0505"), SKColor.Parse("#FACC15"), SKColor.Parse("#DC2626"), SKColor.Parse("#FEF9C3"), SKColor.Parse("#FACC15"), HardwareShellForm.WindowsCrt, false, false, "WIN 3.1 RETRO"),
        WindosHardwareSkin.Win3xStormTeal => new("STORM WIN3X AURORA", SKColor.Parse("#0D202A"), SKColor.Parse("#061017"), SKColor.Parse("#00E5FF"), SKColor.Parse("#040B10"), SKColor.Parse("#00E5FF"), SKColor.Parse("#14B8A6"), SKColor.Parse("#CCFBF1"), SKColor.Parse("#00E5FF"), HardwareShellForm.Aurora, true, true, "STORM WIN 3X"),

        // Windows 9x expanded (105..110)
        WindosHardwareSkin.Win95Osr2Tower => new("Windows 95 OSR2 Tower", SKColor.Parse("#C8C2B4"), SKColor.Parse("#8C8678"), SKColor.Parse("#0284C7"), SKColor.Parse("#14191D"), SKColor.Parse("#38BDF8"), SKColor.Parse("#0369A1"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), HardwareShellForm.WindowsCrt, false, false, "WINDOWS 95 OSR2"),
        WindosHardwareSkin.Win98GoldEdition => new("Windows 98 Gold Edition", SKColor.Parse("#283446"), SKColor.Parse("#141C28"), SKColor.Parse("#F59E0B"), SKColor.Parse("#0A0E14"), SKColor.Parse("#F59E0B"), SKColor.Parse("#1E3A8A"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#22C55E"), HardwareShellForm.WindowsCrt, false, true, "WINDOWS 98"),
        WindosHardwareSkin.Win9xVoodoo2Rig => new("Pentium II Voodoo2 Rig", SKColor.Parse("#181A22"), SKColor.Parse("#0C0D12"), SKColor.Parse("#60A5FA"), SKColor.Parse("#08090C"), SKColor.Parse("#60A5FA"), SKColor.Parse("#1D4ED8"), SKColor.Parse("#DBEAFE"), SKColor.Parse("#10B981"), HardwareShellForm.WindowsCrt, false, true, "PENTIUM II 3DFX"),
        WindosHardwareSkin.Win9xTrinitronFd => new("Sony Trinitron FD Silver", SKColor.Parse("#8E959E"), SKColor.Parse("#535860"), SKColor.Parse("#2563EB"), SKColor.Parse("#14171D"), SKColor.Parse("#38BDF8"), SKColor.Parse("#334155"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), HardwareShellForm.WindowsCrt, false, true, "SONY TRINITRON"),
        WindosHardwareSkin.Win9xCompaqPresario => new("Compaq Presario MMX", SKColor.Parse("#363C46"), SKColor.Parse("#1D2129"), SKColor.Parse("#10B981"), SKColor.Parse("#0B0D12"), SKColor.Parse("#10B981"), SKColor.Parse("#065F46"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#10B981"), HardwareShellForm.WindowsCrt, false, true, "COMPAQ PRESARIO"),
        WindosHardwareSkin.Win9xAwe64Studio => new("Sound Blaster AWE64 Rig", SKColor.Parse("#2A261E"), SKColor.Parse("#15130E"), SKColor.Parse("#FBBF24"), SKColor.Parse("#0D0B07"), SKColor.Parse("#FBBF24"), SKColor.Parse("#78350F"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B"), HardwareShellForm.WindowsCrt, false, true, "AWE64 STUDIO"),

        _ => new("None", SKColors.Transparent, SKColors.Transparent, SKColor.Parse("#11131A"), SKColor.Parse("#11131A"), SKColor.Parse("#38BDF8"), SKColor.Parse("#38BDF8"), SKColors.White, SKColor.Parse("#22C55E"), HardwareShellForm.DosCrt, false, false, "STORM WINDOS"),
    };

    public static bool IsSkinNone(WindosPlatform platform, GbcaAppSettings settings) =>
        !settings.Enable3dChassis || settings.GetSkinForPlatform(platform) == WindosHardwareSkin.None;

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
        float bezelPadBottom = isPreview ? 14f : Math.Clamp(sh * 0.095f, 22f, 42f);
        float extraSide = isPreview ? 9f : 22f;

        float shellLeft = Math.Max(margin, sx - bezelPadX - extraSide);
        float shellTop = Math.Max(margin, sy - bezelPadTop - (isPreview ? 5f : 14f));
        float shellRight = Math.Min(w - margin, sx + sw + bezelPadX + extraSide);
        float shellBottom = Math.Min(h - margin, sy + sh + bezelPadBottom + (isPreview ? 16f : 28f));

        float r = p.Form switch
        {
            HardwareShellForm.ForteVfx1Visor => 24f,
            HardwareShellForm.DosLaptop or HardwareShellForm.Aurora or HardwareShellForm.ZemmixConsole => 16f,
            HardwareShellForm.Ibm5150Mono or HardwareShellForm.SovietDesktop => 8f,
            _ => 12f
        };
        var shellRect = new SKRect(shellLeft, shellTop, shellRight, shellBottom);
        var shellRr = new SKRoundRect(shellRect, r);

        // 1. 3D Drop Shadow
        using (var shadowPaint = new SKPaint { Color = new SKColor(0, 0, 0, 160), MaskFilter = SKMaskFilter.CreateBlur(SKBlurStyle.Normal, isPreview ? 4f : 14f), IsAntialias = true })
        {
            var shRect = shellRect;
            shRect.Offset(0, isPreview ? 2.5f : 8f);
            canvas.DrawRoundRect(new SKRoundRect(shRect, r), shadowPaint);
        }

        // 2. Outer Chassis Body Gradient
        using (var bodyPaint = new SKPaint
        {
            IsAntialias = true,
            Shader = SKShader.CreateLinearGradient(
                new SKPoint(shellLeft, shellTop),
                new SKPoint(shellRight, shellBottom),
                p.IsMetallic
                    ? [p.BodyTop, MixColor(p.BodyTop, SKColors.White, 0.22f), p.BodyBottom]
                    : [p.BodyTop, p.BodyBottom],
                (float[]?)null,
                SKShaderTileMode.Clamp)
        })
        {
            canvas.DrawRoundRect(shellRr, bodyPaint);
        }

        // 3. Outer Bevel Rim & Neon Aura (when applicable)
        if (p.IsNeon)
        {
            using var aura = new SKPaint
            {
                Style = SKPaintStyle.Stroke,
                StrokeWidth = isPreview ? 3f : 6f,
                Color = p.AccentColor.WithAlpha(85),
                MaskFilter = SKMaskFilter.CreateBlur(SKBlurStyle.Normal, isPreview ? 3f : 8f),
                IsAntialias = true
            };
            canvas.DrawRoundRect(shellRr, aura);
        }

        using (var rimPaint = new SKPaint
        {
            Style = SKPaintStyle.Stroke,
            StrokeWidth = p.IsNeon ? 2.2f : 1.5f,
            IsAntialias = true,
            Color = p.IsNeon ? p.AccentColor : new SKColor(255, 255, 255, 115)
        })
        {
            var inset = shellRect;
            inset.Inflate(-1.5f, -1.5f);
            canvas.DrawRoundRect(new SKRoundRect(inset, Math.Max(4f, r - 1f)), rimPaint);
        }

        // 4. Form-Specific Hardware Sculpting Details
        DrawFormSpecificChassisDetails(canvas, shellRect, bezelPadBottom, p, isPreview);

        // 5. Recessed Monitor Bezel
        var bezelRect = new SKRect(sx - bezelPadX, sy - bezelPadTop, sx + sw + bezelPadX, sy + sh + bezelPadBottom);
        var bezelRr = new SKRoundRect(bezelRect, p.Form == HardwareShellForm.ForteVfx1Visor ? 14f : 10f);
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

        // 6. Emblem / Drive / Badge Decorations on Bezel
        DrawBezelBadges(canvas, bezelRect, bezelPadBottom, p, isPreview);

        // 7. Power & Turbo / FDD Activity LEDs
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
            ledCore.Color = p.SecondaryTrim.WithAlpha(210);
            canvas.DrawCircle(ledX - (isPreview ? 7f : 14f), ledY, isPreview ? 1.2f : 2.3f, ledCore);
        }

        // 8. Authentic Chassis Brand Badge
        float brandSize = isPreview ? 6.2f : Math.Clamp(bezelPadBottom * 0.40f, 10f, 14.5f);
        float brandY = bezelRect.Bottom - (isPreview ? 3.5f : bezelPadBottom * 0.25f);
        using (var brandTypeface = SKTypeface.FromFamilyName("Segoe UI", SKFontStyleWeight.Bold, SKFontStyleWidth.Normal, SKFontStyleSlant.Upright))
        using (var brandFont = new SKFont(brandTypeface, brandSize))
        using (var brandPaint = new SKPaint { Color = p.TextColor, IsAntialias = true })
        {
            canvas.DrawText(p.BrandTitle, bezelRect.MidX, brandY, SKTextAlign.Center, brandFont, brandPaint);
        }

        // 9. Recessed Screen Cutout / Preview Screen Mockup
        var lcdRect = new SKRect(sx, sy, sx + sw, sy + sh);
        if (isPreview)
        {
            using var lcdFill = new SKPaint
            {
                Shader = SKShader.CreateLinearGradient(
                    new SKPoint(lcdRect.Left, lcdRect.Top),
                    new SKPoint(lcdRect.Right, lcdRect.Bottom),
                    p.Form is HardwareShellForm.Ibm5150Mono or HardwareShellForm.SovietDesktop
                        ? [SKColor.Parse("#0E2916"), SKColor.Parse("#06130A")]
                        : [SKColor.Parse("#1E3A5F"), SKColor.Parse("#0F172A")],
                    (float[]?)null,
                    SKShaderTileMode.Clamp),
                IsAntialias = true
            };
            canvas.DrawRect(lcdRect, lcdFill);
            using var dotFont = new SKFont(SKTypeface.Default, 7.8f);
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

    private static void DrawFormSpecificChassisDetails(
        SKCanvas canvas, SKRect shellRect, float bezelPadBottom, ConsoleSkinPalette p, bool isPreview)
    {
        // Top Ventilation Louvers (standard across CRT/Desktop/Soviet/Workstation forms)
        if (p.Form != HardwareShellForm.ForteVfx1Visor && p.Form != HardwareShellForm.ZemmixConsole)
        {
            using var ventPaint = new SKPaint { Color = new SKColor(0, 0, 0, 75), StrokeWidth = isPreview ? 1.0f : 2.0f, IsAntialias = true };
            float vxStart = shellRect.Left + (isPreview ? 16f : 36f);
            float vxEnd = shellRect.Right - (isPreview ? 16f : 36f);
            float vy = shellRect.Top + (isPreview ? 4.5f : 9f);
            for (float vx = vxStart; vx < vxEnd; vx += (isPreview ? 5f : 9f))
            {
                canvas.DrawLine(vx, vy, vx, vy + (isPreview ? 3f : 6f), ventPaint);
            }
        }

        float bottomStripY = shellRect.Bottom - (isPreview ? 9f : 18f);

        switch (p.Form)
        {
            case HardwareShellForm.Ibm5150Mono:
            {
                // Dual 5.25" full-height floppy bays etched into bottom frame + metallic IBM nameplate
                using var bayPaint = new SKPaint { Color = new SKColor(20, 22, 24, 185), IsAntialias = true };
                using var slitPaint = new SKPaint { Color = SKColors.Black, StrokeWidth = isPreview ? 1.2f : 2.4f };
                float bw = isPreview ? 22f : 56f;
                float bh = isPreview ? 5f : 10f;
                float leftBay = shellRect.MidX - bw - (isPreview ? 4f : 10f);
                float rightBay = shellRect.MidX + (isPreview ? 4f : 10f);
                canvas.DrawRoundRect(new SKRoundRect(new SKRect(leftBay, bottomStripY, leftBay + bw, bottomStripY + bh), 2f), bayPaint);
                canvas.DrawRoundRect(new SKRoundRect(new SKRect(rightBay, bottomStripY, rightBay + bw, bottomStripY + bh), 2f), bayPaint);
                canvas.DrawLine(leftBay + 3, bottomStripY + bh * 0.5f, leftBay + bw - 3, bottomStripY + bh * 0.5f, slitPaint);
                canvas.DrawLine(rightBay + 3, bottomStripY + bh * 0.5f, rightBay + bw - 3, bottomStripY + bh * 0.5f, slitPaint);
                break;
            }
            case HardwareShellForm.PcJrConsole:
            {
                // Dual front cartridge slots + chicklet key accent bar
                using var slotPaint = new SKPaint { Color = new SKColor(28, 30, 36, 180), IsAntialias = true };
                float sw2 = isPreview ? 18f : 44f;
                float sh2 = isPreview ? 4f : 8f;
                canvas.DrawRoundRect(new SKRoundRect(new SKRect(shellRect.Left + (isPreview ? 14f : 32f), bottomStripY, shellRect.Left + (isPreview ? 14f : 32f) + sw2, bottomStripY + sh2), 2f), slotPaint);
                canvas.DrawRoundRect(new SKRoundRect(new SKRect(shellRect.Right - (isPreview ? 14f : 32f) - sw2, bottomStripY, shellRect.Right - (isPreview ? 14f : 32f), bottomStripY + sh2), 2f), slotPaint);
                using var irPaint = new SKPaint { Color = p.AccentColor.WithAlpha(200), IsAntialias = true };
                canvas.DrawCircle(shellRect.MidX, bottomStripY + sh2 * 0.5f, isPreview ? 1.8f : 3.5f, irPaint);
                break;
            }
            case HardwareShellForm.TandyVisCd:
            {
                // AV CD-ROM tray slot + brushed audio grille ribs
                using var trayPaint = new SKPaint { Color = new SKColor(12, 14, 18, 220), IsAntialias = true };
                using var goldRim = new SKPaint { Color = p.AccentColor.WithAlpha(180), Style = SKPaintStyle.Stroke, StrokeWidth = 1f, IsAntialias = true };
                float tw = isPreview ? 42f : 110f;
                var tray = new SKRect(shellRect.MidX - tw * 0.5f, bottomStripY, shellRect.MidX + tw * 0.5f, bottomStripY + (isPreview ? 5f : 10f));
                canvas.DrawRoundRect(new SKRoundRect(tray, 2f), trayPaint);
                canvas.DrawRoundRect(new SKRoundRect(tray, 2f), goldRim);
                break;
            }
            case HardwareShellForm.ForteVfx1Visor:
            {
                // Cybernetic visor telemetry rails and optical nose-bridge notch
                using var railPaint = new SKPaint { Color = p.AccentColor.WithAlpha(170), StrokeWidth = isPreview ? 1.2f : 2.4f, IsAntialias = true };
                float yTop = shellRect.Top + (isPreview ? 6f : 12f);
                canvas.DrawLine(shellRect.Left + 24, yTop, shellRect.MidX - 18, yTop, railPaint);
                canvas.DrawLine(shellRect.MidX + 18, yTop, shellRect.Right - 24, yTop, railPaint);
                using var notchPaint = new SKPaint { Color = SKColor.Parse("#05070E"), IsAntialias = true };
                var notch = new SKPath();
                float nw = isPreview ? 10f : 22f;
                float nh = isPreview ? 5f : 11f;
                notch.MoveTo(shellRect.MidX - nw, shellRect.Bottom);
                notch.LineTo(shellRect.MidX, shellRect.Bottom - nh);
                notch.LineTo(shellRect.MidX + nw, shellRect.Bottom);
                notch.Close();
                canvas.DrawPath(notch, notchPaint);
                break;
            }
            case HardwareShellForm.SovietDesktop:
            {
                // Industrial GOST serial badge + chunky red power rocker + ribbed vents
                using var rockerPaint = new SKPaint { Color = SKColor.Parse("#DC2626"), IsAntialias = true };
                float rw = isPreview ? 6f : 14f;
                float rh = isPreview ? 4f : 8f;
                canvas.DrawRect(shellRect.Left + (isPreview ? 14f : 32f), bottomStripY, rw, rh, rockerPaint);
                using var platePaint = new SKPaint { Color = new SKColor(220, 224, 212, 160), Style = SKPaintStyle.Stroke, StrokeWidth = 1f };
                canvas.DrawRect(shellRect.Right - (isPreview ? 28f : 68f), bottomStripY, isPreview ? 16f : 40f, rh, platePaint);
                break;
            }
            case HardwareShellForm.ZemmixConsole:
            {
                // Famicom-inspired stepped two-tone stripe & cartridge crest
                using var stripePaint = new SKPaint { Color = p.BezelOuter, IsAntialias = true };
                canvas.DrawRect(shellRect.Left + 4, shellRect.Top + (isPreview ? 4f : 8f), shellRect.Width - 8, isPreview ? 2.5f : 5f, stripePaint);
                using var portPaint = new SKPaint { Color = p.SecondaryTrim, IsAntialias = true };
                canvas.DrawCircle(shellRect.Left + (isPreview ? 16f : 36f), bottomStripY + 3f, isPreview ? 2f : 4.5f, portPaint);
                canvas.DrawCircle(shellRect.Left + (isPreview ? 24f : 52f), bottomStripY + 3f, isPreview ? 2f : 4.5f, portPaint);
                break;
            }
            case HardwareShellForm.SpectraVideoHome:
            {
                // Matte black chassis + signature orange/amber F-key strip along lower edge
                using var fKeyPaint = new SKPaint { Color = p.AccentColor, IsAntialias = true };
                float kx = shellRect.MidX - (isPreview ? 24f : 58f);
                float kw = isPreview ? 6f : 15f;
                float kh = isPreview ? 3f : 6f;
                for (int i = 0; i < 6; i++)
                {
                    canvas.DrawRoundRect(new SKRoundRect(new SKRect(kx + i * (kw + (isPreview ? 2f : 5f)), bottomStripY + 1f, kx + i * (kw + (isPreview ? 2f : 5f)) + kw, bottomStripY + 1f + kh), 1.5f), fKeyPaint);
                }
                break;
            }
            case HardwareShellForm.WorkstationTower:
            {
                // Optical drive bezel strip + metallic front grille accent
                using var stripPaint = new SKPaint { Color = new SKColor(15, 23, 42, 140), IsAntialias = true };
                canvas.DrawRoundRect(new SKRoundRect(new SKRect(shellRect.MidX - (isPreview ? 24f : 64f), bottomStripY, shellRect.MidX + (isPreview ? 24f : 64f), bottomStripY + (isPreview ? 4f : 8f)), 2f), stripPaint);
                break;
            }
        }
    }

    private static void DrawBezelBadges(
        SKCanvas canvas, SKRect bezelRect, float bezelPadBottom, ConsoleSkinPalette p, bool isPreview)
    {
        if (p.Form is HardwareShellForm.WindowsCrt or HardwareShellForm.Aurora or HardwareShellForm.WorkstationTower)
        {
            float bx = bezelRect.Left + (isPreview ? 7f : 16f);
            float by = bezelRect.Bottom - (isPreview ? 7.5f : bezelPadBottom * 0.42f);
            float sq = isPreview ? 2.4f : 4.6f;
            SKColor[] panes = p.BrandTitle.Contains("OS/2", StringComparison.OrdinalIgnoreCase)
                ? [SKColor.Parse("#EF4444"), SKColor.Parse("#38BDF8"), SKColor.Parse("#22C55E"), SKColor.Parse("#FACC15")]
                : [SKColor.Parse("#F97316"), SKColor.Parse("#22C55E"), SKColor.Parse("#38BDF8"), SKColor.Parse("#EAB308")];
            for (int row = 0; row < 2; row++)
            for (int col = 0; col < 2; col++)
            {
                using var qp = new SKPaint { Color = panes[row * 2 + col], IsAntialias = true };
                canvas.DrawRect(bx + col * (sq + 1.5f), by - sq + row * (sq + 1.5f), sq, sq, qp);
            }
        }
        else if (p.Form is HardwareShellForm.MsxDesktop or HardwareShellForm.MsxTower)
        {
            // Classic MSX badge mark on lower-left bezel
            float bx = bezelRect.Left + (isPreview ? 8f : 18f);
            float by = bezelRect.Bottom - (isPreview ? 3.5f : bezelPadBottom * 0.25f);
            using var tf = SKTypeface.FromFamilyName("Consolas", SKFontStyleWeight.Bold, SKFontStyleWidth.Normal, SKFontStyleSlant.Italic);
            using var fnt = new SKFont(tf, isPreview ? 5.5f : 10.5f);
            using var mp = new SKPaint { Color = p.AccentColor, IsAntialias = true };
            canvas.DrawText("MSX", bx, by, SKTextAlign.Left, fnt, mp);
        }
        else if (p.Form is HardwareShellForm.ForteVfx1Visor)
        {
            float bx = bezelRect.Left + (isPreview ? 8f : 18f);
            float by = bezelRect.Bottom - (isPreview ? 3.5f : bezelPadBottom * 0.25f);
            using var tf = SKTypeface.FromFamilyName("Consolas", SKFontStyleWeight.Bold, SKFontStyleWidth.Normal, SKFontStyleSlant.Upright);
            using var fnt = new SKFont(tf, isPreview ? 5.5f : 10f);
            using var mp = new SKPaint { Color = p.AccentColor, IsAntialias = true };
            canvas.DrawText("VR-3D", bx, by, SKTextAlign.Left, fnt, mp);
        }
    }

    private static SKColor MixColor(SKColor a, SKColor b, float t) => new(
        (byte)(a.Red + (b.Red - a.Red) * t),
        (byte)(a.Green + (b.Green - a.Green) * t),
        (byte)(a.Blue + (b.Blue - a.Blue) * t),
        a.Alpha);
}
