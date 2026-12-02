package com.krolasyon.bloodsea2.client;

import com.krolasyon.bloodsea2.compat.ClientCompat;
import com.krolasyon.bloodsea2.game.SeaEvents;
import com.krolasyon.bloodsea2.registry.ModBlocks;
import com.krolasyon.bloodsea2.registry.ModFluids;
import com.krolasyon.bloodsea2.world.Regions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class ClientSetup {
    static final boolean[] IN_ARM = {false};

    private ClientSetup() {}

    public static void init(IEventBus bus) {
        bus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(ModFluids.BLOOD.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.BLOOD_FLOWING.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.HAIR.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.HAIR_MAT.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.OIL_CAN.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.RADIO.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.LAMP.get(), RenderType.translucent());
        }));
        ClientCompat.init(bus);
        com.krolasyon.bloodsea2.entity.RaftEntity.INPUT = () -> {
            Minecraft mc = Minecraft.getInstance();
            return mc.player == null ? new float[]{0, 0} : new float[]{mc.player.input.forwardImpulse, mc.player.input.leftImpulse};
        };
        // the game's title screen is replaced by the Blood Sea's own
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ScreenEvent.Opening e) -> {
            net.minecraft.client.gui.screens.Screen n = TitleMenu.replace(e.getNewScreen());
            if (n != e.getNewScreen()) e.setNewScreen(n);
        });
        MinecraftForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles e) -> {
            float[] s = SeaClient.sway((float) e.getPartialTick());
            if (s != null) {
                e.setPitch(e.getPitch() + s[0]);
                e.setRoll(e.getRoll() + s[1]);
            }
            float[] k = StoryHud.shake((float) e.getPartialTick());
            if (k != null) {
                e.setPitch(e.getPitch() + k[0]);
                e.setYaw(e.getYaw() + k[1]);
                e.setRoll(e.getRoll() + k[2]);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((ViewportEvent.ComputeFov e) -> {
            if (AutoTest.zoom > 0) e.setFOV(AutoTest.zoom);
        });
        // what the blood does: over your own arms too
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderArmEvent e) -> {
            var tex = MutationLayer.texture(e.getPlayer());
            if (tex == null || IN_ARM[0]) return;
            Minecraft mc = Minecraft.getInstance();
            if (!(mc.getEntityRenderDispatcher().getRenderer(e.getPlayer()) instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer pr)) return;
            boolean right = e.getArm() == net.minecraft.world.entity.HumanoidArm.RIGHT;
            IN_ARM[0] = true;
            try {
                if (right) pr.renderRightHand(e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), e.getPlayer());
                else pr.renderLeftHand(e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), e.getPlayer());
            } finally { IN_ARM[0] = false; }
            var m = pr.getModel();
            var vc = e.getMultiBufferSource().getBuffer(RenderType.entityTranslucent(tex));
            var arm = right ? m.rightArm : m.leftArm;
            var sleeve = right ? m.rightSleeve : m.leftSleeve;
            arm.render(e.getPoseStack(), vc, e.getPackedLight(), net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
            sleeve.render(e.getPoseStack(), vc, e.getPackedLight(), net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
            e.setCanceled(true);
        });
        com.krolasyon.bloodsea2.item.SeaMapItem.OPEN = () -> Minecraft.getInstance().setScreen(new MapScreen());
        bus.addListener((net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(com.krolasyon.bloodsea2.registry.ModEntities.GIANT.get(), GiantRenderer::new);
            e.registerEntityRenderer(com.krolasyon.bloodsea2.registry.ModEntities.RAFT.get(), RaftRenderer::new);
            e.registerEntityRenderer(com.krolasyon.bloodsea2.registry.ModEntities.PIP.get(), c -> new CreatureRenderer<>(c, "pip", 0.25f));
            e.registerEntityRenderer(com.krolasyon.bloodsea2.registry.ModEntities.ACTOR.get(), c -> new CreatureRenderer<>(c, "elias", 0.4f));
            e.registerEntityRenderer(com.krolasyon.bloodsea2.registry.ModEntities.RESCUER.get(), c -> new CreatureRenderer<>(c, "rescuer", 0.4f));
            e.registerEntityRenderer(com.krolasyon.bloodsea2.registry.ModEntities.CRATE.get(), CrateRenderer::new);
            e.registerEntityRenderer(com.krolasyon.bloodsea2.registry.ModEntities.WAKE.get(), c -> new CreatureRenderer<>(c, "wake", 0f));
            e.registerEntityRenderer(com.krolasyon.bloodsea2.registry.ModEntities.GATHERER.get(), c -> new CreatureRenderer<>(c, "gatherer", 0f));
            e.registerEntityRenderer(com.krolasyon.bloodsea2.registry.ModEntities.CALLER.get(), c -> new CreatureRenderer<>(c, "caller", 0f));
            e.registerEntityRenderer(com.krolasyon.bloodsea2.registry.ModEntities.CHANGER.get(), c -> new CreatureRenderer<>(c, "changer", 0.6f));
            e.registerEntityRenderer(com.krolasyon.bloodsea2.registry.ModEntities.LEVIATHAN.get(), c -> new CreatureRenderer<>(c, "leviathan", 0f));
            e.registerEntityRenderer(com.krolasyon.bloodsea2.registry.ModEntities.DROWNED.get(), c -> new CreatureRenderer<>(c, "drowned", 0.4f));
            e.registerEntityRenderer(com.krolasyon.bloodsea2.registry.ModEntities.TIDE_MOTHER.get(), c -> new CreatureRenderer<>(c, "tide_mother", 0f));
        });
        // each region has its own air: the Mirage is a haze, the Deep is close and dark, the Edge is white and far
        MinecraftForge.EVENT_BUS.addListener((ViewportEvent.RenderFog e) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.level.dimension() != SeaEvents.SEA || e.getMode() != net.minecraft.client.renderer.FogRenderer.FogMode.FOG_TERRAIN) return;
            if (mc.player != null && mc.player.isEyeInFluidType(ModFluids.BLOOD_TYPE.get())) return;
            Regions.Region r = Regions.at(e.getCamera().getPosition().x, e.getCamera().getPosition().z);
            float far = e.getFarPlaneDistance();
            float[] nf = switch (r) {
                case REEF -> new float[]{6, Math.min(far, 90)};
                case DEEP -> new float[]{8, Math.min(far, 120)};
                case EYE -> new float[]{24, Math.min(far, 240)};
                case BONE -> new float[]{8, Math.min(far, 110)};
                case WRECK -> new float[]{10, Math.min(far, 140)};
                default -> new float[]{16, Math.min(far, 200)};
            };
            // inside it: close and red
            if (e.getCamera().getPosition().y < 10 && Math.abs(e.getCamera().getPosition().x - 3075) < 100) nf = new float[]{2, 34};
            if (!com.krolasyon.bloodsea2.world.SeaTime.isDay(mc.level)) { nf[0] *= 0.7f; nf[1] *= 0.9f; }
            e.setNearPlaneDistance(nf[0]);
            e.setFarPlaneDistance(nf[1]);
            e.setCanceled(true);
        });
    }
}
