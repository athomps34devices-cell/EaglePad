package org.nerdssociety.eaglepad.config;

import org.nerdssociety.eaglepad.controller.ControllerButton;

public class ButtonMapping {

    private ControllerButton button;
    private ControllerAction action;

    public ButtonMapping(ControllerButton button, ControllerAction action) {
        if (button == null || action == null) {
            throw new IllegalArgumentException("Button and action cannot be null.");
        }

        this.button = button;
        this.action = action;
    }

    public ControllerButton getButton() {
        return button;
    }

    public ControllerAction getAction() {
        return action;
    }

    public void setAction(ControllerAction action) {
        if (action == null) {
            throw new IllegalArgumentException("Action cannot be null.");
        }

        this.action = action;
    }
}