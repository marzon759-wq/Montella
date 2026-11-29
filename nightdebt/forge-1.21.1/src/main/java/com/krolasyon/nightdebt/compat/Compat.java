package com.krolasyon.nightdebt.compat;

import com.krolasyon.nightdebt.NightDebt;
import com.krolasyon.nightdebt.net.Msg;
import com.krolasyon.nightdebt.net.Net;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

import java.util.function.Supplier;

/** Version specific glue: Forge 1.21.1 */
public final class Compat {
    public static final String MC = "1.21.1";
    private static SimpleChannel CH;

    private Compat() {}

    public static ResourceLocation rl(String path) { return ResourceLocation.fromNamespaceAndPath(NightDebt.MODID, path); }

    public static ResourceLocation rl(String ns, String path) { return ResourceLocation.fromNamespaceAndPath(ns, path); }


    public static void initNetwork() {
        CH = ChannelBuilder.named(rl("main")).networkProtocolVersion(1).simpleChannel();
        CH.messageBuilder(Msg.class, 0)
                .encoder(Msg::write)
                .decoder(Msg::read)
                .consumerMainThread((msg, ctx) -> {
                    if (ctx.isServerSide()) {
                        ServerPlayer sp = ctx.getSender();
                        if (sp != null) Net.onServer(sp, msg);
                    } else Net.onClient(msg);
                    ctx.setPacketHandled(true);
                })
                .add();
    }

    public static void sendToPlayer(ServerPlayer p, Msg m) { CH.send(m, PacketDistributor.PLAYER.with(p)); }

    public static void sendToServer(Msg m) { CH.send(m, PacketDistributor.SERVER.noArg()); }

    public static net.minecraft.world.item.ItemStack named(net.minecraft.world.item.ItemStack s, net.minecraft.network.chat.Component c) {
        s.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, c);
        return s;
    }

    public static boolean edible(net.minecraft.world.item.ItemStack s) { return s.has(net.minecraft.core.component.DataComponents.FOOD); }

    /** a floating line of text (a text display), for the writing on the wall */
    public static net.minecraft.world.entity.Entity textDisplay(net.minecraft.server.level.ServerLevel lvl, double x, double y, double z, float yaw,
                                                                 net.minecraft.network.chat.Component text, float scale) {
        net.minecraft.nbt.CompoundTag t = new net.minecraft.nbt.CompoundTag();
        t.putString("id", "minecraft:text_display");
        t.putString("text", net.minecraft.network.chat.Component.Serializer.toJson(text, lvl.registryAccess()));
        t.putInt("background", 0);
        t.putInt("line_width", 300);
        net.minecraft.nbt.CompoundTag br = new net.minecraft.nbt.CompoundTag();
        br.putInt("block", 11);
        br.putInt("sky", 6);
        t.put("brightness", br);
        net.minecraft.nbt.CompoundTag tr = new net.minecraft.nbt.CompoundTag();
        tr.put("left_rotation", floats(0, 0, 0, 1));
        tr.put("right_rotation", floats(0, 0, 0, 1));
        tr.put("translation", floats(0, 0, 0));
        tr.put("scale", floats(scale, scale, scale));
        t.put("transformation", tr);
        net.minecraft.world.entity.Entity e = net.minecraft.world.entity.EntityType.loadEntityRecursive(t, lvl, en -> { en.moveTo(x, y, z, yaw, 0); return en; });
        if (e != null) lvl.addFreshEntity(e);
        return e;
    }

    private static net.minecraft.nbt.ListTag floats(float... v) {
        net.minecraft.nbt.ListTag l = new net.minecraft.nbt.ListTag();
        for (float f : v) l.add(net.minecraft.nbt.FloatTag.valueOf(f));
        return l;
    }
}
