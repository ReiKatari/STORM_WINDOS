<p align="center">
  <img src="logo.png" width="220" alt="STORM WINDOS Logo" />
</p>

<h1 align="center">STORM WINDOS</h1>

<p align="center">Унифицированный кроссплатформенный эмулятор персональных компьютеров и операционных систем семейства <b>Microsoft MS-DOS</b>, <b>Microsoft MSX / MSX2 / MSX2+ / MSX Turbo R</b>, <b>Microsoft Windows 3x</b> и <b>Microsoft Windows 9x</b> для <b>Android</b> и <b>Windows x64</b> с объединённым нативным ядром <b>DOSBox-Pure + blueMSX + C-BIOS</b>, усовершенствованным динамическим рекомпилятором <b>STORM-Compiler</b>, рендерером <b>Vulkan + OpenGL ES 3 + librashader</b>, поддержкой новых видеодрайверов <b>ARM Mali (PanVK / malisx2)</b> и <b>Qualcomm Adreno / Turnip</b>, 31 пользовательским 3D-корпусом, фирменным окном обновлений и встроенным каталогом игр <b>STORM GAMES WORLD</b>.</p>

<p align="center">
  <a href="https://github.com/ReiKatari/STORM_WINDOS">GitHub Repository</a> -
  <a href="https://github.com/ReiKatari/STORM_WINDOS/releases">Релизы GitHub</a> -
  <a href="https://stormgamesworld.ru/programs?repo=STORM_WINDOS">Страница на STORM GAMES WORLD</a> -
  <a href="PRIVACY_POLICY.md">Политика конфиденциальности (Privacy Policy)</a> -
  <a href="LICENSES.md">Лицензии и компоненты (Licenses)</a>
</p>

---

## 1. О проекте и поддерживаемые системы

**STORM WINDOS** объединяет классические архитектуры x86 PC и MSX в одном быстром, современном эмуляторе с открытым исходным кодом (`GPLv3`, без рекламы, без подписок и без телеметрии) в фирменном визуальном стиле экосистемы **STORM** (**Watermelon** на Android и **AuroraFluid** на Windows x64):

- **Microsoft MS-DOS**: запуск игр и программ напрямую из `.zip`, `.dosz`, `.exe`, `.com`, `.bat`, `.img`, `.iso`, `.cue` и `.chd` с автоподбором исполняемого файла и мгновенным монтированием архивов без распаковки.
- **Microsoft Windows 3x** и **Microsoft Windows 9x**: поддержка образов жёстких дисков `.img` и `.vhd` с подключением пользовательских дисков операционной системы, 3dfx Voodoo, мыши PS/2 и Sound Blaster 16 / OPL3.
- **Microsoft MSX**, **Microsoft MSX2**, **Microsoft MSX2+** и **Microsoft MSX Turbo R**: точная эмуляция Z80 и R800, видеочипов TMS9918 / V9938 / V9958, звуковых синтезаторов PSG / OPLL (MSX-MUSIC) / OPL4 / SCC, дискет `.dsk`, кассет `.cas` и картриджей `.rom`, `.mx1`, `.mx2` со встроенными прошивками **C-BIOS**.

Полный перечень лицензий используемых компонентов доступен в [LICENSES.md](LICENSES.md), а условия конфиденциальности описаны в [PRIVACY_POLICY.md](PRIVACY_POLICY.md).

---

## 2. Ключевые возможности и архитектура

### 1. Объединённое ядро и усовершенствованный STORM-Compiler
- **Единое нативное ядро (`storm_windos_core`)**: бесшовно объединяет **DOSBox-Pure** (для MS-DOS и Windows 3x/9x) и **blueMSX + C-BIOS** (для MSX / MSX2 / MSX2+ / Turbo R) с автоматическим определением платформы и единым конвейером видео, звука и ввода.
- **Прокачанный STORM-Compiler (`Off / Balanced / Turbo / Max`)**:
  - **Fast-Dispatch JIT-кеш (`StormX86FastDispatch`)** на `8192` слота для ускоренного перехода между блоками инструкций `x86` (`C_DYNREC` на ARM64/ARMv7 и `C_DYNAMIC_X86` на x64);
  - **Кеш read-only страниц (`StormReadOnlyPageCache`)** и динамическое расширение кеша кода вплоть до `128 МБ` (`Turbo/Max`);
  - **Суперблочный кеш MSX Z80/R800 (`StormMsxBlockCache`)** и живая телеметрия скомпилированных блоков и эффективной частоты в HUD-строке.

### 2. Графика, Vulkan, драйверы ARM Mali (PanVK) и Qualcomm Adreno
- **Аппаратный рендеринг Vulkan + OpenGL ES + SkiaSharp**: автоматическое восстановление контекста, фильтрация изображения (`Nearest`, `Bilinear`, `LCD Grid`, `RGB Subpixel`, `xBRZ Lite`, `CRT Scanlines`, `Sharp Bilinear`, `AMD FSR`), 3D-глубина (`Parallax`, `Anaglyph`, `Side-by-Side`) и многопроходные шейдеры RetroArch (`.slangp` через **librashader**).
- **Центр пользовательских видеодрайверов (`libadrenotools` + ARM Mali PanVK)**: прямая установка драйверов для **Qualcomm Adreno / Mesa Turnip** и **ARM Mali (`malisx2` / PanVK)** с автоматической передачей изолированных директорий хуков (`hookLibDir`, `tmpLibDir`), активацией `PAN_I_WANT_A_BROKEN_VULKAN_DRIVER=1`, безопасным fallback при `VK_ERROR_DEVICE_LOST` и раздельным кешем шейдеров для каждого драйвера.

### 3. Оформление, 31 собственный 3D-скин и управление для PC / MSX / Windows
- **31 авторский 3D-корпус (CRT-мониторы, классические ПК IBM/486/Pentium/ThinkPad, компьютеры MSX/MSX2/MSX2+/Turbo R, рабочие станции Windows 3x/9x и STORM Aurora PC)** с независимыми профилями для каждой из 7 систем.
- **Адаптивные оверлеи, виртуальная клавиатура и мышь**: настраиваемая раскладка геймпада, панель быстрых клавиш DOS/MSX (`ESC`, `TAB`, `CTRL`, `F1`, `SPACE`, `ENTER`), переключаемая экранная QWERTY-клавиатура, сенсорная эмуляция мыши для MS-DOS и Windows, а также полная поддержка аппаратной клавиатуры, мыши и геймпада (XInput).

### 4. Каталог игр STORM GAMES WORLD, окно обновлений и 11 языков
- **Встроенный каталог STORM GAMES WORLD в точности по стандарту STORM DS**: вкладки всех 7 систем, разделы **Переводы** и **Обновления**, цветовые бейджи платформ/регионов/`MOD`/`RUS`/`STORM TEAM`, региональные обложки, умное сохранение `.zip`/`.dosz` архивов для DOS/Windows без повреждающей распаковки и проверка обновлений установленных игр.
- **Фирменное окно обновлений STORM**: двухзеркальный клиент обновлений **STORM GAMES WORLD / GitHub** с многоязычными заметками релиза, прогрессом загрузки и безопасной установкой.
- **Полная локализация на 11 языков**: русский, английский, немецкий, французский, испанский, итальянский, португальский, японский, китайский (упрощённый), корейский и хинди на Android, Windows и в фирменном установщике **STORM INSTALLER**.
