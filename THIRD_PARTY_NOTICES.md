# Third-Party Notices - STORM WINDOS

**STORM WINDOS** incorporates or interacts with open-source software, emulation cores, libraries, standards, and utilities developed by their respective authors. All trademarks and copyrights belong to their respective owners.

## Attributed Components and Upstream Projects

### Ядра эмуляции и референсы

- **[DOSBox-Pure](https://codeberg.org/schelling/dosbox-pure)** (**Bernhard Schelling** и участники проекта) - ядро эмуляции **MS-DOS**, **IBM PC/PCjr**, **Tandy Memorex VIS**, **Forte VFX1**, советских PC/XT-клонов и **Windows 3x/9x**.
- **[blueMSX (`blueMSX-libretro`)](https://github.com/libretro/blueMSX-libretro)** (**Daniel Vik**, команда blueMSX и участники libretro) - ядро эмуляции **MSX / MSX2 / MSX2+ / Turbo R**, **Daewoo Zemmix** и **SpectraVideo SV-318/328**, со встроенными открытыми прошивками **[C-BIOS](https://cbios.sourceforge.net/)**.
- **[Bochs](https://github.com/bochs-emu/Bochs)** (команда Bochs) - аппаратный слой эмуляции PC/AT для **Windows NT / 2000 / XP** и **IBM OS-2**, вместе с **[SeaBIOS / LGPL VGABIOS](https://www.seabios.org/)**.

### Форматы, архивы, аудио и образы

- **[Google Oboe](https://github.com/google/oboe)** - библиотека низколатентного вывода аудио AAudio / OpenSL ES для Android.

### Шейдеры, графика и масштабирование

- **[librashader](https://github.com/SnowflakePowered/librashader)** (**Ronny Chan / SnowflakePowered**) - кросс-API движок шейдеров RetroArch `.slangp` для OpenGL ES 3 и Vulkan.
- **Jetpack Compose**, **Coil**, **Apache Commons Compress**, **XZ for Java**, **junrar** и **[Libretro Thumbnails](https://github.com/libretro-thumbnails)** - UI-фреймворки, рендеринг, работа с архивами и база обложек игр.

### Библиотеки, интерфейсные фреймворки и рантаймы

- **[WatermelonDS](https://github.com/SapphireRhodonite/WatermelonDS)** (**SapphireRhodonite**) - референс визуальной дизайн-системы, структуры настроек, меню паузы, процедурных 3D-скинов и двойного зеркала обновлений.
- **Rust, Tao, Wry, Axum, Tokio, WebView2, WASAPI, XInput, WebGL2:** авторы и сообщества соответствующих открытых проектов - основа нового настольного клиента Windows.

### Драйверы GPU

- **[libadrenotools](https://github.com/bylaws/libadrenotools)** (**Bylaws**) - загрузчик пользовательских драйверов Vulkan для Qualcomm Adreno и ARM Mali PanVK.

### Инструменты, сервисы и тестирование

- **[master1274 (4PDA)](https://4pda.to/forum/index.php?showuser=5042804)** - особая благодарность за тестирование, подробные отчёты об ошибках и предложения по улучшению интерфейса и производительности.
- **[RetroAchievements / rcheevos](https://github.com/RetroAchievements/rcheevos)** (**Jamiras** и сообщество RetroAchievements) - официальная C-библиотека хеширования ROM, живого исполнения достижений, таблиц лидеров и проверки режима **Hardcore**.

## Prebuilt Native Libraries (Android `jniLibs`)

The repository includes prebuilt native shared libraries required for reproducible Android APK packaging:

- `app/src/main/jniLibs/arm64-v8a/liblibrashader.so`
- `app/src/main/jniLibs/armeabi-v7a/liblibrashader.so`
- `app/src/main/jniLibs/x86_64/liblibrashader.so`

## License Compliance

Upstream third-party components retain their original licenses (MIT, Apache-2.0, BSD, MPL-2.0, LGPL, or GPL as specified in their respective source trees and upstream repositories).
