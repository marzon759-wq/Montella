package com.krolasyon.bloodsea2.client;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.krolasyon.bloodsea2.BloodSea2;
import com.krolasyon.bloodsea2.story.Stomach;
import com.krolasyon.bloodsea2.story.Story;
import com.krolasyon.bloodsea2.world.Regions;
import com.krolasyon.bloodsea2.world.SeaShape;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.io.File;
import java.io.FileWriter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Development only: writes the islands, the wreck, the lighthouses and the stomach out of the generated world as block
 * lists (and every place the story needs as coordinates), for the Bedrock add-on to be built from.
 */
public final class Export {
    private Export() {}

    record Box(String name, int x0, int y0, int z0, int x1, int y1, int z1) {}

    static final List<Box> BOXES = List.of(
            new Box("wreck", -80, 56, -80, 80, 130, 80),
            new Box("bone", -96, 56, -528, 96, 130, -336),
            new Box("reef", 340, 56, 20, 520, 130, 224),
            new Box("eye", -528, 56, 32, -336, 140, 208),
            new Box("deep", -128, 56, 332, 128, 90, 588),
            new Box("stomach", Stomach.OX - 12, Stomach.OY - 24, Stomach.OZ - 44, Stomach.OX + Stomach.LEN + 12, Stomach.OY + 24, Stomach.OZ + 28));

    public static void run(MinecraftServer s, File dir) {
        ServerLevel l = Story.sea(s);
        dir.mkdirs();
        try {
            for (Box b : BOXES) box(l, b, new File(dir, b.name() + ".json"));
            places(l, new File(dir, "places.json"));
            BloodSea2.LOG.info("[EXPORT] done in {}", dir);
        } catch (Exception e) {
            BloodSea2.LOG.error("[EXPORT] failed", e);
        }
    }

    static void box(ServerLevel l, Box b, File f) throws Exception {
        Map<String, Integer> pal = new HashMap<>();
        JsonArray palette = new JsonArray();
        StringBuilder blocks = new StringBuilder();
        int n = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = b.x0(); x <= b.x1(); x++)
            for (int z = b.z0(); z <= b.z1(); z++) {
                l.getChunk(x >> 4, z >> 4);
                for (int y = b.y0(); y <= b.y1(); y++) {
                    BlockState st = l.getBlockState(m.set(x, y, z));
                    if (st.isAir()) continue;
                    // open sea is laid by the add-on itself: only blood that is part of something (the hold, the pool) is kept
                    boolean hold = b.name().equals("wreck") && Math.abs(x) <= 26 && Math.abs(z - 36) <= 9;
                    if (!b.name().equals("stomach") && !hold && st.getBlock() == com.krolasyon.bloodsea2.registry.ModBlocks.BLOOD.get()) continue;
                    if (st.getBlock() == com.krolasyon.bloodsea2.registry.ModBlocks.BONE_COLLIDER.get()) continue;
                    String key = st.toString();
                    Integer idx = pal.get(key);
                    if (idx == null) { idx = pal.size(); pal.put(key, idx); palette.add(key); }
                    blocks.append(x - b.x0()).append(',').append(y - b.y0()).append(',').append(z - b.z0()).append(',').append(idx).append('\n');
                    n++;
                }
            }
        JsonObject o = new JsonObject();
        JsonArray org = new JsonArray(); org.add(b.x0()); org.add(b.y0()); org.add(b.z0());
        JsonArray size = new JsonArray(); size.add(b.x1() - b.x0() + 1); size.add(b.y1() - b.y0() + 1); size.add(b.z1() - b.z0() + 1);
        o.add("origin", org);
        o.add("size", size);
        o.add("palette", palette);
        try (FileWriter w = new FileWriter(f)) { w.write(new Gson().toJson(o)); }
        try (FileWriter w = new FileWriter(new File(f.getParentFile(), f.getName().replace(".json", ".blocks")))) { w.write(blocks.toString()); }
        BloodSea2.LOG.info("[EXPORT] {}: {} blocks, {} states", b.name(), n, pal.size());
    }

    static JsonArray v(BlockPos p) { JsonArray a = new JsonArray(); a.add(p.getX()); a.add(p.getY()); a.add(p.getZ()); return a; }

    static void places(ServerLevel l, File f) throws Exception {
        JsonObject o = new JsonObject();
        JsonArray oil = new JsonArray();
        for (SeaShape.Oil x : SeaShape.OIL) { JsonObject e = new JsonObject(); e.addProperty("isle", x.isle()); e.add("pos", v(SeaShape.oilPos(x))); oil.add(e); }
        o.add("oil", oil);
        JsonObject lamps = new JsonObject();
        JsonObject isles = new JsonObject();
        for (Regions.Isle i : Regions.ISLES) {
            String k = Regions.key(i.region());
            lamps.add(k, v(SeaShape.lampPos(i)));
            JsonArray a = new JsonArray(); a.add(i.x()); a.add(i.z()); a.add(i.r()); a.add(SeaShape.groundAt(i.x(), i.z()));
            isles.add(k, a);
        }
        o.add("lamps", lamps);
        o.add("isles", isles);
        o.add("radio", v(SeaShape.radioPos()));
        o.add("tank", v(SeaShape.radioPos().offset(0, -1, 2)));
        o.add("deep", v(new BlockPos(Regions.DEEP_X, Regions.SEA, Regions.DEEP_Z)));
        o.add("stomach_landing", v(Stomach.landing()));
        o.add("room", v(Stomach.roomPos()));
        o.add("heart", v(Stomach.heartPos()));
        o.add("heart_front", v(Stomach.heartFront(l)));
        var w = Story.world(l.getServer());
        o.add("pool", v(new BlockPos(w.getInt("pool_x"), w.getInt("pool_y"), w.getInt("pool_z"))));
        JsonArray giants = new JsonArray();
        for (int cx = -40; cx <= 40; cx++) for (int cz = -40; cz <= 40; cz++)
            for (SeaShape.Giant g : SeaShape.giantsIn(cx, cz)) {
                JsonObject e = new JsonObject();
                e.addProperty("v", g.variant()); e.addProperty("x", g.x()); e.addProperty("y", g.y()); e.addProperty("z", g.z()); e.addProperty("yaw", g.yaw());
                giants.add(e);
            }
        o.add("giants", giants);
        // the wake spots for the first arrivals, and Pip's
        o.add("sea", v(new BlockPos(0, Regions.SEA, 0)));
        try (FileWriter fw = new FileWriter(f)) { fw.write(new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(o)); }
    }
}
