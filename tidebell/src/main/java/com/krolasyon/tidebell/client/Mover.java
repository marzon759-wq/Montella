package com.krolasyon.tidebell.client;

import com.krolasyon.tidebell.Tidebell;
import com.krolasyon.tidebell.entity.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.SoundType;

import java.util.*;

/** Per character: which animation is playing, how it blends, and the footsteps that go with it. */
public final class Mover {
    private static final Map<LivingEntity, Mover> ALL = new WeakHashMap<>();
    public static Mover of(LivingEntity e) { return ALL.computeIfAbsent(e, k -> new Mover()); }

    private Rig.Anim act; private float since, blendAt = -99; private String key = ""; private float run; private float lastPhase, lastT;
    private final float[][] pose = new float[Rig.N][3], from = new float[Rig.N][3], tmp = new float[Rig.N][3], loco = new float[Rig.N][3];
    public Float yaw;                                                      // the direction of a roll

    public void play(LivingEntity e, String name, float now) {
        for (int i = 0; i < Rig.N; i++) from[i] = pose[i].clone();
        from[Rig.SPIN] = new float[3]; from[Rig.FLIP] = new float[3];
        act = Rig.anim(name); since = now; blendAt = now; if (!name.equals("roll")) yaw = null;
    }
    public String playing() { return act == null ? "" : act.name(); }

    /** draws a character standing at the origin of the pose stack */
    public static void render(LivingEntity e, String rigName, boolean armed, boolean ready, PoseStack ps, MultiBufferSource buf, int light, float pt) {
        Mover m = of(e); Rig rig = Rig.get(rigName); float now = e.tickCount + pt; boolean hero = e instanceof Player, clock = e instanceof Clockwork, adm = rigName.equals("sarkac");
        if (e instanceof Puppet p && !p.animKey().equals(m.key)) { m.key = p.animKey(); m.play(e, m.key.split("#")[0], now); }
        if (m.act != null && m.act.mode().equals("once") && now - m.since > m.act.len()) { m.play(e, "none", now); m.act = null; }
        float sp = e.walkAnimation.speed(pt), ph = e.walkAnimation.position(pt) * 10.6f; m.run += ((e.isSprinting() ? 1 : 0) - m.run) * Math.min(1, Math.max(0, now - m.lastT) * .25f); m.lastT = now;
        String idle = hero ? (ready ? "guard" : "idle") : clock ? (adm ? "guard" : "clock_idle") : "idle";
        Rig.anim(idle).sample(now + e.getId() * 7, m.pose);
        float w = Mth.clamp(sp * 2.4f, 0, 1);
        if (w > .01f) { Rig.anim(hero ? "hero_walk" : clock && !adm ? "clock_walk" : "walk").sample(ph, m.loco); mix(m.pose, m.loco, w, 0); if (hero && m.run > .02f) { Rig.anim("hero_run").sample(ph * .82f, m.loco); mix(m.pose, m.loco, m.run * w, 0); } }
        if (m.act != null) {
            boolean upper = w > .35f && (m.act.name().equals("block") || m.act.name().equals("heal") || m.act.name().equals("hurt")); for (int i = 0; i < Rig.N; i++) m.tmp[i] = m.pose[i].clone();
            m.act.sample(m.act.mode().equals("hold") ? Math.min(now - m.since, m.act.len()) : now - m.since, m.tmp);
            for (int i = 0; i < Rig.N; i++) if (!upper || !(i >= Rig.LEGS && i <= Rig.TAIL + 2 || i == Rig.POS)) m.pose[i] = m.tmp[i].clone();
        }
        float b = Mth.clamp((now - m.blendAt) / 3f, 0, 1); if (b < 1) for (int i = 0; i < Rig.N; i++) for (int j = 0; j < 3; j++) if (i < Rig.SPIN) m.pose[i][j] = m.from[i][j] + (m.pose[i][j] - m.from[i][j]) * b;
        float[][] out = new float[Rig.N][]; for (int i = 0; i < Rig.N; i++) out[i] = m.pose[i].clone();
        float body = Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot), head = Mth.rotLerp(pt, e.yHeadRotO, e.yHeadRot);
        if (hero && !CutPlayer.active()) { if (m.act != null && !m.act.name().equals("dead")) body = head; if (m.yaw != null) body = m.yaw; if (m.act == null || !m.act.name().equals("roll")) { out[Rig.HEAD][1] += Mth.clamp(-Mth.wrapDegrees(head - body), -65, 65); out[Rig.HEAD][0] += Mth.clamp(-Mth.lerp(pt, e.xRotO, e.getXRot()), -40, 40) * .7f; } }
        if (StoryHud.speaking(rigName)) { float t = Math.abs(Mth.sin(now * 1.15f) * .7f + Mth.sin(now * .61f) * .5f); out[Rig.JAW][0] -= t * 13; out[Rig.HEAD][0] += Mth.sin(now * .23f) * 2.5f; }
        if (clock || adm) { boolean dead = e.deathTime > 0; out[Rig.KEY][2] += dead ? 0 : (float) Math.floor(now / 2) * 24; out[Rig.PEND][2] += dead ? 0 : Mth.sin(now * (adm ? .157f : .3f)) * 26; if (!dead && !adm && m.act == null) out[Rig.HEAD][1] += ((int) (now / 9) % 4 == 0) ? 12 : 0; }
        ps.pushPose(); ps.mulPose(Axis.YP.rotationDegrees(180 - body)); rig.draw(ps, buf, out, light, e.hurtTime, armed); ps.popPose();
        steps(e, m, clock ? "step_brass" : null, ph, w, sp);
    }
    private static void steps(LivingEntity e, Mover m, String s, float ph, float w, float sp) {
        int a = (int) Math.floor(m.lastPhase / 50), b = (int) Math.floor(ph / 50); m.lastPhase = ph; if (a == b || w < .3f || !e.onGround() && !(e instanceof Puppet) && !CutPlayer.active()) return;
        if (s == null) { BlockPos q = BlockPos.containing(e.getX(), e.getY() - .3, e.getZ()); SoundType t = e.level().getBlockState(q).getSoundType(); s = t == SoundType.SAND || t == SoundType.GRAVEL ? "step_sand" : t == SoundType.WOOD ? "step_wood" : "step_wood"; }
        e.level().playLocalSound(e.getX(), e.getY(), e.getZ(), Tidebell.sound("sfx." + s), SoundSource.PLAYERS, s.equals("step_brass") ? .35f : e.isSprinting() ? .5f : .32f, .9f + e.getRandom().nextFloat() * .2f, false);
    }
    private static void mix(float[][] a, float[][] b, float w, int k) { for (int i = 0; i < Rig.N; i++) for (int j = 0; j < 3; j++) a[i][j] += (b[i][j] - a[i][j]) * w; }
}
