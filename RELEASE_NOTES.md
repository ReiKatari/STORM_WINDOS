<!-- lang:ru -->
# STORM WINDOS 1.1.0

Крупное обновление унифицированного эмулятора **STORM WINDOS** для **Android** (`arm64-v8a`, `armeabi-v7a`, `x86_64`) и **Windows x64** на едином оптимизированном движке **STORM CORE** с прокачанным компилятором **STORM COMPILER**, поддержкой **21 системы**, **50 авторскими 3D-скинами**, **18 стилями кнопок**, **12 стилями рамок** и полным визуальным паритетом с **STORM DS**.

## Что нового в 1.1.0

- **Единое ядро STORM CORE и прокачанный STORM COMPILER**:
  - Все бэкенды (x86 / x87, Z80 / R800 и аппаратный уровень PC86) объединены под единым ядром **STORM CORE** с lock-free тройной буферизацией видео (`frame_seq`), SPSC пакетным аудио-буфером и синхронизацией через `condition_variable` + `timeBeginPeriod(1)`.
  - **STORM COMPILER** получил 2-канальный ассоциативный Fast-Dispatch JIT-кеш на `16384` записей с O(1) epoch-таблицей страниц (`4096`), 2-канальный суперблочный кеш MSX (`8192` записей) и **SSE2 / ARM NEON SIMD** преобразование пикселей.
- **Расширение до 21 классической системы**:
  - x86-ветка: **IBM PC**, **IBM PCjr**, **Tandy Memorex VIS** (Modular Windows), **Forte VFX1** (стерео SBS / Anaglyph и 3DOF), советские PC/XT-клоны (**Искра-1030**, **Поиск**, **Электроника МС 1502**), коллекции **eXoDOS / eXoWin3X / eXoWin9X**, а также **Windows NT**, **Windows 2000**, **Windows XP** и **IBM OS-2** (с 6 слотами дисков ОС и `Ctrl+Alt+Del`).
  - MSX-ветка: **Daewoo Zemmix**, **SpectraVideo SV-318** и **SpectraVideo SV-328** (в дополнение к MSX / MSX2 / MSX2+ / Turbo R). Исключены непрофильные системы (`ColecoVision`, `Sega SG-1000`, `Windows 7-11`).
- **UI-паритет с STORM DS, 50 3D-скинов и чистые настройки**:
  - Убрана дублирующая кнопка смены вида из верхней шапки Android (переключатель сетка/список оставлен только над списком игр), плотная сетка `104.dp`, бейджи платформ и регионов включены по умолчанию, компактные Bento-фильтры на Windows.
  - Дедуплицированы и сгруппированы настройки: убраны 25 однотипных выпадающих списков ядер и дублирующие тумблеры, 6 слотов образов ОС объединены в сворачиваемую секцию, добавлен **12-й язык - индонезийский (Bahasa Indonesia)**.

## Контрольные суммы и файлы релиза

| Файл | Назначение | Размер (байт) | SHA-256 |
| --- | --- | --- | --- |
| `STORM_WINDOS_1.1.0.apk` | Android (`arm64-v8a`, `armeabi-v7a`, `x86_64`) | `30887548` | `12ae2830df07fe2f3e8b5735ec0094cee49a846aef68328ef56ce85536f23d71` |
| `STORM_WINDOS_1.1.0_Setup.exe` | Установщик Windows x64 (`STORM INSTALLER`) | `131479760` | `d43cd70ae39dcbaa8d124d458f6aef8aa41c4086d4cb9aef8823b212c3564148` |
| `STORM_WINDOS_1.1.0_Windows.zip` | Портативная сборка Windows x64 | `79358837` | `7ec7f68f0dd832b519255c375ef72e2541535bffbcffe5260a8cf513e01ec6b5` |

<!-- lang:en -->
# STORM WINDOS 1.1.0

Major release unifying **STORM WINDOS** on **Android** (`arm64-v8a`, `armeabi-v7a`, `x86_64`) and **Windows x64** under the deeply optimized **STORM CORE** engine and upgraded **STORM COMPILER**, expanding to **21 classic systems**, **50 3D hardware skins**, **18 button styles**, **12 bezel styles**, and full **STORM DS** UI parity.

## Highlights in 1.1.0

- **Unified STORM CORE & Upgraded STORM COMPILER**:
  - Unifies x86 / x87, Z80 / R800, and hardware-level PC86 execution under a single **STORM CORE** engine with lock-free triple-buffered video (`frame_seq`), lock-free SPSC batch audio rings, and `condition_variable` + `timeBeginPeriod(1)` frame pacing.
  - **STORM COMPILER** introduces a 2-way `16384`-entry Fast-Dispatch JIT cache with O(1) page-epoch tracking, a 2-way `8192`-entry MSX superblock cache, and **SSE2 / ARM NEON SIMD** pixel blitters.
- **21 Supported Systems**:
  - x86 branch: **IBM PC**, **IBM PCjr**, **Tandy Memorex VIS**, **Forte VFX1** (SBS / Anaglyph VR + 3DOF), Soviet PC/XT clones (**Iskra-1030**, **Poisk**, **Elektronika MS 1502**), **eXoDOS / eXoWin3X / eXoWin9X**, plus **Windows NT**, **Windows 2000**, **Windows XP**, and **IBM OS-2** (6 OS disk slots & `Ctrl+Alt+Del`).
  - MSX branch: **Daewoo Zemmix**, **SpectraVideo SV-318**, and **SpectraVideo SV-328**.
- **STORM DS UI Parity & Deduplicated Settings**:
  - Removed the duplicate top-bar view toggle on Android (kept strictly above the game list), `104.dp` dense 3-column grid, default badges ON, compact Bento group filters on Windows, grouped OS disk images accordion, **12 languages** (newly added **Bahasa Indonesia**), and streamlined **STORM CORE** settings.

<!-- lang:de -->
# STORM WINDOS 1.1.0

Großes Update für **Android** und **Windows x64** mit dem vereinheitlichten Hochleistungs-Kern **STORM CORE**, dem verbesserten **STORM COMPILER** (2-Wege Fast-Dispatch JIT, SIMD-Blitter, Lock-Free Triple-Buffering), **21 klassischen Systemen** (**IBM PC/PCjr**, **Tandy Memorex VIS**, **Forte VFX1 VR**, **Iskra-1030 / Poisk / Elektronika MS 1502**, **eXoDOS / eXoWin3X / eXoWin9X**, **Windows NT / 2000 / XP**, **IBM OS-2**, **Daewoo Zemmix**, **SpectraVideo SV-318 / SV-328**), **50 3D-Gehäusen**, **18 Tastenstilen**, bereinigten **STORM DS** UI-Einstellungen ohne doppelte Ansichts-Schaltfläche und **12 Sprachen** (neu: Indonesisch).

<!-- lang:fr -->
# STORM WINDOS 1.1.0

Mise à jour majeure unifiant tous les cœurs sous **STORM CORE** avec **STORM COMPILER** amélioré (cache Fast-Dispatch 2 voies, blitters SIMD, triple buffering sans verrou) pour **21 systèmes** sur **Android** et **Windows x64** : **IBM PC / PCjr**, **Tandy Memorex VIS**, **Forte VFX1 VR**, **Iskra-1030 / Poisk / Elektronika MS 1502**, **eXoDOS / eXoWin3X / eXoWin9X**, **Windows NT / 2000 / XP**, **IBM OS-2**, **Daewoo Zemmix**, **SpectraVideo SV-318 / SV-328**, **50 skins 3D**, **18 styles de boutons**, interface alignée sur **STORM DS** avec paramètres regroupés et **12 langues** (indonésien ajouté).

<!-- lang:es -->
# STORM WINDOS 1.1.0

Gran actualización que unifica todos los motores bajo **STORM CORE** con el renovado **STORM COMPILER** (caché Fast-Dispatch de 2 vías, blit SIMD y vídeo triple-búfer sin bloqueos) para **21 sistemas** en **Android** y **Windows x64**: **IBM PC / PCjr**, **Tandy Memorex VIS**, **Forte VFX1 VR**, **Iskra-1030 / Poisk / Elektronika MS 1502**, **eXoDOS / eXoWin3X / eXoWin9X**, **Windows NT / 2000 / XP**, **IBM OS-2**, **Daewoo Zemmix**, **SpectraVideo SV-318 / SV-328**, **50 carcasas 3D**, **18 estilos de botones**, interfaz idéntica a **STORM DS**, ajustes depurados y **12 idiomas** (indonesio incluido).

<!-- lang:it -->
# STORM WINDOS 1.1.0

Aggiornamento principale che unifica tutto sotto **STORM CORE** con il potenziato **STORM COMPILER** (cache Fast-Dispatch a 2 vie, blitter SIMD, triple-buffering lock-free) su **Android** e **Windows x64** per **21 sistemi**: **IBM PC / PCjr**, **Tandy Memorex VIS**, **Forte VFX1 VR**, **Iskra-1030 / Poisk / Elektronika MS 1502**, **eXoDOS / eXoWin3X / eXoWin9X**, **Windows NT / 2000 / XP**, **IBM OS-2**, **Daewoo Zemmix**, **SpectraVideo SV-318 / SV-328**, **50 skin 3D**, **18 stili di pulsanti**, piena parità UI con **STORM DS**, impostazioni raggruppate e **12 lingue** (aggiunto l'indonesiano).

<!-- lang:pt -->
# STORM WINDOS 1.1.0

Grande atualização unificando os núcleos no **STORM CORE** com o novo **STORM COMPILER** (cache Fast-Dispatch 2 vias, blitters SIMD e vídeo lock-free) para **21 sistemas** no **Android** e **Windows x64**: **IBM PC / PCjr**, **Tandy Memorex VIS**, **Forte VFX1 VR**, **Iskra-1030 / Poisk / Elektronika MS 1502**, **eXoDOS / eXoWin3X / eXoWin9X**, **Windows NT / 2000 / XP**, **IBM OS-2**, **Daewoo Zemmix**, **SpectraVideo SV-318 / SV-328**, **50 skins 3D**, **18 estilos de botões**, paridade UI com **STORM DS**, configurações agrupadas e **12 idiomas** (incluindo indonésio).

<!-- lang:ja -->
# STORM WINDOS 1.1.0

**Android** および **Windows x64** 向けに、統合コア **STORM CORE** と強化された **STORM COMPILER**（2ウェイ Fast-Dispatch キャッシュ、SIMD ブリット、ロックフリー3重バッファ映像）へ刷新し、**21システム**（**IBM PC / PCjr**、**Tandy Memorex VIS**、**Forte VFX1 VR**、**Iskra-1030 / Poisk / Elektronika MS 1502**、**eXoDOS / eXoWin3X / eXoWin9X**、**Windows NT / 2000 / XP**、**IBM OS-2**、**Daewoo Zemmix**、**SpectraVideo SV-318 / SV-328**）、**50種の3Dスキン**、**18種のボタンスタイル**、**STORM DS** 準拠のUIと整理された設定画面、**12言語**（インドネシア語追加）に対応しました。

<!-- lang:zh -->
# STORM WINDOS 1.1.0

面向 **Android** 与 **Windows x64** 的重大更新：将底层引擎全面整合为 **STORM CORE** 并升级 **STORM COMPILER**（2路 Fast-Dispatch 缓存、SIMD 像素传输与无锁三缓冲视频），扩展支持 **21 个经典系统**（**IBM PC / PCjr**、**Tandy Memorex VIS**、**Forte VFX1 VR**、**Iskra-1030 / Poisk / Elektronika MS 1502**、**eXoDOS / eXoWin3X / eXoWin9X**、**Windows NT / 2000 / XP**、**IBM OS-2**、**Daewoo Zemmix**、**SpectraVideo SV-318 / SV-328**），提供 **50 款 3D 外观**、**18 种按键风格**、与 **STORM DS** 一致的界面体验（精简顶部重复视图按钮与设置分组）及 **12 种语言**（新增印度尼西亚语）。

<!-- lang:ko -->
# STORM WINDOS 1.1.0

**Android** 및 **Windows x64**용 대규모 업데이트로, 모든 엔진을 통합 **STORM CORE**와 업그레이드된 **STORM COMPILER**(2-way Fast-Dispatch 캐시, SIMD 블리터, 락프리 삼중 버퍼링)로 통합했습니다. **21개 시스템**(**IBM PC / PCjr**, **Tandy Memorex VIS**, **Forte VFX1 VR**, **Iskra-1030 / Poisk / Elektronika MS 1502**, **eXoDOS / eXoWin3X / eXoWin9X**, **Windows NT / 2000 / XP**, **IBM OS-2**, **Daewoo Zemmix**, **SpectraVideo SV-318 / SV-328**), **50종 3D 스킨**, **18종 버튼 스타일**, **STORM DS** UI 통일 및 정리된 설정, **12개 언어**(인도네시아어 추가)를 제공합니다.

<!-- lang:hi -->
# STORM WINDOS 1.1.0

**Android** और **Windows x64** के लिए बड़ा अपडेट: सभी इंजन को एकीकृत **STORM CORE** और उन्नत **STORM COMPILER** (2-वे Fast-Dispatch कैश, SIMD ब्लिटर, लॉक-फ्री वीडियो बफरिंग) में जोड़ा गया है। **21 सिस्टम** (**IBM PC / PCjr**, **Tandy Memorex VIS**, **Forte VFX1 VR**, **Iskra-1030 / Poisk / Elektronika MS 1502**, **eXoDOS / eXoWin3X / eXoWin9X**, **Windows NT / 2000 / XP**, **IBM OS-2**, **Daewoo Zemmix**, **SpectraVideo SV-318 / SV-328**), **50 3D स्किन**, **18 बटन स्टाइल**, **STORM DS** जैसा UI और **12 भाषाएं** (इंडोनेशियाई सहित) शामिल हैं।

<!-- lang:id -->
# STORM WINDOS 1.1.0

Pembaruan besar untuk **Android** dan **Windows x64** yang menyatukan seluruh mesin ke dalam **STORM CORE** dengan **STORM COMPILER** yang ditingkatkan (cache Fast-Dispatch 2-arah, blitter SIMD, triple-buffer video tanpa kunci). Mendukung **21 sistem klasik** (**IBM PC / PCjr**, **Tandy Memorex VIS**, **Forte VFX1 VR**, **Iskra-1030 / Poisk / Elektronika MS 1502**, **eXoDOS / eXoWin3X / eXoWin9X**, **Windows NT / 2000 / XP**, **IBM OS-2**, **Daewoo Zemmix**, **SpectraVideo SV-318 / SV-328**), **50 skin 3D**, **18 gaya tombol**, kesetaraan antarmuka **STORM DS** dengan pengaturan yang dirapikan, serta **12 bahasa** termasuk Bahasa Indonesia.
