package dev.rev.denji;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;

final class SungView {
   static void register(RegisterRenderers var0) {
      var0.registerEntityRenderer((EntityType)Shade.TYPE.get(), SungView.Renderer::new);
   }

   static ResourceLocation resource(int var0, String var1) {
      if (Garou.is(var0)) return GarouView.resource(var0, var1);
      if (Wang.is(var0)) return WangView.resource(var0, var1);
      if (!Sung.rig(var0)) {
         return JinView.resource(var0, var1);
      } else {
         return Denji.id(switch (var1) {
            case "mesh" -> "geo/sung" + var0 + ".geo.json";
            case "animations" -> "animations/sung" + var0 + ".animation.json";
            default -> "textures/entity/sung" + var0 + ".png";
         });
      }
   }

   static void draw(LivingEntity var0, int var1, String var2, float var3, float var4, PoseStack var5, MultiBufferSource var6, int var7) {
      if (Garou.is(var1)) { GarouView.draw(var0, var1, var2, var3, var4, var5, var6, var7); return; }
      var5.pushPose();
      if (var1 == 81) {
         float var8 = 1.32F + (var2.equals("ultimate") ? 0.8F * (float)Math.sin(Math.PI * (double)Math.min(1.0F, var3 / 40.0F)) : 0.0F);
         var5.scale(var8, var8, var8);
      }

      Client.rig(var0, var1).render(var0, var1, var2, var3, var4, var5, var6, var7);
      var5.popPose();
   }

   static void hands(Rig var0, PoseStack var1, MultiBufferSource var2, int var3, float var4, String var5, float var6, float var7) {
      if (Garou.is(var0.style)) { Hands.hands(var0, var1, var2, var3, var4, var5, var6, var7); return; }
      if (Wang.is(var0.style)) { Hands.hands(var0, var1, var2, var3, var4, var5, var6, var7); return; }
      var0.time = var7;
      IchigoHands.hands(
         var0,
         var0.renderer,
         var0.mesh,
         var0.weaponSkin,
         var1,
         var2,
         var3,
         var4,
         var5.equals("shift") ? "shift_12" : (var5.equals("grip") ? "lunge" : var5),
         var6,
         var7,
         Sung.dual(var0.style) ? 21 : 14
      );
   }

   static IchigoFX.Ink ink(int var0) {
      return new IchigoFX.Ink(394775, 2367556, Sung.color(var0), 15794175, Sung.color(var0));
   }

   static int hit(FormScreen var0, double var1, double var3) {
      if (Garou.is(var0.selected)) return GarouView.hit(var0, var1, var3);
      if (Wang.is(var0.selected)) return WangView.hit(var0, var1, var3);
      double var5 = (var1 - (double)var0.left) / (double)var0.scale;
      double var7 = (var3 - (double)var0.top) / (double)var0.scale - 35.0;
      return var5 >= 10.0 && var5 < 160.0 && var7 >= 0.0 && var7 < 180.0 ? Sung.FORMS[(int)(var7 / 15.0)] : -1;
   }

   static void select(FormScreen var0, int var1) {
      if (Garou.is(var0.selected)) { GarouView.select(var0, var1); return; }
      if (Wang.is(var1)) { WangView.select(var0, var1); return; }
      if (Sung.is(var1)) {
         if (var0.initial.form() != var1) {
            Denji.NET.sendToServer(new Denji.Input(Denji.Key.values()[Denji.Key.FORM_11.ordinal() + Sung.idx(var1)]));
         }

         var0.onClose();
      }
   }

   static boolean arrow(FormScreen var0, int var1) {
      if (Garou.is(var0.selected)) return GarouView.arrow(var0, var1);
      if (Wang.is(var0.selected)) return WangView.arrow(var0, var1);
      if (Sung.is(var0.selected) && var1 >= 262 && var1 <= 265) {
         var0.selected = Sung.FORMS[Math.floorMod(Sung.idx(var0.selected) + (var1 != 263 && var1 != 265 ? 1 : -1), 12)];
         return true;
      } else {
         return false;
      }
   }

   static void menu(FormScreen var0, GuiGraphics var1, float var2) {
      if (Garou.is(var0.selected)) { GarouView.menu(var0, var1, var2); return; }
      if (Wang.is(var0.selected)) { WangView.menu(var0, var1, var2); return; }
      int var5 = var0.selected;
      int var6 = 0xFF000000 | Sung.color(var5);
      int var7 = -593921;
      int var8 = -4674613;
      Minecraft var9 = Minecraft.getInstance();
      Font var10 = var9.font;
      PoseStack var11 = var1.pose();
      var1.fill(0, 0, var1.guiWidth(), var1.guiHeight(), -1744501745);
      var11.pushPose();
      var11.translate(var0.left, var0.top, 0.0F);
      var11.scale(var0.scale, var0.scale, 1.0F);
      var1.fillGradient(0, 0, 478, 244, -133885920, -83491052);
      var1.fill(0, 0, 478, 2, var6);
      var1.fill(10, 30, 468, 31, -11979428);
      FormScreen.text(var1, var10, "SUNG JIN-WOO", 12, 12, var7, 138);
      var1.drawCenteredString(var10, Sung.name(var5), 237, 12, var6);
      FormScreen.text(var1, var10, Sung.tr("sung.skills"), 319, 12, var8, 144);

      for (int var4 = 0; var4 < 12; var4++) {
         int var3 = Sung.FORMS[var4];
         int var12 = 35 + 15 * var4;
         int var13 = 0xFF000000 | Sung.color(var3);
         boolean var14 = var3 == var5;
         var1.fill(10, var12, 160, var12 + 14, var14 ? 1377907553 + (var13 & 986895) : -1727129038);
         var1.fill(10, var12, var14 ? 13 : 11, var12 + 14, var14 ? var13 : -13614488);
         FormScreen.text(var1, var10, (var4 < 9 ? "0" : "") + (var4 + 1), 17, var12 + 3, var13, 14);
         FormScreen.text(var1, var10, Sung.name(var3), 34, var12 + 3, var14 ? -1 : var0.locked(var3) ? -9012358 : -4338201, 110);
         if (var0.locked(var3)) FormScreen.lock(var1, 148, var12 + 3);
         if (var0.initial.form() == var3) {
            var1.fill(154, var12 + 5, 158, var12 + 9, var13);
         }
      }

      for (int var16 = 0; var16 < CombatBar.SIZE; var16++) {
         int var15 = 38 + 15 * var16;
         Denji.Move var17 = CombatBar.skill(var5, var16);
         var1.fill(316, var15, 468, var15 + 14, (var16 & 1) == 1 ? -15331041 : -14804951);
         FormScreen.text(var1, var10, Client.name(CombatBar.key(var16)), 320, var15 + 3, var6, 26);
         FormScreen.text(var1, var10, Sung.label(var5, var17), 349, var15 + 3, var7, 113);
      }

      var1.fill(316, 205, 468, 221, -13031348);
      FormScreen.text(var1, var10, Client.name(Denji.Key.EXECUTION), 320, 209, var6, 26);
      FormScreen.text(var1, var10, Sung.tr("finale.denji." + var5), 349, 209, var7, 115);
      FormScreen.text(var1, var10, Sung.tr("sung.nav"), 11, 229, var8, 448);
      FormScreen.text(var1, var10, Sung.tr("sung.tech." + var5), 170, 207, var6, 137);
      var1.fillGradient(166, 33, 310, 202, 335544320 | var6 & 16777215, 1358954496 | var6 & 16777215);
      var1.flush();
      var1.enableScissor(
         (int)(var0.left + 164.0F * var0.scale),
         (int)(var0.top + 32.0F * var0.scale),
         (int)(var0.left + 313.0F * var0.scale),
         (int)(var0.top + 221.0F * var0.scale)
      );
      if (var0.preview == null || var0.preview.style != var5) {
         var0.preview = new Rig(var5);
         var0.preview.preview = true;
      }

      var11.pushPose();
      var11.translate(238.0F, 188.0F, 105.0F);
      var11.scale(62.0F, -62.0F, 62.0F);
      var11.mulPose(Axis.XP.rotationDegrees(4.0F));
      var11.mulPose(Axis.YP.rotationDegrees(159.0F + 22.0F * (float)Math.sin((double)((float)var9.player.tickCount + var2) * 0.036)));
      Lighting.setupForFlatItems();
      var0.preview.render(var9.player, var5, "", 0.0F, var2, var11, var1.bufferSource(), 15728880);
      var1.flush();
      Lighting.setupFor3DItems();
      var11.popPose();
      var1.disableScissor();
      var11.popPose();
   }

   /** a soldier that is seen through: same body, thinner */
   private record Veil(MultiBufferSource out, int kind, float alpha) implements MultiBufferSource {
      @Override public VertexConsumer getBuffer(RenderType type) {
         ResourceLocation skin = SungView.resource(kind, "weaponSkin");
         return new Thin(out.getBuffer(type == RenderType.entityCutoutNoCull(skin) ? RenderType.entityTranslucent(skin) : type), alpha);
      }
   }

   private record Thin(VertexConsumer out, float alpha) implements VertexConsumer {
      @Override public VertexConsumer vertex(double x, double y, double z) { out.vertex(x, y, z); return this; }
      @Override public VertexConsumer color(int r, int g, int b, int a) { out.color(r, g, b, (int)(a * alpha)); return this; }
      @Override public VertexConsumer uv(float u, float v) { out.uv(u, v); return this; }
      @Override public VertexConsumer overlayCoords(int u, int v) { out.overlayCoords(u, v); return this; }
      @Override public VertexConsumer uv2(int u, int v) { out.uv2(u, v); return this; }
      @Override public VertexConsumer normal(float x, float y, float z) { out.normal(x, y, z); return this; }
      @Override public void endVertex() { out.endVertex(); }
      @Override public void defaultColor(int r, int g, int b, int a) { out.defaultColor(r, g, b, (int)(a * alpha)); }
      @Override public void unsetDefaultColor() { out.unsetDefaultColor(); }
   }

   static final class Renderer extends EntityRenderer<Shade> {
      /** your own man must not stand between you and the fight: 1 = solid */
      private float solid(Shade e, float partial) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player == null || mc.options.getCameraType().isFirstPerson() || e.getEntityData().get(Shade.OWNER) != mc.player.getId()) return 1;
         Vec3 eye = mc.gameRenderer.getMainCamera().getPosition(), me = mc.player.getPosition(partial).add(0, 1.2, 0);
         Vec3 at = e.getPosition(partial).add(0, e.getBbHeight() * 0.6, 0), line = me.subtract(eye);
         double u = Mth.clamp(at.subtract(eye).dot(line) / Math.max(0.01, line.lengthSqr()), 0, 1);
         double off = at.distanceTo(eye.add(line.scale(u))) - e.getBbWidth() * 0.8;
         if (at.distanceTo(eye) < 2.4 + e.getBbWidth()) return 0.24F;
         // behind him he is no trouble, in front of him he is
         if (u >= 1) return 1;
         return Mth.clamp((float)(off - 0.2) / 0.9F, 0.24F, 1);
      }

      Renderer(Context var1) {
         super(var1);
      }

      public ResourceLocation getTextureLocation(Shade var1) {
         return SungView.resource(var1.kind(), "skin");
      }

      public void render(Shade var1, float var2, float var3, PoseStack var4, MultiBufferSource var5, int var6) {
         if (!var1.isInvisible()) {
            String var7 = var1.action();
            float var8 = (float)(var1.tickCount - var1.started) + var3;
            int var9 = var1.kind();
            ArmyFX.watch(var1, var9, var7, var8);
            var4.pushPose();
            var4.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(var3, var1.yBodyRotO, var1.yBodyRot)));
            float var10 = Ranks.SCALE[var9 - 83];
            var4.scale(var10, var10, var10);
            float solid = this.solid(var1, var3);
            SungView.draw(var1, var9, var7, var8, var3, var4, solid > 0.97F || CineFX.capturing() ? var5 : new Veil(var5, var9, solid), 15728880);
            var4.popPose();
            super.render(var1, var2, var3, var4, var5, var6);
         }
      }
   }
}
