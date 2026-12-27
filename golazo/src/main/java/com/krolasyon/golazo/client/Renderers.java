package com.krolasyon.golazo.client;

import com.krolasyon.golazo.sim.Ball;
import com.krolasyon.golazo.sim.Match;
import com.krolasyon.golazo.sim.Pitch;
import com.krolasyon.golazo.world.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

final class Renderers {
    private Renderers() {}
    private static final ResourceLocation BOARDS = Geo.tex("boards");

    static final class BallR extends EntityRenderer<BallEntity> {
        BallR(EntityRendererProvider.Context c) { super(c); shadowRadius = .16f; }
        @Override public void render(BallEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource b, int light) {
            ps.pushPose(); ps.translate(0, Ball.R, 0);
            Geo.ball(ps, b, (float) Ball.R, new Quaternionf(e.rot0).slerp(e.rot, pt), light);
            ps.popPose();
        }
        @Override public ResourceLocation getTextureLocation(BallEntity e) { return Geo.BALL; }
    }

    static final class GoalR extends EntityRenderer<GoalEntity> {
        GoalR(EntityRendererProvider.Context c) { super(c); }
        @Override public void render(GoalEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource b, int light) {
            ps.pushPose(); ps.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
            int l = LevelRenderer.getLightColor(e.level(), e.blockPosition().above());
            float hit = 0, hy = 0, hz = 0;
            // a ball lying against the net pushes it out
            for (BallEntity q : e.level().getEntitiesOfClass(BallEntity.class, e.getBoundingBox().inflate(4))) {
                double a = Math.toRadians(e.getYRot()), dx = q.getX() - e.getX(), dz = q.getZ() - e.getZ(), x = dx * Math.cos(a) + dz * Math.sin(a), z = -dx * Math.sin(a) + dz * Math.cos(a);
                if (x > .5 && x < 2.4 && Math.abs(z) < 3.7 && q.getY() - e.getY() < 2.5) { hit = Math.max(hit, (float) Math.min(1, q.getDeltaMovement().length() * 1.2 + (x > 1.6 ? .25 : 0))); hy = (float) (q.getY() - e.getY()); hz = (float) z; }
            }
            Geo.goal(ps, b, l, hy, hz, hit, 0, e.tickCount + pt);
            ps.popPose();
        }
        @Override public ResourceLocation getTextureLocation(GoalEntity e) { return Geo.WHITE; }
    }

    static final class PitchR extends EntityRenderer<PitchEntity> {
        PitchR(EntityRendererProvider.Context c) { super(c); }
        @Override public ResourceLocation getTextureLocation(PitchEntity e) { return Geo.WHITE; }

        @Override
        public void render(PitchEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource b, int packed) {
            PitchView v = PitchView.of(e);
            Minecraft mc = Minecraft.getInstance();
            float time = e.tickCount + pt;
            int light = LevelRenderer.getLightColor(e.level(), BlockPos.containing(e.getX(), e.getY() + 1, e.getZ()));
            float day = e.level().dimension() == Arena.NIGHT ? 0 : Math.max(0, Math.min(1, (float) Math.cos(e.level().getTimeOfDay(pt) * Math.PI * 2) * 2 + .5f));
            boolean on = v.on();
            float t = on ? v.partial(pt) : pt;
            Playback p = v.now();
            if (on && mc.options.getCameraType() != null) Crowd.draw(v, ps.last().pose(), time, .62f + .38f * day);

            Geo.lines(ps, b, light);
            for (int s = -1; s <= 1; s += 2) {
                boolean hit = v.netX * s > 0;
                ps.pushPose(); ps.translate(Pitch.HL * s, 0, 0);
                if (s < 0) ps.mulPose(Axis.YP.rotationDegrees(180));
                Geo.goal(ps, b, light, v.netY, v.netZ * s, hit ? v.netHit : 0, Math.min(99, v.netAge + pt) * (v.replaying ? (float) v.repSpeed : 1), time);
                ps.popPose();
                for (int q = -1; q <= 1; q += 2) flag(ps, b, (float) Pitch.HL * s, (float) Pitch.HW * q, time, light);
            }
            boards(ps, b, time);
            if (!on || p.a == null || p.b == null) return;
            screens(v, ps, b);

            // shadows: one long and soft by day, four faint ones under floodlights
            for (int i = 0; i < 24; i++) {
                float x, z, h, r;
                if (i == 23) { x = p.bx(t); z = p.bz(t); h = Math.max(0, p.by(t) - .13f); r = .2f; }
                else { if (i < 22 && (p.b.flags[i] & Snapshot.OFF) != 0) continue; x = p.x(i, t); z = p.z(i, t); h = p.y(i, t); r = .42f; }
                float fade = Math.max(.15f, 1 - h * .12f), y = .02f + i * .0006f;
                Geo.shadow(ps, b, x, y, z, r * (1 + h * .15f), r * (1 + h * .15f), 0, (int) (125 * fade));
                if (day > .3f) { float l = i == 23 ? .25f : 1.0f; Geo.shadow(ps, b, x - h * .5f - l * .62f, y + .0003f, z - h * .4f - l * .45f, l, i == 23 ? .16f : .34f, .63f, (int) (110 * fade)); }
                else for (int k = 0; k < 4; k++) {
                    float a = k * 1.5708f + .55f, l = i == 23 ? .22f : 1.15f;
                    Geo.shadow(ps, b, x + (float) Math.cos(a) * (l * .8f + h), y + .0001f * k, z + (float) Math.sin(a) * (l * .8f + h), l, i == 23 ? .15f : .3f, a, (int) (52 * fade));
                }
            }
            ps.pushPose(); ps.translate(p.bx(t), p.by(t), p.bz(t));
            Geo.ball(ps, b, (float) Ball.R, new Quaternionf(p.rot0).slerp(p.rot, t), light);
            ps.popPose();
            Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
            FootballerDraw.draw(v, p, t, ps.last().pose(), b, light, (float) (cam.x - e.getX()), (float) (cam.y - e.getY()), (float) (cam.z - e.getZ()), Director.zoom());
            if (!v.replaying) markers(v, p, t, ps, b, time);
            if (v.phase == Match.Phase.GOAL && !v.replaying || v.phase == Match.Phase.FULLTIME) confetti(v, ps, b, time);
        }

        private static void flag(PoseStack ps, MultiBufferSource b, float x, float z, float time, int light) {
            VertexConsumer c = b.getBuffer(RenderType.entityCutoutNoCull(Geo.WHITE));
            Geo.bar(c, ps, x, 0, z, x, 1.5f, z, .02f, 0xFFF2E24A, light);
            for (int i = 0; i < 5; i++) for (int k = 0; k < 4; k++) {
                float u = (i + (k == 1 || k == 2 ? 1 : 0)) / 5f, y = k > 1 ? 1.14f : 1.5f, w = (float) Math.sin(time * .22f + u * 4 + x) * .07f * u;
                Geo.v(c, ps.last().pose(), ps.last().normal(), x + u * .42f, y, z + w, u, k > 1 ? 1 : 0, 0xFFE02030, light, 0, 1, 0);
            }
        }

        private static void boards(PoseStack ps, MultiBufferSource b, float time) {
            VertexConsumer c = b.getBuffer(RenderType.entityCutoutNoCull(BOARDS));
            float X = (float) Pitch.BOARD_X, Z = (float) Pitch.BOARD_Z, H = (float) Pitch.BOARD_H, L = 7.2f;
            int page = (int) (time / 240); float roll = Math.max(0, time / 240 - page - .93f) / .07f;
            for (int side = 0; side < 4; side++) {
                float len = side < 2 ? X : Z; int n = Math.round(len * 2 / L); float w = len * 2 / n;
                for (int i = 0; i < n; i++) for (int k = 0; k < 4; k++) {
                    float a = -len + (i + (k == 1 || k == 2 ? 1 : 0)) * w, y = k > 1 ? 0 : H, u = k == 1 || k == 2 ? 1 : 0;
                    // seen from the pitch the words must read left to right
                    float x = side == 0 ? a : side == 1 ? -a : side == 2 ? X : -X, z = side == 0 ? -Z : side == 1 ? Z : side == 2 ? a : -a;
                    float row = (page + (i % 2) * 3 + side * 2) % 8 + roll;
                    Geo.v(c, ps.last().pose(), ps.last().normal(), x, y, z, u, (row + (k > 1 ? .985f : .015f)) / 8f, -1, Geo.FULL, 0, 1, 0);
                }
            }
            VertexConsumer q = b.getBuffer(RenderType.entitySolid(Geo.WHITE));
            Geo.bar(q, ps, -X, H, -Z, X, H, -Z, .035f, 0xFF20242C, Geo.FULL); Geo.bar(q, ps, -X, H, Z, X, H, Z, .035f, 0xFF20242C, Geo.FULL);
            Geo.bar(q, ps, X, H, -Z, X, H, Z, .035f, 0xFF20242C, Geo.FULL); Geo.bar(q, ps, -X, H, -Z, -X, H, Z, .035f, 0xFF20242C, Geo.FULL);
        }

        /** the big screens behind both goals */
        private static void screens(PitchView v, PoseStack ps, MultiBufferSource b) {
            Font f = Minecraft.getInstance().font;
            for (int s = -1; s <= 1; s += 2) {
                ps.pushPose(); ps.translate((Stadium.INX + Stadium.DEPTH / 2f - 4.4) * s, Stadium.ROOF - 5.4, 0); ps.mulPose(Axis.YP.rotationDegrees(s > 0 ? -90 : 90));
                VertexConsumer c = b.getBuffer(RenderType.entityCutoutNoCull(Geo.WHITE));
                for (int k = 0; k < 4; k++) Geo.v(c, ps.last().pose(), ps.last().normal(), k == 1 || k == 2 ? 9 : -9, k > 1 ? -3.6f : 3.6f, 0, 0, 0, 0xFF0A0E16, Geo.FULL, 0, 1, 0);
                ps.translate(0, 2.5, .06); ps.scale(.105f, -.105f, .105f);
                String a = Hud.code(v.home), z = Hud.code(v.away), m = v.goals[0] + " - " + v.goals[1], ck = Hud.clock(v);
                text(f, a, -52, 8, 0xFFFFFFFF, ps, b, 1); text(f, z, 52, 8, 0xFFFFFFFF, ps, b, 1);
                ps.pushPose(); ps.scale(2.2f, 2.2f, 1); text(f, m, 0, 2, 0xFFFFE04A, ps, b, 1); ps.popPose();
                text(f, ck, 0, 34, 0xFF9FE8FF, ps, b, 1);
                ps.popPose();
            }
        }

        private static void text(Font f, String s, float x, float y, int col, PoseStack ps, MultiBufferSource b, float k) {
            f.drawInBatch(s, x - f.width(s) / 2f, y, col, false, ps.last().pose(), b, Font.DisplayMode.NORMAL, 0, Geo.FULL);
        }

        /** the arrow over the player one has, rings for the others who are played by people */
        private static void markers(PitchView v, Playback p, float t, PoseStack ps, MultiBufferSource b, float time) {
            VertexConsumer c = b.getBuffer(RenderType.entityCutoutNoCull(Geo.WHITE));
            for (int i = 0; i < 22; i++) {
                boolean me = i == v.me;
                if (!me && (p.b.flags[i] & Snapshot.HUMAN) == 0) continue;
                float x = p.x(i, t), z = p.z(i, t), y = p.y(i, t) + 2.18f + (float) Math.sin(time * .15f) * .04f;
                int col = me ? 0xFFFFE03A : 0xFF5AD0FF;
                float r = .17f, h = .26f;
                for (int k = 0; k < 4; k++) {
                    double a = k * Math.PI / 2 + time * .05, q = a + Math.PI / 2;
                    int cc = k % 2 == 0 ? col : (col >> 1 & 0x7F7F7F) + (col >> 2 & 0x3F3F3F) | 0xFF000000;
                    Geo.v(c, ps.last().pose(), ps.last().normal(), x, y, z, 0, 0, cc, Geo.FULL, 0, 1, 0); Geo.v(c, ps.last().pose(), ps.last().normal(), x + (float) Math.cos(a) * r, y + h, z + (float) Math.sin(a) * r, 0, 1, cc, Geo.FULL, 0, 1, 0);
                    Geo.v(c, ps.last().pose(), ps.last().normal(), x, y + h, z, 1, 1, cc, Geo.FULL, 0, 1, 0); Geo.v(c, ps.last().pose(), ps.last().normal(), x + (float) Math.cos(q) * r, y + h, z + (float) Math.sin(q) * r, 1, 0, cc, Geo.FULL, 0, 1, 0);
                }
            }
        }

        private static void confetti(PitchView v, PoseStack ps, MultiBufferSource b, float time) {
            VertexConsumer c = b.getBuffer(RenderType.entityCutoutNoCull(Geo.WHITE));
            int side = v.phase == Match.Phase.GOAL ? v.goalSide : v.goals[0] >= v.goals[1] ? 0 : 1;
            int[] cols = {v.team(side).main | 0xFF000000, v.team(side).second | 0xFF000000, 0xFFFFFFFF};
            for (int i = 0; i < 500; i++) {
                float a = i * 12.9898f, x = (float) ((Math.sin(a) * 43758.5453) % 1) * 62, z = (float) ((Math.sin(a * 1.7) * 23421.631) % 1) * 40;
                float y = 15 - ((v.phaseAge + (time % 1)) * (.05f + i % 7 * .008f) + i % 40 * .4f) % 16; if (v.phaseAge < 20) y += 20 - v.phaseAge;
                float s = .07f, r = time * .2f + i, q = (float) Math.cos(r) * s, w = (float) Math.sin(r) * s; x += Math.sin(time * .04 + i) * .6;
                int col = cols[i % 3];
                Geo.v(c, ps.last().pose(), ps.last().normal(), x - s, y + q, z + w, 0, 0, col, Geo.FULL, 0, 1, 0); Geo.v(c, ps.last().pose(), ps.last().normal(), x + s, y + q, z + w, 1, 0, col, Geo.FULL, 0, 1, 0);
                Geo.v(c, ps.last().pose(), ps.last().normal(), x + s, y - q, z - w, 1, 1, col, Geo.FULL, 0, 1, 0); Geo.v(c, ps.last().pose(), ps.last().normal(), x - s, y - q, z - w, 0, 1, col, Geo.FULL, 0, 1, 0);
            }
        }
    }
}
