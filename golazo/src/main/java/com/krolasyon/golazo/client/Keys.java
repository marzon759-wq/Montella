package com.krolasyon.golazo.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

final class Keys {
    private static final String CAT = "key.categories.golazo";
    /** keys that mean something only on the pitch, so they may share a button with the block world's keys */
    private static final IKeyConflictContext MATCH = new IKeyConflictContext() {
        @Override public boolean isActive() { return Director.active(); }
        @Override public boolean conflicts(IKeyConflictContext o) { return o == this; }
    };
    static final KeyMapping MENU = new KeyMapping("key.golazo.menu", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, CAT);
    static final KeyMapping PASS = mouse("pass", GLFW.GLFW_MOUSE_BUTTON_RIGHT), SHOOT = mouse("shoot", GLFW.GLFW_MOUSE_BUTTON_LEFT), LOB = key("lob", GLFW.GLFW_KEY_SPACE), THROUGH = key("through", GLFW.GLFW_KEY_E),
            SWITCH = key("switch", GLFW.GLFW_KEY_Q), SKILL = key("skill", GLFW.GLFW_KEY_F), SPRINT = key("sprint", GLFW.GLFW_KEY_LEFT_SHIFT), FINESSE = key("finesse", GLFW.GLFW_KEY_LEFT_CONTROL), CAMERA = key("camera", GLFW.GLFW_KEY_C);
    /** in the order of the button numbers of a match */
    static final KeyMapping[] KICKS = {PASS, SHOOT, LOB, THROUGH};
    static final KeyMapping[] ALL = {MENU, PASS, SHOOT, LOB, THROUGH, SWITCH, SKILL, SPRINT, FINESSE, CAMERA};

    private Keys() {}
    private static KeyMapping key(String n, int k) { return new KeyMapping("key.golazo." + n, MATCH, InputConstants.Type.KEYSYM, k, CAT); }
    private static KeyMapping mouse(String n, int k) { return new KeyMapping("key.golazo." + n, MATCH, InputConstants.Type.MOUSE, k, CAT); }
}
