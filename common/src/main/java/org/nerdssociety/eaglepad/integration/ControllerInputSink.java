package org.nerdssociety.eaglepad.integration;

import java.util.Map;
import org.nerdssociety.eaglepad.controller.Controller;

/** Receives controller snapshots so a game adapter can translate them into game input. */
public interface ControllerInputSink {
    void applyControllers(Map<Integer, Controller> controllers);
}
