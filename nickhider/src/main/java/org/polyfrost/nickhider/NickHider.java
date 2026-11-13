package org.polyfrost.nickhider;

import net.fabricmc.api.ClientModInitializer;
import org.polyfrost.nickhider.config.NickHiderConfig;

/** OneClient/Ornithe client entrypoint. */
public final class NickHider implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        NickHiderConfig.INSTANCE.preload();
    }
}
