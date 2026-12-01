# Open-Source Cores, Libraries and Licenses - STORM WINDOS

**STORM WINDOS** is free, open-source cross-platform software (see [LICENSE](LICENSE)). All source code and integrated patches are publicly available at `https://github.com/ReiKatari/STORM_WINDOS`.

Below is the inventory of open-source cores, native engines, shader pipelines, driver loaders, and UI libraries bundled with STORM WINDOS:

## 1. Emulation Cores, BIOS and Native Engines

| Component | Purpose | License | Upstream Repository |
| :--- | :--- | :--- | :--- |
| **DOSBox-Pure** | MS-DOS, Windows 3x & Windows 9x emulation core (`x86` / `3dfx Voodoo` / `SB16` / `ZIP` mount) | GPL-2.0+ | `https://codeberg.org/schelling/dosbox-pure` |
| **blueMSX** | MSX, MSX2, MSX2+ & MSX Turbo R emulation core (`Z80` / `R800` / `V9958` / `OPLL` / `SCC`) | GPL-2.0+ | `https://github.com/libretro/blueMSX-libretro` |
| **C-BIOS (`0.32`)** | Clean open-source MSX / MSX2 / MSX2+ / Turbo R BIOS ROMs | BSD-2-Clause | `https://cbios.sourceforge.net/` |
| **STORM-Compiler** | Upgraded 4-tier `x86` / `Z80` / `R800` dynamic recompiler optimization engine | GPL-3.0 / STORM TEAM | `https://github.com/ReiKatari/STORM_WINDOS` |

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
| **Apache Commons Compress & XZ for Java** | Archive extraction (`.zip`, `.7z`, `.tar.xz`, driver bundles) | Apache-2.0 / 0BSD | `https://github.com/apache/commons-compress` |
| **Avalonia UI & SkiaSharp** | Cross-platform desktop UI & 2D/3D hardware skin rendering (`Windows x64`) | MIT | `https://github.com/AvaloniaUI/Avalonia` |
| **STORM AuroraFluid Kit** | Glassmorphism desktop UI components for STORM Windows apps | MPL-2.0 | `https://github.com/ReiKatari/STORM_WINDOS` |
