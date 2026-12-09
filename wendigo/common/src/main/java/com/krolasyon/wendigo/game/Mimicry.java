package com.krolasyon.wendigo.game;

import com.krolasyon.wendigo.compat.Compat;
import com.krolasyon.wendigo.entity.WendigoEntity;
import com.krolasyon.wendigo.registry.ModSounds;
import com.krolasyon.wendigo.voice.VoiceBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

/**
 * How it lies. It listens: to what you say in the chat, and to the sounds you make (a door, a chest, an axe in a trunk,
 * someone eating). Then it gives them back to you from the dark, in your friends' voices and under their names.
 */
public final class Mimicry {
    private Mimicry() {}

    /** the last things each player said, newest last */
    private static final Map<UUID, Deque<String>> SAID = new HashMap<>();
    private static final Map<UUID, String> NAMES = new HashMap<>();
    /** sounds it has heard players make: [sound id, game time] */
    private static final Deque<Object[]> HEARD = new ArrayDeque<>();

    public static void heardChat(ServerPlayer p, String text) {
        if (text == null) return;
        text = text.trim();
        if (text.length() < 2 || text.length() > 64 || text.startsWith("/")) return;
        Deque<String> d = SAID.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
        d.addLast(text);
        while (d.size() > 12) d.removeFirst();
        NAMES.put(p.getUUID(), p.getGameProfile().getName());
    }

    public static void heardSound(ServerLevel l, String id) {
        for (Object[] o : HEARD) if (o[0].equals(id)) { o[1] = l.getGameTime(); return; }
        HEARD.addLast(new Object[]{id, l.getGameTime()});
        while (HEARD.size() > 16) HEARD.removeFirst();
    }

    /** the stolen voice that goes with a person: always the same one for the same name */
    public static String voiceOf(String name) { return ModSounds.VOICES[Math.floorMod(name.hashCode() * 31 + 7, 3)]; }

    /** what it can do to lure p, each with a weight it changes as it learns what works on them */
    public enum Trick { REAL, VOICE, CHAT, SOUND, OWN, LAUGH }

    /**
     * Call to p from where `w` is standing. Returns a short label of what it did (for the lure it is waiting on), or
     * null if it had nothing to say.
     */
    public static String call(WendigoEntity w, ServerPlayer p, Map<String, Integer> learned) {
        ServerLevel l = (ServerLevel) w.level();
        RandomSource r = w.getRandom();
        // whose voice: a friend who is not standing next to p, best of all one far away and out of sight
        List<ServerPlayer> others = new ArrayList<>();
        for (ServerPlayer o : l.players()) if (o != p && !o.isSpectator() && o.distanceTo(p) > 14) others.add(o);
        ServerPlayer victim = others.isEmpty() ? null : others.get(r.nextInt(others.size()));
        String victimName = victim != null ? victim.getGameProfile().getName() : null;

        List<Trick> can = new ArrayList<>();
        List<Integer> wt = new ArrayList<>();
        // with Simple Voice Chat: their real voice, caught from the microphone. A friend's if it has one; alone, your own
        UUID stolen = null;
        if (Settings.realVoice && VoiceBridge.available()) {
            List<ServerPlayer> withClips = new ArrayList<>();
            for (ServerPlayer o : others) if (VoiceBridge.hasClips(o.getUUID())) withClips.add(o);
            if (!withClips.isEmpty()) stolen = withClips.get(r.nextInt(withClips.size())).getUUID();
            else if (VoiceBridge.hasClips(p.getUUID()) && (others.isEmpty() || r.nextFloat() < 0.3f)) stolen = p.getUUID();
            if (stolen != null) { can.add(Trick.REAL); wt.add(18 + learned.getOrDefault("real", 0) * 5); }
        }
        if (Settings.voiceMimic) { can.add(Trick.VOICE); wt.add(10); }
        if (Settings.chatMimic && victim != null) { can.add(Trick.CHAT); wt.add(6); }
        if (!HEARD.isEmpty()) { can.add(Trick.SOUND); wt.add(4); }
        if (w.aggression() > 0.6f) { can.add(Trick.OWN); wt.add(2); }
        can.add(Trick.LAUGH);
        wt.add(1);
        Trick t = pick(can, wt, r);
        Vec3 at = w.position().add(0, 2.6, 0);
        switch (t) {
            case REAL -> {
                if (VoiceBridge.play(l, at, stolen, p.getUUID(), Math.min(1f, w.aggression() / 1.5f))) return "real";
                // could not: fall back to a recorded line
                String line = pickLine(learned, r, Senses.indoors(l, p.blockPosition()));
                play(l, at, ModSounds.get("voice.en." + line + "." + (victimName != null ? voiceOf(victimName) : w.voice())), 4.0f, 1f);
                return "voice:" + line;
            }
            case VOICE -> {
                String line = pickLine(learned, r, Senses.indoors(l, p.blockPosition()));
                String voice = victimName != null ? voiceOf(victimName) : w.voice();
                play(l, at, ModSounds.get("voice.en." + line + "." + voice), 4.0f, 0.97f + r.nextFloat() * 0.06f);
                // half the time the same words turn up in the chat, under the friend's name
                if (victim != null && Settings.chatMimic && r.nextFloat() < 0.5f) fakeChat(p, victimName, Component.translatable("wendigo.say." + line));
                return "voice:" + line;
            }
            case CHAT -> {
                Deque<String> said = SAID.get(victim.getUUID());
                Component text;
                if (said != null && !said.isEmpty() && r.nextFloat() < 0.6f) {
                    List<String> l2 = new ArrayList<>(said);
                    text = Component.literal(l2.get(r.nextInt(l2.size())));
                } else text = Component.translatable("wendigo.say." + pickLine(learned, r, false));
                fakeChat(p, victimName, text);
                // and, rarely, the worst one: the friend "leaves"
                if (r.nextFloat() < 0.08f) p.sendSystemMessage(Component.translatable("multiplayer.player.left", victimName).withStyle(ChatFormatting.YELLOW));
                return "chat";
            }
            case SOUND -> {
                List<Object[]> h = new ArrayList<>(HEARD);
                Object[] s = h.get(r.nextInt(h.size()));
                SoundEvent ev = ForgeRegistries.SOUND_EVENTS.getValue(Compat.parse((String) s[0]));
                if (ev != null) play(l, w.position().add(0, 0.5, 0), ev, 1.6f, 0.92f + r.nextFloat() * 0.1f);
                return "sound";
            }
            case OWN -> {
                play(l, at, ModSounds.get("own.en." + ModSounds.OWN[r.nextInt(ModSounds.OWN.length)]), 3.0f, 1f);
                return "own";
            }
            default -> {
                play(l, at, ModSounds.get("voice.en.laugh." + (victimName != null ? voiceOf(victimName) : w.voice())), 4.0f, 0.9f);
                return "laugh";
            }
        }
    }

    /** a line, weighted by what has drawn this player in before */
    static String pickLine(Map<String, Integer> learned, RandomSource r, boolean indoors) {
        List<String> ls = new ArrayList<>();
        List<Integer> ws = new ArrayList<>();
        for (String s : ModSounds.LINES) {
            if (s.equals("laugh")) continue;
            boolean doorLine = s.equals("let_in") || s.equals("its_me");
            if (doorLine != indoors && !(indoors && s.equals("cold"))) continue;
            ls.add(s);
            ws.add(3 + learned.getOrDefault(s, 0) * 4);
        }
        return pick(ls, ws, r);
    }

    static <T> T pick(List<T> xs, List<Integer> ws, RandomSource r) {
        int sum = 0;
        for (int w : ws) sum += Math.max(1, w);
        int k = r.nextInt(Math.max(1, sum));
        for (int i = 0; i < xs.size(); i++) {
            k -= Math.max(1, ws.get(i));
            if (k < 0) return xs.get(i);
        }
        return xs.get(xs.size() - 1);
    }

    public static void play(ServerLevel l, Vec3 at, SoundEvent ev, float vol, float pitch) {
        l.playSound(null, at.x, at.y, at.z, ev, SoundSource.HOSTILE, vol, pitch);
    }

    /** a chat line exactly like the real thing, seen by p alone */
    public static void fakeChat(ServerPlayer p, String name, Component text) {
        p.sendSystemMessage(Component.translatable("chat.type.text", Component.literal(name), text));
    }
}
