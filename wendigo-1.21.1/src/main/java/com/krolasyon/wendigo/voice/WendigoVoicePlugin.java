package com.krolasyon.wendigo.voice;

import com.krolasyon.wendigo.WendigoMod;
import com.krolasyon.wendigo.game.Settings;
import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.VolumeCategory;
import de.maxhenkel.voicechat.api.audiochannel.AudioPlayer;
import de.maxhenkel.voicechat.api.audiochannel.LocationalAudioChannel;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;
import de.maxhenkel.voicechat.api.packets.MicrophonePacket;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

@ForgeVoicechatPlugin
public final class WendigoVoicePlugin implements VoicechatPlugin {
   static final String CATEGORY = "wendigo";
   static final long GAP_MS = 450L;
   static final int MIN_FRAMES = 30;
   static final int MAX_FRAMES = 350;
   static final int KEEP = 10;
   static final long FORGET_MS = 1800000L;
   static VoicechatApi api;
   static volatile VoicechatServerApi server;
   static final Map<UUID, WendigoVoicePlugin.Open> OPEN = new ConcurrentHashMap<>();
   static final Map<UUID, Deque<WendigoVoicePlugin.Clip>> CLIPS = new ConcurrentHashMap<>();
   static final Map<UUID, WendigoVoicePlugin.Clip> LAST_PLAYED = new ConcurrentHashMap<>();

   public String getPluginId() {
      return "wendigo";
   }

   public void initialize(VoicechatApi a) {
      api = a;
      VoiceBridge.backend = new WendigoVoicePlugin.Backend();
      WendigoMod.LOG.info("[Wendigo] Simple Voice Chat found: it will learn your voices");
   }

   public void registerEvents(EventRegistration reg) {
      reg.registerEvent(VoicechatServerStartedEvent.class, e -> {
         server = e.getVoicechat();
         OPEN.clear();
         CLIPS.clear();
         LAST_PLAYED.clear();
         VoiceBridge.SPOKE.clear();

         try {
            VolumeCategory c = server.volumeCategoryBuilder().setId("wendigo").setName("Wendigo").setDescription("The voices in the trees").build();
            server.registerVolumeCategory(c);
         } catch (Throwable var21) {
            WendigoMod.LOG.warn("[Wendigo] volume category: {}", var21.toString());
         }
      });
      reg.registerEvent(MicrophonePacketEvent.class, WendigoVoicePlugin::heard);
   }

   static void heard(MicrophonePacketEvent e) {
      if (Settings.realVoice) {
         if (e.getSenderConnection() != null && e.getSenderConnection().getPlayer() != null) {
            if (server == null) {
               server = e.getVoicechat();
            }

            byte[] data = ((MicrophonePacket)e.getPacket()).getOpusEncodedData();
            if (data != null && data.length != 0) {
               UUID who = e.getSenderConnection().getPlayer().getUuid();
               long now = System.currentTimeMillis();
               VoiceBridge.SPOKE.put(who, now);
               WendigoVoicePlugin.Open o = OPEN.computeIfAbsent(who, k -> new WendigoVoicePlugin.Open());
               synchronized (o) {
                  if (!o.frames.isEmpty() && now - o.last > 450L) {
                     close(who, o);
                  }

                  o.frames.add(data);
                  o.last = now;
                  if (o.frames.size() >= 350) {
                     close(who, o);
                  }
               }
            }
         }
      }
   }

   static void close(UUID who, WendigoVoicePlugin.Open o) {
      if (o.frames.size() >= 30) {
         Deque<WendigoVoicePlugin.Clip> d = CLIPS.computeIfAbsent(who, k -> new ArrayDeque<>());
         synchronized (d) {
            d.addLast(new WendigoVoicePlugin.Clip(List.copyOf(o.frames), o.last));

            while (d.size() > 10) {
               d.removeFirst();
            }
         }
      }

      o.frames.clear();
   }

   static List<WendigoVoicePlugin.Clip> clips(UUID who) {
      long now = System.currentTimeMillis();
      WendigoVoicePlugin.Open o = OPEN.get(who);
      if (o != null) {
         synchronized (o) {
            if (!o.frames.isEmpty() && now - o.last > 450L) {
               close(who, o);
            }
         }
      }

      Deque<WendigoVoicePlugin.Clip> d = CLIPS.get(who);
      if (d == null) {
         return List.of();
      } else {
         synchronized (d) {
            d.removeIf(c -> now - c.when() > 1800000L);
            return new ArrayList<>(d);
         }
      }
   }

   static short[] decode(WendigoVoicePlugin.Clip c) {
      OpusDecoder dec = api.createDecoder();

      short[] var10;
      try {
         short[] out = new short[c.frames().size() * 960];
         int n = 0;

         for (byte[] f : c.frames()) {
            short[] s = dec.decode(f);
            if (s != null) {
               if (n + s.length > out.length) {
                  out = Arrays.copyOf(out, (n + s.length) * 2);
               }

               System.arraycopy(s, 0, out, n, s.length);
               n += s.length;
            }
         }

         var10 = Arrays.copyOf(out, n);
      } finally {
         dec.close();
      }

      return var10;
   }

   static final class Backend implements VoiceBridge.Backend {
      @Override
      public void injectTest(UUID speaker) {
         OpusEncoder enc = WendigoVoicePlugin.api.createEncoder();
         List<byte[]> frames = new ArrayList<>();
         double ph = 0.0;

         for (int f = 0; f < 90; f++) {
            short[] s = new short[960];

            for (int i = 0; i < s.length; i++) {
               double t = (double)(f * 960 + i) / 48000.0;
               double f0 = 130.0 + 25.0 * Math.sin(t * 3.0);
               ph += (Math.PI * 2) * f0 / 48000.0;
               double v = 0.0;

               for (int h = 1; h < 24; h++) {
                  double fh = f0 * (double)h;
                  double g = Math.exp(-Math.pow((fh - 700.0) / 220.0, 2.0)) + 0.6 * Math.exp(-Math.pow((fh - 1200.0) / 300.0, 2.0)) + 0.05;
                  v += Math.sin(ph * (double)h) * g / (double)h;
               }

               double syl = Math.max(0.0, Math.sin(Math.PI * (t / 0.18 % 1.0)));
               s[i] = (short)((int)(v * syl * 9000.0));
            }

            frames.add(enc.encode(s));
         }

         enc.close();
         Deque<WendigoVoicePlugin.Clip> d = WendigoVoicePlugin.CLIPS.computeIfAbsent(speaker, k -> new ArrayDeque<>());
         synchronized (d) {
            d.addLast(new WendigoVoicePlugin.Clip(frames, System.currentTimeMillis()));
         }
      }

      @Override
      public boolean hasClips(UUID speaker) {
         return WendigoVoicePlugin.server != null && !WendigoVoicePlugin.clips(speaker).isEmpty();
      }

      @Override
      public boolean play(ServerLevel level, Vec3 at, UUID speaker, UUID listener, float hunger) {
         VoicechatServerApi s = WendigoVoicePlugin.server;
         if (s == null) {
            return false;
         } else {
            List<WendigoVoicePlugin.Clip> cs = WendigoVoicePlugin.clips(speaker);
            if (cs.isEmpty()) {
               return false;
            } else {
               Random r = new Random();
               WendigoVoicePlugin.Clip last = WendigoVoicePlugin.LAST_PLAYED.get(speaker);
               WendigoVoicePlugin.Clip c = null;

               for (int tries = 0; tries < 4 && (c == null || c == last && cs.size() > 1); tries++) {
                  int k = cs.size() - 1 - (int)Math.floor(Math.pow(r.nextDouble(), 2.0) * (double)cs.size());
                  c = cs.get(Math.max(0, k));
               }

               WendigoVoicePlugin.LAST_PLAYED.put(speaker, c);
               short[] pcm = WendigoVoicePlugin.decode(c);
               short[] twisted = VoiceFx.twist(pcm, hunger, r);
               if (twisted == null) {
                  return false;
               } else {
                  LocationalAudioChannel ch = s.createLocationalAudioChannel(
                     UUID.randomUUID(), s.fromServerLevel(level), s.createPosition(at.x, at.y, at.z)
                  );
                  if (ch == null) {
                     return false;
                  } else {
                     ch.setCategory("wendigo");
                     ch.setDistance(48.0F);
                     if (!speaker.equals(listener)) {
                        ch.setFilter(p -> !p.getUuid().equals(speaker));
                     }

                     OpusEncoder enc = s.createEncoder();
                     AudioPlayer player = s.createAudioPlayer(ch, enc, twisted);
                     player.setOnStopped(enc::close);
                     player.startPlaying();
                     return true;
                  }
               }
            }
         }
      }
   }

   static record Clip(List<byte[]> frames, long when) {
   }

   static final class Open {
      final List<byte[]> frames = new ArrayList<>();
      long last;
   }
}
