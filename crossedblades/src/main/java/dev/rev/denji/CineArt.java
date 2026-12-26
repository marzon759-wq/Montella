package dev.rev.denji;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** What only one fighter can do: chains, mirrors, a black sun. Each picture is asked for by name from the script. */
final class CineArt {
   private static final Vec3 UP = new Vec3(0, 1, 0);

   private CineArt() {}

   private static float sat(float x) { return Mth.clamp(x, 0, 1); }
   private static float h(int i) { return IchigoFX.hash(i); }
   private static double r() { return CineFX.r(); }
   private static Vec3 round(double a, double d, double y) { return new Vec3(Math.cos(a) * d, y, Math.sin(a) * d); }

   static void play(Cinema.Play p, Script.Ev e, Vec3 actor, Vec3 body, Vec3 at, IchigoFX.Ink ink) {
      if (e.cue().startsWith("sung_")) { SungFX.art(p, e, actor, body, at); return; }
      if (e.cue().startsWith("jin_")) { JinFX.art(p, e, actor, body, at); return; }
      int life = Math.max(1, e.arg());
      float w = e.power();
      Vec3 way = p.ground.dir(), side = new Vec3(-way.z, 0, way.x);
      Function<CineFX.Brush, Vec3> hand = b -> hand(p, b.partial), prey = b -> prey(p, b.partial);
      switch (e.cue()) {
         case "chain" -> line(hand, prey, life, w, true, 0xB9BEC6, 0x3A3D44, e.at() == null);
         case "cloth" -> line(hand, prey, life, w, false, 0xF4F1E8, 0x9A968A, false);
         case "rope" -> line(hand, prey, life, w, false, ink.edge(), ink.glow(), true);
         case "anchor" -> line(b -> at, prey, life, w, true, 0xB9BEC6, 0x3A3D44, true);
         case "tow" -> line(hand, b -> at, life, w, true, 0xB9BEC6, 0x3A3D44, false);
         case "blood" -> blood(at, w, ink);
         case "fountain" -> CineFX.add(life, (b, t) -> {}, () -> { Vec3 q = prey(p, 1); if (q != null) blood(q, w, ink); });
         case "grind" -> CineFX.add(life, (b, t) -> {}, () -> {
            LivingEntity a = p.actor();
            if (a == null) return;
            Vec3 v = new Vec3(a.getX() - a.xo, 0, a.getZ() - a.zo);
            for (int i = 0; i < CineFX.amount(7 * w); i++) CineFX.spark(a.position().add(side.scale(i % 2 == 0 ? 0.6 : -0.6)).add(0, 0.12, 0), v.scale(-0.5 - CineFX.R.nextDouble() * 0.5).add(r() * 0.12, 0.12 + CineFX.R.nextDouble() * 0.22, r() * 0.12), 0.035F, 1.8F, 9 + CineFX.R.nextInt(8), i % 3 == 0 ? 0xFFFFFF : 0xFF8A3C, 0.03F);
         });
         case "smoke" -> CineFX.add(life, (b, t) -> {}, () -> {
            LivingEntity a = p.actor();
            // the exhaust climbs off the back and never covers the body
            if (a != null && Math.random() < 0.3 * w) CineFX.puff(a.position().add(a.getLookAngle().multiply(-0.5, 0, -0.5)).add(r() * 0.3, a.getBbHeight() + 0.1, r() * 0.3), new Vec3(r() * 0.03, 0.12, r() * 0.03), 0.2F, 0.035F, 16, 0x3A332E, 0.34F);
         });
         case "mirrors" -> mirrors(at, way, side, (int)w, life, ink);
         case "corridor" -> corridor(at, way, side, w, life, ink);
         case "shatter" -> shatter(at, w, life, ink);
         case "images" -> {
            List<Vec3> many = new ArrayList<>();
            int n = (int)w;
            for (int i = 0; i < n; i++) many.add(at.add(round(i * Math.PI * 2 / n + 0.4, 4.6, 0)));
            CineFX.ghost(p.actor(), many, life, ink.glow(), 0.7F);
         }
         case "fates" -> {
            List<Vec3> many = new ArrayList<>();
            for (int i = 0; i < 5; i++) many.add(at.add(side.scale((i - 2) * w)).add(way.scale(h(i) * 1.6)));
            CineFX.ghost(p.victim(), many, life, ink.glow(), 0.2F);
         }
         case "wheel" -> wheel(b -> {
            float k = sat((b.clock) / life), f = 1 - Math.abs(2 * k - 1);
            Vec3 a = hand(p, b.partial), v = prey(p, b.partial);
            return a == null || v == null ? null : a.lerp(v.add(v.subtract(a).scale(0.25)), CineFX.smooth(f)).add(side.scale(Math.sin(k * Math.PI * 2) * 2.4));
         }, life, w, w, ink);
         case "wheelorbit" -> wheel(b -> { Vec3 v = prey(p, b.partial); return v == null ? null : v.add(round(b.clock * 0.62, 3.4 * (1 - 0.75 * b.clock / life), 0.3)); }, life, w, w, ink);
         case "wheelhold" -> wheel(prey, life, 0.4F, w, ink);
         case "wheelback" -> wheel(b -> { Vec3 a = hand(p, b.partial); return a == null ? null : a.add(0, 0.9 + 13 * Math.pow(1 - b.clock / life, 2), 0); }, life, w, w * 0.55F, ink);
         case "spinblade" -> spinblade(p, life, w, ink);
         case "throwblade" -> thrown(p, life, w, ink, e.arg() > 30 ? 5 : 4, p.script.form == 13);
         case "thread" -> thread(p, actor.add(0, 1, 0), life, w, ink);
         case "mugetsu" -> mugetsu(actor, way, side, w, life);
         case "darkpillar" -> darkpillar(p, w, life, ink);
         case "feathers" -> CineFX.add(life, (b, t) -> {}, () -> {
            for (int i = 0; i < CineFX.amount(3); i++) CineFX.puff(at.add(r() * w, 1 + CineFX.R.nextDouble() * w, r() * w), new Vec3(r() * 0.03, -0.05, r() * 0.03), 0.1F + 0.16F * CineFX.R.nextFloat(), -0.002F, 40, 0x050408, 0.95F);
         });
         case "eclipse" -> eclipse(b -> at, b -> w * IchigoFX.ease(b.clock / 26) * (1 + 0.5F * b.clock / life), life, ink);
         case "eclipsefall" -> {
            Vec3 from = p.ground.pos(new Script.Pt(Script.V, 16, 20, 0));
            eclipse(b -> from.lerp(at, Math.pow(sat(b.clock / (life * 0.62F)), 2.2)), b -> w * (b.clock < life * 0.62F ? 1 : 1 - 0.45F * sat((b.clock - life * 0.62F) / (life * 0.38F))), life, ink);
         }
         case "crown" -> crown(at, w, life, 0, ink);
         case "crownfall" -> crown(at, w, life, 15, ink);
         case "spears" -> spears(at, (int)w, life, 5, 2.2, ink);
         case "rain" -> spears(at, (int)w, life, 1, 5.5, ink);
         case "javelin" -> {
            Vec3 a = hand(p, 1), to = p.ground.pos(new Script.Pt(Script.V, 0, 18, 0));
            CineFX.add(life, (b, t) -> {
               float k = t / life;
               Vec3 q = a.lerp(to, k), d = to.subtract(a).normalize().scale(2);
               beamlet(b, q.subtract(d), q.add(d), 0.3F, ink, 1);
               if (k > 0.6F) for (int i = 0; i < 24; i++) { Vec3 s = round(i * 2.4, 5.5 * Math.sqrt(i / 24.0) * (k - 0.6) / 0.4, 0); beamlet(b, q.add(s).subtract(d), q.add(s).add(d), 0.16F, ink, (k - 0.6F) / 0.4F); }
            });
         }
         case "ripple" -> CineFX.add(life, (b, t) -> {
            for (int i = 0; i < 5; i++) {
               float k = (t * 0.022F + i * 0.2F) % 1, a = (1 - k) * Math.min(1, t / 8) * sat((life - t) / 12);
               b.disc(CineFX.RING, at.add(0, 0.09 + i * 0.004, 0), UP, 0.6F + w * k, i, i % 2 == 0 ? 0xFFFFFF : ink.glow(), a * 0.8F);
            }
            b.disc(CineFX.GLOW, at.add(0, 0.07, 0), UP, w * 0.9F, 0, 0x8FC8FF, 0.34F * Math.min(1, t / 8) * sat((life - t) / 12));
         });
         case "butterflies" -> butterflies(e.at() == null ? b -> actorMid(p, b.partial) : prey, w, life, ink);
         case "negacion" -> negacion(at, life);
         case "jaws" -> heads(p, w, life);
         case "cutside" -> split(at, side, w, life, ink);
         case "cutway" -> split(at, way, w, life, ink);
         case "cutup" -> split(at, UP.scale(0.86).add(side.scale(0.5)), w, life, ink);
         case "konso" -> konso(p, w, life, ink);
         case "cocoon" -> cocoon(p, w, life);
         case "orb" -> orb(b -> { Vec3 q = hand(p, b.partial), v = prey(p, b.partial); return q == null || v == null ? null : q.add(v.subtract(q).normalize().scale(0.7)); }, w, life, ink, false);
         case "orbhorn" -> orb(b -> { LivingEntity a = p.actor(); if (a == null) return null; Vec3 q = a.getPosition(b.partial).add(0, a.getBbHeight() * 0.98, 0), v = prey(p, b.partial); return v == null ? q : q.add(v.subtract(q).normalize().scale(0.75)); }, w, life, ink, false);
         case "orbin" -> orb(prey, w, life, ink, true);
         case "twins" -> { for (int s = -1; s <= 1; s += 2) { int m = s; orb(b -> { LivingEntity a = p.actor(); return a == null ? null : a.getPosition(b.partial).add(0, 1.5, 0).add(side.scale(m * 1.35)); }, w, life, ink, false); } }
         case "step" -> CineFX.add(life, (b, t) -> {
            float k = IchigoFX.ease(t / life);
            b.disc(CineFX.RING, at.add(0, 0.08, 0), UP, 0.25F + w * k, 0, 0xFFFFFF, 1 - t / life);
            b.disc(CineFX.GLOW, at.add(0, 0.07, 0), UP, 0.3F + w * 0.6F * k, 0, ink.glow(), (1 - t / life) * 0.9F);
         });
         case "storm" -> CineFX.add(life, new CineFX.Draw() { @Override public void at(CineFX.Brush b, float t) { cloud(b, at, w, t, life, ink); } }, () -> {
            if (CineFX.R.nextInt(5) == 0) CineFX.bolt(at.add(round(CineFX.R.nextDouble() * 6.28, 3 + CineFX.R.nextDouble() * w, 0)), ink, 8);
         });
         case "arcs" -> CineFX.add(life, (b, t) -> {
            Vec3 v = prey(p, b.partial);
            if (v == null) return;
            VertexConsumer q = b.out.getBuffer(IchigoFX.Paint.PEN);
            for (int i = 0; i < 5; i++) { Vec3 a = round(i * 2.4 + (int)(t / 2), 0.9 * w, h(i + (int)(t / 2)) * 2 - 1), c = a.scale(-0.9); NineFX.bolt(q, b.at(v), ink, (float)a.x, (float)a.y, (float)a.z, (float)c.x, (float)c.y, (float)c.z, i * 31 + (int)(t / 2), 0.05F * w, 0.95F); }
         });
         case "gale" -> {
            Vec3 d = body.subtract(actor.add(0, 1, 0)).normalize();
            CineFX.add(life, (b, t) -> {
               for (int i = 0; i < 26; i++) {
                  float k = (t * 0.07F + h(i)) % 1;
                  Vec3 q = actor.add(0, 0.2 + h(i + 60) * 3.4, 0).add(side.scale((h(i + 30) - 0.5) * 9)).add(d.scale(-1.5 + (w < 0 ? -1 : 1) * k * 16));
                  b.ribbon(CineFX.STREAK, q, q.add(d.scale((w < 0 ? -1 : 1) * 3.2)), 0.05F, 0.01F, 0xFFFFFF, sat((life - t) / 6) * (1 - k) * 0.7F, 0);
               }
            }, () -> {
               for (int i = 0; i < CineFX.amount(5); i++) {
                  Vec3 q = actor.add(side.scale(r() * 5)).add(d.scale((w < 0 ? -1 : 1) * CineFX.R.nextDouble() * 5)).add(0, 0.3, 0);
                  CineFX.puff(q, d.scale(w * 0.5).add(0, 0.06, 0), 0.8F, 0.09F, 24, CineFX.dust(CineFX.ground(q), q), 0.6F);
               }
            });
         }
         case "glass" -> glass(at, way, side, w, life, ink);
         case "bands" -> bands(p, (int)w, life);
         case "eyes" -> CineFX.add(life, (b, t) -> {
            Vec3 v = prey(p, b.partial);
            if (v == null) return;
            float k = t / life, far = 5.5F * (1 - (float)Math.pow(k, 5));
            for (int i = 0; i < 12; i++) {
               Vec3 q = v.add(round(i * Math.PI / 3 + t * 0.03 * (i < 6 ? 1 : -1), far * (i < 6 ? 1 : 0.7), i < 6 ? 0.4 : 3 * far / 5.5));
               float in = sat((t - i * 1.6F) / 5), s = w * in * (1 + 0.15F * Mth.sin(t + i));
               b.board(CineFX.GLOW, q, s * 1.6F, 0, 0x8A2BFF, in);
               b.board(CineFX.GLOW, q, s * 0.6F, 0, 0xFFFFFF, in);
               b.board(CineFX.FLARE, q, s * 1.6F, t * 0.1F, 0xD9A6FF, in * 0.8F);
               b.ribbon(CineFX.STREAK, q, v, 0.05F, 0.02F, 0xB070FF, in * k, in * k);
            }
         });
         case "mask" -> CineFX.add(life, (b, t) -> {
            LivingEntity a = p.actor();
            if (a == null) return;
            Vec3 f = a.getPosition(b.partial).add(0, a.getBbHeight() * 0.9, 0);
            float k = sat(t / (life * 0.6F)), far = (1 - k * k) * 1.8F;
            for (int i = 0; i < 26; i++) { Vec3 q = f.add(round(i * 2.4, far * (0.4 + h(i)) + 0.27, (h(i + 9) - 0.5) * (far * 2 + 0.4))); tri(b, q, 0.12F * (1.2F - k * 0.6F), i + t * 0.3F * (1 - k), i % 6 == 0 ? 0xC01616 : 0xF7F2E6, k < 1 ? 1 : sat((life - t) / 4)); }
         });
         case "gravity" -> CineFX.add(life, (b, t) -> {
            Vec3 v = prey(p, b.partial);
            if (v == null) return;
            float a = Math.min(1, t / 5) * sat((life - t) / 6);
            for (int i = 0; i < 30; i++) {
               float k = (t * 0.09F + h(i)) % 1;
               Vec3 q = v.add(round(i * 2.4, w * Math.sqrt(h(i + 40)), 7 * (1 - k) - 0.8));
               b.ribbon(CineFX.STREAK, q.add(0, 2.4, 0), q, 0.02F, 0.09F, i % 4 == 0 ? 0xFFFFFF : ink.glow(), 0, a * 0.8F);
            }
            for (int i = 0; i < 3; i++) { float k = 1 - (t * 0.05F + i / 3F) % 1; b.disc(CineFX.RING, v.add(0, -0.85, 0), UP, w * (0.4F + k), i, ink.glow(), a * (1 - k) * 0.9F); }
         });
         case "runes" -> CineFX.add(life, (b, t) -> {
            float a = Math.min(1, t / 10) * sat((life - t) / 8);
            for (int ring = 0; ring < 2; ring++) for (int i = 0; i < 22; i++) {
               double an = i * Math.PI / 11 + t * (ring == 0 ? 0.02 : -0.03), d = w * (ring == 0 ? 1 : 0.68);
               Vec3 q = at.add(round(an, d, 0.5 + ring * 1.7 + 0.16 * Math.sin(t * 0.1 + i))), x = round(an + Math.PI / 2, 0.13, 0);
               for (int j = 0; j < 4; j++) if (h(i * 7 + j + ring * 90) > 0.3F) { double y = 0.22 * j; b.ribbon(CineFX.STREAK, q.add(x).add(0, y, 0), q.subtract(x).add(0, y + (h(i + j) - 0.5) * 0.2, 0), 0.05F, 0.05F, ink.flame(), a, a); }
               b.ribbon(CineFX.STREAK, q, q.add(0, 0.75, 0), 0.045F, 0.045F, ink.edge(), a, a);
            }
            b.disc(CineFX.RING, at.add(0, 0.1, 0), UP, w * 1.1F, t * 0.02F, ink.glow(), a);
         });
         case "giantcoffin" -> CineFX.coffin(at, life, w, w * 3.1);
         case "implode" -> CineFX.add(life, (b, t) -> {
            float k = t / life, s = w * (1 - k * k);
            for (int i = 0; i < 40; i++) { Vec3 d = round(i * 2.4, 1, (h(i) - 0.5) * 2).normalize(); b.ribbon(CineFX.STREAK, at.add(d.scale(s * 2 * (0.5 + h(i + 5)))), at.add(d.scale(s * 0.6 * (0.5 + h(i + 5)))), 0.14F, 0.02F, i % 3 == 0 ? 0xFFFFFF : ink.glow(), 0, k); }
            ball(b, at, s * 0.5F, 0x040208, 1);
            b.board(CineFX.RING, at, s * 0.8F, t, ink.glow(), 1);
         });
         case "shardrain" -> CineFX.add(life, (b, t) -> {
            Vec3 a = actorMid(p, b.partial), v = prey(p, b.partial);
            if (a == null || v == null) return;
            for (int i = 0; i < 46; i++) {
               float start = life * 0.35F + i * 0.24F, k = sat((t - start) / 5);
               Vec3 from = a.add(round(i * 2.4, 1.5 + 2.6 * h(i), h(i + 11) * 4 - 0.6)), q = from.lerp(v, k * k);
               if (k < 1) { tri(b, q, 0.34F, i + t * 0.1F, 0xFFFFFF, Math.min(1, t / 4)); if (k > 0) b.ribbon(CineFX.STREAK, q, q.subtract(v.subtract(from).normalize().scale(2.4)), 0.12F, 0, ink.edge(), 0.9F, 0); }
            }
         });
         case "serpent" -> serpent(p, at, w, life);
         case "xscar" -> { for (int s = -1; s <= 1; s += 2) split(at, way.add(side.scale(s)).normalize(), w, life, s < 0 ? ink : IchigoFX.bladeInk(21, true)); }
         case "grip" -> CineFX.add(life, (b, t) -> {
            // five fingers and the light that runs out between them
            LivingEntity v = p.victim();
            if (v == null) return;
            Vec3 n = v.getPosition(b.partial).add(0, v.getBbHeight() * 0.83, 0);
            float in = sat(t / 4), out = sat((life - t) / 4), beat = 0.75F + 0.25F * Mth.sin(t * 1.3F);
            b.disc(CineFX.RING, n, UP.add(way.scale(0.25)), 0.3F + 0.5F * (1 - in), t * 0.1F, 0xFFFFFF, in * out * beat);
            b.board(CineFX.GLOW, n, 0.62F * beat, 0, ink.glow(), 0.55F * in * out);
            for (int i = 0; i < 9; i++) {
               float k = (t * 0.11F + h(i)) % 1;
               Vec3 d = round(i * 2.4, 0.25 + 1.1 * k, 0.25 * (h(i + 20) - 0.5) + 0.5 * k);
               b.ribbon(CineFX.STREAK, n.add(d.scale(0.7)), n.add(d), 0.045F * (1 - k), 0.01F, i % 3 == 0 ? 0xFFFFFF : ink.edge(), out * (1 - k), 0);
            }
         });
         case "fistcharge" -> CineFX.add(life, (b, t) -> {
            LivingEntity a = p.actor();
            if (a == null) return;
            Vec3 q = a.getPosition(b.partial).add(0, a.getBbHeight() * 0.72, 0).subtract(way.scale(0.6)).add(side.scale(0.5));
            float k = sat(t / life);
            for (int i = 0; i < 14; i++) {
               float z = 1 - (t * 0.13F + h(i)) % 1;
               Vec3 d = round(i * 2.4, 1.7 * z, (h(i + 9) - 0.5) * 2.4 * z);
               b.ribbon(CineFX.STREAK, q.add(d), q.add(d.scale(0.55)), 0.015F, 0.07F, i % 3 == 0 ? 0xFFFFFF : ink.glow(), 0, 1 - z * 0.5F);
            }
            b.board(CineFX.GLOW, q, w * (0.35F + 0.75F * k), 0, ink.glow(), 0.4F + 0.5F * k);
            b.board(CineFX.FLARE, q, w * (0.5F + 1.2F * k), t * 0.12F, 0xFFFFFF, k);
         });
         case "tip" -> CineFX.add(life, (b, t) -> {
            Vec3 q = e.at() != null ? at : hand(p, b.partial);
            if (q == null) return;
            float k = sat(t / life), a = sat(t / 2) * sat((life - t) / 2);
            b.board(CineFX.FLARE, q, w * (0.35F + 0.9F * k), 0.2F, 0xFFFFFF, a);
            b.board(CineFX.GLOW, q, w * (0.25F + 0.5F * k), 0, ink.glow(), a);
            b.disc(CineFX.RING, q, way, w * 1.5F * (1 - (t * 0.12F) % 1), t, ink.edge(), a * 0.8F);
         });
         case "crystal" -> CineFX.add(life, (b, t) -> {
            LivingEntity v = p.victim();
            if (v == null) return;
            Vec3 n = v.getPosition(b.partial);
            float grow = IchigoFX.ease(t / 6);
            for (int i = 0; i < 16; i++) {
               double an = i * 2.4, lean = 0.5 + 0.35 * h(i);
               Vec3 foot = n.add(round(an, 0.95, 0.1 + 0.9 * h(i + 7))), top = n.add(round(an + 0.5, 0.42, (0.9 + 1.5 * h(i + 3)) * grow));
               Vec3 x = round(an + Math.PI / 2, 0.13 * grow * lean, 0);
               b.solid(foot.add(x), top.add(x.scale(0.3)), top.subtract(x.scale(0.3)), foot.subtract(x), i % 3 == 0 ? 0xFFFFFF : IchigoFX.mix(ink.edge(), 0xFFFFFF, 0.35F), 0.62F);
               b.ribbon(CineFX.STREAK, foot, top, 0.05F, 0.02F, 0xFFFFFF, 0.9F, 0.9F);
            }
            b.board(CineFX.GLOW, n.add(0, 1, 0), 1.7F, 0, ink.glow(), 0.4F * grow);
         });
         default -> Strike.stage(e.cue(), p, actor, body, at, w, life, ink);
      }
   }

   // ------------------------------------------------------------------ where things are
   private static Vec3 hand(Cinema.Play p, float partial) {
      LivingEntity a = p.actor(), v = p.victim();
      if (a == null || v == null) return null;
      Vec3 q = a.getPosition(partial), d = v.getPosition(partial).subtract(q).multiply(1, 0, 1);
      return q.add(0, a.getBbHeight() * 0.74, 0).add(d.lengthSqr() < 0.01 ? Vec3.ZERO : d.normalize().scale(0.75));
   }

   private static Vec3 prey(Cinema.Play p, float partial) {
      LivingEntity v = p.victim();
      return v == null ? null : v.getPosition(partial).add(0, v.getBbHeight() * 0.55, 0);
   }

   private static Vec3 actorMid(Cinema.Play p, float partial) {
      LivingEntity a = p.actor();
      return a == null ? null : a.getPosition(partial).add(0, a.getBbHeight() * 0.55, 0);
   }

   // ------------------------------------------------------------------ simple shapes
   static void tri(CineFX.Brush b, Vec3 q, float s, float turn, int c, float a) {
      Vec3 x = new Vec3(Math.cos(turn), Math.sin(turn * 1.7), Math.sin(turn)).normalize(), y = x.cross(new Vec3(0.3, 1, 0.2)).normalize();
      b.solid(q.add(x.scale(s * 1.5)), q.add(y.scale(s * 0.6)), q.subtract(x.scale(s)), q.subtract(y.scale(s * 0.4)), c, a);
   }

   /** a flat black or white disc turned to the eye: a ball without shading */
   static void ball(CineFX.Brush b, Vec3 p, float s, int c, float a) {
      Vec3 x = new Vec3(b.right).scale(s), y = new Vec3(b.up).scale(s);
      for (int i = 0; i < 14; i++) {
         double u = i * Math.PI / 14, v = (i + 1) * Math.PI / 14;
         Vec3 p1 = x.scale(Math.cos(u)).add(y.scale(Math.sin(u))), p2 = x.scale(Math.cos(v)).add(y.scale(Math.sin(v))), p3 = x.scale(Math.cos(u)).subtract(y.scale(Math.sin(u))), p4 = x.scale(Math.cos(v)).subtract(y.scale(Math.sin(v)));
         b.solid(p.add(p1), p.add(p2), p.add(p4), p.add(p3), c, a);
      }
   }

   static void beamlet(CineFX.Brush b, Vec3 p, Vec3 q, float w, IchigoFX.Ink ink, float a) {
      b.ribbon(CineFX.STREAK, p, q, w * 1.6F, w * 1.6F, ink.glow(), a * 0.8F, a * 0.8F);
      b.ribbon(CineFX.STREAK, p, q, w * 0.7F, w * 0.7F, ink.edge(), a, a);
      b.ribbon(CineFX.STREAK, p, q, w * 0.35F, w * 0.35F, 0xFFFFFF, a, a);
   }

   // ------------------------------------------------------------------ chains, cloth, rope
   static void line(Function<CineFX.Brush, Vec3> from, Function<CineFX.Brush, Vec3> to, int life, float w, boolean links, int light, int deep, boolean wrap) {
      CineFX.add(life, (b, t) -> {
         Vec3 a = from.apply(b), z = to.apply(b);
         if (a == null || z == null) return;
         float out = IchigoFX.ease(t / 4), fade = sat((life - t) / 3);
         Vec3 end = a.lerp(z, out), d = end.subtract(a);
         double len = d.length(), slack = 0.3 * (1 - out) + (links ? 0.02 : 0.05) * len * Math.exp(-t * 0.1);
         int n = Mth.clamp((int)(len / (links ? 0.32 : 0.5)), 2, 90);
         Vec3 last = a, s = d.cross(UP).lengthSqr() < 0.001 ? new Vec3(1, 0, 0) : d.cross(UP).normalize(), u = s.cross(d).normalize();
         for (int i = 1; i <= n; i++) {
            double k = i / (double)n, bow = 4 * k * (1 - k);
            Vec3 q = a.add(d.scale(k)).add(s.scale(Math.sin(k * 11 - t * 0.8) * slack * bow)).add(0, -slack * bow * 1.4, 0);
            if (links) link(b, last, q, i % 2 == 0 ? s : u, w, light, deep, fade);
            else { strap(b, last, q, w, light, deep, fade, wrap); }
            last = q;
         }
         if (links) tri(b, end, w * 2.2F, 0, light, fade);
         if (wrap && out > 0.95F) for (int c = 0; c < 3; c++) {
            Vec3 l = null;
            for (int i = 0; i <= 14; i++) {
               Vec3 q = z.add(round(i * Math.PI / 7 + c, 0.52, (c - 1) * 0.38 + 0.12 * Math.sin(i * 0.9 + c)));
               if (l != null) { if (links) link(b, l, q, i % 2 == 0 ? UP : q.subtract(z).normalize(), w * 0.8F, light, deep, fade); else strap(b, l, q, w, light, deep, fade, true); }
               l = q;
            }
         }
      });
   }

   /** cloth is plain cloth; what is made of spirit is a band of ink with light running along both edges */
   private static void strap(CineFX.Brush b, Vec3 p, Vec3 q, float w, int light, int deep, float a, boolean spirit) {
      Vec3 h = new Vec3(0, w, 0), e = new Vec3(0, w * 0.72, 0);
      b.solid(p.add(h), q.add(h), q.subtract(h), p.subtract(h), spirit ? 0x0A080E : light, a);
      if (!spirit) { b.solid(p.subtract(e), q.subtract(e), q.subtract(h), p.subtract(h), deep, a); return; }
      b.ribbon(CineFX.STREAK, p.add(h), q.add(h), w * 0.7F, w * 0.7F, deep, a, a);
      b.ribbon(CineFX.STREAK, p.subtract(h), q.subtract(h), w * 0.7F, w * 0.7F, deep, a, a);
      b.ribbon(CineFX.STREAK, p.add(h), q.add(h), w * 0.22F, w * 0.22F, 0xFFFFFF, a, a);
   }

   /** one steel oval, seen as a frame of four bars */
   static void link(CineFX.Brush b, Vec3 p, Vec3 q, Vec3 side, float w, int light, int deep, float a) {
      Vec3 d = q.subtract(p).scale(0.16), x = side.scale(w), y = side.scale(w * 0.42);
      p = p.subtract(d);
      q = q.add(d);
      b.solid(p.add(x), q.add(x), q.add(y), p.add(y), light, a);
      b.solid(p.subtract(x), q.subtract(x), q.subtract(y), p.subtract(y), deep, a);
      b.solid(p.add(x), p.subtract(x), p.subtract(x).add(d), p.add(x).add(d), light, a);
      b.solid(q.add(x), q.subtract(x), q.subtract(x).subtract(d), q.add(x).subtract(d), deep, a);
   }

   static void blood(Vec3 at, float w, IchigoFX.Ink ink) {
      boolean red = Client.spatter;
      for (int i = 0; i < CineFX.amount(11 * w); i++) {
         Vec3 v = CineFX.ball().scale(0.24 + 0.16 * w).add(0, 0.16 + 0.05 * w, 0);
         CineFX.spark(at, v, 0.05F + 0.05F * CineFX.R.nextFloat(), 1.7F, 14 + CineFX.R.nextInt(14), red ? i % 3 == 0 ? 0xFF2A1A : 0xB00808 : ink.glow(), 0.05F);
         if (red && i % 2 == 0) CineFX.puff(at.add(CineFX.ball().scale(0.3)), v.scale(0.7), 0.13F + 0.1F * CineFX.R.nextFloat(), 0.012F, 14 + CineFX.R.nextInt(10), i % 4 == 0 ? 0x5E0404 : 0x8E0A08, 0.85F);
      }
   }

   // ------------------------------------------------------------------ mirrors
   static void pane(CineFX.Brush b, Vec3 mid, Vec3 x, double tall, float grow, float t, int seed, IchigoFX.Ink ink, float a) {
      Vec3 y = new Vec3(0, tall * 0.5 * grow, 0), n = x.cross(UP).normalize();
      Vec3 p = mid.subtract(x).subtract(y), q = mid.add(x).subtract(y), u = mid.add(x).add(y), v = mid.subtract(x).add(y);
      b.solid(p, q, u, v, ink.body(), a * 0.30F);
      b.solid(p.add(n.scale(0.03)), q.add(n.scale(0.03)), u.add(n.scale(0.03)), v.add(n.scale(0.03)), ink.edge(), a * 0.13F);
      for (Vec3[] s : new Vec3[][]{{p, q}, {q, u}, {u, v}, {v, p}}) { b.ribbon(CineFX.STREAK, s[0], s[1], 0.09F, 0.09F, ink.glow(), a, a); b.ribbon(CineFX.STREAK, s[0], s[1], 0.035F, 0.035F, 0xFFFFFF, a, a); }
      // a gleam wandering over it
      float k = (t * 0.018F + h(seed)) % 1.4F - 0.2F;
      for (int i = 0; i < 2; i++) { double f = Mth.clamp(k + i * 0.13, 0, 1), g = Mth.clamp(k + i * 0.13 - 0.25, 0, 1); b.ribbon(CineFX.STREAK, p.lerp(v, f), q.lerp(u, g), 0.16F, 0.16F, 0xFFFFFF, a * 0.35F, a * 0.35F); }
   }

   static void mirrors(Vec3 at, Vec3 way, Vec3 side, int n, int life, IchigoFX.Ink ink) {
      CineFX.add(life, (b, t) -> {
         for (int i = 0; i < n; i++) {
            float in = IchigoFX.ease((t - i * 1.5F) / 8), a = in * sat((life - t) * 0.7F);
            double an = i * Math.PI * 2 / n;
            Vec3 out = way.scale(Math.cos(an)).add(side.scale(Math.sin(an))), x = way.scale(-Math.sin(an)).add(side.scale(Math.cos(an)));
            pane(b, at.add(out.scale(6)).add(0, 2.7, 0), x.scale(6 * Math.tan(Math.PI / n) * 0.88), 5.2, in, t, i, ink, a);
         }
         b.disc(CineFX.RING, at.add(0, 0.1, 0), UP, 6, t * 0.01F, ink.glow(), Math.min(1, t / 10) * sat((life - t) / 3) * 0.8F);
      });
   }

   static void corridor(Vec3 at, Vec3 way, Vec3 side, float len, int life, IchigoFX.Ink ink) {
      CineFX.add(life, (b, t) -> {
         // towards the end the walls close in
         float shut = sat((t - (life - 22)) / 22), gone = sat((life - t) * 0.7F);
         for (int i = 0; i < 6; i++) for (int s = -1; s <= 1; s += 2) {
            float in = IchigoFX.ease((t - i * 2F) / 8);
            Vec3 m = at.add(way.scale((i - 0.5) * len / 5)).add(side.scale(s * 3.1 * (1 - 0.72 * shut * shut))).add(0, 2.5, 0);
            pane(b, m, way.scale(len / 11), 4.9, in, t, i * 2 + s, ink, in * gone);
         }
         for (int s = 0; s < 2; s++) pane(b, at.add(way.scale(s == 0 ? -len * 0.22 : len * 1.02)).add(0, 2.5, 0), side.scale(2.7), 4.9, Math.min(1, t / 14), t, s + 40, ink, Math.min(1, t / 14) * gone * 0.8F);
      });
   }

   static void shatter(Vec3 at, float w, int life, IchigoFX.Ink ink) {
      int n = CineFX.amount(26 + 16 * w), seed = CineFX.R.nextInt(999);
      CineFX.add(life, (b, t) -> {
         float a = sat((life - t) / 8);
         for (int i = 0; i < n; i++) {
            Vec3 d = round(i * 2.4 + h(seed + i), 1, h(seed + i + 40) * 1.6 - 0.5);
            double far = w * (0.15 + 0.9 * h(seed + i + 7)) * (1 - Math.exp(-t * 0.16)) * 1.4;
            Vec3 q = at.add(d.scale(far)).add(0, -0.006 * t * t * (0.5 + h(i)), 0);
            tri(b, q, (0.09F + 0.05F * w) * (0.5F + h(i + 3)), i + t * (0.06F + 0.12F * h(i + 5)), i % 4 == 0 ? 0xFFFFFF : i % 3 == 0 ? ink.glow() : ink.edge(), a * 0.85F);
         }
      });
      CineFX.flash(at, w * 0.7F, ink, 6);
   }

   static void glass(Vec3 at, Vec3 way, Vec3 side, float w, int life, IchigoFX.Ink ink) {
      CineFX.add(life, (b, t) -> {
         float a = sat((life - t) / 4);
         for (int i = 0; i < 15; i++) {
            Vec3 last = at;
            double an = i * 0.4189 + h(i) * 0.3;
            for (int j = 0; j < 6; j++) {
               if (t < j * 1.6F + h(i + j) * 2) break;
               an += (h(i * 9 + j) - 0.5) * 0.7;
               double len = w * (0.12 + 0.2 * h(i + j * 13));
               Vec3 q = last.add(side.scale(Math.cos(an) * len)).add(0, Math.sin(an) * len, 0);
               float k = 0.13F * w / 8 * (1 - j * 0.13F);
               b.ribbon(CineFX.STREAK, last, q, k * 2.6F, k * 2.2F, ink.glow(), a * 0.8F, a * 0.8F);
               b.ribbon(CineFX.STREAK, last, q, k, k * 0.8F, 0xFFFFFF, a, a);
               if (j > 0 && i % 2 == 0) { Vec3 z = q.add(side.scale(-Math.sin(an) * len * 0.8)).add(0, Math.cos(an) * len * 0.8, 0); b.ribbon(CineFX.STREAK, q, z, k, 0.01F, ink.edge(), a, 0.2F); }
               last = q;
            }
         }
      });
   }

   // ------------------------------------------------------------------ blades that leave the hand
   static void sword(CineFX.Brush b, Vec3 grip, Vec3 d, Vec3 flat, float w, int form) {
      boolean big = form == 13, black = form == 16;
      d = d.normalize();
      Vec3 x = flat.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : flat.normalize(), z = d.cross(x).normalize();
      double len = big ? 2.0 : 1.75, wide = (big ? 0.2 : 0.075) * w;
      Vec3 tip = grip.add(d.scale(len * w)), base = grip.add(d.scale(0.1));
      int steel = black ? 0x15131A : 0xDDE3EA, back = black ? 0x3A2A34 : 0x16181D;
      for (Vec3 s : new Vec3[]{x, z.scale(big ? 0.12 : 0.4)}) {
         Vec3 e = s.scale(wide);
         b.solid(base.add(e), tip.add(e.scale(0.2)), tip.subtract(d.scale(0.4 * w)).subtract(e.scale(0.2)), base.subtract(e.scale(0.2)), steel, 1);
         b.solid(base.subtract(e.scale(0.2)), tip.subtract(d.scale(0.4 * w)).subtract(e.scale(0.2)), tip.subtract(d.scale(0.5 * w)).subtract(e), base.subtract(e), back, 1);
         b.solid(grip.add(e.scale(0.4)), base.add(e.scale(0.4)), base.subtract(e.scale(0.4)), grip.subtract(e.scale(0.4)), 0xE8E2D2, 1);
         b.solid(grip.subtract(d.scale(0.55)).add(e.scale(0.4)), grip.add(e.scale(0.4)), grip.subtract(e.scale(0.4)), grip.subtract(d.scale(0.55)).subtract(e.scale(0.4)), 0xE8E2D2, 1);
      }
   }

   private static void spinblade(Cinema.Play p, int life, float w, IchigoFX.Ink ink) {
      CineFX.add(life, (b, t) -> {
         LivingEntity a = p.actor();
         if (a == null) return;
         Vec3 c = a.getPosition(b.partial).add(0, a.getBbHeight() * 1.25, 0);
         float grow = IchigoFX.ease(t / 8), an = t * (0.5F + 0.5F * sat(t / life));
         Vec3 d = round(an, 1, 0.12 * Math.sin(an)), g = c.add(d.scale(1.5 * grow * w));
         b.solid(c.add(0, 0.05, 0), g.add(0, 0.05, 0), g.add(0, -0.05, 0), c.add(0, -0.05, 0), 0xF4F1E8, 1);
         sword(b, g, d, round(an + 1.57, 1, 0), 1.1F, p.script.form);
         for (int i = 0; i < 12; i++) { Vec3 q = c.add(round(an - i * 0.13, 3.6 * grow * w, 0)), z = c.add(round(an - (i + 1) * 0.13, 3.6 * grow * w, 0)); b.ribbon(CineFX.STREAK, q, z, 0.3F, 0.3F, ink.glow(), 1 - i / 12F, 1 - (i + 1) / 12F); b.ribbon(CineFX.STREAK, q, z, 0.1F, 0.1F, 0xFFFFFF, 1 - i / 12F, 1 - (i + 1) / 12F); }
         b.disc(CineFX.RING, c, UP, 3.9F * grow * w, an, ink.edge(), 0.6F);
      }, () -> {
         LivingEntity a = p.actor();
         if (a == null) return;
         for (int i = 0; i < CineFX.amount(4); i++) { double an = CineFX.R.nextDouble() * 6.28; Vec3 q = a.position().add(round(an, 2.8, 0.2)); CineFX.puff(q, round(an + 1.8, 0.24, 0.04), 0.5F, 0.06F, 20, CineFX.dust(CineFX.ground(q), q), 0.55F); }
      });
   }

   private static void thrown(Cinema.Play p, int life, float w, IchigoFX.Ink ink, int flight, boolean cloth) {
      Vec3 from = hand(p, 1);
      if (from == null) return;
      CineFX.add(life, (b, t) -> {
         Vec3 v = prey(p, b.partial), a = hand(p, b.partial);
         if (v == null || a == null) return;
         float k = sat(t / flight);
         Vec3 d = v.subtract(from).normalize(), tip = from.lerp(v.add(d.scale(0.5)), k), grip = tip.subtract(d.scale(1.75 * w));
         sword(b, grip, d, UP, w, p.script.form);
         if (k < 1) beamlet(b, grip.subtract(d.scale(4)), tip, 0.35F, ink, 0.9F);
         if (cloth) for (int i = 0; i < 24; i++) { double q0 = i / 24.0, q1 = (i + 1) / 24.0; Vec3 g = grip.subtract(d.scale(0.5)), x = a.lerp(g, q0).add(0, 0.24 * Math.sin(q0 * 12 - t) * q0 * (1 - q0) * 4, 0), z = a.lerp(g, q1).add(0, 0.24 * Math.sin(q1 * 12 - t) * q1 * (1 - q1) * 4, 0); b.solid(x.add(0, 0.09, 0), z.add(0, 0.09, 0), z.add(0, -0.09, 0), x.add(0, -0.09, 0), i % 2 == 0 ? 0xF4F1E8 : 0xD8D3C4, 1); }
      });
   }

   /** the badge's cross, spun until it is a saw of light */
   private static void wheel(Function<CineFX.Brush, Vec3> where, int life, float w0, float w1, IchigoFX.Ink ink) {
      CineFX.add(life, (b, t) -> {
         b.clock = t;
         Vec3 c = where.apply(b);
         if (c == null) return;
         float s = Mth.lerp(sat(t / life), w0, w1), an = -t * 0.95F, a = sat((life - t) / 2 + 0.3F);
         Vec3 n = new Vec3(0.25, 1, 0.1).normalize(), x = n.cross(new Vec3(0, 0, 1)).normalize(), y = n.cross(x);
         for (int i = 0; i < 4; i++) {
            double q = an + i * Math.PI / 2;
            Vec3 d = x.scale(Math.cos(q)).add(y.scale(Math.sin(q))), e = x.scale(-Math.sin(q)).add(y.scale(Math.cos(q)));
            Vec3 k = c.add(d.scale(s)), l = k.add(e.scale(s * 0.75));
            b.solid(c.add(e.scale(s * 0.14)), k.add(e.scale(s * 0.14)), k.subtract(e.scale(s * 0.14)), c.subtract(e.scale(s * 0.14)), 0x0B0E12, a);
            b.solid(k.add(d.scale(s * 0.13)), l, k.subtract(d.scale(s * 0.17)), k.subtract(e.scale(s * 0.14)), 0x0B0E12, a);
            b.ribbon(CineFX.STREAK, c, k, 0.1F * s, 0.16F * s, ink.glow(), a, a);
            b.ribbon(CineFX.STREAK, k, l, 0.2F * s, 0, ink.edge(), a, a * 0.4F);
         }
         b.disc(CineFX.RING, c, n, s * 1.35F, an, ink.glow(), a);
         b.disc(CineFX.RING, c, n, s * 1.1F, an * 0.7F, 0xFFFFFF, a * 0.7F);
         b.disc(CineFX.GLOW, c, n, s * 1.7F, 0, ink.glow(), a * 0.6F);
      });
   }

   private static void thread(Cinema.Play p, Vec3 from, int life, float w, IchigoFX.Ink ink) {
      Vec3 v0 = prey(p, 1);
      if (v0 == null) return;
      Vec3 to = v0.add(v0.subtract(from));
      CineFX.add(life, (b, t) -> {
         Vec3 v = prey(p, b.partial);
         if (v == null) return;
         float in = IchigoFX.ease(t / 3), end = sat((life - t) / 7), tight = 1 - end;
         Vec3 a = from.lerp(v, tight * tight), z = to.lerp(v, tight * tight);
         for (Vec3 q : new Vec3[]{a, z}) { Vec3 m = v.lerp(q, in); b.ribbon(CineFX.STREAK, v, m, 0.1F * w, 0.1F * w, ink.glow(), 1, 0.9F); b.ribbon(CineFX.STREAK, v, m, 0.035F * w, 0.035F * w, 0xFFFFFF, 1, 1); b.board(CineFX.FLARE, m, 0.5F * w, t * 0.1F, ink.edge(), 0.9F); }
      });
   }

   // ------------------------------------------------------------------ darkness
   static void mugetsu(Vec3 from, Vec3 way, Vec3 side, float w, int life) {
      CineFX.add(life, (b, t) -> {
         float k = IchigoFX.ease(t / (life * 0.75F)), rise = IchigoFX.ease(t / 9), out = sat((life - t) / 9);
         Vec3 c = from.add(way.scale(3 + 34 * k));
         // a wall as wide as the horizon, torn along the top
         for (int layer = 0; layer < 3; layer++) {
            Vec3 lo = null, hi = null;
            for (int i = 0; i <= 44; i++) {
               double u = i / 44.0 * 2 - 1, bow = 1 - u * u;
               double tall = w * rise * (0.35 + 0.65 * bow) * (0.72 + 0.4 * h(i * 3 + layer + (int)(t * 0.6))) * (1 - layer * 0.16);
               Vec3 g = c.add(side.scale(u * (6 + w * 1.15 * k))).add(way.scale(-layer * 2.2 - 9 * u * u * k)).add(0, -2, 0), q = g.add(way.scale(-1.5)).add(0, tall + 2, 0);
               if (lo != null) b.solid(lo, g, q, hi, layer == 1 ? 0x0A0710 : 0x000000, out);
               if (lo != null) b.ribbon(CineFX.STREAK, hi, q, 0.28F, 0.28F, 0x7A5BB8, out * 0.55F, out * 0.55F);
               lo = g;
               hi = q;
            }
         }
         for (int i = 0; i < 30; i++) { float q = (t * 0.05F + h(i)) % 1; Vec3 s = c.add(side.scale((h(i + 40) - 0.5) * w * 2 * k)).add(way.scale(-18 * q)).add(0, w * h(i + 80) * rise, 0); b.solid(s, s.add(0, 0.4, 0), s.add(way.scale(-5)).add(0, 0.1, 0), s.add(way.scale(-5)), 0x000000, out * (1 - q)); }
      });
   }

   static void darkpillar(Cinema.Play p, float w, int life, IchigoFX.Ink ink) {
      CineFX.add(life, (b, t) -> {
         LivingEntity a = p.actor();
         if (a == null) return;
         Vec3 foot = a.getPosition(b.partial).add(0, 1.9, 0);
         float in = IchigoFX.ease(t / 12), out = sat((life - t) / 4);
         Vec3 s = new Vec3(b.right).multiply(1, 0, 1).normalize();
         Vec3 l = null, r = null;
         for (int i = 0; i <= 20; i++) {
            double y = i / 20.0 * 26 * in, k = w * (0.12 + 0.75 * i / 20.0) * (0.8 + 0.35 * h(i + (int)(t * 0.9)));
            Vec3 q = foot.add(0, y, 0), l1 = q.subtract(s.scale(k)), r1 = q.add(s.scale(k));
            if (l != null) { b.solid(l, r, r1, l1, 0x000000, out); b.ribbon(CineFX.STREAK, l, l1, 0.16F, 0.16F, 0x8A6AD0, out * 0.7F, out * 0.7F); b.ribbon(CineFX.STREAK, r, r1, 0.16F, 0.16F, 0x8A6AD0, out * 0.7F, out * 0.7F); }
            l = l1;
            r = r1;
         }
      });
   }

   static void eclipse(Function<CineFX.Brush, Vec3> where, Function<CineFX.Brush, Float> big, int life, IchigoFX.Ink ink) {
      CineFX.add(life, (b, t) -> {
         b.clock = t;
         Vec3 c = where.apply(b);
         float s = big.apply(b), a = sat((life - t) / 3);
         if (s < 0.05F) return;
         ball(b, c, s, 0x050103, a);
         b.board(CineFX.GLOW, b.behind(c, s + 1), s * 3.4F, 0, ink.glow(), a * 0.28F);
         for (int i = 0; i < 3; i++) b.board(CineFX.RING, c, s * (1.32F + 0.1F * i + 0.03F * Mth.sin(t * 0.4F + i)), t * 0.02F * (i - 1), i == 1 ? 0xFFFFFF : ink.glow(), a);
         Vec3 x = new Vec3(b.right), y = new Vec3(b.up);
         for (int i = 0; i < 26; i++) {
            double an = i * 0.2417 * 1.0 + t * 0.012, len = s * (0.3 + 1.1 * h(i + (int)(t * 0.3)) );
            Vec3 d = x.scale(Math.cos(an)).add(y.scale(Math.sin(an)));
            b.ribbon(CineFX.STREAK, c.add(d.scale(s * 0.98)), c.add(d.scale(s + len)), s * 0.09F, 0, i % 4 == 0 ? 0xFFE0D0 : ink.glow(), a, 0);
         }
      });
   }

   // ------------------------------------------------------------------ the crown and the spears
   private static void crown(Vec3 at, float w, int life, int fall, IchigoFX.Ink ink) {
      CineFX.add(life, (b, t) -> {
         float in = fall > 0 ? 1 : IchigoFX.ease(t / 14), k = fall > 0 ? sat(t / fall) : 0, a = in * sat((life - t) / 3), tight = fall > 0 ? 1 - 0.58F * sat((t - fall - 6) / (life - fall - 6)) : 1;
         Vec3 c = at.add(0, fall > 0 ? 16 * (1 - k * k * k) : 0, 0);
         double s = w * tight, turn = t * (fall > 0 ? 0.03 : 0.012);
         int n = 24;
         for (int i = 0; i < n; i++) {
            double u = i * Math.PI * 2 / n + turn, v = (i + 1) * Math.PI * 2 / n + turn, m = (u + v) / 2;
            Vec3 p = c.add(round(u, s, 0)), q = c.add(round(v, s, 0));
            double tall = i % 4 == 0 ? 2.6 : i % 2 == 0 ? 1.6 : 0.9;
            Vec3 tip = c.add(round(m, s * 1.12, 0.8 + tall * w / 4));
            b.solid(p, q, q.add(0, 0.8, 0), p.add(0, 0.8, 0), i % 2 == 0 ? 0xE0A21C : 0xB97A10, a);
            b.solid(p.add(0, 0.8, 0), q.add(0, 0.8, 0), tip, tip, i % 2 == 0 ? 0xFFD152 : 0xE0A21C, a);
            b.ribbon(CineFX.STREAK, p.add(0, 0.8, 0), tip, 0.07F, 0.02F, 0xFFF6D0, a, a);
            b.ribbon(CineFX.STREAK, p, q, 0.12F, 0.12F, ink.glow(), a, a);
            if (i % 4 == 0) b.board(CineFX.FLARE, tip, 1.1F, t * 0.05F, 0xFFFFFF, a * 0.9F);
            if (i % 4 == 2) b.board(CineFX.GLOW, c.add(round(m, s * 1.02, 0.4)), 0.5F, 0, 0xFF3A2A, a);
         }
         b.disc(CineFX.GLOW, c, UP, (float)s * 1.5F, 0, ink.glow(), a * 0.5F);
         if (fall == 0) for (int i = 0; i < 9; i++) { Vec3 q = c.add(round(i * 0.7 + 0.2, s * 0.8 * h(i), 0)); b.ribbon(CineFX.STREAK, q, q.add(0, -16, 0), 0.5F, 1.1F, ink.edge(), a * 0.16F, 0); }
      });
   }

   private static void spears(Vec3 at, int n, int life, int every, double wide, IchigoFX.Ink ink) {
      CineFX.add(life, (b, t) -> {
         float out = sat((life - t) / 4);
         for (int i = 0; i < n; i++) {
            float s = t - i * every;
            if (s < 0) break;
            float k = sat(s / 4);
            Vec3 lean = round(i * 2.4, 0.22, 1).normalize(), foot = at.add(round(i * 2.4, wide * Math.sqrt((i + 0.4) / n), 0)), q = foot.add(lean.scale(20 * (1 - k)));
            beamlet(b, q, q.add(lean.scale(every > 1 ? 5.2 : 3.4)), every > 1 ? 0.36F : 0.2F, ink, out);
            if (s > 4 && s < 11) b.disc(CineFX.RING, foot.add(0, 0.12, 0), UP, (s - 3) * (every > 1 ? 0.5F : 0.28F), 0, ink.glow(), 1 - (s - 4) / 7);
         }
      });
   }

   private static void split(Vec3 at, Vec3 dir, float len, int life, IchigoFX.Ink ink) {
      Vec3 d = dir.normalize();
      CineFX.add(life, (b, t) -> {
         float k = IchigoFX.ease(t / 4), a = sat((life - t) / (life * 0.6F)), w = 0.05F + len * 0.011F * a;
         for (int s = -1; s <= 1; s += 2) {
            Vec3 e = at.add(d.scale(s * len * k));
            b.ribbon(CineFX.STREAK, at, e, w * 4, 0.02F, ink.glow(), a * 0.9F, a * 0.3F);
            b.ribbon(CineFX.STREAK, at, e, w * 1.7F, 0.02F, ink.edge(), a, a);
            b.ribbon(CineFX.STREAK, at, e, w * 0.7F, 0.01F, 0xFFFFFF, a, a);
         }
      });
   }

   // ------------------------------------------------------------------ souls
   private static void konso(Cinema.Play p, float w, int life, IchigoFX.Ink ink) {
      CineFX.add(life, (b, t) -> {
         LivingEntity v = p.victim(), a = p.actor();
         if (v == null || a == null) return;
         Vec3 f = v.getPosition(b.partial).add(0, v.getBbHeight() * 0.86, 0), n = a.getPosition(b.partial).add(0, 1.6, 0).subtract(f).normalize();
         f = f.add(n.scale(0.45));
         float in = IchigoFX.ease(t / 7), o = in * sat((life - t) / 6);
         b.disc(CineFX.RING, f, n, w * in, t * 0.05F, 0xFFFFFF, o);
         b.disc(CineFX.RING, f, n, w * 0.66F * in, -t * 0.08F, ink.glow(), o);
         b.disc(CineFX.RING, f, n, w * 1.7F * in, t * 0.02F, ink.edge(), o * 0.6F);
         b.disc(CineFX.FLARE, f, n, w * 0.9F * in, t * 0.03F, ink.edge(), o);
         Vec3 x = n.cross(UP).normalize(), y = x.cross(n);
         for (int i = 0; i < 8; i++) { double an = i * Math.PI / 4 + t * 0.02; Vec3 q = x.scale(Math.cos(an)).add(y.scale(Math.sin(an))); b.ribbon(CineFX.STREAK, f.add(q.scale(w * 0.7 * in)), f.add(q.scale(w * 1.6 * in)), 0.05F, 0.01F, 0xFFFFFF, o, 0); }
      });
   }

   static void butterflies(Function<CineFX.Brush, Vec3> who, float w, int life, IchigoFX.Ink ink) {
      int n = Math.min(70, (int)(w * 12));
      CineFX.add(life, (b, t) -> {
         Vec3 c = who.apply(b);
         if (c == null) return;
         for (int i = 0; i < n; i++) {
            double an = i * 2.4 + t * (0.05 + 0.05 * h(i)), d = 0.8 + w * h(i + 20) * (0.6 + 0.4 * Math.sin(t * 0.05 + i)), y = (h(i + 60) - 0.4) * w * 1.3 + 0.3 * Math.sin(t * 0.2 + i);
            Vec3 q = c.add(round(an, d, y)), f = round(an + 1.6, 0.17, 0.05), s = round(an, 0.2, 0);
            double flap = Math.sin(t * 1.1 + i * 2) * 0.17;
            float a = Math.min(1, t / 8) * sat((life - t) / 8);
            for (int k = -1; k <= 1; k += 2) { Vec3 e = s.scale(k).add(0, Math.abs(flap) + 0.02, 0); b.solid(q.add(f.scale(0.6)), q.add(e.scale(1.1)).add(f), q.add(e).subtract(f.scale(0.7)), q.subtract(f.scale(0.6)), k > 0 ? 0x0A0810 : 0x17111F, a); }
            if (i % 3 == 0) b.board(CineFX.GLOW, q, 0.3F, 0, ink.glow(), a * 0.6F);
         }
      });
   }

   /** the light the Menos call their own down with */
   private static void negacion(Vec3 at, int life) {
      CineFX.add(life, (b, t) -> {
         float in = sat(t / 6), a = in * sat((life - t) / 6);
         double w = 1.7, top = 46, y0 = top * (1 - in);
         for (int l = 0; l < 2; l++) {
            double s = w * (l == 0 ? 1 : 0.62);
            Vec3[] c = {at.add(-s, y0, -s), at.add(s, y0, -s), at.add(s, y0, s), at.add(-s, y0, s)};
            for (int i = 0; i < 4; i++) { Vec3 p = c[i], q = c[(i + 1) % 4], u = new Vec3(0, top - y0, 0); b.solid(p, q, q.add(u), p.add(u), l == 0 ? 0xFFE27A : 0xFFF7D0, a * (l == 0 ? 0.24F : 0.2F)); b.ribbon(CineFX.STREAK, p, p.add(u), 0.12F, 0.12F, 0xFFF3B8, a, a); }
         }
         b.disc(CineFX.GLOW, at.add(0, 0.12, 0), UP, 5, 0, 0xFFD75A, a * 0.8F);
         for (int i = 0; i < 26; i++) { float k = (t * 0.012F + h(i)) % 1; b.board(CineFX.GLOW, at.add((h(i + 9) - 0.5) * 3, k * 16, (h(i + 19) - 0.5) * 3), 0.11F, 0, 0xFFFFFF, a * (1 - k)); }
      });
   }

   private static void cocoon(Cinema.Play p, float w, int life) {
      IchigoFX.Ink ink = IchigoFX.ink(45);
      CineFX.add(life, (b, t) -> {
         LivingEntity a = p.actor();
         if (a == null) return;
         Vec3 c = a.getPosition(b.partial).add(0, 1.05, 0);
         float o = Math.min(1, t / 12) * sat((life - t) / 2), k = t / life;
         for (int i = 0; i < 9; i++) for (int j = 0; j < 16; j++) {
            if (h(i * 31 + j) > 0.32F + 0.5F * Math.min(1, t / 20)) continue;
            double y0 = Math.cos(i * Math.PI / 9), y1 = Math.cos((i + 1) * Math.PI / 9), r0 = Math.sin(i * Math.PI / 9) * w, r1 = Math.sin((i + 1) * Math.PI / 9) * w, u = (j + t * 0.02) * Math.PI / 8, v = u + Math.PI / 8;
            b.solid(c.add(round(u, r0, y0 * 1.35)), c.add(round(v, r0, y0 * 1.35)), c.add(round(v, r1, y1 * 1.35)), c.add(round(u, r1, y1 * 1.35)), (i + j) % 2 == 0 ? 0xFFFFFF : 0xD9DCEC, o * 0.4F);
         }
         b.board(CineFX.GLOW, b.behind(c, 0.8), 2.2F + 2.4F * k, 0, ink.glow(), o * (0.4F + 0.5F * k));
         for (int i = 0; i < 3; i++) b.disc(CineFX.RING, c, new Vec3(Math.sin(i * 2 + t * 0.03), 1, Math.cos(i * 2 + t * 0.03)), (float)w * (1.25F + 0.2F * i), t * 0.03F, 0xFFFFFF, o * 0.6F);
         b.board(CineFX.FLARE, c.add(0, 0.25, 0), 0.5F + 1.6F * k, t * 0.04F, 0x9FD0FF, o);
      });
   }

   // ------------------------------------------------------------------ power
   static void orb(Function<CineFX.Brush, Vec3> where, float w, int life, IchigoFX.Ink ink, boolean inside) {
      CineFX.add(life, (b, t) -> {
         Vec3 c = where.apply(b);
         if (c == null) return;
         float k = t / life, s = w * (0.15F + 0.85F * k) * (1 + 0.07F * Mth.sin(t * 2.1F)), a = sat((life - t) / 2);
         b.board(CineFX.GLOW, c, s * 2.4F, 0, ink.glow(), a);
         if (!inside) ball(b, c, s * 0.5F, ink.body(), a);
         b.board(CineFX.RING, c, s * 0.8F, t * 0.2F, ink.edge(), a);
         b.board(CineFX.GLOW, c, s * 0.7F, 0, 0xFFFFFF, a * (inside ? 1 : 0.7F));
         for (int i = 0; i < 24; i++) {
            float u = (t * 0.07F + h(i)) % 1;
            Vec3 d = round(i * 2.4, 1, h(i + 30) * 2 - 1).normalize();
            double near = inside ? s * u * 2 : s * (3.6 * (1 - u) + 0.3), far = inside ? near + s * 0.9 : near + s * 0.8;
            b.ribbon(CineFX.STREAK, c.add(d.scale(near)), c.add(d.scale(far)), 0.05F * w, 0, i % 3 == 0 ? 0xFFFFFF : ink.glow(), a * (inside ? 1 - u : u), 0);
         }
      });
   }

   private static void cloud(CineFX.Brush b, Vec3 at, float w, float t, int life, IchigoFX.Ink ink) {
      float a = Math.min(1, t / 14) * sat((life - t) / 10);
      for (int i = 0; i < 34; i++) {
         Vec3 q = at.add(round(i * 2.4 + t * 0.012, w * 1.7 * Math.sqrt(i / 34.0), 15 + 2 * h(i)));
         boolean flash = h(i + (int)(t / 3) * 7) > 0.9F;
         b.board(CineFX.SMOKE, q, 4.6F + 2 * h(i + 3), i, flash ? IchigoFX.mix(ink.glow(), 0xFFFFFF, 0.5F) : 0x1A1C26, a * 0.85F, (i & 1) * 0.5F, (i >> 1 & 1) * 0.5F, (i & 1) * 0.5F + 0.5F, (i >> 1 & 1) * 0.5F + 0.5F);
         if (flash) b.board(CineFX.GLOW, q, 5, 0, ink.glow(), a * 0.7F);
      }
   }

   private static void bands(Cinema.Play p, int broken, int life) {
      CineFX.add(life, (b, t) -> {
         LivingEntity a = p.actor();
         if (a == null) return;
         Vec3 c = a.getPosition(b.partial).add(0, 0.1, 0);
         for (int i = 0; i < 6; i++) {
            // broken = first tick at which they begin to tear, one every seven ticks; 0 = they close
            float snap = broken == 0 ? -1 : t - broken - i * 7, o = broken == 0 ? IchigoFX.ease((t - i * 3) / 8) : snap > 0 ? sat(1 - snap / 12) : 1;
            if (o <= 0) continue;
            double y = 0.25 + i * 0.3, d = 0.55 + (broken == 0 ? 2 * (1 - o) : Math.max(0, snap) * 0.13);
            Vec3 l = null;
            for (int j = 0; j <= 16; j++) {
               if (snap > 0 && j > 16 - snap) break;
               Vec3 q = c.add(round(j * Math.PI / 8 + i + (snap > 0 ? snap * 0.1 : 0), d, y + 0.16 * Math.sin(j * 0.8 + i * 2)));
               if (l != null) { b.solid(l.add(0, 0.09, 0), q.add(0, 0.09, 0), q.add(0, -0.09, 0), l.add(0, -0.09, 0), j % 5 == 0 ? 0xE8E6F0 : 0x08070B, o); b.ribbon(CineFX.STREAK, l, q, 0.16F, 0.16F, 0x7A4CFF, o * 0.35F, o * 0.35F); }
               l = q;
            }
            if (snap > 0) b.disc(CineFX.RING, c.add(0, y, 0), UP, 0.6F + snap * 0.35F, 0, 0xB79CFF, o);
         }
      });
   }

   // ------------------------------------------------------------------ beasts
   static void neck(CineFX.Brush b, Vec3 a, Vec3 m, Vec3 z, float w, int light, int deep, float o) {
      Vec3 l = a;
      for (int i = 1; i <= 16; i++) {
         double k = i / 16.0;
         Vec3 q = a.scale((1 - k) * (1 - k)).add(m.scale(2 * k * (1 - k))).add(z.scale(k * k)), d = q.subtract(l), s = d.cross(q.subtract(b.eye)).normalize().scale(w * (1.15 - 0.4 * k));
         b.solid(l.add(s), q.add(s), q.subtract(s.scale(0.1)), l.subtract(s.scale(0.1)), light, o);
         b.solid(l.subtract(s.scale(0.1)), q.subtract(s.scale(0.1)), q.subtract(s), l.subtract(s), deep, o);
         l = q;
      }
   }

   static void jaw(CineFX.Brush b, Vec3 at, Vec3 look, float t, float size, IchigoFX.Ink ink, float a) {
      Matrix4f m = b.at(at).rotateY((float)Math.atan2(look.x, look.z)).rotateX((float)-Math.atan2(look.y, look.horizontalDistance()));
      NineFX.jaws(b.out.getBuffer(IchigoFX.Paint.PEN), m, ink, t, size, a);
      b.board(CineFX.GLOW, at, size * 1.3F, 0, ink.glow(), a * 0.45F);
   }

   /** six heads on long necks; whoever is nearest has the victim between its teeth */
   private static void heads(Cinema.Play p, float w, int life) {
      IchigoFX.Ink ink = IchigoFX.ink(48);
      Vec3 way = p.ground.dir(), side = new Vec3(-way.z, 0, way.x);
      CineFX.add(life, (b, t) -> {
         LivingEntity e = p.actor();
         Vec3 v = prey(p, b.partial);
         if (e == null || v == null) return;
         Vec3 root = e.getPosition(b.partial).add(0, 1.2, 0);
         float o = sat((life - t) / 5);
         for (int i = 0; i < 6; i++) {
            float in = IchigoFX.ease((t - i * 2) / 12);
            if (in <= 0) continue;
            double s = i - 2.5;
            Vec3 home = root.add(side.scale(s * 1.7)).add(way.scale(1.6 + 0.4 * Math.sin(t * 0.09 + i))).add(0, 4.4 - Math.abs(s) * 0.8 + 0.4 * Math.sin(t * 0.13 + i * 2), 0);
            double far = home.distanceTo(v), bite = Math.max(0, 1 - far / 6.5);
            Vec3 z = root.lerp(home.lerp(v, bite * 1.35 > 1 ? 1 : bite * 1.35), in);
            neck(b, root, root.add(side.scale(s * 1.3)).subtract(way.scale(1.6)).add(0, 2.4, 0), z, 0.3F * w, 0xEDE8F4, 0x5B4A78, o);
            jaw(b, z, v.subtract(z).normalize(), t * 2 + i * 5, 0.85F * w, ink, o);
         }
      });
   }

   /** one dragon out of the ground at a point, through the victim and on */
   private static void serpent(Cinema.Play p, Vec3 at, float w, int life) {
      IchigoFX.Ink ink = IchigoFX.ink(49);
      List<Vec3> past = new ArrayList<>();
      CineFX.add(life, (b, t) -> {
         Vec3 v = prey(p, b.partial);
         if (v == null) return;
         float in = IchigoFX.ease(t / 7), o = sat((life - t) / 5);
         Vec3 head = at.lerp(v, in), bend = at.lerp(v, 0.45).add(0, 3.5, 0);
         neck(b, at.add(0, -1, 0), bend, head, 0.62F * w, 0x2A1450, 0x080312, o);
         for (int i = 0; i < 3; i++) { Vec3 q = at.lerp(head, i / 3.0); b.board(CineFX.GLOW, q, 1.8F * w, 0, ink.glow(), o * 0.4F); }
         jaw(b, head, head.subtract(bend).normalize(), t * 1.6F, 1.5F * w, ink, o);
      }, () -> {
         for (int i = 0; i < CineFX.amount(3); i++) { BlockState g = CineFX.ground(at); CineFX.puff(at.add(r(), 0.3, r()), new Vec3(r() * 0.15, 0.2, r() * 0.15), 0.9F, 0.08F, 26, CineFX.dust(g, at), 0.6F); if (i == 0) CineFX.chunk(g, at, new Vec3(r() * 0.3, 0.6, r() * 0.3), 0.3F, 50); }
      });
   }
}
