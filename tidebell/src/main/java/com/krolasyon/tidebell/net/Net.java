package com.krolasyon.tidebell.net;

import com.krolasyon.tidebell.Tidebell;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Consumer;

/** One small message each way: a word and a few values. */
public final class Net {
    private static final SimpleChannel CH = NetworkRegistry.newSimpleChannel(Tidebell.id("main"), () -> "1", "1"::equals, "1"::equals);
    public record Down(String what, CompoundTag d) {}
    public record Up(String what, CompoundTag d) {}

    public static void init() {
        CH.messageBuilder(Down.class, 0, NetworkDirection.PLAY_TO_CLIENT).encoder((m, b) -> { b.writeUtf(m.what); b.writeNbt(m.d); }).decoder(b -> new Down(b.readUtf(), b.readNbt()))
                .consumerMainThread((m, c) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.krolasyon.tidebell.client.ClientNet.on(m.what, m.d))).add();
        CH.messageBuilder(Up.class, 1, NetworkDirection.PLAY_TO_SERVER).encoder((m, b) -> { b.writeUtf(m.what, 32); b.writeNbt(m.d); }).decoder((FriendlyByteBuf b) -> new Up(b.readUtf(32), b.readNbt()))
                .consumerMainThread((m, c) -> { ServerPlayer p = c.get().getSender(); if (p != null && Tidebell.inSea(p.level())) com.krolasyon.tidebell.story.Story.fromClient(p, m.what, m.d); }).add();
    }
    public static CompoundTag tag(Consumer<CompoundTag> f) { CompoundTag t = new CompoundTag(); f.accept(t); return t; }
    public static void to(ServerPlayer p, String what, Consumer<CompoundTag> f) { CH.send(PacketDistributor.PLAYER.with(() -> p), new Down(what, tag(f))); }
    public static void near(ServerPlayer p, String what, Consumer<CompoundTag> f) { CH.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new Down(what, tag(f))); }
    public static void up(String what, Consumer<CompoundTag> f) { CH.sendToServer(new Up(what, tag(f))); }
}
