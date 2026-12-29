package dev.rev.denji;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod("denji")
public final class Denji {
    private static final DeferredRegister<SoundEvent> AUDIO = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "denji");
    private static final Map<String, RegistryObject<SoundEvent>> SOUNDS = new HashMap<>();
    static final SimpleChannel NET = NetworkRegistry.newSimpleChannel(id("combat"), () -> "mori-32.0", "mori-32.0"::equals, "mori-32.0"::equals);

    static ResourceLocation id(String var0) {
        return new ResourceLocation("denji", var0);
    }

    public static SoundEvent sound(String var0) {
        RegistryObject<SoundEvent> known = SOUNDS.get(var0);
        return known == null ? SoundEvents.EMPTY : (SoundEvent)known.get();
    }

    public Denji() {
        GarouTune.register();
        IEventBus var1 = FMLJavaModLoadingContext.get().getModEventBus();

        for (String var3 : List.of(
            "impact_heavy",
            "ichi_impact_heavy",
            "mirror_shift",
            "transform",
            "revert",
            "slash1",
            "slash2",
            "slash3",
            "slash4",
            "slash5",
            "idle_loop",
            "hook",
            "parry",
            "dash",
            "cyclone",
            "dive",
            "rip",
            "hit",
            "motor",
            "crash",
            "dodge",
            "deflect",
            "counter",
            "smash",
            "ichi_slash1",
            "ichi_slash2",
            "ichi_slash3",
            "ichi_slash4",
            "ichi_slash5",
            "ichi_shift",
            "ichi_dash",
            "ichi_wave",
            "ichi_cross",
            "ichi_burst",
            "ichi_cero",
            "ichi_ultimate",
            "ichi_smash",
            "ichi_deflect",
            "ichi_guard",
            "ichi_dodge",
            "ichi_counter",
            "ichi_lunge",
            "ichi_flurry",
            "ichi_hit",
            "ichi_hollow",
            "ichi_bankai"
        )) {
            SOUNDS.put(var3, AUDIO.register(var3, () -> SoundEvent.createVariableRangeEvent(id(var3))));
        }

        for (String name : List.of("cine_boom", "cine_sonic", "cine_vanish", "cine_riser", "cine_rumble")) {
            SOUNDS.put(name, AUDIO.register(name, () -> SoundEvent.createVariableRangeEvent(id(name))));
        }

        for (int var7 = 11; var7 <= 24; var7++) {
            String var11 = "art_" + var7;
            SOUNDS.put(var11, AUDIO.register(var11, () -> SoundEvent.createVariableRangeEvent(id(var11))));
            String var4 = "release_" + var7;
            SOUNDS.put(var4, AUDIO.register(var4, () -> SoundEvent.createVariableRangeEvent(id(var4))));
        }

        for (String var5 : Lines.SOUNDS) {
            SOUNDS.put(var5, AUDIO.register(var5, () -> SoundEvent.createVariableRangeEvent(id(var5))));
        }

        for (String var18 : AizenCues.FX) {
            String var6 = "aizen_" + var18;
            SOUNDS.put(var6, AUDIO.register(var6, () -> SoundEvent.createVariableRangeEvent(id(var6))));
        }

        for (String var19 : AizenCues.VOICES) {
            String var20 = "aizen_voice_" + var19;
            SOUNDS.put(var20, AUDIO.register(var20, () -> SoundEvent.createVariableRangeEvent(id(var20))));
        }

        DeferredRegister var10000 = AUDIO;
        MoriSounds.register(AUDIO, SOUNDS);
        var10000.register(var1);
        Relics.register(var1);
        Ally.register(var1);
        Rival.register(var1);
        Mori.register(var1);
        var1.addListener((net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent var0) -> var0.enqueueWork(() -> {
                Destruction.register();
                Drama.register();
            }));
        MinecraftForge.EVENT_BUS.register(Flight.class);
        MinecraftForge.EVENT_BUS.register(Drama.class);
        NET.registerMessage(
            0,
            Denji.Input.class,
            (var0, var1x) -> var1x.writeEnum(var0.key),
            var0 -> new Denji.Input((Denji.Key)var0.readEnum(Denji.Key.class)),
            Denji.Input::accept,
            Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );
        NET.registerMessage(1, Denji.State.class, Denji.State::write, Denji.State::read, Denji.State::accept, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        NET.registerMessage(2, Denji.Impact.class, Denji.Impact::write, Denji.Impact::read, Denji.Impact::accept, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        NET.registerMessage(
            3, Signature.Anchor.class, Signature.Anchor::write, Signature.Anchor::read, Signature.Anchor::accept, Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
        NET.registerMessage(
            4,
            Denji.Focus.class,
            (var0, var1x) -> var1x.writeInt(var0.id()),
            var0 -> new Denji.Focus(var0.readInt()),
            Denji.Focus::receive,
            Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );
        NET.registerMessage(
            5,
            Denji.Marked.class,
            (var0, var1x) -> var1x.writeInt(var0.id()),
            var0 -> new Denji.Marked(var0.readInt()),
            Denji.Marked::receive,
            Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
        NET.registerMessage(6, Saga.Scene.class, Saga.Scene::write, Saga.Scene::read, Saga.Scene::accept, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        NET.registerMessage(
            7,
            Saga.Stop.class,
            (s, b) -> b.writeVarInt(s.actor()).writeBoolean(s.complete()),
            b -> new Saga.Stop(b.readVarInt(), b.readBoolean()),
            Saga.Stop::accept,
            Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
        NET.registerMessage(8, Saga.Quake.class, Saga.Quake::write, Saga.Quake::read, Saga.Quake::accept, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        NET.registerMessage(9, Saga.Gap.class, Saga.Gap::write, Saga.Gap::read, Saga.Gap::accept, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        NET.registerMessage(10, Ruin.Lump.class, Ruin.Lump::write, Ruin.Lump::read, Ruin.Lump::accept, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        NET.registerMessage(11, Ruin.Sweep.class, Ruin.Sweep::write, Ruin.Sweep::read, Ruin.Sweep::accept, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        NET.registerMessage(12, Trials.Note.class, Trials.Note::write, Trials.Note::read, Trials.Note::accept, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        NET.registerMessage(13, Kata.Beat.class, Kata.Beat::write, Kata.Beat::read, Kata.Beat::accept, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        MinecraftForge.EVENT_BUS.register(Combat.class);
        MinecraftForge.EVENT_BUS.register(Saga.class);
    }

    static void effect(LivingEntity var0, int var1, Vec3 var2, Vec3 var3, int var4) {
        Denji.Impact var5 = new Denji.Impact(var0.getId(), var1, var2, var3.normalize(), var4, var0.getRandom().nextInt());
        NET.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> var0), var5);
    }

    static void strikeEffect(LivingEntity var0, LivingEntity var1, String var2, int var3) {
        Vec3 var4 = var1.position().subtract(var0.position()).multiply(1.0, 0.0, 1.0).normalize();
        Vec3 var5 = new Vec3(-var4.z, 0.0, var4.x);

        double var6 = switch (var2) {
            case "slash1", "slash4", "hook", "cyclone" -> 0.94;
            case "slash2", "slash5", "counter" -> -0.97;
            case "execution", "rip" -> var0.getRandom().nextBoolean() ? 0.65 : -0.65;
            default -> 0.08;
        };

        double var8 = switch (var2) {
            case "slash4" -> 1.24;
            case "dive", "smash", "slash3" -> 0.17;
            default -> 0.48;
        };
        Vec3 var10 = var1.position()
            .add(0.0, (double)var1.getBbHeight() * (0.44 + 0.24 * var0.getRandom().nextDouble()), 0.0)
            .subtract(var4.scale(Math.min(0.46, (double)var1.getBbWidth() * 0.46)));
        effect(var0, var1.getId(), var10, var4.scale(0.63).add(var5.scale(var6)).add(0.0, var8, 0.0), var3);
    }

    static void ignition(LivingEntity var0, int var1) {
        Vec3 var2 = Vec3.directionFromRotation(0.0F, var0.yBodyRot);
        Vec3 var3 = new Vec3(-var2.z, 0.0, var2.x);
        Vec3 var4 = var0.position();
        if (var1 == 30) {
            effect(var0, -1, var4.add(var2.scale(0.21)).add(0.0, 1.57, 0.0), var2.add(0.0, 0.76, 0.0), 4);
        } else if (var1 == 37 || var1 == 41) {
            double var5 = var1 == 37 ? -1.0 : 1.0;
            effect(var0, -1, var4.add(var3.scale(0.43 * var5)).add(0.0, 1.23, 0.0), var3.scale(var5).add(0.0, 0.22, 0.0), 4);
        }
    }

    static record Focus(int id) {
        static void receive(Denji.Focus var0, Supplier<Context> var1) {
            Context var2 = var1.get();
            ServerPlayer var3 = var2.getSender();
            if (var3 != null) {
                var2.enqueueWork(() -> Combat.lock(var3, var0.id));
            }

            var2.setPacketHandled(true);
        }
    }

    static record Impact(int actor, int target, Vec3 position, Vec3 direction, int power, int seed) {
        void write(FriendlyByteBuf var1) {
            var1.writeVarInt(this.actor);
            var1.writeInt(this.target);
            var1.writeDouble(this.position.x);
            var1.writeDouble(this.position.y);
            var1.writeDouble(this.position.z);
            var1.writeFloat((float)this.direction.x);
            var1.writeFloat((float)this.direction.y);
            var1.writeFloat((float)this.direction.z);
            var1.writeByte(this.power);
            var1.writeInt(this.seed);
        }

        static Denji.Impact read(FriendlyByteBuf var0) {
            return new Denji.Impact(
                var0.readVarInt(),
                var0.readInt(),
                new Vec3(var0.readDouble(), var0.readDouble(), var0.readDouble()),
                new Vec3((double)var0.readFloat(), (double)var0.readFloat(), (double)var0.readFloat()),
                var0.readUnsignedByte(),
                var0.readInt()
            );
        }

        static void accept(Denji.Impact var0, Supplier<Context> var1) {
            Context var2 = var1.get();
            var2.enqueueWork(() -> Client.contact(var0));
            var2.setPacketHandled(true);
        }
    }

    static record Input(Denji.Key key) {
        static void accept(Denji.Input var0, Supplier<Context> var1) {
            Context var2 = var1.get();
            ServerPlayer var3 = var2.getSender();
            if (var3 != null) {
                var2.enqueueWork(() -> Combat.input(var3, var0.key));
            }

            var2.setPacketHandled(true);
        }
    }

    static enum Key {
        SKIN,
        START,
        SLASH,
        DASH,
        CYCLONE,
        DIVE,
        RIP,
        HOOK,
        GUARD,
        RELEASE,
        SMASH,
        DODGE,
        DODGE_LEFT,
        DODGE_RIGHT,
        DODGE_FORWARD,
        DODGE_BACK,
        HUMAN,
        HYBRID,
        OFF,
        ICHIGO,
        BACK,
        FORMS,
        ULTIMATE,
        FLURRY,
        LUNGE,
        FORM_11,
        FORM_12,
        FORM_13,
        FORM_14,
        FORM_15,
        FORM_16,
        FORM_17,
        FORM_18,
        FORM_19,
        FORM_20,
        FORM_21,
        FORM_22,
        FORM_23,
        FORM_24,
        AIR,
        EXECUTION,
        AWAKEN,
        SIGNATURE,
        PRISM_31,
        PRISM_32,
        PRISM_33,
        ORBIT_41,
        ORBIT_42,
        ORBIT_43,
        ORBIT_44,
        ORBIT_45,
        ORBIT_46,
        ORBIT_47,
        ORBIT_48,
        ORBIT_49,
        NEXT_LINK;

        private Key() {
        }
    }

    static record Marked(int id) {
        static void receive(Denji.Marked var0, Supplier<Context> var1) {
            Context var2 = var1.get();
            var2.enqueueWork(() -> TargetLock.confirm(var0.id));
            var2.setPacketHandled(true);
        }
    }

    static enum Move {
        IDLE(0),
        TRANSFORM(56),
        REVERT(24),
        SLASH1(10),
        SLASH2(10),
        SLASH3(14),
        SLASH4(12),
        SLASH5(18),
        GUARD(32),
        DASH(14, 50),
        CYCLONE(24, 110),
        DIVE(23, 140),
        RIP(30, 190),
        HOOK(16, 70),
        PUNCH(10),
        DODGE_LEFT(10, 24),
        DODGE_RIGHT(10, 24),
        DODGE_FORWARD(10, 24),
        DODGE_BACK(10, 24),
        PARRY(8),
        COUNTER(16),
        SMASH(22, 44),
        WAVE(18, 40),
        CROSS(22, 85),
        BURST(24, 78),
        CERO(28, 98),
        ULTIMATE(40, 230),
        SHIFT(32),
        LUNGE(14, 33),
        FLURRY(24, 85),
        AWAKEN(40),
        EXECUTION(44, 210),
        SIGNATURE(24, 92),
        SAW_THROW(16, 47),
        REV_RUSH(30, 96),
        PLUNGE(22, 80),
        GRIP(14, 76),
        OVERDRIVE(42, 170);

        final int length;
        final int cooldown;
        final String clip;

        boolean dodge() {
            return this.clip.startsWith("dodge_");
        }

        private Move(int nullxx) {
            this(nullxx, 0);
        }

        private Move(int nullxx, int nullxxx) {
            this.length = nullxx;
            this.cooldown = nullxxx;
            this.clip = nullxx == 0 ? "" : this.name().toLowerCase(Locale.ROOT);
        }
    }

    static record State(
        int entity, int form, Denji.Move move, int age, int blood, int target, int counterTicks, int mastery, int energy, int drive, int lockout, int[] delays
    ) {
        void write(FriendlyByteBuf var1) {
            var1.writeVarInt(this.entity);
            var1.writeByte(this.form);
            var1.writeEnum(this.move);
            var1.writeByte(this.age);
            var1.writeByte(this.blood);
            var1.writeInt(this.target);
            var1.writeByte(this.counterTicks);
            var1.writeVarInt(this.mastery);
            var1.writeByte(this.energy);
            var1.writeByte(this.drive);
            var1.writeVarInt(this.lockout);

            for (int var5 : this.delays) {
                var1.writeVarInt(var5);
            }
        }

        static Denji.State read(FriendlyByteBuf var0) {
            int var1 = var0.readVarInt();
            int var2 = var0.readUnsignedByte();
            Denji.Move var3 = (Denji.Move)var0.readEnum(Denji.Move.class);
            int var4 = var0.readUnsignedByte();
            int var5 = var0.readUnsignedByte();
            int var6 = var0.readInt();
            int var7 = var0.readUnsignedByte();
            int var8 = var0.readVarInt();
            int var9 = var0.readUnsignedByte();
            int var10 = var0.readUnsignedByte();
            int var11 = var0.readVarInt();
            int[] var12 = new int[CombatBar.SIZE];

            for (int var13 = 0; var13 < var12.length; var13++) {
                var12[var13] = var0.readVarInt();
            }

            return new Denji.State(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12);
        }

        static void accept(Denji.State var0, Supplier<Context> var1) {
            Context var2 = var1.get();
            var2.enqueueWork(() -> Client.receive(var0));
            var2.setPacketHandled(true);
        }
    }
}
