# STORM WINDOS 1.9.0

## Русский (RU)
- **Единые оверлеи, 3D-анимации и 8-осевой аркадный рычаг:** обновлена анимация утапливания крестовины во всех эмуляторах, добавлен анимированный 8-осевой рычаг для аркадных платформ, горячие клавиши скрываются по умолчанию в аккуратную 2-рядную панель с быстрой заменой и переменой местами стика и крестовины.
- **Стабильный Vulkan 1.0 и поворот экрана:** устранен ложный откат Vulkan на OpenGL при повороте в ландшафтный режим и добавлены безопасные фоллбэки Vulkan 1.0 для старых устройств.
- **Ядро, производительность и исправления:** устранено падение FPS в Windows 3x и MSX Turbo R (отключена тяжелая фоновая сериализация перемотки), исправлены оверлей и горячие клавиши, стик SpectraVideo SV-318/328, автозапуск VHD Windows 9x и обход run.bat для IBM PCjr.

## English (EN)
- **Unified Overlays, 3D Press Animations & 8-Way Arcade Lever:** upgraded inward-depress D-Pad animations across all emulators, added an animated 8-way arcade lever for arcade systems, and unified hotkeys into a hidden-by-default 2-row drawer with 1-tap D-Pad/Stick toggle and position swap.
- **Stable Vulkan 1.0 & Landscape Rotation:** eliminated false Vulkan-to-OpenGL fallbacks during landscape rotation and added safe Vulkan 1.0 fallbacks for older devices.
- **Core, Performance & Fixes:** eliminated Windows 3x and MSX Turbo R frame drops (removed heavy background rewind serialization), fixed overlay/hotkeys, SpectraVideo SV-318/328 analog stick, Windows 9x VHD auto-boot, and IBM PCjr run.bat bypass.

## Español (ES)
- **STORM WINDOS 1.9.0:** Animaciones unificadas de cruceta hundida, palanca arcade de 8 direcciones, panel desplegable de 2 filas para teclas rapidas con intercambio de cruceta y stick, correccion de Vulkan 1.0 en horizontal y mejoras de rendimiento y estabilidad.

## Français (FR)
- **STORM WINDOS 1.9.0:** Animations unifiees de croix directionnelle, levier arcade 8 directions, tiroir de raccourcis sur 2 lignes masque par defaut avec permutation croix/stick, correctif Vulkan 1.0 en mode paysage et optimisations de performances.

## Deutsch (DE)
- **STORM WINDOS 1.9.0:** Einheitliche 3D-Steuerkreuz-Animationen, animierter 8-Wege-Arcade-Hebel, standardmaessig ausgeblendete 2-zeilige Hotkey-Leiste mit D-Pad/Stick-Tausch, Vulkan-1.0-Querformat-Fix sowie Leistungs- und Stabilitaetsverbesserungen.

## Italiano (IT)
- **STORM WINDOS 1.9.0:** Animazioni unificate del D-Pad, leva arcade a 8 direzioni, pannello tasti rapidi su 2 righe nascosto di default con scambio D-Pad/Stick, correzione Vulkan 1.0 in orizzontale e miglioramenti di prestazioni e stabilita.

## Português (PT-BR)
- **STORM WINDOS 1.9.0:** Animacoes unificadas do D-Pad, alavanca arcade de 8 direcoes, painel recolhivel de atalhos em 2 linhas com troca de posicao D-Pad/Stick, correcao do Vulkan 1.0 no modo paisagem e melhorias de desempenho e estabilidade.

## Bahasa Indonesia (ID)
- **STORM WINDOS 1.9.0:** Animasi D-Pad terpadu, tuas arkade 8 arah, panel tombol pintas 2 baris tersembunyi secara default dengan penukaran posisi D-Pad/Stick, perbaikan Vulkan 1.0 mode lanskap, serta peningkatan performa dan stabilitas.

## 日本語 (JA)
- **STORM WINDOS 1.9.0:** 全エミュレータ共通の十字キー押し込みアニメーション、8方向アーケードレバー、標準非表示の2段ホットキーパネル(十字キー/スティック切替・位置入替対応)、横画面Vulkan 1.0修正、パフォーマンスと安定性の向上を実施しました。

## 한국어 (KO)
- **STORM WINDOS 1.9.0:** 통합 십자키 눌림 애니메이션, 8방향 아케이드 레버, 기본 숨김 2줄 단축키 패널(십자키/스틱 전환 및 위치 교환 지원), 가로 화면 Vulkan 1.0 수정 및 성능/안정성 개선을 적용했습니다.

## 简体中文 (ZH-Hans)
- **STORM WINDOS 1.9.0:** 统一十字键下沉按压动画与8方向街机摇杆，新增默认隐藏的双行快捷键抽屉(支持十字键与摇杆切换及位置互换)，修复横屏 Vulkan 1.0 回退问题并全面优化核心性能与稳定性。

## हिन्दी (HI)
- **STORM WINDOS 1.9.0:** एकीकृत D-Pad एनिमेशन, 8-दिशा आर्केड लीवर, डिफॉल्ट रूप से छिपा हुआ 2-पंक्ति हॉटकी पैनल (D-Pad/स्टिक स्विच और स्थान अदला-बदली सहित), लैंडस्केप Vulkan 1.0 सुधार तथा प्रदर्शन और स्थिरता अनुकूलन शामिल हैं।

---

# STORM WINDOS 1.8.0

## Русский (RU)
- **Vulkan 1.0 и поддержка драйвера MaliSX2 0.7.0:** снижено минимальное требование Vulkan с 1.1 до 1.0 для старых устройств и внедрена полная поддержка драйвера `bmdhacks/malisx2` 0.7.0 (включая GPU Mali 5-го поколения и Android 9+).
- **Гибкая настройка управления и оверлеев:** расширены настройки оверлея (иконки, цветовые акценты, стили стиков и кнопок) и исправлено срабатывание анимации левого стика при нажатии на крестовину.
- **Оптимизация и исправления платформы:** кнопка `SEL` открывает сенсорную экранную клавиатуру с анимацией нажатий, переработан оверлей Windows 3x/9x без наложений, оптимизирована производительность DOSBox Pure и MSX Turbo R, исправлено управление SpectraVideo SV-318/328.

## English (EN)
- **Vulkan 1.0 & MaliSX2 0.7.0 Driver Support:** lowered minimum Vulkan requirement from 1.1 to 1.0 for older devices and integrated full `bmdhacks/malisx2` 0.7.0 driver support (including 5th-gen Mali GPUs and Android 9+).
- **Flexible Controls & Overlay Customization:** expanded touch overlay customization (icons, accent colors, stick and button styles) and fixed D-Pad presses triggering left stick animation.
- **Platform Optimizations & Fixes:** remapped `SEL` to open the responsive touch keyboard with key-press feedback, redesigned Windows 3x/9x overlays without overlap, boosted DOSBox Pure and MSX Turbo R performance, and fixed SpectraVideo SV-318/328 controls.

## Español (ES)
- **STORM WINDOS 1.8.0:** Soporte completo de Vulkan 1.0 y controlador `bmdhacks/malisx2` 0.7.0, personalizacion flexible de controles y superposiciones, ademas de mejoras de rendimiento y estabilidad de plataforma.

## Français (FR)
- **STORM WINDOS 1.8.0:** Prise en charge de Vulkan 1.0 et du pilote `bmdhacks/malisx2` 0.7.0, personnalisation avancee des commandes tactiles, ainsi que des optimisations de performances et correctifs de plateforme.

## Deutsch (DE)
- **STORM WINDOS 1.8.0:** Volle Vulkan-1.0-Unterstuetzung und `bmdhacks/malisx2` 0.7.0 Treiberintegration, flexible Overlay- und Steuerungsanpassung sowie Plattform-Optimierungen und Fehlerbehebungen.

## Italiano (IT)
- **STORM WINDOS 1.8.0:** Supporto completo Vulkan 1.0 e driver `bmdhacks/malisx2` 0.7.0, personalizzazione avanzata dei controlli e degli overlay, insieme a miglioramenti di prestazioni e stabilita.

## Português (PT-BR)
- **STORM WINDOS 1.8.0:** Suporte a Vulkan 1.0 e driver `bmdhacks/malisx2` 0.7.0, personalizacao flexivel de controles e overlays, alem de otimizacoes de desempenho e correcoes de plataforma.

## Bahasa Indonesia (ID)
- **STORM WINDOS 1.8.0:** Dukungan penuh Vulkan 1.0 dan driver `bmdhacks/malisx2` 0.7.0, kustomisasi kontrol dan overlay yang fleksibel, serta optimasi performa dan perbaikan platform.

## 日本語 (JA)
- **STORM WINDOS 1.8.0:** Vulkan 1.0対応および `bmdhacks/malisx2` 0.7.0 ドライバー統合、柔軟なオーバーレイ・操作カスタマイズ、プラットフォーム最適化と不具合修正を実施しました。

## 한국어 (KO)
- **STORM WINDOS 1.8.0:** Vulkan 1.0 지원 및 `bmdhacks/malisx2` 0.7.0 드라이버 통합, 유연한 오버레이 및 컨트롤 사용자 지정, 플랫폼 성능 최적화와 오류 수정을 적용했습니다.

## 简体中文 (ZH-Hans)
- **STORM WINDOS 1.8.0:** 完整支持 Vulkan 1.0 与 `bmdhacks/malisx2` 0.7.0 驱动，新增灵活的触控覆盖层与按键定制，并进行平台性能优化与问题修复。

## हिन्दी (HI)
- **STORM WINDOS 1.8.0:** Vulkan 1.0 और `bmdhacks/malisx2` 0.7.0 ड्राइवर समर्थन, लचीला कंट्रोल व ओवरले कस्टमाइजेशन, तथा प्लेटफॉर्म प्रदर्शन अनुकूलन और बग सुधार शामिल किए गए हैं।

---

# STORM WINDOS 1.7.1

## Русский (RU)
- **STORM GAMES WORLD (фильтр по умолчанию):** каталог теперь открывается на вкладке **Все** первым пунктом на Android и Windows.
- **Обложки и резервная загрузка SGW:** исправлена санитизация имен файлов (`&` -> `_` и спецсимволов) до URL-кодирования при поиске Libretro-обложек для MS-DOS, MSX, MSX2, Windows 3x/9x и SpectraVideo, а также добавлен финальный резервный поиск по `coverUrl` каталога SGW.
- **Единый интерфейс и бейджи:** компактный бейдж `RA` унифицирован на карточках, в списке, инспекторе и каталоге SGW; заголовки шейдерной галереи унифицированы на **Галерея шейдеров** / **RetroArch Shaders** без технических суффиксов.

## English (EN)
- **STORM GAMES WORLD Default Tab:** the catalog now defaults to **All** as the first filter chip across Android and Windows.
- **Cover Art & SGW Fallback:** sanitized `&` -> `_` and special filename characters before URL encoding for Libretro lookups (`dos`, `msx`, `msx2`, `win3x`, `win9x`, `svi`) and ensured final SGW `coverUrl` fallback on both Android and Windows.
- **UI Unification:** standardized RetroAchievements badges to compact `RA` across cards, rows, hero banner, inspector, and SGW catalog, and unified shader gallery labels to **RetroArch Shaders** (RU: **Галерея шейдеров**).

## Español (ES)
- **STORM WINDOS 1.7.1:** Filtro predeterminado **All** en STORM GAMES WORLD, sanitizacion `&` -> `_` y respaldo final `coverUrl` para portadas, insignia compacta `RA` y etiqueta unificada **Shaders RetroArch**.

## Français (FR)
- **STORM WINDOS 1.7.1:** Onglet par defaut **All** dans STORM GAMES WORLD, nettoyage `&` -> `_` avant encodage URL et repli final `coverUrl` pour les jaquettes, badge compact `RA` et libelle unifie **Shaders RetroArch**.

## Deutsch (DE)
- **STORM WINDOS 1.7.1:** Standardfilter **All** in STORM GAMES WORLD, Bereinigung `&` -> `_` vor URL-Kodierung und finaler `coverUrl`-Fallback fuer Cover, kompaktes `RA`-Badge und vereinheitlichte Bezeichnung **RetroArch-Shader**.

## Italiano (IT)
- **STORM WINDOS 1.7.1:** Scheda predefinita **All** in STORM GAMES WORLD, sanitizzazione `&` -> `_` prima della codifica URL e fallback finale `coverUrl` per le copertine, badge compatto `RA` ed etichetta unificata **Shader RetroArch**.

## Português (PT-BR)
- **STORM WINDOS 1.7.1:** Aba padrao **All** no STORM GAMES WORLD, sanitizacao `&` -> `_` antes da codificacao de URL e fallback final `coverUrl` para capas, selo compacto `RA` e rotulo unificado **Shaders RetroArch**.

## Bahasa Indonesia (ID)
- **STORM WINDOS 1.7.1:** Tab default **All** di STORM GAMES WORLD, sanitasi `&` -> `_` sebelum pengkodean URL dan fallback akhir `coverUrl` untuk sampul, lencana ringkas `RA`, serta label **Shader RetroArch** yang diseragamkan.

## 日本語 (JA)
- **STORM WINDOS 1.7.1:** STORM GAMES WORLDの初期タブを **All** に統一し、カバー取得時の `&` -> `_` 事前サニタイズと最終 `coverUrl` フォールバック、`RA` バッジ統一、**RetroArch シェーダー** 表記の統一を実施しました。

## 한국어 (KO)
- **STORM WINDOS 1.7.1:** STORM GAMES WORLD 기본 필터를 **All**로 통일하고, 커버 조회 시 URL 인코딩 전 `&` -> `_` 치환 및 최종 `coverUrl` 폴백, 간결한 `RA` 배지, **RetroArch 셰이더** 라벨 통일을 적용했습니다.

## 简体中文 (ZH-Hans)
- **STORM WINDOS 1.7.1:** STORM GAMES WORLD 默认标签统一为 **All**，修复封面查找时 URL 编码前 `&` -> `_` 转义并补充最终 `coverUrl` 回退，统一紧凑 `RA` 徽章与 **RetroArch 着色器** 标签。

## हिन्दी (HI)
- **STORM WINDOS 1.7.1:** STORM GAMES WORLD डिफ़ॉल्ट फ़िल्टर **All** पर सेट, कवर खोज में URL एन्कोडिंग से पहले `&` -> `_` सैनिटाइज़ेशन और अंतिम `coverUrl` फ़ॉलबैक, कॉम्पैक्ट `RA` बैज तथा एकीकृत **RetroArch शेडर्स** लेबल।

---

# STORM WINDOS 1.7.0

## Русский (RU)
- **Кристально четкое изображение без размытия и сдвига цвета:** по умолчанию включен режим пиксельной резкости, сохранение оригинальной цветопередачи во всех шейдерах/бэкендах и 100% заполнение экрана по высоте в горизонтальной ориентации с сохранением исходных пропорций.
- **Студийные рамки и защита от конфликтов:** добавлены высокодетализированные безелы (альбомный и портретный режимы в стиле Mega Bezel / Duimon) и автоматическая взаимная блокировка конфликтующих опций (3D-скины и рамки, шейдеры и встроенные фильтры, FSR 3.1, соотношение сторон).
- **AMD FSR 3.1 (6 профилей):** добавлен полный 6-уровневый масштабатор AMD FSR 3.1 с режимом «Супер качество (80%)» по умолчанию.
- **STORM GAMES WORLD и платформы:** устранено дублирование карточек обновлений, добавлено мгновенное обновление статуса при установке, обновлении и удалении игр, возвращены полные названия платформ, связанные вкладки фильтров, а также встроенные BIOS-файлы и оптимизации STORM CORE / STORM COMPILER (AVX2/NEON + Lock-Free Triple Buffer).
- **Мультиплеер (4 режима):** полная поддержка локальной игры, локальной сети (LAN), игры через интернет по коду комнаты и режима «Локальный через интернет».

## English (EN)
- **Crisp Zero-Blur Video & Color Fidelity:** pixel-sharp default filtering, color-neutral swapchains/shaders, and full top-to-bottom height scaling in landscape while preserving original aspect ratio.
- **Studio Bezels & Setting Interlocks:** high-resolution landscape and portrait Mega Bezel / Duimon studio bezels plus automatic mutual exclusion for conflicting video/netplay options (including 3D Skin vs Bezel).
- **AMD FSR 3.1 (6 Tiers):** full 6-tier AMD FidelityFX FSR 3.1 pipeline defaulting to Super Quality (80%).
- **STORM GAMES WORLD, Platforms & Core Speed:** canonical update card deduplication, live install/update/delete status sync, full official platform names with linked tabs, embedded BIOS assets, and AVX2/NEON + lock-free Triple Buffer core optimizations.
- **4-Mode Multiplayer:** Local, LAN Discovery/TCP, Internet Room Code Relay, and Local-over-Internet tunneling.

## Español (ES)
- **STORM WINDOS 1.7.0:** Video nitido sin desenfoque ni alteracion de color, altura completa en horizontal con proporcion original, biseles HD en vertical y horizontal, AMD FSR 3.1 (Super Quality 80%), bloqueo automatico de ajustes conflictivos, BIOS integrados, mejoras AVX2/NEON y multijugador Local, LAN, Internet y Local por Internet.

## Français (FR)
- **STORM WINDOS 1.7.0:** Image nette sans flou ni derive de couleur, hauteur 100% en paysage avec ratio original, bordures HD portrait/paysage, AMD FSR 3.1 (Super Quality 80%), verrouillage mutuel des options conflictuelles, BIOS integres, optimisations AVX2/NEON et multijoueur Local, LAN, Internet et Local sur Internet.

## Deutsch (DE)
- **STORM WINDOS 1.7.0:** Gestochen scharfes Bild ohne Unschaerfe oder Farbverschiebung, volle Hoehe im Querformat bei Original-Seitenverhaeltnis, HD-Bezels im Hoch- und Querformat, AMD FSR 3.1 (Super Quality 80%), automatische Konfliktsperre, integrierte BIOS-Dateien, AVX2/NEON-Optimierungen und Mehrspieler (Lokal, LAN, Internet, Lokal ueber Internet).

## Italiano (IT)
- **STORM WINDOS 1.7.0:** Video nitido pixel-perfetto senza alterazioni di colore, schermo a tutta altezza in orizzontale con proporzioni originali, cornici HD verticali e orizzontali, AMD FSR 3.1 (Super Quality 80%), blocco automatico delle impostazioni in conflitto, BIOS integrati, ottimizzazioni AVX2/NEON e multigiocatore Locale, LAN, Internet e Locale via Internet.

## Português (PT-BR)
- **STORM WINDOS 1.7.0:** Imagem nitida sem desfoque ou desvio de cor, altura total na horizontal mantendo proporcao original, molduras HD em retrato e paisagem, AMD FSR 3.1 (Super Quality 80%), bloqueio mutuo de opcoes conflitantes, BIOS embutidos, otimizacoes AVX2/NEON e multiplayer Local, LAN, Internet e Local pela Internet.

## Bahasa Indonesia (ID)
- **STORM WINDOS 1.7.0:** Tampilan tajam tanpa blur atau pergeseran warna, tinggi layar penuh di lanskap dengan rasio asli, bezel HD potret & lanskap, AMD FSR 3.1 (Super Quality 80%), penguncian otomatis pengaturan bentrok, BIOS terintegrasi, optimasi AVX2/NEON, serta multipemain Lokal, LAN, Internet, dan Lokal via Internet.

## 日本語 (JA)
- **STORM WINDOS 1.7.0:** 滲み・色ずれゼロの鮮明映像、横向きフルハイト表示 (元アスペクト比維持)、縦横高精細スタジオベゼル、AMD FSR 3.1 (Super Quality 80%)、競合設定の相互ロック、BIOS内蔵、AVX2/NEON最適化、ローカル・LAN・インターネット・インターネット経由ローカルマルチプレイに対応しました。

## 한국어 (KO)
- **STORM WINDOS 1.7.0:** 흐림 및 색상 왜곡 없는 선명한 화질, 원본 비율 유지 가로 전체 높이, 가로/세로 고해상도 베젤, AMD FSR 3.1 (Super Quality 80%), 충돌 설정 상호 잠금, BIOS 내장, AVX2/NEON 최적화, 로컬/LAN/인터넷/인터넷 경유 로컬 멀티플레이를 지원합니다.

## 简体中文 (ZH-Hans)
- **STORM WINDOS 1.7.0:** 清晰无模糊、无偏色画面输出，横屏全高保持原始比例，横竖屏高分辨率边框，AMD FSR 3.1（80% 超级质量），冲突设置自动互斥锁定，内置 BIOS，AVX2/NEON 性能优化，以及本地、局域网、互联网与互联网联机隧道多人模式。

## हिन्दी (HI)
- **STORM WINDOS 1.7.0:** बिना धुंधलापन व रंग बदलाव के स्पष्ट वीडियो, मूल अनुपात में पूर्ण ऊंचाई लैंडस्केप, पोर्ट्रेट/लैंडस्केप HD बेज़ेल, AMD FSR 3.1 (Super Quality 80%), परस्पर विरोधी सेटिंग लॉक, एम्बेडेड BIOS, AVX2/NEON सुधार और लोकल, LAN, इंटरनेट व इंटरनेट-द्वारा-लोकल मल्टीप्लेयर।

---

# STORM WINDOS 1.6.9

## Русский (RU)
- **Масштаб разрешения и горячие клавиши:** реализовано реальное масштабирование разрешения 1x-4x на Android, Windows и в ядре STORM CORE, добавлено плавное скрытие оверлея с сохранением горячих клавиш.

## English (EN)
- **Resolution Scaling & Smooth Hotkeys:** implemented real 1x-4x resolution scaling across Core, Android, and Windows, plus smooth gamepad overlay fade preserving bottom hotkeys.

## Español (ES)
- **STORM WINDOS 1.6.9:** Actualizacion de estabilidad, ocultacion suave de controles con gamepad y escalado de resolucion real.

## Français (FR)
- **STORM WINDOS 1.6.9:** Mise a jour de stabilite, masquage fluide de l'overlay avec manette et mise a l'echelle de resolution.

## Deutsch (DE)
- **STORM WINDOS 1.6.9:** Stabilitaetsupdate mit sanftem Controller-Overlay-Fade und echter Aufloesungsskalierung.

## Italiano (IT)
- **STORM WINDOS 1.6.9:** Aggiornamento stabilita con dissolvenza fluida dell'overlay con gamepad e scaling reale della risoluzione.

## Português (PT)
- **STORM WINDOS 1.6.9:** Atualizacao de estabilidade com ocultacao suave do overlay com controle e escala de resolucao real.

## Bahasa Indonesia (ID)
- **STORM WINDOS 1.6.9:** Pembaruan stabilitas dengan transisi sembunyi kontrol halus saat gamepad terhubung dan skala resolusi penuh.

## 日本語 (JA)
- **STORM WINDOS 1.6.9:** 映像描画の安定化、ゲームパッド接続時のオーバーレイ滑らかフェード、解像度スケーリング動作を改善しました。

## 한국어 (KO)
- **STORM WINDOS 1.6.9:** 영상 갱신 안정화, 게임패드 연결 시 오버레이 부드러운 페이드 및 해상도 스케일링 동작을 개선했습니다.

## 简体中文 (ZH)
- **STORM WINDOS 1.6.9:** 修复画面刷新与渲染问题，新增手柄连接平滑淡出并完善全平台分辨率缩放功能。

## हिन्दी (HI)
- **STORM WINDOS 1.6.9:** वीडियो रेंडरिंग स्थिरता, गेमपैड कनेक्ट होने पर स्मूद ओवरले फेड और पूर्ण रिज़ॉल्यूशन स्केलिंग में सुधार।
# STORM WINDOS 1.6.8

## Русский (RU)
- **Обложки SGW и полные названия платформ:** исправлено определение обложек и отображение полных имён платформ в фильтрах каталога.
- **Поворот экрана, FPS и кнопки:** исправлено перестроение вьюпорта и 56dp ромб кнопок действия в горизонтальном и вертикальном режимах.

## English (EN)
- **SGW Covers & Full Platform Names:** improved SGW cover resolution and full canonical platform names in catalog filters.
- **Rotation, Perf & Controls:** fixed orientation viewport rebuilds, isolated FPS badge updates, and enlarged action diamond buttons.

## Español (ES)
- **STORM WINDOS 1.6.8:** Actualizacion de rendimiento, portadas de STORM GAMES WORLD, rotacion de pantalla, botones comodos y nombres completos de plataformas.

## Français (FR)
- **STORM WINDOS 1.6.8:** Mise a jour des performances, jaquettes STORM GAMES WORLD, rotation de l'ecran, boutons tactiles agrandis et noms complets des plateformes.

## Deutsch (DE)
- **STORM WINDOS 1.6.8:** Leistungsverbesserungen, STORM GAMES WORLD Cover, stabiler Bildschirm-Drehungs-Viewport, groessere Tasten und vollstaendige Plattformnamen.

## Italiano (IT)
- **STORM WINDOS 1.6.8:** Miglioramenti delle prestazioni, copertine STORM GAMES WORLD, rotazione schermo stabile, tasti piu comodi e nomi completi delle piattaforme.

## Português (PT)
- **STORM WINDOS 1.6.8:** Melhorias de desempenho, capas STORM GAMES WORLD, rotacao de tela estavel, botoes maiores e nomes completos das plataformas.

## Bahasa Indonesia (ID)
- **STORM WINDOS 1.6.8:** Pembaruan performa, sampul STORM GAMES WORLD, rotasi layar stabil, ukuran tombol nyaman, dan nama platform lengkap.

## 日本語 (JA)
- **STORM WINDOS 1.6.8:** パフォーマンス改善、STORM GAMES WORLDカバー表示修正、画面回転時のビューポート安定化、ボタンサイズ最適化、プラットフォーム正式名称統一。

## 한국어 (KO)
- **STORM WINDOS 1.6.8:** 성능 최적화, STORM GAMES WORLD 커버 표시 수정, 화면 회전 뷰포트 안정화, 버튼 크기 개선 및 정식 플랫폼 명칭 적용.

## 简体中文 (ZH)
- **STORM WINDOS 1.6.8:** 性能优化、STORM GAMES WORLD封面加载修复、横竖屏旋转视口同步修复、触控按键尺寸优化以及完整平台名称统一。

## हिन्दी (HI)
- **STORM WINDOS 1.6.8:** प्रदर्शन सुधार, STORM GAMES WORLD कवर लोडिंग, स्क्रीन रोटेशन व्यूपोर्ट फिक्स, बड़े टच बटन और पूर्ण प्लेटफ़ॉर्म नाम।
# STORM WINDOS 1.6.7

## Русский (RU)
- исправлены выбор Windows 3x, запуск Win9x/Tandy VIS, PCjr, MSX Turbo R и SpectraVideo, добавлена абсолютная мышь, цвета/иконки и кнопка ускорения.

## English (EN)
- fixed Windows 3x choice, Win9x/Tandy VIS launch isolation, PCjr/MSX Turbo R/SpectraVideo support, added ABS/REL mouse, extended icons/colors, and FF hotkey.

## Español (ES)
- Correcciones de plataformas, >=10 skins 3D por sistema, overlays sin solapamiento, perfiles STORM COMPILER unificados y botón de traducción oculto por defecto.

## Français (FR)
- Correctifs par plateforme, >=10 habillages 3D par système, overlays sans chevauchement, profils STORM COMPILER unifiés et bouton Traduire masqué par défaut.

## Deutsch (DE)
- Plattform-Korrekturen, >=10 3D-Skins pro System, überlappungsfreie Overlays, einheitliche STORM COMPILER Profile und standardmäßig ausgeblendete Übersetzen-Taste.

## Italiano (IT)
- Correzioni per piattaforma, >=10 skin 3D per sistema, overlay senza sovrapposizioni, profili STORM COMPILER unificati e tasto Traduci nascosto di default.

## Português (PT)
- Correções de plataforma, >=10 skins 3D por sistema, overlays sem sobreposição, perfis STORM COMPILER unificados e botão Traduzir oculto por padrão.

## Bahasa Indonesia (ID)
- Perbaikan platform, >=10 skin 3D per sistem, overlay tanpa tumpang tindih, profil STORM COMPILER terpadu, dan tombol Terjemahkan tersembunyi bawaan.

## 日本語 (JA)
- 各プラットフォーム修正、システム毎10種以上の3Dスキン、重なりのないオーバーレイ、統一STORM COMPILERプロファイル、翻訳ボタン標準非表示化を実装。

## 한국어 (KO)
- 플랫폼별 수정, 시스템당 10개 이상 3D 스킨, 겹침 없는 오버레이, 통합 STORM COMPILER 프로필 및 번역 버튼 기본 숨김 적용.

## 简体中文 (ZH)
- 各平台修复、每系统至少10款3D外观、无重叠按键布局、统一STORM COMPILER配置及默认隐藏翻译按钮。

## हिन्दी (HI)
- प्लेटफॉर्म सुधार, प्रति सिस्टम >=10 3D स्किन, बिना ओवरलैप ओवरले, एकीकृत STORM COMPILER प्रोफाइल और डिफ़ॉल्ट रूप से छिपा अनुवाद बटन।

---

# STORM WINDOS 1.6.5

## Русский (RU)
- **Плавный WSOLA-звук при ускорении (E242):** добавлено стерео сжатие времени WSOLA с окном Ханна и поиском фазовой корреляции для сохранения высоты тона на скоростях 1.03x-4.0x, плавное затухание за 128 отсчетов при >4.0x и чистый сброс/приглушение буфера Oboe.
- **100% локализация обновлений (12 языков):** окно проверки обновлений, статусы загрузки и примечания к выпуску полностью переведены на все 12 поддерживаемых языков.

## English (EN)
- **Smooth WSOLA Fast-Forward Audio (E242):** added pitch-preserving stereo WSOLA time-compression with Hann crossfade and phase correlation search for 1.03x-4.0x fast-forward, smooth 128-frame gain ramp to zero above 4.0x, and clean Oboe ring flush/mute helpers.
- **100% Update UI & Release Notes Localization (12 Languages):** update checker dialogs, channel/mirror labels, and release notes are fully localized across all 12 supported languages.

## Español (ES)
- **Audio fluido WSOLA en avance rápido (E242):** compresión temporal estéreo WSOLA con ventana Hann para 1.03x-4.0x sin alterar el tono, atenuación suave por encima de 4.0x y limpieza de anillo en Oboe.
- **Localización completa de actualizaciones (12 idiomas):** el cuadro de diálogo de actualizaciones, las fuentes de descarga y las notas de la versión están traducidos a los 12 idiomas compatibles.

## Français (FR)
- **Audio fluide WSOLA en avance rapide (E242) :** étirement temporel stéréo WSOLA avec fenêtre de Hann pour 1.03x-4.0x sans changement de hauteur, fondu doux au-delà de 4.0x et purge propre du tampon Oboe.
- **Localisation complète des mises à jour (12 langues) :** la fenêtre de mise à jour, les sources de téléchargement et les notes de version couvrent désormais les 12 langues prises en charge.

## Deutsch (DE)
- **Flüssiges WSOLA-Audio bei Schnellvorlauf (E242):** tonhöhenerhaltende Stereo-WSOLA-Zeitkompression mit Hann-Überblendung für 1.03x-4.0x, weiche 128-Frame-Abblendung über 4.0x und saubere Oboe-Puffersteuerung.
- **100 % Lokalisierung des Update-Dialogs (12 Sprachen):** Update-Prüfung, Download-Quellen und Versionshinweise sind vollständig in alle 12 unterstützten Sprachen übersetzt.

## Italiano (IT)
- **Audio fluido WSOLA in avanzamento rapido (E242):** compressione temporale stereo WSOLA con finestra di Hann per 1.03x-4.0x a intonazione invariata, dissolvenza morbida oltre 4.0x e gestione pulita del buffer Oboe.
- **Localizzazione completa degli aggiornamenti (12 lingue):** finestra di aggiornamento, selettori sorgente e note di rilascio tradotti in tutte le 12 lingue supportate.

## Português (Brasil) (PT-BR)
- **Áudio suave WSOLA em avanço rápido (E242):** compressão temporal estéreo WSOLA com janela de Hann para 1.03x-4.0x preservando o tom, atenuação suave acima de 4.0x e limpeza silenciosa do buffer Oboe.
- **Localização total de atualizações (12 idiomas):** diálogo de atualização, canais e notas de lançamento completamente traduzidos nos 12 idiomas suportados.

## Bahasa Indonesia (ID)
- **Audio WSOLA halus saat percepatan (E242):** kompresi waktu stereo WSOLA dengan jendela Hann untuk 1.03x-4.0x tanpa mengubah nada, redup halus di atas 4.0x, serta pembilasan buffer Oboe yang bersih.
- **Lokalisasi penuh jendela pembaruan (12 bahasa):** dialog pemeriksaan pembaruan, sumber unduhan, dan catatan rilis diterjemahkan penuh untuk seluruh 12 bahasa.

## 日本語 (JA)
- **早送り時の滑らかなWSOLA音声 (E242):** 1.03x-4.0xで音程を保つステレオWSOLA時間圧縮、4.0x超の128フレーム滑らかフェードアウト、クリーンなOboeリング制御を実装しました。
- **アップデート画面とリリースノートの12言語完全対応:** アプリ内更新ダイアログ、更新通知、リリースノートを対応する全12言語へ完全に翻訳しました。

## 한국어 (KO)
- **빨리감기 부드러운 WSOLA 오디오 (E242):** 1.03x-4.0x 배속에서 음높이를 유지하는 스테레오 WSOLA 시간 압축, 4.0x 초과 시 128프레임 페이드아웃 및 깔끔한 Oboe 버퍼 제어를 구현했습니다.
- **업데이트 화면 및 릴리스 노트 12개 언어 100% 현지화:** 앱 내 업데이트 대화상자, 다운로드 소스 및 버전 안내를 지원되는 12개 언어 전체로 번역했습니다.

## 简体中文 (ZH-Hans)
- **快进平滑 WSOLA 音频 (E242):** 在 1.03x-4.0x 快进下采用带汉宁窗的立体声 WSOLA 保调时间压缩，超过 4.0x 时 128 帧平滑淡出，并完善 Oboe 环形缓冲清理与静音。
- **更新界面与发布说明 12 种语言 100% 本地化:** 应用内更新弹窗、更新源选择及版本说明已完整翻译并覆盖全部 12 种支持语言。

## हिन्दी (HI)
- **फास्ट-फॉरवर्ड स्मूथ WSOLA ऑडियो (E242):** 1.03x-4.0x गति पर पिच सुरक्षित रखने के लिए हैन क्रॉसफ़ेड के साथ स्टीरियो WSOLA टाइम-कम्प्रेशन, 4.0x से ऊपर 128-फ्रेम स्मूथ फ़ेड-आउट और साफ Oboe बफर नियंत्रण जोड़ा गया।
- **अपडेट विंडो और रिलीज नोट्स का 12 भाषाओं में 100% अनुवाद:** ऐप अपडेट संवाद, स्रोत चयन और संस्करण विवरण सभी 12 समर्थित भाषाओं में पूरी तरह अनूदित किए गए हैं।
---

<!-- lang:ru -->
# STORM WINDOS 1.4.0

Крупное визуально-графическое обновление **STORM WINDOS** для **Android** (`arm64-v8a`, `armeabi-v7a`, `x86_64`) и **Windows x64** на базе единого ядра **STORM CORE** и **STORM COMPILER**.

## Что нового в 1.4.0

- **Графические безелы для всех 21 поддерживаемых систем (альбомный и портретный авто-подбор)**:
  - Встроенный офлайн-каталог **42 графических безелов** (включая подборки сообщества **TheBezelProject**, **Duimon**, **nosh01**, а также фирменные безелы STORM Studio) для каждой системы: `Microsoft MS-DOS`, `IBM PC`, `IBM PCjr`, `Tandy Memorex VIS`, `Forte VFX1`, советские ПЭВМ (`Искра-1030`, `Поиск`, `Электроника МС 1502`), семейство **MSX** (`Microsoft MSX`, `Microsoft MSX2`, `Microsoft MSX2+`, `Microsoft MSX Turbo R`), `Daewoo Zemmix`, `SpectraVideo SV-318 / SV-328`, `Microsoft Windows 3x / 9x / NT / 2000 / XP` и `IBM OS-2`.
  - **Автоматическая адаптация под горизонтальный и вертикальный вид**: в альбомной ориентации безел вписывается с бесшовной заливкой ультрашироких полей; в портретной используется выделенный вертикальный безел или автоматическая компоновка боковых арт-панелей над кнопками управления без сжатия изображения, а видеовывод точно вписывается в прозрачное окно рамки. По умолчанию графический безел выключен.
  - Встроенный **Онлайн-каталог безелов** (загрузка 23+ дополнительных безелов **TheBezelProject**, **Duimon 4K Vertical / Night**, **nosh01**) и импорт пользовательских файлов `.png`, `.webp` и `.cfg`.
- **Полная поддержка шейдеров RetroArch (включая `dot.glsl` и многопроходные цепочки `0-8`)**:
  - На **Android** (`Vulkan` и `OpenGL ES 3.2` через `liblibrashader.so`) добавлен транспайлер **`.glsl` -> `.slang`** и **`.glslp` -> `.slangp`** с мгновенной горячей перезагрузкой пресета.
  - На **Windows x64** добавлен аппаратный GPU SkSL многопроходный движок (`RetroArchShaderEngine` в `SkiaLcdViewportControl`) с точной реализацией официального шейдера **`dot.glsl`** (Themaister), полным набором шейдеров ЭЛТ/ЖК/пиксель-арт (`crt-lottes`, `crt-geom`, `crt-easymode`, `zfast-crt`, `lcd-grid-v2`, `pixellate`, `scale2x`, `ntsc-composite`, `vhs-retro`) и транслятором пользовательских шейдеров RetroArch.
  - **Редактор проходов шейдеров в стиле RetroArch**: кнопка **Применить изменения**, настройка числа проходов (`0-8`), выбор шейдера `#N` (`dot.glsl` и др.), режима фильтрации (`Не важно` / `Ближайший` / `Линейный`), масштаба FBO (`По умолчанию` / `1x-5x` / `Весь экран`), динамических ползунков `#pragma parameter`, импорт `.glsl` / `.glslp` / `.slang` / `.slangp` / `.zip` и прямой **Онлайн-каталог RetroArch** (`libretro/slang-shaders` и `libretro/glsl-shaders`).

## Контрольные суммы и файлы релиза

| Файл | Назначение | Размер (байт) | SHA-256 |
| --- | --- | --- | --- |
| `STORM_WINDOS_1.4.0.apk` | Android (`arm64-v8a`, `armeabi-v7a`, `x86_64`) | `35322479` | `bb9be5c94cf1475e810e316f824ada14e1069bbf72ebfaf891c0ea4ef191d291` |
| `STORM_WINDOS_1.4.0_Setup.exe` | Установщик Windows x64 (`STORM INSTALLER`) | `133424336` | `f71b29e48676679fab88abeb8c3b9393561c203a4e43bdca9d3cdff61b7f234a` |
| `STORM_WINDOS_1.4.0_Windows.zip` | Портативная сборка Windows x64 | `81303491` | `a2e7ef190729d04d222447c704ddb84f5c05628f78343df155f444f39cb2d028` |

<!-- lang:en -->
# STORM WINDOS 1.4.0

Major visual and shader upgrade for **STORM WINDOS** on **Android** (`arm64-v8a`, `armeabi-v7a`, `x86_64`) and **Windows x64** powered by **STORM CORE** and **STORM COMPILER**.

## Highlights in 1.4.0

- **Graphic System Bezels for All 21 Platforms (Horizontal & Vertical Auto-Adaptation)**:
  - Bundled offline library of **42 graphic bezels** (combining community bezels from **TheBezelProject**, **Duimon**, and **nosh01** with dedicated STORM Studio artwork) covering every supported system: `Microsoft MS-DOS`, `IBM PC`, `IBM PCjr`, `Tandy Memorex VIS`, `Forte VFX1`, Soviet PCs (`Искра-1030`, `Поиск`, `Электроника МС 1502`), the **MSX** family (`Microsoft MSX`, `Microsoft MSX2`, `Microsoft MSX2+`, `Microsoft MSX Turbo R`), `Daewoo Zemmix`, `SpectraVideo SV-318 / SV-328`, `Microsoft Windows 3x / 9x / NT / 2000 / XP`, and `IBM OS-2`.
  - **Automatic Landscape & Portrait Adaptation**: fits seamlessly in landscape (extending side pillars cleanly on ultrawide displays), uses dedicated vertical bezels or splits 16:9 side artwork above touch controls without horizontal squishing in portrait, and snaps the game screen inside the transparent display cutout. Bezels are **off by default** until enabled.
  - Built-in **Online Community Bezel Catalog** (23+ downloadable **TheBezelProject**, **Duimon 4K Vertical / Night**, and **nosh01** overlays) plus custom `.png`, `.webp`, and `.cfg` import.
- **Full RetroArch Shader Support (Including `dot.glsl` & 0-8 Multi-Pass Chains)**:
  - **Android** (`Vulkan` and `OpenGL ES 3.2` via `liblibrashader.so`) now includes an automatic **`.glsl` -> `.slang`** and **`.glslp` -> `.slangp`** transpiler with instant hot-reload generation tracking.
  - **Windows x64** introduces a multi-pass GPU SkSL shader runner (`RetroArchShaderEngine` in `SkiaLcdViewportControl`) featuring Themaister's **`dot.glsl`**, CRT/LCD/pixel-art presets (`crt-lottes`, `crt-geom`, `crt-easymode`, `zfast-crt`, `lcd-grid-v2`, `pixellate`, `scale2x`, `ntsc-composite`, `vhs-retro`), and custom RetroArch shader translation.
  - **RetroArch Shader Pass Editor UI**: **Apply Changes**, **Shader Passes (0-8)** stepper, per-pass **Shader #N** picker (with `dot.glsl` featured), **Filter** (`Don't Care` / `Nearest` / `Linear`), **Scale** (`Default` / `1x-5x` / `Viewport`), live `#pragma parameter` sliders, `.glsl/.glslp/.slang/.slangp/.zip` import, and direct **Online RetroArch Catalog** browsing (`libretro/slang-shaders` & `libretro/glsl-shaders`).

## Files & SHA-256 Checksums

| File | Platform | Size (bytes) | SHA-256 |
| --- | --- | --- | --- |
| `STORM_WINDOS_1.4.0.apk` | Android (`arm64-v8a`, `armeabi-v7a`, `x86_64`) | `35322479` | `bb9be5c94cf1475e810e316f824ada14e1069bbf72ebfaf891c0ea4ef191d291` |
| `STORM_WINDOS_1.4.0_Setup.exe` | Windows x64 Installer (`STORM INSTALLER`) | `133424336` | `f71b29e48676679fab88abeb8c3b9393561c203a4e43bdca9d3cdff61b7f234a` |
| `STORM_WINDOS_1.4.0_Windows.zip` | Windows x64 Portable Archive | `81303491` | `a2e7ef190729d04d222447c704ddb84f5c05628f78343df155f444f39cb2d028` |

<!-- lang:de -->
# STORM WINDOS 1.4.0

Visuelles und Shader-Update fuer **Android** und **Windows x64**: **42 System-Grafik-Bezels** fuer alle 21 Plattformen (inkl. **TheBezelProject**, **Duimon**, **nosh01** und STORM Studio) mit automatischer Hoch- und Querformat-Anpassung, Online-Katalog und PNG/WebP/CFG-Import sowie vollstaendige **RetroArch-Shader-Unterstuetzung** (inkl. **`dot.glsl`**, `.glsl`/`.glslp`/`.slang`/`.slangp`/`.zip`, Multi-Pass-Editor 0-8, `#pragma parameter`-Regler und offiziellem **libretro** Online-Shader-Katalog) auf Vulkan, OpenGL ES 3.2 und Windows SkSL.

<!-- lang:fr -->
# STORM WINDOS 1.4.0

Mise a jour visuelle majeure pour **Android** et **Windows x64** : **42 bezels graphiques systeme** pour les 21 plateformes (**TheBezelProject**, **Duimon**, **nosh01** et STORM Studio) avec adaptation automatique portrait/paysage, catalogue en ligne et import PNG/WebP/CFG, plus le support complet des **shaders RetroArch** (dont **`dot.glsl`**, `.glsl`/`.glslp`/`.slang`/`.slangp`/`.zip`, editeur multi-passes 0-8, curseurs `#pragma parameter` et catalogue officiel **libretro**) sous Vulkan, OpenGL ES 3.2 et Windows SkSL.

<!-- lang:es -->
# STORM WINDOS 1.4.0

Actualizacion visual para **Android** y **Windows x64**: **42 marcos graficos del sistema** para las 21 plataformas (**TheBezelProject**, **Duimon**, **nosh01** y STORM Studio) con adaptacion automatica vertical y horizontal, catalogo online e importacion PNG/WebP/CFG, ademas de soporte completo para **shaders RetroArch** (incluyendo **`dot.glsl`**, `.glsl`/`.glslp`/`.slang`/`.slangp`/`.zip`, editor multipasada 0-8, controles `#pragma parameter` y catalogo oficial de **libretro**) en Vulkan, OpenGL ES 3.2 y Windows SkSL.

<!-- lang:it -->
# STORM WINDOS 1.4.0

Aggiornamento grafico e shader per **Android** e **Windows x64**: **42 cornici grafiche di sistema** per tutte le 21 piattaforme (**TheBezelProject**, **Duimon**, **nosh01** e STORM Studio) con adattamento automatico verticale/orizzontale, catalogo online e importazione PNG/WebP/CFG, piu supporto completo agli **shader RetroArch** (incluso **`dot.glsl`**, `.glsl`/`.glslp`/`.slang`/`.slangp`/`.zip`, editor multipass 0-8, cursori `#pragma parameter` e catalogo ufficiale **libretro**) su Vulkan, OpenGL ES 3.2 e Windows SkSL.

<!-- lang:pt -->
# STORM WINDOS 1.4.0

Atualizacao visual para **Android** e **Windows x64**: **42 molduras graficas** para todas as 21 plataformas (**TheBezelProject**, **Duimon**, **nosh01** e STORM Studio) com adaptacao automatica paisagem/retrato, catalogo online e importacao PNG/WebP/CFG, alem de suporte completo a **shaders RetroArch** (incluindo **`dot.glsl`**, `.glsl`/`.glslp`/`.slang`/`.slangp`/`.zip`, editor multipass 0-8, parametros dinamicos e catalogo oficial **libretro**) em Vulkan, OpenGL ES 3.2 e Windows SkSL.

<!-- lang:ja -->
# STORM WINDOS 1.4.0

**Android** および **Windows x64** 向けの大型ビジュアル＆シェーダーアップデートです。全21プラットフォーム向けの **42種類のシステムグラフィックベゼル**（**TheBezelProject**、**Duimon**、**nosh01**、STORM Studio）と縦横画面自動調整・オンラインカタログ・PNG/WebP/CFG インポートを実装しました。さらに **`dot.glsl`** を含む全 **RetroArch シェーダー**（`.glsl`/`.glslp`/`.slang`/`.slangp`/`.zip`、0-8 パス編集、フィルタ/スケール、`#pragma parameter` スライダー、**libretro** 公式カタログ）を Android（Vulkan / OpenGL ES 3.2）と Windows（GPU SkSL）の両方で完全サポートしています。

<!-- lang:zh -->
# STORM WINDOS 1.4.0

**Android** 与 **Windows x64** 的视觉与着色器重大更新：为全部 21 个平台提供 **42 款系统图形边框**（涵盖 **TheBezelProject**、**Duimon**、**nosh01** 与 STORM Studio），支持横竖屏自动适配、在线图库与 PNG/WebP/CFG 导入；同时在 Android（Vulkan / OpenGL ES 3.2）与 Windows（GPU SkSL）全面支持 **`dot.glsl`** 等 **RetroArch 着色器**（`.glsl`/`.glslp`/`.slang`/`.slangp`/`.zip`、0-8 多通道编辑器、过滤/缩放与 `#pragma parameter` 参数滑块及 **libretro** 官方在线目录）。

<!-- lang:ko -->
# STORM WINDOS 1.4.0

**Android** 및 **Windows x64**용 대규모 그래픽 및 셰이더 업데이트입니다. 21개 모든 플랫폼용 **42종 시스템 그래픽 베젤**(**TheBezelProject**, **Duimon**, **nosh01**, STORM Studio)과 가로/세로 화면 자동 맞춤, 온라인 카탈로그, PNG/WebP/CFG 가져오기를 지원하며, **`dot.glsl`** 을 비롯한 **RetroArch 셰이더**(`.glsl`/`.glslp`/`.slang`/`.slangp`/`.zip`, 0-8 멀티 패스 편집기, 필터/배율, `#pragma parameter` 슬라이더, **libretro** 공식 카탈로그)를 Vulkan, OpenGL ES 3.2, Windows SkSL에서 완벽 지원합니다.

<!-- lang:hi -->
# STORM WINDOS 1.4.0

**Android** और **Windows x64** के लिए प्रमुख विज़ुअल और शेडर अपडेट: सभी 21 प्लेटफॉर्म के लिए **42 सिस्टम ग्राफिक बेज़ल** (**TheBezelProject**, **Duimon**, **nosh01**, STORM Studio) ऑटोमैटिक लैंडस्केप/पोर्ट्रेट एडैप्टेशन, ऑनलाइन कैटलॉग और PNG/WebP/CFG इम्पोर्ट के साथ। साथ ही Android (Vulkan / OpenGL ES 3.2) और Windows (GPU SkSL) पर **`dot.glsl`** सहित सभी **RetroArch शेडर** (0-8 मल्टी-पास एडिटर, फ़िल्टर/स्केल, `#pragma parameter` और आधिकारिक **libretro** कैटलॉग) का पूर्ण समर्थन।

<!-- lang:id -->
# STORM WINDOS 1.4.0

Pembaruan visual dan shader besar untuk **Android** dan **Windows x64**: **42 bezel grafis sistem** untuk semua 21 platform (**TheBezelProject**, **Duimon**, **nosh01**, STORM Studio) dengan adaptasi otomatis potret/lanskap, katalog online, dan impor PNG/WebP/CFG, serta dukungan penuh **shader RetroArch** (termasuk **`dot.glsl`**, `.glsl`/`.glslp`/`.slang`/`.slangp`/`.zip`, editor multi-pass 0-8, filter/skala, slider `#pragma parameter`, dan katalog resmi **libretro**) di Vulkan, OpenGL ES 3.2, dan Windows SkSL.
