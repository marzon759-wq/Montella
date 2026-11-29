package com.krolasyon.nightdebt.compat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** The story kept with the world, shared by everyone who plays in it (Forge 1.20.1). */
public final class WorldStore extends SavedData {
    public CompoundTag tag = new CompoundTag();

    static WorldStore load(CompoundTag t) {
        WorldStore w = new WorldStore();
        w.tag = t.getCompound("story");
        return w;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        t.put("story", tag);
        return t;
    }

    public static WorldStore of(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(WorldStore::load, WorldStore::new, "nightdebt_story");
    }
}
