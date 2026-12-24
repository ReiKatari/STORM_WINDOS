<p align="center"><img src="logo.png" width="220" alt="STORM WINDOS Logo" /></p>
<h1 align="center">STORM WINDOS</h1>
<img src="https://img.shields.io/badge/Платформы-Android%20%7C%20Windows%20x64-0ea5e9" alt="Платформы" />
<img src="https://img.shields.io/badge/Ядро-STORM%20CORE%20(DOSBox--Pure%20%7C%20blueMSX%20%7C%20Bochs)-7c3aed" alt="Ядро" />
<img src="https://img.shields.io/badge/Android-Kotlin%20%7C%20Jetpack%20Compose%20%7C%20NDK%2028-16a34a" alt="Android" />
<img src="https://img.shields.io/badge/Desktop-.NET%2010%20%7C%20Avalonia%20UI%20%7C%20SkiaSharp-2563eb" alt="Desktop" />
<img src="https://img.shields.io/badge/Графика-Vulkan%20%7C%20OpenGL%20ES%203.2%20%7C%20librashader-ea580c" alt="Графика" />
<img src="https://img.shields.io/badge/Лицензия-GPL--3.0--or--later-475569" alt="Лицензия" />

> Унифицированный бесплатный эмулятор классических x86 ПК, систем Microsoft MS-DOS, IBM PC / PCjr, советских PC/XT-клонов, MSX / MSX2 / MSX2+ / Turbo R, SpectraVideo, рабочих станций Windows 3x / 9x / NT / 2000 / XP и IBM OS-2 для Android и Windows x64. Построен на едином нативном движке STORM CORE с ускорителем STORM COMPILER, Vulkan / OpenGL ES 3.2 / librashader, 50 процедурными 3D-корпусами и каталогом STORM GAMES WORLD.

**Версия:** `1.10.13` | **GitHub:** [ReiKatari/STORM_WINDOS](https://github.com/ReiKatari/STORM_WINDOS) | **Релизы:** [STORM WINDOS 1.10.13](https://github.com/ReiKatari/STORM_WINDOS/releases/tag/1.10.13) | **STORM GAMES WORLD:** [Страница проекта](https://stormgamesworld.ru/programs?repo=STORM_WINDOS) | **Конфиденциальность:** [PRIVACY_POLICY.md](PRIVACY_POLICY.md) | **Лицензии:** [LICENSES.md](LICENSES.md)

---

## О проекте

**STORM WINDOS** объединяет 21 историческую архитектуру (x86 DOS-системы, советские PC/XT-клоны, рабочие станции Windows / OS-2 и семейство MSX / SpectraVideo) в одном открытом и полностью бесплатном эмуляторе (`GPL-3.0-or-later`, без рекламы, подписок и телеметрии) для **Android 8.0+ (API 26+)** и **Windows 10/11 (x64)**.

Интерфейс выполнен в единой визуальной системе экосистемы **STORM** (**Watermelon** на Android и **AuroraFluid** на Windows по стандарту **STORM DS**) и полностью локализован на 12 языков. Все пользовательские данные на Android хранятся в единой открытой папке `/storage/emulated/0/STORM WINDOS/` (правило E317) с автоматической безопасной миграцией и резервным режимом Scoped Storage.

---

## Технологический стек

- **Нативное ядро**: C/C++17, STORM CORE (`storm_windos_core`), DOSBox-Pure, blueMSX (`C-BIOS`), Bochs (PC/AT, i440FX, Cirrus SVGA, SeaBIOS / VGABIOS)
- **Оптимизация и SIMD**: STORM COMPILER (`Off / Balanced / Turbo / Max`), Fast-Dispatch JIT-кэш (`16384` записей), суперблочный кэш Z80/R800 (`8192` записей), диспетчеризация CPUID, AVX2, SSE2, ARM64 NEON
- **Android**: Kotlin, Jetpack Compose, Material 3, Android NDK 28, CMake, Ninja, Coil, Apache Commons Compress, XZ for Java, junrar
- **Windows x64**: C#, .NET 10, Avalonia UI, SkiaSharp, MSVC `/O2 /Oi /Ot /Gy /OPT:REF /OPT:ICF`, XInput
- **Графика и шейдеры**: Vulkan, OpenGL ES 3.2, SkiaSharp, librashader (`.slangp`), libadrenotools (Adreno Turnip / ARM Mali PanVK `malisx2`), Forte VFX1 VR (SBS / Anaglyph)
- **Звук и сохранения**: Google Oboe (lock-free SPSC-кольцо без мьютекса в callback), WinMM, двухступенчатая стереопанорама, XOR-перемотка (`diff_segment_64`)
- **Экосистема и сервисы**: RetroAchievements (`rcheevos`), Scoped Storage / SAF, eXoDOS / eXoWin3X / eXoWin9X, Libretro Thumbnails, GitHub / STORM GAMES WORLD Updater

---

## Поддерживаемые платформы и форматы

### Поддерживаемые системы (21 система)

| Семейство | Системы | Движок и BIOS | Поддерживаемые форматы |
| --- | --- | --- | --- |
| **x86 DOS и классические ПК (8)** | Microsoft MS-DOS, IBM PC, IBM PCjr, Tandy Memorex VIS, Forte VFX1, Искра-1030, Поиск, Электроника МС 1502 | `DOSBox-Pure` (встроенные BIOS) | `.zip`, `.dosz`, `.7z`, `.rar`, `.exo`, `.tar`, `.tgz`, `.tbz2`, `.txz`, `.gz`, `.bz2`, `.xz`, `.iso`, `.cue`, `.bin`, `.chd`, `.img`, `.ima`, `.flp`, `.vhd`, `.vhdx`, `.vmdk`, `.vdi`, `.hdd`, `.exe`, `.com`, `.bat`, `.conf` |
| **Рабочие станции Windows и OS-2 (6)** | Microsoft Windows 3x, Windows 9x, Windows NT, Windows 2000, Windows XP, IBM OS-2 | `DOSBox-Pure` / `Bochs` (SeaBIOS, LGPL VGABIOS) | `.img`, `.vhd`, `.vhdx`, `.vmdk`, `.vdi`, `.hdd`, `.iso`, `.cue`, `.bin`, `.chd`, `.zip`, `.7z`, `.exo` |
| **MSX и SpectraVideo (7)** | MSX, MSX2, MSX2+, MSX Turbo R, Daewoo Zemmix, SpectraVideo SV-318, SpectraVideo SV-328 | `blueMSX` (встроенные прошивки `C-BIOS`) | `.rom`, `.mx1`, `.mx2`, `.ri`, `.dsk`, `.cas`, `.tsx`, `.zip`, `.7z` |

### Пакеты релизов

| Артефакт | Платформа | Назначение |
| --- | --- | --- |
| `STORM_WINDOS_1.10.13.apk` | Android 8.0+ (`arm64-v8a`, `armeabi-v7a`, `x86_64`) | Подписанная универсальная сборка с ядром `storm_windos_core`, Google Oboe, librashader, хабом драйверов Vulkan / PanVK и каталогом STORM GAMES WORLD |
| `STORM_WINDOS_1.10.13_Windows.zip` | Windows 10/11 (x64) | Портативная сборка с `STORM WINDOS.exe` и нативным ядром `storm_windos_core.dll` |
| `STORM_WINDOS_1.10.13_Setup.exe` | Windows 10/11 (x64) | Подписанный установщик STORM INSTALLER (Standard / Portable, 11 языков) |

---

## Ключевые возможности

- **Единое ядро STORM CORE и STORM COMPILER**: бесшовная работа подсистем `DOSBox-Pure`, `blueMSX` и `Bochs` (PCI i440FX, Cirrus SVGA, ES1370 / SB16, OHCI / UHCI USB) с тройной lock-free буферизацией видео (`frame_seq`), 2-канальным Fast-Dispatch JIT-кэшем, суперблочным кэшем Z80/R800, диспетчеризацией `CPUID`, `AVX2` / `SSE2` / `ARM64 NEON` и неатомарными кэш-выровненными счётчиками попаданий.
- **Графика, CRT-фильтры и шейдеры**: аппаратный вывод Vulkan + OpenGL ES 3.2 + SkiaSharp, режимы `Nearest`, `Bilinear`, `LCD Grid`, `RGB Subpixel`, `xBRZ Lite`, `CRT Scanlines`, `Sharp Bilinear`, `AMD FSR`, фосфорное свечение ЭЛТ (`RGB`, `P31 Green`, `P39 Amber`, `Soviet White`), поддержка стереорежима Forte VFX1 VR (SBS / Anaglyph + 3DOF) и цепочки `.slangp` через `librashader` с асинхронным кэшированием.
- **Драйверы видео и низкая задержка звука**: загрузка пользовательских драйверов Qualcomm Adreno / Mesa Turnip и ARM Mali PanVK (`malisx2`) через `libadrenotools` (изоляция `.so` внутри `filesDir/vulkan_drivers`), а также wait-free SPSC аудио-кольцо Google Oboe без мьютекса и без аллокаций в `onAudioReady` и кэшированная двухступенчатая стереопанорама.
- **50 авторских 3D-корпусов, 18 стилей кнопок и 12 рамок**: CRT-мониторы IBM 5150 / PCjr, Tandy Memorex VIS, визор Forte VFX1, советские Искра-1030 / Поиск / Электроника МС 1502, консоли Daewoo Zemmix и SpectraVideo SV-318 / SV-328, рабочие станции Windows 3x/9x/NT/2000/XP и IBM OS-2.
- **Быстрые сохранения (Quick Save/Load) и перемотка (Rewind)**: мгновенные слоты сохранений (`.st0`..`.st9`), быстрое сохранение/загрузка (`F5` / `F8`), дифференциальная SIMD-проверка блоков перемотки (`diff_segment_64`) и горячая смена дисков, `Ctrl+Alt+Del`.
- **Единая папка данных `/storage/emulated/0/STORM WINDOS/` (E317)**: автоматическое создание всех 13 стандартных подпапок (`bios`, `saves`, `states`, `cheats`, `covers`, `screenshots`, `shaders`, `bezels`, `roms`, `logs`, `settings`, `drivers`, `cache`) и безопасная односторонняя миграция сохранений, состояний, BIOS, шейдеров, рамок, обложек и скриншотов при запуске и возврате в приложение.
- **RetroAchievements, каталог STORM GAMES WORLD и 12 языков**: поддержка достижений **rcheevos** (Softcore и Hardcore 2x), просмотр и обновление игр/переводов для всех 21 систем с бейджами регионов/`MOD`/`RUS`/`eXo`, двойное зеркало обновлений (`GitHub` + `STORM GAMES WORLD`) и 12 языков интерфейса без горизонтальной прокрутки в настройках.

---

## Инструкция по использованию и горячие клавиши

### Быстрый старт (Android и Windows)

1. Запустите **STORM WINDOS** и добавьте папку с играми или образами дисков в **«Настройки -> Библиотека -> Папки с ROM»**.
2. На Android можно поместить ROM, BIOS, шейдеры, рамки и пользовательские обложки напрямую в `/storage/emulated/0/STORM WINDOS/` или открыть архив `.zip`, `.dosz`, `.7z`, `.rar`, `.iso`, `.img`, `.vhd`, `.rom`, `.dsk`, `.cas` через системный выбор файлов.
3. При необходимости настройте индивидуальный 3D-корпус, стиль кнопок, рамку, фильтр фосфора ЭЛТ и шейдер RetroArch для каждой платформы.
4. Для eXoDOS / eXoWin3X / eXoWin9X поддерживается прямой запуск архивов без повреждающей распаковки.

### Горячие клавиши (Windows)

- **`Ctrl+K`** - Быстрый поиск и запуск игры
- **`Esc`** - Открыть / закрыть меню паузы
- **`F5` / `F8`** - Быстрое сохранение / Быстрая загрузка
- **`R`** - Перемотка времени назад (Rewind)
- **`F11`** - Полноэкранный режим
- **`F12`** - Сохранить скриншот в PNG

---

## Сборка из исходного кода

### Требования

- **Android**: JDK 21, Android SDK Platform 36 (`compileSdk = 36`, `minSdk = 26`), Android NDK `28.0.13004108`, CMake `3.22.1+`, Ninja.
- **Windows x64**: Visual Studio 2022 / Insiders (MSVC), Windows SDK 10.0, CMake, Ninja, `.NET 10 SDK`.

### Команды сборки

```bash
git clone https://github.com/ReiKatari/STORM_WINDOS.git
cd STORM_WINDOS

# 1. Нативное ядро (Windows x64, низконагруженная сборка)
cmake -S core -B core/build_win -G Ninja -DCMAKE_BUILD_TYPE=Release
cmake --build core/build_win --parallel 4
./core/build_win/core_smoke_test.exe

# 2. Клиент Windows x64 (.NET 10 + Avalonia UI)
dotnet publish windows/src/StormWindos.Desktop/StormWindos.Desktop.csproj -c Release -r win-x64 --self-contained true -m:2 /nr:false

# 3. Релизная сборка Android APK (низконагруженная сборка)
./gradlew :app:assembleRelease --max-workers=2 -Dorg.gradle.priority=low
```

Готовые артефакты релиза сохраняются в папку `releases/` (`STORM_WINDOS_1.10.13.apk`, `STORM_WINDOS_1.10.13_Windows.zip`, `STORM_WINDOS_1.10.13_Setup.exe`).

---

## Благодарности и открытые проекты (Credits)

Проект **STORM WINDOS** создан благодаря ценному вкладу тестировщиков и выдающейся работе авторов открытых проектов:

- **[master1274 (4PDA)](https://4pda.to/forum/index.php?showuser=5042804)** - особая благодарность за тестирование, подробные отчёты об ошибках и предложения по улучшению интерфейса и производительности.
- **[DOSBox-Pure](https://codeberg.org/schelling/dosbox-pure)** (**Bernhard Schelling** и участники проекта) - ядро эмуляции **MS-DOS**, **IBM PC/PCjr**, **Tandy Memorex VIS**, **Forte VFX1**, советских PC/XT-клонов и **Windows 3x/9x** (`GPL-2.0+`).
- **[blueMSX (`blueMSX-libretro`)](https://github.com/libretro/blueMSX-libretro)** (**Daniel Vik**, команда blueMSX и участники libretro) - ядро эмуляции **MSX / MSX2 / MSX2+ / Turbo R**, **Daewoo Zemmix** и **SpectraVideo SV-318/328** (`GPL-2.0+`), со встроенными открытыми прошивками **[C-BIOS](https://cbios.sourceforge.net/)** (`BSD-2-Clause`).
- **[Bochs](https://github.com/bochs-emu/Bochs)** (команда Bochs) - аппаратный слой эмуляции PC/AT для **Windows NT / 2000 / XP** и **IBM OS-2** (`LGPL-2.1`), вместе с **[SeaBIOS / LGPL VGABIOS](https://www.seabios.org/)**.
- **[RetroAchievements / rcheevos](https://github.com/RetroAchievements/rcheevos)** (**Jamiras** и сообщество RetroAchievements) - официальная C-библиотека хеширования ROM, живого исполнения достижений, таблиц лидеров и проверки режима **Hardcore** (`MIT`).
- **[librashader](https://github.com/SnowflakePowered/librashader)** (**Ronny Chan / SnowflakePowered**) - кросс-API движок шейдеров RetroArch `.slangp` для OpenGL ES 3 и Vulkan (`MPL-2.0`).
- **[libadrenotools](https://github.com/bylaws/libadrenotools)** (**Bylaws**) - загрузчик пользовательских драйверов Vulkan для Qualcomm Adreno и ARM Mali PanVK (`BSD-3-Clause` / `MIT`).
- **[Google Oboe](https://github.com/google/oboe)** - библиотека низколатентного вывода аудио AAudio / OpenSL ES для Android (`Apache-2.0`).
- **[WatermelonDS](https://github.com/SapphireRhodonite/WatermelonDS)** (**SapphireRhodonite**) - референс визуальной дизайн-системы, структуры настроек, меню паузы, процедурных 3D-скинов и двойного зеркала обновлений.
- **[Avalonia UI](https://avaloniaui.net/)**, **[SkiaSharp](https://github.com/mono/SkiaSharp)**, **Jetpack Compose**, **Coil**, **Apache Commons Compress**, **XZ for Java**, **junrar** и **[Libretro Thumbnails](https://github.com/libretro-thumbnails)** - UI-фреймворки, рендеринг, работа с архивами и база обложек игр.

---

## Лицензия, конфиденциальность и информация о бесплатности

- **Полная бесплатность:** **STORM WINDOS** полностью бесплатен и распространяется с открытым исходным кодом (`GPL-3.0-or-later`) - без рекламы, без встроенных покупок, без подписок и без телеметрии.
- **Лицензия проекта:** [LICENSE](LICENSE) (`GPL-3.0-or-later`).
- **Политика конфиденциальности:** [PRIVACY_POLICY.md](PRIVACY_POLICY.md) (ноль телеметрии; сохраняются только локальные файлы пользователя и токен RetroAchievements при явном входе).
- **Лицензии сторонних компонентов:** [LICENSES.md](LICENSES.md) (полный перечень ядер, библиотек, прошивок и исходных репозиториев).
- **Официальная страница:** [stormgamesworld.ru](https://stormgamesworld.ru/programs?repo=STORM_WINDOS).
