package com.krolasyon.bloodsea2.story;

import com.krolasyon.bloodsea2.BloodSea2;
import com.krolasyon.bloodsea2.block.LampBlock;
import com.krolasyon.bloodsea2.compat.WorldStore;
import com.krolasyon.bloodsea2.entity.ActorEntity;
import com.krolasyon.bloodsea2.entity.LeviathanEntity;
import com.krolasyon.bloodsea2.entity.PipEntity;
import com.krolasyon.bloodsea2.entity.RaftEntity;
import com.krolasyon.bloodsea2.game.Blood;
import com.krolasyon.bloodsea2.game.SeaEvents;
import com.krolasyon.bloodsea2.net.Msg;
import com.krolasyon.bloodsea2.net.Net;
import com.krolasyon.bloodsea2.registry.ModBlocks;
import com.krolasyon.bloodsea2.registry.ModEntities;
import com.krolasyon.bloodsea2.registry.ModItems;
import com.krolasyon.bloodsea2.registry.ModSounds;
import com.krolasyon.bloodsea2.world.Regions;
import com.krolasyon.bloodsea2.world.Regions.Isle;
import com.krolasyon.bloodsea2.world.SeaShape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The story of the Red Shore. There are no cutscenes: everything happens in the world, in front of the players, and
 * the story belongs to the world, so 1 to 4 players share it (one radio, one set of lighthouses, one Leviathan).
 *
 * wake     - the survivors wake on the beach by the wreck of the Margaret; a radio is crackling in her wheelhouse
 * lights   - Anna, on the radio: light the four lighthouses. Three cans of oil on each island; one thing guards each
 * deep     - the four beams bend and cross over the Deep; a man's voice on the radio; go there
 * stomach  - the Leviathan rises and swallows them; inside, the bones of what it ate, a white room, and Elias
 * end      - one of the three endings, chosen by doing it
 */
public final class Story {
    private Story() {}

    // ================================================================== the shared state
    public static CompoundTag world(MinecraftServer s) { return WorldStore.of(s).tag; }

    public static String stage(MinecraftServer s) { return world(s).getString("stage"); }

    public static boolean running(MinecraftServer s) {
        String st = stage(s);
        return !st.isEmpty() && !st.equals("done");
    }

    static void stage(MinecraftServer s, String st) {
        world(s).putString("stage", st);
        WorldStore.of(s).setDirty();
        BloodSea2.LOG.info("[STORY] stage -> {}", st);
        for (ServerPlayer p : players(s)) Blood.sync(p);
    }

    /** true the first time only (shared by everyone) */
    static boolean once(MinecraftServer s, String flag) {
        CompoundTag f = world(s).getCompound("flags");
        if (f.getBoolean(flag)) return false;
        f.putBoolean(flag, true);
        world(s).put("flags", f);
        WorldStore.of(s).setDirty();
        return true;
    }

    static boolean flag(MinecraftServer s, String flag) { return world(s).getCompound("flags").getBoolean(flag); }

    /** the players in the story: everyone on the server who is in the sea (or in the stomach under it) */
    public static List<ServerPlayer> players(MinecraftServer s) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : s.getPlayerList().getPlayers()) if (SeaEvents.inSea(p) && !p.isSpectator()) out.add(p);
        return out;
    }

    public static ServerLevel sea(MinecraftServer s) { return s.getLevel(SeaEvents.SEA); }

    // ---- oil and lamps
    public static int oil(MinecraftServer s, String isle) { return world(s).getCompound("oil").getInt(isle); }

    public static boolean lit(MinecraftServer s, String isle) { return world(s).getCompound("lit").getBoolean(isle); }

    public static int litCount(MinecraftServer s) {
        int n = 0;
        for (Isle i : Regions.ISLES) if (lit(s, Regions.key(i.region()))) n++;
        return n;
    }

    static boolean taken(MinecraftServer s, SeaShape.Oil o) { return world(s).getCompound("taken").getBoolean(o.x() + "," + o.z()); }

    // ================================================================== talking to the players
    public static void say(ServerPlayer p, String key) { Net.toPlayer(p, Msg.of("say").s("key", key)); }

    public static void sayAll(MinecraftServer s, String key) { for (ServerPlayer p : players(s)) say(p, key); }

    /** lines one after another, each when the last has had time to be read */
    public static void lines(MinecraftServer s, int gap, String... keys) {
        int t = 0;
        for (String k : keys) {
            later(t, () -> sayAll(s, k));
            t += Lines.ticks(k) + gap;
        }
    }

    static int length(String... keys) {
        int t = 0;
        for (String k : keys) t += Lines.ticks(k) + 10;
        return t;
    }

    /** Anna on the radio: the static, then her voice */
    public static void radio(MinecraftServer s, String... keys) {
        for (ServerPlayer p : players(s)) {
            p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("radio_on"), SoundSource.VOICE, 0.9f, 1f);
            Net.toPlayer(p, Msg.of("radio").i("ticks", length(keys) + 30));
        }
        later(14, () -> lines(s, 10, keys));
    }

    public static void card(ServerPlayer p, String key) {
        CompoundTag seen = p.getPersistentData().getCompound("bloodsea2_cards");
        if (seen.getBoolean(key)) return;
        seen.putBoolean(key, true);
        p.getPersistentData().put("bloodsea2_cards", seen);
        Net.toPlayer(p, Msg.of("card").s("key", key));
        p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.7f);
    }

    public static void cardAll(MinecraftServer s, String key) { for (ServerPlayer p : players(s)) card(p, key); }

    static void fade(ServerPlayer p, int rgb, int in, int hold, int out) {
        Net.toPlayer(p, Msg.of("fade").i("rgb", rgb).i("in", in).i("hold", hold).i("out", out));
    }

    static void shake(ServerPlayer p, int ticks) { Net.toPlayer(p, Msg.of("shake").i("ticks", ticks)); }

    /** the objective everyone sees, and where its marker points */
    static void obj(MinecraftServer s, String key, String arg, BlockPos goal) {
        CompoundTag w = world(s);
        w.putString("obj", key);
        w.putString("obj_a", arg == null ? "" : arg);
        if (goal != null) { w.putBoolean("goal", true); w.putInt("gx", goal.getX()); w.putInt("gy", goal.getY()); w.putInt("gz", goal.getZ()); }
        else w.putBoolean("goal", false);
        WorldStore.of(s).setDirty();
        for (ServerPlayer p : players(s)) sendObj(p);
    }

    public static void sendObj(ServerPlayer p) {
        CompoundTag w = world(p.server);
        if (!running(p.server)) {
            Net.toPlayer(p, Msg.of("obj").s("key", "").s("a", ""));
            Net.toPlayer(p, Msg.of("goal").b("on", false));
            return;
        }
        Net.toPlayer(p, Msg.of("obj").s("key", w.getString("obj")).s("a", w.getString("obj_a")));
        BlockPos g = goalFor(p);
        Net.toPlayer(p, Msg.of("goal").b("on", g != null).i("x", g == null ? 0 : g.getX()).i("y", g == null ? 0 : g.getY()).i("z", g == null ? 0 : g.getZ()));
    }

    /** the marker: the shared goal, or while lighting lamps the nearest thing still to do */
    static BlockPos goalFor(ServerPlayer p) {
        CompoundTag w = world(p.server);
        String st = stage(p.server);
        if (st.equals("lights")) {
            Isle here = Regions.isle(Regions.at(p.getX(), p.getZ()));
            if (here != null && !lit(p.server, Regions.key(here.region()))) return islandGoal(p.server, here, p);
            // at sea: the nearest island not yet lit
            Isle best = null;
            double bd = 1e9;
            for (Isle i : Regions.ISLES) {
                if (lit(p.server, Regions.key(i.region()))) continue;
                double d = i.dist(p.getX(), p.getZ());
                if (d < bd) { bd = d; best = i; }
            }
            return best == null ? null : new BlockPos(best.x(), Regions.SEA + 2, best.z());
        }
        if (st.equals("wake") && flag(p.server, "radio")) return islandGoal(p.server, Regions.WRECK, p);
        return w.getBoolean("goal") ? new BlockPos(w.getInt("gx"), w.getInt("gy"), w.getInt("gz")) : null;
    }

    /** on an island: the nearest oil can left, or the lamp once there are three */
    static BlockPos islandGoal(MinecraftServer s, Isle i, ServerPlayer p) {
        String k = Regions.key(i.region());
        if (oil(s, k) >= 3) return SeaShape.lampPos(i);
        BlockPos best = null;
        double bd = 1e9;
        for (SeaShape.Oil o : SeaShape.OIL) {
            if (!o.isle().equals(k) || taken(s, o)) continue;
            BlockPos q = SeaShape.oilPos(o);
            double d = q.distToCenterSqr(p.getX(), p.getY(), p.getZ());
            if (d < bd) { bd = d; best = q; }
        }
        return best;
    }

    /** an oil can still lying about near pos, for Pip */
    public static BlockPos oilNear(ServerLevel l, BlockPos pos, double r) {
        MinecraftServer s = l.getServer();
        String st = stage(s);
        if (!st.equals("wake") && !st.equals("lights")) return null;
        for (SeaShape.Oil o : SeaShape.OIL) {
            if (taken(s, o)) continue;
            BlockPos q = SeaShape.oilPos(o);
            if (q.distSqr(pos) < r * r) return q;
        }
        return null;
    }

    // ================================================================== the clock
    private static final List<Object[]> LATER = new ArrayList<>();
    private static long clock;

    public static void later(int ticks, Runnable r) { synchronized (LATER) { LATER.add(new Object[]{clock + Math.max(0, ticks), r}); } }

    public static void serverTick(MinecraftServer server) {
        clock++;
        List<Runnable> due = new ArrayList<>();
        synchronized (LATER) {
            LATER.removeIf(o -> {
                if ((long) o[0] <= clock) { due.add((Runnable) o[1]); return true; }
                return false;
            });
        }
        for (Runnable r : due) {
            try { r.run(); } catch (Exception e) { BloodSea2.LOG.error("[STORY] scheduled task failed", e); }
        }
        if (clock % 20 == 0 && running(server)) worldTick(server);
        Stomach.serverTick(server);
    }

    // ================================================================== the beginning
    /** a new world: everyone goes to the Red Shore and wakes on the beach by the wreck */
    public static void start(MinecraftServer s) {
        if (running(s) || stage(s).equals("done")) return;
        ServerLevel sea = sea(s);
        if (sea == null) return;
        stage(s, "wake");
        s.overworld().setDayTime(23200);  // the grey before dawn
        obj(s, "wake", "", SeaShape.radioPos());
        for (ServerPlayer p : s.getPlayerList().getPlayers()) arrive(p);
        later(120, () -> lines(s, 20, "w.1", "w.2"));
        later(120 + length("w.1", "w.2") + 30, () -> {
            if (flag(s, "radio")) return;
            sayAll(s, "w.3");
            obj(s, "radio", "", SeaShape.radioPos());
        });
        BloodSea2.LOG.info("[STORY] started");
    }

    /** a player comes into the story (at the start, or joining later): on the beach by the wreck */
    public static void arrive(ServerPlayer p) {
        ServerLevel sea = sea(p.server);
        int n = sea.players().size();
        double x = -4 + (n % 4) * 2.2, z = 26.5 - (n / 4) * 2;
        sea.getChunkAt(BlockPos.containing(x, 64, z));
        int y = SeaShape.top((int) Math.floor(x), (int) Math.floor(z));
        if (p.isSpectator() || p.gameMode.getGameModeForPlayer() == GameType.SPECTATOR) p.setGameMode(GameType.SURVIVAL);
        p.teleportTo(sea, x + 0.5, y + 0.1, z + 0.5, 150f, 10f);
        p.setRespawnPosition(SeaEvents.SEA, BlockPos.containing(x, y, z), 150f, true, false);
        fade(p, 0x000000, 1, 50, 70);
        p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 2, false, false));
        p.getInventory().add(new ItemStack(net.minecraft.world.item.Items.BREAD, 4));
        Blood.sync(p);
        later(5, () -> sendObj(p));
        if (n > 0) later(60, () -> say(p, "w.join"));
        later(900, () -> app(p));
        pip(sea);
    }

    /** once per player, a quiet line in the chat with the app this is brought to you by (click to open) */
    static void app(ServerPlayer p) {
        if (p.hasDisconnected() || p.getPersistentData().getBoolean("bloodsea2_app")) return;
        p.getPersistentData().putBoolean("bloodsea2_app", true);
        String url = "https://play.google.com/store/apps/details?id=com.kyvix.photoeditor&hl=tr";
        net.minecraft.network.chat.MutableComponent link = net.minecraft.network.chat.Component.translatable("bs2.app.link")
                .withStyle(st -> st.withColor(0xE8B060).withUnderlined(true)
                        .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.OPEN_URL, url))
                        .withHoverEvent(new net.minecraft.network.chat.HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, net.minecraft.network.chat.Component.literal(url))));
        p.sendSystemMessage(net.minecraft.network.chat.Component.translatable("bs2.app.by").withStyle(st -> st.withColor(0x9A7A6A)).append(" ").append(link));
    }

    /** Pip is on the Margaret's deck, waiting, as she has been since the first game */
    static PipEntity pip(ServerLevel sea) {
        for (PipEntity c : sea.getEntitiesOfClass(PipEntity.class, new AABB(-4000, -64, -4000, 4000, 320, 4000))) return c;
        PipEntity c = ModEntities.PIP.get().create(sea);
        if (c == null) return null;
        c.moveTo(-8.5, SeaShape.top(-8, 33) + 0.1, 33.5, 90f, 0f);
        sea.addFreshEntity(c);
        return c;
    }

    // ================================================================== things the players do
    /** a right click on one of the story's blocks; true when it was one */
    public static boolean use(ServerPlayer p, BlockPos pos) {
        MinecraftServer s = p.server;
        var b = p.level().getBlockState(pos).getBlock();
        if (b == ModBlocks.RADIO.get()) { onRadio(p); return true; }
        if (b == ModBlocks.OIL_CAN.get()) { onOil(p, pos); return true; }
        if (b == ModBlocks.LAMP.get()) { onLamp(p, pos); return true; }
        if (b == ModBlocks.WATER_TANK.get()) { Blood.drink(p); return true; }
        return Stomach.use(p, pos);
    }

    static void onRadio(ServerPlayer p) {
        MinecraftServer s = p.server;
        if (!running(s)) return;
        if (once(s, "radio")) {
            BloodSea2.LOG.info("[STORY] radio answered by {}", p.getName().getString());
            radio(s, "a.1", "a.2", "a.3", "a.4", "a.5", "a.6", "a.7");
            int t = length("a.1", "a.2", "a.3", "a.4", "a.5", "a.6", "a.7") + 20;
            later(t, () -> {
                if (stage(s).equals("wake") && !lit(s, "wreck")) obj(s, "oil", "§e" + oil(s, "wreck") + "/3", null);
                for (ServerPlayer q : players(s)) {
                    q.getInventory().add(new ItemStack(ModItems.FLARE.get(), 3));
                    card(q, "lighthouse");
                }
                later(320, () -> cardAll(s, "flare"));
            });
            return;
        }
        // later: whatever Anna has to say now
        String st = stage(s);
        String k = switch (st) {
            case "wake" -> "r.wake";
            case "lights" -> "r.lights" + Math.min(3, litCount(s));
            case "deep" -> "r.deep";
            default -> "r.static";
        };
        if (s.getTickCount() - world(s).getInt("radio_t") > 200) {
            world(s).putInt("radio_t", s.getTickCount());
            radio(s, k);
        }
    }

    static void onOil(ServerPlayer p, BlockPos pos) {
        MinecraftServer s = p.server;
        if (!running(s)) return;
        SeaShape.Oil found = null;
        for (SeaShape.Oil o : SeaShape.OIL) if (o.x() == pos.getX() && o.z() == pos.getZ()) found = o;
        p.level().removeBlock(pos, false);
        p.level().playSound(null, pos, SoundEvents.BUCKET_FILL_LAVA, SoundSource.PLAYERS, 1f, 0.8f);
        if (found == null) return;
        CompoundTag taken = world(s).getCompound("taken");
        taken.putBoolean(found.x() + "," + found.z(), true);
        world(s).put("taken", taken);
        CompoundTag oil = world(s).getCompound("oil");
        int n = oil.getInt(found.isle()) + 1;
        oil.putInt(found.isle(), n);
        world(s).put("oil", oil);
        WorldStore.of(s).setDirty();
        BloodSea2.LOG.info("[STORY] oil {} {}/3 by {}", found.isle(), n, p.getName().getString());
        for (ServerPlayer q : players(s)) Net.toPlayer(q, Msg.of("oil").s("isle", found.isle()).i("n", n).s("who", p.getName().getString()));
        if (n >= 3) {
            sayAll(s, "t.oil3");
            Isle i = Regions.isle(found.isle());
            if (i != null && Blood.level(p) >= 0) obj(s, "lamp", "isle." + found.isle(), SeaShape.lampPos(i));
        } else refreshObj(s);
        // the thing on this island has heard the tin
        com.krolasyon.bloodsea2.game.Creatures.noise(p, 30);
    }

    static void onLamp(ServerPlayer p, BlockPos pos) {
        MinecraftServer s = p.server;
        if (!running(s)) return;
        Isle isle = null;
        for (Isle i : Regions.ISLES) if (Math.abs(i.lx() - pos.getX()) <= 1 && Math.abs(i.lz() - pos.getZ()) <= 1) isle = i;
        if (isle == null) return;
        String k = Regions.key(isle.region());
        if (lit(s, k)) return;
        if (!flag(s, "radio")) { say(p, "t.lamp_cold"); return; }
        if (oil(s, k) < 3) {
            Net.toPlayer(p, Msg.of("bar").s("key", "bs2.bar.need_oil").s("a", String.valueOf(oil(s, k))));
            return;
        }
        light(s, isle, p);
    }

    /** a lamp lit: it burns, its beam goes out over the sea, Anna sees it */
    public static void light(MinecraftServer s, Isle isle, ServerPlayer by) {
        String k = Regions.key(isle.region());
        CompoundTag lit = world(s).getCompound("lit");
        lit.putBoolean(k, true);
        world(s).put("lit", lit);
        WorldStore.of(s).setDirty();
        ServerLevel sea = sea(s);
        BlockPos lp = SeaShape.lampPos(isle);
        sea.setBlock(lp, ModBlocks.LAMP.get().defaultBlockState().setValue(LampBlock.LIT, true), 3);
        sea.playSound(null, lp, ModSounds.get("lamp_light"), SoundSource.BLOCKS, 3f, 1f);
        sea.sendParticles(ParticleTypes.FLAME, lp.getX() + 0.5, lp.getY() + 0.5, lp.getZ() + 0.5, 60, 0.6, 0.6, 0.6, 0.05);
        int n = litCount(s);
        BloodSea2.LOG.info("[STORY] lighthouse {} lit ({} of 4) by {}", k, n, by == null ? "-" : by.getName().getString());
        beams(s);
        for (ServerPlayer p : players(s)) {
            Net.toPlayer(p, Msg.of("title").s("t", "bs2.title.lit").s("s", "isle." + k).s("a", n + "|4"));
            Blood.add(p, -10);   // the light burns some of it out of you
        }
        com.krolasyon.bloodsea2.game.Creatures.lampLit(sea, isle);
        if (isle == Regions.WRECK && stage(s).equals("wake")) {
            stage(s, "lights");
            later(80, () -> radio(s, "l.1", "l.2", "l.3", "l.4", "l.5"));
            later(80 + length("l.1", "l.2", "l.3", "l.4", "l.5") + 30, () -> {
                refreshObj(s);
                raftAtWreck(s);
                cardAll(s, "raft");
            });
            return;
        }
        if (n >= 4) {
            later(100, () -> deep(s));
            return;
        }
        later(80, () -> {
            radio(s, "l.lit" + Math.min(3, n));
            refreshObj(s);
        });
    }

    /** the objective for lighting lamps, with what is left */
    static void refreshObj(MinecraftServer s) {
        String st = stage(s);
        if (st.equals("wake")) { obj(s, "oil", "§e" + oil(s, "wreck") + "/3", null); return; }
        if (!st.equals("lights")) return;
        StringBuilder a = new StringBuilder();
        for (Isle i : new Isle[]{Regions.BONE, Regions.REEF, Regions.EYE}) {
            String k = Regions.key(i.region());
            a.append(lit(s, k) ? "§a✔" : "§e" + oil(s, k) + "/3").append("|");
        }
        obj(s, "lights", a.toString(), null);
    }

    public static void beams(MinecraftServer s) {
        int mask = 0;
        for (int i = 0; i < Regions.ISLES.length; i++) if (lit(s, Regions.key(Regions.ISLES[i].region()))) mask |= 1 << i;
        boolean cross = litCount(s) >= 4 && !stage(s).equals("done");
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            Net.toPlayer(p, Msg.of("beams").i("mask", mask).b("cross", cross));
            int i = 0;
            for (Isle isle : Regions.ISLES) {
                BlockPos lp = SeaShape.lampPos(isle);
                Net.toPlayer(p, Msg.of("lamp").i("i", i++).i("x", lp.getX()).i("y", lp.getY()).i("z", lp.getZ()));
            }
        }
    }

    /** the first lamp is lit: the Margaret's raft is lying on the beach by her */
    static void raftAtWreck(MinecraftServer s) {
        ServerLevel sea = sea(s);
        if (!sea.getEntitiesOfClass(RaftEntity.class, new AABB(-60, 40, -60, 60, 90, 90)).isEmpty()) return;
        RaftEntity r = ModEntities.RAFT.get().create(sea);
        if (r == null) return;
        r.moveTo(-6.5, RaftEntity.Y, 52.5, 180f, 0f);
        sea.addFreshEntity(r);
    }

    // ================================================================== the Deep
    static void deep(MinecraftServer s) {
        stage(s, "deep");
        beams(s);
        for (ServerPlayer p : players(s)) {
            p.getInventory().add(new ItemStack(ModItems.FLAME.get()));
            shake(p, 40);
        }
        radio(s, "d.1", "d.2", "d.3");
        int t = length("d.1", "d.2", "d.3") + 40;
        // and then someone else on the radio
        later(t, () -> {
            for (ServerPlayer p : players(s)) {
                p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("radio_on"), SoundSource.VOICE, 1f, 0.7f);
                Net.toPlayer(p, Msg.of("radio").i("ticks", 120));
            }
            later(20, () -> sayAll(s, "d.elias"));
        });
        later(t + 150, () -> radio(s, "d.4", "d.5", "d.6"));
        later(t + 150 + length("d.4", "d.5", "d.6") + 20, () -> {
            obj(s, "deep", "", new BlockPos(Regions.DEEP_X, Regions.SEA + 2, Regions.DEEP_Z));
            cardAll(s, "flame");
        });
    }

    // ================================================================== once a second
    static void worldTick(MinecraftServer s) {
        String st = stage(s);
        ServerLevel sea = sea(s);
        for (ServerPlayer p : players(s)) {
            if (s.getTickCount() % 100 == 0) sendObj(p);
            Isle here = Regions.isle(Regions.at(p.getX(), p.getZ()));
            // a first visit to an island: what lives there, and its one rule
            if (here != null && here != Regions.WRECK && (st.equals("lights") || st.equals("deep"))) {
                String k = Regions.key(here.region());
                if (here.dist(p.getX(), p.getZ()) < here.r() + 40 && once(s, "arrive_" + k)) {
                    radio(s, "i." + k);
                    later(length("i." + k) + 30, () -> cardAll(s, k));
                }
            }
        }
        // the cans: any that should be there and are not (an older world) are put back; the ones left glint now and then
        if (st.equals("wake") || st.equals("lights")) for (SeaShape.Oil o : SeaShape.OIL) {
            if (taken(s, o)) continue;
            BlockPos q = SeaShape.oilPos(o);
            ServerPlayer near = null;
            for (ServerPlayer p : players(s)) if (p.blockPosition().distSqr(q) < 48 * 48) near = p;
            if (near == null) continue;
            if (sea.getBlockState(q).getBlock() != ModBlocks.OIL_CAN.get()) {
                sea.setBlock(q, ModBlocks.OIL_CAN.get().defaultBlockState(), 3);
                if (!sea.getBlockState(q.above()).isAir()) sea.setBlock(q.above(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            }
            if (s.getTickCount() % 60 == 0) sea.sendParticles(ParticleTypes.WAX_ON, q.getX() + 0.5, q.getY() + 0.9, q.getZ() + 0.5, 3, 0.2, 0.25, 0.2, 0.02);
        }
        if (st.equals("wake") && !flag(s, "radio") && s.getTickCount() % 240 == 0) {
            // the radio on the wreck, crackling, a voice in the static
            BlockPos r = SeaShape.radioPos();
            sea.playSound(null, r, ModSounds.get("radio_static"), SoundSource.VOICE, 2.5f, 1f);
        }
        if (st.equals("deep")) {
            for (ServerPlayer p : players(s)) {
                double d = Math.hypot(p.getX() - Regions.DEEP_X, p.getZ() - Regions.DEEP_Z);
                if (d < 70 && once(s, "rise")) Swallow.begin(s);
                else if (d < 160 && s.getTickCount() % 60 == 0) {
                    shake(p, 20);
                    p.serverLevel().playSound(null, p.getX(), p.getY() - 10, p.getZ(), ModSounds.get("lev_heartbeat"), SoundSource.HOSTILE, 2f, 0.6f);
                }
            }
        }
    }

    // ================================================================== joining, dying, debugging
    public static void onLogin(ServerPlayer p) {
        MinecraftServer s = p.server;
        if (stage(s).isEmpty()) {
            // the first player in a new world: the story begins by itself
            later(60, () -> start(s));
            return;
        }
        if (!running(s)) return;
        if (!SeaEvents.inSea(p)) later(40, () -> {
            if (stage(s).equals("stomach")) Stomach.arrive(p);
            else arrive(p);
        });
        later(60, () -> { beams(s); sendObj(p); Blood.sync(p); });
    }

    /** /bloodsea2 stage <name>: development, jump ahead */
    public static void jump(ServerPlayer p, String st) {
        MinecraftServer s = p.server;
        if (!running(s)) start(s);
        switch (st) {
            case "radio" -> later(10, () -> onRadio(p));
            case "lights" -> {
                CompoundTag f = world(s).getCompound("flags");
                f.putBoolean("radio", true);
                world(s).put("flags", f);
                for (int k = 0; k < 3; k++) giveOil(s, "wreck");
                light(s, Regions.WRECK, p);
            }
            case "deep" -> {
                CompoundTag f = world(s).getCompound("flags");
                f.putBoolean("radio", true);
                world(s).put("flags", f);
                stage(s, "lights");
                for (Isle i : Regions.ISLES) if (!lit(s, Regions.key(i.region()))) {
                    for (int k = 0; k < 3; k++) giveOil(s, Regions.key(i.region()));
                    CompoundTag lit = world(s).getCompound("lit");
                    lit.putBoolean(Regions.key(i.region()), true);
                    world(s).put("lit", lit);
                    sea(s).setBlock(SeaShape.lampPos(i), ModBlocks.LAMP.get().defaultBlockState().setValue(LampBlock.LIT, true), 3);
                }
                deep(s);
            }
            case "swallow" -> { jump(p, "deep"); later(40, () -> Swallow.begin(s)); }
            case "rise" -> { if (stage(s).equals("deep") && once(s, "rise")) Swallow.begin(s); }
            default -> {
                if (st.startsWith("oil_")) for (int k = 0; k < 3; k++) giveOil(s, st.substring(4));
            }
        }
    }

    static void giveOil(MinecraftServer s, String isle) {
        CompoundTag oil = world(s).getCompound("oil");
        oil.putInt(isle, Math.min(3, oil.getInt(isle) + 1));
        world(s).put("oil", oil);
        WorldStore.of(s).setDirty();
    }

    /** the story is over for this world */
    public static void done(MinecraftServer s) {
        stage(s, "done");
        beams(s);
        for (ServerPlayer p : s.getPlayerList().getPlayers()) sendObj(p);
    }

    /** the Leviathan, if it is up */
    static LeviathanEntity leviathan(ServerLevel l) {
        for (LeviathanEntity e : l.getEntitiesOfClass(LeviathanEntity.class, new AABB(-200, -64, 260, 200, 200, 660))) return e;
        return null;
    }

    static Vec3 v(double x, double y, double z) { return new Vec3(x, y, z); }

    static ActorEntity actor(ServerLevel l, double x, double y, double z, float yaw, String anim) {
        ActorEntity a = ModEntities.ACTOR.get().create(l);
        if (a == null) return null;
        a.moveTo(x, y, z, yaw, 0);
        a.setYHeadRot(yaw);
        a.setYBodyRot(yaw);
        a.setAnim(anim);
        l.addFreshEntity(a);
        return a;
    }
}
