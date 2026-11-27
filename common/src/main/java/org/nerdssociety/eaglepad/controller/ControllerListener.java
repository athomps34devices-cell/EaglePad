package org.nerdssociety.eaglepad.controller;

public interface ControllerListener {
    default void onControllerConnected(Controller controller) {
    }

    default void onControllerDisconnected(Controller controller) {
    }

    default void onControllerUpdated(Controller previous, Controller current) {
    }
}
