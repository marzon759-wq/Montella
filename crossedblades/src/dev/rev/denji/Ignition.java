package dev.rev.denji;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;

final class Ignition extends AbstractTickableSoundInstance {
    private static final Map<Integer, Ignition> PLAYING = new HashMap<>();
    private final LivingEntity actor;
    private int frames;
    private int quiet;
    private float revs;

    private Ignition(LivingEntity var1) {
        super(Denji.sound("idle_loop"), SoundSource.PLAYERS, RandomSource.create());
        this.actor = var1;
        this.looping = true;
        this.volume = 0.008F;
        this.position();
    }

    private void position() {
        this.x = this.actor.getX();
        this.y = this.actor.getY() + 1.4;
        this.z = this.actor.getZ();
    }

    private boolean on() {
        Minecraft var1 = Minecraft.getInstance();
        if (var1.level != null
            && this.actor.level() == var1.level
            && this.actor.isAlive()
            && !this.actor.isRemoved()
            && var1.player != null
            && !(this.actor.distanceToSqr(var1.player) > 400.0)
            && !this.actor.isSilent()) {
            if (this.actor instanceof Ally var4) {
                return var4.form() == 2 && !var4.moveName().equals("revert");
            } else {
                return this.actor instanceof Rival var2 ? var2.form() == 2 || var2.form() == 3 : Client.running(this.actor.getId());
            }
        } else {
            return false;
        }
    }

    public void tick() {
        this.position();
        this.frames++;
        if (this.on()) {
            this.quiet = 0;
            boolean var1 = this.actor instanceof Ally var3
                ? !var3.moveName().isEmpty()
                : (this.actor instanceof Rival var2 ? !var2.move().isEmpty() : Client.attacking(this.actor.getId()));
            float var5 = Math.min(1.0F, this.actor.walkAnimation.speed());
            float var6 = (var1 ? 0.78F : 0.0F) + var5 * 0.37F;
            this.revs = this.revs + (var6 - this.revs) * (var6 > this.revs ? 0.32F : 0.135F);
            this.pitch = 0.966F + this.revs * 0.355F + 0.023F * (float)Math.sin((double)this.frames * 0.133);
            if (CombatFX.apex(this.actor)) {
                this.pitch *= 0.78F;
            }

            this.volume = this.volume + ((var1 ? 0.074F : 0.158F) + this.revs * 0.068F - this.volume) * 0.225F;
        } else {
            this.volume *= 0.7F;
            if (this.volume < 0.006F || ++this.quiet >= 12) {
                this.stop();
            }
        }
    }

    static void ensure(LivingEntity var0) {
        if (var0 != null && !var0.isRemoved() && var0.isAlive()) {
            SoundManager var1 = Minecraft.getInstance().getSoundManager();
            Ignition var2 = PLAYING.get(var0.getId());
            if (var2 == null || var2.isStopped() || var2.actor != var0 || var2.frames >= 5 && !var1.isActive(var2)) {
                Ignition var3 = new Ignition(var0);
                if (var3.on()) {
                    PLAYING.put(var0.getId(), var3);
                    var1.play(var3);
                }
            }
        }
    }

    static void clean() {
        SoundManager var0 = Minecraft.getInstance().getSoundManager();
        PLAYING.values().removeIf(var1 -> var1.isStopped() || !var0.isActive(var1));
    }

    static void clear() {
        for (Ignition var1 : PLAYING.values()) {
            var1.stop();
        }

        PLAYING.clear();
    }
}
