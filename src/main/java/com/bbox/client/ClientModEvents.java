package com.bbox.client;

import com.bbox.BoundingBoxMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

/** Client-only: registers the keybind. NeoForge auto-routes RegisterKeyMappingsEvent to the mod bus. */
@EventBusSubscriber(modid = BoundingBoxMod.MODID, value = Dist.CLIENT)
public final class ClientModEvents {

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(Keybinds.TOGGLE);
    }

    private ClientModEvents() {}
}
