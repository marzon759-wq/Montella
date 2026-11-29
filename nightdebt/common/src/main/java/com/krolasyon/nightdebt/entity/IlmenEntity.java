package com.krolasyon.nightdebt.entity;

import com.krolasyon.nightdebt.compat.CreatureBase;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;

/** Ilmen, the last of the Sealers, the Keeper of the door. He cannot die; he only gets tired. */
public class IlmenEntity extends CreatureBase {
    public IlmenEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setNoAi(true);
    }

    @Override public String kind() { return "ilmen"; }
    @Override public String loopAnim() { return "idle"; }
    @Override public String[] actionNames() { return new String[]{"bow", "point", "raise_lantern"}; }
    @Override public boolean holds(String a) { return a.equals("die") || a.equals("kneel") || a.equals("raise_lantern") || a.equals("point") || a.equals("bow"); }
    @Override public String[] lookBones() { return new String[]{"head"}; }
    @Override public float lookWeight() { return 0.6f; }

    @Override
    public boolean hurt(DamageSource src, float amt) {
        return src.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(src, amt);
    }

    @Override public boolean isPushable() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
}
