package org.nerdssociety.eaglepad.backend.sdl;

import org.lwjgl.sdl.SDLGamepad;
import org.lwjgl.sdl.SDLInit;
import org.lwjgl.sdl.SDLStdinc;
import org.nerdssociety.eaglepad.controller.Controller;
import org.nerdssociety.eaglepad.controller.ControllerAxis;
import org.nerdssociety.eaglepad.controller.ControllerBackend;
import org.nerdssociety.eaglepad.controller.ControllerButton;
import org.nerdssociety.eaglepad.controller.ControllerState;
import org.nerdssociety.eaglepad.controller.ControllerType;

import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class SdlControllerBackend implements ControllerBackend {
    private static final int SCAN_INTERVAL_POLLS = 20;

    private static final int BUTTON_SOUTH = SDLGamepad.SDL_GAMEPAD_BUTTON_SOUTH;
    private static final int BUTTON_EAST = SDLGamepad.SDL_GAMEPAD_BUTTON_EAST;
    private static final int BUTTON_WEST = SDLGamepad.SDL_GAMEPAD_BUTTON_WEST;
    private static final int BUTTON_NORTH = SDLGamepad.SDL_GAMEPAD_BUTTON_NORTH;
    private static final int BUTTON_BACK = SDLGamepad.SDL_GAMEPAD_BUTTON_BACK;
    private static final int BUTTON_GUIDE = SDLGamepad.SDL_GAMEPAD_BUTTON_GUIDE;
    private static final int BUTTON_START = SDLGamepad.SDL_GAMEPAD_BUTTON_START;
    private static final int BUTTON_LEFT_STICK = SDLGamepad.SDL_GAMEPAD_BUTTON_LEFT_STICK;
    private static final int BUTTON_RIGHT_STICK = SDLGamepad.SDL_GAMEPAD_BUTTON_RIGHT_STICK;
    private static final int BUTTON_LEFT_BUMPER = SDLGamepad.SDL_GAMEPAD_BUTTON_LEFT_SHOULDER;
    private static final int BUTTON_RIGHT_BUMPER = SDLGamepad.SDL_GAMEPAD_BUTTON_RIGHT_SHOULDER;
    private static final int BUTTON_DPAD_UP = SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_UP;
    private static final int BUTTON_DPAD_DOWN = SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_DOWN;
    private static final int BUTTON_DPAD_LEFT = SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_LEFT;
    private static final int BUTTON_DPAD_RIGHT = SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_RIGHT;

    private static final int AXIS_LEFT_X = SDLGamepad.SDL_GAMEPAD_AXIS_LEFTX;
    private static final int AXIS_LEFT_Y = SDLGamepad.SDL_GAMEPAD_AXIS_LEFTY;
    private static final int AXIS_RIGHT_X = SDLGamepad.SDL_GAMEPAD_AXIS_RIGHTX;
    private static final int AXIS_RIGHT_Y = SDLGamepad.SDL_GAMEPAD_AXIS_RIGHTY;
    private static final int AXIS_LEFT_TRIGGER = SDLGamepad.SDL_GAMEPAD_AXIS_LEFT_TRIGGER;
    private static final int AXIS_RIGHT_TRIGGER = SDLGamepad.SDL_GAMEPAD_AXIS_RIGHT_TRIGGER;

    private final Map<Integer, Long> openGamepads = new LinkedHashMap<>();
    private final Map<Integer, String> names = new LinkedHashMap<>();
    private final Map<Integer, ControllerType> types = new LinkedHashMap<>();

    private boolean initialized;
    private boolean ownsGamepadSubsystem;
    private int pollsSinceScan;

    @Override
    public String getName() {
        return "SDL3";
    }

    @Override
    public void initialize() {
        if (initialized) {
            return;
        }

        int activeSubsystems = SDLInit.SDL_WasInit(SDLInit.SDL_INIT_GAMEPAD);
        if ((activeSubsystems & SDLInit.SDL_INIT_GAMEPAD) == 0) {
            if (!SDLInit.SDL_InitSubSystem(SDLInit.SDL_INIT_GAMEPAD)) {
                throw new IllegalStateException("SDL3 could not initialize its Gamepad subsystem.");
            }
            ownsGamepadSubsystem = true;
        }

        initialized = true;
        try {
            scanDevices();
        } catch (RuntimeException | Error exception) {
            shutdown();
            throw exception;
        }
    }

    @Override
    public List<Controller> poll() {
        if (!initialized) {
            return new ArrayList<>();
        }

        if (!SDLGamepad.SDL_GamepadEventsEnabled()) {
            SDLGamepad.SDL_UpdateGamepads();
        }

        pollsSinceScan++;
        if (pollsSinceScan >= SCAN_INTERVAL_POLLS) {
            pollsSinceScan = 0;
            scanDevices();
        }

        List<Controller> result = new ArrayList<>();
        for (Map.Entry<Integer, Long> entry : openGamepads.entrySet()) {
            int instanceId = entry.getKey();
            long gamepad = entry.getValue();
            if (!SDLGamepad.SDL_GamepadConnected(gamepad)) {
                continue;
            }

            result.add(new Controller(
                instanceId,
                names.get(instanceId),
                types.get(instanceId),
                readState(gamepad)
            ));
        }
        return result;
    }

    private void scanDevices() {
        IntBuffer gamepadIds = null;
        try {
            gamepadIds = SDLGamepad.SDL_GetGamepads();
            if (gamepadIds == null) {
                return;
            }

            Set<Integer> connectedIds = new HashSet<>();
            for (int i = gamepadIds.position(); i < gamepadIds.limit(); i++) {
                int instanceId = gamepadIds.get(i);
                connectedIds.add(instanceId);

                if (openGamepads.containsKey(instanceId)) {
                    continue;
                }

                long gamepad = SDLGamepad.SDL_OpenGamepad(instanceId);
                if (gamepad == 0L) {
                    continue;
                }

                String name = SDLGamepad.SDL_GetGamepadNameForID(instanceId);
                if (name == null || name.trim().isEmpty()) {
                    name = "Unknown Controller";
                }

                int sdlType = SDLGamepad.SDL_GetGamepadTypeForID(instanceId);
                openGamepads.put(instanceId, gamepad);
                names.put(instanceId, name);
                types.put(instanceId, fromSdlType(sdlType));
            }

            List<Integer> disconnected = new ArrayList<>();
            for (Integer instanceId : openGamepads.keySet()) {
                if (!connectedIds.contains(instanceId)) {
                    disconnected.add(instanceId);
                }
            }

            for (Integer instanceId : disconnected) {
                closeGamepad(instanceId);
            }
        } finally {
            if (gamepadIds != null) {
                SDLStdinc.SDL_free(gamepadIds);
            }
        }
    }

    private ControllerState readState(long gamepad) {
        long buttons = 0L;
        buttons = setButton(buttons, ControllerButton.FACE_SOUTH, gamepad, BUTTON_SOUTH);
        buttons = setButton(buttons, ControllerButton.FACE_EAST, gamepad, BUTTON_EAST);
        buttons = setButton(buttons, ControllerButton.FACE_WEST, gamepad, BUTTON_WEST);
        buttons = setButton(buttons, ControllerButton.FACE_NORTH, gamepad, BUTTON_NORTH);
        buttons = setButton(buttons, ControllerButton.BACK, gamepad, BUTTON_BACK);
        buttons = setButton(buttons, ControllerButton.GUIDE, gamepad, BUTTON_GUIDE);
        buttons = setButton(buttons, ControllerButton.START, gamepad, BUTTON_START);
        buttons = setButton(buttons, ControllerButton.LEFT_STICK, gamepad, BUTTON_LEFT_STICK);
        buttons = setButton(buttons, ControllerButton.RIGHT_STICK, gamepad, BUTTON_RIGHT_STICK);
        buttons = setButton(buttons, ControllerButton.LEFT_BUMPER, gamepad, BUTTON_LEFT_BUMPER);
        buttons = setButton(buttons, ControllerButton.RIGHT_BUMPER, gamepad, BUTTON_RIGHT_BUMPER);
        buttons = setButton(buttons, ControllerButton.DPAD_UP, gamepad, BUTTON_DPAD_UP);
        buttons = setButton(buttons, ControllerButton.DPAD_DOWN, gamepad, BUTTON_DPAD_DOWN);
        buttons = setButton(buttons, ControllerButton.DPAD_LEFT, gamepad, BUTTON_DPAD_LEFT);
        buttons = setButton(buttons, ControllerButton.DPAD_RIGHT, gamepad, BUTTON_DPAD_RIGHT);

        float[] axes = new float[ControllerAxis.values().length];
        axes[ControllerAxis.LEFT_STICK_X.ordinal()] = normalizeSigned(SDLGamepad.SDL_GetGamepadAxis(gamepad, AXIS_LEFT_X));
        axes[ControllerAxis.LEFT_STICK_Y.ordinal()] = -normalizeSigned(SDLGamepad.SDL_GetGamepadAxis(gamepad, AXIS_LEFT_Y));
        axes[ControllerAxis.RIGHT_STICK_X.ordinal()] = normalizeSigned(SDLGamepad.SDL_GetGamepadAxis(gamepad, AXIS_RIGHT_X));
        axes[ControllerAxis.RIGHT_STICK_Y.ordinal()] = -normalizeSigned(SDLGamepad.SDL_GetGamepadAxis(gamepad, AXIS_RIGHT_Y));
        axes[ControllerAxis.LEFT_TRIGGER.ordinal()] = normalizeTrigger(SDLGamepad.SDL_GetGamepadAxis(gamepad, AXIS_LEFT_TRIGGER));
        axes[ControllerAxis.RIGHT_TRIGGER.ordinal()] = normalizeTrigger(SDLGamepad.SDL_GetGamepadAxis(gamepad, AXIS_RIGHT_TRIGGER));

        return new ControllerState(buttons, axes);
    }

    private long setButton(long mask, ControllerButton button, long gamepad, int sdlButton) {
        if (SDLGamepad.SDL_GetGamepadButton(gamepad, sdlButton)) {
            return mask | (1L << button.ordinal());
        }
        return mask;
    }

    private float normalizeSigned(short value) {
        return value < 0 ? value / 32768.0f : value / 32767.0f;
    }

    private float normalizeTrigger(short value) {
        return Math.max(0.0f, value / 32767.0f);
    }

    private ControllerType fromSdlType(int type) {
        if (type == SDLGamepad.SDL_GAMEPAD_TYPE_NINTENDO_SWITCH_PRO) {
            return ControllerType.SWITCH_PRO;
        }
        if (type == SDLGamepad.SDL_GAMEPAD_TYPE_NINTENDO_SWITCH_JOYCON_LEFT) {
            return ControllerType.JOYCON_LEFT;
        }
        if (type == SDLGamepad.SDL_GAMEPAD_TYPE_NINTENDO_SWITCH_JOYCON_RIGHT) {
            return ControllerType.JOYCON_RIGHT;
        }
        if (type == SDLGamepad.SDL_GAMEPAD_TYPE_NINTENDO_SWITCH_JOYCON_PAIR) {
            return ControllerType.JOYCON_PAIR;
        }
        if (type == SDLGamepad.SDL_GAMEPAD_TYPE_XBOX360 ||
            type == SDLGamepad.SDL_GAMEPAD_TYPE_XBOXONE) {
            return ControllerType.XBOX;
        }
        if (type == SDLGamepad.SDL_GAMEPAD_TYPE_PS3 ||
            type == SDLGamepad.SDL_GAMEPAD_TYPE_PS4 ||
            type == SDLGamepad.SDL_GAMEPAD_TYPE_PS5) {
            return ControllerType.PLAYSTATION;
        }
        return ControllerType.GENERIC;
    }

    private void closeGamepad(int instanceId) {
        Long gamepad = openGamepads.remove(instanceId);
        if (gamepad != null && gamepad != 0L) {
            SDLGamepad.SDL_CloseGamepad(gamepad);
        }
        names.remove(instanceId);
        types.remove(instanceId);
    }

    @Override
    public void shutdown() {
        try {
            for (Integer instanceId : new ArrayList<>(openGamepads.keySet())) {
                closeGamepad(instanceId);
            }
        } finally {
            if (ownsGamepadSubsystem) {
                SDLInit.SDL_QuitSubSystem(SDLInit.SDL_INIT_GAMEPAD);
            }

            ownsGamepadSubsystem = false;
            initialized = false;
            pollsSinceScan = 0;
        }
    }
}
