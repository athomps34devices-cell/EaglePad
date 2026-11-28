package org.nerdssociety.eaglepad.config;

import java.util.EnumMap;
import java.util.Map;

import org.nerdssociety.eaglepad.controller.ControllerAxis;
import org.nerdssociety.eaglepad.controller.ControllerButton;

public class ControllerConfig {

    private final Map<ControllerButton, ControllerAction> mappings =
            new EnumMap<>(ControllerButton.class);

    private final Map<ControllerAxis, Float> sensitivities =
            new EnumMap<>(ControllerAxis.class);

    private final Map<ControllerAxis, Float> deadZones =
            new EnumMap<>(ControllerAxis.class);

    private final Map<ControllerAxis, Boolean> invertedAxes =
            new EnumMap<>(ControllerAxis.class);

    public ControllerConfig() {
        initializeDefaults();
    }

    private void initializeDefaults() {
        mappings.clear();
        sensitivities.clear();
        deadZones.clear();
        invertedAxes.clear();

        mappings.put(ControllerButton.FACE_SOUTH, ControllerAction.JUMP);
        mappings.put(ControllerButton.FACE_EAST, ControllerAction.USE);
        mappings.put(ControllerButton.FACE_WEST, ControllerAction.SNEAK);
        mappings.put(ControllerButton.FACE_NORTH, ControllerAction.INVENTORY);

        mappings.put(ControllerButton.LEFT_BUMPER, ControllerAction.SWAP_HANDS);
        mappings.put(ControllerButton.RIGHT_BUMPER, ControllerAction.ATTACK);

        mappings.put(ControllerButton.START, ControllerAction.PAUSE);

        for (ControllerAxis axis : ControllerAxis.values()) {
            sensitivities.put(axis, 1.0f);
            deadZones.put(axis, 0.15f);
            invertedAxes.put(axis, false);
        }
    }

    public void resetToDefaults() {
        initializeDefaults();
    }

    public ControllerAction getAction(ControllerButton button) {
        return mappings.get(button);
    }

    public void setMapping(ControllerButton button, ControllerAction action) {
        if (button == null || action == null) {
            throw new IllegalArgumentException("Button and action cannot be null.");
        }

        mappings.put(button, action);
    }

    public float getSensitivity(ControllerAxis axis) {
        return sensitivities.get(axis);
    }

    public void setSensitivity(ControllerAxis axis, float sensitivity) {
        if (axis == null || sensitivity < 0.0f || sensitivity > 2.0f) {
            throw new IllegalArgumentException("Sensitivity must be between 0.0 and 2.0.");
        }

        sensitivities.put(axis, sensitivity);
    }

    public float getDeadZone(ControllerAxis axis) {
        return deadZones.get(axis);
    }

    public void setDeadZone(ControllerAxis axis, float deadZone) {
        if (axis == null || deadZone < 0.0f || deadZone >= 1.0f) {
            throw new IllegalArgumentException("Dead zone must be between 0.0 and 1.0.");
        }

        deadZones.put(axis, deadZone);
    }

    public boolean isAxisInverted(ControllerAxis axis) {
        return invertedAxes.get(axis);
    }

    public void setAxisInverted(ControllerAxis axis, boolean inverted) {
        if (axis == null) {
            throw new IllegalArgumentException("Axis cannot be null.");
        }

        invertedAxes.put(axis, inverted);
    }

    public Map<ControllerButton, ControllerAction> getMappings() {
        return new EnumMap<>(mappings);
    }
}