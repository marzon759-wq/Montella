package com.krolasyon.golazo.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.loading.FMLPaths;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWGamepadState;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/** A game controller (Xbox, PlayStation, Switch Pro and whatever else GLFW knows): read every frame, so that a quick tap is never missed. */
final class Pad {
    enum Layout { FC, PES, OFF }

    private static final int A = GLFW.GLFW_GAMEPAD_BUTTON_A, B = GLFW.GLFW_GAMEPAD_BUTTON_B, X = GLFW.GLFW_GAMEPAD_BUTTON_X, Y = GLFW.GLFW_GAMEPAD_BUTTON_Y, LB = GLFW.GLFW_GAMEPAD_BUTTON_LEFT_BUMPER, RB = GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER,
            BACK = GLFW.GLFW_GAMEPAD_BUTTON_BACK, START = GLFW.GLFW_GAMEPAD_BUTTON_START, UP = GLFW.GLFW_GAMEPAD_BUTTON_DPAD_UP, RIGHT = GLFW.GLFW_GAMEPAD_BUTTON_DPAD_RIGHT, DOWN = GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN, LEFT = GLFW.GLFW_GAMEPAD_BUTTON_DPAD_LEFT;
    static Layout layout = Layout.FC;
    /** the controller was touched after the keyboard: the hints speak of its buttons */
    static boolean inUse;
    private static int id = -1, look; private static String name = ""; private static boolean sony, nintendo;
    private static final boolean[] down = new boolean[15], tapped = new boolean[15];
    private static float lx, ly, rx, ry, lt, rt;
    private static boolean flicked, flick; private static float fx, fy;
    private static int menuDir = -1; private static long menuNext;
    private static GLFWGamepadState state;
    /** development only: a pretended controller, six axes and fifteen buttons */
    static float[] fakeAxes; static boolean[] fakeButtons;

    private Pad() {}

    static boolean on() { return layout != Layout.OFF && (id >= 0 || fakeAxes != null); }
    static String title() { return fakeAxes != null ? "Test" : name; }

    /** every frame, on the render thread */
    static void frame(Minecraft mc) {
        if (layout == Layout.OFF) { clear(); return; }
        float[] ax = fakeAxes; boolean[] bt = fakeButtons;
        if (ax == null) {
            if (state == null) state = GLFWGamepadState.create();
            if (id < 0 || !GLFW.glfwJoystickIsGamepad(id)) {
                if (id >= 0) { id = -1; inUse = false; clear(); }
                if (look-- > 0) return;
                look = 60;
                for (int i = 0; i <= GLFW.GLFW_JOYSTICK_LAST; i++) if (GLFW.glfwJoystickIsGamepad(i)) {
                    id = i; String n = GLFW.glfwGetGamepadName(i); name = n == null ? "" : n; n = name.toLowerCase(Locale.ROOT);
                    sony = n.contains("ps3") || n.contains("ps4") || n.contains("ps5") || n.contains("playstation") || n.contains("dualshock") || n.contains("dualsense") || n.contains("sony"); nintendo = n.contains("switch") || n.contains("nintendo") || n.contains("joy-con");
                    break;
                }
                if (id < 0) return;
            }
            if (!GLFW.glfwGetGamepadState(id, state)) return;
            ax = new float[6]; bt = new boolean[15];
            for (int i = 0; i < 6; i++) ax[i] = state.axes(i);
            for (int i = 0; i < 15; i++) bt[i] = state.buttons(i) == GLFW.GLFW_PRESS;
        }
        if (!mc.isWindowActive() && fakeAxes == null) { clear(); return; }
        float[] l = stick(ax[0], ax[1]), r = stick(ax[2], ax[3]);
        lx = l[0]; ly = l[1]; rx = r[0]; ry = r[1]; lt = (ax[4] + 1) / 2; rt = (ax[5] + 1) / 2;
        boolean any = Math.hypot(lx, ly) > .3 || Math.hypot(rx, ry) > .3;
        for (int i = 0; i < 15; i++) { if (bt[i] && !down[i]) { tapped[i] = true; any = true; } down[i] = bt[i]; }
        if (any) inUse = true;
        // a trick is a flick of the right stick
        double q = Math.hypot(rx, ry);
        if (q > .7 && !flick) { flick = flicked = true; fx = rx; fy = ry; } else if (q < .35) flick = false;
        if (take(GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_THUMB)) { flicked = true; fx = fy = 0; }
        if (mc.screen instanceof MenuScreen s) menu(s);
        else if (mc.screen == null && mc.player != null) { if (take(START)) ClientSetup.openMenu(); }
        else for (int i = 0; i < 15; i++) tapped[i] = false;
    }

    private static void clear() { for (int i = 0; i < 15; i++) down[i] = tapped[i] = false; lx = ly = rx = ry = lt = rt = 0; flick = flicked = false; }

    /** a round dead zone, and the rest of the way stretched over it */
    private static float[] stick(float x, float y) {
        double l = Math.hypot(x, y), k = l < .16 ? 0 : Math.min(1, (l - .16) / .78) / l;
        return new float[]{(float) (x * k), (float) (y * k)};
    }
    private static boolean take(int b) { boolean t = tapped[b]; tapped[b] = false; return t; }

    // ------------------------------------------------------------------ menus: the arrows, enter and escape of the keyboard

    private static void menu(MenuScreen s) {
        int d = down[UP] || ly < -.6 ? GLFW.GLFW_KEY_UP : down[DOWN] || ly > .6 ? GLFW.GLFW_KEY_DOWN : down[LEFT] || lx < -.6 ? GLFW.GLFW_KEY_LEFT : down[RIGHT] || lx > .6 ? GLFW.GLFW_KEY_RIGHT : -1;
        long t = System.currentTimeMillis();
        if (d >= 0 && (d != menuDir || t > menuNext)) { menuNext = t + (d != menuDir ? 380 : 130); s.keyPressed(d, 0, 0); }
        menuDir = d;
        boolean ok = take(A), no = take(B), go = take(START), l = take(LB), r = take(RB);
        if (l) s.padPick(-1); if (r) s.padPick(1);
        if (ok) s.keyPressed(GLFW.GLFW_KEY_ENTER, 0, 0); else if (go) s.padStart(); else if (no) s.onClose();
        for (int i = 0; i < 15; i++) tapped[i] = false;
        flicked = false;
    }

    // ------------------------------------------------------------------ the match, once a tick

    static float moveX() { return on() ? lx : 0; }
    static float moveY() { return on() ? ly : 0; }
    static boolean sprint() { return on() && rt > .3f; }
    static boolean finesse() { return on() && down[RB]; }
    /** the other four tricks */
    static boolean second() { return on() && (lt > .3f || down[RB]); }
    /** the button of a kick, in the order of the button numbers of a match */
    private static int kick(int i) { return switch (i) { case 0 -> A; case 1 -> layout == Layout.PES ? X : B; case 2 -> layout == Layout.PES ? B : X; default -> Y; }; }
    static boolean kickDown(int i) { return on() && down[kick(i)]; }
    static boolean kickTap(int i) { return take(kick(i)) && on(); }
    static boolean switchTap() { return take(LB) && on(); }
    static boolean cameraTap() { return take(BACK) && on(); }
    static int styleTap() { int d = (take(RIGHT) || take(DOWN) ? 1 : 0) - (take(LEFT) || take(UP) ? 1 : 0); return on() ? d : 0; }
    /** where the right stick was flicked to since the last time, or null */
    static float[] trick() { if (!flicked) return null; flicked = false; return new float[]{fx, fy}; }

    // ------------------------------------------------------------------ names for the hints

    private static String face(int b) {
        if (sony) return b == A ? "✕" : b == B ? "○" : b == X ? "□" : "△";
        if (nintendo) return b == A ? "B" : b == B ? "A" : b == X ? "Y" : "X";
        return b == A ? "A" : b == B ? "B" : b == X ? "X" : "Y";
    }
    static String kickName(int i) { return face(kick(i)); }
    static String sprintName() { return sony ? "R2" : nintendo ? "ZR" : "RT"; }
    static String finesseName() { return sony ? "R1" : nintendo ? "R" : "RB"; }
    static String secondName() { return sony ? "L2" : nintendo ? "ZL" : "LT"; }
    static String switchName() { return sony ? "L1" : nintendo ? "L" : "LB"; }

    // ------------------------------------------------------------------ what is remembered between games

    private static Path file() { return FMLPaths.CONFIGDIR.get().resolve("golazo-client.txt"); }
    static void load() {
        try { if (Files.exists(file())) for (String s : Files.readAllLines(file())) { String[] q = s.split("="); if (q.length < 2) continue; if (q[0].equals("pad")) layout = Layout.valueOf(q[1].trim()); if (q[0].equals("view")) Director.view = Director.View.valueOf(q[1].trim()); } }
        catch (Exception e) { com.krolasyon.golazo.Golazo.LOG.warn("GOLAZO: settings could not be read", e); }
    }
    static void save() {
        try { Files.write(file(), List.of("pad=" + layout, "view=" + Director.view)); }
        catch (Exception e) { com.krolasyon.golazo.Golazo.LOG.warn("GOLAZO: settings could not be written", e); }
    }
}
