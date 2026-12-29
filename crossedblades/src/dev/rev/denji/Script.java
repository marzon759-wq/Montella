package dev.rev.denji;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

class Script {
    static final int P = 0;
    static final int V = 1;
    static final int W = 2;
    static final int S = 3;
    static final int G = 4;
    static final int FINISHER = 0;
    static final int PURSUIT = 1;
    static final int CLINCH = 2;
    private int fatal = -1;
    final int form;
    final int kind;
    final int variant;
    final List<Script.Cut> cuts = new ArrayList<>();
    final List<Script.Ev> events = new ArrayList<>();
    int length;
    Script.Cut now;
    private static final Map<String, Integer> STRIDES = Map.ofEntries(
        Map.entry("s_dash", 12),
        Map.entry("s_flurry", 12),
        Map.entry("j_dash", 12),
        Map.entry("c_1_run", 20),
        Map.entry("c_2_sawrun", 20),
        Map.entry("c_3_gallop", 20),
        Map.entry("c_12_run", 20),
        Map.entry("c_13_drag", 20),
        Map.entry("c_14_blur", 10),
        Map.entry("c_15_faceplant", 20),
        Map.entry("c_22_carry", 20)
    );
    private static Script[] cache = new Script[0];
    private List<Script.Pt> marks;

    synchronized int fatal() {
        if (this.fatal < 0) {
            int hit = 0;
            int end = 0;

            for (Script.Ev e : this.events) {
                if (e.kind == Script.Kind.HIT) {
                    hit = Math.max(hit, e.t);
                }

                if (e.kind == Script.Kind.FINAL || e.kind == Script.Kind.END) {
                    end = Math.max(end, e.t);
                }
            }

            this.fatal = end > 0 ? end : hit;
        }

        return this.fatal;
    }

    int opening() {
        return Math.max(3, this.fatal() - (this.kind == 0 ? 15 : 11));
    }

    static Script.Cam on(double mix) {
        Script.Cam c = new Script.Cam();
        c.mix = (float)mix;
        return c;
    }

    Script(int kind, int form, int variant) {
        this.kind = kind;
        this.form = form;
        this.variant = variant;
    }

    static Script.Pt pt(int at, double f, double u, double s) {
        return new Script.Pt(at, f, u, s);
    }

    static Script.Pt pt(int at) {
        return new Script.Pt(at, 0.0, 0.0, 0.0);
    }

    Script.Cut cut(int len) {
        Script.Cut c = new Script.Cut();
        c.start = this.length;
        c.len = len;
        if (this.now != null) {
            c.actor = still(this.now.actor);
            c.victim = still(this.now.victim);
            c.pose = this.now.pose;
            c.clip = this.now.clip;
            c.from = c.to = this.now.to;
        } else {
            c.a(pt(0));
            c.v(pt(1));
        }

        this.cuts.add(c);
        this.length += len;
        return this.now = c;
    }

    private static Script.Path still(Script.Path p) {
        return new Script.Path(p.b, p.b, Script.Ease.LINEAR, 0.0, 0.0, 0.0);
    }

    Script ev(int dt, Script.Kind k, double power, Script.Pt at, int arg, String cue) {
        this.events.add(new Script.Ev(this.now.start + dt, k, (float)power, at, arg, cue));
        return this;
    }

    Script ev(int dt, Script.Kind k, double power) {
        return this.ev(dt, k, power, null, 0, null);
    }

    Script ev(int dt, Script.Kind k, double power, int arg) {
        return this.ev(dt, k, power, null, arg, null);
    }

    Script boom(int dt, double r, Script.Pt at) {
        return this.ev(dt, Script.Kind.BOOM, r, at, 0, null);
    }

    Script hit(int dt, double share) {
        return this.ev(dt, Script.Kind.HIT, share);
    }

    Script cue(int dt, String s, double pitch) {
        return this.ev(dt, Script.Kind.SOUND, pitch, null, 0, s);
    }

    Script art(int dt, String name, double power, Script.Pt at, int life) {
        return this.ev(dt, Script.Kind.ART, power, at, life, name);
    }

    Script.Cut at(float t) {
        Script.Cut c = this.cuts.get(0);

        for (Script.Cut x : this.cuts) {
            if (!(t >= (float)x.start)) {
                break;
            }

            c = x;
        }

        return c;
    }

    static double ease(Script.Ease e, double k) {
        k = Mth.clamp(k, 0.0, 1.0);

        return switch (e) {
            case LINEAR -> k;
            case IN -> k * k * k;
            case OUT -> 1.0 - Math.pow(1.0 - k, 3.0);
            case IO -> k * k * (3.0 - 2.0 * k);
            case SNAP -> 1.0 - Math.pow(1.0 - k, 7.0);
        };
    }

    static double sink(Level l, Script.Cut c, int form, Vec3 at, double was) {
        double want = 0.0;
        if ((Scenes.grounded(form) || Jin.is(form) || Sung.is(form) || Luffy.is(form)) && c.actor.a.u <= 0.6 && c.actor.b.u <= 0.6 && c.actor.arc == 0.0) {
            MutableBlockPos p = new MutableBlockPos();
            int y = Mth.floor(at.y + 0.05);
            int n = 1;

            while (n <= 6 && l.getBlockState(p.set(Mth.floor(at.x), y - n, Mth.floor(at.z))).getCollisionShape(l, p).isEmpty()) {
                n++;
            }

            if (n > 1 && n <= 6) {
                want = at.y - ((double)(y - n) + l.getBlockState(p).getCollisionShape(l, p).max(Axis.Y));
            }
        }

        return was + Mth.clamp(want - was, -0.7, 0.7);
    }

    static double phase(Script.Cut c, float t) {
        return c.len <= 0 ? 1.0 : (double)Mth.clamp((t - (float)c.start) / (float)c.len, 0.0F, 1.0F);
    }

    static float age(Script.Cut c, float t) {
        float a = Mth.lerp((float)phase(c, t), c.from, c.to);
        Integer round = STRIDES.get(c.clip);
        return round == null ? a : a % (float)round.intValue();
    }

    static synchronized Script of(int kind, int form, int variant) {
        int key = (kind * 128 + form) * 4 + (variant & 3);
        if (key >= cache.length) {
            cache = Arrays.copyOf(cache, key + 64);
        }

        if (cache[key] == null) {
            cache[key] = new Scenes(kind, form, variant & 3);
        }

        return cache[key];
    }

    void live() {
        int end = this.fatal();
        int old = this.length;
        int n = this.cuts.size();
        int[] from = new int[n];
        int[] keep = new int[n];
        int[] skip = new int[n];
        int[] at = new int[n];
        int t = 0;
        int after = 0;

        for (int i = 0; i < n; i++) {
            Script.Cut c = this.cuts.get(i);
            int first = 999;
            int lastBlow = -1;

            for (Script.Ev e : this.events) {
                if (e.t >= c.start
                    && e.t < c.start + c.len
                    && (
                        e.kind == Script.Kind.HIT
                            || e.kind == Script.Kind.END
                            || e.kind == Script.Kind.FINAL
                            || e.kind == Script.Kind.BOOM
                            || e.kind == Script.Kind.SLASH
                            || e.kind == Script.Kind.VANISH
                    )) {
                    first = Math.min(first, e.t - c.start);
                    lastBlow = Math.max(lastBlow, e.t - c.start);
                }
            }

            boolean moves = moving(c.actor) || moving(c.victim);
            int head = 0;
            int len = c.len;
            if (c.start > end) {
                len = Math.min(len, Math.max(0, 14 - after));
                after += len;
            } else {
                int lead = moves ? 15 : 7;
                int rest = c.start + c.len > end ? 12 : (moves ? 13 : 7);
                if (lastBlow < 0) {
                    head = Math.max(0, len - lead);
                } else {
                    head = Math.max(0, first - lead);
                    len = Math.min(len, lastBlow + rest);
                    if (c.start + c.len > end) {
                        after = Math.max(0, len - (end - c.start));
                    }
                }
            }

            from[i] = c.start;
            skip[i] = head;
            keep[i] = Math.max(0, len - head);
            at[i] = t;
            t += keep[i];
        }

        int total = t;
        IntUnaryOperator now = x -> {
            if (x >= old) {
                return total + x - old;
            } else {
                int ix = n - 1;

                while (ix > 0 && from[ix] > x) {
                    ix--;
                }

                return at[ix] + Mth.clamp(x - from[ix] - skip[ix], 0, Math.max(0, keep[ix] - 1));
            }
        };
        List<Script.Ev> all = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int quiet = -1;
        this.events.sort(Comparator.comparingInt(Script.Ev::t));

        for (Script.Ev ex : this.events) {
            int i = n - 1;

            while (i > 0 && from[i] > ex.t) {
                i--;
            }

            if (keep[i] != 0) {
                int q = now.applyAsInt(ex.t);
                int life = ex.arg;
                boolean voice = ex.kind == Script.Kind.SOUND && VoiceMix.voice(ex.cue);
                if (voice) {
                    q = Math.max(q, quiet);
                    if (q >= total) {
                        continue;
                    }

                    quiet = q + VoiceMix.length(ex.cue);
                }

                if (voice
                    || ex.kind != Script.Kind.SOUND && ex.kind != Script.Kind.RUMBLE && (ex.kind != Script.Kind.SHOCK || ex.at != null)
                    || seen.add(q + "/" + ex.kind + "/" + ex.cue)) {
                    if ((ex.kind == Script.Kind.ART && !"throwblade".equals(ex.cue) || ex.kind == Script.Kind.DOME) && ex.t < end - 2 && life > 12) {
                        life = Math.max(10, Math.min(life, now.applyAsInt(ex.t + life) - q));
                    }

                    all.add(new Script.Ev(q, ex.kind, ex.power, ex.at, life, ex.cue));
                }
            }
        }

        this.events.clear();
        this.events.addAll(all);
        this.events.sort(Comparator.comparingInt(Script.Ev::t));
        List<Script.Cut> left = new ArrayList<>();

        for (int i = 0; i < n; i++) {
            Script.Cut c = this.cuts.get(i);
            if (keep[i] != 0) {
                float rate = (c.to - c.from) / (float)c.len;
                c.from = c.from + rate * (float)skip[i];
                c.to = c.from + rate * (float)keep[i];
                c.start = at[i];
                c.len = keep[i];
                left.add(c);
            }
        }

        this.cuts.clear();
        this.cuts.addAll(left);
        this.length = total;
        this.fatal = -1;
    }

    private static boolean moving(Script.Path p) {
        return p.orbit > 0.0 || p.a.at != p.b.at || Math.abs(p.a.f - p.b.f) + Math.abs(p.a.u - p.b.u) + Math.abs(p.a.s - p.b.s) > 1.4;
    }

    synchronized List<Script.Pt> marks() {
        if (this.marks == null) {
            LinkedHashSet<Script.Pt> all = new LinkedHashSet<>();

            for (Script.Cut c : this.cuts) {
                for (Script.Path p : new Script.Path[]{c.actor, c.victim}) {
                    all.add(p.a);
                    all.add(p.b);
                }
            }

            for (Script.Ev e : this.events) {
                if (e.at != null) {
                    all.add(e.at);
                }
            }

            all.removeIf(px -> px.at == 3 || px.u >= 6.0 || Math.abs(px.f) + Math.abs(px.s) < 0.3);
            this.marks = new ArrayList<>(all);
        }

        return this.marks;
    }

    static float swing(String clip) {
        return switch (clip) {
            case "slash1", "slash2" -> 4.0F;
            case "slash3" -> 7.0F;
            case "slash4" -> 5.0F;
            case "slash5" -> 9.0F;
            case "smash" -> 13.0F;
            case "lunge" -> 6.0F;
            case "dash" -> 5.0F;
            case "c_uppercut" -> 7.0F;
            case "c_haymaker" -> 6.0F;
            case "c_raise" -> 8.0F;
            default -> 6.0F;
        };
    }

    static float tail(String clip) {
        return switch (clip) {
            case "slash1", "slash2" -> 9.0F;
            case "slash3" -> 13.0F;
            case "slash4" -> 11.0F;
            case "slash5" -> 17.0F;
            case "smash" -> 21.0F;
            case "lunge", "dash" -> 13.0F;
            case "c_raise" -> 20.0F;
            default -> 14.0F;
        };
    }

    static final class Cam {
        float mix;
        float look = 1.05F;
        float a0 = 90.0F;
        float a1 = 90.0F;
        float d0 = 5.0F;
        float d1 = 5.0F;
        float h0 = 1.0F;
        float h1 = 1.0F;
        float fov0 = 1.0F;
        float fov1 = 1.0F;
        float r0;
        float r1;
        int mode;
        boolean flow;

        Cam() {
        }

        Script.Cam ang(double a, double b) {
            this.a0 = (float)a;
            this.a1 = (float)b;
            return this;
        }

        Script.Cam dist(double a, double b) {
            this.d0 = (float)a;
            this.d1 = (float)b;
            return this;
        }

        Script.Cam high(double a, double b) {
            this.h0 = (float)a;
            this.h1 = (float)b;
            return this;
        }

        Script.Cam lens(double a, double b) {
            this.fov0 = (float)a;
            this.fov1 = (float)b;
            return this;
        }

        Script.Cam roll(double a, double b) {
            this.r0 = (float)a;
            this.r1 = (float)b;
            return this;
        }

        Script.Cam look(double y) {
            this.look = (float)y;
            return this;
        }

        Script.Cam still() {
            this.mode = 1;
            return this;
        }

        Script.Cam await() {
            this.mode = 2;
            return this;
        }

        Script.Cam flow() {
            this.flow = true;
            return this;
        }
    }

    static final class Cut {
        int start;
        int len;
        Script.Path actor;
        Script.Path victim;
        String clip = "c_hover";
        float from;
        float to;
        Script.Pose pose = Script.Pose.HURT;
        float spin;
        float tilt;
        float lines;
        boolean drill;
        boolean hidden;
        boolean bare;
        float turn;
        Script.Cam cam = Script.on(0.5);

        Cut() {
        }

        Script.Cut a(Script.Pt p) {
            return this.a(p, p, Script.Ease.LINEAR, 0.0);
        }

        Script.Cut a(Script.Pt p, Script.Pt q, Script.Ease e, double arc) {
            this.actor = new Script.Path(p, q, e, arc, 0.0, 0.0);
            return this;
        }

        Script.Cut v(Script.Pt p) {
            return this.v(p, p, Script.Ease.LINEAR, 0.0);
        }

        Script.Cut v(Script.Pt p, Script.Pt q, Script.Ease e, double arc) {
            this.victim = new Script.Path(p, q, e, arc, 0.0, 0.0);
            return this;
        }

        Script.Cut vOrbit(Script.Pt centre, double radius, double turns) {
            this.victim = new Script.Path(centre, centre, Script.Ease.IN, 0.0, radius, turns);
            return this;
        }

        Script.Cut clip(String c, double a, double b) {
            this.clip = c;
            this.from = (float)a;
            this.to = (float)b;
            return this;
        }

        Script.Cut pose(Script.Pose p) {
            this.pose = p;
            return this;
        }

        Script.Cut pose(Script.Pose p, double s) {
            this.pose = p;
            this.spin = (float)s;
            return this;
        }

        Script.Cut tilt(double t) {
            this.tilt = (float)t;
            return this;
        }

        Script.Cut drill() {
            this.drill = true;
            return this;
        }

        Script.Cut lines(double p) {
            this.lines = (float)p;
            return this;
        }

        Script.Cut hide() {
            this.hidden = true;
            return this;
        }

        Script.Cut away() {
            return this.turn(180.0);
        }

        Script.Cut turn(double deg) {
            this.turn = (float)deg;
            return this;
        }

        Script.Cut bare() {
            this.bare = true;
            return this;
        }

        Script.Cut aOrbit(Script.Pt centre, double radius, double turns, Script.Ease e) {
            this.actor = new Script.Path(centre, centre, e, 0.0, radius, turns);
            return this;
        }

        Script.Cut cam(Script.Cam c) {
            this.cam = c;
            return this;
        }
    }

    static enum Ease {
        LINEAR,
        IN,
        OUT,
        IO,
        SNAP;

        private Ease() {
        }
    }

    static record Ev(int t, Script.Kind kind, float power, Script.Pt at, int arg, String cue) {
    }

    static record Ground(Vec3[] at, float yaw, boolean dig, float[] lift, Script script) {
        private float rise(Script.Pt p) {
            if (this.lift != null && !(p.u >= 6.0)) {
                int i = this.script.marks().indexOf(p);
                float r = i >= 0 && i < this.lift.length ? this.lift[i] : 0.0F;
                return r > 0.0F ? (float)Math.max(0.0, (double)r - Math.max(0.0, p.u - 1.0)) : (p.u > 1.5 ? 0.0F : r);
            } else {
                return 0.0F;
            }
        }

        Vec3 dir() {
            return Vec3.directionFromRotation(0.0F, this.yaw);
        }

        Vec3 pos(Script.Pt p) {
            Vec3 d = this.dir();
            double u = p.u < 0.0 && !this.dig && p.at != 3 ? 0.0 : p.u;
            return this.at[p.at].add(d.x * p.f - d.z * p.s, u + (double)this.rise(p), d.z * p.f + d.x * p.s);
        }

        Vec3 along(Script.Path p, double k) {
            if (p.orbit > 0.0) {
                double a = Math.toRadians((double)this.yaw) + Script.ease(p.ease, k) * p.turns * Math.PI * 2.0;
                return this.pos(p.a).add(-Math.sin(a) * p.orbit, 0.12 * Math.sin(a * 2.0), Math.cos(a) * p.orbit);
            } else {
                double e = Script.ease(p.ease, k);
                Vec3 a = this.pos(p.a);
                Vec3 b = this.pos(p.b);
                return a.lerp(b, e).add(0.0, p.arc * 4.0 * e * (1.0 - e), 0.0);
            }
        }
    }

    static enum Kind {
        HIT,
        BOOM,
        SHOCK,
        VANISH,
        INVERT,
        WHITE,
        TITLE,
        AURA,
        SLASH,
        BOLT,
        BEAM,
        WAVE,
        PILLAR,
        DOME,
        CLONES,
        COFFIN,
        RODS,
        DRAGONS,
        SOUND,
        RUMBLE,
        SPARKS,
        FINAL,
        END,
        ART;

        private Kind() {
        }
    }

    static record Path(Script.Pt a, Script.Pt b, Script.Ease ease, double arc, double orbit, double turns) {
    }

    static enum Pose {
        STAND,
        HURT,
        FLY,
        TUMBLE,
        HELD,
        FALL,
        LIE,
        SLUMP,
        RISE,
        KNEEL;

        private Pose() {
        }
    }

    static record Pt(int at, double f, double u, double s) {
    }
}
