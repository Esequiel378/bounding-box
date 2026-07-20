package com.bbox;

import com.bbox.net.StructureBoxesPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@Mod(BoundingBoxMod.MODID)
public class BoundingBoxMod {

    public static final String MODID = "bbox";

    public BoundingBoxMod(IEventBus modBus, ModContainer modContainer) {
        modBus.addListener(this::registerPayloads);
        // Marker block IDs are configurable; drop the resolved cache on any (re)load.
        modBus.addListener((net.neoforged.fml.event.config.ModConfigEvent event) ->
                com.bbox.server.ThroughputTracker.invalidateMarkers());
        modContainer.registerConfig(ModConfig.Type.SERVER, Config.SERVER_SPEC);
        modContainer.registerConfig(ModConfig.Type.CLIENT, Config.CLIENT_SPEC);

        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            // In-game config menu (the "Config" button on the Mods list). Client-only
            // class, referenced only in this guarded branch so the server never links it.
            modContainer.registerExtensionPoint(
                    net.neoforged.neoforge.client.gui.IConfigScreenFactory.class,
                    net.neoforged.neoforge.client.gui.ConfigurationScreen::new);
        }
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        // optional() => non-modded clients can still connect to the server.
        PayloadRegistrar registrar = event.registrar("1").optional();

        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            // Real handler only on the client. Referencing the client class is safe
            // here because this branch never executes (and never links) on a server.
            registrar.playToClient(
                    StructureBoxesPayload.TYPE,
                    StructureBoxesPayload.STREAM_CODEC,
                    com.bbox.client.ClientPayloadHandler::handle);
            registrar.playToClient(
                    com.bbox.net.ThroughputPayload.TYPE,
                    com.bbox.net.ThroughputPayload.STREAM_CODEC,
                    com.bbox.client.ClientPayloadHandler::handleThroughput);
        } else {
            // The server must still register the channel so it is allowed to SEND.
            // It never receives these payloads, so the handlers are no-ops.
            registrar.playToClient(
                    StructureBoxesPayload.TYPE,
                    StructureBoxesPayload.STREAM_CODEC,
                    (payload, context) -> {});
            registrar.playToClient(
                    com.bbox.net.ThroughputPayload.TYPE,
                    com.bbox.net.ThroughputPayload.STREAM_CODEC,
                    (payload, context) -> {});
        }
    }
}
