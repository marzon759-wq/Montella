package com.krolasyon.golazo.client;

import com.krolasyon.golazo.world.Stadium;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

import java.util.List;
import java.util.Random;

/** Several thousand people, kept on the graphics card in groups that sit, stand and jump by turns. */
final class Crowd {
    private static final int G = 10;
    private static final ResourceLocation TEX = Geo.tex("crowd");
    private static VertexBuffer[] sit, up;
    private static int key = -1;
    static int people;

    private Crowd() {}

    private static void build(int home, int home2, int away, int away2) {
        if (sit == null) { sit = new VertexBuffer[G * 2]; up = new VertexBuffer[G * 2]; for (int i = 0; i < G * 2; i++) { sit[i] = new VertexBuffer(VertexBuffer.Usage.STATIC); up[i] = new VertexBuffer(VertexBuffer.Usage.STATIC); } }
        List<float[]> seats = Stadium.seats();
        people = 0;
        for (int g = 0; g < G * 2; g++) for (int pose = 0; pose < 2; pose++) {
            BufferBuilder b = new BufferBuilder(1 << 16);
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            Random r = new Random(5);
            for (float[] s : seats) {
                int seed = r.nextInt(1 << 20);
                // the visitors have one corner of the ground
                int side = s[0] > 22 && s[2] < -20 ? 1 : 0;
                if (seed % 100 < 11 || (seed / 100 % G) + side * G != g) continue;
                if (pose == 0) people++;
                int who = seed / 1000 % 8, q = seed / 8000 % 10, a = side == 0 ? home : away, a2 = side == 0 ? home2 : away2;
                int col = q < 6 ? a : q < 8 ? a2 : new int[]{0x5A6270, 0x2E3440, 0x8A7F70, 0xC9CCD2}[seed / 80000 % 4];
                float h = .92f + seed % 17 * .01f, dx = seed % 13 * .02f - .13f, yaw = (float) Math.toRadians(s[3]), cs = (float) Math.cos(yaw), sn = (float) Math.sin(yaw), shade = .80f + seed % 7 * .03f;
                quad(b, s[0] + dx * cs, s[1] - .30f, s[2] + dx * sn, cs, sn, h, who, pose, 0xFFFFFF, shade, 0);
                quad(b, s[0] + dx * cs, s[1] - .30f, s[2] + dx * sn, cs, sn, h, who, pose + 2, col, shade, .012f);
            }
            VertexBuffer v = pose == 0 ? sit[g] : up[g];
            v.bind(); v.upload(b.end()); VertexBuffer.unbind();
        }
    }

    private static void quad(BufferBuilder b, float x, float y, float z, float cs, float sn, float h, int who, int row, int col, float shade, float off) {
        float w = .5f * h, t = 1.5f * h, u0 = who / 8f, u1 = (who + 1) / 8f, v0 = row / 4f, v1 = (row + 1) / 4f;
        // yaw 0 looks along +z; the sheet's right hand is then -x
        x += -sn * off; z += cs * off;
        int r = (int) ((col >> 16 & 255) * shade), g = (int) ((col >> 8 & 255) * shade), bl = (int) ((col & 255) * shade);
        b.vertex(x + cs * w, y, z + sn * w).uv(u0, v1).color(r, g, bl, 255).endVertex(); b.vertex(x - cs * w, y, z - sn * w).uv(u1, v1).color(r, g, bl, 255).endVertex();
        b.vertex(x - cs * w, y + t, z - sn * w).uv(u1, v0).color(r, g, bl, 255).endVertex(); b.vertex(x + cs * w, y + t, z + sn * w).uv(u0, v0).color(r, g, bl, 255).endVertex();
    }

    static void draw(PitchView v, Matrix4f pose, float time, float bright) {
        int k = v.home.ordinal() * 100 + v.away.ordinal();
        if (k != key) { build(v.home.main, v.home.second, v.awayKit.endsWith("_a") ? v.away.second : v.away.main, v.away.second); key = k; }
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, TEX);
        RenderSystem.enableDepthTest(); RenderSystem.depthMask(true); RenderSystem.disableCull(); RenderSystem.disableBlend();
        RenderSystem.setShaderColor(bright, bright, bright, 1);
        for (int g = 0; g < G * 2; g++) {
            float m = v.mood[g / G], turn = (float) Math.sin(time * .013 + g * 2.4) * .5f + .5f;
            boolean stand = m > .45f + (g * 7 % 10) * .05f || m > .2f && turn > .93f || (g % G) == 3;
            float jump = !stand ? (float) Math.sin(time * .05 + g) * .008f : Math.abs((float) Math.sin(time * (.24 + g % 3 * .03) + g * 1.3)) * Math.min(.38f, m * .42f);
            Matrix4f p = new Matrix4f(pose).translate(0, jump, 0);
            VertexBuffer b = stand ? up[g] : sit[g];
            b.bind(); b.drawWithShader(p, RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
        }
        VertexBuffer.unbind();
        RenderSystem.setShaderColor(1, 1, 1, 1); RenderSystem.enableCull();
    }
}
