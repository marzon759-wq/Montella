package com.krolasyon.golazo.net;

import com.krolasyon.golazo.Golazo;
import com.krolasyon.golazo.world.Arena;
import com.krolasyon.golazo.world.Snapshot;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

public final class Net {
    private static final String V = "2";
    public static final SimpleChannel CH = NetworkRegistry.newSimpleChannel(Golazo.id("main"), () -> V, V::equals, V::equals);
    private static int id;

    // to the client
    public record Snap(int pitch, Snapshot s) {}
    public record Event(int pitch, int type, int side, int player, float value) {}
    /** me: the footballer this player has, 100 + side when waiting for one, -1 when only watching */
    public record State(int pitch, CompoundTag tag, int me) {}
    // to the server
    public record Start(int home, int away, int minutes, int level, boolean night, int side) {}
    public record Join(int side) {}
    public record Leave() {}
    public record Input(float mx, float mz, boolean sprint, boolean finesse) {}
    public record Button(int b, boolean down, float power, int style) {}

    private Net() {}

    private static <T> void reg(Class<T> c, BiConsumer<T, FriendlyByteBuf> w, Function<FriendlyByteBuf, T> r, BiConsumer<T, Supplier<NetworkEvent.Context>> h, NetworkDirection d) {
        CH.registerMessage(id++, c, w, r, (m, x) -> { x.get().enqueueWork(() -> h.accept(m, x)); x.get().setPacketHandled(true); }, Optional.of(d));
    }

    private static <T> void up(Class<T> c, BiConsumer<T, FriendlyByteBuf> w, Function<FriendlyByteBuf, T> r, BiConsumer<T, ServerPlayer> h) {
        reg(c, w, r, (m, x) -> { ServerPlayer p = x.get().getSender(); if (p != null) h.accept(m, p); }, NetworkDirection.PLAY_TO_SERVER);
    }

    private static <T> void down(Class<T> c, BiConsumer<T, FriendlyByteBuf> w, Function<FriendlyByteBuf, T> r) {
        reg(c, w, r, (m, x) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.krolasyon.golazo.client.ClientSetup.receive(m)), NetworkDirection.PLAY_TO_CLIENT);
    }

    public static void init() {
        down(Snap.class, (m, b) -> { b.writeVarInt(m.pitch); m.s.write(b); }, b -> new Snap(b.readVarInt(), Snapshot.read(b)));
        down(Event.class, (m, b) -> { b.writeVarInt(m.pitch); b.writeByte(m.type); b.writeByte(m.side); b.writeByte(m.player); b.writeFloat(m.value); }, b -> new Event(b.readVarInt(), b.readByte(), b.readByte(), b.readByte(), b.readFloat()));
        down(State.class, (m, b) -> { b.writeVarInt(m.pitch); b.writeNbt(m.tag); b.writeByte(m.me); }, b -> new State(b.readVarInt(), b.readNbt(), b.readByte()));
        up(Start.class, (m, b) -> { b.writeByte(m.home); b.writeByte(m.away); b.writeByte(m.minutes); b.writeByte(m.level); b.writeBoolean(m.night); b.writeByte(m.side); }, b -> new Start(b.readByte(), b.readByte(), b.readByte(), b.readByte(), b.readBoolean(), b.readByte()), (m, p) -> Arena.start(p, m));
        up(Join.class, (m, b) -> b.writeByte(m.side), b -> new Join(b.readByte()), (m, p) -> Arena.join(p, m.side));
        up(Leave.class, (m, b) -> { }, b -> new Leave(), (m, p) -> Arena.leave(p));
        up(Input.class, (m, b) -> { b.writeFloat(m.mx); b.writeFloat(m.mz); b.writeBoolean(m.sprint); b.writeBoolean(m.finesse); }, b -> new Input(b.readFloat(), b.readFloat(), b.readBoolean(), b.readBoolean()), (m, p) -> Arena.input(p, m));
        up(Button.class, (m, b) -> { b.writeByte(m.b); b.writeBoolean(m.down); b.writeFloat(m.power); b.writeByte(m.style); }, b -> new Button(b.readByte(), b.readBoolean(), b.readFloat(), b.readByte()), (m, p) -> Arena.button(p, m));
    }
}
