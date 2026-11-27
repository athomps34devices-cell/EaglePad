package org.nerdssociety.eaglepad.loader;

import org.nerdssociety.eaglepad.controller.ControllerManager;
import org.nerdssociety.eaglepad.integration.ControllerInputSink;
import org.nerdssociety.eaglepad.integration.ControllerIntegration;

public final class NilLoaderControllerBridge extends ControllerIntegration {
    public NilLoaderControllerBridge(ControllerManager manager, ControllerInputSink inputSink) {
        super(manager, inputSink);
    }
}
