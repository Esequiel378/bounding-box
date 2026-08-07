package com.bbox.client;

import com.bbox.BoundingBoxMod;
import com.mojang.brigadier.Command;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;

/** Client-only: registers the keybind category + keys, and the /bbox-settings command. */
@EventBusSubscriber(modid = BoundingBoxMod.MODID, value = Dist.CLIENT)
public final class ClientModEvents {

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(Keybinds.CATEGORY);
        event.register(Keybinds.TOGGLE_BOXES);
        event.register(Keybinds.TOGGLE_SPHERE);
        event.register(Keybinds.LOCK_SPHERE);
        event.register(Keybinds.TOGGLE_LIGHT);
        event.register(Keybinds.TOGGLE_SPAWNER);
        event.register(Keybinds.TOGGLE_BEACON);
        event.register(Keybinds.TOGGLE_SPHERE_PLACE);
        event.register(Keybinds.OPEN_CONFIG);
    }

    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("bbox-settings").executes(ctx -> {
                    // Defer to the client thread; opening a screen mid-command is unsafe.
                    Minecraft.getInstance().execute(ClientModEvents::openConfigScreen);
                    return Command.SINGLE_SUCCESS;
                }));
    }

    /** Opens the in-game config screen (shared by the F6 keybind and /bbox-settings). */
    public static void openConfigScreen() {
        Minecraft mc = Minecraft.getInstance();
        ModList.get().getModContainerById(BoundingBoxMod.MODID).ifPresent(container ->
                mc.setScreen(new ConfigurationScreen(container, mc.screen)));
    }

    private ClientModEvents() {}
}
