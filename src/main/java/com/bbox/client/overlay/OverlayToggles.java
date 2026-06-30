package com.bbox.client.overlay;

import com.bbox.Config;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Bridges a keybind to a persisted CLIENT config flag so the hotkey and the in-game
 * config screen share one source of truth.
 */
public final class OverlayToggles {

    public static void flip(ModConfigSpec.BooleanValue value) {
        // set() throws if the config isn't loaded yet (e.g. pressed at the title screen).
        if (!Config.CLIENT_SPEC.isLoaded()) {
            return;
        }
        value.set(!value.get());
        value.save();
    }

    private OverlayToggles() {}
}
