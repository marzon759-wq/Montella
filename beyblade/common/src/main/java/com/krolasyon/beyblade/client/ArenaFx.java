package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.compat.V;
import com.krolasyon.beyblade.compat.VClient;
import com.krolasyon.beyblade.entity.ArenaZones;
import com.krolasyon.beyblade.entity.StadiumEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The stadium floor changed by the special moves ({@link ArenaZones}): sand dunes, molten floor, craters with a ring
 * of rubble and cracked floor, drawn over the bowl, plus the chunks of floor the moves tear out. Chunks are thrown
 * out when a zone appears, and Rock Leone's 100 Fang Fury rips pieces out of the floor and hurls them at its target;
 * they shatter, bounce and come to rest on the floor, then crumble away.
 */
public final class ArenaFx {
   private static final ResourceLocation SAND = tex("arena_sand");
   private static final ResourceLocation BURN = tex("arena_burn");
   private static final ResourceLocation GLOW = tex("arena_glow");
   private static final ResourceLocation CRATER = tex("arena_crater");
   private static final ResourceLocation CHUNK = tex("arena_chunk");
   private static final ResourceLocation CRACKS = tex("cracks");

   private static ResourceLocation tex(String n) {
      return V.rl("librabeyblade", "textures/fx/" + n + ".png");
   }

   /** A piece of floor (stadium relative coordinates, ticks). */
   static final class Chunk {
      double x, y, z, vx, vy, vz;
      final Quaternionf rot = new Quaternionf();
      float wx, wy, wz;
      float size;
      float age;
      float life;
      boolean glow;
      boolean resting;
      // thrown at a target: torn out, lifted, then flies along a curve and shatters
      int target = -1;
      float launch;
      float flight;
      double sx, sy, sz;
      float side;
   }

   /** Per stadium client state. */
   static final class State {
      final List<Chunk> chunks = new ArrayList<>();
      final Set<Integer> seen = new HashSet<>();
      float last = -1.0F;
   }

   private ArenaFx() {
   }

   static State state(StadiumEntity st) {
      if (!(st.clientFx instanceof State)) {
         st.clientFx = new State();
      }
      return (State)st.clientFx;
   }

   /** Rock Leone's fang: tears a chunk out next to the bey and throws it at the target {@code delay} ticks later. */
   public static void throwChunk(Entity from, Entity target, float delay, float flight, int k) {
      StadiumEntity st = StadiumEntity.near(from);
      if (st == null) {
         return;
      }
      State s = state(st);
      Random r = new Random(from.tickCount * 31L + k);
      double a = r.nextDouble() * Math.PI * 2.0;
      double rr = 0.9 + r.nextDouble() * 1.6;
      Chunk c = new Chunk();
      c.x = from.getX() - st.getX() + Math.cos(a) * rr;
      c.z = from.getZ() - st.getZ() + Math.sin(a) * rr;
      c.y = StadiumEntity.surface(Math.sqrt(c.x * c.x + c.z * c.z)) - 0.15;
      c.sx = c.x;
      c.sy = c.y;
      c.sz = c.z;
      c.size = 0.28F + r.nextFloat() * 0.22F;
      c.wx = (r.nextFloat() - 0.5F) * 0.5F;
      c.wy = (r.nextFloat() - 0.5F) * 0.5F;
      c.wz = (r.nextFloat() - 0.5F) * 0.5F;
      c.target = target.getId();
      c.launch = delay;
      c.flight = flight;
      c.side = (k % 2 == 0 ? 1.0F : -1.0F) * (1.0F + (k % 3) * 0.4F);
      c.life = 260.0F;
      s.chunks.add(c);
      Level l = from.level();
      for (int i = 0; i < 6; i++) {
         l.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRAY_CONCRETE.defaultBlockState()), st.getX() + c.x, st.getY() + c.sy + 0.2, st.getZ() + c.z,
            0.0, 0.15, 0.0);
      }
   }

   private static void burst(State s, StadiumEntity st, ArenaZones.Zone z, Random r) {
      int n = switch (z.type) {
         case ArenaZones.CRATER -> 22;
         case ArenaZones.CRACKS -> 12;
         case ArenaZones.BURN -> 8;
         default -> 0;
      };
      for (int i = 0; i < n; i++) {
         Chunk c = new Chunk();
         double a = r.nextDouble() * Math.PI * 2.0;
         double rr = (z.type == ArenaZones.CRATER ? 0.3 + r.nextDouble() * 0.6 : Math.sqrt(r.nextDouble())) * z.r;
         c.x = z.x + Math.cos(a) * rr;
         c.z = z.z + Math.sin(a) * rr;
         c.y = StadiumEntity.surface(Math.sqrt(c.x * c.x + c.z * c.z)) + 0.1;
         double out = z.type == ArenaZones.CRATER ? 0.12 + r.nextDouble() * 0.18 : 0.04 + r.nextDouble() * 0.08;
         c.vx = Math.cos(a) * out;
         c.vz = Math.sin(a) * out;
         c.vy = (z.type == ArenaZones.CRATER ? 0.35 : 0.22) + r.nextDouble() * 0.25;
         c.size = (z.type == ArenaZones.CRATER ? 0.22F : 0.14F) + r.nextFloat() * 0.25F;
         c.wx = (r.nextFloat() - 0.5F) * 0.6F;
         c.wy = (r.nextFloat() - 0.5F) * 0.6F;
         c.wz = (r.nextFloat() - 0.5F) * 0.6F;
         c.glow = z.type == ArenaZones.BURN;
         c.life = 220.0F + r.nextFloat() * 160.0F;
         s.chunks.add(c);
      }
      Level l = st.level();
      int dust = z.type == ArenaZones.SAND ? 60 : 24;
      for (int i = 0; i < dust; i++) {
         double a = r.nextDouble() * Math.PI * 2.0;
         double rr = Math.sqrt(r.nextDouble()) * z.r;
         double x = z.x + Math.cos(a) * rr;
         double zz = z.z + Math.sin(a) * rr;
         double y = StadiumEntity.surface(Math.sqrt(x * x + zz * zz)) + 0.1;
         l.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, z.type == ArenaZones.SAND ? Blocks.SAND.defaultBlockState() : Blocks.GRAY_CONCRETE.defaultBlockState()),
            st.getX() + x, st.getY() + y, st.getZ() + zz, Math.cos(a) * 0.1, 0.2, Math.sin(a) * 0.1);
      }
   }

   private static void shatter(State s, StadiumEntity st, Chunk c, Random r) {
      for (int i = 0; i < 5; i++) {
         Chunk p = new Chunk();
         p.x = c.x;
         p.y = c.y;
         p.z = c.z;
         double a = r.nextDouble() * Math.PI * 2.0;
         p.vx = Math.cos(a) * 0.15 + c.vx * 0.2;
         p.vz = Math.sin(a) * 0.15 + c.vz * 0.2;
         p.vy = 0.2 + r.nextDouble() * 0.2;
         p.size = c.size * (0.35F + r.nextFloat() * 0.25F);
         p.wx = (r.nextFloat() - 0.5F) * 0.8F;
         p.wy = (r.nextFloat() - 0.5F) * 0.8F;
         p.wz = (r.nextFloat() - 0.5F) * 0.8F;
         p.life = 160.0F + r.nextFloat() * 120.0F;
         s.chunks.add(p);
      }
      for (int i = 0; i < 10; i++) {
         st.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRAY_CONCRETE.defaultBlockState()), st.getX() + c.x, st.getY() + c.y, st.getZ() + c.z,
            (r.nextDouble() - 0.5) * 0.3, 0.15, (r.nextDouble() - 0.5) * 0.3);
      }
      c.life = 0.0F;
   }

   private static void step(State s, StadiumEntity st, float dt, float partial) {
      Random r = new Random();
      List<Chunk> born = new ArrayList<>();
      for (Chunk c : s.chunks) {
         c.age += dt;
         if (c.target >= 0) {
            Entity tg = st.level().getEntity(c.target);
            if (c.age < c.launch) {
               // torn out of the floor, rising and spinning above it
               float k = Mth.clamp(c.age / Math.max(1.0F, c.launch), 0.0F, 1.0F);
               c.y = c.sy + 0.15 + 1.1 * Math.sin(k * Math.PI * 0.5);
               c.rot.rotateXYZ(c.wx * dt, c.wy * dt, c.wz * dt);
               continue;
            }
            if (tg == null) {
               c.target = -1;
               c.vy = 0.1;
               continue;
            }
            float f = (c.age - c.launch) / c.flight;
            double tx = Mth.lerp(partial, tg.xo, tg.getX()) - st.getX();
            double ty = Mth.lerp(partial, tg.yo, tg.getY()) - st.getY() + 0.3;
            double tz = Mth.lerp(partial, tg.zo, tg.getZ()) - st.getZ();
            double fx = c.sx;
            double fy = c.sy + 1.25;
            double fz = c.sz;
            double dx = tx - fx;
            double dz = tz - fz;
            double len = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
            double sxn = -dz / len;
            double szn = dx / len;
            float ff = Math.min(1.0F, f);
            double swing = c.side * Math.sin(ff * Math.PI);
            double nx = fx + dx * ff + sxn * swing;
            double ny = fy + (ty - fy) * ff + 0.8 * Math.sin(ff * Math.PI);
            double nz = fz + dz * ff + szn * swing;
            c.vx = (nx - c.x) / Math.max(dt, 0.05F);
            c.vy = (ny - c.y) / Math.max(dt, 0.05F);
            c.vz = (nz - c.z) / Math.max(dt, 0.05F);
            c.x = nx;
            c.y = ny;
            c.z = nz;
            c.rot.rotateXYZ(c.wx * 3.0F * dt, c.wy * 3.0F * dt, c.wz * 3.0F * dt);
            if (f >= 1.0F) {
               born.add(c);
            }
            continue;
         }
         if (c.resting) {
            continue;
         }
         c.vy -= 0.04 * dt;
         c.x += c.vx * dt;
         c.y += c.vy * dt;
         c.z += c.vz * dt;
         c.rot.rotateXYZ(c.wx * dt, c.wy * dt, c.wz * dt);
         double rr = Math.sqrt(c.x * c.x + c.z * c.z);
         double floor = (rr < 11.1 ? StadiumEntity.surface(rr) : StadiumEntity.surface(Math.min(rr, 14.0))) + c.size * 0.4;
         if (c.y < floor) {
            c.y = floor;
            if (Math.abs(c.vy) < 0.06) {
               c.vy = 0.0;
               // slide down the bowl and settle
               c.vx *= 0.7;
               c.vz *= 0.7;
               if (c.vx * c.vx + c.vz * c.vz < 1.0E-4) {
                  c.resting = true;
               }
            } else {
               c.vy = -c.vy * 0.35;
               c.vx *= 0.75;
               c.vz *= 0.75;
               c.wx *= 0.7F;
               c.wy *= 0.7F;
               c.wz *= 0.7F;
            }
            if (rr < 10.5 && rr > 0.05) {
               // the bowl's slope takes it toward the middle
               c.vx -= c.x / rr * 0.004 * dt;
               c.vz -= c.z / rr * 0.004 * dt;
            }
         }
      }
      for (Chunk c : born) {
         s.chunks.remove(c);
         c.target = -1;
         shatter(s, st, c, r);
      }
      s.chunks.removeIf(c -> c.age > c.life);
   }

   public static void render(StadiumEntity st, float partial, PoseStack pose, MultiBufferSource buf, int light) {
      State s = state(st);
      float now = (float)st.level().getGameTime() + partial;
      List<ArenaZones.Zone> zones = st.zones.all();
      Random r = new Random();
      for (ArenaZones.Zone z : zones) {
         if (s.seen.add(z.id) && now - (float)z.born < 40.0F) {
            burst(s, st, z, r);
         }
      }
      float dt = s.last < 0.0F ? 0.0F : Mth.clamp(now - s.last, 0.0F, 3.0F);
      s.last = now;
      step(s, st, dt, partial);
      Matrix4f m = pose.last().pose();
      Matrix3f n = pose.last().normal();
      int layer = 0;
      for (ArenaZones.Zone z : zones) {
         float k = z.strength(now);
         if (k <= 0.0F) {
            continue;
         }
         // newer marks lie on top of older ones (a crater dug into sand shows on the sand)
         float base = 0.03F * Math.min(layer++, 8);
         float age = now - (float)z.born;
         float grow = Mth.clamp(age / 25.0F, 0.0F, 1.0F);
         grow = 1.0F - (1.0F - grow) * (1.0F - grow);
         switch (z.type) {
            case ArenaZones.SAND -> {
               // the floor turns to sand: low dunes, swirling while the move goes on
               float swirl = 3.0F * (1.0F - (float)Math.exp(-age / 70.0F));
               disc(buf.getBuffer(RenderType.entityTranslucent(SAND)), m, n, z, z.r * grow, swirl + z.id, 1.0F, 1.0F, 1.0F, k, light, 0.03F + base, 0.045F, now);
            }
            case ArenaZones.BURN -> {
               disc(buf.getBuffer(RenderType.entityTranslucent(BURN)), m, n, z, z.r * grow, z.id * 1.7F, 1.0F, 1.0F, 1.0F, k * 0.95F, light, 0.035F + base, 0.0F, now);
               float pulse = 0.65F + 0.35F * Mth.sin(now * 0.15F + z.id);
               disc(buf.getBuffer(RenderType.entityTranslucentEmissive(GLOW)), m, n, z, z.r * grow, z.id * 1.7F, 1.0F, 1.0F, 1.0F, k * pulse, 15728880, 0.045F + base,
                  0.0F, now);
            }
            case ArenaZones.CRATER -> {
               disc(buf.getBuffer(RenderType.entityTranslucent(CRATER)), m, n, z, z.r * grow, z.id * 2.3F, 1.0F, 1.0F, 1.0F, k, light, 0.05F + base, 0.0F, now);
            }
            default -> {
               disc(buf.getBuffer(RenderType.entityTranslucent(CRACKS)), m, n, z, z.r * grow, z.id * 0.9F, 0.2F, 0.2F, 0.24F, k, light, 0.04F + base, 0.0F, now);
            }
         }
      }
      // rubble lying around each crater
      VertexConsumer cv = buf.getBuffer(RenderType.entityCutoutNoCull(CHUNK));
      for (ArenaZones.Zone z : zones) {
         if (z.type != ArenaZones.CRATER || now - (float)z.born < 8.0F) {
            continue;
         }
         float k = z.strength(now);
         Random rr = new Random(z.id * 977L);
         for (int i = 0; i < 16; i++) {
            double a = rr.nextDouble() * Math.PI * 2.0;
            double d = z.r * (0.75 + rr.nextDouble() * 0.3);
            double x = z.x + Math.cos(a) * d;
            double zz = z.z + Math.sin(a) * d;
            float size = (0.18F + rr.nextFloat() * 0.3F) * k;
            double y = StadiumEntity.surface(Math.sqrt(x * x + zz * zz)) + size * 0.25;
            Quaternionf q = new Quaternionf().rotateXYZ(rr.nextFloat() * 0.8F, rr.nextFloat() * 6.28F, rr.nextFloat() * 0.8F);
            box(cv, pose, x, y, zz, size, q, 0.9F, 0.9F, 0.95F, light);
         }
      }
      // flying chunks: the plain ones first, then the glowing ones (one buffer at a time: asking for another buffer
      // ends the one before it on 1.21)
      for (Chunk c : s.chunks) {
         if (!c.glow) {
            float fade = Mth.clamp((c.life - c.age) / 40.0F, 0.0F, 1.0F);
            box(cv, pose, c.x, c.y, c.z, c.size * (0.3F + 0.7F * fade), c.rot, 1.0F, 1.0F, 1.0F, light);
         }
      }
      VertexConsumer gv = null;
      for (Chunk c : s.chunks) {
         if (c.glow) {
            if (gv == null) {
               gv = buf.getBuffer(RenderType.entityTranslucentEmissive(CHUNK));
            }
            float fade = Mth.clamp((c.life - c.age) / 40.0F, 0.0F, 1.0F);
            float g = Mth.clamp(1.0F - c.age / 120.0F, 0.0F, 1.0F);
            box(gv, pose, c.x, c.y, c.z, c.size * (0.3F + 0.7F * fade), c.rot, 1.0F, 0.45F + 0.4F * (1.0F - g), 0.2F, 15728880);
         }
      }
   }

   /** A disc lying on the bowl's surface. {@code dune} raises sand ripples. */
   private static void disc(
      VertexConsumer vc, Matrix4f m, Matrix3f n, ArenaZones.Zone z, float r, float rot, float cr, float cg, float cb, float a, int light, float lift, float dune,
      float now
   ) {
      if (r < 0.05F) {
         return;
      }
      int G = 14;
      float co = Mth.cos(rot);
      float si = Mth.sin(rot);
      float[][][] p = new float[G + 1][G + 1][];
      for (int i = 0; i <= G; i++) {
         for (int j = 0; j <= G; j++) {
            float u = (float)i / G * 2.0F - 1.0F;
            float v = (float)j / G * 2.0F - 1.0F;
            float x = z.x + (u * co - v * si) * r;
            float zz = z.z + (u * si + v * co) * r;
            float d = Math.min(1.0F, (float)Math.sqrt(u * u + v * v));
            float y = (float)StadiumEntity.surface(Math.sqrt(x * x + zz * zz)) + lift;
            if (dune > 0.0F) {
               float rip = Mth.sin(d * 14.0F + (float)Math.atan2(v, u) * 3.0F + now * 0.02F);
               y += dune * (1.0F - d * d) * (0.6F + 0.4F * rip);
            }
            p[i][j] = new float[]{x, y, zz, (u + 1.0F) * 0.5F, (v + 1.0F) * 0.5F};
         }
      }
      for (int i = 0; i < G; i++) {
         for (int j = 0; j < G; j++) {
            float[][] q = {p[i][j], p[i][j + 1], p[i + 1][j + 1], p[i + 1][j]};
            for (float[] w : q) {
               VClient.vertex(vc, m, n, w[0], w[1], w[2], cr, cg, cb, a, w[3], w[4], OverlayTexture.NO_OVERLAY, light, 0.0F, 1.0F, 0.0F);
            }
         }
      }
   }

   private static final float[][] FACES = {
      {0, 1, 0}, {0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}
   };

   /** A rough block of floor: an uneven box (stadium relative). */
   private static void box(VertexConsumer vc, PoseStack pose, double x, double y, double z, float s, Quaternionf q, float r, float g, float b, int light) {
      pose.pushPose();
      pose.translate(x, y, z);
      pose.mulPose(q);
      pose.scale(s, s * 0.6F, s * 0.85F);
      Matrix4f m = pose.last().pose();
      Matrix3f n = pose.last().normal();
      for (int f = 0; f < 6; f++) {
         Vector3f nn = new Vector3f(FACES[f][0], FACES[f][1], FACES[f][2]);
         Vector3f t1 = Math.abs(nn.y) > 0.5F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
         Vector3f t2 = new Vector3f(nn).cross(t1);
         // the top face keeps the floor's colour, the broken sides are darker
         float shade = f == 0 ? 1.0F : (f == 1 ? 0.45F : 0.68F);
         float[][] cs = {{-1, -1}, {-1, 1}, {1, 1}, {1, -1}};
         for (float[] c : cs) {
            float px = (nn.x + t1.x * c[0] + t2.x * c[1]) * 0.5F;
            float py = (nn.y + t1.y * c[0] + t2.y * c[1]) * 0.5F;
            float pz = (nn.z + t1.z * c[0] + t2.z * c[1]) * 0.5F;
            VClient.vertex(vc, m, n, px, py, pz, r * shade, g * shade, b * shade, 1.0F, (c[0] + 1.0F) * 0.25F + f * 0.1F, (c[1] + 1.0F) * 0.25F, OverlayTexture.NO_OVERLAY,
               light, nn.x, nn.y, nn.z);
         }
      }
      pose.popPose();
   }
}
