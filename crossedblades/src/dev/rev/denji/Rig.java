package dev.rev.denji;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.core.animation.AnimationController.State;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;
import software.bernie.geckolib.util.RenderUtils;

final class Rig implements GeoAnimatable {
    static final ResourceLocation APEX_MESH = Denji.id("geo/apex.geo.json");
    static final ResourceLocation APEX_SKIN = Denji.id("textures/entity/apex.png");
    static final ResourceLocation APEX_ANIMS = Denji.id("animations/apex.animation.json");
    static final ResourceLocation BLADE_SKIN = Denji.id("textures/entity/ichigo.png");
    static final Map<Integer, Rig.Renderer> RENDERERS = new HashMap<>();
    final int style;
    boolean preview;
    final ResourceLocation mesh;
    final Rig.Renderer renderer;
    final ResourceLocation animations;
    final ResourceLocation weaponSkin;
    final String prefix;
    static final ResourceLocation CINEMA = Denji.id("animations/cinema.animation.json");
    static final ResourceLocation CINEMA_RIGHT = Denji.id("animations/cinema_right.animation.json");
    static final ResourceLocation MESH = Denji.id("geo/denji.geo.json");
    static final ResourceLocation SKIN = Denji.id("textures/entity/denji.png");
    static final ResourceLocation ANIMS = Denji.id("animations/denji.animation.json");
    static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this, false);
    String clip = "idle";
    float time;
    float age;
    float pitch;
    float yaw;
    float strideTick = -1.0F;
    double stride;
    double lastX;
    double lastZ;
    boolean trackingRun;
    final Trails trails = new Trails();
    static final ResourceLocation[] SKINS = new ResourceLocation[]{
        SKIN, Denji.id("textures/entity/denji_blood1.png"), Denji.id("textures/entity/denji_blood2.png"), Denji.id("textures/entity/denji_blood3.png")
    };
    ResourceLocation texture = SKIN;
    boolean wasAir;
    int landTick = -100;
    int flinchTick = -100;
    int prevHurt;
    int airTicks;
    boolean active;
    int form;
    final PoseStack[] grips = new PoseStack[2];
    boolean held;
    private int thrown = -100;
    private int blows;
    float gone;
    private static final ResourceLocation NOISE = new ResourceLocation("denji", "textures/fx/garou_noise.png");
    private static final ResourceLocation COSMOS = new ResourceLocation("denji", "textures/fx/garou_cosmos.png");
    private static final ResourceLocation GALAXY = new ResourceLocation("denji", "textures/fx/garou_skin.png");
    private int wall = -100;
    private int seen = -1;
    private int heavy = -100;
    private int hard = -100;
    private double lastFall;
    private final Map<String, float[]> shown = new HashMap<>();
    private final Map<String, float[]> left = new HashMap<>();
    private String fadeClip = "";
    private float fadeAt = -100.0F;
    private float fadeAge;
    private float fadeTime;
    private float fadeLength = 1.0F;
    private final Cloth cloth = new Cloth();
    private float face;
    private float faceAt = -100.0F;
    private float faceWas;

    static boolean smooth(int style) {
        return Mori.is(style) || Luffy.is(style);
    }

    static int styleFor(int var0) {
        if (Sung.rig(var0)) {
            return var0;
        } else if (Jin.is(var0)) {
            return var0;
        } else if (Luffy.is(var0)) {
            return var0;
        } else {
            return var0 != 3 && !Ichigo.is(var0) && !Mirror.is(var0) ? 0 : var0;
        }
    }

    Rig(int var1) {
        this.style = styleFor(var1);
        ResourceLocation var10001;
        if (Sung.rigged(var1)) {
            var10001 = SungView.resource(var1, "mesh");
        } else {
            switch (this.style) {
                case 0:
                    var10001 = MESH;
                    break;
                case 3:
                    var10001 = APEX_MESH;
                    break;
                default:
                    var10001 = Denji.id((Mirror.is(this.style) ? "geo/mirror_" : "geo/ichigo_") + this.style + ".geo.json");
            }
        }

        this.mesh = var10001;
        this.weaponSkin = Sung.rigged(var1)
            ? SungView.resource(var1, "weaponSkin")
            : (Mirror.is(this.style) ? Denji.id("textures/entity/mirror_" + this.style + ".png") : BLADE_SKIN);
        this.animations = Sung.rigged(var1)
            ? SungView.resource(var1, "animations")
            : (
                Nine.is(this.style)
                    ? Denji.id("animations/mirror_" + this.style + ".animation.json")
                    : (
                        Mirror.is(this.style)
                            ? Denji.id("animations/mirror.animation.json")
                            : (this.style == 0 ? ANIMS : (this.style == 3 ? APEX_ANIMS : Denji.id("animations/ichigo_" + this.style + ".animation.json")))
                    )
            );
        this.prefix = Sung.rigged(var1)
            ? Sung.prefix("animation.luffy.", var1)
            : (
                Mirror.is(this.style)
                    ? "animation.mirror."
                    : (this.style == 0 ? "animation.denji." : (this.style == 3 ? "animation.apex." : "animation.ichigo."))
            );
        this.renderer = RENDERERS.computeIfAbsent(this.style, var0 -> new Rig.Renderer());
    }

    boolean filmed() {
        return Luffy.is(this.style) ? false : this.active && this.clip.startsWith("c_");
    }

    /** the body squares up to the target while a finisher runs; only the drawn model turns, never the player's view */
    private void face(LivingEntity e, boolean kata, float partial, PoseStack pose) {
        float body = Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot);
        float dt = this.time - this.faceAt;
        this.faceAt = this.time;
        if (dt < 0.0F || dt > 8.0F) {
            this.face = 0.0F;
            dt = 0.0F;
        }

        // keep what is shown while the real body turns underneath
        this.face = Mth.wrapDegrees(this.face + Mth.wrapDegrees(this.faceWas - body) * (kata ? 1.0F : 0.0F));
        this.faceWas = body;
        float want = 0.0F;
        boolean hold = false;
        if (kata) {
            int id = e instanceof Rival r ? r.executionTarget() : (Client.VIEWS.get(e.getId()) == null ? -1 : Client.VIEWS.get(e.getId()).packet().target());
            net.minecraft.world.entity.Entity v = e.level().getEntity(id);
            hold = this.style == 100 && this.age > 12.0F && this.age < 20.0F || this.age > (float)Finale.end(this.style) + 1.0F;
            if (v != null && v != e) {
                Vec3 d = v.getPosition(partial).subtract(e.getPosition(partial));
                if (d.horizontalDistanceSqr() > 0.09) {
                    want = Mth.wrapDegrees((float)Math.toDegrees(Math.atan2(-d.x, d.z)) + (this.style == 100 && this.age >= 20.0F ? 180.0F : 0.0F) - body);
                } else {
                    hold = true;
                }
            }
        }

        if (!hold) {
            float d = Mth.wrapDegrees(want - this.face);
            this.face = Mth.wrapDegrees(this.face + d * (1.0F - (float)Math.exp((double)(-dt / (kata ? (this.style == 102 ? 0.8F : 1.4F) : 2.6F)))));
        }

        if (Math.abs(this.face) > 0.05F) {
            pose.mulPose(Axis.YP.rotationDegrees(-this.face));
        }

        this.cloth.feel(e, this.time, partial, body + this.face);
    }

    float stridePhase() {
        return this.strideTick;
    }

    void capture(PoseStack var1, GeoBone var2, int var3) {
        PoseStack var4 = new PoseStack();
        var4.last().pose().set(var1.last().pose());
        var4.last().normal().set(var1.last().normal());
        RenderUtils.prepMatrixForBone(var4, var2);
        var4.translate((double)(var2.getPivotX() / 16.0F), 0.9875, -0.025);
        var4.mulPose(Axis.XP.rotationDegrees(-90.0F));
        var4.mulPose(Axis.YP.rotationDegrees(180.0F));
        this.grips[var3] = var4;
    }

    void drawItems(LivingEntity var1, MultiBufferSource var2, int var3) {
        ItemInHandRenderer var4 = Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer();

        for (int var5 = 0; var5 < 2; var5++) {
            if (this.grips[var5] != null) {
                boolean var6 = var5 == 0;
                boolean var7 = var6 == (var1.getMainArm() == HumanoidArm.LEFT);
                ItemStack var8 = var7 ? Cinema.prop(var1, var1.getMainHandItem()) : var1.getOffhandItem();
                if (!var8.isEmpty()) {
                    var4.renderItem(
                        var1,
                        var8,
                        var6 ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
                        var6,
                        this.grips[var5],
                        var2,
                        var3
                    );
                }

                this.grips[var5] = null;
            }
        }
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public double getTick(Object var1) {
        return (double)this.time;
    }

    public void registerControllers(ControllerRegistrar var1) {
        var1.add(new AnimationController[]{new Rig.Controller(this)});
    }

    String reaction(LivingEntity var1, String var2) {
        if (this.preview) {
            return var2;
        } else {
            if (var1.hurtTime > this.prevHurt) {
                this.flinchTick = var1.tickCount;
            }

            this.prevHurt = var1.hurtTime;
            boolean var3 = !var1.onGround() && !var1.isInWaterOrBubble() && !var1.isPassenger();
            if (var3 && !this.wasAir) {
                this.airTicks = var1.tickCount;
            }

            if (!var3 && this.wasAir && var1.tickCount - this.airTicks > 4) {
                this.landTick = var1.tickCount;
            }

            this.wasAir = var3;
            if (Wang.live(this.style)) {
                return this.wang(var1, var2, var3);
            } else {
                if (var2.isEmpty()) {
                    if (this.time - (float)this.flinchTick < 8.0F) {
                        return "hurt";
                    }

                    if (this.time - (float)this.landTick < 7.0F) {
                        return "land";
                    }
                }

                return var2;
            }
        }
    }

    private String wang(LivingEntity e, String now, boolean air) {
        double speed = e.position().subtract(e.xo, e.yo, e.zo).horizontalDistance();
        if (this.flinchTick == e.tickCount && this.seen != e.tickCount) {
            this.blows++;
        }

        this.seen = e.tickCount;
        if (air && speed > 0.62 && this.time - (float)this.flinchTick < 9.0F && now.isEmpty()) {
            this.thrown = e.tickCount;
        }

        if (this.thrown > 0 && (!air || !now.isEmpty() || e.tickCount - this.thrown > 60)) {
            if (!air) {
                this.heavy = this.thrown;
            }

            this.thrown = -100;
        }

        if (!now.isEmpty()) {
            return now;
        } else {
            if (Garou.is(this.style)) {
                if (this.thrown > 0 && e.horizontalCollision || GarouFX.walled(e)) {
                    if (this.time - (float)this.wall > 15.0F) {
                        this.wall = e.tickCount;
                    }

                    this.thrown = -100;
                }

                if (this.time - (float)this.wall < 14.0F) {
                    return "wall";
                }
            }

            if (this.thrown > 0) {
                return "tumble";
            } else if (!(this.time - (float)this.landTick < 14.0F) || (this.heavy <= this.landTick - 62 || this.heavy <= 0) && this.hard != this.landTick) {
                if (this.landTick == e.tickCount && this.lastFall < -0.72) {
                    this.hard = this.landTick;
                    return "land2";
                } else {
                    if (air) {
                        this.lastFall = e.getY() - e.yo;
                    }

                    if (this.time - (float)this.flinchTick < 8.0F) {
                        return this.blows % 3 == 0 ? "hurt3" : (this.blows % 3 == 1 ? "hurt" : "hurt2");
                    } else {
                        return this.time - (float)this.landTick < 7.0F ? "land" : now;
                    }
                }
            } else {
                return "land2";
            }
        }
    }

    float reactionAge(String var1) {
        if (var1.equals("wall")) {
            return this.time - (float)this.wall;
        } else if (var1.equals("tumble")) {
            return Math.max(0.0F, this.time - (float)this.flinchTick) % 14.0F;
        } else {
            return !var1.equals("hurt2") && !var1.equals("hurt3")
                ? this.time - (float)(var1.equals("hurt") ? this.flinchTick : this.landTick)
                : this.time - (float)this.flinchTick;
        }
    }

    void render(LivingEntity var1, int var2, String var3, float var4, float var5, PoseStack var6, MultiBufferSource var7, int var8) {
        this.time = (float)var1.tickCount + var5;
        this.form = var2;
        this.held = !this.preview
            && var2 == 1
            && !var3.equals("execution")
            && !var3.equals("transform")
            && (!var1.getMainHandItem().isEmpty() || !var1.getOffhandItem().isEmpty());

        this.texture = switch (this.style) {
            case 0 -> SKINS[!this.preview && (var2 == 2 || var3.equals("transform")) ? Client.stain(var1.getId()) : 0];
            case 3 -> APEX_SKIN;
            default -> this.weaponSkin;
        };
        if (var2 == 3 || Ichigo.armed(var2)) {
            String var9 = Cinema.stars(var1) ? var3 : this.reaction(var1, var3);
            if (!var9.equals(var3)) {
                var3 = var9;
                var4 = this.reactionAge(var9);
            }
        }

        boolean kata = !this.preview && var3.equals("execution") && Kata.is(this.style);
        if (kata) {
            var4 = Client.frame(var1.getId(), var4, var5);
        }

        this.age = var4;
        this.active = !var3.isEmpty();
        this.pitch = Mth.clamp(var1.getViewXRot(var5), -52.0F, 55.0F) * 0.76F;
        this.yaw = Mth.clamp(
            Mth.wrapDegrees(Mth.rotLerp(var5, var1.yHeadRotO, var1.yHeadRot) - Mth.rotLerp(var5, var1.yBodyRotO, var1.yBodyRot)), -56.0F, 56.0F
        );
        double var19 = (double)var1.walkAnimation.speed(var5);
        boolean var11 = !var1.onGround() && !var1.isInWaterOrBubble() && !var1.isPassenger() && Math.abs(var1.getDeltaMovement().y) > 0.09;
        String var12 = var11 ? "jump" : (var19 < 0.07 ? "idle" : (!var1.isSprinting() && !(var19 > 0.95) ? "walk" : "run"));
        if (this.preview) {
            var12 = "idle";
            this.pitch = 0.0F;
            this.yaw = 0.0F;
        }

        boolean var13 = var2 == 2 || var2 == 3 || var2 >= 14 && !Mirror.is(var2);
        if (Mirror.is(var2) && !Nine.is(var2) && var3.equals("grip")) {
            var3 = "lunge";
        }

        if (var2 == 1 && var3.equals("punch")) {
            int n = Math.floorMod(Math.round((this.time - var4) / 3.0F), 3);
            if (n > 0) {
                var3 = "punch_" + (n + 1);
            }
        }

        if (Wang.live(this.style)
            && !this.preview
            && !var1.onGround()
            && !var1.isInWaterOrBubble()
            && !var1.isPassenger()
            && (var11 ? var1.getDeltaMovement().y < 0.0 && var1.fallDistance > 2.5F || var1.isFallFlying() : var1.tickCount - this.airTicks > 6)) {
            var12 = "float";
        }

        this.clip = this.active ? var3 : (var13 ? "rev_" : "") + var12;
        if (var3.equals("execution") && (var2 == 1 || var2 >= 31 && var2 <= 33)) {
            this.clip = "execution_" + var2;
        }

        Vec3 var14 = var1.getPosition(var5);
        boolean var15 = this.style != 0 && var12.equals("walk");
        boolean var16 = !this.active && (var15 || var12.equals("run")) && !var1.isPassenger();
        double var17 = Math.hypot(var14.x - this.lastX, var14.z - this.lastZ);
        if (var16 && this.trackingRun && var17 < 1.8) {
            this.stride = (this.stride + var17 / (var2 == 3 ? 1.24 : 1.0) / (var15 ? (var13 ? 2.13 : 2.03) : (var13 ? 3.24 : 2.8))) % 1.0;
        } else if (!this.trackingRun) {
            this.stride = 0.0;
        }

        this.lastX = var14.x;
        this.lastZ = var14.z;
        this.trackingRun = var16;
        this.strideTick = var16 ? (float)(this.stride * (double)(var15 ? (var13 ? 13 : 14) : (var13 ? 8 : 10))) : -1.0F;
        if (!this.preview) {
            this.trails.begin(var6, var3, this.time, var2, var1, this.age);
        }

        var6.pushPose();
        if (!this.preview && smooth(this.style)) {
            this.face(var1, kata, var5, var6);
        }

        if (!this.preview && var1.isCrouching() && !this.active) {
            var6.scale(1.0F, 0.89F, 1.0F);
        }

        var6.scale(0.957F, 0.957F, 0.957F);
        var6.translate(-0.5, -0.51, -0.5);
        if (Mori.is(this.style)) {
            KataFX.begin(var1, kata && this.gone <= 0.0F, this.time);
        }

        if (this.gone > 0.0F) {
            float left = this.gone;
            this.renderer.render(var6, this, var7, RenderType.dragonExplosionAlpha(NOISE), new Rig.Faded(var7.getBuffer(RenderType.dragonExplosionAlpha(NOISE)), left), var8);
            this.renderer.render(var6, this, var7, RenderType.entityDecal(this.texture), null, var8);
        } else {
            this.renderer.render(var6, this, var7, RenderType.entityCutoutNoCull(this.texture), null, var8);
        }

        KataFX.end();
        if (this.style == 97 && this.gone <= 0.0F) {
            for (int i = 0; i < 2; i++) {
                float run = this.time * (i == 0 ? 0.0021F : -0.0034F);
                ResourceLocation sky = i == 0 ? COSMOS : GALAXY;
                RenderType t = RenderType.energySwirl(sky, run % 1.0F, run * 0.62F % 1.0F);
                float beat = 0.82F + 0.18F * Mth.sin(this.time * 0.07F + (float)i * 2.1F);
                this.renderer
                    .render(var6, this, var7, t, new Rig.Starred(var7.getBuffer(t), i == 0 ? 1.7F : 4.0F, beat, i == 0 ? beat * 0.86F : beat, beat), 15728880);
            }
        }

        var6.popPose();
        if (!this.preview) {
            this.trails.finish(var6, var7);
        }

        if (this.held) {
            this.drawItems(var1, var7, var8);
        }
    }

    void hands(PoseStack var1, MultiBufferSource var2, int var3, float var4, String var5, float var6, float var7) {
        if (Sung.is(this.style)) {
            SungView.hands(this, var1, var2, var3, var4, var5, var6, var7);
        } else if (Jin.is(this.style)) {
            JinView.hands(this, var1, var2, var3, var4, var5, var6, var7);
        } else {
            if (Luffy.is(this.style)) {
                this.time = var7;
                LuffyHands.hands(this, var1, var2, var3, var4, var5, var6, var7);
            } else {
                LocalPlayer var8 = Minecraft.getInstance().player;
                if (var8 != null) {
                    this.time = (float)var8.tickCount + var4;
                    String var9 = this.reaction(var8, var5);
                    if (!var9.equals(var5)) {
                        var5 = var9;
                        var6 = this.reactionAge(var9);
                    }

                    if (Mirror.is(this.style)) {
                        if (var5.equals("shift") && !Nine.is(this.style)) {
                            var5 = "shift_12";
                            var6 *= (float)Release.length(12) / 32.0F;
                        } else if (var5.equals("grip") && !Nine.is(this.style)) {
                            var5 = "lunge";
                        }

                        IchigoHands.hands(
                            this,
                            this.renderer,
                            this.mesh,
                            this.weaponSkin,
                            var1,
                            var2,
                            var3,
                            var4,
                            var5,
                            var6,
                            var7,
                            this.style != 48 && this.style != 49 ? 12 : 18
                        );
                    } else if (Ichigo.is(this.style)) {
                        IchigoHands.hands(this, this.renderer, this.mesh, this.weaponSkin, var1, var2, var3, var4, var5, var6, var7, this.style);
                    } else {
                        ResourceLocation var10 = this.style == 3 ? APEX_SKIN : SKINS[var5.equals("human_execution") ? 0 : Client.stain(var8.getId())];
                        FirstPerson.hands(this, this.renderer, this.mesh, var10, var1, var2, var3, var4, var5, var6, var7);
                    }
                }
            }
        }
    }

    private void flow(Collection<? extends CoreGeoBone> bones) {
        if (this.time < this.fadeTime - 2.0F || this.time > this.fadeTime + 10.0F) {
            this.shown.clear();
            this.fadeClip = this.clip;
            this.fadeAt = -100.0F;
        }

        boolean again = this.active && this.age < this.fadeAge - 1.5F && !this.clip.equals("guard") && !this.clip.equals("tumble");
        if (!this.clip.equals(this.fadeClip) || again) {
            this.left.clear();
            this.left.putAll(this.shown);
            this.fadeAt = this.time;
            this.fadeLength = !this.active ? 6.0F : (this.clip.startsWith("hurt") ? 1.4F : 2.8F);
            this.fadeClip = this.clip;
        }

        this.fadeAge = this.age;
        this.fadeTime = this.time;
        float k = Mth.clamp((this.time - this.fadeAt) / this.fadeLength, 0.0F, 1.0F);
        k = k * k * (3.0F - 2.0F * k);
        boolean scale = smooth(this.style);

        for (CoreGeoBone b : bones) {
            float[] v = new float[]{b.getRotX(), b.getRotY(), b.getRotZ(), b.getPosX(), b.getPosY(), b.getPosZ(), b.getScaleX(), b.getScaleY(), b.getScaleZ()};
            float[] o = k < 1.0F ? this.left.get(b.getName()) : null;
            if (o != null) {
                for (int i = 0; i < 6; i++) {
                    float d = v[i] - o[i];
                    if (i < 3) {
                        d -= (float) (Math.PI * 2) * (float)Math.round(d / (float) (Math.PI * 2));
                    }

                    v[i] = o[i] + d * k;
                }

                b.updateRotation(v[0], v[1], v[2]);
                b.updatePosition(v[3], v[4], v[5]);
                if (scale) {
                    // a grown fist or staff shrinks back instead of blinking to its size
                    for (int i = 6; i < 9; i++) {
                        v[i] = o[i] + (v[i] - o[i]) * k;
                    }

                    b.updateScale(v[6], v[7], v[8]);
                }

                b.resetStateChanges();
            }

            this.shown.put(b.getName(), v);
        }
    }

    private static final class Controller extends AnimationController<Rig> {
        Controller(Rig var1) {
            super(
                var1,
                "body",
                0,
                var0 -> {
                    Rig var1x = (Rig)var0.getAnimatable();
                    String var2 = (var1x.filmed() ? "animation.cinema." : var1x.prefix) + var1x.clip;
                    RawAnimation var3 = Rig.CLIPS
                        .computeIfAbsent(
                            var2,
                            var1xxx -> var1x.active && !var1x.clip.equals("guard")
                                    ? RawAnimation.begin().thenPlayAndHold(var1xxx)
                                    : RawAnimation.begin().thenLoop(var1xxx)
                        );
                    var0.getController().transitionLength((Wang.live(var1x.style) || smooth(var1x.style)) && !var1x.preview ? 0 : (var1x.active ? 1 : 2));
                    return var0.setAndContinue(var3);
                }
            );
        }

        protected double adjustTick(double var1) {
            double var3 = super.adjustTick(var1);
            if (this.getAnimationState() == State.RUNNING) {
                if (((Rig)this.animatable).active) {
                    return (double)((Rig)this.animatable).age;
                }

                if (((Rig)this.animatable).strideTick >= 0.0F) {
                    return (double)((Rig)this.animatable).strideTick;
                }
            }

            return var3;
        }
    }

    private static record Faded(VertexConsumer to, float a) implements VertexConsumer {
        public VertexConsumer vertex(double x, double y, double z) {
            this.to.vertex(x, y, z);
            return this;
        }

        public VertexConsumer color(int r, int g, int b, int o) {
            this.to.color(r, g, b, (int)(255.0F * this.a));
            return this;
        }

        public VertexConsumer uv(float u, float v) {
            this.to.uv(u, v);
            return this;
        }

        public VertexConsumer overlayCoords(int u, int v) {
            this.to.overlayCoords(u, v);
            return this;
        }

        public VertexConsumer uv2(int u, int v) {
            this.to.uv2(u, v);
            return this;
        }

        public VertexConsumer normal(float x, float y, float z) {
            this.to.normal(x, y, z);
            return this;
        }

        public void endVertex() {
            this.to.endVertex();
        }

        public void defaultColor(int r, int g, int b, int o) {
            this.to.defaultColor(r, g, b, o);
        }

        public void unsetDefaultColor() {
            this.to.unsetDefaultColor();
        }
    }

    private static final class Model extends GeoModel<Rig> {
        private Model() {
        }

        public void setCustomAnimations(Rig rig, long id, AnimationState<Rig> state) {
            if ((Wang.live(rig.style) || smooth(rig.style)) && !rig.preview) {
                rig.flow(this.getAnimationProcessor().getRegisteredBones());
                if (smooth(rig.style)) {
                    rig.cloth.apply(this.getAnimationProcessor().getRegisteredBones(), 1.0F, rig.active && !rig.clip.startsWith("hurt"));
                }
            }
        }

        public ResourceLocation getModelResource(Rig var1) {
            return var1.mesh;
        }

        public ResourceLocation getAnimationResource(Rig var1) {
            return var1.filmed() ? (var1.style != 0 && var1.style != 3 ? Rig.CINEMA_RIGHT : Rig.CINEMA) : var1.animations;
        }

        public ResourceLocation getTextureResource(Rig var1) {
            return var1.texture;
        }
    }

    static final class Renderer extends GeoObjectRenderer<Rig> {
        Renderer() {
            super(new Rig.Model());
        }

        public void renderRecursively(
            PoseStack var1,
            Rig var2,
            GeoBone var3,
            RenderType var4,
            MultiBufferSource var5,
            VertexConsumer var6,
            boolean var7,
            float var8,
            int var9,
            int var10,
            float var11,
            float var12,
            float var13,
            float var14
        ) {
            var9 = Shine.lighting(var2, var3, var9);
            Shine.draw(var2, var3, var1, var7);
            if (!var7 && var2.filmed()) {
                String part = var3.getName();
                if (part.equals("cordLine")
                    || Cinema.bare && part.equals("sword")
                    || part.equals("offSword") && Nine.is(var2.style)
                    || part.equals("sword") && var2.style >= 48
                    || var2.form == 1 && (part.equals("hybrid") || part.equals("rightSaw") || part.equals("leftSaw"))) {
                    return;
                }
            }

            if (!var7 && (!var2.active || var2.filmed())) {
                String var15 = var3.getName();
                if (var2.form == 1 && (var15.equals("hybrid") || var15.equals("rightSaw") || var15.equals("leftSaw"))) {
                    return;
                }

                if ((var2.form == 2 || var2.form == 3) && var15.equals("human")) {
                    return;
                }
            }

            if (!var7 && var2.held && var3.getName().endsWith("Forearm")) {
                var2.capture(var1, var3, var3.getName().equals("rightForearm") ? 0 : 1);
            }

            if (!(var3.getScaleX() < 0.001F) && !(var3.getScaleY() < 0.001F) && !(var3.getScaleZ() < 0.001F)) {
                if (!var7 && !var2.preview && !var3.isHidden()) {
                    String var16 = var3.getName();
                    if (var2.trails.enabled && !var3.getCubes().isEmpty() && (var16.endsWith("Saw") || var16.equals("sword") || var16.equals("offSword"))) {
                        var2.trails.collect(var1, var3);
                    }

                    if (Mori.is(var2.style)) {
                        KataFX.note(var1, var3);
                    }

                    if (var2.trails.echo && !var3.getCubes().isEmpty()) {
                        var2.trails.collectPose(var1, var3);
                    }
                }

                if (var3.getName().equals("head") && !var2.active) {
                    if (!var7 && !var2.preview && Garou.is(var2.style)) {
                        GarouFX.note(var1, var3);
                    }

                    var1.pushPose();
                    var1.translate(0.0, 1.65, 0.0);
                    var1.mulPose(Axis.YP.rotationDegrees(-var2.yaw));
                    var1.mulPose(Axis.XP.rotationDegrees(-var2.pitch));
                    var1.translate(0.0, -1.65, 0.0);
                    super.renderRecursively(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13, var14);
                    var1.popPose();
                } else if (!var7 && !var2.preview && Garou.is(var2.style)) {
                    GarouFX.note(var1, var3);
                    super.renderRecursively(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13, var14);
                } else if (!var7 && !var2.preview && Luffy.is(var2.style)) {
                    var1.pushPose();
                    LuffyView.Backup back = LuffyFX.before(var1, var3);
                    LuffyFX.note(var1, var3);
                    super.renderRecursively(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13, var14);
                    if (back != null) {
                        back.reset();
                    }

                    var1.popPose();
                } else {
                    super.renderRecursively(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13, var14);
                }
            }
        }
    }

    private static record Starred(VertexConsumer to, float wide, float r, float g, float b) implements VertexConsumer {
        public VertexConsumer vertex(double x, double y, double z) {
            this.to.vertex(x, y, z);
            return this;
        }

        public VertexConsumer color(int q, int w, int e, int o) {
            this.to.color((int)(255.0F * this.r), (int)(255.0F * this.g), (int)(255.0F * this.b), 255);
            return this;
        }

        public VertexConsumer uv(float u, float v) {
            this.to.uv(u * this.wide, v * this.wide);
            return this;
        }

        public VertexConsumer overlayCoords(int u, int v) {
            this.to.overlayCoords(0, 10);
            return this;
        }

        public VertexConsumer uv2(int u, int v) {
            this.to.uv2(u, v);
            return this;
        }

        public VertexConsumer normal(float x, float y, float z) {
            this.to.normal(x, y, z);
            return this;
        }

        public void endVertex() {
            this.to.endVertex();
        }

        public void defaultColor(int q, int w, int e, int o) {
            this.to.defaultColor(q, w, e, o);
        }

        public void unsetDefaultColor() {
            this.to.unsetDefaultColor();
        }
    }
}
