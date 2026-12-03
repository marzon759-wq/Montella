package com.krolasyon.shadowpet.net;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

/** The one packet type, used in both directions: a type string plus a small NBT payload. */
public class Msg {
    public final String type;
    public final CompoundTag tag;

    public Msg(String type, CompoundTag tag) {
        this.type = type;
        this.tag = tag == null ? new CompoundTag() : tag;
    }

    public static Msg of(String type) { return new Msg(type, new CompoundTag()); }

    public Msg s(String k, String v) { tag.putString(k, v); return this; }
    public Msg i(String k, int v) { tag.putInt(k, v); return this; }
    public Msg b(String k, boolean v) { tag.putBoolean(k, v); return this; }

    public String s(String k) { return tag.getString(k); }
    public int i(String k) { return tag.getInt(k); }
    public boolean b(String k) { return tag.getBoolean(k); }

    public static void write(Msg m, FriendlyByteBuf buf) {
        buf.writeUtf(m.type, 64);
        buf.writeNbt(m.tag);
    }

    public static Msg read(FriendlyByteBuf buf) {
        String t = buf.readUtf(64);
        CompoundTag tag = buf.readNbt();
        return new Msg(t, tag);
    }
}
