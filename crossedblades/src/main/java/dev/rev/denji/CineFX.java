package dev.rev.denji;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Everything a cinematic leaves in the air: rubble, dust, shock waves, light, and the dark behind it. */
@EventBusSubscriber(modid = "denji", value = Dist.CLIENT)
final class CineFX {
   private static final Minecraft MC = Minecraft.getInstance();
   static final RandomSource R = RandomSource.create();
   private static final int PUFFS = 900, CHUNKS = 170, STREAKS = 700;
   private static final List<Puff> puffs = new ArrayList<>();
   private static final List<Streak> streaks = new ArrayList<>();
   private static final List<Chunk> chunks = new ArrayList<>();
   private static final List<Fx> live = new ArrayList<>();
   private static final List<Ghost> ghosts = new ArrayList<>();
   private static float dark, darkO, darkGoal;
   private static int darkTicks, darkTint, keep;
   private static boolean capturing;

   private CineFX() {}

   static IchigoFX.Ink ink(int form) { return form <= 3 ? BLOOD : IchigoFX.ink(form); }

   private static final IchigoFX.Ink BLOOD = new IchigoFX.Ink(0x2A0303, 0x9A0A08, 0xE01808, 0xFFE9E2, 0xF02814);

   static int color(int form) { return ink(form).glow(); }

   // ------------------------------------------------------------------ paints
   static final class Paints extends RenderType {
      private Paints() { super("denji_cine", DefaultVertexFormat.POSITION_COLOR_TEX, VertexFormat.Mode.QUADS, 256, false, false, () -> {}, () -> {}); }

      static RenderType of(String tex, boolean add) {
         return create("denji_cine_" + tex + (add ? "_add" : ""), DefaultVertexFormat.POSITION_COLOR_TEX, VertexFormat.Mode.QUADS, 65536, false, false,
            CompositeState.builder().setShaderState(new ShaderStateShard(GameRenderer::getPositionColorTexShader))
               .setTextureState(new TextureStateShard(new ResourceLocation("denji", "textures/fx/" + tex + ".png"), true, false))
               .setCullState(NO_CULL).setTransparencyState(add ? LIGHTNING_TRANSPARENCY : TRANSLUCENT_TRANSPARENCY).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
      }
   }

   static final RenderType GLOW = Paints.of("glow", true), RING = Paints.of("ring", true), STREAK = Paints.of("streak", true), FLARE = Paints.of("flare", true),
      FIRE = Paints.of("smoke", true), SMOKE = Paints.of("smoke", false), CRACK = Paints.of("crack", false), EMBER = Paints.of("crack", true);

   private static final RenderType SILHOUETTE = Ghosts.TYPE;
   private static final MultiBufferSource.BufferSource CANVAS = canvas();

   /** one buffer to each paint, or every change of brush would cost a draw call; dark paint first, light over it */
   private static MultiBufferSource.BufferSource canvas() {
      java.util.LinkedHashMap<RenderType, BufferBuilder> m = new java.util.LinkedHashMap<>();
      for (RenderType t : new RenderType[]{SMOKE, CRACK, IchigoFX.Paint.PEN, SILHOUETTE, EMBER, FIRE, GLOW, RING, STREAK, FLARE}) {
         if (t == IchigoFX.Paint.PEN) { for (RenderType w : WangFX.DARK) m.put(w, new BufferBuilder(1 << 14)); for (RenderType w : GarouFX.DARK) m.put(w, new BufferBuilder(1 << 14)); }
         m.put(t, new BufferBuilder(1 << 16));
      }
      for (RenderType w : WangFX.LIGHT) m.put(w, new BufferBuilder(1 << 14));
      for (RenderType w : GarouFX.LIGHT) m.put(w, new BufferBuilder(1 << 14));
      return MultiBufferSource.immediateWithBuffers(m, new BufferBuilder(1 << 12));
   }

   /** draws relative to the camera */
   static final class Brush {
      final Matrix4f m;
      final Vec3 eye;
      final MultiBufferSource.BufferSource out = CANVAS;
      final Vector3f right, up;
      final float partial;
      /** the age of the picture being drawn */
      float clock;

      Brush(RenderLevelStageEvent e) {
         m = e.getPoseStack().last().pose();
         Camera c = e.getCamera();
         eye = c.getPosition();
         right = new Vector3f(c.getLeftVector()).negate();
         up = new Vector3f(c.getUpVector());
         partial = e.getPartialTick();
      }

      void v(VertexConsumer b, double x, double y, double z, float u, float v, int c, float a) {
         b.vertex(m, (float)(x - eye.x), (float)(y - eye.y), (float)(z - eye.z)).color(c >> 16 & 255, c >> 8 & 255, c & 255, (int)(255 * Mth.clamp(a, 0, 1))).uv(u, v).endVertex();
      }

      void board(RenderType t, Vec3 p, float size, float turn, int c, float a) { board(t, p, size, turn, c, a, 0, 0, 1, 1); }

      void board(RenderType t, Vec3 p, float size, float turn, int c, float a, float u0, float v0, float u1, float v1) {
         if (a < 0.006F || size <= 0) return;
         float s = Mth.sin(turn) * size, k = Mth.cos(turn) * size;
         float rx = right.x * k + up.x * s, ry = right.y * k + up.y * s, rz = right.z * k + up.z * s;
         float ux = up.x * k - right.x * s, uy = up.y * k - right.y * s, uz = up.z * k - right.z * s;
         VertexConsumer b = out.getBuffer(t);
         v(b, p.x - rx - ux, p.y - ry - uy, p.z - rz - uz, u0, v1, c, a);
         v(b, p.x + rx - ux, p.y + ry - uy, p.z + rz - uz, u1, v1, c, a);
         v(b, p.x + rx + ux, p.y + ry + uy, p.z + rz + uz, u1, v0, c, a);
         v(b, p.x - rx + ux, p.y - ry + uy, p.z - rz + uz, u0, v0, c, a);
      }

      /** the same place, a little further from the eye: light that stands behind somebody */
      Vec3 behind(Vec3 p, double far) {
         Vec3 d = p.subtract(eye).multiply(1, 0, 1);
         return d.lengthSqr() < 0.01 ? p : p.add(d.normalize().scale(far));
      }

      /** a picture laid over the blocks like snow */
      void drape(RenderType t, List<int[]> cells, Vec3 mid, float size, float turn, float lift, int c, float a) {
         if (a < 0.006F || size < 0.1F) return;
         VertexConsumer b = out.getBuffer(t);
         float k = Mth.cos(turn) / size * 0.5F, s = Mth.sin(turn) / size * 0.5F;
         for (int[] q : cells) {
            double x = q[0] - mid.x, z = q[1] - mid.z, y = q[2] / 16.0 + lift;
            if (Math.abs(x + 0.5) > size + 1 || Math.abs(z + 0.5) > size + 1) continue;
            for (int i = 0; i < 4; i++) {
               int dx = i == 1 || i == 2 ? 1 : 0, dz = i >= 2 ? 1 : 0;
               double px = x + dx, pz = z + dz;
               v(b, q[0] + dx, y, q[1] + dz, Mth.clamp((float)(0.5 + px * k + pz * s), 0, 1), Mth.clamp((float)(0.5 - px * s + pz * k), 0, 1), c, a);
            }
         }
      }

      /** a flat picture in the plane of two axes */
      void plane(RenderType t, Vec3 p, Vec3 x, Vec3 y, int c, float a) {
         if (a < 0.006F) return;
         VertexConsumer b = out.getBuffer(t);
         v(b, p.x - x.x - y.x, p.y - x.y - y.y, p.z - x.z - y.z, 0, 1, c, a);
         v(b, p.x + x.x - y.x, p.y + x.y - y.y, p.z + x.z - y.z, 1, 1, c, a);
         v(b, p.x + x.x + y.x, p.y + x.y + y.y, p.z + x.z + y.z, 1, 0, c, a);
         v(b, p.x - x.x + y.x, p.y - x.y + y.y, p.z - x.z + y.z, 0, 0, c, a);
      }

      void disc(RenderType t, Vec3 p, Vec3 normal, float size, float turn, int c, float a) {
         Vec3 n = normal.normalize(), x = Math.abs(n.y) > 0.9 ? new Vec3(1, 0, 0) : n.cross(new Vec3(0, 1, 0)).normalize(), y = n.cross(x).normalize();
         double k = Math.cos(turn) * size, s = Math.sin(turn) * size;
         plane(t, p, x.scale(k).add(y.scale(s)), y.scale(k).subtract(x.scale(s)), c, a);
      }

      /** a strip of light between two points that always shows its broad side */
      void ribbon(RenderType t, Vec3 a, Vec3 b, float w0, float w1, int c, float a0, float a1) {
         Vec3 d = b.subtract(a), look = a.add(b).scale(0.5).subtract(eye);
         Vec3 s = d.cross(look);
         if (s.lengthSqr() < 1.0E-9) return;
         s = s.normalize();
         VertexConsumer q = out.getBuffer(t);
         v(q, a.x - s.x * w0, a.y - s.y * w0, a.z - s.z * w0, 0, 1, c, a0);
         v(q, a.x + s.x * w0, a.y + s.y * w0, a.z + s.z * w0, 1, 1, c, a0);
         v(q, b.x + s.x * w1, b.y + s.y * w1, b.z + s.z * w1, 1, 0, c, a1);
         v(q, b.x - s.x * w1, b.y - s.y * w1, b.z - s.z * w1, 0, 0, c, a1);
      }

      /** flat paint without a picture, for solid shapes */
      void solid(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color, float alpha) {
         VertexConsumer q = out.getBuffer(IchigoFX.Paint.PEN);
         for (Vec3 p : new Vec3[]{a, b, c, d}) IchigoFX.pt(q, m, (float)(p.x - eye.x), (float)(p.y - eye.y), (float)(p.z - eye.z), color, alpha);
      }

      Matrix4f at(Vec3 p) { return new Matrix4f(m).translate((float)(p.x - eye.x), (float)(p.y - eye.y), (float)(p.z - eye.z)); }
   }

   // ------------------------------------------------------------------ small things
   private static final class Puff {
      Vec3 p, o, v;
      float size, grow, turn, spin, alpha, drag = 0.88F, rise;
      int age, life, color, frame, to;
      boolean fire;
   }

   private static final class Streak {
      Vec3 p, o, v;
      float w, len, fall;
      int age, life, color;
   }

   static final class Chunk {
      Vec3 p, o, v;
      BlockState state;
      float size, spin, turn, turnO, lift;
      Vector3f axis;
      int age, life, light;
      boolean still, slab;
      float lean, yaw;
   }

   abstract static class Fx {
      int age, life;
      abstract void draw(Brush b, float t);
      void tick() {}
   }

   interface Draw { void at(Brush b, float t); }

   static Fx add(int life, Draw d) {
      Fx f = new Fx() {
         @Override void draw(Brush b, float t) { d.at(b, t); }
      };
      f.life = life;
      live.add(f);
      return f;
   }

   static Fx add(int life, Draw d, Runnable each) {
      Fx f = new Fx() {
         @Override void draw(Brush b, float t) { d.at(b, t); }
         @Override void tick() { each.run(); }
      };
      f.life = life;
      live.add(f);
      return f;
   }

   static double smooth(double k) { return k * k * (3 - 2 * k); }
   static double r() { return R.nextDouble() * 2 - 1; }
   static Vec3 ball() {
      Vec3 v;
      do v = new Vec3(r(), r(), r()); while (v.lengthSqr() > 1 || v.lengthSqr() < 0.01);
      return v;
   }

   /** a computer that begins to struggle gets less to draw: 1 = everything */
   private static double ease = 1;

   private static void breathe() {
      int fps = MC.getFps();
      double want = fps <= 0 || fps >= 50 ? 1 : fps >= 36 ? 0.7 : fps >= 24 ? 0.45 : 0.28;
      ease += (want - ease) * 0.08;
   }

   static int amount(double n) {
      ParticleStatus s = MC.options.particles().get();
      double k = n * (s == ParticleStatus.ALL ? 1 : s == ParticleStatus.DECREASED ? 0.6 : 0.3) * ease;
      return (int)k + (R.nextDouble() < k - (int)k ? 1 : 0);
   }

   private static float shade(Vec3 p) {
      BlockPos b = BlockPos.containing(p.x, p.y + 0.6, p.z);
      float sky = Math.max(0, MC.level.getBrightness(net.minecraft.world.level.LightLayer.SKY, b) - MC.level.getSkyDarken()) / 15F, lamp = MC.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, b) / 15F;
      return Mth.clamp(0.26F + 0.74F * Math.max(sky, lamp), 0, 1);
   }

   static int dim(int c, float k) {
      return (int)((c >> 16 & 255) * k) << 16 | (int)((c >> 8 & 255) * k) << 8 | (int)((c & 255) * k);
   }

   static void puff(Vec3 p, Vec3 v, float size, float grow, int life, int color, float alpha) {
      if (puffs.size() >= PUFFS) return;
      Puff q = new Puff();
      q.p = q.o = p;
      q.v = v;
      q.size = size;
      q.grow = grow;
      q.life = life;
      q.color = q.to = color;
      q.alpha = alpha;
      q.frame = R.nextInt(4);
      q.turn = R.nextFloat() * 6.28F;
      q.spin = (R.nextFloat() - 0.5F) * 0.09F;
      q.rise = 0.004F;
      puffs.add(q);
   }

   static void flame(Vec3 p, Vec3 v, float size, float grow, int life, int color, int to, float alpha) {
      if (puffs.size() >= PUFFS) return;
      puff(p, v, size, grow, life, color, alpha);
      Puff q = puffs.get(puffs.size() - 1);
      q.fire = true;
      q.to = to;
      q.rise = 0.012F;
   }

   static void spark(Vec3 p, Vec3 v, float w, float len, int life, int color, float fall) {
      if (streaks.size() >= STREAKS) return;
      Streak s = new Streak();
      s.p = s.o = p;
      s.v = v;
      s.w = w;
      s.len = len;
      s.life = life;
      s.color = color;
      s.fall = fall;
      streaks.add(s);
   }

   /** the floor below a point; the point itself when there is none near */
   static Vec3 under(Vec3 at) {
      BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
      for (int i = 0; i <= 12; i++) {
         BlockState s = MC.level.getBlockState(q.set(Mth.floor(at.x), Mth.floor(at.y + 0.4) - i, Mth.floor(at.z)));
         if (!s.isAir() && s.isCollisionShapeFullBlock(MC.level, q)) return new Vec3(at.x, Math.min(at.y, q.getY() + 1.02), at.z);
      }
      return at;
   }

   static BlockState ground(Vec3 at) {
      BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
      for (int i = 0; i <= 7; i++) {
         BlockState s = MC.level.getBlockState(q.set(Mth.floor(at.x), Mth.floor(at.y + 0.4) - i, Mth.floor(at.z)));
         if (!s.isAir() && s.getFluidState().isEmpty() && s.isCollisionShapeFullBlock(MC.level, q)) return s;
      }
      return null;
   }

   static int dust(BlockState s, Vec3 at) {
      if (s != null && s.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)) s = net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState();
      int c = s == null ? 0x8A8378 : s.getMapColor(MC.level, BlockPos.containing(at)).col;
      return dim(IchigoFX.mix(c, 0xB9B0A2, 0.62F), shade(at.add(0, 1, 0)));
   }

   static Chunk chunk(BlockState s, Vec3 p, Vec3 v, float size, int life) {
      if (chunks.size() >= CHUNKS || s == null || s.getRenderShape() != RenderShape.MODEL) return null;
      Chunk c = new Chunk();
      c.state = s;
      c.p = c.o = p;
      c.v = v;
      c.size = size;
      c.life = life;
      Vec3 a = ball().normalize();
      c.axis = new Vector3f((float)a.x, (float)a.y, (float)a.z);
      c.spin = 10 + R.nextFloat() * 26;
      c.light = LevelRenderer.getLightColor(MC.level, BlockPos.containing(p.x, p.y + 1, p.z));
      chunks.add(c);
      return c;
   }

   // ------------------------------------------------------------------ the ground
   static void quake(Saga.Quake q) {
      if (MC.level == null || MC.player == null) return;
      List<BlockState> what = new ArrayList<>();
      for (int id : q.blocks()) what.add(Block.stateById(id));
      if (q.crater()) {
         slabs(q.at(), q.radius(), what);
         if (what.isEmpty()) return;
         int n = amount(Math.min(26, 6 + q.radius() * 2.6));
         for (int i = 0; i < n; i++) {
            double a = R.nextDouble() * Math.PI * 2, out = 0.12 + R.nextDouble() * 0.4;
            chunk(what.get(R.nextInt(what.size())), q.at().add(Math.cos(a) * q.radius() * 0.5, 0.4, Math.sin(a) * q.radius() * 0.5),
               new Vec3(Math.cos(a) * out, 0.35 + R.nextDouble() * (0.45 + q.radius() * 0.05), Math.sin(a) * out), 0.16F + R.nextFloat() * R.nextFloat() * 0.75F, 40 + R.nextInt(30));
         }
         return;
      }
      int n = amount(Math.min(4, what.size()));
      for (int i = 0; i < n; i++) {
         BlockState s = what.get(R.nextInt(what.size()));
         Vec3 v = q.way().scale(-0.16 + R.nextDouble() * 0.5).add(ball().scale(0.3)).add(0, 0.24 + R.nextDouble() * 0.3, 0);
         chunk(s, q.at().add(ball().scale(q.radius() * 0.7)), v, 0.14F + R.nextFloat() * 0.5F, 30 + R.nextInt(24));
         if (i % 2 == 0) puff(q.at().add(ball()), q.way().scale(-0.05).add(ball().scale(0.09)), 0.7F, 0.07F, 26 + R.nextInt(16), dust(s, q.at()), 0.55F);
      }
   }

   /** plates of ground thrown up round the rim, leaning outwards */
   private static void slabs(Vec3 at, float radius, List<BlockState> what) {
      int n = amount(Mth.clamp((int)(radius * 2.4F), 6, 20));
      for (int ring = 0; ring < 1; ring++) {
         for (int i = 0; i < n; i++) {
            double a = (i + R.nextDouble() * 0.7) * Math.PI * 2 / n, far = radius * (0.93 + ring * 0.42) + R.nextDouble() * 0.7;
            Vec3 p = at.add(Math.cos(a) * far, 0, Math.sin(a) * far);
            double y = Saga2.floor(p.x, at.y + 2.5, p.z);
            if (Double.isNaN(y) || Math.abs(y - at.y) > 4) continue;
            BlockState s = what.isEmpty() || R.nextInt(3) == 0 ? ground(new Vec3(p.x, y, p.z)) : what.get(R.nextInt(what.size()));
            float size = (0.75F + R.nextFloat() * 0.8F) * (ring == 0 ? 1 : 0.62F) * Math.min(1.5F, 0.7F + radius * 0.07F);
            Chunk c = chunk(s, new Vec3(p.x, y - size * 0.12, p.z), Vec3.ZERO, size, 46 + R.nextInt(34));
            if (c == null) continue;
            c.slab = c.still = true;
            c.yaw = (float)-Math.toDegrees(a) + 90 + (float)r() * 16;
            c.lean = 28 + R.nextFloat() * 34 - ring * 10;
            c.light = LevelRenderer.getLightColor(MC.level, BlockPos.containing(p.x, y + 0.5, p.z));
         }
      }
   }

   private static final class Saga2 {
      static double floor(double x, double y, double z) {
         BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
         for (int i = 0; i < 9; i++) {
            BlockState s = MC.level.getBlockState(q.set(Mth.floor(x), Mth.floor(y) - i, Mth.floor(z)));
            if (!s.getCollisionShape(MC.level, q).isEmpty()) return i == 0 ? Double.NaN : q.getY() + s.getCollisionShape(MC.level, q).max(net.minecraft.core.Direction.Axis.Y);
         }
         return Double.NaN;
      }
   }

   /** the top of every block column around a place: x, z, height in sixteenths */
   static void survey(List<int[]> cells, Vec3 mid, float size) {
      cells.clear();
      BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
      int r = Mth.ceil(size), bx = Mth.floor(mid.x), by = Mth.floor(mid.y), bz = Mth.floor(mid.z);
      for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
         if (x * x + z * z > r * r + 2) continue;
         for (int y = 4; y >= -9; y--) {
            BlockState s = MC.level.getBlockState(q.set(bx + x, by + y, bz + z));
            if (s.isAir()) continue;
            var shape = s.getCollisionShape(MC.level, q);
            if (shape.isEmpty()) continue;
            if (y < 4) cells.add(new int[]{bx + x, bz + z, (int)Math.round((by + y + shape.max(net.minecraft.core.Direction.Axis.Y)) * 16)});
            break;
         }
      }
   }

   static void boom(Vec3 at, float power, IchigoFX.Ink ink, boolean full, boolean huge) {
      BlockState g = ground(at);
      int c = dust(g, at);
      if (g != null) {
         // a skirt of dust along the ground
         int n = amount(8 + power * (huge ? 11 : 5));
         for (int i = 0; i < n; i++) {
            double a = (i + R.nextDouble()) * Math.PI * 2 / n, s = (0.16 + 0.12 * R.nextDouble()) * Math.sqrt(power) * (huge ? 1.7 : 1.15);
            puff(at.add(Math.cos(a) * power * 0.4, 0.3 + R.nextDouble() * 0.6, Math.sin(a) * power * 0.4), new Vec3(Math.cos(a) * s, 0.02 + R.nextDouble() * 0.05, Math.sin(a) * s),
               0.5F + power * 0.10F, 0.05F + power * 0.008F, 22 + R.nextInt(18) + (huge ? 34 : 0), dim(c, 0.82F + R.nextFloat() * 0.25F), huge ? 0.72F : 0.52F);
         }
         if (full) {
            n = amount(3 + power * (huge ? 8 : 2.5F));
            for (int i = 0; i < n; i++) puff(at.add(ball().scale(power * 0.35)), new Vec3(r() * 0.12, 0.1 + R.nextDouble() * (0.12 + power * 0.045), r() * 0.12), 0.6F + power * 0.12F, 0.06F, 24 + R.nextInt(22) + (huge ? 40 : 0), dim(c, 0.62F + R.nextFloat() * 0.35F), huge ? 0.66F : 0.48F);
         }
         float size = Math.min(9.5F, power * (full ? 2.0F : 2.5F)), turn = R.nextFloat() * 6.28F;
         Vec3 flat = new Vec3(at.x, Mth.floor(at.y + 0.3) + 0.03, at.z);
         List<int[]> cells = new ArrayList<>();
         int[] age = {0};
         survey(cells, flat, size);
         add(full ? 80 : 60, (b, t) -> {
            float k = IchigoFX.ease(t / 4), out = Mth.clamp((full ? 80 - t : 60 - t) / 24, 0, 1);
            b.drape(CRACK, cells, flat, size * k, turn, 0.02F, 0x100B08, 0.9F * out);
            if (t < 16) b.drape(EMBER, cells, flat, size * k, turn, 0.035F, ink.glow(), (huge ? 0.8F : 0.4F) * Mth.clamp(1 - t / 16, 0, 1));
         }, () -> {
            // the crater arrives a moment after the blow
            int now = ++age[0];
            if (now == 3 || now == 7 || now == 12) survey(cells, flat, size);
         });
      }
      if (huge) flash(at.add(0, 0.6, 0), power * 2.2F, ink, 12);
      else {
         Hit.star(at.add(0, 0.5, 0), new Vec3(0, 1, 0), 0.7F + 0.55F * power, 6, 17, ink.glow());
         Hit.lines(at.add(0, 0.3, 0), new Vec3(0, 1, 0), 0.6F + 0.45F * power, 14, ink.glow());
      }
      shock(at.add(0, 0.35, 0), new Vec3(0, 1, 0), power * (huge ? 3.4F : 2.5F), huge ? 22 : 13, 0xFFFFFF, ink.glow());
      int n = amount(8 + power * 4);
      for (int i = 0; i < n; i++) {
         Vec3 d = ball();
         spark(at.add(0, 0.5, 0), new Vec3(d.x, Math.abs(d.y) + 0.2, d.z).scale(0.45 + power * 0.07), 0.05F, 2.4F, 12 + R.nextInt(14), i % 3 == 0 ? 0xFFFFFF : ink.glow(), 0.045F);
      }
   }

   static void explode(Vec3 at, float power, IchigoFX.Ink ink) {
      boom(at, power, ink, true, true);
      Vec3 mid = at.add(0, power * 0.4, 0);
      int n = amount(30 + power * 5);
      for (int i = 0; i < n; i++) {
         Vec3 d = ball();
         d = new Vec3(d.x, Math.abs(d.y) * 1.25, d.z);
         flame(mid.add(d.scale(power * 0.3)), d.scale(0.16 + power * 0.055), 0.9F + power * 0.17F, 0.09F, 20 + R.nextInt(18), IchigoFX.mix(ink.edge(), ink.flame(), R.nextFloat()), ink.dark(), 0.9F);
      }
      // a ball of light that swells and tears
      add(26, (b, t) -> {
         float k = IchigoFX.ease(t / 10), a = Mth.clamp(1 - (t - 4) / 20, 0, 1);
         b.board(GLOW, mid, power * (0.6F + 2.4F * k), 0, ink.glow(), a);
         b.board(GLOW, mid, power * (0.4F + 1.3F * k), 0, 0xFFFFFF, a * a);
         b.board(FLARE, mid, power * (1.2F + 3.6F * k), 0.35F, ink.edge(), a * a);
      });
      add(20, (b, t) -> {
         float k = IchigoFX.ease(t / 20), a = 1 - t / 20;
         for (int i = 0; i < 4; i++) b.disc(RING, mid, new Vec3(Math.sin(i * 2.1), Math.cos(i * 1.3) * 0.8, Math.cos(i * 2.1)), power * (0.6F + 2.4F * k), i, i % 2 == 0 ? ink.glow() : 0xFFFFFF, a * 0.55F);
      });
   }

   // ------------------------------------------------------------------ light
   static void flash(Vec3 at, float size, IchigoFX.Ink ink, int life) {
      float turn = R.nextFloat() * 3;
      add(life, (b, t) -> {
         float a = 1 - t / life;
         b.board(GLOW, at, size * (0.7F + 0.5F * IchigoFX.ease(t / life)), 0, ink.glow(), a);
         b.board(FLARE, at, size * (1.5F + 0.4F * t / life), turn, 0xFFFFFF, a * a);
         b.board(GLOW, at, size * 0.45F, 0, 0xFFFFFF, a);
      });
   }

   static void shock(Vec3 at, Vec3 normal, float size, int life, int hot, int cool) {
      add(life, (b, t) -> {
         float k = IchigoFX.ease(t / life), a = 1 - t / life;
         b.disc(RING, at, normal, size * (0.12F + 0.88F * k), 0, hot, a);
         b.disc(RING, at, normal, size * (0.1F + 0.72F * k), 1, cool, a * 0.8F);
      });
   }

   static void cone(Vec3 at, Vec3 way, float size, IchigoFX.Ink ink) {
      Vec3 n = way.normalize();
      for (int i = 0; i < 4; i++) {
         int j = i;
         add(9 + i * 2, (b, t) -> {
            float life = 9 + j * 2, k = IchigoFX.ease(t / life);
            b.disc(RING, at.add(n.scale(-0.2 + j * 0.9 * (0.3 + k))), n, size * (0.25F + 0.75F * k) * (1 - j * 0.17F), 0, j == 0 ? 0xFFFFFF : ink.glow(), (1 - t / life) * 0.9F);
         });
      }
   }

   static void sparks(Vec3 at, float power, IchigoFX.Ink ink) {
      int n = amount(14 * power);
      for (int i = 0; i < n; i++) spark(at.add(ball().scale(0.15)), ball().scale(0.35 + 0.35 * R.nextDouble()).add(0, 0.12, 0), 0.035F, 1.6F, 8 + R.nextInt(10), i % 2 == 0 ? 0xFFFFFF : ink.glow(), 0.035F);
   }

   /** straight cuts hanging in the air, one after another */
   static void slash(Vec3 at, Vec3 view, float power, int count, IchigoFX.Ink ink) {
      Vec3 n = view.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : view.normalize();
      Vec3 x = n.cross(new Vec3(0, 1, 0)), side = (x.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : x).normalize(), up = side.cross(n).normalize();
      for (int i = 0; i < count; i++) {
         double a = count == 1 && power >= 5 ? 0.12 : R.nextDouble() * Math.PI;
         Vec3 dir = side.scale(Math.cos(a)).add(up.scale(Math.sin(a))).add(n.scale(r() * 0.35)).normalize();
         Vec3 mid = at.add(ball().scale(count == 1 ? 0.1 : power * 0.28));
         float len = power * (count == 1 ? 1.8F : 1.0F + R.nextFloat() * 0.7F), wait = count > 3 ? i * 0.35F : i * 1.2F, w = 0.045F + power * 0.028F;
         float life = 9 + (power >= 5 ? 5 : 0);
         add((int)(life + wait) + 1, (b, t0) -> {
            float t = t0 - wait;
            if (t < 0 || t > life) return;
            float grow = IchigoFX.ease(t / 2.2F), thin = 1 - IchigoFX.sat((t - 2) / (life - 2));
            Vec3 p = mid.subtract(dir.scale(len)), q = mid.add(dir.scale(len * (2 * grow - 1)));
            Vec3 c = p.lerp(q, 0.5);
            for (int s = 0; s < 2; s++) {
               Vec3 end = s == 0 ? p : q;
               b.ribbon(STREAK, c, end, w * 5 * thin, 0, ink.glow(), 0.85F * thin, 0.2F * thin);
               b.ribbon(STREAK, c, end, w * 2.2F * thin, 0, ink.edge(), 1, 0.6F);
               b.ribbon(STREAK, c, end, w * thin, 0, 0xFFFFFF, 1, 1);
            }
         });
      }
      int n2 = amount(count * 3);
      for (int i = 0; i < n2; i++) spark(at.add(ball().scale(0.4)), ball().scale(0.5), 0.03F, 2, 7 + R.nextInt(6), ink.edge(), 0.01F);
   }

   static void bolt(Vec3 at, IchigoFX.Ink ink, int life) {
      Vec3 from = at.add(r() * 7, 15 + R.nextDouble() * 6, r() * 7);
      int seed = R.nextInt(9999);
      add(life, (b, t) -> {
         float a = t < 1 ? 1 : (1 - t / life) * (((int)t & 1) == 0 ? 1 : 0.55F);
         Matrix4f m = b.at(at);
         Vec3 d = from.subtract(at);
         VertexConsumer q = b.out.getBuffer(IchigoFX.Paint.PEN);
         NineFX.bolt(q, m, ink, (float)d.x, (float)d.y, (float)d.z, 0, 0, 0, seed + (int)(t / 2), 0.13F, a);
         NineFX.bolt(q, m, ink, (float)d.x, (float)d.y, (float)d.z, (float)(d.z * 0.2), 0, (float)(d.x * 0.2), seed + 77 + (int)(t / 2), 0.06F, a * 0.8F);
         b.board(GLOW, at, 2.6F, 0, ink.glow(), a * 0.8F);
      });
      sparks(at, 0.8F, ink);
   }

   static void pillar(Vec3 at, float power, int life, IchigoFX.Ink ink) {
      float tall = 16 + power * 22;
      add(life, (b, t) -> {
         float in = IchigoFX.ease(t / 5), out = Mth.clamp((life - t) / (life * 0.55F), 0, 1), w = power * 1.5F * (0.35F + 0.65F * in) * (0.25F + 0.75F * out) * (1 + 0.08F * Mth.sin(t * 2.3F));
         Vec3 foot = b.behind(at, 0.9), top = foot.add(0, tall * in, 0), mid = foot.add(0, tall * in * 0.4, 0);
         b.ribbon(STREAK, foot, mid, w * 2.6F, w * 2.3F, ink.glow(), out * 0.8F, out * 0.6F);
         b.ribbon(STREAK, mid, top, w * 2.3F, w * 0.5F, ink.glow(), out * 0.6F, 0);
         b.ribbon(STREAK, foot, mid, w * 1.3F, w * 1.1F, ink.edge(), out, out * 0.8F);
         b.ribbon(STREAK, mid, top, w * 1.1F, 0, ink.edge(), out * 0.8F, 0);
         b.ribbon(STREAK, foot, mid, w * 0.6F, w * 0.4F, 0xFFFFFF, out, out);
         for (int i = 0; i < 5; i++) {
            float k = (t * 0.045F + i / 5F) % 1;
            b.disc(RING, at.add(0, tall * 0.6 * k, 0), new Vec3(0, 1, 0), w * (1.7F + 1.6F * k), 0, ink.glow(), out * (1 - k) * 0.8F);
         }
         b.disc(GLOW, at.add(0, 0.15, 0), new Vec3(0, 1, 0), w * 5, 0, ink.glow(), out * 0.8F);
      }, () -> {
         for (int i = 0; i < amount(3 * power); i++) {
            double a = R.nextDouble() * 6.28, d = power * (1 + R.nextDouble() * 1.4);
            spark(at.add(Math.cos(a) * d, R.nextDouble() * 2, Math.sin(a) * d), new Vec3(0, 0.6 + R.nextDouble() * 0.9, 0), 0.05F, 2.2F, 14 + R.nextInt(8), ink.glow(), -0.01F);
         }
      });
   }

   static void aura(Cinema.Play p, float power, int life, IchigoFX.Ink ink) {
      aura(() -> p.t >= p.script.length || p.cut().hidden ? null : p.actor(), power, life, ink);
   }

   static void gather(LivingEntity e, int form, int ticks, float power) {
      IchigoFX.Ink ink = ink(form);
      aura(() -> e.isRemoved() ? null : e, 0.7F + 1.1F * power, ticks + 26, ink);
      add(ticks, (b, t) -> {
         // light drawn in from all round
         Vec3 mid = e.getPosition(b.partial).add(0, e.getBbHeight() * 0.55, 0);
         float k = t / ticks;
         for (int i = 0; i < 22; i++) {
            float u = (t * 0.055F + IchigoFX.hash(i + 90)) % 1, an = i * 2.4F, y = IchigoFX.hash(i + 140) * 2.4F - 0.9F;
            Vec3 d = new Vec3(Mth.cos(an), y * 0.55, Mth.sin(an));
            double far = 4.6 * (1 - u * u);
            b.ribbon(STREAK, mid.add(d.scale(far)), mid.add(d.scale(far + 0.9 * u + 0.2)), 0.05F, 0, i % 3 == 0 ? 0xFFFFFF : ink.glow(), u * power, 0);
         }
         b.board(GLOW, mid, 0.5F + 2.4F * k * k, 0, ink.glow(), k * 0.8F * power);
         b.board(FLARE, mid, 0.4F + 2.2F * k * k, t * 0.06F, 0xFFFFFF, k * k * 0.7F * power);
      });
   }

   static void reveal(LivingEntity e, int form, float power) {
      IchigoFX.Ink ink = ink(form);
      Vec3 at = e.position();
      boom(at, 2.6F * power, ink, false, power > 0.9F);
      pillar(at, 0.95F * power, 26, ink);
      Vec3 mid = at.add(0, 1, 0);
      cone(mid, new Vec3(0, 1, 0), 4.5F * power, ink);
      BlockState g = ground(at);
      for (int i = 0; i < amount(16 * power); i++) {
         double a = R.nextDouble() * 6.28, d = 1.2 + R.nextDouble() * 2;
         chunk(g, at.add(Math.cos(a) * d, 0.3, Math.sin(a) * d), new Vec3(Math.cos(a) * 0.13, 0.4 + R.nextDouble() * 0.35, Math.sin(a) * 0.13), 0.1F + R.nextFloat() * 0.26F, 50);
      }
      if (power > 0.9F) {
         bolt(at.add(2.4, 0, 1), ink, 9);
         bolt(at.add(-2, 0, -1.8), ink, 11);
      }
   }

   /** the same without a film running: a sky somebody has put out with his own hands */
   static void dusk(float how, int ticks, int tint) {
      darkGoal = how;
      darkTicks = keep = ticks;
      darkTint = tint;
   }

   static void darken(float how, int ticks, int form) {
      darkGoal = how;
      darkTicks = ticks;
      darkTint = IchigoFX.mix(0x000000, ink(form).dark(), 0.22F);
   }

   static void aura(java.util.function.Supplier<LivingEntity> who, float power, int life, IchigoFX.Ink ink) {
      int[] n = {0};
      add(life, (b, t) -> {
         LivingEntity e = who.get();
         if (e == null) return;
         float a = Math.min(1, t / 5) * Mth.clamp((life - t) / 8, 0, 1), beat = 1 + 0.1F * Mth.sin(t * 1.9F);
         Vec3 at = e.getPosition(b.partial), mid = at.add(0, e.getBbHeight() * 0.55, 0);
         b.board(GLOW, b.behind(mid, 0.9), (1.7F + power * 0.75F) * beat, 0, ink.glow(), a * 0.6F);
         double near = mid.distanceToSqr(b.eye);
         b.disc(RING, at.add(0, 0.1, 0), new Vec3(0, 1, 0), (1.1F + power) * (0.4F + (t * 0.09F) % 1), 0, ink.glow(), a * (1 - (t * 0.09F) % 1));
         // tongues that lick upwards all round him
         for (int i = 0; i < 9; i++) {
            float k = (t * (0.055F + 0.02F * IchigoFX.hash(i)) + IchigoFX.hash(i + 50)) % 1, an = i * 2.4F + t * 0.05F, d = 0.5F + 0.22F * power * IchigoFX.hash(i + 9);
            Vec3 q = at.add(Mth.cos(an) * d, 0.1 + k * 2.3, Mth.sin(an) * d);
            b.ribbon(STREAK, q, q.add(Mth.cos(an) * -0.12, 0.8 + power * 0.5 * (1 - k), Mth.sin(an) * -0.12), 0.24F * (1 - k * 0.6F), 0, i % 3 == 0 ? ink.edge() : ink.glow(), a * (1 - k) * (q.add(0, mid.y - q.y, 0).distanceToSqr(b.eye) < near ? 0.28F : 0.9F), 0);
         }
      }, () -> {
         LivingEntity e = who.get();
         if (e == null) return;
         Vec3 at = e.position();
         for (int i = 0; i < amount(1.6 * power); i++) flame(at.add(r() * 0.55, 0.2 + R.nextDouble() * 1.5, r() * 0.55), new Vec3(r() * 0.03, 0.09 + R.nextDouble() * 0.12, r() * 0.03), 0.34F, 0.015F, 10 + R.nextInt(8), ink.flame(), ink.dark(), 0.5F);
         if (++n[0] % 3 == 0 && power > 1.2F) {
            BlockState g = ground(at);
            double a = R.nextDouble() * 6.28, d = 1 + R.nextDouble() * 2.6;
            Chunk c = chunk(g, at.add(Math.cos(a) * d, 0.1, Math.sin(a) * d), new Vec3(0, 0.36 + R.nextDouble() * 0.14, 0), 0.1F + R.nextFloat() * 0.22F, 34);
            if (c != null) c.spin *= 0.4F;
         }
      });
   }

   private static Vec3 muzzle(LivingEntity e, Vec3 to, float partial) {
      Vec3 a = e.getPosition(partial).add(0, e.getBbHeight() * 0.78, 0), d = to.subtract(a);
      return a.add(d.normalize().scale(1.05));
   }

   private static void beam(Cinema.Play p, Vec3 to, float w, int life, IchigoFX.Ink ink) {
      add(life, (b, t) -> {
         LivingEntity e = p.actor();
         if (e == null) return;
         Vec3 from = muzzle(e, to, b.partial);
         float in = IchigoFX.ease(t / 4), out = Mth.clamp((life - t) / 6, 0, 1), k = w * (0.5F + 0.5F * in) * out * (1 + 0.09F * Mth.sin(t * 2.7F));
         Vec3 end = from.lerp(to, in), d = end.subtract(from);
         Vec3 n = d.normalize(), x = n.cross(new Vec3(0, 1, 0)), sx = (x.lengthSqr() < 0.001 ? new Vec3(1, 0, 0) : x).normalize(), sy = sx.cross(n);
         b.ribbon(STREAK, from, end, k * 2.1F, k * 3.1F, ink.glow(), 0.75F, 0.85F);
         b.ribbon(STREAK, from, end, k * 1.35F, k * 2.0F, ink.flame(), 0.95F, 1);
         b.ribbon(STREAK, from, end, k * 0.85F, k * 1.25F, ink.edge(), 1, 1);
         b.ribbon(STREAK, from, end, k * 0.5F, k * 0.75F, 0xFFFFFF, 1, 1);
         // two serpents wound round it
         for (int s = 0; s < 3; s++) {
            Vec3 last = null;
            for (int i = 0; i <= 26; i++) {
               float q = i / 26F, a = q * 15 - t * 0.9F + s * 2.094F, rr = k * (0.8F + 0.5F * q);
               Vec3 pt = from.add(d.scale(q)).add(sx.scale(Math.cos(a) * rr)).add(sy.scale(Math.sin(a) * rr));
               if (last != null) b.ribbon(STREAK, last, pt, 0.13F * w, 0.13F * w, s == 0 ? 0xFFFFFF : ink.glow(), out, out);
               last = pt;
            }
         }
         for (int i = 0; i < 6; i++) {
            float q = (t * 0.075F + i / 6F) % 1;
            b.disc(RING, from.add(d.scale(q)), n, k * (1.2F + 2.0F * q), 0, i % 2 == 0 ? 0xFFFFFF : ink.glow(), out * (1 - q) * 0.9F);
         }
         b.board(GLOW, from, k * 3.2F, 0, ink.glow(), out);
         b.board(FLARE, from, k * 4.6F, t * 0.13F, 0xFFFFFF, out * 0.8F);
         if (in > 0.9F) {
            b.board(GLOW, to, k * (4.4F + 0.05F * t), 0, ink.glow(), out);
            b.board(GLOW, to, k * 2.4F, 0, 0xFFFFFF, out);
         }
      }, () -> {
         for (int i = 0; i < amount(7); i++) {
            double a = R.nextDouble() * 6.28, s = 0.35 + R.nextDouble() * 0.5;
            Vec3 v = new Vec3(Math.cos(a) * s, 0.1 + R.nextDouble() * 0.45, Math.sin(a) * s);
            if (i % 2 == 0) spark(to.add(0, 0.4, 0), v.scale(1.7), 0.06F, 2.5F, 14, ink.glow(), 0.03F);
            else puff(to.add(v.scale(2)), v, 1.1F, 0.09F, 30 + R.nextInt(14), dust(ground(to), to), 0.55F);
         }
         BlockState g = ground(to);
         for (int i = 0; i < amount(2); i++) chunk(g, to.add(r() * 3, 0.4, r() * 3), new Vec3(r() * 0.4, 0.5 + R.nextDouble() * 0.5, r() * 0.4), 0.15F + R.nextFloat() * 0.45F, 60);
      });
   }

   static void wave(Vec3 from, Vec3 to, float power, int life, boolean cross, IchigoFX.Ink ink) {
      Vec3 way = to.subtract(from).normalize(), side0 = way.cross(new Vec3(0, 1, 0)), side = (side0.lengthSqr() < 0.001 ? new Vec3(1, 0, 0) : side0).normalize(), up = side.cross(way).normalize();
      float R0 = 1.6F + power * 0.62F;
      add(life + 5, (b, t) -> {
         float k = t / life, out = Mth.clamp((life + 5 - t) / 5, 0, 1), size = R0 * (0.45F + 0.55F * IchigoFX.ease(t / 5));
         Vec3 mid = from.lerp(to, Math.min(1, k)).add(up.scale(size * 0.45));
         for (int w = 0; w < (cross ? 2 : 1); w++) {
            double lean = cross ? (w == 0 ? 0.75 : -0.75) : 0.22;
            Vec3 h = up.scale(Math.cos(lean)).add(side.scale(Math.sin(lean)));
            for (int layer = 0; layer < 4; layer++) {
               int c = layer == 0 ? ink.glow() : layer == 1 ? ink.dark() : layer == 2 ? ink.flame() : 0xFFFFFF;
               float outer = layer == 0 ? 1.16F : layer == 1 ? 1.04F : 1.0F, deep = layer == 0 ? 0.75F : layer == 1 ? 0.56F : layer == 2 ? 0.34F : 0.13F, a = out * (layer == 0 ? 0.4F : 0.97F);
               Vec3 lo = null, li = null;
               for (int i = 0; i <= 26; i++) {
                  double an = (i / 26.0 * 2 - 1) * 1.42;
                  double thick = deep * Math.pow(Math.cos(an), 0.8);
                  Vec3 o = mid.add(way.scale(Math.cos(an) * size * outer - size * 0.4)).add(h.scale(Math.sin(an) * size * 1.35 * outer));
                  Vec3 in = mid.add(way.scale((Math.cos(an) - thick) * size * outer - size * 0.4)).add(h.scale(Math.sin(an) * size * 1.35 * outer * (1 - thick * 0.25)));
                  if (lo != null) b.solid(lo, o, in, li, c, a);
                  lo = o;
                  li = in;
               }
            }
         }
         b.board(GLOW, mid, size * 2.1F, 0, ink.glow(), out * 0.6F);
         for (int i = 0; i < 9; i++) {
            Vec3 q = mid.add(side.scale((IchigoFX.hash(i * 5) - 0.5) * size * 1.3)).add(up.scale((IchigoFX.hash(i * 5 + 1) - 0.35) * size * 2));
            b.ribbon(STREAK, q, q.subtract(way.scale(size * (1.5 + 2 * IchigoFX.hash(i * 5 + 2)))), 0.16F, 0.02F, i % 2 == 0 ? ink.edge() : ink.glow(), out * 0.9F, 0);
         }
      });
      // the trench it burns
      add(life + 40, (b, t) -> {
         float k = Math.min(1, t / life), a = Mth.clamp((life + 40 - t) / 36, 0, 1);
         Vec3 end = from.lerp(to, k);
         Vec3 lift = new Vec3(0, 0.15, 0);
         b.plane(STREAK, from.lerp(end, 0.5).add(lift), side.scale(0.5 + power * 0.09), end.subtract(from).scale(0.5), ink.glow(), a);
      });
   }

   static void coffin(Vec3 at, int life, double w, double tall) {
      IchigoFX.Ink ink = IchigoFX.ink(43);
      add(life, (b, t) -> {
         float g = IchigoFX.ease(t / 15), out = Mth.clamp((life - t) / 5, 0, 1), y = (float)tall * g;
         // walls climb out of the ground, then the lid
         Vec3[] c = {at.add(-w, 0, -w), at.add(w, 0, -w), at.add(w, 0, w), at.add(-w, 0, w)};
         Vec3 h = new Vec3(0, y, 0);
         float solid = IchigoFX.sat((t - 6) / 8);
         for (int i = 0; i < 4; i++) {
            Vec3 p = c[i], q = c[(i + 1) % 4];
            b.solid(p, q, q.add(h), p.add(h), i % 2 == 0 ? 0x07040D : 0x0D0717, (0.35F + 0.6F * solid) * out);
         }
         if (g > 0.98F) b.solid(c[0].add(h), c[1].add(h), c[2].add(h), c[3].add(h), 0x120A20, 0.95F * out);
         for (int i = 0; i < 4; i++) {
            Vec3 p = c[i], q = c[(i + 1) % 4];
            b.ribbon(STREAK, p, p.add(h), 0.22F, 0.22F, ink.glow(), out, out);
            b.ribbon(STREAK, p.add(h), q.add(h), 0.2F, 0.2F, ink.glow(), out, out);
            // seals crawling over it
            for (int j = 0; j < 4; j++) {
               float k = (t * 0.03F + j * 0.25F) % 1;
               Vec3 a1 = p.lerp(q, 0.05).add(0, y * k, 0), a2 = p.lerp(q, 0.95).add(0, y * k, 0);
               b.ribbon(STREAK, a1, a2, 0.06F, 0.06F, ink.flame(), out * solid * 0.7F * (1 - k), out * solid * 0.7F * (1 - k));
            }
         }
         b.disc(RING, at.add(0, 0.08, 0), new Vec3(0, 1, 0), 5.5F * g, t * 0.03F, ink.glow(), out);
         b.disc(RING, at.add(0, 0.1, 0), new Vec3(0, 1, 0), 7.5F * g, -t * 0.02F, ink.flame(), out * 0.7F);
      }, () -> {
         double a = R.nextDouble() * 6.28;
         for (int i = 0; i < amount(2); i++) flame(at.add(Math.cos(a + i * 2) * w * 1.2, R.nextDouble() * tall, Math.sin(a + i * 2) * w * 1.2), new Vec3(0, 0.08, 0), 0.6F, 0.02F, 20, ink.flame(), 0x05020A, 0.5F);
      });
   }

   static void rod(Vec3 at, int i, int life, IchigoFX.Ink ink) {
      double a = i * 2.39996, up = ((i * 0.618) % 1) * 1.4 - 0.35;
      Vec3 way = new Vec3(Math.cos(a), up, Math.sin(a)).normalize();
      add(life, (b, t) -> {
         float k = IchigoFX.sat(t / 3), out = Mth.clamp((life - t) / 5, 0, 1);
         Vec3 tip = at.add(way.scale(9 * (1 - k * k) - 0.7)), tail = tip.add(way.scale(4.2));
         b.ribbon(STREAK, tip, tail, 0.42F, 0.42F, ink.glow(), out, out * 0.6F);
         b.ribbon(STREAK, tip, tail, 0.2F, 0.2F, ink.edge(), out, out);
         b.ribbon(STREAK, tip, tail, 0.09F, 0.09F, 0xFFFFFF, out, out);
         float r = (t - 3) / 7;
         if (r > 0 && r < 1) b.disc(RING, at.add(way.scale(0.8)), way, 0.4F + 1.8F * r, 0, ink.edge(), 1 - r);
         b.board(GLOW, tail, 0.8F, 0, ink.glow(), out * 0.8F);
      });
   }

   static void dragons(Vec3 at, int life, IchigoFX.Ink ink) {
      add(life + 6, (b, t) -> {
         Matrix4f m = b.at(at).scale(2.1F);
         VertexConsumer q = b.out.getBuffer(IchigoFX.Paint.PEN);
         for (int i = 0; i < 5; i++) NineFX.dragon(q, m, t * 0.92F, i, 1, 4.6F);
         b.board(GLOW, at.add(0, 4, 0), 13, 0, ink.glow(), 0.35F * Math.min(1, t / 8));
      }, () -> {
         for (int i = 0; i < amount(5); i++) {
            double a = R.nextDouble() * 6.28;
            Vec3 p = at.add(Math.cos(a) * 8.5, 0.3, Math.sin(a) * 8.5);
            puff(p, new Vec3(Math.cos(a) * 0.1, 0.12, Math.sin(a) * 0.1), 1, 0.07F, 30, dust(ground(p), p), 0.6F);
            if (i % 2 == 0) chunk(ground(p), p, new Vec3(r() * 0.2, 0.5 + R.nextDouble() * 0.5, r() * 0.2), 0.2F + R.nextFloat() * 0.5F, 60);
         }
      });
   }

   /** the marks a vanishing step leaves: upright strokes and a puff */
   static void vanish(Vec3 at, float power, IchigoFX.Ink ink) {
      float seed = R.nextFloat() * 6;
      add(8, (b, t) -> {
         float a = 1 - t / 8;
         for (int i = 0; i < 10; i++) {
            float an = seed + i * 2.4F, d = 0.15F + 0.5F * IchigoFX.hash(i + 3), tall = (0.7F + 1.6F * IchigoFX.hash(i + 13)) * power;
            Vec3 p = at.add(Mth.cos(an) * d, -0.9 + 1.7 * IchigoFX.hash(i + 21), Mth.sin(an) * d);
            b.ribbon(STREAK, p, p.add(0, tall * (0.4 + 0.6 * a), 0), 0.07F * a, 0.01F, i % 3 == 0 ? 0xFFFFFF : i % 3 == 1 ? ink.edge() : ink.glow(), a, a * 0.4F);
         }
         b.disc(RING, at.add(0, -0.9, 0), new Vec3(0, 1, 0), 0.5F + 1.7F * power * IchigoFX.ease(t / 8), 0, 0xFFFFFF, a * 0.7F);
      });
      int c = dust(ground(at), at);
      for (int i = 0; i < amount(7); i++) puff(at.add(r() * 0.4, -0.7 + R.nextDouble() * 0.5, r() * 0.4), new Vec3(r() * 0.13, 0.02, r() * 0.13), 0.4F, 0.035F, 14 + R.nextInt(8), IchigoFX.mix(c, 0xFFFFFF, 0.35F), 0.5F);
   }

   // ------------------------------------------------------------------ afterimages
   /** the outline of a fighter as he was, kept as bare quads */
   private static final class Ghost {
      LivingEntity who;
      float[] shape;
      Vec3 at;
      List<Vec3> more;
      float yaw;
      int age, life, color;
      float alpha;
   }

   static void ghost(LivingEntity e, List<Vec3> more, int life, int color, float alpha) {
      if (e == null || ghosts.size() > 14) return;
      Ghost g = new Ghost();
      g.who = e;
      g.at = new Vec3(e.xo, e.yo, e.zo);
      g.more = more;
      g.life = life;
      g.color = color;
      // robes are many layers of light: a pale outline has to be thin or it turns into a white block
      float pale = ((color >> 16 & 255) + (color >> 8 & 255) + (color & 255)) / 765F;
      g.alpha = pale > 0.6F ? Math.min(alpha, 0.24F) : alpha;
      if (pale > 0.6F) g.color = IchigoFX.mix(color, 0x5A30C0, color == 0xDDEBFF || (color >> 8 & 255) > (color & 255) ? 0 : 0.45F);
      ghosts.add(g);
   }

   static boolean capturing() { return capturing; }

   private static final class Tracer implements VertexConsumer {
      float[] data = new float[4096];
      int n;

      @Override public VertexConsumer vertex(double x, double y, double z) {
         if (n + 3 > data.length) {
            if (data.length > 1 << 19) return this;
            data = java.util.Arrays.copyOf(data, data.length * 2);
         }
         data[n++] = (float)x;
         data[n++] = (float)y;
         data[n++] = (float)z;
         return this;
      }
      @Override public VertexConsumer color(int r, int g, int b, int a) { return this; }
      @Override public VertexConsumer uv(float u, float v) { return this; }
      @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
      @Override public VertexConsumer uv2(int u, int v) { return this; }
      @Override public VertexConsumer normal(float x, float y, float z) { return this; }
      @Override public void endVertex() {}
      @Override public void defaultColor(int r, int g, int b, int a) {}
      @Override public void unsetDefaultColor() {}
   }

   private static void trace(Ghost g, float partial) {
      Tracer t = new Tracer(), none = new Tracer();
      capturing = true;
      try {
         PoseStack s = new PoseStack();
         MC.getEntityRenderDispatcher().getRenderer(g.who).render(g.who, g.who.getYRot(), partial, s,
            type -> type.mode() == VertexFormat.Mode.QUADS && type.format() == DefaultVertexFormat.NEW_ENTITY && !type.toString().contains("glint") ? t : none, 0xF000F0);
      } catch (RuntimeException x) {
         t.n = 0;
      } finally {
         capturing = false;
      }
      g.shape = java.util.Arrays.copyOf(t.data, t.n - t.n % 12);
   }

   private static void draw(Brush b, Ghost g) {
      float t = g.age + b.partial, a = g.alpha * Mth.clamp(1 - t / g.life, 0, 1);
      if (a <= 0.01F) return;
      VertexConsumer q = b.out.getBuffer(SILHOUETTE);
      List<Vec3> where = g.more == null ? List.of(g.at) : g.more;
      for (int k = 0; k < where.size(); k++) {
         Matrix4f m = b.at(where.get(k));
         if (g.more != null) m.rotateY(k * 1.9F);
         for (int i = 0; i + 2 < g.shape.length; i += 3) IchigoFX.pt(q, m, g.shape[i], g.shape[i + 1], g.shape[i + 2], g.color, a);
      }
   }


   private static final class Ghosts extends RenderType {
      private Ghosts() { super("denji_ghost", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, false, () -> {}, () -> {}); }
      static final RenderType TYPE = create("denji_ghost", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 65536, false, true,
         CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setCullState(CULL).setTransparencyState(LIGHTNING_TRANSPARENCY).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
   }

   // ------------------------------------------------------------------ the script's cues
   static void event(Cinema.Play p, Script.Ev e, Vec3 actor, Vec3 body, Vec3 at) {
      IchigoFX.Ink ink = ink(p.scene.form());
      LivingEntity a = p.actor(), v = p.victim();
      Vec3 way = body.subtract(actor.add(0, 1, 0));
      Vec3 dir = way.horizontalDistanceSqr() < 0.01 ? p.ground.dir() : way.normalize();
      switch (e.kind()) {
         case HIT -> {
            flash(body, 0.9F + 4 * e.power(), ink, 5);
            sparks(body, 0.5F + 3 * e.power(), ink);
         }
         case BOOM -> {
            boom(at, e.power(), ink, e.arg() == 0, false);
            if (!p.ground.dig() && e.arg() == 0) pretend(at, e.power());
         }
         case FINAL -> {
            // Jin's last blow is a cut: the light must not swallow it
            if (Sung.is(p.scene.form())) SungFX.end(at, dir, e.power(), p.scene.form(), ink);
            else explode(at, Jin.is(p.scene.form()) ? e.power() * 0.45F : e.power(), ink);
            if (!p.ground.dig()) pretend(at, e.power());
         }
         case SHOCK -> {
            Vec3 n = e.arg() == 0 ? new Vec3(0, 1, 0) : e.arg() == 3 ? dir.add(0, -1, 0) : p.cut().pose == Script.Pose.FLY ? p.ground.dir() : dir;
            shock(at, n, e.power(), 9 + (int)Math.min(14, e.power()), 0xFFFFFF, ink.glow());
            if (e.arg() != 0 && e.power() > 2) cone(at, n, e.power() * 0.85F, ink);
         }
         case VANISH -> {
            vanish(at, e.power(), ink);
            if (e.at() == null) ghost(a, null, 9, ink.glow(), 0.5F);
         }
         case AURA -> aura(p, e.power(), e.arg(), ink);
         case SLASH -> {
            Vec3 look = MC.gameRenderer.getMainCamera().getPosition().subtract(body);
            slash(body, look, e.power(), Math.max(1, e.arg()), ink);
         }
         case BOLT -> bolt(at, ink, Math.max(4, e.arg()));
         case BEAM -> beam(p, at, e.power(), e.arg(), p.scene.form() == 22 ? Strike.GRANREY : ink);
         case WAVE -> wave(actor.add(0, 0.4, 0), at.add(0, 0.4, 0), e.power(), Math.max(4, e.arg()), p.scene.form() == 21, ink);
         case PILLAR -> pillar(at, e.power(), e.arg(), ink);
         case DOME -> {
            if (p == Cinema.mine()) {
               darken(Math.min(0.86F, 0.6F * e.power()), e.arg(), p.scene.form());
            }
         }
         case CLONES -> {
            List<Vec3> many = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
               double an = R.nextDouble() * 6.28;
               many.add(body.add(Math.cos(an) * 2.5, -0.9 + r() * 1.3, Math.sin(an) * 2.5));
            }
            ghost(a, many, Math.max(4, e.arg()), ink.glow(), 0.55F);
         }
         case COFFIN -> coffin(at, e.arg(), 2.7, 7.4);
         case RODS -> rod(at, (int)e.power(), e.arg(), ink);
         case ART -> CineArt.play(p, e, actor, body, at, ink);
         case DRAGONS -> dragons(at, e.arg(), ink);
         case SPARKS -> sparks(body, e.power() * 1.4F, ink);
         default -> {}
      }
   }

   /** where the world may not be broken, it still looks as if it were */
   private static void pretend(Vec3 at, float power) {
      BlockState g = ground(at);
      if (g == null) return;
      quake(new Saga.Quake(at, new Vec3(0, -1, 0), power, true, new int[]{Block.getId(g)}));
   }

   /** what goes with movement */
   static void accompany(Cinema.Play p, Script.Cut c, Vec3 actor, Vec3 v0, Vec3 v1) {
      IchigoFX.Ink ink = ink(p.scene.form());
      LivingEntity v = p.victim(), a = p.actor();
      Vec3 d = v1.subtract(v0);
      double speed = d.length();
      if (p.t > c.start && speed > 0.45 && v != null) {
         Vec3 mid = v1.add(0, v.getBbHeight() * 0.5, 0);
         if (p.t % 2 == 0) shock(mid, d, 1.3F + (float)Math.min(2.2, speed * 0.7), 8, 0xFFFFFF, ink.glow());
         for (int i = 0; i < amount(4); i++) {
            Vec3 q = mid.subtract(d.scale(R.nextDouble())).add(ball().scale(0.45));
            spark(q, d.scale(0.12), 0.05F, 7, 7, i % 2 == 0 ? 0xFFFFFF : ink.glow(), 0);
            if (i % 2 == 0) puff(q, d.scale(0.05).add(ball().scale(0.04)), 0.45F, 0.05F, 20 + R.nextInt(10), dim(0xE6E1D8, shade(q)), 0.4F);
         }
         BlockState g = MC.level.getBlockState(BlockPos.containing(v1.x, v1.y - 0.5, v1.z));
         // skimming the ground: a wake of dust to both sides
         if (!g.isAir() && g.getFluidState().isEmpty()) for (int s = -1; s <= 1; s += 2) {
            Vec3 side = d.normalize().cross(new Vec3(0, 1, 0)).scale(s * 0.22);
            for (int i = 0; i < amount(2); i++) puff(v1.add(0, 0.3, 0).subtract(d.scale(R.nextDouble())), side.add(0, 0.08 + R.nextDouble() * 0.1, 0), 0.8F, 0.08F, 30 + R.nextInt(14), dust(g, v1), 0.62F);
         }
      }
      if (a != null && p.t > c.start) {
         Vec3 m = new Vec3(a.getX() - a.xo, a.getY() - a.yo, a.getZ() - a.zo);
         if (m.length() > 0.9 && !c.hidden) {
            for (int i = 0; i < amount(6); i++) {
               Vec3 q = actor.add(0, 1, 0).subtract(m.scale(R.nextDouble())).add(ball().scale(0.4));
               flame(q, m.scale(0.05), 0.55F, 0.02F, 10 + R.nextInt(6), ink.flame(), ink.dark(), 0.75F);
               spark(q, m.scale(0.1), 0.06F, 8, 7, ink.edge(), 0);
            }
            if (!Jin.is(p.scene.form()) && !Sung.is(p.scene.form())) ghost(a, null, 7, ink.glow(), 0.42F); // his own wake is drawn in JinFX
         }
      }
      if (c.pose == Script.Pose.LIE && c.tilt != 0 && p.t % 2 == 0) sparks(v1.add(0, 0.4, 0), 0.6F, ink);
   }

   // ------------------------------------------------------------------ time
   static void clear() {
      puffs.clear();
      streaks.clear();
      chunks.clear();
      live.clear();
      ghosts.clear();
      dark = darkO = 0;
      darkTicks = 0;
   }

   static void tick() {
      breathe();
      darkO = dark;
      if (darkTicks > 0) darkTicks--;
      else if (Cinema.mine() != null && Cinema.mine().script.kind == Script.FINISHER && Cinema.mine().t < Cinema.mine().script.fatal()) {
         // light needs something to shine against
         BlockPos here = MC.player.blockPosition();
         darkGoal = 0.2F * Mth.clamp((MC.level.getMaxLocalRawBrightness(here) - 4) / 8F, 0, 1);
         darkTicks = 2;
         darkTint = IchigoFX.mix(0x000000, ink(Cinema.mine().script.form).dark(), 0.22F);
      }
      if (keep > 0) keep--;
      else if (Cinema.mine() == null && !Cinema.riting()) darkTicks = 0;
      dark += ((darkTicks > 0 ? darkGoal : 0) - dark) * 0.24F;
      if (dark < 0.004F) dark = 0;
      puffs.removeIf(q -> {
         q.o = q.p;
         q.p = q.p.add(q.v);
         q.v = q.v.scale(q.drag).add(0, q.rise, 0);
         q.size += q.grow;
         q.grow *= 0.94F;
         q.turn += q.spin;
         return ++q.age >= q.life;
      });
      streaks.removeIf(s -> {
         s.o = s.p;
         s.p = s.p.add(s.v);
         s.v = s.v.scale(0.93).add(0, -s.fall, 0);
         return ++s.age >= s.life;
      });
      chunks.removeIf(c -> {
         c.o = c.p;
         c.turnO = c.turn;
         if (!c.still) {
            c.v = c.v.scale(c.lift > 0 ? 0.93 : 0.985).add(0, -0.052 + (c.life - c.age > 16 ? c.lift : 0), 0);
            c.turn += c.spin;
            Vec3 n = c.p.add(c.v);
            BlockPos q = BlockPos.containing(n.x, n.y - c.size * 0.4, n.z);
            if (!MC.level.getBlockState(q).getCollisionShape(MC.level, q).isEmpty()) {
               if (c.v.y < -0.22) {
                  c.v = new Vec3(c.v.x * 0.5, -c.v.y * 0.32, c.v.z * 0.5);
                  c.spin *= 0.55F;
                  if (c.size > 0.4F) puff(c.p, new Vec3(0, 0.02, 0), 0.4F, 0.05F, 16, dust(c.state, c.p), 0.45F);
               } else {
                  c.v = Vec3.ZERO;
                  c.still = true;
               }
            } else c.p = n;
         }
         return ++c.age >= c.life || c.p.y < MC.level.getMinBuildHeight() - 20;
      });
      for (int i = live.size() - 1; i >= 0; i--) if (++live.get(i).age >= live.get(i).life) live.remove(i);
      for (Fx f : List.copyOf(live)) f.tick();
      ghosts.removeIf(g -> ++g.age >= g.life);
   }

   // ------------------------------------------------------------------ drawing
   @SubscribeEvent
   public static void stage(RenderLevelStageEvent e) {
      if (MC.level == null) return;
      if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
         LuffyFX.view(e.getPoseStack().last().pose());
         float d = Mth.lerp(e.getPartialTick(), darkO, dark);
         if (d > 0.01F) night(d);
      } else if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
         if (!chunks.isEmpty()) rubble(e);
      } else if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
         if (live.isEmpty() && puffs.isEmpty() && streaks.isEmpty() && ghosts.isEmpty()) return;
         paint(e);
      }
   }

   /** put out the world and leave only the fighters and their light */
   private static void night(float alpha) {
      RenderSystem.backupProjectionMatrix();
      RenderSystem.setProjectionMatrix(new Matrix4f(), VertexSorting.ORTHOGRAPHIC_Z);
      PoseStack s = RenderSystem.getModelViewStack();
      s.pushPose();
      s.setIdentity();
      RenderSystem.applyModelViewMatrix();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableDepthTest();
      RenderSystem.depthMask(false);
      RenderSystem.disableCull();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      int r = darkTint >> 16 & 255, g = darkTint >> 8 & 255, b = darkTint & 255, a = (int)(255 * alpha);
      BufferBuilder q = Tesselator.getInstance().getBuilder();
      q.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
      q.vertex(-1, -1, 0).color(r, g, b, a).endVertex();
      q.vertex(1, -1, 0).color(r, g, b, a).endVertex();
      q.vertex(1, 1, 0).color(r, g, b, a).endVertex();
      q.vertex(-1, 1, 0).color(r, g, b, a).endVertex();
      BufferUploader.drawWithShader(q.end());
      RenderSystem.enableCull();
      RenderSystem.depthMask(true);
      RenderSystem.enableDepthTest();
      RenderSystem.disableBlend();
      s.popPose();
      RenderSystem.applyModelViewMatrix();
      RenderSystem.restoreProjectionMatrix();
   }

   private static void rubble(RenderLevelStageEvent e) {
      PoseStack s = e.getPoseStack();
      Vec3 eye = e.getCamera().getPosition();
      MultiBufferSource.BufferSource out = MC.renderBuffers().bufferSource();
      float partial = e.getPartialTick();
      boolean wang = MC.player != null && Client.local() != null && Wang.live(Client.local().form());
      Vec3 sight = wang ? MC.player.getPosition(partial).add(0, 1.2, 0).subtract(eye) : Vec3.ZERO;
      for (Chunk c : chunks) {
         Vec3 p = c.o.lerp(c.p, partial);
         if (p.distanceToSqr(eye) > 128 * 128 || !e.getFrustum().isVisible(new net.minecraft.world.phys.AABB(p, p).inflate(c.size))) continue;
         float t = c.age + partial, k = Mth.clamp((c.life - t) / 14, 0, 1);
         // never a clod right in front of the lens
         if (!c.slab) k *= (float)Mth.clamp((p.distanceTo(eye) - 1.2 - c.size) / 1.8, 0, 1);
         if (wang) {
            // nor one between the lens and him
            double far = sight.lengthSqr(), u = far < 0.01 ? 0 : Mth.clamp(p.subtract(eye).dot(sight) / far, 0, 1);
            k *= (float)Mth.clamp((p.add(0, c.slab ? c.size * 0.2 : 0, 0).distanceTo(eye.add(sight.scale(u))) - c.size * 0.75 - 0.25 - 0.8 * (1 - u)) / 0.8, 0, 1);
         }
         if (k <= 0) continue;
         s.pushPose();
         s.translate(p.x - eye.x, p.y - eye.y, p.z - eye.z);
         if (c.slab) {
            float up = IchigoFX.ease(t / 4);
            s.translate(0, -c.size * 0.9 * (1 - up) - c.size * (1 - k), 0);
            s.mulPose(Axis.YP.rotationDegrees(c.yaw));
            s.mulPose(Axis.XP.rotationDegrees(-c.lean * up));
            s.scale(c.size, c.size, c.size);
         } else {
            s.mulPose(new org.joml.Quaternionf().rotationAxis((float)Math.toRadians(Mth.lerp(partial, c.turnO, c.turn)), c.axis));
            s.scale(c.size * k, c.size * k, c.size * k);
         }
         s.translate(-0.5, -0.5, -0.5);
         MC.getBlockRenderer().renderSingleBlock(c.state, s, out, c.light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
         s.popPose();
      }
      out.endBatch();
   }

   private static void paint(RenderLevelStageEvent e) {
      Brush b = new Brush(e);
      for (Ghost g : ghosts) if (g.shape == null) trace(g, b.partial);
      // far to near, or the dust looks like paper
      puffs.sort((x, y) -> Double.compare(y.p.distanceToSqr(b.eye), x.p.distanceToSqr(b.eye)));
      for (Puff q : puffs) {
         if (q.fire) continue;
         float t = (q.age + b.partial) / q.life, a = q.alpha * Math.min(1, t * 9) * (1 - t * t);
         Vec3 p = q.o.lerp(q.p, b.partial);
         // never a grey wall in front of the lens
         a *= Mth.clamp((float)(p.distanceTo(b.eye) - q.size * 0.8) / 3.2F, 0, 1);
         b.board(SMOKE, p, q.size + q.grow * b.partial, q.turn + q.spin * b.partial, q.color, a, (q.frame & 1) * 0.5F, (q.frame >> 1) * 0.5F, (q.frame & 1) * 0.5F + 0.5F, (q.frame >> 1) * 0.5F + 0.5F);
      }
      b.out.endBatch(SMOKE);
      for (Ghost g : ghosts) draw(b, g);
      for (Fx f : List.copyOf(live)) f.draw(b, f.age + b.partial);
      for (Puff q : puffs) {
         if (!q.fire) continue;
         float t = (q.age + b.partial) / q.life, a = q.alpha * Math.min(1, t * 9) * (1 - t);
         Vec3 p = q.o.lerp(q.p, b.partial);
         a *= Mth.clamp((float)(p.distanceTo(b.eye) - q.size * 0.6) / 2.5F, 0, 1);
         b.board(FIRE, p, q.size + q.grow * b.partial, q.turn, IchigoFX.mix(q.color, q.to, t), a, (q.frame & 1) * 0.5F, (q.frame >> 1) * 0.5F, (q.frame & 1) * 0.5F + 0.5F, (q.frame >> 1) * 0.5F + 0.5F);
      }
      for (Streak s : streaks) {
         float t = (s.age + b.partial) / s.life;
         Vec3 p = s.o.lerp(s.p, b.partial);
         b.ribbon(STREAK, p, p.subtract(s.v.scale(s.len)), s.w * (1 - t * 0.6F), s.w * 0.2F, s.color, 1 - t * t, 0);
      }
      b.out.endBatch();
   }
}
