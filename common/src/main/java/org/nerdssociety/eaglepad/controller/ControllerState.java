package org.nerdssociety.eaglepad.controller;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

public final class ControllerState {
    private static final int AXIS_COUNT = ControllerAxis.values().length;
    private static final ControllerState NEUTRAL = new ControllerState(0L, new float[AXIS_COUNT]);

    private final long pressedButtons;
    private final float[] axes;

    public ControllerState(long pressedButtons, float[] axes) {
        if (axes == null || axes.length != AXIS_COUNT) {
            throw new IllegalArgumentException("Exactly " + AXIS_COUNT + " axis values are required.");
        }

        this.pressedButtons = pressedButtons;
        this.axes = axes.clone();

        for (int i = 0; i < this.axes.length; i++) {
            float value = this.axes[i];
            if (Float.isNaN(value) || Float.isInfinite(value)) {
                value = 0.0f;
            }
            this.axes[i] = Math.max(-1.0f, Math.min(1.0f, value));
        }
    }

    public static ControllerState neutral() {
        return NEUTRAL;
    }

    public boolean isButtonPressed(ControllerButton button) {
        if (button == null) {
            return false;
        }
        return (pressedButtons & (1L << button.ordinal())) != 0L;
    }

    public float getAxisValue(ControllerAxis axis) {
        if (axis == null) {
            return 0.0f;
        }
        return axes[axis.ordinal()];
    }

    public Set<ControllerButton> getPressedButtons() {
        EnumSet<ControllerButton> result = EnumSet.noneOf(ControllerButton.class);
        for (ControllerButton button : ControllerButton.values()) {
            if (isButtonPressed(button)) {
                result.add(button);
            }
        }
        return result;
    }

    public float[] getAxisValues() {
        return axes.clone();
    }

    public long getButtonMask() {
        return pressedButtons;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) return true;
        if (!(object instanceof ControllerState)) return false;
        ControllerState other = (ControllerState) object;
        return pressedButtons == other.pressedButtons && Arrays.equals(axes, other.axes);
    }

    @Override
    public int hashCode() {
        return 31 * Long.valueOf(pressedButtons).hashCode() + Arrays.hashCode(axes);
    }
}
