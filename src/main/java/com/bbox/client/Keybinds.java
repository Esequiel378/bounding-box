package com.bbox.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

/** Client-only. The toggle key (default: B), filed under the vanilla "Misc" category. */
public final class Keybinds {

    public static final KeyMapping TOGGLE = new KeyMapping(
            "key.bbox.toggle",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            KeyMapping.Category.MISC);

    private Keybinds() {}
}
