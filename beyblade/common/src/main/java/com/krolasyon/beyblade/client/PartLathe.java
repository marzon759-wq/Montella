package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.compat.VClient;
import com.krolasyon.beyblade.parts.BeyPart;
import com.krolasyon.beyblade.parts.Loadout;
import com.krolasyon.beyblade.parts.PartType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class PartLathe {
   private static final int SEG = 36;
   private static final float PER_TENTH_MM = 0.0034482758F;
   /**
    * Radial scale of every profile. Like the toys, the track and the bottom are narrow, about half as wide as the
    * wheel, so the wheel overhangs them.
    */
   private static final float WIDE_PARTS = 0.9F;
   private static float WIDE = WIDE_PARTS;
   private static float alpha = 1.0F;
   /** Colour of the colour override (0 = use the part's own colours). */
   private static int tint;
   private static int tint2;

   /** The stock track and bottom of each bey in its own colours, like the clear coloured plastic of the toys. */
   public static int[] stockColors(String kind) {
      return switch (kind) {
         case "ldrago" -> new int[]{0x3C3E9E, 0x6A6FD8};
         case "lightning" -> new int[]{0x2450C8, 0x7FA0F0};
         case "pegasus" -> new int[]{0x2F78D8, 0xD3283A};
         case "leone" -> new int[]{0x2E8C46, 0xF0F0E8};
         case "eagle" -> new int[]{0x7A45B8, 0xF0E6FA};
         case "tempo" -> new int[]{0x9AA3B0, 0xF4F4F4};
         case "variares" -> new int[]{0xB53A2E, 0xEDE3D0};
         case "beffal" -> new int[]{0x8A3FB0, 0xF2D8FF};
         case "libra" -> new int[]{0x7FA83A, 0xF3EFD2};
         default -> new int[]{0x5A6170, 0xD8DCE4};
      };
   }

   private PartLathe() {
   }

   public static float tipTop(BeyPart.Tip t) {
      return switch (t) {
         case FINAL_DRIVE, FINAL_SURVIVE -> 0.42F;
         case WIDE_DEFENSE, ETERNAL_WIDE_DEFENSE, WIDE_BALL, WIDE_FLAT, WIDE_SEMI_FLAT, GRAVITY_BALL, RUBBER_DEFENSE_FLAT -> 0.38F;
         case BEARING_DRIVE -> 0.4F;
         default -> 0.36F;
      };
   }

   public static float trackHeight(BeyPart track) {
      return track == null ? 0.0F : (float)track.height() * 0.0034482758F;
   }

   public static float wheelBottom(Loadout lo) {
      BeyPart tip = lo.get(PartType.TIP);
      return (tip == null ? 0.05F : tipTop(tip.tip())) + trackHeight(lo.get(PartType.TRACK));
   }

   private static List<PartLathe.P> tipProfile(BeyPart.Tip t, float top) {
      List<PartLathe.P> p = new ArrayList<>();
      // the top of the bottom: a tri-lobed rim with a coloured ridge, where the track's foot locks in
      p.add(new PartLathe.P(0.08F, top, false));
      p.add(new PartLathe.P(0.3F, top, false, 3, 0.09F));
      p.add(new PartLathe.P(0.31F, top - 0.035F, true, 3, 0.09F));
      p.add(new PartLathe.P(0.3F, top - 0.06F, false, 3, 0.05F));
      switch (t) {
         case FINAL_DRIVE:
         case FINAL_SURVIVE:
            p.add(new PartLathe.P(0.36F, top - 0.02F, false));
            p.add(new PartLathe.P(0.38F, top - 0.12F, false));
            p.add(new PartLathe.P(0.36F, top - 0.2F, false));
            p.add(new PartLathe.P(0.22F, 0.1F, true));
            p.add(new PartLathe.P(t == BeyPart.Tip.FINAL_DRIVE ? 0.16F : 0.08F, 0.01F, true));
            break;
         case WIDE_DEFENSE:
         case ETERNAL_WIDE_DEFENSE:
            p.add(new PartLathe.P(0.42F, top - 0.08F, false));
            p.add(new PartLathe.P(t == BeyPart.Tip.ETERNAL_WIDE_DEFENSE ? 0.46F : 0.44F, top - 0.16F, false));
            p.add(new PartLathe.P(0.32F, 0.1F, true));
            p.add(new PartLathe.P(0.1F, 0.01F, true));
            break;
         case WIDE_BALL:
         case BALL:
            float w = t == BeyPart.Tip.WIDE_BALL ? 0.4F : 0.31F;
            p.add(new PartLathe.P(w, top - 0.1F, false));

            for (int i = 1; i <= 4; i++) {
               double a = (double)i / 4.0 * Math.PI / 2.0;
               float y = (float)((double)(top - 0.1F) * Math.cos(a));
               p.add(new PartLathe.P((float)((double)w * Math.cos(a * 0.85)) * 0.95F, y, i >= 2));
            }
            break;
         case FLAT:
         case METAL_FLAT:
         case EXTREME_FLAT:
            float c = t.contact;
            p.add(new PartLathe.P(0.31F, top - 0.08F, false));
            p.add(new PartLathe.P(0.31F, 0.12F, false));
            p.add(new PartLathe.P(c + 0.03F, 0.03F, true));
            p.add(new PartLathe.P(c, 0.0F, true));
            break;
         case RUBBER_FLAT:
         case RUBBER_SEMI_FLAT:
            p.add(new PartLathe.P(0.31F, top - 0.08F, false));
            p.add(new PartLathe.P(0.31F, 0.16F, false));
            p.add(new PartLathe.P(t.contact + 0.06F, 0.12F, true));
            p.add(new PartLathe.P(t.contact + 0.04F, 0.02F, true));
            p.add(new PartLathe.P(t.contact, 0.0F, true));
            break;
         case SEMI_FLAT:
            p.add(new PartLathe.P(0.3F, top - 0.08F, false));
            p.add(new PartLathe.P(0.28F, 0.14F, false));
            p.add(new PartLathe.P(0.16F, 0.03F, true));
            p.add(new PartLathe.P(t.contact, 0.0F, true));
            break;
         case SHARP:
         case ETERNAL_SHARP:
         case COAT_SHARP:
            p.add(new PartLathe.P(0.3F, top - 0.08F, false));
            p.add(new PartLathe.P(0.27F, 0.17F, false));
            p.add(new PartLathe.P(0.12F, 0.06F, true));
            p.add(new PartLathe.P(0.03F, 0.008F, true));
            break;
         case DEFENSE:
            p.add(new PartLathe.P(0.34F, top - 0.08F, false));
            p.add(new PartLathe.P(0.34F, 0.18F, false));
            p.add(new PartLathe.P(0.22F, 0.06F, true));
            p.add(new PartLathe.P(0.06F, 0.005F, true));
            break;
         case HOLE_FLAT:
            p.add(new PartLathe.P(0.31F, top - 0.08F, false));
            p.add(new PartLathe.P(0.31F, 0.12F, false));
            p.add(new PartLathe.P(0.23F, 0.03F, true));
            p.add(new PartLathe.P(0.2F, 0.0F, true));
            p.add(new PartLathe.P(0.1F, 0.0F, true));
            p.add(new PartLathe.P(0.08F, 0.05F, false));
            p.add(new PartLathe.P(0.0F, 0.05F, false));
            break;
         case WIDE_FLAT:
            p.add(new PartLathe.P(0.42F, top - 0.08F, false));
            p.add(new PartLathe.P(0.42F, 0.12F, false));
            p.add(new PartLathe.P(0.33F, 0.03F, true));
            p.add(new PartLathe.P(0.3F, 0.0F, true));
            break;
         case WIDE_SEMI_FLAT:
            p.add(new PartLathe.P(0.42F, top - 0.08F, false));
            p.add(new PartLathe.P(0.38F, 0.14F, false));
            p.add(new PartLathe.P(0.22F, 0.03F, true));
            p.add(new PartLathe.P(0.16F, 0.0F, true));
            break;
         case RUBBER_SHARP:
         case METAL_SHARP:
            p.add(new PartLathe.P(0.3F, top - 0.08F, false));
            p.add(new PartLathe.P(0.27F, 0.19F, t == BeyPart.Tip.METAL_SHARP));
            p.add(new PartLathe.P(0.14F, 0.07F, true));
            p.add(new PartLathe.P(0.04F, 0.01F, true));
            break;
         case RUBBER_BALL:
         case METAL_BALL:
         case GRAVITY_BALL:
            float bw = t == BeyPart.Tip.GRAVITY_BALL ? 0.36F : 0.31F;
            p.add(new PartLathe.P(bw, top - 0.1F, t == BeyPart.Tip.METAL_BALL));
            for (int i = 1; i <= 5; i++) {
               double a = (double)i / 5.0 * Math.PI / 2.0;
               float y = (float)((double)(top - 0.1F) * Math.cos(a));
               p.add(new PartLathe.P((float)((double)bw * Math.cos(a * 0.85)) * 0.95F, y, i >= 2 || t == BeyPart.Tip.METAL_BALL));
            }
            break;
         case RUBBER_DEFENSE_FLAT:
            p.add(new PartLathe.P(0.34F, top - 0.08F, false));
            p.add(new PartLathe.P(0.34F, 0.18F, false));
            p.add(new PartLathe.P(0.26F, 0.06F, true));
            p.add(new PartLathe.P(0.22F, 0.0F, true));
            break;
         case LEFT_RUBBER_FLAT:
            p.add(new PartLathe.P(0.31F, top - 0.08F, false));
            p.add(new PartLathe.P(0.31F, 0.16F, false));
            p.add(new PartLathe.P(t.contact + 0.06F, 0.12F, true));
            p.add(new PartLathe.P(t.contact + 0.04F, 0.02F, true));
            p.add(new PartLathe.P(t.contact, 0.0F, true));
            break;
         case SEMI_DEFENSE:
            p.add(new PartLathe.P(0.34F, top - 0.08F, false));
            p.add(new PartLathe.P(0.32F, 0.16F, false));
            p.add(new PartLathe.P(0.2F, 0.05F, true));
            p.add(new PartLathe.P(0.1F, 0.0F, true));
            break;
         case DEFENSE_SHARP:
            p.add(new PartLathe.P(0.34F, top - 0.08F, false));
            p.add(new PartLathe.P(0.34F, 0.18F, false));
            p.add(new PartLathe.P(0.14F, 0.07F, true));
            p.add(new PartLathe.P(0.04F, 0.008F, true));
            break;
         case QUAKE:
            p.add(new PartLathe.P(0.31F, top - 0.08F, false));
            p.add(new PartLathe.P(0.31F, 0.14F, false));
            p.add(new PartLathe.P(0.24F, 0.05F, true));
            p.add(new PartLathe.P(0.2F, 0.0F, true));
            p.add(new PartLathe.P(0.14F, 0.035F, true));
            p.add(new PartLathe.P(0.08F, 0.0F, true));
            break;
         case BEARING_DRIVE:
            p.add(new PartLathe.P(0.3F, top - 0.08F, false));
            p.add(new PartLathe.P(0.3F, 0.2F, false));
            p.add(new PartLathe.P(0.22F, 0.17F, true));
            p.add(new PartLathe.P(0.2F, 0.13F, true));
            p.add(new PartLathe.P(0.12F, 0.06F, false));
            p.add(new PartLathe.P(0.03F, 0.008F, true));
            break;
         default:
            p.add(new PartLathe.P(0.3F, top - 0.08F, false));
            p.add(new PartLathe.P(0.1F, 0.02F, true));
      }

      p.add(new PartLathe.P(0.0F, 0.0F, true));
      return p;
   }

   private static List<PartLathe.P> trackProfile(BeyPart track, float bottom, float top) {
      List<PartLathe.P> p = new ArrayList<>();
      // the wheel seat: a tri-lobed plate with the hole for the face bolt's shaft, then the flange under the wheel
      p.add(new PartLathe.P(0.1F, top, true));
      p.add(new PartLathe.P(0.4F, top, false, 3, 0.1F));
      p.add(new PartLathe.P(0.4F, top - 0.045F, false, 3, 0.1F));
      p.add(new PartLathe.P(0.44F, top - 0.055F, true));
      p.add(new PartLathe.P(0.44F, top - 0.085F, true));
      // the ribbed body
      p.add(new PartLathe.P(0.29F, top - 0.095F, false, 12, 0.045F));
      float h = top - bottom;
      float fr = 0.0F;
      float fy = 0.0F;
      float ft = 0.04F;
      switch (track.trait()) {
         case BOOST_DISK:
            fr = 0.52F;
            fy = 0.35F;
            ft = 0.06F;
            break;
         case CLAW:
            fr = 0.42F;
            fy = 0.6F;
            break;
         case WING:
            fr = 0.46F;
            fy = 0.45F;
            ft = 0.025F;
            break;
         case UPPER_WING:
            fr = 0.46F;
            fy = 0.75F;
            ft = 0.03F;
            break;
         case TORNADO:
            fr = 0.36F;
            fy = 0.5F;
            ft = 0.06F;
            break;
         case DEFENSE_RING:
            fr = 0.44F;
            fy = 0.22F;
            ft = 0.05F;
            break;
         case RUBBER_RING:
            fr = 0.34F;
            fy = 0.5F;
            ft = 0.08F;
            break;
         case TWIN_HEIGHT:
            fr = 0.36F;
            fy = 0.65F;
            ft = 0.04F;
            break;
         case GRAVITY:
            fr = 0.3F;
            fy = 0.5F;
            ft = 0.2F;
      }

      if (fr > 0.0F && h > 0.2F) {
         float yc = bottom + h * fy;
         p.add(new PartLathe.P(0.29F, yc + ft / 2.0F + 0.03F, false, 12, 0.045F));
         p.add(new PartLathe.P(fr, yc + ft / 2.0F, true));
         p.add(new PartLathe.P(fr, yc - ft / 2.0F, true));
         p.add(new PartLathe.P(0.29F, yc - ft / 2.0F - 0.03F, false, 12, 0.045F));
      }

      p.add(new PartLathe.P(0.29F, bottom + 0.07F, false, 12, 0.045F));
      // the tri-lobed foot that locks into the bottom
      p.add(new PartLathe.P(0.33F, bottom + 0.05F, false, 3, 0.07F));
      p.add(new PartLathe.P(0.33F, bottom, false, 3, 0.07F));
      p.add(new PartLathe.P(0.1F, bottom, false));
      return p;
   }

   /** Circumradius of the stock hexagonal block (before WIDE). */
   private static final float HEX = 0.44F;

   /**
    * The stock track, like the toys in the box photos: one solid hexagonal block straight under the wheel, a thin
    * hexagonal seat plate on top and a groove round its middle; no flange sticking out.
    */
   private static List<PartLathe.P> stockTrackProfile(float bottom, float top) {
      List<PartLathe.P> p = new ArrayList<>();
      float h = top - bottom;
      p.add(new PartLathe.P(0.1F, top, true));
      p.add(new PartLathe.P(HEX * 0.92F, top, true, -6, 0.0F));
      p.add(new PartLathe.P(HEX, top - 0.02F, false, -6, 0.0F));
      p.add(new PartLathe.P(HEX, top - 0.05F, false, -6, 0.0F));
      p.add(new PartLathe.P(HEX * 0.94F, top - 0.055F, false, -6, 0.0F));
      float g = bottom + h * 0.45F;
      p.add(new PartLathe.P(HEX * 0.94F, g + 0.025F, false, -6, 0.0F));
      p.add(new PartLathe.P(HEX * 0.86F, g + 0.012F, true, -6, 0.0F));
      p.add(new PartLathe.P(HEX * 0.86F, g - 0.012F, true, -6, 0.0F));
      p.add(new PartLathe.P(HEX * 0.94F, g - 0.025F, false, -6, 0.0F));
      p.add(new PartLathe.P(HEX * 0.94F, bottom + 0.02F, false, -6, 0.0F));
      p.add(new PartLathe.P(HEX * 0.88F, bottom, false, -6, 0.0F));
      p.add(new PartLathe.P(0.1F, bottom, false));
      return p;
   }

   /**
    * The stock bottom: the foot of the hexagonal block, then the bey's own tip under it in the accent colour (the red
    * rubber flat of Pegasus, the sharp of the others...).
    */
   private static List<PartLathe.P> stockTipProfile(BeyPart.Tip t, float top) {
      List<PartLathe.P> lower = tipProfile(t, top);
      List<PartLathe.P> p = new ArrayList<>();
      p.add(new PartLathe.P(0.08F, top, false));
      p.add(new PartLathe.P(HEX * 0.88F, top, false, -6, 0.0F));
      p.add(new PartLathe.P(HEX * 0.94F, top - 0.015F, false, -6, 0.0F));
      p.add(new PartLathe.P(HEX * 0.94F, top - 0.06F, false, -6, 0.0F));
      p.add(new PartLathe.P(HEX * 0.8F, top - 0.08F, false, -6, 0.0F));
      // skip the custom bottom's tri-lobed rim (its first four points), keep its own shape below
      for (int i = 4; i < lower.size(); i++) {
         PartLathe.P q = lower.get(i);
         if (q.y() >= top - 0.08F) {
            continue;
         }
         p.add(new PartLathe.P(Math.min(q.r(), HEX * 0.8F), q.y(), q.accent(), q.lobes(), q.amp()));
      }
      return p;
   }

   // ---------------------------------------------------------------- the toys' own stock parts, after the box photos
   /** One profile point in model pixels: radius (16 px = the wheel's radius) and height (track 8 px, bottom 6 px). */
   private static final class Pt {
      final float r;
      final float y;
      final boolean acc;
      final int lobes;
      final float amp;

      Pt(float r, float y, boolean acc, int lobes, float amp) {
         this.r = r;
         this.y = y;
         this.acc = acc;
         this.lobes = lobes;
         this.amp = amp;
      }
   }

   private static Pt c(float r, float y) {
      return new Pt(r, y, false, 0, 0.0F);
   }

   private static Pt a(float r, float y) {
      return new Pt(r, y, true, 0, 0.0F);
   }

   /** Hexagon corner radius r. */
   private static Pt h(float r, float y, boolean acc) {
      return new Pt(r, y, acc, -6, 0.0F);
   }

   private static Pt n(float r, float y, boolean acc, int lobes, float amp) {
      return new Pt(r, y, acc, lobes, amp);
   }

   /** The stock track of a bey (null: the plain hexagonal block). */
   private static Pt[] kindTrack(String kind) {
      return switch (kind) {
         // 105 inside a light blue hexagonal block, a groove round it and the nut on top
         case "pegasus" -> new Pt[]{a(0, 8), h(4.6F, 8, true), h(4.6F, 7.2F, true), h(7.2F, 7.2F, false), h(7.2F, 4.1F, false), h(6.8F, 4.0F, true),
            h(6.8F, 3.5F, true), h(7.2F, 3.4F, false), h(7.2F, 0.2F, false), h(6.8F, 0, false), c(0, 0)};
         // like Libra's tornado track, but the room between the wheel and the ring filled: one smooth solid as wide as
         // the ring, from inside the wheel (no seam left under it) down to the ring
         case "ldrago" -> new Pt[]{c(0, 11), c(8.6F, 11), c(8.6F, 4.8F), n(8.6F, 4.8F, false, 8, 0.07F), n(8.6F, 3.6F, true, 8, 0.07F), c(6.0F, 1.2F),
            c(5.4F, 0), c(0, 0)};
         // 100: a short clear blue post under the wheel, a thin flange at its foot
         case "lightning" -> new Pt[]{a(0, 8), h(4.8F, 8, true), h(4.8F, 7.2F, true), c(4.4F, 7.0F), c(4.4F, 1.6F), a(5.6F, 1.4F), a(5.6F, 0.4F),
            c(4.6F, 0), c(0, 0)};
         // 145: a tall post with a ring flange
         case "leone", "variares" -> new Pt[]{a(0, 8), h(5.4F, 8, true), h(5.4F, 7.2F, true), c(4.2F, 7.2F), c(4.2F, 5.2F), a(6.2F, 5.2F), a(6.4F, 4.7F),
            a(6.2F, 4.2F), c(4.2F, 4.2F), c(4.2F, 0), c(0, 0)};
         case "eagle", "tempo" -> new Pt[]{a(0, 8), h(5.4F, 8, true), h(5.4F, 7.2F, true), c(4.2F, 7.2F), c(4.2F, 5.0F), a(6.4F, 5.0F), a(6.4F, 4.0F),
            c(4.2F, 4.0F), c(4.2F, 0), c(0, 0)};
         case "beffal" -> new Pt[]{a(0, 8), h(5.4F, 8, true), h(5.4F, 7.2F, true), c(4.2F, 7.2F), c(4.2F, 0), c(0, 0)};
         // T125: smoke hub, the wide tornado ring with its swirl
         case "libra" -> new Pt[]{a(0, 8), h(5.2F, 8, true), h(5.2F, 7.0F, true), c(4.4F, 7.0F), c(4.4F, 4.9F), n(8.6F, 4.6F, false, 8, 0.07F),
            n(8.6F, 3.6F, true, 8, 0.07F), c(5.6F, 1.0F), c(4.4F, 1.0F), c(4.4F, 0), c(0, 0)};
         default -> null;
      };
   }

   /** The stock bottom of a bey (null: the plain hexagonal foot and the tip's own shape). */
   private static Pt[] kindTip(String kind) {
      return switch (kind) {
         // RF: the hexagon closing onto a short neck and a wide red rubber flat
         case "pegasus" -> new Pt[]{c(0, 6), h(7.2F, 6, false), h(7.2F, 4.6F, false), c(5.4F, 4.4F), c(5.4F, 2.6F), a(4.8F, 2.6F), a(4.8F, 0.7F),
            a(3.9F, 0.1F), a(0, 0)};
         // a body closing onto the track's foot, then a red sharp (like Libra's ES)
         case "ldrago" -> new Pt[]{c(0, 6), c(5.4F, 6), c(5.2F, 3.4F), c(4.4F, 3.3F), c(4.4F, 2.2F), a(3.0F, 2.2F), a(1.5F, 1.0F), a(0.5F, 0.2F),
            a(0, 0)};
         // HF: navy body, a wide flat foot with the hole in its middle
         case "lightning" -> new Pt[]{c(0, 6), c(5.4F, 6), c(5.2F, 3.6F), c(4.6F, 3.4F), c(4.4F, 1.8F), a(4.6F, 1.6F), a(4.6F, 0.3F), a(4.2F, 0),
            a(1.8F, 0), a(1.6F, 0.9F), a(0, 0.9F)};
         // WB: wide ball
         case "leone", "variares" -> new Pt[]{c(0, 6), c(6.0F, 6), c(6.0F, 4.9F), c(7.2F, 4.6F), c(7.0F, 3.4F), c(6.3F, 2.3F), c(5.0F, 1.2F),
            a(3.2F, 0.4F), a(1.6F, 0.05F), a(0, 0)};
         // WD / EWD: wide flat disc with a sharp centre
         case "eagle", "tempo" -> new Pt[]{c(0, 6), c(5.2F, 6), c(5.2F, 4.4F), a(7.6F, 4.4F), a(7.6F, 3.0F), c(6.0F, 3.0F), c(3.0F, 0.8F),
            a(1.0F, 0.6F), a(0.3F, 0), a(0, 0)};
         case "beffal" -> new Pt[]{c(0, 6), c(5.2F, 6), c(5.2F, 4.4F), a(8.2F, 4.4F), a(8.2F, 3.0F), c(6.4F, 3.0F), c(3.0F, 0.8F),
            a(1.0F, 0.6F), a(0.3F, 0), a(0, 0)};
         // ES: small silver body, pink sharp
         case "libra" -> new Pt[]{c(0, 6), c(4.6F, 6), c(4.6F, 3.4F), c(3.8F, 3.3F), c(3.8F, 2.2F), a(2.8F, 2.2F), a(1.4F, 1.0F), a(0.5F, 0.2F),
            a(0, 0)};
         default -> null;
      };
   }

   /** Main and accent colours of a bey's stock track and bottom: {track, track accent, bottom, bottom accent}. */
   private static int[] kindColors(String kind) {
      return switch (kind) {
         case "pegasus" -> new int[]{0x3C9BE6, 0x2A6DB0, 0x3C9BE6, 0xD32A3A};
         case "ldrago" -> new int[]{0x3C3E9E, 0xB8262E, 0x2E3080, 0xC8303A};
         case "lightning" -> new int[]{0x2450C8, 0x86A8F4, 0x1E3A8A, 0x3558C8};
         case "leone" -> new int[]{0xC9D6D6, 0xF0F2F2, 0x3FAE55, 0x2C7E3D};
         case "variares" -> new int[]{0xB53A2E, 0xEDE3D0, 0xEDE3D0, 0xC9B898};
         case "eagle" -> new int[]{0x7A45B8, 0xD9C8F0, 0x7A45B8, 0xD9C8F0};
         case "tempo" -> new int[]{0x9AA3B0, 0xF0F2F5, 0x9AA3B0, 0xF0F2F5};
         case "beffal" -> new int[]{0x8A3FB0, 0xF2D8FF, 0x8A3FB0, 0xF2D8FF};
         case "libra" -> new int[]{0x4E535C, 0x30343A, 0xB9BFC9, 0xE0408C};
         default -> null;
      };
   }

   /**
    * A bey's own stock track (y0..y1, under the wheel) or bottom (0..y1), smooth on the lathe; false when the bey
    * has no shape of its own here.
    */
   public static boolean renderKind(PoseStack pose, VertexConsumer vc, int light, int overlay, String kind, boolean track, float y0, float y1) {
      Pt[] pts = track ? kindTrack(kind) : kindTip(kind);
      int[] cl = kindColors(kind);
      if (pts == null || cl == null) {
         return false;
      }
      float ph = track ? 8.0F : 6.0F;
      List<PartLathe.P> p = new ArrayList<>();
      for (Pt q : pts) {
         p.add(new PartLathe.P(q.r / 16.0F, y0 + (y1 - y0) * q.y / ph, q.acc, q.lobes, q.amp));
      }
      int col = track ? cl[0] : cl[2];
      int acc = track ? cl[1] : cl[3];
      WIDE = 1.0F;
      lathe(pose, vc, light, overlay, p, col, acc);
      float k = (y1 - y0) / ph;
      if (track && kind.equals("pegasus")) {
         // the square lugs on three faces of the block
         for (int i = 0; i < 3; i++) {
            box(pose, vc, light, overlay, Math.PI / 6.0 + i * Math.PI * 2.0 / 3.0, 5.6F / 16.0F, 7.7F / 16.0F, y0 + 0.6F * k, y0 + 3.0F * k, 1.6F / 16.0F, col);
         }
      } else if (track && kind.equals("beffal")) {
         // the three upswept wings
         for (int i = 0; i < 3; i++) {
            box(pose, vc, light, overlay, i * Math.PI * 2.0 / 3.0, 4.0F / 16.0F, 8.6F / 16.0F, y0 + 5.0F * k, y0 + 6.2F * k, 1.5F / 16.0F, acc);
         }
      }
      WIDE = WIDE_PARTS;
      return true;
   }

   /** Track and bottom in the given colours (the stock parts of a bey). */
   public static void renderStock(PoseStack pose, VertexConsumer vc, int light, int overlay, Loadout lo, boolean track, int[] col) {
      // the block in the bey's colour, the tip and the seat in the accent
      tint = col[0];
      tint2 = col[1];
      BeyPart tip = lo.get(PartType.TIP);
      float bottom = tip == null ? 0.05F : tipTop(tip.tip());
      if (track) {
         BeyPart tr = lo.get(PartType.TRACK);
         if (tr != null) {
            // one block of one plastic: the seat and the groove only a darker shade of it
            int dark = (col[0] >> 16 & 0xFF) * 3 / 5 << 16 | (col[0] >> 8 & 0xFF) * 3 / 5 << 8 | (col[0] & 0xFF) * 3 / 5;
            tint2 = dark;
            lathe(pose, vc, light, overlay, stockTrackProfile(bottom, bottom + trackHeight(tr)), col[0], dark);
         }
      } else if (tip != null) {
         lathe(pose, vc, light, overlay, stockTipProfile(tip.tip(), bottom), col[0], col[1], tip.tip().rubber());
      }
      tint = 0;
      tint2 = 0;
   }

   public static void renderTrack(PoseStack pose, VertexConsumer vc, int light, int overlay, Loadout lo) {
      BeyPart tip = lo.get(PartType.TIP);
      BeyPart track = lo.get(PartType.TRACK);
      float bottom = tip == null ? 0.05F : tipTop(tip.tip());
      if (track != null) {
         float top = bottom + trackHeight(track);
         lathe(pose, vc, light, overlay, trackProfile(track, bottom, top), track.color(), track.color2());
         // the three raised guides down the track's side and the prongs that hold the wheel
         for (int k = 0; k < 3; k++) {
            double th = Math.PI / 3.0 + k * Math.PI * 2.0 / 3.0;
            box(pose, vc, light, overlay, th, 0.27F, 0.335F, bottom + 0.08F, top - 0.1F, 0.035F, pick(true, track.color(), track.color2()));
            box(pose, vc, light, overlay, th - Math.PI / 3.0, 0.24F, 0.34F, top - 0.005F, top + 0.045F, 0.05F, pick(false, track.color(), track.color2()));
         }
      }
   }

   private static int pick(boolean accent, int col, int acc) {
      return tint != 0 ? (accent ? tint2 : tint) : (accent ? acc : col);
   }

   /** A block standing out from the axis at angle th: from radius r0 to r1, height y0..y1, half width w. */
   private static void box(PoseStack pose, VertexConsumer vc, int light, int overlay, double th, float r0, float r1, float y0, float y1, float w, int c) {
      if (y1 <= y0) {
         return;
      }
      Matrix4f m = pose.last().pose();
      Matrix3f n = pose.last().normal();
      float cr = (float)(c >> 16 & 0xFF) / 255.0F;
      float cg = (float)(c >> 8 & 0xFF) / 255.0F;
      float cb = (float)(c & 0xFF) / 255.0F;
      float ox = (float)Math.cos(th);
      float oz = (float)Math.sin(th);
      float sx = -oz;
      float sz = ox;
      r0 *= WIDE;
      r1 *= WIDE;
      w *= WIDE;
      // corners: radial a/b, side -/+, y lo/hi
      float[][][] faces = {
         {{r1, -w, y0}, {r1, -w, y1}, {r1, w, y1}, {r1, w, y0}},
         {{r0, w, y0}, {r0, w, y1}, {r0, -w, y1}, {r0, -w, y0}},
         {{r0, -w, y0}, {r0, -w, y1}, {r1, -w, y1}, {r1, -w, y0}},
         {{r1, w, y0}, {r1, w, y1}, {r0, w, y1}, {r0, w, y0}},
         {{r0, -w, y1}, {r0, w, y1}, {r1, w, y1}, {r1, -w, y1}},
         {{r0, w, y0}, {r0, -w, y0}, {r1, -w, y0}, {r1, w, y0}}
      };
      float[][] nrm = {{ox, 0, oz}, {-ox, 0, -oz}, {-sx, 0, -sz}, {sx, 0, sz}, {0, 1, 0}, {0, -1, 0}};
      float[] shade = {0.95F, 0.6F, 0.8F, 0.8F, 1.0F, 0.55F};
      for (int i = 0; i < 6; i++) {
         for (float[] v : faces[i]) {
            float x = ox * v[0] + sx * v[1];
            float z = oz * v[0] + sz * v[1];
            VClient.vertex(vc, m, n, x, v[2], z, cr * shade[i], cg * shade[i], cb * shade[i], 1.0F, 0.5F, 0.5F, overlay, light, nrm[i][0], nrm[i][1], nrm[i][2]);
         }
      }
   }

   public static void renderTip(PoseStack pose, VertexConsumer vc, int light, int overlay, Loadout lo) {
      BeyPart tip = lo.get(PartType.TIP);
      if (tip != null) {
         float top = tipTop(tip.tip());
         lathe(pose, vc, light, overlay, tipProfile(tip.tip(), top), tip.color(), tip.color2(), tip.tip().rubber());
         // the locking tabs on the rim
         for (int k = 0; k < 3; k++) {
            box(pose, vc, light, overlay, k * Math.PI * 2.0 / 3.0, 0.28F, 0.36F, top - 0.05F, top - 0.012F, 0.045F, pick(true, tip.color(), tip.color2()));
         }
      }
   }

   /**
    * A solid disc or ring body under a part's top skin (face bolt cap, clear wheel), radii in mesh units, so the
    * part has thickness when the bey comes apart. {@code a} &lt; 1 for see-through plastic.
    */
   public static void body(PoseStack pose, VertexConsumer vc, int light, int overlay, float r0, float r1, float y0, float y1, int col, int acc, float a, int lobes) {
      WIDE = 1.0F;
      alpha = a;
      List<PartLathe.P> p = new ArrayList<>();
      float amp = lobes == 0 ? 0.0F : 0.06F;
      p.add(new PartLathe.P(r0, y1, false));
      p.add(new PartLathe.P(r1, y1, false, lobes, amp));
      p.add(new PartLathe.P(r1, y0 + (y1 - y0) * 0.3F, true, lobes, amp));
      p.add(new PartLathe.P(r1 * 0.96F, y0, true, lobes, amp));
      p.add(new PartLathe.P(r0, y0, false));
      if (r0 > 0.0F) {
         p.add(new PartLathe.P(r0, y1, false));
      }
      lathe(pose, vc, light, overlay, p, col, acc);
      WIDE = WIDE_PARTS;
      alpha = 1.0F;
   }

   /** The face bolt's threaded shaft, down through the wheel into the track (seen when the bey comes apart). */
   public static void shaft(PoseStack pose, VertexConsumer vc, int light, int overlay, float y0, float y1) {
      List<PartLathe.P> p = new ArrayList<>();
      p.add(new PartLathe.P(0.0F, y1, false));
      p.add(new PartLathe.P(0.075F, y1, false));
      for (float y = y1 - 0.02F; y > y0 + 0.02F; y -= 0.04F) {
         // the thread
         p.add(new PartLathe.P(0.06F, y, false));
         p.add(new PartLathe.P(0.075F, y - 0.02F, true));
      }
      p.add(new PartLathe.P(0.05F, y0, false));
      p.add(new PartLathe.P(0.0F, y0, false));
      lathe(pose, vc, light, overlay, p, 0xB9BFC9, 0x8C929C);
   }

   public static void render(PoseStack pose, VertexConsumer vc, int light, int overlay, Loadout lo) {
      BeyPart tip = lo.get(PartType.TIP);
      BeyPart track = lo.get(PartType.TRACK);
      float bottom = tip == null ? 0.05F : tipTop(tip.tip());
      if (track != null) {
         lathe(pose, vc, light, overlay, trackProfile(track, bottom, bottom + trackHeight(track)), track.color(), track.color2());
      }

      if (tip != null) {
         lathe(pose, vc, light, overlay, tipProfile(tip.tip(), bottom), tip.color(), tip.color2());
      }
   }

   private static void lathe(PoseStack pose, VertexConsumer vc, int light, int overlay, List<PartLathe.P> prof, int col, int accent) {
      lathe(pose, vc, light, overlay, prof, col, accent, false);
   }

   /** Turns a profile around the Y axis. Rubber contact rings are drawn matte with tread grooves. */
   private static void lathe(PoseStack pose, VertexConsumer vc, int light, int overlay, List<PartLathe.P> prof, int col, int accent, boolean rubber) {
      Matrix4f m = pose.last().pose();
      Matrix3f n = pose.last().normal();

      for (int k = 0; k < prof.size() - 1; k++) {
         PartLathe.P a = prof.get(k);
         PartLathe.P b = prof.get(k + 1);
         int c = tint != 0 ? (b.accent ? tint2 : tint) : (b.accent ? accent : col);
         float cr = (float)(c >> 16 & 0xFF) / 255.0F;
         float cg = (float)(c >> 8 & 0xFF) / 255.0F;
         float cb = (float)(c & 0xFF) / 255.0F;
         float dr = (b.r - a.r) * WIDE;
         boolean lobed = a.lobes != 0 || b.lobes != 0;
         boolean flat = a.lobes < 0 || b.lobes < 0;
         float dy = b.y - a.y;

         int segs = flat ? 48 : lobed ? 96 : 48;
         float fx = 0.0F;
         float fz = 0.0F;
         for (int i = 0; i < segs; i++) {
            double t0 = (Math.PI * 2) * (double)i / segs;
            double t1 = (Math.PI * 2) * (double)(i + 1) / segs;
            float[][] q = new float[][]{{a.at(t0), a.y, (float)t0, 0.0F}, {b.at(t0), b.y, (float)t0, 1.0F}, {b.at(t1), b.y, (float)t1, 1.0F}, {a.at(t1), a.y, (float)t1, 0.0F}};

            if (flat) {
               // the faces of a polygon are lit flat: one normal, pointing out of the face's middle
               double tm = (t0 + t1) * 0.5;
               double seg = Math.PI * 2.0 / 6.0;
               tm = Math.floor(tm / seg) * seg + seg / 2.0;
               fx = (float)Math.cos(tm);
               fz = (float)Math.sin(tm);
            }
            for (float[] v : q) {
               float cos = flat ? fx : (float)Math.cos((double)v[2]);
               float sin = flat ? fz : (float)Math.sin((double)v[2]);
               float nx = -dy * cos;
               float ny = dr;
               float nz = -dy * sin;
               float len = (float)Math.sqrt((double)(nx * nx + dr * dr + nz * nz));
               if (len < 1.0E-5F) {
                  nx = 0.0F;
                  ny = -1.0F;
                  nz = 0.0F;
                  len = 1.0F;
               }

               float shade = rubber && b.accent
                  ? 0.62F + 0.1F * (float)Math.sin((double)(v[2] * 18.0F))
                  : flat ? 0.8F + 0.2F * (float)Math.sin(Math.atan2(sin, cos) * 2.0 + 0.6) : 0.85F + 0.15F * (float)Math.sin((double)(v[2] * 4.0F));
               VClient.vertex(
                  vc,
                  m,
                  n,
                  v[0] * WIDE * (float)Math.cos((double)v[2]),
                  v[1],
                  v[0] * WIDE * (float)Math.sin((double)v[2]),
                  cr * shade,
                  cg * shade,
                  cb * shade,
                  alpha,
                  v[2] / (float) (Math.PI * 2),
                  v[3],
                  overlay,
                  light,
                  nx / len,
                  ny / len,
                  nz / len
               );
            }
         }
      }
   }

   /** A profile point; {@code lobes}/{@code amp} make the outline lobed (3: the tri-lobe locks, 12: ribs). */
   private static record P(float r, float y, boolean accent, int lobes, float amp) {
      P(float r, float y, boolean accent) {
         this(r, y, accent, 0, 0.0F);
      }

      float at(double th) {
         if (this.lobes < 0) {
            // a flat sided polygon (-6: the hexagonal block of the stock bottoms)
            double seg = Math.PI * 2.0 / -this.lobes;
            double f = th - Math.floor(th / seg) * seg - seg / 2.0;
            return this.r * (float)(Math.cos(seg / 2.0) / Math.cos(f));
         }
         return this.lobes == 0 ? this.r : this.r * (1.0F + this.amp * (float)Math.cos(this.lobes * th));
      }
   }
}
