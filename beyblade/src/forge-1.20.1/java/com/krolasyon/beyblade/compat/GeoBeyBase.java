package com.krolasyon.beyblade.compat;

import com.krolasyon.beyblade.client.BeyAnims;
import com.krolasyon.beyblade.entity.BeybladeEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public abstract class GeoBeyBase extends DataEntity implements GeoEntity {
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    protected GeoBeyBase(EntityType<?> type, Level level) {
        super(type, level);
    }

    public void playAction(String name) {
        this.triggerAnim("action", name);
    }

    public void registerControllers(ControllerRegistrar reg) {
        reg.add(
            new AnimationController(
                this,
                "body",
                4,
                st -> {
                    String ax = BeyAnims.bodyLoop((BeybladeEntity)this);
                    return st.setAndContinue(
                        BeyAnims.hold(ax) ? RawAnimation.begin().thenPlayAndHold(BeyAnims.full(ax)) : RawAnimation.begin().thenLoop(BeyAnims.full(ax))
                    );
                }
            )
        );
        reg.add(
            new AnimationController(
                this, "tip", 3, st -> st.setAndContinue(RawAnimation.begin().thenLoop(BeyAnims.full(BeyAnims.tipLoop((BeybladeEntity)this))))
            )
        );
        AnimationController<GeoBeyBase> act = new AnimationController(this, "action", 1, st -> PlayState.STOP);

        for (String a : BeyAnims.ACTIONS) {
            act.triggerableAnim(a, RawAnimation.begin().thenPlay(BeyAnims.full(a)));
        }

        reg.add(act);
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    public double getTick(Object object) {
        return (double)this.tickCount;
    }

    protected void lerpToImpl(double x, double y, double z) {
        this.setPos(x, y, z);
    }

    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        this.lerpToImpl(x, y, z);
    }
}
