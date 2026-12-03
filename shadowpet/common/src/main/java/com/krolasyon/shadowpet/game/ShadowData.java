package com.krolasyon.shadowpet.game;

import com.krolasyon.shadowpet.entity.Mode;
import com.krolasyon.shadowpet.entity.Personality;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;

/**
 * Everything a shadow remembers, kept on its owner (Forge's persistent player data, saved with the player file and
 * carried over death and dimension changes). Each player has exactly one, so nobody can own two shadows or someone
 * else's.
 */
public final class ShadowData {
    public static final String KEY = "shadowpet";
    private final CompoundTag t;

    private ShadowData(CompoundTag t) { this.t = t; }

    public static ShadowData of(Player p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(KEY, 10)) root.put(KEY, new CompoundTag());
        return new ShadowData(root.getCompound(KEY));
    }

    /** after death or the End portal the player is a new object: the shadow's memory goes with them */
    public static void copy(Player from, Player to) {
        CompoundTag src = from.getPersistentData();
        if (src.contains(KEY, 10)) to.getPersistentData().put(KEY, src.getCompound(KEY).copy());
    }

    public void reset() { for (String k : t.getAllKeys().toArray(new String[0])) t.remove(k); }

    public boolean enabled() { return !t.getBoolean("off"); }
    public void setEnabled(boolean on) { t.putBoolean("off", !on); }

    public int xp() { return t.getInt("xp"); }
    public void setXp(int v) { t.putInt("xp", Math.max(0, v)); }

    public int stage() { return Math.max(1, Math.min(3, t.getInt("stage"))); }
    public void setStage(int s) { t.putInt("stage", Math.max(1, Math.min(3, s))); }

    public boolean hasPersonality() { return t.contains("pers"); }
    public Personality personality() { return Personality.byId(t.getInt("pers")); }
    public void setPersonality(Personality p) { t.putInt("pers", p.ordinal()); }

    public Personality personalityOrRoll(RandomSource r) {
        if (!hasPersonality()) setPersonality(Personality.random(r));
        return personality();
    }

    public Mode mode() { return Mode.byId(t.getInt("mode")); }
    public void setMode(Mode m) { t.putInt("mode", m.ordinal()); }

    public BlockPos stayPos() { return t.contains("stayX") ? new BlockPos(t.getInt("stayX"), t.getInt("stayY"), t.getInt("stayZ")) : null; }
    public String stayDim() { return t.getString("stayDim"); }

    public void setStay(BlockPos p, String dim) {
        t.putInt("stayX", p.getX());
        t.putInt("stayY", p.getY());
        t.putInt("stayZ", p.getZ());
        t.putString("stayDim", dim);
    }

    public void clearStay() { t.remove("stayX"); t.remove("stayY"); t.remove("stayZ"); t.remove("stayDim"); }

    public boolean hidden() { return t.getBoolean("hidden"); }
    public void setHidden(boolean h) { t.putBoolean("hidden", h); }

    public String name() { return t.getString("name"); }
    public void setName(String n) { if (n == null || n.isEmpty()) t.remove("name"); else t.putString("name", n); }

    public boolean greeted() { return t.getBoolean("greeted"); }
    public void setGreeted() { t.putBoolean("greeted", true); }

    // ------------------------------------------------------------------ cooldowns (game time at which it is ready)

    public boolean ready(String key, long now) { return now >= t.getLong("cd_" + key); }
    public long remaining(String key, long now) { return Math.max(0, t.getLong("cd_" + key) - now); }
    public void setReady(String key, long at) { t.putLong("cd_" + key, at); }

    /**
     * Cooldowns are stored as game times. If this player's data meets a world whose clock is behind (a copied player
     * file, a recreated world), they would look endless: anything further away than any cooldown can be is cleared.
     */
    public void sanitize(long now) {
        long max = 86400L * 20 * 2;
        for (String k : t.getAllKeys().toArray(new String[0]))
            if (k.startsWith("cd_") && t.getLong(k) - now > max) t.remove(k);
        if (markUntil() - now > max) { t.remove("markPos"); t.remove("markDim"); t.remove("markUntil"); }
        long ks = t.getLong("kxStart");
        if (ks > now) t.remove("kxStart");
    }

    public void clearCooldowns() {
        for (String k : t.getAllKeys().toArray(new String[0])) if (k.startsWith("cd_")) t.remove(k);
    }

    // ------------------------------------------------------------------ experience from kills is capped per minute

    public int killXpAllowed(long now, int want, int capPerMinute) {
        long start = t.getLong("kxStart");
        int used = t.getInt("kxUsed");
        if (now - start >= 1200) { start = now; used = 0; }
        int give = Math.max(0, Math.min(want, capPerMinute - used));
        t.putLong("kxStart", start);
        t.putInt("kxUsed", used + give);
        return give;
    }

    // ------------------------------------------------------------------ the Shadow Mark

    public void setMark(BlockPos p, String dim, long until) {
        t.putLong("markPos", p.asLong());
        t.putString("markDim", dim);
        t.putLong("markUntil", until);
    }

    public BlockPos markPos() { return t.contains("markPos") ? BlockPos.of(t.getLong("markPos")) : null; }
    public String markDim() { return t.getString("markDim"); }
    public long markUntil() { return t.getLong("markUntil"); }
}
