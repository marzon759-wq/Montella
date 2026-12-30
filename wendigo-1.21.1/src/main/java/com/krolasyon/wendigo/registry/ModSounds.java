package com.krolasyon.wendigo.registry;

import com.krolasyon.wendigo.compat.Compat;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
   public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "wendigo");
   public static final String[] FX = new String[]{
      "growl",
      "breath",
      "clack",
      "crack",
      "scream",
      "roar",
      "step",
      "wind",
      "heartbeat",
      "stinger",
      "whisper",
      "sniff",
      "hurt",
      "death",
      "eat",
      "tear",
      "knuckle",
      "hollow",
      "branch",
      "drool",
      "throat",
      "reveal",
      "howl",
      "scrape",
      "swing",
      "thud"
   };
   public static final String[] LINES = new String[]{
      "help", "over_here", "come_here", "found", "where", "hurt", "gone", "dont_leave", "hear_me", "cold", "follow", "hello", "let_in", "its_me", "laugh"
   };
   /** the lines of 3.0; these also exist in a voice that stops being human before the end ("t") */
   public static final String[] LINES3 = new String[]{"open_door", "dont_be_afraid", "something_outside", "need_you", "look_window", "behind_you"};
   public static final String[] OWN3 = new String[]{
      "why_hiding", "hear_you", "unlocked", "yesterday", "friend_gone", "where_run", "sleep_sometime", "followed_home", "never_left", "know_door"
   };
   public static final String[] VOICES = new String[]{"a", "b", "c"};
   public static final String[] OWN = new String[]{"hungry", "see_you", "run"};
   private static final Map<String, RegistryObject<SoundEvent>> MAP = new HashMap<>();

   private static void reg(String n) {
      MAP.put(n, SOUNDS.register(n, () -> SoundEvent.createVariableRangeEvent(Compat.rl(n))));
   }

   public static SoundEvent get(String n) {
      return (SoundEvent)MAP.get(n).get();
   }

   private ModSounds() {
   }

   static {
      for (String n : FX) {
         reg(n);
      }

      for (String lang : new String[]{"en", "tr"}) {
         for (String l : LINES) {
            for (String v : VOICES) {
               reg("voice." + lang + "." + l + "." + v);
            }
         }

         for (String l : LINES3) {
            for (String v : new String[]{"a", "b", "c", "t"}) {
               reg("voice." + lang + "." + l + "." + v);
            }
         }

         for (String o : OWN3) {
            reg("own." + lang + "." + o);
         }

         reg("own." + lang + ".inside");
         reg("own." + lang + ".nowhere");

         for (String o : OWN) {
            reg("own." + lang + "." + o);
         }
      }
   }
}
