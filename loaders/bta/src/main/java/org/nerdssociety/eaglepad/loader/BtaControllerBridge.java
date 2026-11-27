package org.nerdssociety.eaglepad.loader;

import org.nerdssociety.eaglepad.controller.ControllerManager;
import org.nerdssociety.eaglepad.integration.ControllerInputSink;
import org.nerdssociety.eaglepad.integration.ControllerIntegration;

public final class BtaControllerBridge extends ControllerIntegration {
    public BtaControllerBridge(ControllerManager manager, ControllerInputSink inputSink) {
        super(manager, inputSink);
    }
}
