import java.io.File;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.nerdssociety.eaglepad.backend.lwjgl2.Lwjgl2ControllerBackend;
import org.nerdssociety.eaglepad.controller.ControllerManager;
import org.nerdssociety.eaglepad.integration.ControllerIntegration;

import com.mumfrey.liteloader.InitCompleteListener;
import com.mumfrey.liteloader.ShutdownListener;
import com.mumfrey.liteloader.Tickable;
import com.mumfrey.liteloader.core.LiteLoader;

public final class LiteModEaglePad
    implements InitCompleteListener, Tickable, ShutdownListener {

    private static final Logger LOGGER = Logger.getLogger("EaglePad");

    private ControllerIntegration integration;

    @Override
    public String getName() {
        return "EaglePad";
    }

    @Override
    public String getVersion() {
        return "v1.0-pre-1";
    }

    @Override
    public void init(File configPath) {
    }

    @Override
    public void upgradeSettings(
        String version,
        File configPath,
        File oldConfigPath
    ) {
    }

    @Override
    public void onInitCompleted(bib minecraft, LiteLoader loader) {
        if (integration != null) {
            return;
        }

        ControllerManager manager =
            new ControllerManager(new Lwjgl2ControllerBackend());

        integration = new ControllerIntegration(manager, null);

        try {
            integration.start();
            LOGGER.info("LiteLoader integration started.");
        } catch (Exception exception) {
            LOGGER.log(
                Level.SEVERE,
                "Controller initialization failed.",
                exception
            );
            integration = null;
        }
    }

    @Override
    public void onTick(
        bib minecraft,
        float partialTicks,
        boolean inGame,
        boolean clock
    ) {
        if (integration == null) {
            return;
        }

        try {
            integration.tick();
        } catch (Exception exception) {
            LOGGER.log(
                Level.WARNING,
                "Controller polling failed.",
                exception
            );
        }
    }

    @Override
    public void onShutDown() {
        if (integration == null) {
            return;
        }

        try {
            integration.stop();
            LOGGER.info("LiteLoader integration stopped.");
        } catch (Exception exception) {
            LOGGER.log(
                Level.SEVERE,
                "Controller shutdown failed.",
                exception
            );
        } finally {
            integration = null;
        }
    }
}