cmake_minimum_required(VERSION 3.22)
project(storm_windos_core LANGUAGES C CXX)

set(CMAKE_C_STANDARD 11)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)

if(MSVC)
    add_compile_options(/MP2 /fp:precise /wd4244 /wd4267 /wd4146 /wd4996 /wd4018 /wd4200 /wd4805 /wd4305 /wd4101)
    add_compile_definitions(_CRT_SECURE_NO_WARNINGS _CRT_NONSTDC_NO_WARNINGS NOMINMAX)
else()
    add_compile_options(-O3 -Wno-unused-parameter -Wno-sign-compare -Wno-deprecated-declarations -Wno-format-security)
    if(CMAKE_CXX_COMPILER_ID MATCHES "Clang")
        add_compile_options(-fvectorize -fslp-vectorize)
    endif()
endif()

# ------------------------------------------------------------------------------
# STORM-Compiler Optimization Module
# ------------------------------------------------------------------------------
add_library(storm_compiler STATIC
    "${CMAKE_CURRENT_SOURCE_DIR}/src/storm_compiler.cpp"
)
target_include_directories(storm_compiler PUBLIC "${CMAKE_CURRENT_SOURCE_DIR}/include")

# ------------------------------------------------------------------------------
# Target Architecture Definitions for dosbox-pure Dynarec
# ------------------------------------------------------------------------------
if(CMAKE_SIZEOF_VOID_P EQUAL 8)
    if(CMAKE_SYSTEM_PROCESSOR MATCHES "aarch64|arm64|ARM64")
        set(DBP_TARGETCPU_VAL "0x07") # ARMV8LE
    else()
        set(DBP_TARGETCPU_VAL "0x02") # X86_64
    endif()
else()
    if(CMAKE_SYSTEM_PROCESSOR MATCHES "arm|ARM")
        set(DBP_TARGETCPU_VAL "0x05") # ARMV7LE
    else()
        set(DBP_TARGETCPU_VAL "0x01") # X86
    endif()
endif()

# ------------------------------------------------------------------------------
# 1. dosbox-pure static core (MS-DOS, Windows 3x, Windows 9x)
# ------------------------------------------------------------------------------
set(DOSBOX_PURE_SOURCES
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/dosbox_pure_libretro.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/keyb2joypad.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/cpu/callback.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/cpu/core_dynrec.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/cpu/core_dyn_x86.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/cpu/core_full.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/cpu/core_normal.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/cpu/core_prefetch.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/cpu/core_simple.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/cpu/cpu.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/cpu/flags.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/cpu/modrm.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/cpu/paging.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dbp_network.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dbp_serialize.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dosbox.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/cdrom.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/cdrom_image.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/dos.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/dos_classes.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/dos_devices.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/dos_execute.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/dos_files.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/dos_ioctl.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/dos_keyboard_layout.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/dos_memory.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/dos_misc.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/dos_mscdex.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/dos_programs.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/dos_tables.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/drives.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/drive_cache.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/drive_fat.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/drive_iso.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/drive_local.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/drive_memory.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/drive_overlay.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/drive_patch.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/drive_mirror.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/drive_union.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/drive_virtual.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/dos/drive_zip.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/fpu/fpu.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/gui/midi.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/gui/render.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/gui/render_scalers.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/adlib.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/cmos.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/dbopl.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/disney.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/dma.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/gameblaster.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/gus.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/hardware.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/ide.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/iohandler.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/joystick.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/keyboard.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/mame/saa1099.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/mame/sn76496.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/memory.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/mixer.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/mpu401.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/nukedopl3.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/nukedsc55.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/pci_bus.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/pcspeaker.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/pic.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/sblaster.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/serialport/serialdummy.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/serialport/serialport.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/tandy_sound.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/timer.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/vga.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/vga_attr.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/vga_crtc.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/vga_dac.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/vga_draw.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/vga_gfx.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/vga_memory.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/vga_misc.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/vga_other.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/vga_paradise.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/vga_s3.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/vga_seq.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/vga_tseng.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/vga_xga.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/hardware/voodoo.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/ints/bios.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/ints/bios_disk.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/ints/bios_keyboard.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/ints/ems.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/ints/int10.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/ints/int10_char.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/ints/int10_memory.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/ints/int10_misc.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/ints/int10_modes.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/ints/int10_pal.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/ints/int10_put_pixel.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/ints/int10_vesa.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/ints/int10_video_state.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/ints/int10_vptable.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/ints/mouse.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/ints/xms.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/misc/cross.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/misc/messages.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/misc/programs.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/misc/setup.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/misc/support.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/shell/shell.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/shell/shell_batch.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/shell/shell_cmds.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src/shell/shell_misc.cpp"
)

add_library(dosbox_pure_core STATIC ${DOSBOX_PURE_SOURCES})
target_include_directories(dosbox_pure_core
    PRIVATE
        "${CMAKE_CURRENT_SOURCE_DIR}/include"
        "${CMAKE_CURRENT_SOURCE_DIR}/src"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/include"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/src"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/libretro-common/include"
)
target_compile_definitions(dosbox_pure_core PRIVATE
    __LIBRETRO__
    STATIC_LINKING=1
    _HAS_EXCEPTIONS=1
)
if(WIN32)
    target_compile_definitions(dosbox_pure_core PRIVATE WIN32 _WINDOWS)
endif()
if(ANDROID)
    target_compile_definitions(dosbox_pure_core PRIVATE ANDROID)
endif()

if(MSVC)
    target_compile_options(dosbox_pure_core PRIVATE /FIdosbox_pure_prefix.h /EHsc)
else()
    target_compile_options(dosbox_pure_core PRIVATE -include dosbox_pure_prefix.h -fexceptions -Wno-switch -Wno-address-of-packed-member -Wno-psabi -Wno-incompatible-function-pointer-types -Wno-incompatible-pointer-types)
endif()
target_link_libraries(dosbox_pure_core PRIVATE storm_compiler)

# ------------------------------------------------------------------------------
# 2. blueMSX static core (MSX, MSX2, MSX2+, MSX Turbo R)
# ------------------------------------------------------------------------------
set(BLUEMSX_SOURCES
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Arch"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Bios"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Bios/Patch.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Board"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Board/Adam.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Board/Board.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Board/Coleco.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Board/MSX.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Board/Machine.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Board/SG1000.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Board/SVI.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/BuildInfo"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Common"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Common/ArrayList.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Debugger"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Debugger/DebugDeviceManager.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Debugger/Debugger.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Emulator"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Emulator/Actions.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Emulator/AppConfig.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Emulator/FileHistory.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Emulator/LaunchFile.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Emulator/Properties.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Input"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Input/CoinDevice.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Input/ColecoJoystick.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Input/ColecoSteeringWheel.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Input/ColecoSuperAction.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Input/InputEvent.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Input/JoystickPort.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Input/MagicKeyDongle.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Input/MsxArkanoidPad.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Input/MsxAsciiLaser.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Input/MsxGunstick.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Input/MsxJoystick.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Input/MsxMouse.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Input/MsxTetrisDongle.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Input/Sg1000JoyIo.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Input/Sg1000Joystick.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Input/SviJoyIo.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Input/SviJoystick.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/Casette.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/DirAsDisk.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/Disk.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/DiskOverlay.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/FdcAudio.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/GameReader.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/HarddiskIDE.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/I8250.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/I8251.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/I8254.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/I8255.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/Led.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/MB89352.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/MSXMidi.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/Microchip24x00.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/Microwire93Cx6.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/MidiIO.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/MsxPPI.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/NEC765.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/PrinterIO.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/RTC.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/Sc3000PPI.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/ScsiDevice.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/Sf7000PPI.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/SunriseIDE.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/SviPPI.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/Switches.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/TC8566AF.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/TurboRIO.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/UartIO.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/WD2793.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/WDCRC.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/Z8530.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/ft245.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/rtl8019.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/sl811hs.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice/wd33c93.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Language"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Language/LanguageMinimal.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Libretro"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Libretro/Cdrom.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Libretro/Dialog.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Libretro/Emulator.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Libretro/Eth.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Libretro/Event.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Libretro/File.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Libretro/Glob.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Libretro/Input.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Libretro/Menu.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Libretro/Midi.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Libretro/Mouse.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Libretro/Notifications.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Libretro/Printer.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Libretro/Sound.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Libretro/Timer.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Libretro/Uart.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Libretro/VideoIn.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Libretro/libretro-graph.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Libretro/libretro-vkbd.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Media"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Media/Crc32Calc.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Media/MediaDb.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Media/Sha1.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/AmdFlash.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/AtmelPerom.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/DeviceManager.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/IoPort.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/MegaSCSIsub.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/MegaromCartridge.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/RomLoader.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/SlotManager.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/ram1kBMirrored.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/ramMapper.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/ramMapperIo.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/ramNormal.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperA1FM.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperA1FMModem.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperASCII16.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperASCII16nf.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperASCII16sram.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperASCII8.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperASCII8sram.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperActivisionPcb.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperArc.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperBasic.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperBeerIDE.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperBunsetu.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperCasette.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperCrossBlaim.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperCvMegaCart.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperDRAM.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperDisk.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperDooly.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperDumas.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperF4device.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperFMPAC.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperFMPAK.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperFmDas.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperForteII.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperGIDE.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperGameMaster2.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperGameReader.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperGoudaSCSI.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperHalnote.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperHarryFox.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperHolyQuran.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperJoyrexPsg.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperKanji.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperKanji12.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperKoei.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperKonami4.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperKonami4nf.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperKonami5.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperKonamiKeyboardMaster.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperKonamiSynth.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperKonamiWordPro.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperKorean126.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperKorean80.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperKorean90.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperLodeRunner.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperMajutsushi.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperMatraINK.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperMegaFlashRomScc.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperMegaRAM.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperMicrosol.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperMicrosolVmx80.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperMoonsound.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperMsxAudio.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperMsxDos2.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperMsxMusic.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperMsxPrn.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperMsxRs232.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperMuPack.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperNational.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperNationalFdc.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperNet.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperNettouYakyuu.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperNms1210Rs232.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperNms8280VideoDa.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperNoWind.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperNormal.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperObsonet.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperOpcodeBios.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperOpcodeMegaRam.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperOpcodeModule.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperOpcodePsg.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperOpcodeSaveRam.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperOpcodeSlotManager.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperPAC.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperPanasonic.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperPhilipsFdc.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperPlain.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperPlayBall.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperRType.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperS1990.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperSC3000MultiCart.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperSCCplus.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperSegaBasic.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperSf7000Ipl.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperSfg05.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperSg1000.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperSg1000Castle.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperSg1000RamExpander.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperSonyHBI55.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperSonyHBIV1.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperStandard.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperSunriseIDE.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperSvi328Fdc.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperSvi328Prn.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperSvi328Rs232.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperSvi328RsIDE.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperSvi707Fdc.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperSvi727.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperSvi738Fdc.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperSvi80Col.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperTC8566AF.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperTurboRPcm.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/romMapperTurboRTimer.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/sramLoader.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/sramMapperEseSCC.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/sramMapperMatsuchita.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/sramMapperMegaSCSI.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory/sramMapperS1985.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips/AY8910.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips/AudioMixer.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips/DAC.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips/Fmopl.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips/KeyClick.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips/MameVLM5030.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips/MameYM2151.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips/Moonsound.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips/MsxPsg.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips/OpenMsxYM2413.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips/OpenMsxYM2413_2.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips/OpenMsxYMF262.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips/OpenMsxYMF278.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips/SCC.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips/SN76489.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips/SamplePlayer.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips/VLM5030.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips/Y8950.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips/YM2413.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips/Ymdeltat.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips/ym2151.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Unzip"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Unzip/ioapi.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Unzip/unzip.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Unzip/zip.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Utils"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Utils/IniFileParser.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Utils/IsFileExtension.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Utils/SaveState.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Utils/ScanParse.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Utils/StrcmpNoCase.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Utils/TokenExtract.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Utils/ZipFromMem.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/VideoChips"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/VideoChips/CRTC6845.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/VideoChips/V9938.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/VideoChips/VDP.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/VideoChips/VideoManager.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/VideoRender"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Z80"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Z80/R800.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Z80/R800Debug.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Z80/R800SaveState.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/deps"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/deps/zlib"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/deps/zlib/adler32.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/deps/zlib/compress.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/deps/zlib/crc32.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/deps/zlib/deflate.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/deps/zlib/inffast.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/deps/zlib/inflate.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/deps/zlib/inftrees.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/deps/zlib/trees.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/deps/zlib/uncompr.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/deps/zlib/zutil.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/libretro-common"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/libretro-common/compat/compat_posix_string.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/libretro-common/compat/compat_snprintf.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/libretro-common/compat/compat_strcasestr.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/libretro-common/compat/compat_strl.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/libretro-common/compat/fopen_utf8.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/libretro-common/encodings/encoding_utf.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/libretro-common/file/file_path.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/libretro-common/file/file_path_io.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/libretro-common/file/retro_dirent.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/libretro-common/formats/xml/rxml.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/libretro-common/include"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/libretro-common/include/compat/msvc"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/libretro-common/streams/file_stream.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/libretro-common/streams/file_stream_transforms.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/libretro-common/string/stdstring.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/libretro-common/time/rtime.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/libretro-common/vfs/vfs_implementation.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/libretro.c"
)

add_library(bluemsx_core STATIC ${BLUEMSX_SOURCES})
target_include_directories(bluemsx_core
    PRIVATE
        "${CMAKE_CURRENT_SOURCE_DIR}/include"
        "${CMAKE_CURRENT_SOURCE_DIR}/src"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/libretro-common/include"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Arch"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Bios"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Board"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/BuildInfo"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Common"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Debugger"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Emulator"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Input"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/IoDevice"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Language"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Libretro"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Media"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Memory"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Resources"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/SoundChips"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Unzip"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Utils"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/VideoChips"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/VideoRender"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/Src/Z80"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/bluemsx/deps/zlib"
)
target_compile_definitions(bluemsx_core PRIVATE
    __LIBRETRO__
    STATIC_LINKING=1
    SINGLE_THREADED
    VIDEO_COLOR_TYPE_RGB565
    Z80_CUSTOM_CONFIGURATION
)
if(MSVC)
    target_compile_options(bluemsx_core PRIVATE /FIbluemsx_prefix.h)
else()
    target_compile_options(bluemsx_core PRIVATE -include bluemsx_prefix.h -fsigned-char -Wno-c++11-narrowing -Wno-narrowing -Wno-incompatible-function-pointer-types -Wno-incompatible-pointer-types -Wno-int-conversion -Wno-implicit-function-declaration)
endif()
target_link_libraries(bluemsx_core PRIVATE storm_compiler)

# ------------------------------------------------------------------------------
# 3. rcheevos static library
# ------------------------------------------------------------------------------
file(GLOB_RECURSE RCHEEVOS_SRC
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/rcheevos/src/api/*.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/rcheevos/src/hash/*.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/rcheevos/src/runtime/*.c"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party/rcheevos/src/util/*.c"
)
add_library(rcheevos STATIC ${RCHEEVOS_SRC})
target_include_directories(rcheevos
    PUBLIC "${CMAKE_CURRENT_SOURCE_DIR}/third_party/rcheevos/include"
    PRIVATE "${CMAKE_CURRENT_SOURCE_DIR}/third_party/rcheevos/src"
)
target_compile_definitions(rcheevos PRIVATE RC_HASH_NO_DISC RC_HASH_NO_ENCRYPTED)

# ------------------------------------------------------------------------------
# 4. Android Oboe + libadrenotools
# ------------------------------------------------------------------------------
if(ANDROID)
    add_subdirectory(third_party/oboe EXCLUDE_FROM_ALL)
    if(CMAKE_ANDROID_ARCH_ABI STREQUAL "arm64-v8a")
        add_subdirectory(third_party/libadrenotools EXCLUDE_FROM_ALL)
    endif()
endif()

# ------------------------------------------------------------------------------
# 5. Unified storm_windos_core shared library
# ------------------------------------------------------------------------------
set(WINDOS_CORE_SOURCES
    "${CMAKE_CURRENT_SOURCE_DIR}/src/storm_windos_core.cpp"
)

if(ANDROID)
    list(APPEND WINDOS_CORE_SOURCES
        "${CMAKE_CURRENT_SOURCE_DIR}/jni/storm_windos_jni.cpp"
        "${CMAKE_CURRENT_SOURCE_DIR}/jni/storm_gles3_renderer.cpp"
        "${CMAKE_CURRENT_SOURCE_DIR}/jni/storm_vulkan_renderer.cpp"
        "${CMAKE_CURRENT_SOURCE_DIR}/jni/storm_librashader.cpp"
        "${CMAKE_CURRENT_SOURCE_DIR}/jni/storm_audio_oboe.cpp"
    )
endif()

add_library(storm_windos_core SHARED ${WINDOS_CORE_SOURCES})
target_include_directories(storm_windos_core
    PUBLIC
        "${CMAKE_CURRENT_SOURCE_DIR}/include"
    PRIVATE
        "${CMAKE_CURRENT_SOURCE_DIR}/src"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/dosbox-pure/libretro-common/include"
        "${CMAKE_CURRENT_SOURCE_DIR}/third_party/librashader"
)
target_compile_definitions(storm_windos_core PRIVATE STORM_WINDOS_EXPORTS)

if(ANDROID)
    target_compile_definitions(storm_windos_core PRIVATE VK_USE_PLATFORM_ANDROID_KHR)
    if(CMAKE_ANDROID_ARCH_ABI STREQUAL "arm64-v8a")
        target_compile_definitions(storm_windos_core PRIVATE STORM_HAS_ADRENOTOOLS=1)
        target_include_directories(storm_windos_core PRIVATE "${CMAKE_CURRENT_SOURCE_DIR}/third_party/libadrenotools/include")
    endif()
endif()

target_link_libraries(storm_windos_core PRIVATE
    dosbox_pure_core
    bluemsx_core
    storm_compiler
    rcheevos
)

if(WIN32)
    target_link_libraries(storm_windos_core PRIVATE winmm ws2_32)
elseif(ANDROID)
    target_link_libraries(storm_windos_core PRIVATE
        oboe
        android
        log
        GLESv3
        EGL
        vulkan
        dl
        z
    )
    if(CMAKE_ANDROID_ARCH_ABI STREQUAL "arm64-v8a")
        target_link_libraries(storm_windos_core PRIVATE adrenotools)
    endif()
    target_link_options(storm_windos_core PRIVATE "-Wl,-z,max-page-size=16384")
endif()
