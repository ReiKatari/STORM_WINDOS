<p align="center">
  <img src="logo.png" width="220" alt="STORM WINDOS Logo" />
</p>

<h1 align="center">STORM WINDOS</h1>

<p align="center"><strong>Версия <code>1.5.0</code></strong> | <code>Android &amp; Windows x64</code> | <code>GPL-3.0-or-later</code></p>

<p align="center">Унифицированный кроссплатформенный эмулятор классических архитектур <b>x86 PC</b>, <b>MSX</b> и операционных систем семейства <b>Microsoft MS-DOS</b>, <b>IBM PC / PCjr</b>, <b>Tandy Memorex VIS</b>, <b>Forte VFX1</b>, советских ПК <b>Искра-1030 / Поиск / Электроника МС 1502</b>, <b>MSX / MSX2 / MSX2+ / Turbo R</b>, <b>Daewoo Zemmix</b>, <b>SpectraVideo SV-318 / SV-328</b>, <b>Microsoft Windows 3x / 9x / NT / 2000 / XP</b> и <b>IBM OS-2</b> для <b>Android</b> и <b>Windows x64</b> на едином нативном движке <b>STORM CORE</b> с прокачанным динамическим рекомпилятором <b>STORM COMPILER</b>, рендерером <b>Vulkan + OpenGL ES 3 + librashader</b>, поддержкой новых видеодрайверов <b>ARM Mali (PanVK / malisx2)</b> и <b>Qualcomm Adreno / Turnip</b>, 50 авторскими 3D-корпусами, 18 стилями кнопок, 12 стилями рамок, фирменным окном обновлений и встроенным каталогом игр <b>STORM GAMES WORLD</b>.</p>

<p align="center">
  <a href="https://github.com/ReiKatari/STORM_WINDOS">GitHub Repository</a> -
  <a href="https://github.com/ReiKatari/STORM_WINDOS/releases">Релизы GitHub</a> -
  <a href="https://stormgamesworld.ru/programs?repo=STORM_WINDOS">Страница на STORM GAMES WORLD</a> -
  <a href="PRIVACY_POLICY.md">Политика конфиденциальности (Privacy Policy)</a> -
  <a href="LICENSES.md">Лицензии и компоненты (Licenses)</a>
</p>

---

## 1. О проекте и 21 поддерживаемая система

**STORM WINDOS** объединяет классические x86-машины, советские PC/XT-клоны, рабочие станции и линейку MSX/SpectraVideo в одном современном эмуляторе с открытым исходным кодом (`GPLv3`, без рекламы, без подписок и без телеметрии) в фирменном визуальном стиле экосистемы **STORM** (**Watermelon** на Android и **AuroraFluid** на Windows x64, по единому стандарту **STORM DS**):

- **x86 DOS и классические ПК (8 систем)**: **Microsoft MS-DOS**, **IBM PC**, **IBM PCjr**, **Tandy Memorex VIS** (Modular Windows), **Forte VFX1** (стереорежим SBS / Anaglyph и трекинг головы для DOS VR-игр), а также советские PC/XT-клоны **Искра-1030**, **Поиск** и **Электроника МС 1502**; поддержка коллекций **eXoDOS / eXoWin3X / eXoWin9X**, полная поддержка архивов (`.zip`, `.dosz`, `.7z`, `.rar`, `.exo`, `.tar`, `.tgz` / `.tar.gz`, `.tbz2` / `.tar.bz2`, `.txz` / `.tar.xz`, `.gz`, `.bz2`, `.xz`) и образов `.iso`, `.cue`, `.bin`, `.chd`, `.img`, `.ima`, `.flp`, `.vhd`, `.vhdx`, `.vmdk`, `.vdi`, `.hdd`, `.exe`, `.com`, `.bat`, `.conf` без повреждающей распаковки и с полной поддержкой **Android Scoped Storage / SAF**.
- **Рабочие станции Microsoft Windows и IBM OS-2 (6 систем)**: **Microsoft Windows 3x**, **Microsoft Windows 9x**, **Microsoft Windows NT**, **Microsoft Windows 2000**, **Microsoft Windows XP** и **IBM OS-2** с подключением образов жёстких дисков `.img`, `.vhd`, `.vhdx`, `.vmdk`, `.vdi`, установочных `.iso`, горячей сменой дисков, `Ctrl+Alt+Del` и автоматическим или аппаратным режимом единого ядра **STORM CORE**.
- **Ветка MSX и предки MSX (7 систем)**: **Microsoft MSX**, **Microsoft MSX2**, **Microsoft MSX2+**, **Microsoft MSX Turbo R**, игровая консоль **Daewoo Zemmix**, а также **SpectraVideo SV-318** и **SpectraVideo SV-328** (внутри **STORM CORE** на базе `blueMSX` со встроенными прошивками **C-BIOS**, звуком PSG / OPLL / OPL4 / SCC, кассетами `.cas` / `.tsx`, дискетами `.dsk` и картриджами `.rom`, `.mx1`, `.mx2`, `.ri`, в том числе в архивах `.zip`, `.7z`, `.rar`, `.tar.*`, `.gz`, `.bz2`, `.xz`).

Полный перечень лицензий используемых компонентов доступен в [LICENSES.md](LICENSES.md), а условия конфиденциальности описаны в [PRIVACY_POLICY.md](PRIVACY_POLICY.md).

---

## 2. Ключевые возможности и архитектура

### 1. Единое ядро STORM CORE и прокачанный STORM COMPILER
- **Единое нативное ядро STORM CORE (`storm_windos_core`)**: бесшовно объединяет классическую x86-подсистему (`DOSBox-Pure`), MSX-подсистему (`blueMSX + C-BIOS`) и аппаратный уровень PC86 (`Bochs` с PCI i440FX, Cirrus SVGA, ES1370/SB16, OHCI/UHCI USB для Windows NT / 2000 / XP и IBM OS-2) с lock-free тройной буферизацией видео (`frame_seq`), пакетными SPSC аудио-кольцами и пробуждением кадров через `condition_variable` + `timeBeginPeriod(1)`.
- **Прокачанный STORM COMPILER (`Off / Balanced / Turbo / Max`)**:
  - **2-канальный ассоциативный Fast-Dispatch JIT-кеш (`16384` записей)** с **O(1) таблицей эпох страниц (`4096`)** и 16-слотовым кольцом чистых страниц для быстрого перехода между блоками `x86`;
  - **2-канальный суперблочный кеш MSX Z80/R800 (`8192` записей)** и живая телеметрия скомпилированных блоков и эффективной частоты в HUD;
  - **SSE2 / ARM NEON SIMD-преобразование пикселей** (`XRGB8888 -> RGBA8888`, `BGRA` swizzle, LUT `Rgb565`).

### 2. Графика, Vulkan, драйверы ARM Mali (PanVK) и Qualcomm Adreno
- **Аппаратный рендеринг Vulkan + OpenGL ES + SkiaSharp**: автоматическое восстановление контекста, фильтрация изображения (`Nearest`, `Bilinear`, `LCD Grid`, `RGB Subpixel`, `xBRZ Lite`, `CRT Scanlines`, `Sharp Bilinear`, `AMD FSR`), режимы фосфорного свечения ЭЛТ (`RGB`, `P31 Green`, `P39 Amber`, `Soviet White`), **Forte VFX1 VR** (стерео SBS / Anaglyph + 3DOF-датчики), 3D-глубина и многопроходные шейдеры RetroArch (`.slangp` через **librashader**).
- **Центр пользовательских видеодрайверов (`libadrenotools` + ARM Mali PanVK)**: прямая установка драйверов для **Qualcomm Adreno / Mesa Turnip** и **ARM Mali (`malisx2` / PanVK)** с изолированными директориями хуков, безопасным fallback и раздельным кешем шейдеров.

### 3. Оформление по стандарту STORM DS, 50 3D-скинов и 18 стилей оверлеев
- **50 авторских 3D-корпусов и 18 стилей кнопок (12 стилей рамок)**: CRT-мониторы IBM 5150 / PCjr, Tandy Memorex VIS, визор Forte VFX1 CyberPuck, советские Искра-1030 / Поиск / Электроника МС 1502, консоли Daewoo Zemmix и SpectraVideo SV-318/328, рабочие станции Windows 3x/9x/NT/2000/XP и IBM OS-2 с независимыми профилями для каждой из 21 системы.
- **Адаптивные оверлеи, быстрые клавиши и полная локализация интерфейса**: экранная QWERTY-клавиатура и кириллическая/специальная панель, мультимедийный/VR-режим, поиск по настройкам, страницы RetroAchievements и сохранений, а также общие диалоги ошибок, статистики и обновлений без непереведённых строк.

### 4. Каталог игр STORM GAMES WORLD, окно обновлений и 12 языков
- **Встроенный каталог STORM GAMES WORLD в точности по стандарту STORM DS**: вкладки всех 21 платформ, разделы **Переводы** и **Обновления**, цветовые бейджи платформ/регионов/`MOD`/`RUS`/`eXo`, региональные обложки, пагинация и умное сохранение архивов без повреждающей распаковки.
- **Фирменное окно обновлений STORM**: трёхзеркальный клиент обновлений **STORM GAMES WORLD / Зеркало STORM / GitHub** с многоязычными заметками релиза, прогрессом загрузки и безопасной установкой.
- **Полная локализация на 12 языков**: русский, английский, немецкий, французский, испанский, итальянский, португальский, японский, китайский (упрощённый), корейский, хинди и индонезийский (Bahasa Indonesia) на Android, Windows и в фирменном установщике **STORM INSTALLER**.

---

## Что нового в версии 1.5.0

- **Новая фирменная иконка без границ**: пересозданная насыщенная неоновая иконка в едином стиле семейства STORM для Android Adaptive Icon, Splash и Windows x64.
- **Управление и унификация STORM DS**: отключение и автоскрытие сенсорного управления при подключении геймпада, режимы ускорения Удержание (`Hold`) и Переключение (`Toggle`), горячая кнопка вызова меню, единые окна настроек, сортировок, тем, акцентов и 12 языков.
- **Графика и производительность**: **STORM CORE** + **STORM COMPILER**, полный набор шейдеров, FSR1/FSR3, 3D-глубина, менеджер драйверов ARM Mali PanVK (`malisx2`) и Qualcomm Adreno / Turnip.
