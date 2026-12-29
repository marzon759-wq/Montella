package dev.rev.denji;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;

public final class AllyRenderer extends EntityRenderer<Ally> {
    private static final ResourceLocation SKIN = new ResourceLocation("denji", "textures/entity/denji.png");

    public static void register(RegisterRenderers var0) {
        var0.registerEntityRenderer((EntityType)Ally.TYPE.get(), AllyRenderer::new);
    }

    public AllyRenderer(Context var1) {
        super(var1);
        this.shadowRadius = 0.39F;
    }

    public ResourceLocation getTextureLocation(Ally var1) {
        return SKIN;
    }

    public void render(Ally var1, float var2, float var3, PoseStack var4, MultiBufferSource var5, int var6) {
        if (!var1.isInvisible()) {
            if (Cinema.hidden(var1)) {
                return;
            }

            var4.pushPose();
            Cinema.pose(var1, var4, var3);
            String film = Cinema.clip(var1);
            var4.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(var3, var1.yBodyRotO, var1.yBodyRot)));
            if (var1.deathTime > 0 && film == null) {
                var4.mulPose(Axis.ZP.rotationDegrees(90.0F * Mth.clamp(((float)var1.deathTime + var3) / 12.0F, 0.0F, 1.0F)));
            }

            Client.drawModel(
                var1,
                var1.form(),
                film != null ? film : var1.moveName(),
                film != null ? Cinema.age(var1, var3) : var1.moveAge(var3),
                var3,
                var4,
                var5,
                Cinema.light(var1, var6)
            );
            var4.popPose();
        }

        super.render(var1, var2, var3, var4, var5, var6);
    }
}
