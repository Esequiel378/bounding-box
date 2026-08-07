package com.bbox.client;

import com.bbox.BoundingBoxMod;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * Client-only keybinds, grouped under this mod's own category (registered via
 * RegisterKeyMappingsEvent). All rebindable in Options -> Controls.
 */
public final class Keybinds {

    /** Own category so the binds don't sit under "Miscellaneous". Label: key.category.bbox.overlays */
    public static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath(BoundingBoxMod.MODID, "overlays"));

    public static final KeyMapping TOGGLE_BOXES = new KeyMapping(
            "key.bbox.toggle_boxes", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, CATEGORY);

    public static final KeyMapping TOGGLE_SPHERE = new KeyMapping(
            "key.bbox.toggle_sphere", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, CATEGORY);

    public static final KeyMapping LOCK_SPHERE = new KeyMapping(
            "key.bbox.lock_sphere", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_BRACKET, CATEGORY);

    public static final KeyMapping TOGGLE_LIGHT = new KeyMapping(
            "key.bbox.toggle_light", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F7, CATEGORY);

    public static final KeyMapping TOGGLE_SPAWNER = new KeyMapping(
            "key.bbox.toggle_spawner", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, CATEGORY);

    public static final KeyMapping TOGGLE_BEACON = new KeyMapping(
            "key.bbox.toggle_beacon", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY);

    /** Toggle sphere easy-place mode (then right-click places onto the shell). */
    public static final KeyMapping TOGGLE_SPHERE_PLACE = new KeyMapping(
            "key.bbox.toggle_sphere_place", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY);

    public static final KeyMapping OPEN_CONFIG = new KeyMapping(
            "key.bbox.open_config", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F6, CATEGORY);

    private Keybinds() {}
}
