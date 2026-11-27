package org.nerdssociety.eaglepad.controller;

public final class Controller {
    private final int instanceId;
    private final String name;
    private final ControllerType type;
    private final ControllerState state;

    public Controller(int instanceId, String name, ControllerType type, ControllerState state) {
        this.instanceId = instanceId;
        this.name = name == null || name.trim().isEmpty() ? "Unknown Controller" : name;
        this.type = type == null ? ControllerType.OTHER : type;
        this.state = state == null ? ControllerState.neutral() : state;
    }

    public Controller(int instanceId, String name, ControllerType type) {
        this(instanceId, name, type, ControllerState.neutral());
    }

    public int getInstanceId() {
        return instanceId;
    }

    public String getName() {
        return name;
    }

    public ControllerType getType() {
        return type;
    }

    public ControllerState getState() {
        return state;
    }

    public Controller withState(ControllerState newState) {
        return new Controller(instanceId, name, type, newState);
    }
}
