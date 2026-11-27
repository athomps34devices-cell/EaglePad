package org.nerdssociety.eaglepad.backend.lwjgl2;

import java.util.ArrayList;
import java.util.List;

import org.lwjgl.input.Controllers;
import org.lwjgl.input.Controller;

import org.nerdssociety.eaglepad.controller.ControllerAxis;
import org.nerdssociety.eaglepad.controller.ControllerBackend;
import org.nerdssociety.eaglepad.controller.ControllerButton;
import org.nerdssociety.eaglepad.controller.ControllerState;
import org.nerdssociety.eaglepad.controller.ControllerType;

public final class Lwjgl2ControllerBackend implements ControllerBackend {
    private boolean initialized;

    @Override
    public String getName() {
        return "LWJGL 2";
    }

    @Override
    public void initialize() throws Exception {
        if (initialized) {
            return;
        }

        if (!Controllers.isCreated()) {
            Controllers.create();
        }

        initialized = true;
    }

    @Override
    public List<org.nerdssociety.eaglepad.controller.Controller> poll() {
        List<org.nerdssociety.eaglepad.controller.Controller> result =
            new ArrayList<>();

        if (!initialized) {
            return result;
        }

        Controllers.poll();

        for (int i = 0; i < Controllers.getControllerCount(); i++) {
            Controller device = Controllers.getController(i);

            if (device == null) {
                continue;
            }

            result.add(new org.nerdssociety.eaglepad.controller.Controller(
                device.getIndex(),
                device.getName(),
                identifyType(device.getName()),
                readState(device)
            ));
        }

        return result;
    }

    private ControllerState readState(Controller device) {
        long buttons = 0L;

        buttons = setButton(buttons, device, ControllerButton.FACE_SOUTH, 0);
        buttons = setButton(buttons, device, ControllerButton.FACE_EAST, 1);
        buttons = setButton(buttons, device, ControllerButton.FACE_WEST, 2);
        buttons = setButton(buttons, device, ControllerButton.FACE_NORTH, 3);
        buttons = setButton(buttons, device, ControllerButton.LEFT_BUMPER, 4);
        buttons = setButton(buttons, device, ControllerButton.RIGHT_BUMPER, 5);
        buttons = setButton(buttons, device, ControllerButton.BACK, 6);
        buttons = setButton(buttons, device, ControllerButton.START, 7);
        buttons = setButton(buttons, device, ControllerButton.LEFT_STICK, 8);
        buttons = setButton(buttons, device, ControllerButton.RIGHT_STICK, 9);

        if (device.getPovY() > 0.5f) {
            buttons |= 1L << ControllerButton.DPAD_UP.ordinal();
        }
        if (device.getPovY() < -0.5f) {
            buttons |= 1L << ControllerButton.DPAD_DOWN.ordinal();
        }
        if (device.getPovX() < -0.5f) {
            buttons |= 1L << ControllerButton.DPAD_LEFT.ordinal();
        }
        if (device.getPovX() > 0.5f) {
            buttons |= 1L << ControllerButton.DPAD_RIGHT.ordinal();
        }

        float[] axes = new float[ControllerAxis.values().length];

        axes[ControllerAxis.LEFT_STICK_X.ordinal()] =
            getAxis(device, 0);

        axes[ControllerAxis.LEFT_STICK_Y.ordinal()] =
            -getAxis(device, 1);

        axes[ControllerAxis.RIGHT_STICK_X.ordinal()] =
            getAxis(device, 2);

        axes[ControllerAxis.RIGHT_STICK_Y.ordinal()] =
            -getAxis(device, 3);

        axes[ControllerAxis.LEFT_TRIGGER.ordinal()] =
            normalizeTrigger(getAxis(device, 4));

        axes[ControllerAxis.RIGHT_TRIGGER.ordinal()] =
            normalizeTrigger(getAxis(device, 5));

        return new ControllerState(buttons, axes);
    }

    private long setButton(
        long mask,
        Controller device,
        ControllerButton button,
        int index
    ) {
        if (index < device.getButtonCount()
            && device.isButtonPressed(index)) {
            return mask | (1L << button.ordinal());
        }

        return mask;
    }

    private float getAxis(Controller device, int index) {
        if (index >= device.getAxisCount()) {
            return 0.0f;
        }

        float value = device.getAxisValue(index);

        if (Float.isNaN(value) || Float.isInfinite(value)) {
            return 0.0f;
        }

        return Math.max(-1.0f, Math.min(1.0f, value));
    }

    private float normalizeTrigger(float value) {
        return Math.max(0.0f, Math.min(1.0f, (value + 1.0f) / 2.0f));
    }

    private ControllerType identifyType(String name) {
        if (name == null) {
            return ControllerType.OTHER;
        }

        String value = name.toLowerCase();

        if (value.contains("switch pro")) {
            return ControllerType.SWITCH_PRO;
        }

        if (value.contains("joy-con") && value.contains("left")) {
            return ControllerType.JOYCON_LEFT;
        }

        if (value.contains("joy-con") && value.contains("right")) {
            return ControllerType.JOYCON_RIGHT;
        }

        if (value.contains("xbox")) {
            return ControllerType.XBOX;
        }

        if (value.contains("playstation")
            || value.contains("dualshock")
            || value.contains("dualsense")
            || value.contains("ps3")
            || value.contains("ps4")
            || value.contains("ps5")) {
            return ControllerType.PLAYSTATION;
        }

        return ControllerType.GENERIC;
    }

    @Override
    public void shutdown() throws Exception {
        if (!initialized) {
            return;
        }

        initialized = false;

        if (Controllers.isCreated()) {
            Controllers.destroy();
        }
    }
}