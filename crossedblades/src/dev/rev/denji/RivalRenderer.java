package dev.rev.denji;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;

public final class RivalRenderer extends EntityRenderer<Rival> {
    private static final ResourceLocation SAW = Denji.id("textures/entity/denji.png");
    private static final ResourceLocation BLADE = Denji.id("textures/entity/ichigo.png");

    public static void register(RegisterRenderers var0) {
        var0.registerEntityRenderer((EntityType)Rival.SAW.get(), RivalRenderer::new);
        var0.registerEntityRenderer((EntityType)Rival.APEX.get(), RivalRenderer::new);
        var0.registerEntityRenderer((EntityType)Rival.BLADE.get(), RivalRenderer::new);
    }

    public RivalRenderer(Context var1) {
        super(var1);
        this.shadowRadius = 0.4F;
    }

    public ResourceLocation getTextureLocation(Rival var1) {
        return var1.form() < 11 ? SAW : BLADE;
    }

    public void render(Rival var1, float var2, float var3, PoseStack var4, MultiBufferSource var5, int var6) {
        if (!var1.isInvisible()) {
            if (Cinema.hidden(var1)) {
                return;
            }

            var4.pushPose();
            Cinema.pose(var1, var4, var3);
            RuinFX.squash(var1, var4, var3);
            String film = Cinema.clip(var1);
            var4.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(var3, var1.yBodyRotO, var1.yBodyRot)));
            if (var1.deathTime > 0 && film == null) {
                var4.mulPose(Axis.ZP.rotationDegrees(90.0F * Mth.clamp(((float)var1.deathTime + var3) / 12.0F, 0.0F, 1.0F)));
            }

            Client.drawModel(
                var1,
                var1.form(),
                film != null ? film : var1.move(),
                film != null ? Cinema.age(var1, var3) : var1.age(var3),
                var3,
                var4,
                var5,
                Cinema.light(var1, var6)
            );
            var4.popPose();
            if (Minecraft.renderNames() && Minecraft.getInstance().crosshairPickEntity == var1 && !var1.hasCustomName()) {
                String var7 = var1.form() == 3 ? "Apex" : (var1.form() == 2 ? "" : Ichigo.name(var1.form()));
                MutableComponent var8 = var1.getDisplayName()
                    .copy()
                    .append(!var7.isEmpty() && var1.getType() != Rival.APEX.get() ? " §7· §f" + var7 : "")
                    .append("  §c♥ §f" + Mth.ceil(var1.getHealth()) + "/" + Mth.ceil(var1.getMaxHealth()))
                    .append("  §6⚡ §f" + var1.energy());
                var4.pushPose();
                if (var1.form() == 3) {
                    var4.translate(0.0F, 0.78F * Client.apexGrowth(var1.move(), var1.age(var3)), 0.0F);
                }

                if (film == null) {
                    this.renderNameTag(var1, var8, var4, var5, var6);
                }

                var4.popPose();
            }
        }

        super.render(var1, var2, var3, var4, var5, var6);
    }
}
