package com.krolasyon.tidebell.story;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.world.phys.Vec3;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** A cutscene written as a timeline. Both sides read the same script: the client films it, the server moves the actors. */
public final class Cut {
    public record Shot(int at, Vec3 a, Vec3 la, Vec3 b, Vec3 lb, float fov) {}
    public record Say(int at, int len, String id, String who) {}
    public record Cue(int at, String op, String who, String arg, Vec3 to, float yaw, int len) {}
    public record Mark(int at, int len, Vec3 a, Vec3 b, float yaw) {}

    public final String id; public final List<Shot> shots = new ArrayList<>(); public final List<Say> says = new ArrayList<>(); public final List<Cue> cues = new ArrayList<>(); public final List<Mark> hero = new ArrayList<>();
    public int length; private int t;
    Cut(String id) { this.id = id; }

    private static JsonObject lines;
    public static JsonObject line(String id) {
        if (lines == null) try (var in = new InputStreamReader(Objects.requireNonNull(Cut.class.getResourceAsStream("/assets/tidebell/lines.json")), StandardCharsets.UTF_8)) { lines = JsonParser.parseReader(in).getAsJsonObject(); } catch (Exception e) { throw new RuntimeException(e); }
        return lines.getAsJsonObject(id);
    }
    static Vec3 v(double x, double y, double z) { return new Vec3(x, y, z); }
    /** the camera glides from one place and point of interest to another until the next shot */
    Cut shot(double fov, Vec3 a, Vec3 la, Vec3 b, Vec3 lb) { shots.add(new Shot(t, a, la, b, lb, (float) fov)); return this; }
    Cut still(double fov, Vec3 a, Vec3 la) { Vec3 d = la.subtract(a).normalize().scale(.35); return shot(fov, a, la, a.add(d), la); }
    /** a step aside for the camera of the last shot */
    Cut off(double x, double y, double z) { Shot q = shots.remove(shots.size() - 1); Vec3 d = v(x, y, z); shots.add(new Shot(q.at, q.a.add(d), q.la, q.b.add(d), q.lb, q.fov)); return this; }
    Cut say(String... ids) { for (String s : ids) { JsonObject o = line(s); int n = o.get("ticks").getAsInt(); says.add(new Say(t, n, s, o.get("who").getAsString())); t += n; } return this; }
    Cut wait(int n) { t += n; return this; }
    private Cut cue(String op, String who, String arg, Vec3 to, float yaw, int len) { cues.add(new Cue(t, op, who, arg, to, yaw, len)); return this; }
    Cut actor(String who, double x, double y, double z, double yaw) { return cue("spawn", who, "", v(x, y, z), (float) yaw, 0); }
    Cut anim(String who, String a) { return cue("anim", who, a, Vec3.ZERO, 0, 0); }
    Cut walk(String who, double x, double y, double z, int len) { return cue("walk", who, "", v(x, y, z), 0, len); }
    Cut face(String who, double yaw) { return cue("face", who, "", Vec3.ZERO, (float) yaw, 0); }
    Cut leave(String who) { return cue("leave", who, "", Vec3.ZERO, 0, 0); }
    Cut sfx(String s) { return cue("sfx", "", s, Vec3.ZERO, 0, 0); }
    Cut music(String s) { return cue("music", "", s, Vec3.ZERO, 0, 0); }
    Cut fade(boolean out, int len) { return cue(out ? "out" : "in", "", "", Vec3.ZERO, 0, len); }
    Cut title(String key) { return cue("title", "", key, Vec3.ZERO, 0, 0); }
    /** something the server does to the world */
    Cut fx(String s) { return cue("fx", "", s, Vec3.ZERO, 0, 0); }
    Cut hero(double x, double y, double z, double yaw) { hero.add(new Mark(t, 0, v(x, y, z), v(x, y, z), (float) yaw)); return this; }
    Cut heroTo(double x, double y, double z, int len) { Vec3 a = hero.get(hero.size() - 1).b, b = v(x, y, z), d = b.subtract(a); hero.add(new Mark(t, len, a, b, (float) Math.toDegrees(Math.atan2(-d.x, d.z)))); return this; }
    Cut end() { length = t; return this; }

    public Mark mark(double time) { Mark m = hero.get(0); for (Mark q : hero) if (q.at <= time) m = q; return m; }
    public Vec3 heroAt(double time) { Mark m = mark(time); return m.len == 0 ? m.b : m.a.lerp(m.b, Math.min(1, (time - m.at) / m.len)); }
}
