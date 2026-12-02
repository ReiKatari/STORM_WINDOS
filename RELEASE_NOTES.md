<!-- lang:ru -->
# STORM WINDOS 1.3.0

Функциональное обновление **STORM WINDOS** для **Android** (`arm64-v8a`, `armeabi-v7a`, `x86_64`) и **Windows x64** на базе единого ядра **STORM CORE** и **STORM COMPILER** (с сохранением всех улучшений ветки `ALL FORKS`: Vulkan по умолчанию с безопасным переключением на OpenGL, синхронизация STORM CORE и STORM COMPILER).

## Что нового в 1.3.0

- **Полные официальные названия всех 21 поддерживаемых платформ**:
  - В фильтрах и карточках **STORM GAMES WORLD**, библиотеки игр, настроек, 3D-скинов и меню паузы выводятся полные названия платформ без сокращений: `Microsoft MS-DOS`, `Microsoft MSX`, `Microsoft MSX2`, `Microsoft MSX2+`, `Microsoft MSX Turbo R`, `Microsoft Windows 3x`, `Microsoft Windows 9x`, `Microsoft Windows NT`, `Microsoft Windows 2000`, `Microsoft Windows XP`, `IBM PC`, `IBM PCjr`, `IBM OS-2`, `Tandy Memorex VIS`, `Forte VFX1`, `Искра-1030`, `Поиск`, `Электроника МС 1502`, `Daewoo Zemmix`, `SpectraVideo SV-318`, `SpectraVideo SV-328`.
- **Исправление загрузки обложек и бейджей (Android и Windows)**:
  - Включена фоновая загрузка обложек для библиотеки с приоритетной связкой источников: **STORM GAMES WORLD**, встроенные и онлайн-индексы **Libretro Thumbnails** (`DOS`, `Microsoft_-_MSX`, `Microsoft_-_MSX2`), а также обложки и значки достижений **RetroAchievements**.
  - Исправлено URL-кодирование путей обложек и настроена общая HTTP/Coil-подсистема для корректной загрузки обложек и бейджей.
- **Экран паузы в точном стиле STORM DS**:
  - Меню паузы переработано 1-в-1 по дизайну **STORM DS**: информационная карточка игры с меткой `PAUSED` и системной телеметрией (время, батарея, длительность сессии), компактная строка быстрого слота сохранений, плоская сетка 3xN без лишних разделителей, кнопка настроек плиток, переключатель расширенного меню и модальное окно подтверждения сброса/выхода.
- **Чистый оверлей и игровые профили управления (в стиле Magic DOSBox, ещё удобнее)**:
  - Верхняя панель управления переведена на аккуратные полупрозрачные иконки (без текстовых подписей) с безопасными отступами, убрана лишняя плашка `FPS | Vulkan` с экрана, исправлена обрезка правых кнопок, добавлена векторная иконка клавиатуры.
  - Внедрена система **профилей управления под разные игры** с автозагрузкой при запуске игры: готовые шаблоны (классические RPG, FPS/экшен, Point & Click квесты, аркады/MSX, чистый лист), визуальный редактор перетаскивания по экрану, выбор из 30 тематических иконок, глобальное и покнопочное включение/отключение подписей, настройка размера/формы/цвета/залипания, а также кнопка мгновенного переключения между стандартным оверлеем и профилем игры прямо на экране.
- **Переключатель 3D-корпуса консоли (выключен по умолчанию) и переработанные настройки экрана без наложений**:
  - В настройках Android и Windows добавлен главный переключатель **3D-корпус консоли** (`выключен по умолчанию`); корпус отображается только при явном включении пользователем.
  - Редактор и настройки экрана (`Настройки экрана`) перестроены с жёстким разделением панелей, модальным окном точной геометрии и 2-колоночными сетками пресетов и платформ: кнопки, ползунки, рамка экрана и кнопка возврата больше не перекрывают друг друга.

## Контрольные суммы и файлы релиза

| Файл | Назначение | Размер (байт) | SHA-256 |
| --- | --- | --- | --- |
| `STORM_WINDOS_1.3.0.apk` | Android (`arm64-v8a`, `armeabi-v7a`, `x86_64`) | `31651452` | `b8a2bb155669561c74a4eceec57dc399b3e9a9e05da80d254309faaaee2ff92e` |
| `STORM_WINDOS_1.3.0_Setup.exe` | Установщик Windows x64 (`STORM INSTALLER`) | `131536080` | `70a0452c2c1acc49010fa12cf08e1d7c02ed815d39f0b4daa42ccbaaad63436c` |
| `STORM_WINDOS_1.3.0_Windows.zip` | Портативная сборка Windows x64 | `79415180` | `61be82b3db05a344b9aa35a83cf6bfd3155d509f80b1aed72698f6672eaeabe2` |

<!-- lang:en -->
# STORM WINDOS 1.3.0

Feature and polish update for **STORM WINDOS** on **Android** (`arm64-v8a`, `armeabi-v7a`, `x86_64`) and **Windows x64** powered by **STORM CORE** and **STORM COMPILER** (preserving all `ALL FORKS` improvements including Vulkan default with OpenGL fallback and core synchronization).

## Highlights in 1.3.0

- **Full Official Names for All 21 Supported Platforms**:
  - **STORM GAMES WORLD** filters, Library chips, ROM cards/details, settings, skin studio, and Pause Menu now display full platform names without abbreviations: `Microsoft MS-DOS`, `Microsoft MSX`, `Microsoft MSX2`, `Microsoft MSX2+`, `Microsoft MSX Turbo R`, `Microsoft Windows 3x`, `Microsoft Windows 9x`, `Microsoft Windows NT`, `Microsoft Windows 2000`, `Microsoft Windows XP`, `IBM PC`, `IBM PCjr`, `IBM OS-2`, `Tandy Memorex VIS`, `Forte VFX1`, `Искра-1030`, `Поиск`, `Электроника МС 1502`, `Daewoo Zemmix`, `SpectraVideo SV-318`, `SpectraVideo SV-328`.
- **Fixed Box Art & Badge Loading (Android & Windows)**:
  - Added progressive background cover art fetching combining **STORM GAMES WORLD**, bundled + live **Libretro Thumbnails** (`DOS`, `Microsoft_-_MSX`, `Microsoft_-_MSX2`), and **RetroAchievements** artwork/badges.
  - Fixed URL path encoding for covers with spaces and configured an OkHttp-backed Coil `ImageLoader` for reliable cover & achievement badge rendering.
- **STORM DS-Identical In-Game Pause Menu**:
  - Rebuilt Pause Menu layout to match **STORM DS**: compact game banner with `PAUSED` badge and clock/battery/session strip, single-row Quick Save Slot bar, flat 3-column tile grid with zero clutter, Extended Menu switch, Customize dialog, and matching confirmation modals.
- **Clean Icon-Only Touch Overlay & Per-Game Control Profiles**:
  - Replaced verbose top text pills with compact translucent icons inside safe status-bar insets, hid the `FPS | Vulkan` HUD overlay by default, clamped all virtual controls cleanly inside screen bounds (zero edge clipping), added a sculpted vector keyboard icon, and introduced **Per-Game Custom Control Profiles** with automatic loading per game, visual drag-and-drop layout editor, 30-icon picker, global and per-button label toggles, templates, and a 1-tap toggle button on the overlay to switch between Standard and Game Profile overlays.
- **3D Console Chassis Toggle (Off by Default) & Zero-Overlap Screen Settings**:
  - Added a dedicated **3D Console Chassis** master toggle on both Android and Windows (**off by default** so hardware bezels appear only when explicitly enabled).
  - Rebuilt the Screen & Layout Editor with strict non-overlapping zones, dedicated Screen/Buttons edit modes, scrollable modal settings dialog, and 2-column preset grids so fields, sliders, controls, and buttons never overlap.

## Files & SHA-256 Checksums

| File | Platform | Size (bytes) | SHA-256 |
| --- | --- | --- | --- |
| `STORM_WINDOS_1.3.0.apk` | Android (`arm64-v8a`, `armeabi-v7a`, `x86_64`) | `31651452` | `b8a2bb155669561c74a4eceec57dc399b3e9a9e05da80d254309faaaee2ff92e` |
| `STORM_WINDOS_1.3.0_Setup.exe` | Windows x64 Installer (`STORM INSTALLER`) | `131536080` | `70a0452c2c1acc49010fa12cf08e1d7c02ed815d39f0b4daa42ccbaaad63436c` |
| `STORM_WINDOS_1.3.0_Windows.zip` | Windows x64 Portable Archive | `79415180` | `61be82b3db05a344b9aa35a83cf6bfd3155d509f80b1aed72698f6672eaeabe2` |

<!-- lang:de -->
# STORM WINDOS 1.3.0

Funktions- und UI-Update für **Android** und **Windows x64** auf Basis von **STORM CORE** und **STORM COMPILER**. Alle 21 unterstützten Plattformen werden jetzt in **STORM GAMES WORLD** und Bibliothek mit vollständigen Namen angezeigt, Cover- und RetroAchievements-Badges laden zuverlässig, das Pausenmenü entspricht **STORM DS**, das Overlay nutzt kompakte Icons ohne `FPS | Vulkan` oder abgeschnittene Tasten, benutzerdefinierte Spiel-Steuerungsprofile sind integriert, der **3D-Konsolengehäuse**-Schalter ist standardmäßig deaktiviert und die Bildschirmeinstellungen überlappen keine Elemente mehr.

<!-- lang:fr -->
# STORM WINDOS 1.3.0

Mise à jour fonctionnelle pour **Android** et **Windows x64** basée sur **STORM CORE** et **STORM COMPILER**. Affichage des noms complets des 21 plateformes partout (**STORM GAMES WORLD** et bibliothèque), chargement corrigé des jaquettes et badges RetroAchievements, menu Pause fidèle à **STORM DS**, overlay supérieur par icônes sans `FPS | Vulkan` ni boutons coupés, profils de contrôle par jeu avec chargement automatique et sélecteur d'icônes, option **Châssis 3D de console** désactivée par défaut et paramètres d'écran sans aucun chevauchement.

<!-- lang:es -->
# STORM WINDOS 1.3.0

Actualización funcional para **Android** y **Windows x64** con **STORM CORE** y **STORM COMPILER**. Nombres completos de las 21 plataformas en **STORM GAMES WORLD** y biblioteca, carga corregida de carátulas y medallas de RetroAchievements, menú de pausa idéntico a **STORM DS**, overlay superior limpio con solo iconos sin `FPS | Vulkan` ni botones recortados, perfiles de control por juego, interruptor de **chasis 3D** desactivado por defecto y configuración de pantalla sin solapamientos.

<!-- lang:it -->
# STORM WINDOS 1.3.0

Aggiornamento per **Android** e **Windows x64** con **STORM CORE** e **STORM COMPILER**. Nomi completi di tutte le 21 piattaforme in **STORM GAMES WORLD** e libreria, caricamento corretto di copertine e badge RetroAchievements, menu di pausa identico a **STORM DS**, overlay compatto a sole icone senza `FPS | Vulkan` o tasti tagliati, profili di controllo per gioco, interruttore **Chassis 3D console** disattivato di default e impostazioni schermo senza sovrapposizioni.

<!-- lang:pt -->
# STORM WINDOS 1.3.0

Atualização para **Android** e **Windows x64** com **STORM CORE** e **STORM COMPILER**. Nomes completos de todas as 21 plataformas no **STORM GAMES WORLD** e biblioteca, carregamento corrigido de capas e emblemas RetroAchievements, menu de pausa idêntico ao **STORM DS**, overlay superior limpo com ícones sem `FPS | Vulkan` ou botões cortados, perfis de controle por jogo, opção **Chassi 3D do console** desativada por padrão e configurações de tela sem sobreposições.

<!-- lang:ja -->
# STORM WINDOS 1.3.0

**STORM CORE** と **STORM COMPILER** を搭載した **Android** / **Windows x64** 向けアップデートです。全21プラットフォーム名のフル表記、カバー画像・RetroAchievements バッジ修正、**STORM DS** 準拠ポーズメニュー、文字なしアイコンバー・`FPS | Vulkan` 非表示・画面端クリッピング修正、ゲーム別カスタム操作プロファイルに加え、**3Dコンソール筐体**のオン/オフ設定（初期設定オフ）と重なりのない画面レイアウト設定を実装しました。

<!-- lang:zh -->
# STORM WINDOS 1.3.0

面向 **Android** 与 **Windows x64** 的 **STORM CORE** / **STORM COMPILER** 更新：全面显示 21 个平台完整官方名称，修复封面与 RetroAchievements 徽章加载，暂停菜单完全对齐 **STORM DS**，纯图标顶部栏并默认隐藏 `FPS | Vulkan`、修复按钮裁剪，新增按游戏自动加载的自定义操作配置；同时新增默认关闭的 **3D 主机外壳**开关，并彻底重构屏幕设置布局以消除任何元素重叠。

<!-- lang:ko -->
# STORM WINDOS 1.3.0

**STORM CORE** 및 **STORM COMPILER** 기반 **Android** / **Windows x64** 업데이트입니다. 21개 플랫폼 전체 공식 이름 표시, 커버 및 RetroAchievements 배지 로딩 수정, **STORM DS** 스타일 일시정지 메뉴, 상단 아이콘 전용 바 및 `FPS | Vulkan` 기본 숨김, 버튼 잘림 방지, 게임별 맞춤 컨트롤 프로필과 함께 **3D 콘솔 섀시** 토글(기본값 꺼짐) 및 요소 겹침 없는 화면 설정 UI를 적용했습니다.

<!-- lang:hi -->
# STORM WINDOS 1.3.0

**STORM CORE** और **STORM COMPILER** आधारित **Android** और **Windows x64** अपडेट: सभी 21 प्लेटफॉर्म के पूरे नाम, कवर व RetroAchievements बैज लोडिंग सुधार, **STORM DS** जैसा पॉज़ मेन्यू, साफ़ आइकन-ओनली ओवरले (`FPS | Vulkan` छिपा हुआ) और प्रति-गेम कस्टम कंट्रोल प्रोफ़ाइल, साथ ही डिफ़ॉल्ट रूप से बंद **3D कंसोल चेसिस** टॉगल और बिना ओवरलैप वाली स्क्रीन सेटिंग्स।

<!-- lang:id -->
# STORM WINDOS 1.3.0

Pembaruan untuk **Android** dan **Windows x64** berbasis **STORM CORE** dan **STORM COMPILER**: nama lengkap seluruh 21 platform di **STORM GAMES WORLD** dan pustaka, perbaikan sampul & lencana RetroAchievements, menu jeda identik **STORM DS**, bilah ikon bersih tanpa label `FPS | Vulkan` atau tombol terpotong, profil kontrol kustom per game, serta sakelar **Sasis Konsol 3D** (nonaktif secara default) dan pengaturan layar bebas tumpang tindih.
