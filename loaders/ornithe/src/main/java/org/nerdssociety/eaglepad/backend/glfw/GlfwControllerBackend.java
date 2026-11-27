package org.nerdssociety.eaglepad.backend.glfw;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;

import org.lwjgl.glfw.GLFW;

import org.nerdssociety.eaglepad.controller.Controller;
import org.nerdssociety.eaglepad.controller.ControllerAxis;
import org.nerdssociety.eaglepad.controller.ControllerBackend;
import org.nerdssociety.eaglepad.controller.ControllerButton;
import org.nerdssociety.eaglepad.controller.ControllerState;
import org.nerdssociety.eaglepad.controller.ControllerType;

public final class GlfwControllerBackend implements ControllerBackend {
    private boolean initialized;

    @Override
    public String getName() {
        return "GLFW joystick";
    }

    @Override
    public void initialize() {
        initialized = true;
    }

    @Override
    public List<Controller> poll() {
        List<Controller> controllers = new ArrayList<>();

        if (!initialized) {
            return controllers;
        }

        for (int joystick = GLFW.GLFW_JOYSTICK_1;
             joystick <= GLFW.GLFW_JOYSTICK_LAST;
             joystick++) {
            if (!GLFW.glfwJoystickPresent(joystick)) {
                continue;
            }

            String name = GLFW.glfwGetJoystickName(joystick);
            FloatBuffer axes = GLFW.glfwGetJoystickAxes(joystick);
            ByteBuffer buttons = GLFW.glfwGetJoystickButtons(joystick);

            controllers.add(new Controller(
                joystick,
                name,
                identifyType(name),
                readState(axes, buttons)
            ));
        }

        return controllers;
    }

    private ControllerState readState(FloatBuffer sourceAxes, ByteBuffer sourceButtons) {
        long pressedButtons = 0L;

        pressedButtons = setButton(pressedButtons, sourceButtons, ControllerButton.FACE_SOUTH, 0);
        pressedButtons = setButton(pressedButtons, sourceButtons, ControllerButton.FACE_EAST, 1);
        pressedButtons = setButton(pressedButtons, sourceButtons, ControllerButton.FACE_WEST, 2);
        pressedButtons = setButton(pressedButtons, sourceButtons, ControllerButton.FACE_NORTH, 3);
        pressedButtons = setButton(pressedButtons, sourceButtons, ControllerButton.LEFT_BUMPER, 4);
        pressedButtons = setButton(pressedButtons, sourceButtons, ControllerButton.RIGHT_BUMPER, 5);
        pressedButtons = setButton(pressedButtons, sourceButtons, ControllerButton.BACK, 6);
        pressedButtons = setButton(pressedButtons, sourceButtons, ControllerButton.START, 7);
        pressedButtons = setButton(pressedButtons, sourceButtons, ControllerButton.LEFT_STICK, 8);
        pressedButtons = setButton(pressedButtons, sourceButtons, ControllerButton.RIGHT_STICK, 9);
        pressedButtons = setButton(pressedButtons, sourceButtons, ControllerButton.DPAD_UP, 10);
        pressedButtons = setButton(pressedButtons, sourceButtons, ControllerButton.DPAD_DOWN, 11);
        pressedButtons = setButton(pressedButtons, sourceButtons, ControllerButton.DPAD_LEFT, 12);
        pressedButtons = setButton(pressedButtons, sourceButtons, ControllerButton.DPAD_RIGHT, 13);

        float[] axes = new float[ControllerAxis.values().length];
        axes[ControllerAxis.LEFT_STICK_X.ordinal()] = getAxis(sourceAxes, 0);
        axes[ControllerAxis.LEFT_STICK_Y.ordinal()] = -getAxis(sourceAxes, 1);
        axes[ControllerAxis.RIGHT_STICK_X.ordinal()] = getAxis(sourceAxes, 2);
        axes[ControllerAxis.RIGHT_STICK_Y.ordinal()] = -getAxis(sourceAxes, 3);
        axes[ControllerAxis.LEFT_TRIGGER.ordinal()] = normalizeTrigger(getAxis(sourceAxes, 4));
        axes[ControllerAxis.RIGHT_TRIGGER.ordinal()] = normalizeTrigger(getAxis(sourceAxes, 5));

        return new ControllerState(pressedButtons, axes);
    }

    private long setButton(
        long mask,
        ByteBuffer buttons,
        ControllerButton button,
        int index
    ) {
        if (buttons != null && index < buttons.limit()
            && buttons.get(index) == GLFW.GLFW_PRESS) {
            return mask | (1L << button.ordinal());
        }

        return mask;
    }

    private float getAxis(FloatBuffer axes, int index) {
        if (axes == null || index >= axes.limit()) {
            return 0.0f;
        }

        float value = axes.get(index);
        if (Float.isNaN(value) || Float.isInfinite(value)) {
            return 0.0f;
        }

        return Math.max(-1.0f, Math.min(1.0f, value));
    }

    private float normalizeTrigger(float value) {
        if (value >= 0.0f) {
            return Math.min(1.0f, value);
        }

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
    public void shutdown() {
        initialized = false;
    }
}
