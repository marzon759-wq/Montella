package com.krolasyon.golazo;

import com.krolasyon.golazo.net.Net;
import com.krolasyon.golazo.world.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

@Mod(Golazo.ID)
public final class Golazo {
    public static final String ID = "golazo";
    public static final Logger LOG = com.mojang.logging.LogUtils.getLogger();

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    /** blocks of the stadium, in the order they appear in the creative tab */
    public static final Map<String, RegistryObject<Block>> B = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<SoundEvent>> S = new HashMap<>();

    static {
        for (String n : new String[]{"pitch_light", "pitch_dark", "runoff"}) block(n, () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.GRASS).strength(.6f).sound(SoundType.GRASS).lightLevel(s -> 14)));
        for (String n : new String[]{"stand", "stand_dark", "roof"}) block(n, () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5f, 6).sound(SoundType.STONE)));
        block("floodlight", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1).sound(SoundType.METAL).lightLevel(s -> 15)));
        for (String n : new String[]{"seat_red", "seat_white", "seat_blue", "seat_gray"}) block(n, () -> new SeatBlock(BlockBehaviour.Properties.of().strength(.8f).sound(SoundType.WOOD).noOcclusion()));
        for (String n : new String[]{"kick_soft", "kick", "kick_hard", "bounce", "post", "net", "catch", "whistle", "whistle_end", "crowd", "crowd_goal", "crowd_ooh", "crowd_clap"})
            S.put(n, SOUNDS.register(n, () -> SoundEvent.createVariableRangeEvent(id(n))));
    }

    private static void block(String n, Supplier<Block> b) {
        RegistryObject<Block> r = BLOCKS.register(n, b);
        B.put(n, r);
        ITEMS.register(n, () -> new BlockItem(r.get(), new Item.Properties()));
    }

    public static final RegistryObject<EntityType<PitchEntity>> PITCH = ENTITIES.register("pitch", () -> EntityType.Builder.<PitchEntity>of(PitchEntity::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(16).updateInterval(20).fireImmune().build("pitch"));
    public static final RegistryObject<EntityType<BallEntity>> BALL = ENTITIES.register("ball", () -> EntityType.Builder.<BallEntity>of(BallEntity::new, MobCategory.MISC).sized(.3f, .26f).clientTrackingRange(8).updateInterval(1).build("ball"));
    public static final RegistryObject<EntityType<GoalEntity>> GOAL = ENTITIES.register("goal", () -> EntityType.Builder.<GoalEntity>of(GoalEntity::new, MobCategory.MISC).sized(1.2f, 2.5f).clientTrackingRange(10).updateInterval(20).build("goal"));

    public static final RegistryObject<Item> BALL_ITEM = ITEMS.register("ball", () -> new PlaceItem(new Item.Properties().stacksTo(16), false));
    public static final RegistryObject<Item> GOAL_ITEM = ITEMS.register("goal", () -> new PlaceItem(new Item.Properties().stacksTo(4), true));
    public static final RegistryObject<Item> WHISTLE = ITEMS.register("whistle", () -> new WhistleItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.golazo"))
            .icon(() -> new ItemStack(BALL_ITEM.get())).displayItems((p, o) -> { o.accept(WHISTLE.get()); o.accept(BALL_ITEM.get()); o.accept(GOAL_ITEM.get()); B.values().forEach(b -> o.accept(b.get())); }).build());

    public Golazo() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus); ITEMS.register(bus); ENTITIES.register(bus); SOUNDS.register(bus); TABS.register(bus);
        Net.init();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.krolasyon.golazo.client.ClientSetup.init(bus));
    }

    public static ResourceLocation id(String p) { return new ResourceLocation(ID, p); }
}
