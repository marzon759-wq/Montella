package dev.rev.denji;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** What one sees of it: trees that come down whole, boulders in the air, the sheet of a cut running to the horizon, and ground that behaves like rubber. */
@EventBusSubscriber(modid = "denji", value = Dist.CLIENT)
public final class RuinFX {
   private static final Minecraft MC = Minecraft.getInstance();
   private RuinFX() {}

   private static final class Piece {
      BlockState[] what; int[] cells;
      Vec3 at, o, v, way;
      BlockPos root;
      int kind, age, life, light;
      float turn, turnO, spin;
      double floor;
   }
   private static final List<Piece> PIECES = new ArrayList<>();
   private static final Map<LivingEntity, float[]> JELLY = new WeakHashMap<>();

   static void lump(Ruin.Lump l) {
      if (MC.level == null || MC.player == null || PIECES.size() > 44) return;
      Set<Integer> all = new HashSet<>();
      for (int i = 0; i + 1 < l.cells().length; i += 2) all.add(l.cells()[i]);
      List<int[]> keep = new ArrayList<>();
      for (int i = 0; i + 1 < l.cells().length; i += 2) {
         int c = l.cells()[i];
         // what is closed in on all sides is never seen
         if (all.contains(c + 1) && all.contains(c - 1) && all.contains(c + 128) && all.contains(c - 128) && all.contains(c + 16384) && all.contains(c - 16384)) continue;
         keep.add(new int[]{c, l.cells()[i + 1]});
      }
      Piece p = new Piece();
      p.what = new BlockState[keep.size()];
      p.cells = new int[keep.size()];
      for (int i = 0; i < keep.size(); i++) { p.cells[i] = keep.get(i)[0]; p.what[i] = Block.stateById(keep.get(i)[1]); }
      if (p.what.length == 0) return;
      p.kind = l.kind();
      p.root = l.at();
      p.at = p.o = Vec3.atBottomCenterOf(l.at());
      p.way = l.way().lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : l.way();
      p.v = l.kind() == Ruin.Lump.ROCK ? l.way() : Vec3.ZERO;
      p.life = l.kind() == Ruin.Lump.TREE ? 74 + CineFX.R.nextInt(20) : 110;
      p.spin = l.kind() == Ruin.Lump.TREE ? 0.35F : (4 + 7 * CineFX.R.nextFloat()) * (CineFX.R.nextBoolean() ? 1 : -1);
      int top = MC.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, l.at().getX(), l.at().getZ());
      p.light = l.at().getY() > top - 20 ? LevelRenderer.getLightColor(MC.level, l.at().atY(top + 1)) : LevelRenderer.getLightColor(MC.level, l.at().above());
      PIECES.add(p);
   }

   private static void dust(Vec3 at, int n, double spread, float size) {
      BlockState g = CineFX.ground(at);
      int c = CineFX.dust(g, at);
      for (int i = 0; i < CineFX.amount(n); i++) CineFX.puff(at.add(CineFX.r() * spread, 0.3 + CineFX.R.nextDouble() * 0.6, CineFX.r() * spread), new Vec3(CineFX.r() * 0.12, 0.03 + CineFX.R.nextDouble() * 0.07, CineFX.r() * 0.12), size, 0.05F, 24 + CineFX.R.nextInt(18), c, 0.5F);
   }

   static void sweep(Ruin.Sweep s) {
      if (MC.level == null || MC.player == null) return;
      Vec3 at = s.at(), d = s.way();
      double far = MC.player.position().distanceTo(at);
      switch (s.kind()) {
         case Ruin.Sweep.UPRIGHT -> upright(at, d.normalize(), s.reach(), Math.min(s.size(), 22), s.color());
         case Ruin.Sweep.LEVEL -> level(at, d.normalize(), s.reach(), s.size(), s.color());
         case Ruin.Sweep.BEAM -> beam(at, d.normalize(), s.reach(), s.size(), s.color());
         case Ruin.Sweep.RUBBER -> wave(at, s.reach(), s.size());
         case Ruin.Sweep.SQUASH -> { if (MC.level.getEntity(s.who()) instanceof LivingEntity e) JELLY.put(e, new float[]{0, s.size()}); }
         case Ruin.Sweep.THUNDER -> thunder(at, d, s.size(), (int)s.reach(), s.color());
         case Ruin.Sweep.DOME -> dome(at, s.size(), s.color());
         case Ruin.Sweep.EYES -> { if (MC.level.getEntity(s.who()) instanceof LivingEntity e) eyes(e); }
         default -> { }
      }
      if (s.kind() <= Ruin.Sweep.BEAM && far < 60) CineFX.flash(at.add(0, 1.2, 0), 1.4F, new IchigoFX.Ink(0x101010, s.color(), s.color(), 0xFFFFFF, s.color()), 5);
   }

   /** a standing blade of force that runs away over the land and leaves a line of light in it */
   private static void upright(Vec3 at, Vec3 d, float reach, float tall, int col) {
      Vec3 side = new Vec3(-d.z, 0, d.x);
      int life = 18 + (int)(reach / 6);
      float run = reach / 11F;
      CineFX.add(life, (b, t) -> {
         float front = Math.min(reach, run * t), tail = Math.max(0, front - 16), a = Mth.clamp((life - t) / 9F, 0, 1);
         int n = 8;
         // the crescent: highest a little behind the front, thin at both ends
         for (int i = 0; i < n && a > 0; i++) {
            float k0 = i / (float)n, k1 = (i + 1) / (float)n;
            Vec3 p0 = at.add(d.scale(Mth.lerp(k0, tail, front))), p1 = at.add(d.scale(Mth.lerp(k1, tail, front)));
            double h0 = tall * Math.sin(Math.PI * Math.pow(k0, 1.7)), h1 = tall * Math.sin(Math.PI * Math.pow(k1, 1.7));
            float a0 = a * k0, a1 = a * k1;
            WangFX.quad(b, CineFX.STREAK, p0.add(0, h0, 0), p1.add(0, h1, 0), p1.add(0, -0.4, 0), p0.add(0, -0.4, 0), 0.5F, 0.5F, 0.5F, 0.5F, col, a0 * 0.55F, a1 * 0.55F);
            Vec3 q0 = p0.add(0, h0, 0), q1 = p1.add(0, h1, 0);
            b.ribbon(CineFX.STREAK, q0, q1, 1.3F, 1.3F, col, a0, a1);
            b.ribbon(CineFX.STREAK, q0, q1, 0.4F, 0.4F, 0xFFFFFF, a0, a1);
         }
         float g = Mth.clamp((life - t) / (float)life, 0, 1);
         b.ribbon(CineFX.STREAK, at.add(d.scale(1.5)).add(0, 0.15, 0), at.add(d.scale(front)).add(0, 0.15, 0), 0.5F, 0.9F, col, g * 0.5F, g * 0.8F);
      });
      along(at, d, reach, run, life, (p, i) -> { for (int k = -1; k <= 1; k += 2) dust(CineFX.under(p.add(side.scale(k * 1.6)).add(0, 3, 0)), 2, 0.6, 1.1F); });
   }

   /** a level sheet, thin as paper, as wide as a field */
   private static void level(Vec3 at, Vec3 d, float reach, float wide, int col) {
      int life = 20 + (int)(reach / 8);
      float run = reach / 9F;
      double open = Math.atan2(wide, reach);
      Vec3 side = new Vec3(-d.z, 0, d.x);
      CineFX.add(life, (b, t) -> {
         float r1 = Math.min(reach, run * t) , r0 = Math.max(0.5F, r1 - 7 - r1 * 0.2F), a = Mth.clamp((life - t) / 10F, 0, 1);
         int n = 14;
         for (int i = 0; i < n; i++) {
            double x0 = Mth.lerp(i / (double)n, -open, open), x1 = Mth.lerp((i + 1) / (double)n, -open, open);
            Vec3 u = d.scale(Math.cos(x0)).add(side.scale(Math.sin(x0))), v = d.scale(Math.cos(x1)).add(side.scale(Math.sin(x1)));
            WangFX.quad(b, CineFX.STREAK, at.add(u.scale(r0)), at.add(v.scale(r0)), at.add(v.scale(r1)), at.add(u.scale(r1)), 0.03F, 0.5F, 0.5F, 0.5F, col, a * 0.5F, a * 0.5F);
            b.ribbon(CineFX.STREAK, at.add(u.scale(r1)), at.add(v.scale(r1)), 0.9F, 0.9F, col, a, a);
            b.ribbon(CineFX.STREAK, at.add(u.scale(r1)), at.add(v.scale(r1)), 0.28F, 0.28F, 0xFFFFFF, a, a);
         }
      });
   }

   private static void beam(Vec3 at, Vec3 d, float reach, float r, int col) {
      int life = 16;
      CineFX.add(life, (b, t) -> {
         float k = Math.min(1, t / 3F), a = Mth.clamp((life - t) / 9F, 0, 1), w = r * (0.55F + 0.45F * a);
         Vec3 end = at.add(d.scale(reach * k));
         b.ribbon(CineFX.STREAK, at.add(d.scale(1.2)), end, w * 1.5F, w * 1.7F, col, a * 0.7F, a * 0.35F);
         b.ribbon(CineFX.STREAK, at.add(d.scale(1.2)), end, w * 0.55F, w * 0.6F, 0xFFFFFF, a * 0.9F, a * 0.5F);
         for (int i = 0; i < 6; i++) { float q = (i + 0.5F * t / life) / 6F; if (q < k) b.disc(CineFX.RING, at.add(d.scale(reach * q)), d, w * (1.3F + 0.8F * t / life), 0, col, a * 0.55F); }
      });
      along(at, d, reach, reach / 5F, 6, (p, i) -> dust(CineFX.under(p), 3, r * 0.7, 1.2F));
   }

   private static void dome(Vec3 at, float r, int col) {
      int life = 22;
      CineFX.shock(at.add(0, 0.4, 0), new Vec3(0, 1, 0), r * 2.1F, life, 0xFFFFFF, col);
      CineFX.shock(at.add(0, 1.6, 0), new Vec3(0, 1, 0), r * 1.5F, life - 6, col, col);
      for (int i = 0; i < CineFX.amount(10 + r * 2.4); i++) {
         double x = i * 2.4, q = r * (0.75 + 0.3 * CineFX.R.nextDouble());
         Vec3 p = CineFX.under(at.add(Math.cos(x) * q, 2.5, Math.sin(x) * q));
         BlockState g = CineFX.ground(p);
         CineFX.puff(p.add(0, 0.4, 0), new Vec3(Math.cos(x) * 0.24, 0.06, Math.sin(x) * 0.24), 1.3F + r * 0.06F, 0.07F, 30 + CineFX.R.nextInt(22), CineFX.dust(g, p), 0.55F);
      }
   }

   private static void thunder(Vec3 from, Vec3 to, float w, int life, int col) {
      Vec3 d = to.subtract(from);
      int n = Math.max(5, Math.min(14, (int)(d.length() / 1.8)));
      double wild = Math.min(1, d.length() / 14);
      int seed = CineFX.R.nextInt(9999);
      CineFX.add(life, (b, t) -> {
         float a = 1 - t / life;
         java.util.Random r = new java.util.Random(seed + (int)t / 2);
         Vec3 p = from;
         for (int i = 1; i <= n; i++) {
            Vec3 q = from.add(d.scale(i / (double)n));
            if (i < n) q = q.add((r.nextDouble() - 0.5) * 2.4 * wild, (r.nextDouble() - 0.5) * 1.8 * wild, (r.nextDouble() - 0.5) * 2.4 * wild);
            b.ribbon(CineFX.STREAK, p, q, w * 0.5F, w * 0.5F, col, a, a);
            b.ribbon(CineFX.STREAK, p, q, w * 0.16F, w * 0.16F, 0xFFFFFF, a, a);
            if (i < n && i % 2 == 0) b.ribbon(CineFX.STREAK, q, q.add((r.nextDouble() - 0.5) * 5, (r.nextDouble() - 0.6) * 4, (r.nextDouble() - 0.5) * 5), w * 0.22F, 0.03F, col, a * 0.8F, 0);
            p = q;
         }
         b.board(CineFX.GLOW, to, 2.4F * w + 1.2F * a, 0, col, a * 0.8F);
         b.board(CineFX.FLARE, to, 1.9F * w, t, 0xFFFFFF, a * a);
      });
      for (int i = 0; i < CineFX.amount(18); i++) CineFX.spark(to, CineFX.ball().scale(0.55), 0.05F, 2, 12, i % 2 == 0 ? 0xFFFFFF : col, 0.02F);
   }

   /** the old joke: struck, the eyes leave the head */
   private static void eyes(LivingEntity e) {
      int life = 13;
      CineFX.add(life, (b, t) -> {
         if (!e.isAlive() || e == MC.player && MC.options.getCameraType().isFirstPerson()) return;
         float k = Mth.sin((float)Math.PI * Math.min(1, t / life)), y = (float)Math.toRadians(Mth.rotLerp(b.partial, e.yBodyRotO, e.yBodyRot));
         Vec3 f = new Vec3(-Mth.sin(y), 0, Mth.cos(y)), s = new Vec3(f.z, 0, -f.x), up = new Vec3(0, 1, 0);
         Vec3 head = e.getPosition(b.partial).add(0, e.getBbHeight() * 0.86, 0).add(f.scale(0.24));
         for (int i = -1; i <= 1; i += 2) {
            Vec3 root = head.add(s.scale(i * 0.11)), c = root.add(f.scale(0.75 * k)).add(s.scale(i * 0.12 * k)).add(0, 0.08 * k * Mth.sin(t * 1.9F), 0);
            float r = 0.09F + 0.12F * k;
            Vec3 w = s.scale(0.03);
            b.solid(root.add(w), c.add(w), c.subtract(w), root.subtract(w), 0xF3DCCB, 1);
            for (int j = 0; j < 4; j++) {
               double a0 = j * Math.PI / 2, a1 = a0 + Math.PI / 4, a2 = a0 + Math.PI / 2;
               for (int q = 0; q < 3; q++) {
                  float z = q == 0 ? r * 1.18F : q == 1 ? r : r * 0.34F;
                  Vec3 m = c.add(f.scale(0.02 * q));
                  b.solid(m, m.add(s.scale(Math.cos(a0) * z)).add(up.scale(Math.sin(a0) * z)), m.add(s.scale(Math.cos(a1) * z)).add(up.scale(Math.sin(a1) * z)), m.add(s.scale(Math.cos(a2) * z)).add(up.scale(Math.sin(a2) * z)), q == 1 ? 0xFFFFFF : 0x161014, 1);
               }
            }
         }
      });
   }

   private interface At { void at(Vec3 p, int i); }
   private static void along(Vec3 at, Vec3 d, float reach, float run, int life, At f) {
      int[] n = {0};
      CineFX.add(life, (b, t) -> { }, () -> { for (int i = 0; i < 2; i++) { double s = run * (n[0] + i * 0.5); if (s > 1.5 && s < reach) f.at(at.add(d.scale(s)), n[0]); } n[0]++; });
   }

   // ------------------------------------------------------------------ rubber

   private static final class Tile { int x, z; double y; TextureAtlasSprite s; int color, light; }
   private static final class Sheet { Vec3 at; float r, high; int age, life; List<Tile> tiles = new ArrayList<>(); }
   private static final List<Sheet> SHEETS = new ArrayList<>();
   private static final RandomSource DICE = RandomSource.create(7);

   private static void wave(Vec3 at, float r, float high) {
      if (SHEETS.size() > 12) SHEETS.remove(0);
      Sheet s = new Sheet();
      s.at = at; s.r = Math.min(r, 20); s.high = high; s.life = (int)(12 + s.r * 1.3F);
      int n = Mth.ceil(s.r), bx = Mth.floor(at.x), by = Mth.floor(at.y + 0.2), bz = Mth.floor(at.z);
      BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
      for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) {
         if (x * x + z * z > s.r * s.r) continue;
         for (int y = 3; y >= -5; y--) {
            BlockState b = MC.level.getBlockState(q.set(bx + x, by + y, bz + z));
            if (!b.isCollisionShapeFullBlock(MC.level, q)) continue;
            if (y == 3 || b.getRenderShape() != RenderShape.MODEL) break;
            Tile t = new Tile();
            t.x = bx + x; t.z = bz + z; t.y = by + y + 1.004;
            var quads = MC.getBlockRenderer().getBlockModel(b).getQuads(b, Direction.UP, DICE, ModelData.EMPTY, null);
            t.s = quads.isEmpty() ? MC.getBlockRenderer().getBlockModel(b).getParticleIcon(ModelData.EMPTY) : quads.get(0).getSprite();
            t.color = !quads.isEmpty() && quads.get(0).isTinted() ? MC.getBlockColors().getColor(b, MC.level, q, quads.get(0).getTintIndex()) : 0xFFFFFF;
            t.light = LevelRenderer.getLightColor(MC.level, q.above());
            s.tiles.add(t);
            break;
         }
      }
      SHEETS.add(s);
   }
   private static double lift(Sheet s, double x, double z, float t) {
      double d = Math.hypot(x - s.at.x, z - s.at.z), k = t / s.life, front = s.r * k * 1.15, w = 1.1 + s.r * 0.11;
      if (d > s.r) return 0;
      double edge = Math.min(1, (s.r - d) / 2), u = (d - front) / w;
      // where he himself stands the ground stays under his feet
      edge *= Mth.clamp((d - 0.4) / 2, 0.15, 1);
      double main = Math.exp(-u * u), after = d < front ? 0.45 * Math.exp(-Math.pow((d - front + w * 2.6) / w, 2)) : 0;
      return s.high * (main + after) * edge * (1 - 0.65 * k);
   }

   private static double ride(LivingEntity e, float partial) {
      double up = 0;
      for (Sheet s : SHEETS) if (Math.abs(e.getY() - s.at.y) < 3) up = Math.max(up, lift(s, e.getX(), e.getZ(), s.age + partial));
      return up;
   }

   private static void sheets(RenderLevelStageEvent e) {
      Vec3 eye = e.getCamera().getPosition();
      MultiBufferSource.BufferSource out = MC.renderBuffers().bufferSource();
      RenderType type = RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS);
      VertexConsumer v = out.getBuffer(type);
      var pose = e.getPoseStack().last();
      for (Sheet s : SHEETS) {
         float t = s.age + e.getPartialTick();
         for (Tile q : s.tiles) {
            double c = lift(s, q.x + 0.5, q.z + 0.5, t);
            if (c < 0.03) continue;
            for (int i = 0; i < 4; i++) {
               double x0 = q.x + (i & 1) * 0.5, z0 = q.z + (i >> 1) * 0.5;
               double[][] p = {{x0, z0}, {x0, z0 + 0.5}, {x0 + 0.5, z0 + 0.5}, {x0 + 0.5, z0}};
               double h0 = lift(s, x0, z0, t), hx = lift(s, x0 + 0.5, z0, t) - h0, hz = lift(s, x0, z0 + 0.5, t) - h0;
               // a slope catches the light or loses it: without that a wave in one texture cannot be seen
               float shade = Mth.clamp((float)(0.94 + hx * 0.5 + hz * 0.28), 0.5F, 1);
               int r = (int)((q.color >> 16 & 255) * shade), g = (int)((q.color >> 8 & 255) * shade), b = (int)((q.color & 255) * shade);
               for (double[] w : p) {
                  double y = q.y + lift(s, w[0], w[1], t);
                  v.vertex(pose.pose(), (float)(w[0] - eye.x), (float)(y - eye.y), (float)(w[1] - eye.z)).color(r, g, b, 255)
                     .uv(q.s.getU((w[0] - q.x) * 16), q.s.getV((w[1] - q.z) * 16)).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(q.light).normal(pose.normal(), 0, 1, 0).endVertex();
               }
            }
         }
      }
      out.endBatch(type);
   }

   /** the picture of somebody made of rubber: flat and broad, then long and thin, then a little of both, and still */
   static void squash(LivingEntity e, PoseStack s, float partial) {
      // whoever stands on the wave goes up with it
      if (!SHEETS.isEmpty() && e.onGround()) s.translate(0, ride(e, partial), 0);
      // in Gear 5 the body is never quite still: it stretches with every step and gives a little with every breath
      Client.View me = e instanceof net.minecraft.world.entity.player.Player ? Client.VIEWS.get(e.getId()) : null;
      if (me != null && Rubber.is(me.form())) {
         float go = Math.min(1, e.walkAnimation.speed(partial)), t = e.tickCount + partial;
         float up = e.onGround() ? 0 : Mth.clamp((float)Math.abs(e.getY() - e.yo) * 0.35F, 0, 0.3F);
         float y = 1 + up + 0.02F * Mth.sin(t * 0.16F) + 0.09F * go * Mth.sin(e.walkAnimation.position(partial) * 1.3F), w = 1 / Mth.sqrt(y);
         s.scale(w, y, w);
      }
      float[] j = JELLY.get(e);
      if (j == null) return;
      float t = j[0] + partial, a = j[1] * (float)Math.exp(-t * 0.17F) * Mth.cos(t * 0.95F);
      float y = Mth.clamp(1 - 0.52F * a, 0.42F, 1.75F), w = 1 / Mth.sqrt(y);
      s.scale(w, y, w);
   }

   @SubscribeEvent(priority = EventPriority.LOWEST)
   public static void before(RenderLivingEvent.Pre<?, ?> e) {
      if (e.isCanceled() || !JELLY.containsKey(e.getEntity()) && (SHEETS.isEmpty() || !e.getEntity().onGround())) return;
      e.getPoseStack().pushPose();
      squash(e.getEntity(), e.getPoseStack(), e.getPartialTick());
      PUSHED.add(e.getEntity().getId());
   }
   private static final Set<Integer> PUSHED = new HashSet<>();
   @SubscribeEvent(priority = EventPriority.HIGHEST)
   public static void after(RenderLivingEvent.Post<?, ?> e) { if (PUSHED.remove(e.getEntity().getId())) e.getPoseStack().popPose(); }

   // ------------------------------------------------------------------ time

   @SubscribeEvent
   public static void tick(TickEvent.ClientTickEvent e) {
      if (e.phase != TickEvent.Phase.END || MC.isPaused()) return;
      PUSHED.clear();
      if (MC.level == null) { PIECES.clear(); SHEETS.clear(); JELLY.clear(); return; }
      JELLY.values().removeIf(j -> ++j[0] > 24);
      SHEETS.removeIf(s -> ++s.age >= s.life);
      PIECES.removeIf(p -> ++p.age > p.life);
      for (Piece p : PIECES) {
         p.o = p.at;
         p.turnO = p.turn;
         if (p.kind == Ruin.Lump.TREE) {
            // with the hill gone from under it, it comes down as well
            BlockPos under = BlockPos.containing(p.at.x, p.at.y - 0.2, p.at.z);
            if (p.age > 3 && MC.level.getBlockState(under).getCollisionShape(MC.level, under).isEmpty()) {
               p.v = new Vec3(p.way.x * 0.05, Math.max(-1.6, p.v.y - 0.06), p.way.z * 0.05);
               p.at = p.at.add(p.v);
            } else { if (p.v.y < -0.4) dust(p.at.add(0, 0.6, 0), 5, 1.4, 1.2F); p.v = Vec3.ZERO; }
            if (p.turn < 86) {
               p.spin *= 1.17F;
               p.turn += p.spin;
               if (p.turn >= 86) {
                  p.turn = 86;
                  Vec3 d = p.way.normalize();
                  for (int i = 1; i <= 4; i++) dust(CineFX.under(p.at.add(d.scale(i * 1.7)).add(0, 1.5, 0)), 3, 0.9, 1.1F);
                  MC.level.playLocalSound(p.at.x, p.at.y, p.at.z, net.minecraft.sounds.SoundEvents.WOOD_BREAK, net.minecraft.sounds.SoundSource.BLOCKS, 1.4F, 0.5F, false);
               }
            }
         } else if (p.age < p.life) {
            p.v = p.v.add(0, -0.045, 0);
            p.at = p.at.add(p.v);
            p.turn += p.spin;
            if (p.v.y < 0) {
               BlockPos q = BlockPos.containing(p.at);
               if (!MC.level.getBlockState(q).getCollisionShape(MC.level, q).isEmpty() || p.at.y < MC.level.getMinBuildHeight()) {
                  // it lands and goes to pieces
                  p.age = p.life;
                  dust(p.at.add(0, 1, 0), 6, 1, 1.4F);
                  for (int i = 0; i < CineFX.amount(8); i++) CineFX.chunk(p.what[CineFX.R.nextInt(p.what.length)], p.at.add(CineFX.ball()), new Vec3(CineFX.r() * 0.3, 0.2 + CineFX.R.nextDouble() * 0.3, CineFX.r() * 0.3), 0.25F + CineFX.R.nextFloat() * 0.45F, 26 + CineFX.R.nextInt(20));
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void stage(RenderLevelStageEvent e) {
      if (MC.level == null || e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
      if (!SHEETS.isEmpty()) sheets(e);
      if (PIECES.isEmpty()) return;
      PoseStack s = e.getPoseStack();
      Vec3 eye = e.getCamera().getPosition();
      MultiBufferSource.BufferSource out = MC.renderBuffers().bufferSource();
      float partial = e.getPartialTick();
      for (Piece p : PIECES) {
         Vec3 at = p.o.lerp(p.at, partial);
         if (at.distanceToSqr(eye) > 150 * 150 || !e.getFrustum().isVisible(new net.minecraft.world.phys.AABB(at, at).inflate(p.kind == Ruin.Lump.TREE ? 14 : 4))) continue;
         float gone = Mth.clamp((p.life - p.age - partial) / 12, 0, 1), turn = Mth.lerp(partial, p.turnO, p.turn);
         if (p.kind == Ruin.Lump.ROCK) {
            // no boulder in the lens
            gone *= (float)Mth.clamp((at.distanceTo(eye) - 3) / 3, 0, 1);
         }
         if (gone <= 0) continue;
         s.pushPose();
         s.translate(at.x - eye.x, at.y - eye.y - (p.kind == Ruin.Lump.TREE ? (1 - gone) * 1.4 : 0), at.z - eye.z);
         Vec3 d = p.way.multiply(1, 0, 1).normalize();
         if (d.lengthSqr() < 0.5) d = new Vec3(1, 0, 0);
         s.mulPose(new org.joml.Quaternionf().rotationAxis((float)Math.toRadians(turn), (float)d.z, 0, (float)-d.x));
         if (p.kind == Ruin.Lump.ROCK) s.scale(gone, gone, gone);
         s.translate(-0.5, 0, -0.5);
         for (int i = 0; i < p.cells.length; i++) {
            BlockState b = p.what[i];
            if (b.getRenderShape() != RenderShape.MODEL) continue;
            int c = p.cells[i];
            s.pushPose();
            s.translate((c & 127) - 32, (c >> 7 & 127) - 32, (c >> 14 & 127) - 32);
            // the leaves keep the green of the place they grew in
            var model = MC.getBlockRenderer().getBlockModel(b);
            int hue = MC.getBlockColors().getColor(b, MC.level, p.root, 0);
            for (RenderType r : model.getRenderTypes(b, DICE, ModelData.EMPTY))
               MC.getBlockRenderer().getModelRenderer().renderModel(s.last(), out.getBuffer(net.minecraftforge.client.RenderTypeHelper.getEntityRenderType(r, false)), b, model, (hue >> 16 & 255) / 255F, (hue >> 8 & 255) / 255F, (hue & 255) / 255F, p.light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, r);
            s.popPose();
         }
         s.popPose();
      }
      out.endBatch();
   }
}
