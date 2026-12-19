package de.paul3409.atmosphere.client;

import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

public final class AtmosphereKeyMappings {
    public static final KeyMapping HUD = new KeyMapping(
            "key.atmosphere.hud", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories.atmosphere");
    public static final KeyMapping RADAR = new KeyMapping(
            "key.atmosphere.radar", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.atmosphere");
    public static final KeyMapping SETTINGS = new KeyMapping(
            "key.atmosphere.settings", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, "key.categories.atmosphere");

    private AtmosphereKeyMappings() {}
}
