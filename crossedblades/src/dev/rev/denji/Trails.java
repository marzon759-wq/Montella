package dev.rev.denji;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.util.RenderUtils;

final class Trails {
    boolean enabled;
    boolean echo;
    private int form;
    private Vec3 position;
    private float yaw;
    private final ArrayDeque<Trails.Sample> frames = new ArrayDeque<>();
    private Trails.Sample current;
    private static final float RAD = (float) (Math.PI / 180.0);
    private static final int[] MAIN = new int[]{19, 23, 24, 25, 25, 25, 25, 0, 23, 25, 24, 24, 25, 25};
    private final List<ArrayDeque<Trails.Edge>> blades = List.of(
        new ArrayDeque<>(), new ArrayDeque<>(), new ArrayDeque<>(), new ArrayDeque<>(), new ArrayDeque<>()
    );
    private final Matrix4f inverse = new Matrix4f();
    private float now;
    private String last = "";
    private boolean deflect;
    private boolean evade;
    private boolean heavy;
    private boolean running;
    private final SwordStroke[] steel = new SwordStroke[]{new SwordStroke(), new SwordStroke()};
    private float attackAge = -1.0F;
    private Vec3 actorAt = Vec3.ZERO;
    private float actorYaw;

    Trails() {
    }

    private static int color(int var0) {
        return var0 >= 11 ? Ichigo.color(var0) : (var0 == 3 ? 16721460 : 16737827);
    }

    private static int fade(int var0, float var1) {
        return (int)((float)(var0 >> 16 & 0xFF) * var1) << 16 | (int)((float)(var0 >> 8 & 0xFF) * var1) << 8 | (int)((float)(var0 & 0xFF) * var1);
    }

    private void startFrame(LivingEntity var1, String var2, float var3) {
        this.current = null;
        this.echo = false;
        boolean var4 = var1 != null
            && !Strike.paints(this.form)
            && (var2.equals("dash") || var2.startsWith("dodge_") || var2.equals("execution") || var2.equals("lunge"));
        if (!var4 || !var2.equals(this.last) || var3 < this.now - 0.1F || (double)(var3 - this.now) > 2.1) {
            this.frames.clear();
        }

        if (var4) {
            float var5 = Mth.clamp(var3 - (float)var1.tickCount, 0.0F, 1.0F);
            this.position = var1.getPosition(var5);
            this.yaw = (
                    180.0F - (var2.startsWith("dodge_") ? Mth.rotLerp(var5, var1.yHeadRotO, var1.yHeadRot) : Mth.rotLerp(var5, var1.yBodyRotO, var1.yBodyRot))
                )
                * (float) (Math.PI / 180.0);

            while (!this.frames.isEmpty() && var3 - this.frames.peekFirst().time >= 5.1F) {
                this.frames.removeFirst();
            }

            if (this.frames.isEmpty() || !(var3 - this.frames.peekLast().time < 1.19F)) {
                this.echo = true;
                this.current = new Trails.Sample(var3, this.yaw, this.position);
            }
        }
    }

    void collectPose(PoseStack var1, GeoBone var2) {
        if (this.echo && this.current != null && !var2.isHidden() && this.current.count < 10080) {
            var1.pushPose();
            RenderUtils.prepMatrixForBone(var1, var2);
            Vector3f var3 = new Vector3f();
            Matrix4f var4 = new Matrix4f();

            for (GeoCube var6 : var2.getCubes()) {
                Vec3 var7 = var6.size();
                if (!(var7.x * var7.y + var7.y * var7.z + var7.x * var7.z < (this.form == 3 ? 9.0 : 4.5))) {
                    if (this.current.count >= 10080) {
                        break;
                    }

                    var1.pushPose();
                    RenderUtils.translateToPivotPoint(var1, var6);
                    RenderUtils.rotateMatrixAroundCube(var1, var6);
                    RenderUtils.translateAwayFromPivotPoint(var1, var6);
                    var4.set(this.inverse).mul(var1.last().pose());

                    for (GeoQuad var11 : var6.quads()) {
                        if (var11 != null && var11.vertices().length == 4) {
                            for (GeoVertex var15 : var11.vertices()) {
                                this.current.push(var4.transformPosition(var15.position(), var3));
                            }
                        }
                    }

                    var1.popPose();
                }
            }

            var1.popPose();
        }
    }

    private void drawEcho(PoseStack var1, MultiBufferSource var2) {
        if (this.current != null && this.current.count > 0) {
            this.frames.addLast(this.current);

            while (this.frames.size() > 4) {
                this.frames.removeFirst();
            }

            this.current = null;
        }

        if (!this.frames.isEmpty()) {
            VertexConsumer var3 = null;
            Matrix4f var4 = new Matrix4f();

            for (Trails.Sample var6 : this.frames) {
                float var7 = this.now - var6.time;
                Vec3 var8 = var6.at.subtract(this.position);
                if (!(var7 < 0.54F) && !(var7 >= 5.1F) && !(var8.lengthSqr() < 0.075) && !(var8.lengthSqr() > 42.0)) {
                    if (var3 == null) {
                        var3 = var2.getBuffer(Trails.Brush.PASS);
                    }

                    var4.set(var1.last().pose())
                        .rotateY(-this.yaw)
                        .translate((float)var8.x, (float)var8.y, (float)var8.z)
                        .rotateY(var6.yaw);
                    int var9 = color(this.form);
                    float var10 = (1.0F - var7 / 5.1F) * 0.29F;
                    if (var6.count % 12 == 0) {
                        for (int var11 = 0; var11 < var6.count; var11 += 3) {
                            float var12 = var6.coords[var11 + 1];
                            float var13 = 0.7F + 0.3F * Mth.sin(18.0F * var12 + var7 * 1.63F);
                            int var14 = fade(var9, var13);
                            var3.vertex(var4, var6.coords[var11], var12, var6.coords[var11 + 2])
                                .color(var14 >> 16 & 0xFF, var14 >> 8 & 0xFF, var14 & 0xFF, (int)(var10 * 255.0F))
                                .endVertex();
                        }
                    }
                }
            }
        }
    }

    void begin(PoseStack var1, String var2, float var3) {
        this.begin(var1, var2, var3, 2, null);
    }

    void begin(PoseStack var1, String var2, float var3, int var4) {
        this.begin(var1, var2, var3, var4, null);
    }

    void begin(PoseStack var1, String var2, float var3, int var4, LivingEntity var5) {
        this.begin(var1, var2, var3, var4, var5, -1.0F);
    }

    void begin(PoseStack var1, String var2, float var3, int var4, LivingEntity var5, float var6) {
        if (var4 >= 11) {
            if (this.form != var4 || !this.last.equals(var2) || var3 - this.now > 1.68F || var3 < this.now - 0.1F || var6 < this.attackAge - 0.6F) {
                for (SwordStroke var10 : this.steel) {
                    var10.clear();
                }
            }

            this.attackAge = var6;
            this.running = var2.isEmpty() && var5 != null && var5.isSprinting();
            if (var5 != null) {
                float var11 = Mth.clamp(var3 - (float)var5.tickCount, 0.0F, 1.0F);
                this.actorAt = var5.getPosition(var11);
                boolean var14 = var2.startsWith("dodge_") && var5 instanceof Player;
                this.actorYaw = (180.0F - (var14 ? Mth.rotLerp(var11, var5.yHeadRotO, var5.yHeadRot) : Mth.rotLerp(var11, var5.yBodyRotO, var5.yBodyRot)))
                    * (float) (Math.PI / 180.0);
            } else {
                this.actorAt = Vec3.ZERO;
                this.actorYaw = 0.0F;
            }
        }

        if (this.form != var4) {
            for (ArrayDeque var15 : this.blades) {
                var15.clear();
            }

            this.frames.clear();
        }

        this.form = var4;
        if (var5 != null) {
            CombatFX.remember(var5, var4);
        }

        boolean var10001;
        label223: {
            this.startFrame(var5, var2, var3);
            this.deflect = var2.equals("parry") || var2.equals("counter");
            this.evade = var2.startsWith("dodge_");
            this.heavy = var4 >= 11 && (var2.equals("slash5") || var2.equals("signature") || var2.equals("cross"))
                || var2.equals("smash")
                || var2.equals("execution")
                || var2.equals("ultimate");
            if ((var4 < 11 || !this.running) && !this.evade && !this.deflect && !this.heavy && !Release.is(var2)) {
                switch (var2) {
                    case "slash1":
                    case "slash2":
                    case "slash3":
                    case "slash4":
                    case "slash5":
                    case "rip":
                    case "hook":
                    case "dash":
                    case "cyclone":
                    case "dive":
                    case "transform":
                    case "awaken":
                    case "flurry":
                    case "lunge":
                    case "wave":
                    case "cross":
                    case "shift":
                        break;
                    default:
                        var10001 = false;
                        break label223;
                }
            }

            var10001 = true;
        }

        this.enabled = var10001;
        if (!this.last.equals(var2) || (double)(var3 - this.now) > 2.1 || var3 < this.now - 0.1F) {
            for (ArrayDeque var17 : this.blades) {
                var17.clear();
            }
        }

        this.last = var2;
        this.now = var3;
        if (this.enabled || this.echo) {
            this.inverse.set(var1.last().pose()).invert();
        }
    }

    void collect(PoseStack var1, GeoBone var2) {
        String var3 = var2.getName();

        int var4 = switch (var3) {
            case "rightSaw", "sword" -> 0;
            case "leftSaw", "offSword" -> 1;
            case "extraRightSaw" -> 3;
            case "extraLeftSaw" -> 4;
            default -> 2;
        };
        boolean var5 = var3.equals("sword") || var3.equals("offSword");
        if (!var5
            || !var2.getCubes().isEmpty()
                && this.form >= 11
                && (this.form <= 24 || Sung.canTrail(this.form))
                && this.form != 18
                && this.form != 48
                && this.form != 49
                && (var4 != 1 || IchigoFX.paired(this.form))) {
            ArrayDeque var11 = this.blades.get(var4);
            if (var11.isEmpty() || !(this.now - ((Trails.Edge)var11.getLast()).time < 0.105F)) {
                var1.pushPose();
                RenderUtils.prepMatrixForBone(var1, var2);
                Matrix4f var7 = new Matrix4f(this.inverse).mul(var1.last().pose());
                var1.popPose();
                Vector3f var8 = new Vector3f(var2.getPivotX() / 16.0F, var2.getPivotY() / 16.0F, var2.getPivotZ() / 16.0F);
                Vector3f var9 = new Vector3f(var8);
                if (var5) {
                    float var10 = (float)(Sung.canTrail(this.form) ? Sung.length(this.form) : (var4 == 0 ? MAIN[this.form - 11] : 13)) / 16.0F;
                    var8.z -= var10;
                    float var10002;
                    if (var4 == 1) {
                        var10002 = 0.035F;
                    } else {
                        switch (this.form) {
                            case 11:
                                var10002 = 0.0F;
                                break;
                            case 12:
                            case 14:
                            case 15:
                            case 16:
                            case 17:
                            case 18:
                            case 19:
                            case 20:
                            default:
                                var10002 = 0.025F;
                                break;
                            case 13:
                            case 21:
                            case 22:
                                var10002 = 0.0625F;
                                break;
                            case 23:
                            case 24:
                                var10002 = 0.009F;
                        }
                    }

                    var8.y += var10002;
                } else if (var4 == 2) {
                    var8.z -= 0.865F;
                    var9.z -= 0.43F;
                } else {
                    var8.y -= var4 >= 3 ? 0.771F : 0.85F;
                    var9.y -= 0.39F;
                }

                var7.transformPosition(var8);
                var7.transformPosition(var9);
                if (var8.isFinite() && var9.isFinite() && !(var8.lengthSquared() > 25.0F)) {
                    if (var5) {
                        if (var8.distanceSquared(var9) < 0.008F) {
                            this.steel[var4].clear();
                        } else {
                            this.steel[var4].sample(this.now, this.actorAt, this.actorYaw, var8, var9, this.last, this.attackAge, var4 == 1, this.form);
                        }
                    } else {
                        while (!var11.isEmpty() && (this.now - ((Trails.Edge)var11.getFirst()).time > 2.48F || var11.size() >= 22)) {
                            var11.removeFirst();
                        }

                        var11.addLast(new Trails.Edge(this.now, var8, var9));
                    }
                }
            }
        }
    }

    void finish(PoseStack var1, MultiBufferSource var2) {
        this.drawEcho(var1, var2);
        if (this.enabled) {
            Matrix4f var3 = var1.last().pose();
            if (this.form >= 11) {
                if (this.form != 18 && this.form != 48 && this.form != 49) {
                    VertexConsumer var19 = var2.getBuffer(Trails.Brush.PASS);
                    this.steel[0]
                        .draw(var19, var3, this.now, this.actorAt, this.actorYaw, this.form, false, this.heavy, this.deflect, this.evade, this.running);
                    if (IchigoFX.paired(this.form)) {
                        this.steel[1]
                            .draw(var19, var3, this.now, this.actorAt, this.actorYaw, this.form, true, this.heavy, this.deflect, this.evade, this.running);
                    }
                }
            } else {
                VertexConsumer var4 = null;
                float var5 = this.evade ? 1.61F : 2.45F;
                int var6 = this.deflect ? 3753562 : (this.evade ? 2561831 : (this.heavy ? 7407637 : 12129037));
                if (!this.deflect && this.form >= 11) {
                    var6 = fade(color(this.form), 0.32F);
                } else if (!this.deflect && this.form == 3) {
                    var6 = 3344148;
                }

                int var7 = this.deflect ? 14477567 : color(this.form);
                int var8 = this.deflect ? 16777215 : (this.form >= 11 ? 15989759 : (this.form == 3 ? 16748680 : 16777215));

                for (int var9 = 0; var9 < this.blades.size(); var9++) {
                    Trails.Edge var10 = null;

                    for (Trails.Edge var12 : this.blades.get(var9)) {
                        Trails.Edge var13 = var10;
                        var10 = var12;
                        if (var13 != null && !(this.now - var12.time > var5)) {
                            float var14 = var13.tip.distance(var12.tip);
                            if (!(var14 > (this.form >= 11 ? 2.96F : 2.08F)) && !((double)var14 < 0.004)) {
                                float var15 = var14 / Math.max(0.07F, var12.time - var13.time);
                                float var16 = Mth.clamp((var15 - 0.048F) * 3.4F, 0.0F, 1.0F) * (var9 == 2 ? 0.58F : 1.0F);
                                if (!(var16 < 0.03F)) {
                                    if (var4 == null) {
                                        var4 = var2.getBuffer(Trails.Brush.PASS);
                                    }

                                    var16 *= this.evade ? 0.66F : 1.0F;
                                    float var17 = var16 * Mth.clamp(1.0F - (this.now - var13.time) / var5, 0.0F, 1.0F);
                                    float var18 = var16 * Mth.clamp(1.0F - (this.now - var12.time) / var5, 0.0F, 1.0F);
                                    band(var4, var3, var13, var12, 0.0F, 1.0F, var6, var17 * 0.46F, var18 * 0.46F, 0.03F);
                                    band(var4, var3, var13, var12, 0.015F, this.heavy ? 0.48F : 0.31F, var7, var17 * 0.73F, var18 * 0.73F, 0.09F);
                                    band(var4, var3, var13, var12, 0.0F, this.deflect ? 0.122F : 0.065F, var8, var17, var18, 0.83F);
                                    if (this.heavy || this.form >= 11 || this.form == 3) {
                                        band(var4, var3, var13, var12, -0.08F, -0.049F, var7, var17 * 0.94F, var18 * 0.94F, 0.91F);
                                    }

                                    band(
                                        var4,
                                        var3,
                                        var13,
                                        var12,
                                        0.43F,
                                        0.466F,
                                        this.deflect ? 15266047 : (this.form >= 11 ? var7 : 15219232),
                                        var17 * 0.68F,
                                        var18 * 0.68F,
                                        0.75F
                                    );
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static void band(
        VertexConsumer var0, Matrix4f var1, Trails.Edge var2, Trails.Edge var3, float var4, float var5, int var6, float var7, float var8, float var9
    ) {
        pt(var0, var1, var2, var4, var6, var7);
        pt(var0, var1, var2, var5, var6, var7 * var9);
        pt(var0, var1, var3, var5, var6, var8 * var9);
        pt(var0, var1, var3, var4, var6, var8);
    }

    private static void pt(VertexConsumer var0, Matrix4f var1, Trails.Edge var2, float var3, int var4, float var5) {
        Vector3f var6 = var2.tip;
        Vector3f var7 = var2.heel;
        var0.vertex(var1, Mth.lerp(var3, var6.x, var7.x), Mth.lerp(var3, var6.y, var7.y), Mth.lerp(var3, var6.z, var7.z))
            .color(var4 >> 16 & 0xFF, var4 >> 8 & 0xFF, var4 & 0xFF, (int)(var5 * 255.0F))
            .endVertex();
    }

    private static final class Brush extends RenderType {
        static final RenderType PASS = create(
            "denji_teeth",
            DefaultVertexFormat.POSITION_COLOR,
            Mode.QUADS,
            16384,
            false,
            false,
            CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setWriteMaskState(COLOR_WRITE).setCullState(NO_CULL).createCompositeState(false)
        );

        Brush() {
            super("denji_teeth", DefaultVertexFormat.POSITION_COLOR, Mode.QUADS, 16384, false, false, () -> {
            }, () -> {
            });
        }
    }

    private static record Edge(float time, Vector3f tip, Vector3f heel) {
    }

    private static final class Sample {
        final float time;
        final float yaw;
        final Vec3 at;
        float[] coords = new float[4096];
        int count;

        Sample(float var1, float var2, Vec3 var3) {
            this.time = var1;
            this.yaw = var2;
            this.at = var3;
        }

        void push(Vector3f var1) {
            if (this.count + 3 > this.coords.length) {
                this.coords = Arrays.copyOf(this.coords, this.coords.length * 2);
            }

            this.coords[this.count++] = var1.x;
            this.coords[this.count++] = var1.y;
            this.coords[this.count++] = var1.z;
        }
    }
}
