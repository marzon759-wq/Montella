package com.krolasyon.golazo.world;

import com.krolasyon.golazo.Golazo;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** Puts a ball or a goal on the ground. */
public class PlaceItem extends Item {
    private final boolean goal;
    public PlaceItem(Properties p, boolean goal) { super(p); this.goal = goal; }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        var level = c.getLevel();
        if (!level.isClientSide) {
            var at = c.getClickLocation();
            Entity e = goal ? Golazo.GOAL.get().create(level) : Golazo.BALL.get().create(level);
            if (e == null) return InteractionResult.FAIL;
            // the mouth of a goal looks at whoever puts it down
            float yaw = goal ? Math.round((c.getRotation() + 90) / 90f) * 90f : 0;
            e.moveTo(at.x, at.y + (c.getClickedFace().getStepY() < 0 ? -.3 : 0), at.z, yaw, 0);
            level.addFreshEntity(e);
            if (c.getPlayer() == null || !c.getPlayer().getAbilities().instabuild) c.getItemInHand().shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
