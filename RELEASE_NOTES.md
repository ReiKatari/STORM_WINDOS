<!-- lang:ru -->
# STORM WINDOS 1.1.1

Сервисно-функциональное обновление **STORM WINDOS** для **Android** (`arm64-v8a`, `armeabi-v7a`, `x86_64`) и **Windows x64**, устраняющее ошибку сохранения игр `EPERM (Operation not permitted)` на Android 11-16 без специальных разрешений и внедряющее сквозную поддержку всех популярных форматов архивов и дисковых образов на базе **STORM CORE** и **STORM COMPILER**.

## Что нового в 1.1.1

- **Полное исправление загрузки игр и работы с хранилищем на Android**:
  - Устранена ошибка `open failed: EPERM (Operation not permitted)` при скачивании игр из каталога **STORM GAMES WORLD** и открытии файлов в Scoped Storage: добавлена реальная проверка прав записи (`write probe`), автоматическое разрешение выданных SAF `content://` деревьев для путей `/storage/emulated/0/...`, гарантированный резервный каталог приложения (`getGuaranteedWritableRomsDir`) и сквозное сканирование SAF-папок в `RomRepository`.
  - Удалена дублирующая логика скачивания из `StormGamesWorldViewModel`: все загрузки и обновления версий и переводов проходят строго через единый безопасный конвейер `RomFileReplacementManager`.
- **Полная поддержка архивов и образов дисков (Android, Windows x64 и STORM CORE)**:
  - Поддержка контейнеров и сжатых файлов **`.zip`**, **`.dosz`**, **`.7z`**, **`.rar`** (через `junrar` на Android и `7z` / `tar` на Windows), **`.exo`**, **`.tar`**, **`.tgz` / `.tar.gz`**, **`.tbz2` / `.tar.bz2`**, **`.txz` / `.tar.xz`**, **`.gz`**, **`.bz2`**, **`.xz`**, а также образов **`.ima`**, **`.flp`**, **`.hdd`**, **`.ri`**, **`.tsx`**, **`.conf`** (в дополнение к `.img`, `.vhd`, `.vhdx`, `.vmdk`, `.vdi`, `.iso`, `.cue`, `.bin`, `.chd`, `.rom`, `.mx1`, `.mx2`, `.dsk`, `.cas`, `.m3u`, `.jrc`).
  - Многофайловые архивы игр DOS / Windows / OS-2 (`.7z`, `.rar`, `.tar.*`, `.exo`) автоматически и без потери подкаталогов перепаковываются в чистый `.zip`, а при запуске из библиотеки или открытии через SAF кешируются в готовый к эмуляции образ.

## Контрольные суммы и файлы релиза

| Файл | Назначение | Размер (байт) | SHA-256 |
| --- | --- | --- | --- |
| `STORM_WINDOS_1.1.1.apk` | Android (`arm64-v8a`, `armeabi-v7a`, `x86_64`) | `31489164` | `f067b2beb107de76b4fa807c748b34fa1936f156f7fb25d003dff75f12e9ecec` |
| `STORM_WINDOS_1.1.1_Setup.exe` | Установщик Windows x64 (`STORM INSTALLER`) | `131484880` | `874794455543cba6eed6e6df77c0a5eb93e7fa95bf13d2ce5683627bac665aa3` |
| `STORM_WINDOS_1.1.1_Windows.zip` | Портативная сборка Windows x64 | `79363958` | `28548a8f7d6e0de22f037d8e9cd09b2e8a968a8e8732e5b95606fc236ba43223` |

<!-- lang:en -->
# STORM WINDOS 1.1.1

Maintenance and capability release for **STORM WINDOS** on **Android** (`arm64-v8a`, `armeabi-v7a`, `x86_64`) and **Windows x64**, resolving the Android 11-16 Scoped Storage `EPERM (Operation not permitted)` download failure and adding comprehensive archive & compressed disk image support on top of **STORM CORE** and **STORM COMPILER**.

## Highlights in 1.1.1

- **Android Download & Scoped Storage (SAF) Fix**:
  - Fixed `open failed: EPERM` when downloading from **STORM GAMES WORLD** without broad storage privileges via real write-probe validation, persisted SAF `content://` tree matching for `/storage/emulated/0/...` folders, guaranteed writable app fallback, and full SAF + POSIX folder scanning in `RomRepository`.
  - Unified all SGW downloads and translation updates through `RomFileReplacementManager` with staged verification and zero save loss.
- **Full Archive & Disk Format Support (Android, Windows x64 & STORM CORE)**:
  - Added full handling for `.zip`, `.dosz`, `.7z`, `.rar` (`junrar` on Android; `7z`/`tar` on Windows), `.exo`, `.tar`, `.tgz`/`.tar.gz`, `.tbz2`/`.tar.bz2`, `.txz`/`.tar.xz`, `.gz`, `.bz2`, `.xz`, plus `.ima`, `.flp`, `.hdd`, `.ri`, `.tsx`, `.conf` alongside all existing PC/Windows/MSX formats.
  - Multi-file DOS/Windows archives are losslessly repacked into clean `.zip` preserving directory hierarchies, while compressed single images and MSX cartridges/tapes are transparently staged for launch.

<!-- lang:de -->
# STORM WINDOS 1.1.1

Wartungs- und Funktionsupdate für **Android** und **Windows x64**: behebt den Speicherfehler `EPERM (Operation not permitted)` beim Herunterladen aus **STORM GAMES WORLD** unter Android 11-16 durch echte Schreibprüfungen, SAF-Unterstützung und einen garantierten beschreibbaren Zielordner. Zudem wird vollständige Unterstützung für Archive und komprimierte Abbilder (`.zip`, `.dosz`, `.7z`, `.rar`, `.exo`, `.tar`, `.tar.gz`/`.tgz`, `.tar.bz2`/`.tbz2`, `.tar.xz`/`.txz`, `.gz`, `.bz2`, `.xz`, `.ima`, `.flp`, `.hdd`, `.ri`, `.tsx`, `.conf`) unter **STORM CORE** und **STORM COMPILER** bereitgestellt.

<!-- lang:fr -->
# STORM WINDOS 1.1.1

Mise à jour corrective et fonctionnelle pour **Android** et **Windows x64** : corrige l'erreur `EPERM (Operation not permitted)` lors des téléchargements **STORM GAMES WORLD** sous Android 11-16 grâce à la vérification réelle d'écriture, au support SAF complet et à un dossier de secours inscriptible. Ajoute également la prise en charge complète des archives et images compressées (`.zip`, `.dosz`, `.7z`, `.rar`, `.exo`, `.tar`, `.tar.gz`/`.tgz`, `.tar.bz2`/`.tbz2`, `.tar.xz`/`.txz`, `.gz`, `.bz2`, `.xz`, `.ima`, `.flp`, `.hdd`, `.ri`, `.tsx`, `.conf`) sur **STORM CORE** et **STORM COMPILER**.

<!-- lang:es -->
# STORM WINDOS 1.1.1

Actualización de corrección y compatibilidad para **Android** y **Windows x64**: soluciona el error `EPERM (Operation not permitted)` al descargar desde **STORM GAMES WORLD** en Android 11-16 mediante comprobación real de escritura, soporte completo para árboles SAF y carpeta alternativa garantizada. Incorpora soporte completo de archivos e imágenes comprimidas (`.zip`, `.dosz`, `.7z`, `.rar`, `.exo`, `.tar`, `.tar.gz`/`.tgz`, `.tar.bz2`/`.tbz2`, `.tar.xz`/`.txz`, `.gz`, `.bz2`, `.xz`, `.ima`, `.flp`, `.hdd`, `.ri`, `.tsx`, `.conf`) en **STORM CORE** y **STORM COMPILER**.

<!-- lang:it -->
# STORM WINDOS 1.1.1

Aggiornamento correttivo e funzionale per **Android** e **Windows x64**: risolve l'errore `EPERM (Operation not permitted)` durante il download da **STORM GAMES WORLD** su Android 11-16 tramite verifica reale di scrittura, supporto SAF completo e cartella di fallback garantita. Aggiunge il supporto completo per archivi e immagini compresse (`.zip`, `.dosz`, `.7z`, `.rar`, `.exo`, `.tar`, `.tar.gz`/`.tgz`, `.tar.bz2`/`.tbz2`, `.tar.xz`/`.txz`, `.gz`, `.bz2`, `.xz`, `.ima`, `.flp`, `.hdd`, `.ri`, `.tsx`, `.conf`) su **STORM CORE** e **STORM COMPILER**.

<!-- lang:pt -->
# STORM WINDOS 1.1.1

Atualização de correção e compatibilidade para **Android** e **Windows x64**: corrige o erro `EPERM (Operation not permitted)` ao baixar jogos no **STORM GAMES WORLD** no Android 11-16 com verificação real de escrita, suporte SAF completo e pasta alternativa garantida. Adiciona suporte completo a arquivos e imagens compactadas (`.zip`, `.dosz`, `.7z`, `.rar`, `.exo`, `.tar`, `.tar.gz`/`.tgz`, `.tar.bz2`/`.tbz2`, `.tar.xz`/`.txz`, `.gz`, `.bz2`, `.xz`, `.ima`, `.flp`, `.hdd`, `.ri`, `.tsx`, `.conf`) com **STORM CORE** e **STORM COMPILER**.

<!-- lang:ja -->
# STORM WINDOS 1.1.1

**Android** および **Windows x64** 向けの修正・機能強化アップデートです。Android 11-16 の Scoped Storage 環境で **STORM GAMES WORLD** からのダウンロード時に発生していた `EPERM (Operation not permitted)` エラーを修正し、書き込みプローブ・SAF (`content://`) フォルダ走査・安全なフォールバック先を実装しました。さらに **STORM CORE** / **STORM COMPILER** 向けに `.zip`, `.dosz`, `.7z`, `.rar`, `.exo`, `.tar.*`, `.gz`, `.bz2`, `.xz`, `.ima`, `.flp`, `.hdd`, `.ri`, `.tsx`, `.conf` を含む全アーカイブ・イメージ形式に完全対応しました。

<!-- lang:zh -->
# STORM WINDOS 1.1.1

面向 **Android** 与 **Windows x64** 的修复与增强更新：彻底修复了 Android 11-16 分区存储环境下从 **STORM GAMES WORLD** 下载游戏时出现的 `EPERM (Operation not permitted)` 写入失败问题，引入真实可写性探测、SAF `content://` 目录读写扫描与可靠回退存储路径；并在 **STORM CORE** 与 **STORM COMPILER** 上全面支持 `.zip`、`.dosz`、`.7z`、`.rar`、`.exo`、`.tar`、`.tar.gz`/`.tgz`、`.tar.bz2`/`.tbz2`、`.tar.xz`/`.txz`、`.gz`、`.bz2`、`.xz` 及 `.ima`、`.flp`、`.hdd`、`.ri`、`.tsx`、`.conf` 等全部压缩包与磁盘镜像格式。

<!-- lang:ko -->
# STORM WINDOS 1.1.1

**Android** 및 **Windows x64**용 수정 및 기능 확장 업데이트입니다. Android 11-16 Scoped Storage 환경에서 **STORM GAMES WORLD** 게임 다운로드 시 발생하던 `EPERM (Operation not permitted)` 오류를 실제 쓰기 검증, SAF(`content://`) 트리 탐색 및 안전한 저장 경로 폴백으로 해결했습니다. 또한 **STORM CORE**와 **STORM COMPILER**에서 `.zip`, `.dosz`, `.7z`, `.rar`, `.exo`, `.tar.*`, `.gz`, `.bz2`, `.xz`, `.ima`, `.flp`, `.hdd`, `.ri`, `.tsx`, `.conf` 등 모든 압축 파일과 디스크 이미지를 완벽 지원합니다.

<!-- lang:hi -->
# STORM WINDOS 1.1.1

**Android** और **Windows x64** के लिए सुधार और पूर्ण आर्काइव सपोर्ट अपडेट: Android 11-16 Scoped Storage पर **STORM GAMES WORLD** से गेम डाउनलोड करते समय आने वाली `EPERM (Operation not permitted)` त्रुटि को वास्तविक राइट-प्रोब, पूर्ण SAF (`content://`) सपोर्ट और सुरक्षित फ़ॉलबैक फ़ोल्डर के साथ ठीक कर दिया गया है। साथ ही **STORM CORE** और **STORM COMPILER** में `.zip`, `.dosz`, `.7z`, `.rar`, `.exo`, `.tar.*`, `.gz`, `.bz2`, `.xz`, `.ima`, `.flp`, `.hdd`, `.ri`, `.tsx`, `.conf` सहित सभी आर्काइव व डिस्क फॉर्मेट के लिए पूर्ण सपोर्ट जोड़ा गया है।

<!-- lang:id -->
# STORM WINDOS 1.1.1

Pembaruan perbaikan dan dukungan arsip lengkap untuk **Android** dan **Windows x64**: memperbaiki galat `EPERM (Operation not permitted)` saat mengunduh game dari **STORM GAMES WORLD** di Android 11-16 melalui pemeriksaan tulis langsung, dukungan penuh direktori SAF (`content://`), dan folder cadangan yang dijamin dapat ditulis. Kini mendukung penuh `.zip`, `.dosz`, `.7z`, `.rar`, `.exo`, `.tar.*`, `.gz`, `.bz2`, `.xz`, `.ima`, `.flp`, `.hdd`, `.ri`, `.tsx`, dan `.conf` di atas **STORM CORE** dan **STORM COMPILER**.
