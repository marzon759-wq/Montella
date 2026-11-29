package com.krolasyon.nightdebt.entity;

import com.krolasyon.nightdebt.compat.SyncedEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * A Crack Shadow: a piece of the night that leaked up out of the Vault, standing in the daylight. Inside it, torches
 * die, sounds die, and things that belong to the dark walk about. The game lives in game/Cracks; this only holds its
 * shape: a (synched) is its radius in tenths of a block, b is how far it has closed (0 open .. 200 shut).
 */
public class CrackEntity extends SyncedEntity {
    public final List<BlockPos> deadTorches = new ArrayList<>();
    public final List<Integer> torchKinds = new ArrayList<>();
    public boolean house, first;
    public int age;

    public CrackEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public float radius() { return a() / 10f; }
    public void radius(float r) { a((int) (r * 10)); }
    public float closed() { return b() / 200f; }
    /** how big it is now, as it closes */
    public float size() { return radius() * (1f - closed()); }

    @Override
    public void tick() {
        super.tick();
        age++;
        if (!level().isClientSide) com.krolasyon.nightdebt.game.Cracks.tick(this);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag t) {
        radius(t.getFloat("r"));
        b(t.getInt("closing"));
        house = t.getBoolean("house");
        first = t.getBoolean("first");
        age = t.getInt("age");
        long[] ps = t.getLongArray("torches");
        int[] ks = t.getIntArray("kinds");
        deadTorches.clear();
        torchKinds.clear();
        for (int i = 0; i < ps.length; i++) { deadTorches.add(BlockPos.of(ps[i])); torchKinds.add(i < ks.length ? ks[i] : 0); }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {
        t.putFloat("r", radius());
        t.putInt("closing", b());
        t.putBoolean("house", house);
        t.putBoolean("first", first);
        t.putInt("age", age);
        t.putLongArray("torches", deadTorches.stream().mapToLong(BlockPos::asLong).toArray());
        t.putIntArray("kinds", torchKinds.stream().mapToInt(Integer::intValue).toArray());
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean shouldBeSaved() { return true; }

    /** is a point inside it */
    public boolean contains(double x, double y, double z) {
        double dx = x - getX(), dy = (y - getY()) * 0.8, dz = z - getZ();
        float s = size();
        return dx * dx + dy * dy + dz * dz < s * s;
    }
}
