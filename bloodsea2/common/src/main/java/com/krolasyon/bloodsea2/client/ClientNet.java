package com.krolasyon.bloodsea2.client;

import com.krolasyon.bloodsea2.net.Msg;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

public final class ClientNet {
    private ClientNet() {}

    public static void handle(Msg m) {
        Minecraft mc = Minecraft.getInstance();
        switch (m.type) {
            case "ending" -> { StoryHud.fadeT = -1; mc.setScreen(new EndingScreen(m.s("id"), m.i("seen"))); }
            case "fade" -> StoryHud.fade(m.i("rgb"), m.i("in"), m.i("hold"), m.i("out"));
            case "obj" -> StoryHud.obj(m.s("key"), m.s("a"));
            case "goal" -> StoryHud.goal(m.b("on"), m.i("x"), m.i("y"), m.i("z"));
            case "say" -> StoryHud.say(m.s("key"));
            case "card" -> StoryHud.card(m.s("key"));
            case "shake" -> StoryHud.shake(m.i("ticks"));
            case "scare" -> StoryHud.scare(m.i("ticks"));
            case "title" -> StoryHud.title(m.s("t"), m.s("s"), m.s("a"));
            case "radio" -> ClientState.radio = Math.max(ClientState.radio, m.i("ticks"));
            case "oil" -> StoryHud.toast(I18n.get("hud.bs2.oil", m.s("who"), m.i("n")));
            case "bar" -> { if (mc.gui != null) mc.gui.setOverlayMessage(Component.translatable(m.s("key"), (Object[]) m.s("a").split("\\|")), false); }
            case "blood" -> { ClientState.blood = m.f("v"); ClientState.on = m.b("on"); }
            case "bloodup" -> StoryHud.bloodUp(m.i("stage"));
            case "whisper" -> StoryHud.whisper();
            case "heart" -> StoryHud.heart(m.f("d"));
            case "tide" -> StoryHud.tide();
            case "call" -> StoryHud.call(m.s("name"));
            case "beams" -> { ClientState.beams = m.i("mask"); ClientState.cross = m.b("cross"); }
            case "lamp" -> ClientState.LAMPS[Math.max(0, Math.min(3, m.i("i")))] = new int[]{m.i("x"), m.i("y"), m.i("z")};
            case "eyewarn" -> ClientState.eyeWarn = m.i("ticks");
            case "eye" -> WatcherClient.open(m.i("ticks"));
            case "marked" -> ClientState.marked = m.b("on");
            case "flare" -> ClientState.flare = m.i("ticks");
            case "omen" -> OmenClient.handle(m.s("kind"), m.i("ticks"));
            default -> {}
        }
    }
}
