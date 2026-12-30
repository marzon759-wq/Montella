package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.WendigoMod;
import com.krolasyon.wendigo.game.Settings;
import com.mojang.blaze3d.audio.Channel;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTEfx;

/**
 * Its voice is muffled by what stands between, dull with distance, and rings in caves and rooms. The way is measured on the
 * client thread when the sound is asked for and applied on the sound thread when the source starts.
 */
public final class Acoustics {
   private record Path(float gain, float high, float send, int room) {
   }

   private static final Map<SoundInstance, Path> PATHS = Collections.synchronizedMap(new WeakHashMap<>());
   /** the last one, for the checks */
   public static volatile String last = "";
   private static Field source;
   private static int state;
   private static long context;
   private static int direct;
   private static int wet;
   private static final int[] SLOT = new int[3];

   private Acoustics() {
   }

   /** client thread */
   static void measure(SoundInstance s) {
      Minecraft mc = Minecraft.getInstance();
      if (!Settings.soundOcclusion || state < 0 || s == null || !"wendigo".equals(s.getLocation().getNamespace()) || s.isRelative()
         || s.getAttenuation() == SoundInstance.Attenuation.NONE || mc.level == null || mc.player == null) {
         return;
      }

      Vec3 ear = mc.gameRenderer.getMainCamera().getPosition(), at = new Vec3(s.getX(), s.getY(), s.getZ());
      double d = ear.distanceTo(at);
      if (d > 160.0) {
         return;
      }

      ClientLevel l = mc.level;
      // straight, and a little to the sides and over the top: sound finds its way round an edge
      Vec3 side = at.subtract(ear).cross(new Vec3(0.0, 1.0, 0.0));
      side = side.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
      double through = Math.min(thick(l, ear, at), 0.35 + Math.min(Math.min(thick(l, ear.add(side), at.add(side)), thick(l, ear.subtract(side), at.subtract(side))), thick(l, ear.add(0.0, 1.2, 0.0), at.add(0.0, 1.2, 0.0))));
      float gain = (float)Math.max(0.18, Math.pow(0.8, through));
      float high = (float)Math.max(0.04, Math.pow(0.42, through) * Math.exp(-d / 85.0));
      int hits = 0;
      double span = 0.0;

      for (int i = 0; i < 14; i++) {
         double y = 1.0 - 2.0 * (i + 0.5) / 14.0, r = Math.sqrt(1.0 - y * y), a = i * 2.399963;
         Vec3 to = at.add(Math.cos(a) * r * 22.0, y * 22.0, Math.sin(a) * r * 22.0);
         BlockHitResult h = l.clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
         if (h.getType() == HitResult.Type.BLOCK) {
            hits++;
            span += h.getLocation().distanceTo(at);
         }
      }

      double closed = hits / 14.0, mean = hits == 0 ? 22.0 : span / hits;
      int room = closed < 0.75 ? 2 : (mean > 4.2 ? 1 : 0);
      float send = (float)(closed < 0.75 ? 0.1 + d / 260.0 : 0.25 + (closed - 0.75) * 1.4);
      PATHS.put(s, new Path(gain, high, Math.min(0.8F, send), room));
      last = String.format("%s through=%.2f gain=%.2f high=%.2f closed=%.2f room=%d send=%.2f", s.getLocation().getPath(), through, gain, high, closed, room, send);
   }

   private static double thick(ClientLevel l, Vec3 a, Vec3 b) {
      double d = a.distanceTo(b), sum = 0.0;
      int n = Math.min(160, (int)(d / 0.5));
      BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
      BlockPos skip = BlockPos.containing(b);

      for (int i = 1; i < n && sum < 8.0; i++) {
         double t = (double)i / n;
         q.set(Mth.floor(Mth.lerp(t, a.x, b.x)), Mth.floor(Mth.lerp(t, a.y, b.y)), Mth.floor(Mth.lerp(t, a.z, b.z)));
         BlockState s = l.getBlockState(q);
         if (!s.isAir() && !q.equals(skip) && !s.getCollisionShape(l, q).isEmpty()) {
            boolean door = s.getBlock() instanceof DoorBlock;
            if (door && s.getValue(DoorBlock.OPEN)) {
               continue;
            }

            sum += s.is(BlockTags.LEAVES) ? 0.06 : (door ? 0.3 : (s.is(BlockTags.WOOL) ? 0.9 : (s.canOcclude() ? 0.5 : 0.25)));
         }
      }

      return sum;
   }

   /** sound thread, with the source ready to play */
   static void apply(SoundInstance s, Channel c) {
      Path p = PATHS.remove(s);
      if (p == null || state < 0) {
         return;
      }

      try {
         if (!ready()) {
            return;
         }

         int id = source.getInt(c);
         EXTEfx.alFilterf(direct, EXTEfx.AL_LOWPASS_GAIN, p.gain);
         EXTEfx.alFilterf(direct, EXTEfx.AL_LOWPASS_GAINHF, p.high);
         AL10.alSourcei(id, EXTEfx.AL_DIRECT_FILTER, direct);
         EXTEfx.alFilterf(wet, EXTEfx.AL_LOWPASS_GAIN, p.send * (0.5F + 0.5F * p.gain));
         EXTEfx.alFilterf(wet, EXTEfx.AL_LOWPASS_GAINHF, Math.max(0.12F, p.high));
         AL11.alSource3i(id, EXTEfx.AL_AUXILIARY_SEND_FILTER, SLOT[p.room], 0, wet);
         if (AL10.alGetError() != 0) {
            off("the sound device refused it");
         }
      } catch (Throwable e) {
         off(e.toString());
      }
   }

   private static void off(String why) {
      state = -1;
      WendigoMod.LOG.info("walls and rooms do not shape sound here: {}", why);
   }

   private static boolean ready() {
      long now = ALC10.alcGetCurrentContext();
      if (state == 1 && now == context) {
         return true;
      }

      if (ModList.get().isLoaded("sound_physics_remastered") || ModList.get().isLoaded("soundphysics")) {
         off("another mod already does it");
         return false;
      }

      if (now == 0L || !ALC10.alcIsExtensionPresent(ALC10.alcGetContextsDevice(now), "ALC_EXT_EFX")) {
         off("no EFX");
         return false;
      }

      if (source == null) {
         source = ObfuscationReflectionHelper.findField(Channel.class, "f_83642_");
      }

      AL10.alGetError();
      direct = EXTEfx.alGenFilters();
      wet = EXTEfx.alGenFilters();
      EXTEfx.alFilteri(direct, EXTEfx.AL_FILTER_TYPE, EXTEfx.AL_FILTER_LOWPASS);
      EXTEfx.alFilteri(wet, EXTEfx.AL_FILTER_TYPE, EXTEfx.AL_FILTER_LOWPASS);
      //            a room, a cave, the open forest
      float[] decay = {0.7F, 3.1F, 1.9F}, late = {0.004F, 0.022F, 0.07F}, early = {0.004F, 0.014F, 0.12F}, diffuse = {0.8F, 0.9F, 0.25F}, damp = {0.6F, 0.65F, 0.35F};

      for (int i = 0; i < 3; i++) {
         int fx = EXTEfx.alGenEffects();
         EXTEfx.alEffecti(fx, EXTEfx.AL_EFFECT_TYPE, EXTEfx.AL_EFFECT_REVERB);
         EXTEfx.alEffectf(fx, EXTEfx.AL_REVERB_DECAY_TIME, decay[i]);
         EXTEfx.alEffectf(fx, EXTEfx.AL_REVERB_LATE_REVERB_DELAY, late[i]);
         EXTEfx.alEffectf(fx, EXTEfx.AL_REVERB_REFLECTIONS_DELAY, early[i]);
         EXTEfx.alEffectf(fx, EXTEfx.AL_REVERB_DIFFUSION, diffuse[i]);
         EXTEfx.alEffectf(fx, EXTEfx.AL_REVERB_DECAY_HFRATIO, damp[i]);
         EXTEfx.alEffectf(fx, EXTEfx.AL_REVERB_GAIN, 0.6F);
         SLOT[i] = EXTEfx.alGenAuxiliaryEffectSlots();
         EXTEfx.alAuxiliaryEffectSloti(SLOT[i], EXTEfx.AL_EFFECTSLOT_EFFECT, fx);
         EXTEfx.alDeleteEffects(fx);
      }

      if (AL10.alGetError() != 0) {
         off("the sound device has no room for it");
         return false;
      }

      context = now;
      state = 1;
      WendigoMod.LOG.info("walls and rooms shape its voice");
      return true;
   }
}
