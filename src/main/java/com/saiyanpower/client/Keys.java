package com.saiyanpower.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class Keys {
    private static final String CAT = "key.categories.saiyanpower";

    public static final KeyMapping MENU = new KeyMapping("key.saiyanpower.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_U, CAT);
    public static final KeyMapping SSJ = new KeyMapping("key.saiyanpower.ssj", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, CAT);
    public static final KeyMapping KAIOKEN = new KeyMapping("key.saiyanpower.kaioken", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, CAT);
    public static final KeyMapping KAMEHAMEHA = new KeyMapping("key.saiyanpower.kamehameha", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CAT);
    public static final KeyMapping KI_BLAST = new KeyMapping("key.saiyanpower.ki_blast", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, CAT);
    public static final KeyMapping GENKIDAMA = new KeyMapping("key.saiyanpower.genkidama", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_P, CAT);

    private Keys() {}
}
