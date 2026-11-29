package com.krolasyon.nightdebt.client;

import com.krolasyon.nightdebt.net.Msg;
import net.minecraft.client.Minecraft;

public final class ClientNet {
    private ClientNet() {}

    public static void handle(Msg m) {
        Minecraft mc = Minecraft.getInstance();
        switch (m.type) {
            case "ending" -> { CutScreen.release(); mc.setScreen(new EndingScreen(m.s("id"), m.i("seen"))); }
            case "cut" -> mc.setScreen(new CutScreen(m.s("id"), m.d("x"), m.d("y"), m.d("z"), m.f("yaw")));
            case "cut_end" -> CutScreen.release();
            case "choice" -> mc.setScreen(new ChoiceScreen(m.s("id"), m.i("secs")));
            case "obj" -> StoryHud.obj(m.s("key"), m.s("a"));
            case "say" -> StoryHud.say(m.s("key"));
            case "shake" -> StoryHud.shake(m.i("ticks"));
            case "scare" -> StoryHud.scare(m.i("ticks"));
            case "passout" -> StoryHud.passout(m.i("ticks"));
            case "dawn" -> StoryHud.dawn(m.i("secs"));
            case "act" -> StoryHud.act(m.i("n"));
            case "title" -> StoryHud.title(m.s("t"), m.s("s"), m.s("a"));
            case "goal" -> StoryHud.goal(m.b("on"), m.i("x"), m.i("y"), m.i("z"));
            case "debt" -> {
                int before = ClientState.debt;
                ClientState.debt = m.i("debt");
                ClientState.wake = m.f("wake");
                ClientState.act = m.i("act");
                ClientState.on = m.b("on");
                if (ClientState.debt > before && before >= 0) NightClient.debtRose();
            }
            default -> {}
        }
    }
}
