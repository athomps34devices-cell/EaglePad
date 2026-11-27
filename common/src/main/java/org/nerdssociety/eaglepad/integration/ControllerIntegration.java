package org.nerdssociety.eaglepad.integration;

import java.util.Collections;
import org.nerdssociety.eaglepad.controller.ControllerManager;

/** Lifecycle-neutral bridge shared by loader-specific client adapters. */
public class ControllerIntegration {
    private final ControllerManager manager;
    private final ControllerInputSink inputSink;
    private boolean started;

    public ControllerIntegration(ControllerManager manager, ControllerInputSink inputSink) {
        if (manager == null) throw new IllegalArgumentException("ControllerManager is required.");
        this.manager = manager;
        this.inputSink = inputSink;
    }

    public synchronized void start() throws Exception {
        if (started) return;
        manager.initialize();
        started = true;
        publish();
    }

    public synchronized void tick() throws Exception {
        if (!started) return;
        manager.tick();
        publish();
    }

    private void publish() {
        if (inputSink != null) inputSink.applyControllers(manager.getControllers());
    }

    public synchronized void stop() throws Exception {
        if (!started) return;
        started = false;
        try {
            manager.shutdown();
        } finally {
            if (inputSink != null) inputSink.applyControllers(Collections.<Integer, org.nerdssociety.eaglepad.controller.Controller>emptyMap());
        }
    }

    public synchronized boolean isStarted() { return started; }
    public ControllerManager getManager() { return manager; }
}
