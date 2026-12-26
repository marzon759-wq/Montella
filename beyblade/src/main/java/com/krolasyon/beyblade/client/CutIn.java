package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.compat.V;
import com.krolasyon.beyblade.compat.VClient;
import com.krolasyon.beyblade.entity.BeybladeEntity;
import com.krolasyon.beyblade.entity.CommonBeybladeEntity;
import com.krolasyon.beyblade.registry.ModSounds;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
    modid = "librabeyblade",
    bus = Bus.FORGE,
    value = {Dist.CLIENT}
)
public final class CutIn {
    private static final double LIFE = 46.0;
    private static final boolean BANNER = false;
    private static String name = "";
    private static String title = "";
    private static ResourceLocation icon;
    private static int color = -1;
    private static double start = -1000.0;

    private CutIn() {
    }

    public static void show(BeybladeEntity e, int ability) {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.gameRenderer.getMainCamera().getPosition().distanceTo(e.position()) > 48.0)) {
            String key = e.abilityKey(ability);
            if (key != null && !key.isEmpty()) {
                name = I18n.get(key, new Object[0]).toUpperCase(Locale.ROOT);
                title = I18n.get("hud.librabeyblade.title." + e.kindId(), new Object[0]);
                String kind = e instanceof CommonBeybladeEntity c ? "common_" + Math.floorMod(c.getVariant(), 10) : e.kindId();
                icon = V.rl("librabeyblade", "textures/item/" + kind + "_icon.png");
                float[] g = BeyRig.of(e, 0.0F).glowCol;
                color = 0xFF000000
                    | (int)(Mth.clamp(g[0], 0.0F, 1.0F) * 255.0F) << 16
                    | (int)(Mth.clamp(g[1], 0.0F, 1.0F) * 255.0F) << 8
                    | (int)(Mth.clamp(g[2], 0.0F, 1.0F) * 255.0F);
                start = CameraFx.now();
                CameraFx.near(e.position(), 0.6F, 40.0);
                mc.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)ModSounds.CUT_IN.get(), 1.0F, 0.9F));
            }
        }
    }

    private static float easeOut(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return 1.0F - (1.0F - x) * (1.0F - x) * (1.0F - x);
    }

    @SubscribeEvent(
        priority = EventPriority.HIGH
    )
    public static void onRender(RenderTickEvent e) {
        if (e.phase == Phase.END) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && mc.screen == null) {
                double age = CameraFx.now() - start;
                float fl = CameraFx.flash();
                if (!(age < 0.0) && !(age > 46.0) || !(fl < 0.01F)) {
                    VClient.overlay(g -> draw(mc, g, age, fl));
                }
            }
        }
    }

    private static void draw(Minecraft mc, GuiGraphics g, double age, float fl) {
        int W = g.guiWidth();
        int H = g.guiHeight();
        if (fl >= 0.01F) {
            g.fill(0, 0, W, H, (int)(Math.min(1.0F, fl) * 200.0F) << 24 | 16774368);
        }
    }
}
