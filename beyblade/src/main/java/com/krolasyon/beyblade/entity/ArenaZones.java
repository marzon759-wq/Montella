package com.krolasyon.beyblade.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.entity.Entity;

public final class ArenaZones {
    public static final int SAND = 1;
    public static final int BURN = 2;
    public static final int CRATER = 3;
    public static final int CRACKS = 4;
    private static final int MAX = 16;
    private final List<ArenaZones.Zone> list = new ArrayList<>();
    private int nextId = 1;
    private String encoded = "";

    public List<ArenaZones.Zone> all() {
        return this.list;
    }

    public void add(int type, double x, double z, double r, long now, int life, int owner) {
        this.list.removeIf(zz -> zz.type == type && zz.dist(x, z) < 0.5 && r >= (double)zz.r * 0.8);
        this.list.add(new ArenaZones.Zone(this.nextId++, type, (float)x, (float)z, (float)r, now, life, owner));

        while (this.list.size() > 16) {
            this.list.remove(0);
        }
    }

    public boolean expire(long now) {
        return this.list.removeIf(z -> now - z.born > (long)z.life);
    }

    public void clear() {
        this.list.clear();
    }

    public String encode() {
        StringBuilder b = new StringBuilder();

        for (ArenaZones.Zone z : this.list) {
            b.append(String.format(Locale.ROOT, "%d,%d,%.2f,%.2f,%.2f,%d,%d,%d;", z.id, z.type, z.x, z.z, z.r, z.born, z.life, z.owner));
        }

        return b.toString();
    }

    public void decode(String s) {
        if (!s.equals(this.encoded)) {
            this.encoded = s;
            this.list.clear();

            for (String part : s.split(";")) {
                String[] f = part.split(",");
                if (f.length >= 8) {
                    try {
                        this.list
                            .add(
                                new ArenaZones.Zone(
                                    Integer.parseInt(f[0]),
                                    Integer.parseInt(f[1]),
                                    Float.parseFloat(f[2]),
                                    Float.parseFloat(f[3]),
                                    Float.parseFloat(f[4]),
                                    Long.parseLong(f[5]),
                                    Integer.parseInt(f[6]),
                                    Integer.parseInt(f[7])
                                )
                            );
                    } catch (NumberFormatException var8) {
                    }
                }
            }
        }
    }

    public ArenaZones.Zone at(double rx, double rz, int type, float now, Entity who) {
        ArenaZones.Zone best = null;
        double bd = 1.0;

        for (ArenaZones.Zone z : this.list) {
            if (z.type == type && (who == null || z.owner != who.getId())) {
                double d = z.dist(rx, rz);
                if (d < bd && z.strength(now) > 0.05F) {
                    bd = d;
                    best = z;
                }
            }
        }

        return best;
    }

    public static final class Zone {
        public final int id;
        public final int type;
        public final float x;
        public final float z;
        public final float r;
        public final long born;
        public final int life;
        public final int owner;

        Zone(int id, int type, float x, float z, float r, long born, int life, int owner) {
            this.id = id;
            this.type = type;
            this.x = x;
            this.z = z;
            this.r = r;
            this.born = born;
            this.life = life;
            this.owner = owner;
        }

        public float strength(float now) {
            float age = now - (float)this.born;
            if (!(age < 0.0F) && !(age > (float)this.life)) {
                float in = Math.min(1.0F, age / 12.0F);
                float out = Math.min(1.0F, ((float)this.life - age) / Math.min(200.0F, (float)this.life * 0.2F));
                return in * out;
            } else {
                return 0.0F;
            }
        }

        public double dist(double rx, double rz) {
            double dx = rx - (double)this.x;
            double dz = rz - (double)this.z;
            return Math.sqrt(dx * dx + dz * dz) / (double)this.r;
        }
    }
}
