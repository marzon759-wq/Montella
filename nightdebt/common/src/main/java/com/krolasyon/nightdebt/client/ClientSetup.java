package com.krolasyon.nightdebt.client;

import com.krolasyon.nightdebt.compat.ClientCompat;
import com.krolasyon.nightdebt.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

public final class ClientSetup {
    private ClientSetup() {}

    static final boolean[] IN_ARM = {false};

    public static void init(IEventBus bus) {
        ClientCompat.init(bus);
        com.krolasyon.nightdebt.item.BookItem.OPEN = (id, n) -> Minecraft.getInstance().setScreen(new JournalScreen(id, n));
        // the game's title screen is replaced by the Night Debt's own
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ScreenEvent.Opening e) -> {
            net.minecraft.client.gui.screens.Screen n = TitleMenu.replace(e.getNewScreen());
            if (n != e.getNewScreen()) e.setNewScreen(n);
        });
        MinecraftForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles e) -> {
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
        MinecraftForge.EVENT_BUS.addListener((ViewportEvent.RenderFog e) -> {
            if (e.getMode() != net.minecraft.client.renderer.FogRenderer.FogMode.FOG_TERRAIN) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && (mc.player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER) || mc.player.isEyeInFluid(net.minecraft.tags.FluidTags.LAVA))) return;
            float[] nf = NightClient.fog(e.getNearPlaneDistance(), e.getFarPlaneDistance());
            if (nf == null) return;
            e.setNearPlaneDistance(nf[0]);
            e.setFarPlaneDistance(nf[1]);
            e.setCanceled(true);
        });
        MinecraftForge.EVENT_BUS.addListener((ViewportEvent.ComputeFogColor e) -> {
            float[] c = NightClient.fogColor(e.getRed(), e.getGreen(), e.getBlue());
            if (c == null) return;
            e.setRed(c[0]);
            e.setGreen(c[1]);
            e.setBlue(c[2]);
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.sound.PlaySoundEvent e) -> {
            var s = NightClient.sound(e.getSound());
            if (s != e.getSound()) e.setSound(s);
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.ItemTooltipEvent e) -> {
            String id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(e.getItemStack().getItem()).getPath();
            String tip = id.startsWith("journal") || id.startsWith("tablet") || id.equals("nameless_journal") ? "tip.nightdebt.read"
                    : id.equals("dawn_tincture") ? "tip.nightdebt.tincture" : id.equals("seal_lantern") ? "tip.nightdebt.lantern"
                    : id.equals("vault_key") ? "tip.nightdebt.key" : null;
            if (tip != null && net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(e.getItemStack().getItem()).getNamespace().equals("nightdebt"))
                e.getToolTip().add(Component.translatable(tip).withStyle(ChatFormatting.GRAY));
        });
        // the players change: drawn over their skins, and over your own arms
        bus.addListener(ClientCompat::addPlayerLayers);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderArmEvent e) -> {
            var tex = MutationLayer.texture();
            // drawing the arm ourselves fires this again: the inner call must let the game draw it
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
            var vc = e.getMultiBufferSource().getBuffer(net.minecraft.client.renderer.RenderType.entityTranslucent(tex));
            var arm = right ? m.rightArm : m.leftArm;
            var sleeve = right ? m.rightSleeve : m.leftSleeve;
            arm.render(e.getPoseStack(), vc, e.getPackedLight(), net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
            sleeve.render(e.getPoseStack(), vc, e.getPackedLight(), net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
            e.setCanceled(true);
        });
        // and the hands shake
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderHandEvent e) -> {
            int st = MutationLayer.stage();
            if (st < 2) return;
            long n = System.nanoTime();
            float k = 0.004f * st + (ClientState.wake > 70 ? 0.01f : 0f);
            e.getPoseStack().translate(Math.sin(n * 3.1e-8) * k + Math.sin(n * 9.7e-8) * k * 0.5, Math.sin(n * 2.3e-8) * k, 0);
        });
        bus.addListener((net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(ModEntities.SLEEPLESS.get(), c -> new CreatureRenderer<>(c, "sleepless", 0.5f));
            e.registerEntityRenderer(ModEntities.ILMEN.get(), c -> new CreatureRenderer<>(c, "ilmen", 0.6f));
            e.registerEntityRenderer(ModEntities.AWAKE.get(), c -> new CreatureRenderer<>(c, "awake_villager", 0.45f));
            e.registerEntityRenderer(ModEntities.ECHO.get(), EchoRenderer::new);
            e.registerEntityRenderer(ModEntities.SLEEPWALKER.get(), c -> new CreatureRenderer<>(c, "sleepwalker", 0.4f));
            e.registerEntityRenderer(ModEntities.CRACK.get(), CrackRenderer::new);
        });
    }
}
