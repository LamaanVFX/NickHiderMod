package org.polyfrost.nickhider;

import net.fabricmc.api.ClientModInitializer;
import org.polyfrost.nickhider.config.NickHiderConfig;
import org.polyfrost.nickhider.config.RemapListVisualizer;
import org.polyfrost.nickhider.util.ClientAccess;
import org.polyfrost.nickhider.util.HypixelNickCapture;
import org.polyfrost.nickhider.util.NameRewriter;
import org.polyfrost.nickhider.util.SkinPolicy;
import org.polyfrost.oneconfig.api.event.v1.EventManager;
import org.polyfrost.oneconfig.api.event.v1.events.TickEvent;

/** OneClient/Ornithe client entrypoint. */
public final class NickHider implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Force registration before OneConfig collects the custom paired-row setting.
        RemapListVisualizer.ensureRegistered();
        NickHiderConfig.INSTANCE.preload();
        NickHiderConfig.migrateLegacyRemaps();

        // OneConfig posts this once per game tick. Refreshes are rate-limited to one second,
        // and no roster or skin work is performed from a render callback.
        EventManager.register(TickEvent.End.class, () -> {
            ClientAccess.refreshIfDue();
            HypixelNickCapture.tick();
            NameRewriter.refresh();
            SkinPolicy.tick();
        });
    }
}
