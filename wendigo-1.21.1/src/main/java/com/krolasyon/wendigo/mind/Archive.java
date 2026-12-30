package com.krolasyon.wendigo.mind;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** data/wendigo_mind.dat: the dossiers of one world. The hunger is one, so a new Wendigo knows what the last one knew. */
public final class Archive extends SavedData {
   private final Map<UUID, Dossier> all = new HashMap<>();

   public static Archive of(MinecraftServer s) {
      return s.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Archive::new, Archive::load, null), "wendigo_mind");
   }

   private static Archive load(CompoundTag t, HolderLookup.Provider regs) {
      Archive a = new Archive();
      CompoundTag p = t.getCompound("Players");

      for (String k : p.getAllKeys()) {
         try {
            a.all.put(UUID.fromString(k), Dossier.load(p.getCompound(k)));
         } catch (IllegalArgumentException ignored) {
         }
      }

      return a;
   }

   @Override
   public CompoundTag save(CompoundTag t, HolderLookup.Provider regs) {
      CompoundTag p = new CompoundTag();
      this.all.forEach((k, v) -> p.put(k.toString(), v.save()));
      t.put("Players", p);
      return t;
   }

   /** asking for a dossier means something may be written into it */
   public Dossier about(UUID player) {
      this.setDirty();
      return this.all.computeIfAbsent(player, k -> new Dossier());
   }

   public boolean knows(UUID player) {
      return this.all.containsKey(player);
   }

   public void forget() {
      this.all.clear();
      this.setDirty();
   }
}
