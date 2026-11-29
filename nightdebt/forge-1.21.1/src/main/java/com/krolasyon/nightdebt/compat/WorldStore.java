package com.krolasyon.nightdebt.compat;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** The story kept with the world, shared by everyone who plays in it (Forge 1.21.1). */
public final class WorldStore extends SavedData {
    public CompoundTag tag = new CompoundTag();

    static WorldStore load(CompoundTag t, HolderLookup.Provider p) {
        WorldStore w = new WorldStore();
        w.tag = t.getCompound("story");
        return w;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
        t.put("story", tag);
        return t;
    }

    public static WorldStore of(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(WorldStore::new, WorldStore::load, null), "nightdebt_story");
    }
}
