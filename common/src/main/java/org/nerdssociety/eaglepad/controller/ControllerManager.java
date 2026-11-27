package org.nerdssociety.eaglepad.controller;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ControllerManager {
    private final ControllerBackend backend;
    private final ControllerListener listener;
    private final Map<Integer, Controller> controllers = new LinkedHashMap<>();
    private boolean initialized;

    public ControllerManager(ControllerBackend backend) {
        this(backend, null);
    }

    public ControllerManager(ControllerBackend backend, ControllerListener listener) {
        if (backend == null) {
            throw new IllegalArgumentException("A controller backend is required.");
        }
        this.backend = backend;
        this.listener = listener == null ? new ControllerListener() { } : listener;
    }

    public synchronized void initialize() throws Exception {
        if (initialized) {
            return;
        }
        backend.initialize();
        initialized = true;
        refresh();
    }

    public synchronized void tick() throws Exception {
        if (initialized) {
            refresh();
        }
    }

    private void refresh() throws Exception {
        List<Controller> detected = backend.poll();
        if (detected == null) {
            detected = Collections.emptyList();
        }

        Map<Integer, Controller> next = new LinkedHashMap<>();
        for (Controller controller : detected) {
            if (controller == null) {
                continue;
            }
            Controller previous = controllers.get(controller.getInstanceId());
            next.put(controller.getInstanceId(), controller);
            if (previous == null) {
                listener.onControllerConnected(controller);
            } else if (!previous.getState().equals(controller.getState())) {
                listener.onControllerUpdated(previous, controller);
            }
        }

        for (Map.Entry<Integer, Controller> entry : controllers.entrySet()) {
            if (!next.containsKey(entry.getKey())) {
                listener.onControllerDisconnected(entry.getValue());
            }
        }

        controllers.clear();
        controllers.putAll(next);
    }

    public synchronized Map<Integer, Controller> getControllers() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(controllers));
    }

    public synchronized Controller getController(int instanceId) {
        return controllers.get(instanceId);
    }

    public synchronized boolean isInitialized() {
        return initialized;
    }

    public String getBackendName() {
        return backend.getName();
    }

    public synchronized void shutdown() throws Exception {
        if (!initialized) {
            return;
        }
        initialized = false;
        controllers.clear();
        backend.shutdown();
    }
}
