package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.client.fx.ImpactBursts;
import com.krolasyon.beyblade.client.fx.SpinAura;
import com.krolasyon.beyblade.entity.BeybladeEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;

public final class ClientHooks {
    private ClientHooks() {
    }

    public static void startSpinSound(BeybladeEntity e) {
        Minecraft.getInstance().getSoundManager().play(new SpinSound(e));
    }

    /** Every client-side burst goes through here, so entity code never touches rendering classes directly. */
    public static void burst(BeybladeEntity e, String kind) {
        switch (kind) {
            case "land" -> ImpactBursts.land(e);
            case "wall" -> ImpactBursts.wall(e);
            case "grind" -> ImpactBursts.grind(e);
            default -> {
            }
        }
    }

    public static void blast(BeybladeEntity e, double x, double y, double z, float power) {
        ImpactBursts.blast(e, new Vec3(x, y, z), power);
    }

    public static void tipFx(BeybladeEntity e) {
        ImpactBursts.trail(e);
        SpinAura.tick(e);
        TipFx.tick(e);
        BladerAura.tick(e, e.auraCol);
    }

    public static void clash(BeybladeEntity e, BeybladeEntity other, boolean heavy) {
        ImpactBursts.clash(e, other, heavy);
        if (heavy) {
            CameraFx.flash(e.position(), 0.35F, 14.0);
        }

        CameraFx.near(e.position(), heavy ? 1.0F : 0.3F, heavy ? 22.0 : 12.0);
    }

    public static void impact(BeybladeEntity e, float k) {
        CameraFx.near(e.position(), 1.4F * k, 40.0);
        CameraFx.flash(e.position(), 0.8F * k, 40.0);
    }

    public static void special(BeybladeEntity e, int ability) {
        CutIn.show(e, ability);
        BladerAura.start(e);
    }
}
