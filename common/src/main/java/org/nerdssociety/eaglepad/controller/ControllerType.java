package org.nerdssociety.eaglepad.controller;

public enum ControllerType {
    SWITCH_PRO("Nintendo Switch Pro Controller"),
    JOYCON_LEFT("Nintendo Switch Left Joy-Con"),
    JOYCON_RIGHT("Nintendo Switch Right Joy-Con"),
    JOYCON_PAIR("Nintendo Switch Joy-Con Pair"),
    XBOX("Xbox Controller"),
    PLAYSTATION("PlayStation Controller"),
    GENERIC("Generic Gamepad"),
    OTHER("Other Controller");

    private final String displayName;

    ControllerType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
