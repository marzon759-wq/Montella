package com.krolasyon.golazo.world;

import com.krolasyon.golazo.sim.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.FriendlyByteBuf;

/** Everything needed to draw one tick of a match. */
public final class Snapshot {
    public final float[] x = new float[22], z = new float[22], y = new float[22], face = new float[22], dive = new float[22], diveY = new float[22];
    public final byte[] act = new byte[22], actT = new byte[22], flags = new byte[22];
    public static final int OFF = 1, HOLD = 2, THROWER = 4, HUMAN = 8, TOUCH = 16;
    public float bx, by, bz, wx, wy, wz;
    public byte owner;

    public static Snapshot of(Match m) {
        Snapshot s = new Snapshot();
        for (int i = 0; i < 22; i++) {
            Footballer p = m.all[i];
            s.x[i] = (float) p.x; s.z[i] = (float) p.z; s.y[i] = (float) p.y; s.face[i] = (float) p.face; s.act[i] = (byte) p.act.ordinal(); s.actT[i] = (byte) p.actT;
            s.dive[i] = (float) p.diveSide; s.diveY[i] = (float) p.diveY;
            s.flags[i] = (byte) ((p.off ? OFF : 0) | (p.holding ? HOLD : 0) | (p.holding && m.phase == Match.Phase.THROW ? THROWER : 0) | (p.human != null ? HUMAN : 0) | (p.touched ? TOUCH : 0));
        }
        Ball b = m.ball;
        s.bx = (float) b.x; s.by = (float) b.y; s.bz = (float) b.z; s.wx = (float) b.wx; s.wy = (float) b.wy; s.wz = (float) b.wz;
        s.owner = (byte) (m.owner == null ? -1 : m.owner.id);
        return s;
    }

    private static boolean sided(int a) { return a == Act.DIVE.ordinal() || a == Act.STUMBLE.ordinal() || Act.ALL[a].skill(); }

    public void write(FriendlyByteBuf o) {
        for (int i = 0; i < 22; i++) {
            o.writeShort(Math.round(x[i] * 200)); o.writeShort(Math.round(z[i] * 200)); o.writeByte(Math.round(y[i] * 60));
            o.writeShort((short) Math.round(net.minecraft.util.Mth.wrapDegrees(Math.toDegrees(face[i])) * 180));
            o.writeByte(act[i]); o.writeByte(actT[i]); o.writeByte(flags[i]);
            if (sided(act[i])) { o.writeByte(Math.round(dive[i] * 100)); o.writeByte(Math.round(diveY[i] * 100)); }
        }
        o.writeFloat(bx); o.writeFloat(by); o.writeFloat(bz); o.writeFloat(wx); o.writeFloat(wy); o.writeFloat(wz); o.writeByte(owner);
    }

    public static Snapshot read(FriendlyByteBuf o) {
        Snapshot s = new Snapshot();
        for (int i = 0; i < 22; i++) {
            s.x[i] = o.readShort() / 200f; s.z[i] = o.readShort() / 200f; s.y[i] = o.readByte() / 60f; s.face[i] = (float) Math.toRadians(o.readShort() / 180f);
            s.act[i] = o.readByte(); s.actT[i] = o.readByte(); s.flags[i] = o.readByte();
            if (sided(s.act[i])) { s.dive[i] = o.readByte() / 100f; s.diveY[i] = o.readByte() / 100f; }
        }
        s.bx = o.readFloat(); s.by = o.readFloat(); s.bz = o.readFloat(); s.wx = o.readFloat(); s.wy = o.readFloat(); s.wz = o.readFloat(); s.owner = o.readByte();
        return s;
    }

    /** the slower facts: score, clock, statistics */
    public static CompoundTag state(Match m) {
        CompoundTag t = new CompoundTag();
        t.putInt("home", m.teams[0].ordinal()); t.putInt("away", m.teams[1].ordinal()); t.putInt("phase", m.phase.ordinal()); t.putInt("phaseT", m.phaseT);
        t.putInt("sec", m.minute() * 60 + m.second()); t.putInt("half", m.half); t.putInt("rate", (int) (2700L * 20 * 100 / m.halfTicks)); t.putInt("restart", m.restartSide);
        t.putIntArray("goals", m.goals); t.putIntArray("shots", m.shots); t.putIntArray("on", m.onTarget); t.putIntArray("poss", m.poss); t.putIntArray("pass", m.passes); t.putIntArray("ok", m.passOk);
        t.putIntArray("fouls", m.fouls); t.putIntArray("corners", m.corners); t.putIntArray("yellow", m.yellows); t.putIntArray("red", m.reds); t.putIntArray("saves", m.saves); t.putIntArray("offs", m.offs);
        ListTag l = new ListTag();
        for (String s : m.scorers) l.add(StringTag.valueOf(s));
        t.put("scorers", l);
        byte[] st = new byte[22], c = new byte[22];
        for (int i = 0; i < 22; i++) { st[i] = (byte) (m.all[i].stamina * 100); c[i] = (byte) m.all[i].yellow; }
        t.putByteArray("stam", st); t.putByteArray("cards", c);
        t.putBoolean("mine", m.taker != null && m.phase != Match.Phase.PLAY); t.putInt("taker", m.taker == null ? -1 : m.taker.id);
        return t;
    }
}
