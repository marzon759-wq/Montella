package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.compat.DisguiseSkin;
import com.krolasyon.wendigo.entity.WendigoEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What you see when the Wendigo wears someone: that player, drawn by the game's own player renderer, in their own skin
 * and under their own name tag, walking, turning its head and flinching exactly as the creature underneath does.
 */
public final class Disguise {
    private Disguise() {}

    private static final class Shape {
        final String key;
        final RemotePlayer body;
        int tick = Integer.MIN_VALUE;

        Shape(String key, RemotePlayer body) { this.key = key; this.body = body; }
    }

    private static final Map<Integer, Shape> SHAPES = new HashMap<>();
    private static boolean warned;

    /** draw w as the one it is pretending to be; false if it cannot be (and should be drawn as itself) */
    public static boolean render(WendigoEntity w, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
        String d = w.getDisguise();
        String[] f = d.split("\\|", -1);
        if (f.length < 2 || !(w.level() instanceof ClientLevel level)) return false;
        UUID id;
        try {
            id = UUID.fromString(f[0]);
        } catch (IllegalArgumentException ex) {
            return false;
        }
        Shape s = SHAPES.get(w.getId());
        if (s == null || !s.key.equals(d) || s.body.level() != level) {
            if (SHAPES.size() > 32) SHAPES.clear();
            s = new Shape(d, DisguiseSkin.proxy(level, id, f[1], f.length > 2 ? f[2] : "", f.length > 3 ? f[3] : ""));
            SHAPES.put(w.getId(), s);
            follow(s.body, w, true);
            s.tick = w.tickCount;
        } else if (s.tick != w.tickCount) {
            follow(s.body, w, false);
            s.tick = w.tickCount;
        }
        try {
            Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(s.body).render(s.body, yaw, partial, ps, buf, light);
            return true;
        } catch (Exception ex) {
            if (!warned) { warned = true; com.krolasyon.wendigo.WendigoMod.LOG.warn("wendigo: could not draw its disguise", ex); }
            return false;
        }
    }

    /** once a tick: the stand-in moves, turns and walks with the creature */
    private static void follow(RemotePlayer b, WendigoEntity w, boolean first) {
        if (first) {
            b.setPos(w.getX(), w.getY(), w.getZ());
            b.xo = b.xOld = w.getX();
            b.yo = b.yOld = w.getY();
            b.zo = b.zOld = w.getZ();
            b.setYRot(w.getYRot());
            b.yRotO = w.getYRot();
            b.yBodyRot = b.yBodyRotO = w.yBodyRot;
            b.yHeadRot = b.yHeadRotO = w.yHeadRot;
            b.setXRot(w.getXRot());
            b.xRotO = w.getXRot();
        } else {
            b.xo = b.xOld = b.getX();
            b.yo = b.yOld = b.getY();
            b.zo = b.zOld = b.getZ();
            b.setPos(w.getX(), w.getY(), w.getZ());
            b.yRotO = b.getYRot();
            b.setYRot(w.getYRot());
            b.yBodyRotO = b.yBodyRot;
            b.yBodyRot = w.yBodyRot;
            b.yHeadRotO = b.yHeadRot;
            b.yHeadRot = w.yHeadRot;
            b.xRotO = b.getXRot();
            b.setXRot(w.getXRot());
        }
        // the legs swing with how far it walked this tick, as a player's do
        float moved = (float) Math.sqrt((w.getX() - w.xo) * (w.getX() - w.xo) + (w.getZ() - w.zo) * (w.getZ() - w.zo));
        b.walkAnimation.update(Math.min(moved * 4f, 1f), 0.4f);
        b.hurtTime = w.hurtTime;
        b.hurtDuration = w.hurtDuration;
        b.tickCount = w.tickCount;
        b.setOnGround(w.onGround());
    }

    public static void forget(int entityId) { SHAPES.remove(entityId); }
}
