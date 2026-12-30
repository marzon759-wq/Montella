package com.krolasyon.wendigo.game;

import com.krolasyon.wendigo.compat.Compat;
import com.krolasyon.wendigo.entity.WendigoEntity;
import com.krolasyon.wendigo.registry.ModSounds;
import com.krolasyon.wendigo.voice.VoiceBridge;
import com.krolasyon.wendigo.mind.Dossier;
import net.minecraft.core.BlockPos;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public final class Mimicry {
   private static final Map<UUID, Deque<String>> SAID = new HashMap<>();
   private static final Map<UUID, String> NAMES = new HashMap<>();

   private Mimicry() {
   }

   public static void heardChat(ServerPlayer p, String text) {
      if (text != null) {
         text = text.trim();
         if (text.length() >= 2 && text.length() <= 64 && !text.startsWith("/")) {
            Deque<String> d = SAID.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
            d.addLast(text);

            while (d.size() > 12) {
               d.removeFirst();
            }

            NAMES.put(p.getUUID(), p.getGameProfile().getName());
         }
      }
   }

   public static void reset() {
      NAMES.clear();
      SAID.clear();
      Echoes.clear();
   }

   public static String voiceOf(String name) {
      return ModSounds.VOICES[Math.floorMod(name.hashCode() * 31 + 7, 3)];
   }

   public static List<String> said(UUID p) {
      Deque<String> d = SAID.get(p);
      return (List<String>)(d == null ? List.of() : new ArrayList<>(d));
   }

   public static String call(WendigoEntity w, ServerPlayer p, Vec3 believed, Dossier notes) {
      ServerLevel l = (ServerLevel)w.level();
      RandomSource r = w.getRandom();
      List<ServerPlayer> others = new ArrayList<>();

      for (ServerPlayer o : l.players()) {
         if (o != p && !o.isSpectator() && o.distanceTo(p) > 14.0F) {
            others.add(o);
         }
      }

      String eaten = null;

      for (ServerPlayer ox : others) {
         if (Memory.ateHuman(ox.getUUID()) && r.nextBoolean()) {
            eaten = ox.getGameProfile().getName();
         }
      }

      if (eaten == null) {
         eaten = Memory.anyName(r);
      }

      if (eaten != null && eaten.equals(p.getGameProfile().getName()) && Memory.names().size() > 1 && r.nextBoolean()) {
         eaten = Memory.anyName(r);
      }

      List<Mimicry.Trick> can = new ArrayList<>();
      List<Integer> wt = new ArrayList<>();
      UUID stolen = null;
      if (Settings.realVoice && VoiceBridge.available()) {
         List<ServerPlayer> withClips = new ArrayList<>();

         for (ServerPlayer oxx : others) {
            if (VoiceBridge.hasClips(oxx.getUUID())) {
               withClips.add(oxx);
            }
         }

         if (!withClips.isEmpty()) {
            stolen = withClips.get(r.nextInt(withClips.size())).getUUID();
         } else if (VoiceBridge.hasClips(p.getUUID()) && (others.isEmpty() || r.nextFloat() < 0.3F)) {
            stolen = p.getUUID();
         }

         if (stolen != null) {
            can.add(Mimicry.Trick.REAL);
            wt.add(18 + Math.round(notes.curiosity("real") * 15));
         }
      }

      if (Settings.voiceMimic && eaten != null) {
         can.add(Mimicry.Trick.VOICE);
         wt.add(10 + Math.round(notes.curiosity("voice") * 9));
      }

      ServerPlayer writer = null;
      if (Settings.chatMimic) {
         List<ServerPlayer> wrote = new ArrayList<>();

         for (ServerPlayer oxxx : others) {
            if (!said(oxxx.getUUID()).isEmpty() || !Memory.words(oxxx.getUUID()).isEmpty()) {
               wrote.add(oxxx);
            }
         }

         if (!wrote.isEmpty()) {
            writer = wrote.get(r.nextInt(wrote.size()));
            can.add(Mimicry.Trick.CHAT);
            wt.add(6);
         }
      }

      List<Echoes.Beat> echo = Echoes.select(l, w, believed);
      if (!echo.isEmpty()) {
         can.add(Mimicry.Trick.SOUND);
         wt.add(5 + Math.round(notes.curiosity("sound") * 6));
      }

      List<String> creatures = Memory.creatures();
      if (!creatures.isEmpty()) {
         can.add(Mimicry.Trick.CREATURE);
         wt.add(9 + Math.round(notes.curiosity("creature") * 9));
      }

      if (Settings.voiceMimic && eaten != null && w.aggression() > 0.6F) {
         can.add(Mimicry.Trick.OWN);
         wt.add(2);
      }

      if (Settings.voiceMimic && eaten != null) {
         can.add(Mimicry.Trick.LAUGH);
         wt.add(1);
      }

      if (can.isEmpty()) {
         return null;
      } else {
         Mimicry.Trick t = pick(can, wt, r);
         Vec3 at = w.position().add(0.0, 2.6, 0.0);
         switch (t) {
            case REAL:
               if (VoiceBridge.play(l, at, stolen, p.getUUID(), Math.min(1.0F, w.aggression() / 1.5F))) {
                  return "real";
               }

               return null;
            case VOICE:
               String line = pickLine(notes, r, Senses.indoors(l, BlockPos.containing(believed).above()));
               // sometimes the throat cannot hold the voice to the end of the sentence
               boolean turns = List.of(ModSounds.LINES3).contains(line) && notes.tension > 0.45F && r.nextInt(4) == 0;
               play(l, at, ModSounds.get("voice.en." + line + "." + (turns ? "t" : voiceOf(eaten))), 4.0F, 0.95F + r.nextFloat() * 0.06F);
               if (Settings.chatMimic && r.nextFloat() < 0.35F) {
                  fakeChat(p, eaten, Component.translatable("wendigo.say." + line));
               }

               return "voice:" + line;
            case CHAT:
               List<String> lines = new ArrayList<>(said(writer.getUUID()));
               lines.addAll(Memory.words(writer.getUUID()));
               fakeChat(p, writer.getGameProfile().getName(), Component.literal(lines.get(r.nextInt(lines.size()))));
               if (r.nextFloat() < 0.06F) {
                  p.sendSystemMessage(Component.translatable("multiplayer.player.left", new Object[]{writer.getGameProfile().getName()}).withStyle(ChatFormatting.YELLOW));
               }

               return "chat";
            case SOUND:
               return Echoes.play(l, at, echo.get(0).sample(), 0.96F) ? "sound" : null;
            case CREATURE:
               String kind = creatures.get(r.nextInt(creatures.size()));
               SoundEvent ev = creatureVoice(kind, r);
               if (ev == null) {
                  return null;
               }

               float pitch = 0.72F + r.nextFloat() * 0.1F;
               play(l, at.subtract(0.0, 1.2, 0.0), ev, 2.2F, pitch);
               play(l, at.subtract(0.0, 1.2, 0.0), ev, 1.4F, pitch * 0.94F);
               return "creature";
            case OWN:
               play(l, at, ModSounds.get("own.en." + ModSounds.OWN[r.nextInt(ModSounds.OWN.length)]), 3.0F, 1.0F);
               return "own";
            default:
               play(l, at, ModSounds.get("voice.en.laugh." + voiceOf(eaten)), 4.0F, 0.9F);
               return "laugh";
         }
      }
   }

   public static SoundEvent creatureVoice(String kind, RandomSource r) {
      ResourceLocation id = Compat.parse(kind);
      String[] tries = r.nextInt(4) == 0 ? new String[]{"hurt", "ambient", "death"} : new String[]{"ambient", "hurt", "death"};

      for (String k : tries) {
         SoundEvent ev = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(Compat.rl(id.getNamespace(), "entity." + id.getPath() + "." + k));
         if (ev != null) {
            return ev;
         }
      }

      return null;
   }

   static String pickLine(Dossier notes, RandomSource r, boolean indoors) {
      List<String> ls = new ArrayList<>();
      List<Integer> ws = new ArrayList<>();

      for (String s : ModSounds.LINES) {
         if (!s.equals("laugh")) {
            boolean doorLine = s.equals("let_in") || s.equals("its_me");
            if (doorLine == indoors || indoors && s.equals("cold")) {
               ls.add(s);
               ws.add(2 + Math.round(notes.curiosity(s) * 10.0F));
            }
         }
      }

      for (String s : ModSounds.LINES3) {
         boolean fits = switch (s) {
            case "need_you" -> !indoors;
            case "behind_you" -> !indoors && notes.tension > 0.5F;
            default -> indoors;
         };
         if (fits) {
            ls.add(s);
            ws.add(3 + Math.round(notes.curiosity(s) * 10.0F));
         }
      }

      return pick(ls, ws, r);
   }

   static <T> T pick(List<T> xs, List<Integer> ws, RandomSource r) {
      int sum = 0;

      for (int w : ws) {
         sum += Math.max(1, w);
      }

      int k = r.nextInt(Math.max(1, sum));

      for (int i = 0; i < xs.size(); i++) {
         k -= Math.max(1, ws.get(i));
         if (k < 0) {
            return xs.get(i);
         }
      }

      return xs.get(xs.size() - 1);
   }

   public static void play(ServerLevel l, Vec3 at, SoundEvent ev, float vol, float pitch) {
      Echoes.emit(l, at, ev, vol, pitch);
   }

   public static void fakeChat(ServerPlayer p, String name, Component text) {
      p.sendSystemMessage(Component.translatable("chat.type.text", new Object[]{Component.literal(name), text}));
   }

   public static enum Trick {
      REAL,
      VOICE,
      CHAT,
      SOUND,
      CREATURE,
      OWN,
      LAUGH;
   }
}
