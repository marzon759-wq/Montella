package dev.rev.denji;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayDeque;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.model.pipeline.VertexConsumerWrapper;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
    value = {Dist.CLIENT},
    modid = "denji"
)
public final class CombatFX {
    private static final IchigoFX.Ink SAW = new IchigoFX.Ink(2296086, 11867159, 16729622, 16774849, 16726558);
    private static final IchigoFX.Ink DEVIL = new IchigoFX.Ink(4260887, 919572, 4722711, 16768216, 16719145);
    private static final int WHITE = 16776950;
    private static final int DARK = 723220;
    private static final WeakHashMap<Entity, Integer> styles = new WeakHashMap<>();
    private static final ArrayDeque<CombatFX.Strike> hits = new ArrayDeque<>();
    private static ClientLevel world;

    private CombatFX() {
    }

    static void remember(Entity var0, int var1) {
        if (ready()) {
            styles.put(var0, var1);
        }
    }

    static boolean apex(Entity var0) {
        return styles.getOrDefault(var0, Integer.valueOf(0)) == 3;
    }

    static VertexConsumer blackSaws(VertexConsumer var0) {
        return new VertexConsumerWrapper(var0) {
            public VertexConsumer color(int var1, int var2, int var3, int var4) {
                int var5 = var1 << 16 | var2 << 8 | var3;

                int var6 = switch (var5) {
                    case 1575189, 2559256 -> 3539990;
                    case 8390422, 14031638 -> 592143;
                    case 15740952 -> 7407124;
                    case 16730676 -> 16722233;
                    case 16774386 -> 16751248;
                    default -> var5;
                };
                this.parent.color(var6 >> 16 & 0xFF, var6 >> 8 & 0xFF, var6 & 0xFF, var4);
                return this;
            }
        };
    }

    private static IchigoFX.Ink style(int var0) {
        return var0 >= 11 ? IchigoFX.ink(var0) : (var0 == 3 ? DEVIL : SAW);
    }

    private static boolean ready() {
        ClientLevel var0 = Minecraft.getInstance().level;
        if (world != var0) {
            world = var0;
            styles.clear();
            hits.clear();
        }

        return var0 != null;
    }

    public static void contact(int var0, Vec3 var1, Vec3 var2, int var3, int var4) {
        if (ready() && var3 != 4 && Double.isFinite(var1.lengthSqr() + var2.lengthSqr())) {
            Minecraft var5 = Minecraft.getInstance();
            if (var5.player != null && !(var1.distanceToSqr(var5.gameRenderer.getMainCamera().getPosition()) > 3136.0)) {
                Entity var6 = world.getEntity(var0);
                int var7 = var6 == null ? 2 : styles.getOrDefault(var6, Integer.valueOf(2));

                float var8 = switch (var3) {
                    case 2 -> 1.1F;
                    case 3 -> 1.41F;
                    default -> 0.78F;
                    case 5 -> 1.12F;
                };
                boolean var9 = var5.options.particles().get() == ParticleStatus.MINIMAL;
                Vec3 var10 = null;
                if (var3 >= 2 && var3 != 5 && !var9) {
                    BlockHitResult var11 = world.clip(new ClipContext(var1, var1.add(0.0, -2.82, 0.0), Block.COLLIDER, Fluid.NONE, var5.player));
                    if (var11.getType() == Type.BLOCK && !var11.isInside()) {
                        var10 = var11.getLocation().add(0.0, 0.025, 0.0);
                    }
                }

                if (hits.size() >= 14) {
                    hits.removeFirst();
                }

                hits.addLast(
                    new CombatFX.Strike(
                        var1,
                        var2.lengthSqr() < 0.001 ? new Vec3(0.0, 0.0, 1.0) : var2.normalize(),
                        var10,
                        world.getGameTime(),
                        var3,
                        var4,
                        var7,
                        var8 * (var9 ? 0.63F : 1.0F)
                    )
                );
            }
        }
    }

    private static Matrix4f relative(RenderLevelStageEvent var0, Vec3 var1) {
        Vec3 var2 = var1.subtract(var0.getCamera().getPosition());
        return new Matrix4f(var0.getPoseStack().last().pose()).translate((float)var2.x, (float)var2.y, (float)var2.z);
    }

    @SubscribeEvent
    public static void strikes(RenderLevelStageEvent var0) {
        if (var0.getStage() == Stage.AFTER_PARTICLES && ready() && !hits.isEmpty()) {
            long var1 = world.getGameTime();
            hits.removeIf(var2 -> var1 - var2.tick > 14L || var1 < var2.tick);
            if (!hits.isEmpty()) {
                VertexConsumer var3 = IchigoFX.Paint.WORLD.getBuffer(IchigoFX.Paint.PEN);
                Vec3 var4 = var0.getCamera().getPosition();

                for (CombatFX.Strike var6 : hits) {
                    float var7 = (float)(var1 - var6.tick) + var0.getPartialTick();
                    if (!(var4.distanceToSqr(var6.origin) < 0.12) && !(var4.distanceToSqr(var6.origin) > 3136.0)) {
                        IchigoFX.Ink var8 = var6.strength == 5 ? IchigoFX.GOLD : style(var6.form);
                        float var9 = var6.scale;
                        Matrix4f var10 = relative(var0, var6.origin);
                        if (var7 < 8.0F) {
                            Matrix4f var11 = new Matrix4f(var10).rotate(var0.getCamera().rotation());
                            clash(var3, var11, var8, var7, var9, var6.seed, var6.strength == 5);
                            Vec3 var12 = var6.axis;
                            Matrix4f var13 = new Matrix4f(var10)
                                .rotateY((float)Math.atan2(var12.x, var12.z))
                                .rotateX(-((float)Math.asin(Mth.clamp(var12.y, -1.0, 1.0))));
                            fragments(var3, var13, var8, var7, var9, var6.seed, var6.strength);
                        }

                        if (var6.ground != null) {
                            rubble(var3, relative(var0, var6.ground), var8, var7, var9, var6.seed, var6.strength >= 3);
                        }
                    }
                }

                IchigoFX.Paint.WORLD.endBatch(IchigoFX.Paint.PEN);
            }
        }
    }

    private static void clash(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, int var5, boolean var6) {
        clashBase(var0, var1, var2, var3, var4, var5, var6);
        AnimeFX.impact(var0, var1, var2, var3, var4, var5, var6);
    }

    private static void clashBase(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, int var5, boolean var6) {
        if (!(var3 < 0.0F) && !(var3 > 7.0F)) {
            float var7 = IchigoFX.sat((6.8F - var3) / 3.7F);
            float var8 = IchigoFX.ease(var3 / 6.81F);
            float var9 = IchigoFX.hash(var5) * (float) Math.PI - 0.7F;
            Matrix4f var10 = new Matrix4f(var1).rotateZ(var9).rotateX((float) (Math.PI / 2));

            for (int var11 = 0; var11 < 5; var11++) {
                float var12 = (float)var11 * (float) (Math.PI * 2) / 5.0F + 0.31F * var8;
                float var13 = var4 * (0.13F + 0.95F * var8);
                float var14 = var4 * (0.011F + 0.041F * var7);
                IchigoFX.arc(var0, var10, var12, var12 + 1.19F, var13, var14, 0.34F, var2.dark(), var7 * 0.86F, true);
                IchigoFX.arc(var0, var10, var12 - 0.04F, var12 + 1.21F, var13 - 0.017F, var14 * 0.65F, 0.34F, var2.edge(), var7 * 0.91F, false);
                IchigoFX.arc(var0, var10, var12 + 0.11F, var12 + 1.11F, var13 + 0.084F, var14 * 0.29F, 0.34F, var2.glow(), var7 * 0.86F, false);
            }

            for (int var22 = 0; var22 < 18; var22++) {
                int var24 = var5 + 37 * var22;
                float var26 = var9 + (float)var22 * (float) Math.PI / 2.0F + (var22 < 4 ? 0.0F : IchigoFX.hash(var24 + 113));
                float var28 = IchigoFX.cos(var26);
                float var15 = IchigoFX.sin(var26);
                float var16 = (var22 < 4 ? 0.84F + 0.58F * IchigoFX.hash(var24 + 35) : 0.25F + 0.76F * IchigoFX.hash(var24 + 47)) * var4;
                float var17 = var16 * (0.38F + 0.62F * IchigoFX.ease(var3 / 2.29F) + 0.21F * var8);
                float var18 = var17 * IchigoFX.sat((6.35F - var3) / 3.96F);
                float var19 = (var22 < 4 ? 0.071F : 0.01F + 0.031F * IchigoFX.hash(var24 + 940)) * var4 * var7;
                float var20 = var28 * var17;
                float var21 = var15 * var17;
                IchigoFX.line(var0, var1, var20, var21, 0.0F, var28 * var18, var15 * var18, 0.0F, var19 * 1.51F, 723220, var2.body(), var7);
                IchigoFX.line(var0, var1, var20, var21, 0.0F, var28 * var18 * 0.98F, var15 * var18 * 0.98F, 0.0F, var19, var2.glow(), var2.edge(), var7);
                IchigoFX.line(var0, var1, var20, var21, 0.0F, var28 * var18 * 0.93F, var15 * var18 * 0.93F, 0.0F, var19 * 0.45F, 16776950, var2.edge(), var7);
            }

            float var23 = IchigoFX.pulse(var3, 4.1F);

            for (int var25 = 0; var25 < 4; var25++) {
                float var27 = var9 + (float) Math.PI * (float)var25 * 0.5F + 0.77F;
                float var29 = var4 * var23 * (var6 ? 1.13F : 0.81F);
                IchigoFX.line(
                    var0, var1, 0.0F, 0.0F, 0.0F, var29 * IchigoFX.cos(var27), var29 * IchigoFX.sin(var27), 0.0F, var29 * 0.116F, var2.glow(), 16776950, var23
                );
                IchigoFX.line(
                    var0, var1, 0.0F, 0.0F, 0.0F, var29 * IchigoFX.cos(var27), var29 * IchigoFX.sin(var27), 0.0F, var29 * 0.041F, 16776950, 16776950, var23
                );
            }
        }
    }

    private static void fragments(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, int var5, int var6) {
        for (int var7 = 0; var7 < (var6 == 3 ? 38 : 21); var7++) {
            int var8 = var5 + var7 * 21;
            float var9 = var3 / (4.4F + IchigoFX.hash(var8 + 7) * 3.6F);
            if (!(var9 >= 1.0F)) {
                float var10 = var4 * (0.16F + 0.83F * IchigoFX.hash(var8 + 1));
                float var11 = (float)var7 * 2.39996F;
                float var12 = IchigoFX.cos(var11) * var10;
                float var13 = IchigoFX.sin(var11) * var10;
                float var14 = var4 * (0.43F + 1.13F * IchigoFX.hash(var8 + 2));
                float var15 = 0.18F + IchigoFX.ease(var9);
                float var16 = Math.min(var15, (1.0F - var9) * (0.16F + IchigoFX.hash(var8 + 3) * 0.45F));
                float var17 = IchigoFX.sat((1.0F - var9) * 2.0F);
                float var18 = (0.012F + 0.017F * IchigoFX.hash(var8 + 4)) * var17;
                IchigoFX.line(
                    var0,
                    var1,
                    var15 * var12,
                    var15 * var13 - 0.33F * var9 * var9,
                    var14 * var15,
                    var12 * var16,
                    (var13 - 0.41F * var9) * var16,
                    var14 * var16,
                    var18 * 2.0F,
                    var2.body(),
                    var2.glow(),
                    var17 * 0.82F
                );
                IchigoFX.line(
                    var0,
                    var1,
                    var15 * var12,
                    var15 * var13 - 0.33F * var9 * var9,
                    var14 * var15,
                    var12 * var16,
                    (var13 - 0.41F * var9) * var16,
                    var14 * var16,
                    var18 * 0.82F,
                    var2.glow(),
                    16776950,
                    var17
                );
            }
        }
    }

    private static void stone(VertexConsumer var0, Matrix4f var1, float var2, float var3, int var4) {
        int var5 = IchigoFX.mix(4867142, var4, 0.11F);
        int var6 = IchigoFX.mix(11574149, var4, 0.12F);

        for (int var7 = 0; var7 < 5; var7++) {
            float var8 = (float)var7 * (float) (Math.PI * 2) / 5.0F;
            float var9 = (float)(var7 + 1) * (float) (Math.PI * 2) / 5.0F;
            float var10 = var2 * IchigoFX.cos(var8);
            float var11 = var2 * IchigoFX.sin(var8);
            float var12 = var2 * IchigoFX.cos(var9);
            float var13 = var2 * IchigoFX.sin(var9);
            float var14 = var2 * (0.56F + 0.48F * IchigoFX.hash(var7 + 3));
            float var15 = var2 * (0.56F + 0.48F * IchigoFX.hash((var7 + 1) % 5 + 3));
            int var16 = var7 % 2 == 0 ? var6 : IchigoFX.mix(var5, var6, 0.49F);
            IchigoFX.pt(var0, var1, var10, 0.0F, var11, var5, var3);
            IchigoFX.pt(var0, var1, var12, 0.0F, var13, 723220, var3);
            IchigoFX.pt(var0, var1, var12 * 0.74F, var15, var13 * 0.74F, var16, var3);
            IchigoFX.pt(var0, var1, var10 * 0.74F, var14, var11 * 0.74F, var16, var3);
            IchigoFX.pt(var0, var1, var10 * 0.74F, var14, var11 * 0.74F, var6, var3);
            IchigoFX.pt(var0, var1, var12 * 0.74F, var15, var13 * 0.74F, var16, var3);
            IchigoFX.pt(var0, var1, 0.0F, var2 * 1.21F, 0.0F, var6, var3);
            IchigoFX.pt(var0, var1, 0.0F, var2 * 1.21F, 0.0F, var6, var3);
        }
    }

    private static void rubble(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, int var5, boolean var6) {
        if (!(var3 < 0.0F) && !(var3 >= 14.0F)) {
            int var7 = var6 ? 21 : 9;
            Matrix4f var8 = new Matrix4f();
            float var9 = IchigoFX.sat((14.0F - var3) / 6.0F);

            for (int var10 = 0; var10 < var7; var10++) {
                int var11 = var5 + 43 * var10;
                float var12 = (float)var10 * 2.39996F + IchigoFX.hash(var5);
                float var13 = IchigoFX.sat(var3 / (7.0F + 7.0F * IchigoFX.hash(var11 + 2)));
                float var14 = var4 * (0.2F + IchigoFX.ease(var13) * (0.42F + 0.68F * IchigoFX.hash(var11 + 3)));
                float var15 = 4.0F * var13 * (1.0F - var13) * var4 * (0.11F + 0.43F * IchigoFX.hash(var11 + 11));
                float var16 = var14 * IchigoFX.cos(var12);
                float var17 = var14 * IchigoFX.sin(var12);
                float var18 = (0.032F + 0.076F * IchigoFX.hash(var11 + 5)) * var4;
                if (var13 < 1.0F) {
                    var8.set(var1).translate(var16, var15, var17).rotateY(var12 + var13 * 5.0F).rotateZ(var3 * 0.38F).rotateX(var13 * 7.0F);
                    stone(var0, var8, var18 * IchigoFX.sat((1.0F - var13) * 3.0F), var9, var2.body());
                }

                if (!(var3 > 10.0F)) {
                    float var19 = IchigoFX.sat((10.0F - var3) / 6.0F) * 0.66F;
                    float var20 = var16 * 1.32F;
                    float var21 = var17 * 1.32F;
                    float var22 = var4 * (0.26F + 0.39F * IchigoFX.hash(var11 + 13)) * IchigoFX.sin(var3 * 0.314159F);
                    int var23 = IchigoFX.mix(5458250, var2.dark(), 0.25F);
                    float var24 = var18 * (1.7F + 0.99F * IchigoFX.ease(var3 / 6.0F));
                    IchigoFX.line(var0, var1, var20, var22, var21, var20 * 0.41F, var22, var21 * 0.41F, var24, var23, 14400933, var19);
                    IchigoFX.line(var0, var1, var20, var22, var21, var20 * 0.34F, var22, var21 * 0.34F, var24 * 0.56F, 11312527, 16772044, var19 * 0.81F);
                }
            }

            if (var6) {
                IchigoFX.ring(var0, var1, var2, var3, 8.2F, var4 * 1.57F);
            }
        }
    }

    private static void awaken(VertexConsumer var0, Matrix4f var1, float var2, boolean var3) {
        awakenBase(var0, var1, var2, var3);
        AnimeFX.awaken(var0, var1, var2, var3);
    }

    private static void awakenBase(VertexConsumer var0, Matrix4f var1, float var2, boolean var3) {
        float var4 = var2 - 17.0F;
        float var5 = var2 - 29.0F;
        IchigoFX.Ink var6 = DEVIL;
        Matrix4f var7 = new Matrix4f(var1).translate(0.0F, 0.076F, 0.0F);
        if (!var3) {
            IchigoFX.charge(var0, new Matrix4f(var1).translate(0.0F, 1.43F, -0.09F), SAW, var2, 17.0F, 2.64F);
            IchigoFX.aura(var0, var1, var6, var2, IchigoFX.sat(var2 / 9.0F) * IchigoFX.sat((40.0F - var2) / 9.0F), var4 >= 0.0F);
        }

        for (int var8 = 0; var8 < 4; var8++) {
            float var9 = IchigoFX.sat((var2 - (float)var8 * 0.46F) / 17.0F);
            float var10 = IchigoFX.sat((var4 - (float)var8 * 0.59F) / 9.0F);
            float var11 = IchigoFX.sat(var2 / 6.0F) * IchigoFX.sat((13.0F - var4) / 7.0F);
            float var12 = 0.24F + (float)var8 * 0.43F + 0.27F * IchigoFX.sin(var2 * 0.47F + (float)var8) + var10 * 0.38F;
            Matrix4f var13 = new Matrix4f(var1).translate(0.0F, var12, 0.0F).rotateZ(0.26F * IchigoFX.cos(var2 * 0.14F + (float)var8));
            float var14 = 1.83F - 1.41F * IchigoFX.ease(var9) + 1.63F * IchigoFX.ease(var10);
            if (!var3 || !(var14 < 0.87F)) {
                float var15 = (float)var8 * (float) Math.PI * 0.5F + var2 * 0.49F;
                IchigoFX.cut(var0, var13, var4 < 0.0F ? SAW : var6, var15 - 2.39F, var15, var14, 0.131F, var11 * 0.87F);
            }
        }

        IchigoFX.ring(var0, var7, SAW, var2 - 7.0F, 10.0F, 1.41F);
        if (!(var4 < 0.0F)) {
            IchigoFX.ring(var0, var7, var6, var4, 11.4F, 3.15F);
            if (!var3) {
                IchigoFX.spray(var0, new Matrix4f(var1).translate(0.0F, 1.34F, 0.0F), var6, var4, 1.84F, 33, 114);

                for (int var16 = -1; var16 <= 1; var16 += 2) {
                    IchigoFX.swing(
                        var0, new Matrix4f(var1).translate((float)var16 * 0.19F, -0.27F, 0.0F), var6, var4 - 6.0F, 0.37F * (float)var16, -var16, 1.88F, 0.32F
                    );
                }
            }

            if (!(var5 < 0.0F)) {
                IchigoFX.ring(var0, var7, var6, var5, 11.0F, 4.86F);
                rubble(var0, var7, var6, var5, 1.92F, 731, true);
                float var17 = IchigoFX.sat((11.0F - var5) / 6.0F);

                for (int var18 = 0; var18 < 34; var18++) {
                    float var19 = (float)var18 * 2.39996F;
                    float var20 = 1.17F + IchigoFX.ease(var5 / 7.0F) * (1.22F + IchigoFX.hash(var18 + 417) * 1.8F);
                    float var21 = var20 * IchigoFX.cos(var19);
                    float var22 = var20 * IchigoFX.sin(var19);
                    float var23 = (0.87F + IchigoFX.hash(var18 + 47) * 1.78F) * var17;
                    IchigoFX.line(var0, var1, var21, var23, var22, 0.49F * var21, var23, 0.49F * var22, 0.056F, 723220, var6.body(), var17);
                    IchigoFX.line(var0, var1, var21, var23, var22, 0.49F * var21, var23, 0.49F * var22, 0.026F, var6.glow(), var6.edge(), var17);
                }
            }
        }
    }

    public static void world(RenderLevelStageEvent var0, LivingEntity var1, int var2, String var3, float var4) {
        if (!Luffy.is(var2)) {
            world(var0, var1, var2, var3, var4, -1);
        }
    }

    public static void world(RenderLevelStageEvent var0, LivingEntity var1, int var2, String var3, float var4, int var5) {
        if (!Luffy.is(var2) && var0.getStage() == Stage.AFTER_PARTICLES && var1 != null && ready()) {
            styles.put(var1, var2);
            if (var3 != null && !var3.isEmpty() && !(var4 < 0.0F) && !var1.isInvisible() && !var1.isSpectator()) {
                boolean var6 = var3.equals("execution") && !dev.rev.denji.Strike.paints(var2);
                boolean var7 = var3.equals("awaken");
                boolean var8 = var2 == 3 && var3.startsWith("slash");
                if (var6 || var7 || var8) {
                    if (var6) {
                        FinaleFX.draw(var0, var1, var2, var4, var5, style(var2));
                    } else {
                        float var9 = var0.getPartialTick();
                        Vec3 var10 = var1.getPosition(var9);
                        if (!(var0.getCamera().getPosition().distanceToSqr(var10) > 5184.0)) {
                            float var11 = Mth.rotLerp(var9, var1.yBodyRotO, var1.yBodyRot);
                            Matrix4f var12 = relative(var0, var10).rotateY((float) Math.PI - var11 * (float) (Math.PI / 180.0));
                            boolean var13 = var1 == var0.getCamera().getEntity() && !var0.getCamera().isDetached();
                            VertexConsumer var14 = IchigoFX.Paint.WORLD.getBuffer(IchigoFX.Paint.PEN);
                            if (var2 == 3 && !var13) {
                                float var15 = Client.apexGrowth(var3, var4);
                                var12.scale(1.0F + 0.24F * var15, 1.0F + 0.37F * var15, 1.0F + 0.24F * var15);
                            }

                            if (var7) {
                                awaken(var14, var12, var4, var13);
                            } else if (!var13) {
                                int var18 = var3.charAt(var3.length() - 1) - '0';
                                float var16 = var4 - (float)(var18 <= 2 ? 4 : (var18 == 3 ? 7 : (var18 == 4 ? 5 : 9)));
                                int var17 = var18 == 2 ? -1 : 1;
                                IchigoFX.swing(
                                    var14,
                                    new Matrix4f(var12).translate(0.11F * (float)var17, -0.51F, 0.0F),
                                    DEVIL,
                                    (var16 - 0.86F) * 1.13F,
                                    var18 == 4 ? -1.27F : 0.21F * (float)var17,
                                    var17,
                                    1.84F,
                                    0.23F
                                );
                            }

                            IchigoFX.Paint.WORLD.endBatch(IchigoFX.Paint.PEN);
                        }
                    }
                }
            }
        }
    }

    public static void overlay(GuiGraphics var0, int var1, String var2, float var3, int var4, int var5, boolean var6) {
        if (var2 != null && (var2.equals("awaken") || var2.equals("execution") && !dev.rev.denji.Strike.paints(var1)) && !(var3 < 0.0F)) {
            float var7 = ((Double)Minecraft.getInstance().options.screenEffectScale().get()).floatValue();
            if (!(var7 <= 0.01F)) {
                boolean var8 = var2.equals("execution");
                IchigoFX.Ink var9 = style(var8 ? var1 : 3);
                float var10 = (float)var4 / (float)Math.max(1, var5);
                Matrix4f var11 = new Matrix4f(var0.pose().last().pose())
                    .translate(0.5F * (float)var4, 0.5F * (float)var5, 0.0F)
                    .scale((float)var5, (float)var5, 1.0F);
                VertexConsumer var12 = var0.bufferSource().getBuffer(IchigoFX.Paint.PEN);
                float var13;
                if (var8) {
                    int var14 = Finale.end(var1);
                    var13 = IchigoFX.pulse(var3 - (float)var14, 10.0F)
                        + 0.28F * IchigoFX.sat((var3 - (float)var14 + 7.0F) / 5.0F) * IchigoFX.sat(((float)var14 - var3) / 2.0F);
                    int[] var15 = Finale.beats(var1);

                    for (int var16 = 0; var16 < var15.length; var16++) {
                        float var17 = var3 - (float)var15[var16];
                        if (var16 + 1 < var15.length) {
                            var13 += 0.42F * IchigoFX.pulse(var17, 3.3F);
                        }

                        if (var6 && FinaleFX.blades(var1)) {
                            int var18 = (var16 & 1) == 0 ? 1 : -1;
                            float var19 = FinaleFX.angle(var1, var16);
                            IchigoFX.lens(var12, var11, var9, var17 * 1.34F, var19, var18, var7 * (var16 == var15.length - 1 ? 0.67F : 0.42F));
                            if ((var1 == 2 || var1 == 3 || IchigoFX.paired(var1)) && var16 == var15.length - 1) {
                                IchigoFX.lens(var12, var11, var9, var17 * 1.34F - 0.48F, -var19, -var18, var7 * 0.56F);
                            }
                        }
                    }
                } else {
                    var13 = 0.37F * IchigoFX.sat(var3 / 17.0F) * IchigoFX.sat((32.0F - var3) / 7.0F)
                        + 0.69F * IchigoFX.pulse(var3 - 17.0F, 8.0F)
                        + 0.89F * IchigoFX.pulse(var3 - 29.0F, 10.0F);
                }

                var13 = IchigoFX.sat(var13) * var7;
                if (var13 > 0.015F) {
                    for (int var23 = 0; var23 < 112; var23++) {
                        float var24 = (float) (Math.PI * 2) * ((float)var23 + IchigoFX.hash(var23 + 913) * 0.81F) / 112.0F;
                        float var25 = IchigoFX.cos(var24);
                        float var26 = IchigoFX.sin(var24);
                        float var27 = 0.51F / Math.max(Math.abs(var25) / var10, Math.abs(var26));
                        float var28 = (var3 * 0.131F + IchigoFX.hash(var23 + 336)) % 1.0F;
                        float var20 = var27 * (0.15F + IchigoFX.hash(var23 + 971) * 0.37F) * (1.0F - 0.72F * var28);
                        float var21 = 0.0019F + 0.009F * IchigoFX.hash(var23 + 167);
                        IchigoFX.line(
                            var12, var11, var25 * var27, var26 * var27, 0.0F, var25 * var20, var26 * var20, 0.0F, var21 * 1.71F, 723220, var9.body(), var13
                        );
                        IchigoFX.line(
                            var12,
                            var11,
                            var25 * var27,
                            var26 * var27,
                            0.0F,
                            var25 * var20 * 0.95F,
                            var26 * var20 * 0.95F,
                            0.0F,
                            var21,
                            var9.glow(),
                            var9.edge(),
                            var13 * 0.98F
                        );
                    }
                }

                var0.flush();
            }
        }
    }

    private static record Strike(Vec3 origin, Vec3 axis, Vec3 ground, long tick, int strength, int seed, int form, float scale) {
    }
}
