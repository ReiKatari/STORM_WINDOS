// Generated per emulator by the STORM Rust migration generator.
// Do not put secrets or personal tokens in this file.

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
#[allow(dead_code)]
pub enum AbiKind {
    Standard,
    Saturn,
    Spectrum,
    Windos,
    StormDs,
    Libretro3ds,
}

#[derive(Debug, Clone, Copy)]
#[allow(dead_code)]
pub struct EmulatorSpec {
    pub abi_kind: AbiKind,
    pub app_name: &'static str,
    pub slug: &'static str,
    pub gh_repo: &'static str,
    pub sgw_slug: &'static str,
    pub dll_name: &'static str,
    pub companion_dlls: &'static [&'static str],
    pub symbol_prefix: &'static str,
    pub platforms: &'static [&'static str],
    pub sgw_platform_ids: &'static [u32],
    pub libretro_systems: &'static [&'static str],
    pub rom_extensions: &'static [&'static str],
    pub has_dual_screen: bool,
    pub has_touch: bool,
    pub has_lightgun: bool,
    pub has_mic: bool,
    pub has_nfc: bool,
    pub has_disc_swap: bool,
    pub has_rumble: bool,
    pub has_vmu: bool,
    pub has_keyboard: bool,
    pub has_12key: bool,
    pub has_turbo: bool,
    pub has_lid_close: bool,
    pub default_aspect: &'static str,
    pub buttons_spec_json: &'static str,
}

pub const APP_NAME: &str = "STORM WINDOS";
pub const SLUG: &str = "WINDOS";
pub const GH_REPO: &str = "STORM_WINDOS";
pub const SGW_SLUG: &str = "STORM_WINDOS";

pub const SPEC: EmulatorSpec = EmulatorSpec {
    abi_kind: AbiKind::Windos,
    app_name: "STORM WINDOS",
    slug: "WINDOS",
    gh_repo: "STORM_WINDOS",
    sgw_slug: "STORM_WINDOS",
    dll_name: "storm_windos_core.dll",
    companion_dlls: &[],
    symbol_prefix: "storm_windos",
    platforms: &["MS-DOS", "Windows 3.x", "Windows 95", "Windows 98", "PC-86", "MSX"],
    sgw_platform_ids: &[136, 712, 713, 714, 715, 137, 138, 110, 596, 279],
    libretro_systems: &["DOS", "Microsoft_-_MSX", "Microsoft_-_MSX2"],
    rom_extensions: &["dosz", "cue", "iso", "chd", "img", "ima", "vhd", "exe", "com", "bat", "zip", "7z"],
    has_dual_screen: false,
    has_touch: false,
    has_lightgun: false,
    has_mic: false,
    has_nfc: false,
    has_disc_swap: true,
    has_rumble: false,
    has_vmu: false,
    has_keyboard: true,
    has_12key: false,
    has_turbo: false,
    has_lid_close: false,
    default_aspect: "4:3",
    buttons_spec_json: r#"{"short_name": "WINDOS", "buttons": ["UP", "DOWN", "LEFT", "RIGHT", "SELECT", "START", "A", "B", "X", "Y", "L1", "R1", "L2", "R2"], "has_turbo": false, "has_keypad": false, "has_dual_screen": false, "has_vmu": false}"#,
};
