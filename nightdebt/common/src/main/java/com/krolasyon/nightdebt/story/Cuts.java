package com.krolasyon.nightdebt.story;

import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

import static com.krolasyon.nightdebt.story.Cut.v;

/**
 * Every cutscene. Each has its own frame, chosen by the server when it starts it: x to the left, y up, z ahead.
 * The village square (houses at (+-12, +-12)); the ground in front of the pillar's door (z points away from the
 * pillar, Ilmen stands at z = 2); a crack's centre (z points away from where the player stood); the Vault's floor
 * (Ilmen by the lantern at z = 3, the way in at z = -11); a bed's head (z points past the headboard).
 */
public final class Cuts {
    public static final Map<String, Cut> ALL = new HashMap<>();

    private static Cut cut(String id) {
        Cut c = new Cut(id);
        ALL.put(id, c);
        return c;
    }

    static {
        // ============================================================== prologue: the stripped village, at dusk
        cut("prologue")
                .at(0, s -> s.time(10200, 12300, 600))
                // down out of the sky onto the empty houses
                .shot(110, v(-34, 26, 30), v(0, 2, 0), v(-20, 12, 16), v(0, 2, -4), 55, 60)
                // inside a house: the beds, wool torn off
                .shot(150, v(10.4, 2.3, -10.2), v(14, 0.5, -11), v(10.8, 2.0, -11.6), v(14, 0.35, -11.2), 62, 52)
                // out into the square
                .shot(100, v(5, 1.75, 4), v(-4, 1.6, -3), v(2, 1.7, 0), v(-8, 1.9, -9), 62, 60)
                // the wall
                .shot(100, v(-1, 1.8, -7), v(-8, 1.9, -11.5), v(-3.5, 1.8, -9.5), v(-8, 1.9, -11.5), 55, 46)
                .shot(150, v(-4.6, 1.85, -10.6), v(-8, 2.0, -11.5), v(-5.2, 1.9, -10.9), v(-8, 2.0, -11.5), 42, 36)
                .at(380, s -> { s.scrawl(); s.sound("scrawl", 1.5f, 1f); s.shake(8); })
                .from(20).line("pro.1").pause(20).line("pro.2").line("pro.3").pause(10).line("pro.4").line("pro.5")
                .len(612);

        // ============================================================== the first morning: the pillar comes up
        cut("pillar")
                .shot(120, v(0, 1.7, -4), v(0, 3, 20), v(0, 1.75, -2), v(0, 4, 30), 62, 60)
                .shot(180, v(0, 2, -2), v(0, 20, 130), v(0, 2.5, 0), v(0, 48, 130), 60, 26)
                .at(125, Story.Session::raisePillar)
                .hold(50, v(0, 2.5, 0), v(0, 50, 130))
                .at(302, s -> { s.sound("count", 1.4f, 0.9f); s.shake(14); })
                .shot(110, v(0, 2.1, 0.2), v(0, 1.6, -6), v(0, 2.05, 0.1), v(0.4, 1.6, -6), 72, 70)
                .say(10, "pil.1").say(200, "pil.2").say(302, "pil.3").say(352, "pil.4")
                .len(462);

        // ============================================================== after the journals: what the Sealers did
        cut("sealers")
                .shot(165, v(-50, 25, 60), v(0, 30, -5), v(-20, 18, 70), v(0, 42, -5), 55, 55)
                .shot(140, v(6, 1.5, 6), v(0, 10, -5), v(4, 1.6, 4), v(0, 80, -5), 70, 52)
                .hold(170, v(4, 1.6, 4), v(0, 80, -5))
                .black(305, 480)
                .at(310, s -> s.sound("whisper", 1f, 0.7f))
                .from(10).line("sea.1").pause(4).line("sea.2").pause(6).line("sea.3")
                .len(482);

        // ============================================================== the first Crack Shadow, at noon
        cut("crack")
                .at(0, s -> s.time(6000, 6000, 1))
                .shot(155, v(-3, 3, -24), v(0, 2, 0), v(-2, 2.5, -15), v(0, 2, 0), 60, 50)
                .shot(160, v(2, 1.8, -6), v(0, 1.5, 6), v(1, 1.7, -3), v(0, 1.6, 6), 70, 70)
                .shot(175, v(-6, 2, -14), v(0, 3, 0), v(-7, 2.4, -16), v(0, 3, 0), 58, 58)
                .at(160, s -> s.ink(0, 1.5, 0, 60, 4))
                .from(10).line("cr.1").line("cr.2").pause(6).line("cr.3")
                .len(492);

        // ============================================================== the Keeper, at the foot of the pillar
        cut("keeper")
                .at(0, s -> { s.ilmen(0, 0, 2, 0); s.time(6000, 12900, 1500); })
                .at(30, s -> s.anim("ilmen", "talk"))
                .shot(150, v(8, 3, 22), v(0, 3, 0), v(5, 2.6, 14), v(0, 2.2, 2), 55, 55)
                .shot(60, v(0.9, 2.5, 6.0), v(0, 2.4, 2), v(0.7, 2.5, 5.2), v(0, 2.4, 2), 50, 48)
                .at(215, s -> s.act("ilmen", "raise_lantern"))
                .shot(150, v(-2.5, 2.2, 7), v(0, 2.1, 2), v(-2.2, 2.2, 6.4), v(0, 2.2, 2), 58, 56)
                .at(300, s -> s.anim("ilmen", "talk"))
                .shot(140, v(2, 2.2, 8), v(0, 2.2, 2), v(1.5, 2.2, 7), v(0, 2.3, 2), 55, 52)
                .shot(120, v(0, 2.45, 4.6), v(0, 2.4, 2), v(0, 2.45, 3.6), v(0, 2.4, 2), 45, 34)
                .shot(100, v(3, 1.2, 6), v(0, 60, -5), v(2.6, 1.2, 5.5), v(0, 90, -5), 72, 66)
                .at(725, s -> s.act("ilmen", "point"))
                .shot(180, v(-6, 2, 4), v(0, 2, 1), v(-5, 2.1, 5), v(0, 2.1, 1.5), 58, 54)
                .at(900, s -> s.anim("ilmen", "talk"))
                .shot(170, v(0.8, 2.4, 5), v(0, 2.4, 2), v(0.6, 2.4, 4.6), v(0, 2.4, 2), 48, 44)
                .shot(140, v(0, 2.2, 3.5), v(0, 2, 40), v(0, 2.2, 4), v(1, 2, 40), 52, 48)
                .shot(150, v(-1.5, 0.8, 4.5), v(0, 2.4, 2), v(-1.2, 0.9, 4.2), v(0, 2.5, 2), 62, 60)
                .at(1220, s -> s.anim("ilmen", "seal"))
                .at(1360, s -> s.anim("ilmen", "talk"))
                .shot(170, v(0, 2.5, 4.4), v(0, 2.45, 2), v(0, 2.5, 3.9), v(0, 2.45, 2), 42, 36)
                .from(30).line("kp.1").line("kp.2").line("kp.3").line("kp.4").line("kp.5").line("kp.6").line("kp.7")
                .line("kp.8").line("kp.9").line("kp.10").line("kp.11")
                .ask("believe")
                .len(1530);

        // ============================================================== you lie down, and it is there
        cut("bedhead")
                .hold(60, v(0, 0.35, -0.5), v(0, 3, -0.2))
                .at(0, s -> s.see(180))
                .at(55, s -> { s.spawn("sleepless", 0, -0.56, 1.4, 180); s.anim("sleepless", "lean_over"); })
                .shot(25, v(0, 0.35, -0.5), v(0, 3, -0.2), v(0, 0.3, -0.45), v(0, 2.4, 1.1), 72, 64)
                .hold(80, v(0, 0.3, -0.45), v(0, 2.4, 1.1))
                .at(70, s -> { s.sound("sleepless_sting", 2f, 0.8f); s.shake(16); s.scare(8); })
                .say(76, "bh.1")
                .black(135, 170)
                .len(168);

        // ============================================================== dawn: the key
        cut("key")
                .at(0, s -> s.ilmen(0, 0, 2, 0))
                .at(20, s -> s.anim("ilmen", "talk"))
                .shot(150, v(4, 2.4, 9), v(0, 2.2, 2), v(3, 2.3, 7), v(0, 2.2, 2), 55, 52)
                .at(160, s -> s.act("ilmen", "point"))
                .shot(170, v(-1.2, 1.9, 5.2), v(-0.4, 1.7, 2.4), v(-1.0, 1.85, 4.6), v(-0.4, 1.7, 2.4), 52, 46)
                .at(320, s -> s.anim("ilmen", "talk"))
                .shot(150, v(-3, 2.2, 7), v(0, 2.2, 2), v(-2.6, 2.2, 6.5), v(0, 2.2, 2), 56, 54)
                .shot(76, v(1, 2.4, 5), v(0, 2.4, 2), v(0.8, 2.4, 4.7), v(0, 2.4, 2), 48, 46)
                .at(560, s -> s.act("ilmen", "bow"))
                .shot(154, v(6, 3, 12), v(0, 3, 0), v(5, 3.5, 13), v(0, 6, 0), 58, 60)
                .at(620, s -> s.give(new ItemStack(com.krolasyon.nightdebt.registry.ModItems.VAULT_KEY.get())))
                .from(20).line("key.1").line("key.2").line("key.3").line("key.4").line("key.5")
                .len(700);

        // ============================================================== down into the Vault
        cut("vault")
                .at(0, s -> s.ilmen(0, 0, 3, 180))
                .shot(150, v(-30, 14, -30), v(0, -5, 0), v(-22, 10, 10), v(0, -4, 0), 60, 60)
                .at(150, s -> s.anim("ilmen", "talk"))
                .shot(160, v(3, 2.4, -2), v(0, 2.2, 3), v(2, 2.3, -1), v(0, 2.2, 3), 55, 50)
                .at(160, s -> s.sound("toll", 1.5f, 0.6f))
                .from(30).line("va.1").line("va.2")
                .len(312);

        // ============================================================== the last night is paid
        cut("final")
                .at(0, s -> { s.ilmen(0, 0, 3, 180); s.anim("ilmen", "talk"); })
                .shot(170, v(2.5, 2.3, -1.5), v(0, 2.3, 3), v(2.2, 2.3, -1.0), v(0, 2.3, 3), 55, 52)
                .shot(145, v(0.6, 2.5, 1.2), v(0, 2.4, 3), v(0.5, 2.5, 1.5), v(0, 2.4, 3), 46, 42)
                .at(330, s -> s.act("ilmen", "raise_lantern"))
                .shot(145, v(-3, 3, 0), v(0, 2.4, 0), v(-2.5, 2.8, 0.5), v(0, 2.4, 0), 58, 55)
                .at(460, s -> s.anim("ilmen", "talk"))
                .shot(130, v(0, 1, -8), v(0, 3, 3), v(0, 1.2, -7), v(0, 3, 3), 60, 58)
                .from(20).line("fin.1").line("fin.2").line("fin.3").line("fin.4")
                .ask("end")
                .len(590);

        // ============================================================== endings
        cut("dawn_end")
                .at(0, s -> s.ilmen(0, 0, 3, 180))
                .at(20, s -> s.anim("ilmen", "die"))
                .shot(200, v(2, 1.8, -1.5), v(0, 1.4, 3), v(1.6, 1.6, -1.0), v(0, 1.0, 3), 55, 50)
                .shot(200, v(0, 4, -6), v(0, 1, 3), v(0, 12, -4), v(0, 1, 3), 60, 70)
                .at(260, s -> { s.motes(0, 1, 3, 60); s.sound("seal", 2f, 0.6f); })
                .at(300, s -> s.motes(0, 2, 0, 80))
                .white(300)
                .say(120, "dw.1").say(234, "dw.2")
                .len(400);

        cut("keeper_end")
                .at(0, s -> { s.ilmen(0, 0, 3, 180); s.anim("ilmen", "talk"); })
                .at(30, s -> s.act("ilmen", "bow"))
                .shot(160, v(1.5, 2.2, -1), v(0, 2, 3), v(1.2, 2.1, -0.6), v(0, 2, 3), 52, 48)
                .at(160, s -> { s.puff(0, 1.2, 3, 40); s.gone("ilmen"); s.sound("whisper", 1.2f, 0.6f); })
                .shot(170, v(0, 2, -3), v(0, 2, 6), v(0, 1.9, -2.2), v(0, 1.8, 6), 58, 52)
                .say(20, "ke.1").say(90, "ke.2").say(200, "ke.3")
                .black(290, 340)
                .len(332);

        cut("sleep_end")
                .shot(150, v(1.5, 2.2, -1.8), v(0, 0, -0.6), v(1.1, 1.8, -1.4), v(0, 0, -0.6), 55, 48)
                .hold(80, v(1.1, 1.8, -1.4), v(0, 0, -0.6))
                .say(20, "ls.1").say(175, "ls.2")
                .at(175, s -> s.sound("count", 1.4f, 0.9f))
                .black(150, 240)
                .len(232);
    }

    private Cuts() {}
}
