package com.bbox;

import com.bbox.net.PlaceBlockPayload;
import com.bbox.net.StructureBoxesPayload;
import com.bbox.server.ServerPayloadHandler;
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
        } else {
            // The server must still register the channel so it is allowed to SEND.
            // It never receives this payload, so the handler is a no-op.
            registrar.playToClient(
                    StructureBoxesPayload.TYPE,
                    StructureBoxesPayload.STREAM_CODEC,
                    (payload, context) -> {});
        }

        // Client -> server: place a block at a sphere-shell cell. The real handler runs on
        // whichever side hosts the world (dedicated OR the client's integrated server), and
        // ServerPayloadHandler only references common classes, so it links safely on both.
        // Registering it here also lets the client SEND the payload.
        registrar.playToServer(
                PlaceBlockPayload.TYPE,
                PlaceBlockPayload.STREAM_CODEC,
                ServerPayloadHandler::handlePlace);
    }
}
