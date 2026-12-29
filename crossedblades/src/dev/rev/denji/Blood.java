package dev.rev.denji;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
    modid = "denji",
    value = {Dist.CLIENT}
)
public final class Blood {
    private static final int DARK = 4328220;
    private static final int RED = 10030112;
    private static final int SCARLET = 14689832;
    private static final int SHINE = 16747634;
    private static final int INK = 1904672;
    private static final int GOLD = 16747128;
    private static final int WHITE = 16775384;
    private static final int ORANGE = 16734233;
    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
    private static final double TAU = Math.PI * 2;
    private static final ArrayDeque<Blood.Drop> drops = new ArrayDeque<>();
    private static final ArrayDeque<Blood.Mark> marks = new ArrayDeque<>();
    private static ClientLevel world;
    private static int tick;

    private Blood() {
    }

    static void clear() {
        drops.clear();
        marks.clear();
        world = null;
        tick = 0;
    }

    private static boolean ready() {
        ClientLevel var0 = Minecraft.getInstance().level;
        if (world != var0) {
            clear();
            world = var0;
        }

        return world != null;
    }

    static void burst(Vec3 var0, Vec3 var1, int var2, int var3) {
        if (ready() && Double.isFinite(var0.lengthSqr() + var1.lengthSqr())) {
            Minecraft var4 = Minecraft.getInstance();
            if (var4.player != null && !(var4.gameRenderer.getMainCamera().getPosition().distanceToSqr(var0) > 2304.0)) {
                ParticleStatus var5 = (ParticleStatus)var4.options.particles().get();
                boolean var6 = var5 == ParticleStatus.MINIMAL;
                boolean var7 = var2 == 5;
                boolean var8 = var2 == 4;

                double var9 = switch (var2) {
                    case 2 -> 1.18;
                    case 3 -> 1.45;
                    case 4 -> 0.72;
                    case 5 -> 1.12;
                    default -> 0.9;
                };

                int var11 = switch (var2) {
                    case 2 -> 22;
                    case 3 -> 31;
                    case 4 -> 14;
                    case 5 -> 16;
                    default -> 14;
                };
                if (var6) {
                    var11 = 3;
                } else if (var5 == ParticleStatus.DECREASED) {
                    var11 /= 2;
                }

                Vec3 var12 = var1.normalize();
                if (var12.lengthSqr() < 0.01) {
                    var12 = new Vec3(0.0, 0.0, 1.0);
                }

                Vec3 var13 = var12.cross(Math.abs(var12.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : UP).normalize();
                Vec3 var14 = var13.cross(var12);
                Random var15 = new Random((long)var3);
                double var16 = (double)(var15.nextBoolean() ? 1 : -1) * (0.36 + var15.nextDouble() * 0.49);

                for (int var18 = 0; var18 < var11; var18++) {
                    boolean var19 = var7 || !var8 && var18 % 5 == 4;
                    double var20 = (double)var18 * 2.39996 + var15.nextDouble() * 0.3;
                    if (!var7 && !var8 && var18 % 3 != 0) {
                        var20 = var16 + (double)(var18 % 2) * Math.PI + var15.nextGaussian() * 0.22;
                    }

                    double var22 = 0.06 + var15.nextDouble() * 0.24;
                    double var24 = var8 ? 0.095 : var15.nextDouble() * 0.21 + 0.048;
                    Vec3 var26 = var12.scale(var18 % 6 == 0 ? -var24 * 0.63 : var24)
                        .add(var13.scale(Math.cos(var20) * var22))
                        .add(var14.scale(Math.sin(var20) * var22))
                        .add(0.0, var8 ? 0.085 : 0.045 + var15.nextDouble() * 0.105, 0.0)
                        .scale((var19 ? 1.4 : 1.0) * Math.sqrt(var9));
                    double var27 = (var19 ? 0.009 + var15.nextDouble() * 0.011 : (var18 % 4 == 0 ? 0.037 : 0.011) + 0.017 * var15.nextDouble())
                        * Math.sqrt(var9);
                    if (drops.size() >= 155) {
                        drops.removeFirst();
                    }

                    drops.addLast(new Blood.Drop(var0, var26, var27, var15.nextInt(), var19, !var6 && !var19 && var18 % 3 != 2));
                }
            }
        }
    }

    static void tick() {
        if (ready()) {
            tick++;
            marks.removeIf(var0x -> tick - var0x.born >= 140 || world.getBlockState(var0x.block) != var0x.support);
            if (Minecraft.getInstance().player != null) {
                Iterator var0 = drops.iterator();

                while (var0.hasNext()) {
                    Blood.Drop var1 = (Blood.Drop)var0.next();
                    if (++var1.age > (var1.spark ? 11 : 28)) {
                        var0.remove();
                    } else {
                        Vec3 var2 = var1.position.add(var1.velocity);
                        BlockHitResult var3 = world.clip(new ClipContext(var1.position, var2, Block.COLLIDER, Fluid.ANY, Minecraft.getInstance().player));
                        if (var3.getType() == Type.BLOCK) {
                            if (var1.stain && !var3.isInside()) {
                                stamp(var3, var1);
                            }

                            var0.remove();
                        } else {
                            var1.before = var1.position;
                            var1.position = var2;
                            var1.velocity = var1.velocity.scale(var1.spark ? 0.885 : 0.943).add(0.0, var1.spark ? -0.015 : -0.036, 0.0);
                        }
                    }
                }
            }
        }
    }

    private static void stamp(BlockHitResult var0, Blood.Drop var1) {
        BlockPos var2 = var0.getBlockPos();
        BlockState var3 = world.getBlockState(var2);
        if (var3.getRenderShape() == RenderShape.MODEL && var3.getFluidState().isEmpty()) {
            Vec3 var4 = Vec3.atLowerCornerOf(var0.getDirection().getNormal());
            Vec3 var5 = var0.getLocation();
            Vec3 var6 = var1.velocity.subtract(var4.scale(var1.velocity.dot(var4)));
            if (var4.y == 0.0) {
                var6 = var6.scale(0.43).add(0.0, -0.16, 0.0);
            }

            if (var6.lengthSqr() < 1.0E-6) {
                var6 = new Vec3(1.0, 0.0, 0.0);
            }

            for (AABB var8 : var3.getCollisionShape(world, var2).toAabbs()) {
                AABB var9 = var8.move(var2);
                if (var9.contains(var5.subtract(var4.scale(5.0E-4))) && !var9.contains(var5.add(var4.scale(5.0E-4)))) {
                    Vec3 var10 = var6.normalize();
                    Vec3 var11 = var4.cross(var10);
                    Random var12 = new Random((long)var1.seed);
                    double var13 = var1.size * (1.5 + var12.nextDouble());
                    double var15 = var13 * (1.08 + var12.nextDouble() * 0.88);
                    ArrayList<Vec3> var17 = new ArrayList<>();
                    ArrayList<Integer> var18 = new ArrayList<>();

                    for (int var19 = 0; var19 < (var1.size > 0.025 ? 6 : 3); var19++) {
                        int var20 = var19 == 0 ? 12 : 6;
                        double var21 = var19 == 0 ? var15 : (var19 == 1 ? var15 * 0.8 : var13 * (0.16 + var12.nextDouble() * 0.28));
                        double var23 = var19 == 0 ? var13 : (var19 == 1 ? var13 * 0.16 : var21 * 0.77);
                        double var25 = var19 == 0 ? 0.0 : (var19 == 1 ? var15 * 1.2 : var15 * (var12.nextDouble() * 3.9 - 1.65));
                        double var27 = var19 <= 1 ? 0.0 : var13 * (var12.nextDouble() * 4.7 - 2.35);
                        Vec3 var29 = var5.add(var10.scale(var25)).add(var11.scale(var27));
                        Vec3[] var30 = new Vec3[var20];

                        for (int var31 = 0; var31 < var20; var31++) {
                            double var32 = (double)var31 * (Math.PI * 2) / (double)var20;
                            double var34 = var19 == 0 ? 0.7 + var12.nextDouble() * 0.61 : 1.0;
                            var30[var31] = var29.add(var10.scale(var21 * Math.cos(var32) * var34))
                                .add(var11.scale(var23 * Math.sin(var32) * var34));
                        }

                        for (int var37 = 0; var37 < var20; var37 += 2) {
                            var17.add(var29);
                            var17.add(var30[var37]);
                            var17.add(var30[var37 + 1]);
                            var17.add(var30[(var37 + 2) % var20]);
                            var18.add(var19 == 0 ? 10030112 : 4328220);
                        }
                    }

                    Vec3 var36 = var4.scale(0.003);
                    var17.replaceAll(
                        var2x -> new Vec3(
                                    Mth.clamp(var2x.x, var9.minX, var9.maxX),
                                    Mth.clamp(var2x.y, var9.minY, var9.maxY),
                                    Mth.clamp(var2x.z, var9.minZ, var9.maxZ)
                                )
                                .add(var36)
                    );
                    if (marks.size() >= 96) {
                        marks.removeFirst();
                    }

                    marks.addLast(new Blood.Mark(var2, var3, tick, var17.toArray(Vec3[]::new), var18.stream().mapToInt(var0x -> var0x).toArray()));
                    break;
                }
            }
        }
    }

    private static void drawDrop(Blood.Pen var0, Blood.Drop var1, float var2) {
        Vec3 var3 = var1.before.lerp(var1.position, (double)var2);
        Vec3 var4 = var3.subtract(var0.eye);
        if (!(var4.lengthSqr() < 0.05) && !(var4.lengthSqr() > 2304.0)) {
            double var5 = Mth.clamp((double)((float)((var1.spark ? 11 : 28) - var1.age + 1) - var2) * 0.25, 0.0, 1.0);
            Vec3 var7 = var1.position.subtract(var1.before).normalize();
            if (var7.lengthSqr() < 0.001) {
                var7 = var1.velocity.normalize();
            }

            Vec3 var8 = var7.cross(var4).normalize();
            if (var8.lengthSqr() < 0.01) {
                var8 = var0.right;
            }

            double var9 = var1.size * var5;
            double var11 = Math.min(var1.spark ? 0.46 : 0.42, var1.velocity.length() * (var1.spark ? 1.45 : 0.88)) + var9;
            Vec3 var13 = var3.subtract(var7.scale(var11));
            Vec3 var14 = var3.add(var7.scale(var9));
            if (var1.spark) {
                var0.knife(var13, var14, var8.scale(var9 * 1.7), 0.76, 16734233, 16747128, var5 * 0.8);
                var0.knife(var13.lerp(var14, 0.16), var14, var8.scale(var9 * 0.63), 0.81, 16747128, 16775384, var5);
            } else {
                Vec3 var15 = var3.subtract(var7.scale(var9 * 0.65));
                Vec3 var16 = var8.scale(var9);
                var0.point(var13, 4328220, var5);
                var0.point(var15.add(var16), 4328220, var5);
                var0.point(var14, 10030112, var5);
                var0.point(var15.subtract(var16), 4328220, var5);
                var0.knife(var13.lerp(var15, 0.14), var3.add(var7.scale(var9 * 0.61)), var16.scale(0.69), 0.82, 10030112, 14689832, var5);
                if (var1.size > 0.024) {
                    var0.knife(
                        var15.add(var16.scale(0.42)).subtract(var7.scale(var9)),
                        var3.add(var16.scale(0.4)),
                        var16.scale(0.15),
                        0.72,
                        14689832,
                        16747634,
                        var5
                    );
                }

                if (var1.age < 6 && var1.size > 0.024) {
                    Vec3 var17 = var13.subtract(var7.scale(0.24)).add(0.0, (double)var1.age * 0.012, 0.0);
                    var0.knife(var17, var13.add(var7.scale(0.08)), var16.scale(0.22), 0.7, 10030112, 14689832, (double)(6 - var1.age) * 0.14);
                }
            }
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent var0) {
        if (var0.getStage() == Stage.AFTER_PARTICLES && ready() && (!drops.isEmpty() || !marks.isEmpty())) {
            Camera var1 = var0.getCamera();
            Blood.Pen var2 = new Blood.Pen(
                Blood.Ink.BUFFER.getBuffer(Blood.Ink.PASS),
                var0.getPoseStack().last().pose(),
                var1.getPosition(),
                new Vec3(var1.getLeftVector()).reverse(),
                new Vec3(var1.getUpVector())
            );
            float var3 = var0.getPartialTick();

            for (Blood.Mark var5 : marks) {
                if (!(var2.eye.distanceToSqr(var5.points[0]) > 1156.0)) {
                    double var6 = 0.91 * (double)Mth.clamp(((float)(140 - tick + var5.born) - var3) / 38.0F, 0.0F, 1.0F);

                    for (int var8 = 0; var8 < var5.points.length; var8++) {
                        var2.point(var5.points[var8], (var8 & 3) == 0 ? var5.colors[var8 / 4] : 4328220, var6);
                    }
                }
            }

            for (Blood.Drop var10 : drops) {
                drawDrop(var2, var10, var3);
            }

            Blood.Ink.BUFFER.endBatch(Blood.Ink.PASS);
        }
    }

    private static final class Drop {
        Vec3 before;
        Vec3 position;
        Vec3 velocity;
        final double size;
        final boolean spark;
        final boolean stain;
        final int seed;
        int age;

        Drop(Vec3 var1, Vec3 var2, double var3, int var5, boolean var6, boolean var7) {
            this.before = this.position = var1;
            this.velocity = var2;
            this.size = var3;
            this.seed = var5;
            this.spark = var6;
            this.stain = var7;
        }
    }

    private abstract static class Ink extends RenderType {
        static final RenderType PASS = create(
            "denji_spatter",
            DefaultVertexFormat.POSITION_COLOR,
            Mode.QUADS,
            262144,
            false,
            false,
            CompositeState.builder()
                .setShaderState(POSITION_COLOR_SHADER)
                .setCullState(NO_CULL)
                .setWriteMaskState(COLOR_WRITE)
                .setDepthTestState(LEQUAL_DEPTH_TEST)
                .setOutputState(PARTICLES_TARGET)
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                .createCompositeState(false)
        );
        static final BufferSource BUFFER = MultiBufferSource.immediate(new BufferBuilder(262144));

        Ink() {
            super("denji_spatter", DefaultVertexFormat.POSITION_COLOR, Mode.QUADS, 262144, false, false, () -> {
            }, () -> {
            });
        }
    }

    private static record Mark(BlockPos block, BlockState support, int born, Vec3[] points, int[] colors) {
    }

    private static record Pen(VertexConsumer v, Matrix4f view, Vec3 eye, Vec3 right, Vec3 up) {
        void point(Vec3 var1, int var2, double var3) {
            this.v
                .vertex(
                    this.view,
                    (float)(var1.x - this.eye.x),
                    (float)(var1.y - this.eye.y),
                    (float)(var1.z - this.eye.z)
                )
                .color(var2 >> 16 & 0xFF, var2 >> 8 & 0xFF, var2 & 0xFF, (int)(255.0 * Mth.clamp(var3, 0.0, 1.0)))
                .endVertex();
        }

        void knife(Vec3 var1, Vec3 var2, Vec3 var3, double var4, int var6, int var7, double var8) {
            Vec3 var10 = var1.lerp(var2, var4);
            this.point(var1, var6, var8);
            this.point(var10.add(var3), var6, var8);
            this.point(var2, var7, var8);
            this.point(var10.subtract(var3), var6, var8);
        }

        Vec3 radial(double var1) {
            return this.right.scale(Math.cos(var1)).add(this.up.scale(Math.sin(var1)));
        }
    }
}
