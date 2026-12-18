// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Runtime.InteropServices;
using StormWindos.Core.Native;

namespace StormWindos.Core.Input;

/// <summary>
/// NativeAOT-compatible XInput gamepad reader and force-feedback driver mapping Xbox / XInput
/// controller 0 to STORM WINDOS button masks and cartridge rumble motors.
/// </summary>
public sealed unsafe class XInputGamepadService
{
    private const int Deadzone = 8000;

    private const ushort XINPUT_GAMEPAD_DPAD_UP = 0x0001;
    private const ushort XINPUT_GAMEPAD_DPAD_DOWN = 0x0002;
    private const ushort XINPUT_GAMEPAD_DPAD_LEFT = 0x0004;
    private const ushort XINPUT_GAMEPAD_DPAD_RIGHT = 0x0008;
    private const ushort XINPUT_GAMEPAD_START = 0x0010;
    private const ushort XINPUT_GAMEPAD_BACK = 0x0020;
    private const ushort XINPUT_GAMEPAD_LEFT_THUMB = 0x0040;
    private const ushort XINPUT_GAMEPAD_RIGHT_THUMB = 0x0080;
    private const ushort XINPUT_GAMEPAD_LEFT_SHOULDER = 0x0100;
    private const ushort XINPUT_GAMEPAD_RIGHT_SHOULDER = 0x0200;
    private const ushort XINPUT_GAMEPAD_A = 0x1000;
    private const ushort XINPUT_GAMEPAD_B = 0x2000;
    private const ushort XINPUT_GAMEPAD_X = 0x4000;
    private const ushort XINPUT_GAMEPAD_Y = 0x8000;

    public readonly record struct XInputSnapshot(
        bool Connected,
        uint ButtonMask,
        float LeftX,
        float LeftY,
        float RightX,
        float RightY,
        byte LeftTrigger,
        byte RightTrigger,
        ushort RawButtons);

    [StructLayout(LayoutKind.Sequential)]
    private struct XINPUT_GAMEPAD
    {
        public ushort wButtons;
        public byte bLeftTrigger;
        public byte bRightTrigger;
        public short sThumbLX;
        public short sThumbLY;
        public short sThumbRX;
        public short sThumbRY;
    }

    [StructLayout(LayoutKind.Sequential)]
    private struct XINPUT_STATE
    {
        public uint dwPacketNumber;
        public XINPUT_GAMEPAD Gamepad;
    }

    [StructLayout(LayoutKind.Sequential)]
    private struct XINPUT_VIBRATION
    {
        public ushort wLeftMotorSpeed;
        public ushort wRightMotorSpeed;
    }

    private readonly delegate* unmanaged[Stdcall]<uint, XINPUT_STATE*, uint> _xInputGetState;
    private readonly delegate* unmanaged[Stdcall]<uint, XINPUT_VIBRATION*, uint> _xInputSetState;
    private ushort _lastMotor;

    public bool IsSupported => _xInputGetState != null;
    public bool IsConnected { get; private set; }
    public bool IsPlayer2Connected { get; private set; }

    public XInputGamepadService()
    {
        if (!OperatingSystem.IsWindows()) return;

        nint lib = nint.Zero;
        if (!NativeLibrary.TryLoad("xinput1_4.dll", out lib) &&
            !NativeLibrary.TryLoad("xinput9_1_0.dll", out lib) &&
            !NativeLibrary.TryLoad("xinput1_3.dll", out lib))
        {
            return;
        }

        if (NativeLibrary.TryGetExport(lib, "XInputGetState", out nint getProc))
        {
            _xInputGetState = (delegate* unmanaged[Stdcall]<uint, XINPUT_STATE*, uint>)getProc;
        }

        if (NativeLibrary.TryGetExport(lib, "XInputSetState", out nint setProc))
        {
            _xInputSetState = (delegate* unmanaged[Stdcall]<uint, XINPUT_VIBRATION*, uint>)setProc;
        }
    }

    public bool IsControllerConnected(uint index)
    {
        if (_xInputGetState == null) return false;
        XINPUT_STATE state = default;
        return _xInputGetState(index, &state) == 0;
    }

    public XInputSnapshot PollController(uint index)
    {
        if (_xInputGetState == null)
        {
            if (index == 0) IsConnected = false;
            else if (index == 1) IsPlayer2Connected = false;
            return default;
        }

        XINPUT_STATE state = default;
        if (_xInputGetState(index, &state) != 0)
        {
            if (index == 0) IsConnected = false;
            else if (index == 1) IsPlayer2Connected = false;
            return default;
        }

        if (index == 0) IsConnected = true;
        else if (index == 1) IsPlayer2Connected = true;

        float lx = Math.Clamp(state.Gamepad.sThumbLX / 32767f, -1f, 1f);
        float ly = Math.Clamp(state.Gamepad.sThumbLY / 32767f, -1f, 1f);
        float rx = Math.Clamp(state.Gamepad.sThumbRX / 32767f, -1f, 1f);
        float ry = Math.Clamp(state.Gamepad.sThumbRY / 32767f, -1f, 1f);

        ushort b = state.Gamepad.wButtons;
        uint mask = 0;

        if ((b & XINPUT_GAMEPAD_B) != 0 || (b & XINPUT_GAMEPAD_X) != 0) mask |= (uint)StormKeyMask.A;
        if ((b & XINPUT_GAMEPAD_A) != 0 || (b & XINPUT_GAMEPAD_Y) != 0) mask |= (uint)StormKeyMask.B;
        if ((b & XINPUT_GAMEPAD_BACK) != 0) mask |= (uint)StormKeyMask.Select;
        if ((b & XINPUT_GAMEPAD_START) != 0) mask |= (uint)StormKeyMask.Start;

        if ((b & XINPUT_GAMEPAD_DPAD_RIGHT) != 0 || state.Gamepad.sThumbLX > Deadzone) mask |= (uint)StormKeyMask.Right;
        if ((b & XINPUT_GAMEPAD_DPAD_LEFT) != 0 || state.Gamepad.sThumbLX < -Deadzone) mask |= (uint)StormKeyMask.Left;
        if ((b & XINPUT_GAMEPAD_DPAD_UP) != 0 || state.Gamepad.sThumbLY > Deadzone) mask |= (uint)StormKeyMask.Up;
        if ((b & XINPUT_GAMEPAD_DPAD_DOWN) != 0 || state.Gamepad.sThumbLY < -Deadzone) mask |= (uint)StormKeyMask.Down;

        if ((b & XINPUT_GAMEPAD_RIGHT_SHOULDER) != 0 || state.Gamepad.bRightTrigger > 80) mask |= (uint)StormKeyMask.R;
        if ((b & XINPUT_GAMEPAD_LEFT_SHOULDER) != 0 || state.Gamepad.bLeftTrigger > 80) mask |= (uint)StormKeyMask.L;

        return new XInputSnapshot(
            true,
            mask,
            lx,
            ly,
            rx,
            ry,
            state.Gamepad.bLeftTrigger,
            state.Gamepad.bRightTrigger,
            b);
    }

    public static bool IsBindingPressed(string? binding, in XInputSnapshot snap, bool previouslyPressed = false)
    {
        if (!snap.Connected || string.IsNullOrWhiteSpace(binding)) return false;
        float axisThreshold = previouslyPressed ? 0.35f : 0.60f;
        byte trigThreshold = (byte)(previouslyPressed ? 90 : 145);
        return binding.Trim() switch
        {
            "LeftTrigger" => snap.LeftTrigger >= trigThreshold,
            "RightTrigger" => snap.RightTrigger >= trigThreshold,
            "RightStickLeft" => snap.RightX <= -axisThreshold,
            "RightStickRight" => snap.RightX >= axisThreshold,
            "RightStickUp" => snap.RightY >= axisThreshold,
            "RightStickDown" => snap.RightY <= -axisThreshold,
            "LeftThumb" => (snap.RawButtons & XINPUT_GAMEPAD_LEFT_THUMB) != 0,
            "RightThumb" => (snap.RawButtons & XINPUT_GAMEPAD_RIGHT_THUMB) != 0,
            "LeftShoulder" => (snap.RawButtons & XINPUT_GAMEPAD_LEFT_SHOULDER) != 0,
            "RightShoulder" => (snap.RawButtons & XINPUT_GAMEPAD_RIGHT_SHOULDER) != 0,
            "Back" => (snap.RawButtons & XINPUT_GAMEPAD_BACK) != 0,
            "Start" => (snap.RawButtons & XINPUT_GAMEPAD_START) != 0,
            "A" => (snap.RawButtons & XINPUT_GAMEPAD_A) != 0,
            "B" => (snap.RawButtons & XINPUT_GAMEPAD_B) != 0,
            "X" => (snap.RawButtons & XINPUT_GAMEPAD_X) != 0,
            "Y" => (snap.RawButtons & XINPUT_GAMEPAD_Y) != 0,
            _ => false,
        };
    }

    /// <summary>
    /// Reads XInput player 0 state and returns active-high STORM_KEY_* button bits.
    /// </summary>
    public uint PollButtonMask(out float thumbX, out float thumbY)
    {
        var snap = PollController(0);
        thumbX = snap.LeftX;
        thumbY = snap.LeftY;
        return snap.ButtonMask;
    }

    public void SetRumble(float intensity0To1, uint controllerIndex = 0)
    {
        if (_xInputSetState == null) return;
        ushort motor = (ushort)Math.Clamp((int)(Math.Clamp(intensity0To1, 0f, 1f) * 65535f), 0, 65535);
        if (controllerIndex == 0 && motor == _lastMotor) return;
        if (controllerIndex == 0) _lastMotor = motor;

        var vib = new XINPUT_VIBRATION
        {
            wLeftMotorSpeed = motor,
            wRightMotorSpeed = (ushort)(motor * 3 / 4)
        };
        _xInputSetState(controllerIndex, &vib);
    }

    public void StopRumble() => SetRumble(0f, 0);
}
