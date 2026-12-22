package com.krolasyon.palethorn;

import com.krolasyon.palethorn.entity.NeedleEntity;
import com.krolasyon.palethorn.entity.PalethornEntity;
import com.krolasyon.palethorn.item.ImpalerItem;
import com.krolasyon.palethorn.item.NeedleItem;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

@Mod(Palethorn.ID)
public class Palethorn {
    public static final String ID = "palethorn";
    public static final Logger LOG = LogUtils.getLogger();

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final RegistryObject<EntityType<PalethornEntity>> PALETHORN = ENTITIES.register("palethorn", () ->
            EntityType.Builder.of(PalethornEntity::new, MobCategory.MONSTER).sized(PalethornEntity.WIDTH, PalethornEntity.HEIGHT).clientTrackingRange(10).updateInterval(2).build("palethorn"));
    public static final RegistryObject<EntityType<NeedleEntity>> NEEDLE_ENTITY = ENTITIES.register("needle", () ->
            EntityType.Builder.<NeedleEntity>of(NeedleEntity::new, MobCategory.MISC).sized(0.25f, 0.25f).clientTrackingRange(4).updateInterval(10).build("needle"));

    public static final RegistryObject<MobEffect> BLEEDING = EFFECTS.register("bleeding", BleedingEffect::new);

    public static final RegistryObject<Item> BLADE = ITEMS.register("black_blade", () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> HIDE = ITEMS.register("pale_hide", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> NEEDLE = ITEMS.register("ivory_needle", () -> new NeedleItem(new Item.Properties()));
    public static final RegistryObject<Item> IMPALER = ITEMS.register("impaler", () -> new ImpalerItem(new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> EGG = ITEMS.register("palethorn_spawn_egg", () -> new ForgeSpawnEggItem(PALETHORN, 0xD8CCBE, 0x5E0E18, new Item.Properties()));

    public static final RegistryObject<SoundEvent> S_AMBIENT = sound("ambient"), S_CALL = sound("call"), S_ROAR = sound("roar"), S_SWING = sound("swing"), S_IMPALE = sound("impale"),
            S_STEP = sound("step"), S_HURT = sound("hurt"), S_DEATH = sound("death"), S_EMERGE = sound("emerge"), S_LISTEN = sound("listen"), S_SLAM = sound("slam");

    @SuppressWarnings("unused")
    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.palethorn"))
            .icon(() -> new ItemStack(IMPALER.get())).displayItems((p, o) -> {
                o.accept(EGG.get());
                o.accept(IMPALER.get());
                o.accept(BLADE.get());
                o.accept(NEEDLE.get());
                o.accept(HIDE.get());
            }).build());

    public static final ResourceKey<DamageType> BLEED_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, rl("bleeding"));
    public static final ResourceKey<DamageType> IMPALE_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, rl("impaled"));

    public Palethorn() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(bus);
        ITEMS.register(bus);
        SOUNDS.register(bus);
        EFFECTS.register(bus);
        TABS.register(bus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.COMMON_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, Config.CLIENT_SPEC);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(PALETHORN.get(), PalethornEntity.attributes().build()));
        bus.addListener((SpawnPlacementRegisterEvent e) -> e.register(PALETHORN.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                PalethornEntity::canSpawn, SpawnPlacementRegisterEvent.Operation.REPLACE));
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> PalethornCommand.register(e.getDispatcher()));
        // nobody slides off the blade by crouching
        MinecraftForge.EVENT_BUS.addListener((EntityMountEvent e) -> {
            if (e.isDismounting() && !e.getLevel().isClientSide && e.getEntityBeingMounted() instanceof PalethornEntity p && p.isHolding(e.getEntityMounting())) e.setCanceled(true);
        });
        DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> com.krolasyon.palethorn.client.ClientSetup::init);
    }

    public static ResourceLocation rl(String path) { return new ResourceLocation(ID, path); }

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(rl(name)));
    }

    public static DamageSource damage(Level level, ResourceKey<DamageType> type, Entity by) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), by);
    }
}
