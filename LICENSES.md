# Open-Source Cores, Libraries and Licenses - STORM WINDOS

**STORM WINDOS** is free, open-source cross-platform software (see [LICENSE](LICENSE)). All source code and integrated patches are publicly available at `https://github.com/ReiKatari/STORM_WINDOS`.

Below is the inventory of open-source cores, native engines, shader pipelines, driver loaders, and UI libraries bundled with STORM WINDOS:

## 1. Emulation Cores, BIOS and Native Engines

| Component | Purpose | License | Upstream Repository |
| :--- | :--- | :--- | :--- |
| **DOSBox-Pure** | MS-DOS, IBM PC/PCjr, Tandy VIS, Forte VFX1, Soviet PC/XT & Windows 3x/9x emulation core | GPL-2.0+ | `https://codeberg.org/schelling/dosbox-pure` |
| **blueMSX** | MSX, MSX2, MSX2+, MSX Turbo R, Daewoo Zemmix & SpectraVideo SV-318/328 core (`Z80` / `R800` / `V9958`) | GPL-2.0+ | `https://github.com/libretro/blueMSX-libretro` |
| **Bochs** | Full PC/AT hardware emulator layer (`PC86`, integrated inside **STORM CORE**) for Windows NT, Windows 2000, Windows XP & IBM OS-2 | LGPL-2.1 | `https://github.com/bochs-emu/Bochs` |
| **SeaBIOS / LGPL VGABIOS** | Clean open-source PC BIOS and Cirrus/VBE VGABIOS ROMs for **STORM CORE** hardware PC mode | LGPL-2.1 / LGPL-3.0 | `https://www.seabios.org/` |
| **C-BIOS** | Clean open-source MSX / MSX2 / MSX2+ / Turbo R BIOS ROMs | BSD-2-Clause | `https://cbios.sourceforge.net/` |
| **STORM COMPILER** | Upgraded 4-tier `x86` / `Z80` / `R800` dynamic recompiler with 2-way `16384`-entry Fast-Dispatch JIT, O(1) page-epoch table & SIMD blitters | GPL-3.0 / STORM TEAM | `https://github.com/ReiKatari/STORM_WINDOS` |

## 2. RetroAchievements, Graphics, Shaders and Audio

| Component | Purpose | License | Upstream Repository |
| :--- | :--- | :--- | :--- |
| **rcheevos** | RetroAchievements hashing, memory evaluation & leaderboard requests | MIT | `https://github.com/RetroAchievements/rcheevos` |
| **librashader** | RetroArch `.slangp` multi-pass GPU shader pipeline | MPL-2.0 | `https://github.com/SnowflakePowered/librashader` |
| **libadrenotools** | Custom Vulkan driver loader for Qualcomm Adreno & Arm Mali (`PanVK` / `malisx2`) | BSD-3-Clause / MIT | `https://github.com/bylaws/libadrenotools` |
| **Google Oboe** | Low-latency Android `AAudio` / `OpenSL ES` audio output | Apache-2.0 | `https://github.com/google/oboe` |
| **Vulkan-Headers** | Khronos Vulkan API headers | Apache-2.0 | `https://github.com/KhronosGroup/Vulkan-Headers` |

## 3. UI Frameworks & Supporting Libraries

| Component | Purpose | License | Upstream Repository |
| :--- | :--- | :--- | :--- |
| **AndroidX, Jetpack Compose & Material 3** | Android UI framework (Watermelon Design System) | Apache-2.0 | `https://github.com/androidx/androidx` |
| **OkHttp, Coil & Markwon** | HTTP client, image loading & release notes Markdown rendering | Apache-2.0 | `https://github.com/square/okhttp` |
| **Apache Commons Compress & XZ for Java** | Archive extraction & repackaging (`.zip`, `.7z`, `.tar`, `.tar.gz`, `.tar.bz2`, `.tar.xz`, `.gz`, `.bz2`, `.xz`, driver bundles) | Apache-2.0 / 0BSD | `https://github.com/apache/commons-compress` |
| **junrar** | Native `.rar` archive extraction (`STORM WINDOS` Android archive engine) | Apache-2.0 / UnRAR License | `https://github.com/junrar/junrar` |
| **Avalonia UI & SkiaSharp** | Cross-platform desktop UI & 2D/3D hardware skin rendering (`Windows x64`) | MIT | `https://github.com/AvaloniaUI/Avalonia` |
| **STORM AuroraFluid Kit** | Glassmorphism desktop UI components for STORM Windows apps | MPL-2.0 | `https://github.com/ReiKatari/STORM_WINDOS` |
