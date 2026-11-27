package org.nerdssociety.eaglepad.controller;

import java.util.List;

public interface ControllerBackend {
    String getName();

    void initialize() throws Exception;

    List<Controller> poll() throws Exception;

    void shutdown() throws Exception;
}
