<!-- lang:ru -->
# STORM WINDOS 1.0.0

Первый официальный выпуск унифицированного эмулятора **Microsoft MS-DOS**, **Microsoft MSX / MSX2 / MSX2+ / MSX Turbo R**, **Microsoft Windows 3x** и **Microsoft Windows 9x** для **Android** (`arm64-v8a`, `armeabi-v7a`, `x86_64`) и **Windows x64**.

## Основные возможности релиза 1.0.0

- **Объединённое нативное ядро (`storm_windos_core`)**: единая интеграция **DOSBox-Pure** (MS-DOS, Windows 3x/9x), **blueMSX** (MSX / MSX2 / MSX2+ / Turbo R), прошивок **C-BIOS**, **rcheevos**, **Oboe**, **libadrenotools** и **librashader** с автоматическим распознаванием платформы и монтированием `.zip`/`.dosz` архивов без распаковки.
- **Прокачанный STORM-Compiler (`Off / Balanced / Turbo / Max`)**: ускоренный 8192-слотовый `StormX86FastDispatch`, кеш неизменяемых страниц памяти `StormReadOnlyPageCache`, динамический JIT-кеш до `128 МБ`, суперблочный кеш MSX Z80/R800 `StormMsxBlockCache` и живая телеметрия в HUD.
- **Графика Vulkan + OpenGL ES 3 + драйверы ARM Mali (PanVK) и Qualcomm Adreno**: полная поддержка новых драйверов **ARM Mali PanVK (`bmdhacks/malisx2`)** и **Mesa Turnip / Adreno** через `libadrenotools` с передачей `hookLibDir` / `tmpLibDir`, флагом `PAN_I_WANT_A_BROKEN_VULKAN_DRIVER=1`, безопасным fallback, шейдерами `.slangp`, FSR и 3D-глубиной.
- **Оформление STORM и 31 пользовательский 3D-скин**: дизайн **Watermelon** (Android) и **AuroraFluid** (Windows x64) с независимыми профилями для всех 7 систем, виртуальной клавиатурой, сенсорной мышью и аппаратными клавишами.
- **Каталог игр и автообновление STORM GAMES WORLD**: встроенный каталог в точности по стандарту STORM DS с вкладками 7 систем, бейджами `MOD` / `RUS` / `STORM TEAM`, сохранением `.zip`/`.dosz` архивов, фирменным окном обновлений на 11 языках и подписанным установщиком **STORM INSTALLER**.

## Контрольные суммы и файлы релиза

| Файл | Назначение | Размер (байт) | SHA-256 |
| --- | --- | --- | --- |
| `STORM_WINDOS_1.0.0.apk` | Android (`arm64-v8a`, `armeabi-v7a`, `x86_64`) | `27595654` | `fef60f8110f6b6fcf591a7f9b8e2c418c8a4391fd85bb9343b5b3adec4a8b3d7` |
| `STORM_WINDOS_1.0.0_Setup.exe` | Установщик Windows x64 (`STORM INSTALLER`) | `130598608` | `921dc2ae82b5cf911c8229d0ee9125c32dcc66e224c8be22a8ec58411ca8e2c8` |
| `STORM_WINDOS_1.0.0_Windows.zip` | Портативная сборка Windows x64 | `78477982` | `d2bbc725688913f1c15f3c5b2d632290e2051f156443dc5fd007107aa3c2456a` |

<!-- lang:en -->
# STORM WINDOS 1.0.0

Initial release of **STORM WINDOS**, the unified cross-platform emulator for **Microsoft MS-DOS**, **Microsoft MSX / MSX2 / MSX2+ / MSX Turbo R**, **Microsoft Windows 3x**, and **Microsoft Windows 9x** on **Android** and **Windows x64**.

## Highlights in 1.0.0

- **Unified Native Core (`storm_windos_core`)**: combines **DOSBox-Pure**, **blueMSX**, **C-BIOS**, **rcheevos**, **Oboe**, **libadrenotools**, and **librashader** with automatic platform detection and direct `.zip`/`.dosz` mounting.
- **Upgraded STORM-Compiler (`Off / Balanced / Turbo / Max`)**: 8192-entry `StormX86FastDispatch`, read-only page cache, up to `128 MB` JIT code cache, 4096-entry MSX Z80/R800 superblock cache, and optional HUD telemetry.
- **Vulkan, ARM Mali PanVK & Qualcomm Adreno Support**: full **bmdhacks/malisx2** Mali PanVK and Adreno/Turnip custom driver loading via `libadrenotools`, shader caching, FSR, 3D depth, and `.slangp` shaders.
- **31 Custom 3D Skins, Virtual Keyboard & Mouse**: per-system overlays and controls across all 7 platforms, matching STORM DS **Watermelon** (Android) and **AuroraFluid** (Windows x64).
- **STORM GAMES WORLD Catalog & Dual-Mirror Updater**: 7 system tabs, `MOD` / `RUS` badges, regional covers, 11-language release notes modal, and signed **STORM INSTALLER** setup.

<!-- lang:de -->
# STORM WINDOS 1.0.0

Erstveröffentlichung des einheitlichen Emulators für **MS-DOS**, **MSX / MSX2 / MSX2+ / Turbo R**, **Windows 3x** und **Windows 9x** für **Android** und **Windows x64** mit **DOSBox-Pure + blueMSX + C-BIOS**, verbessertem **STORM-Compiler**, **Vulkan / ARM Mali PanVK / Adreno** Treiber-Hub, **31 eigenen 3D-Gehäusen**, **STORM GAMES WORLD** Katalog und signiertem Installer.

<!-- lang:fr -->
# STORM WINDOS 1.0.0

Première version de l'émulateur unifié pour **MS-DOS**, **MSX / MSX2 / MSX2+ / Turbo R**, **Windows 3x** et **Windows 9x** sur **Android** et **Windows x64** avec noyau unifié **DOSBox-Pure + blueMSX + C-BIOS**, **STORM-Compiler**, pilotes **Vulkan / ARM Mali PanVK / Adreno**, **31 skins 3D**, catalogue **STORM GAMES WORLD** et mise à jour double miroir.

<!-- lang:es -->
# STORM WINDOS 1.0.0

Primera versión oficial del emulador unificado para **MS-DOS**, **MSX / MSX2 / MSX2+ / Turbo R**, **Windows 3x** y **Windows 9x** en **Android** y **Windows x64**, con núcleo **DOSBox-Pure + blueMSX + C-BIOS**, **STORM-Compiler** mejorado, soporte **Vulkan / ARM Mali PanVK / Adreno**, **31 carcasas 3D** y catálogo **STORM GAMES WORLD**.

<!-- lang:it -->
# STORM WINDOS 1.0.0

Prima release dell'emulatore unificato per **MS-DOS**, **MSX / MSX2 / MSX2+ / Turbo R**, **Windows 3x** e **Windows 9x** per **Android** e **Windows x64**, con core **DOSBox-Pure + blueMSX + C-BIOS**, **STORM-Compiler**, driver **Vulkan / ARM Mali PanVK / Adreno**, **31 skin 3D** e catalogo **STORM GAMES WORLD**.

<!-- lang:pt -->
# STORM WINDOS 1.0.0

Lançamento inicial do emulador unificado para **MS-DOS**, **MSX / MSX2 / MSX2+ / Turbo R**, **Windows 3x** e **Windows 9x** no **Android** e **Windows x64**, com núcleo **DOSBox-Pure + blueMSX + C-BIOS**, **STORM-Compiler**, suporte **Vulkan / ARM Mali PanVK / Adreno**, **31 skins 3D** e catálogo **STORM GAMES WORLD**.

<!-- lang:ja -->
# STORM WINDOS 1.0.0

**Microsoft MS-DOS**、**MSX / MSX2 / MSX2+ / Turbo R**、**Windows 3x**、**Windows 9x** 向けの統合エミュレーター初回リリース。**DOSBox-Pure + blueMSX + C-BIOS** 統合コア、強化された **STORM-Compiler**、**Vulkan / ARM Mali PanVK / Adreno** カスタムドライバ対応、31種類の3Dスキン、**STORM GAMES WORLD** カタログを搭載しています。

<!-- lang:zh -->
# STORM WINDOS 1.0.0

面向 **Android** 与 **Windows x64** 的 **MS-DOS**、**MSX / MSX2 / MSX2+ / Turbo R**、**Windows 3x** 与 **Windows 9x** 统一模拟器首个正式版。集成 **DOSBox-Pure + blueMSX + C-BIOS** 核心、升级版 **STORM-Compiler**、**Vulkan / ARM Mali PanVK / Adreno** 驱动中心、31 款 3D 外观及 **STORM GAMES WORLD** 游戏目录。

<!-- lang:ko -->
# STORM WINDOS 1.0.0

**Android** 및 **Windows x64**용 **MS-DOS**, **MSX / MSX2 / MSX2+ / Turbo R**, **Windows 3x**, **Windows 9x** 통합 에뮬레이터 정식 첫 출시입니다. **DOSBox-Pure + blueMSX + C-BIOS** 통합 코어, 업그레이드된 **STORM-Compiler**, **Vulkan / ARM Mali PanVK / Adreno** 드라이버 허브, 31종 3D 스킨, **STORM GAMES WORLD** 카탈로그를 제공합니다.

<!-- lang:hi -->
# STORM WINDOS 1.0.0

**Android** और **Windows x64** के लिए **MS-DOS**, **MSX / MSX2 / MSX2+ / Turbo R**, **Windows 3x** और **Windows 9x** के एकीकृत एम्युलेटर का पहला संस्करण। इसमें **DOSBox-Pure + blueMSX + C-BIOS** कोर, अपग्रेडेड **STORM-Compiler**, **Vulkan / ARM Mali PanVK / Adreno** ड्राइवर सपोर्ट, 31 कस्टम 3D स्किन और **STORM GAMES WORLD** कैटलॉग शामिल हैं।
