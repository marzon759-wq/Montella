package dev.rev.denji;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.ForgeRegistries.Keys;
import net.minecraftforge.registries.MissingMappingsEvent.Mapping;

final class Relics {
    static final int NONE = 0;
    static final int CORD = 1;
    static final int BADGE = 2;
    static final int PRISM = 3;
    static final int ORBIT = 4;
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "denji");
    static final RegistryObject<Item> POCHITA = ITEMS.register("pochita_cord", () -> new Relics.Relic("pochita_cord", ChatFormatting.GOLD));
    static final RegistryObject<Item> SOUL = ITEMS.register("soul_badge", () -> new Relics.Relic("soul_badge", ChatFormatting.AQUA));
    static final RegistryObject<Item> MIRROR = ITEMS.register("prism_mirror", () -> new Relics.Relic("prism_mirror", ChatFormatting.LIGHT_PURPLE));
    static final RegistryObject<Item> KYOKA = ITEMS.register("kyoka_suigetsu", () -> new Relics.Relic("kyoka_suigetsu", ChatFormatting.AQUA));

    Relics() {
    }

    static void register(IEventBus var0) {
        Shade.register(var0);
        Wang.register();
        Garou.register();
        ITEMS.register(var0);
        MinecraftForge.EVENT_BUS.addListener(var0x -> {
            for (Mapping var2 : var0x.getMappings(Keys.ITEMS, "denji")) {
                if (var2.getKey().getPath().equals("orbit_seal")) {
                    var2.remap(KYOKA.get());
                }
            }
        });
        var0.addListener(var0x -> {
            if (var0x.getTabKey() == CreativeModeTabs.COMBAT) {
                var0x.accept(POCHITA);
                var0x.accept(SOUL);
                var0x.accept(MIRROR);
                var0x.accept(KYOKA);
                Luffy.tab(var0x);
                Jin.tab(var0x);
                Sung.tab(var0x);
            }
        });
    }

    static int held(Player var0) {
        if (Mori.holding(var0)) {
            return 10;
        } else if (Garou.holding(var0)) {
            return 9;
        } else if (Wang.holding(var0)) {
            return 8;
        } else if (Sung.holding(var0)) {
            return 7;
        } else if (Jin.holding(var0)) {
            return 6;
        } else if (Luffy.holding(var0)) {
            return 5;
        } else if (var0 != null && var0.isAlive() && !var0.isSpectator() && !var0.isRemoved()) {
            ItemStack var1 = var0.getMainHandItem();
            if (var1.is((Item)POCHITA.get())) {
                return 1;
            } else if (var1.is((Item)SOUL.get())) {
                return 2;
            } else if (var1.is((Item)MIRROR.get())) {
                return 3;
            } else {
                return var1.is((Item)KYOKA.get()) ? 4 : 0;
            }
        } else {
            return 0;
        }
    }

    static int required(int var0) {
        if (Mori.is(var0)) {
            return 10;
        } else if (Garou.is(var0)) {
            return 9;
        } else if (Wang.is(var0)) {
            return 8;
        } else if (Sung.is(var0)) {
            return 7;
        } else if (Jin.is(var0)) {
            return 6;
        } else if (Luffy.is(var0)) {
            return 5;
        } else {
            return Nine.is(var0) ? 4 : (Mirror.is(var0) ? 3 : (Ichigo.is(var0) ? 2 : (var0 >= 1 && var0 <= 3 ? 1 : 0)));
        }
    }

    static {
        Luffy.register();
        Jin.register();
        Sung.register();
    }

    static final class Relic extends Item {
        final String name;
        final ChatFormatting colour;

        Relic(String var1, ChatFormatting var2) {
            super(new Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
            this.name = var1;
            this.colour = var2;
        }

        public InteractionResultHolder<ItemStack> use(Level var1, Player var2, InteractionHand var3) {
            ItemStack var4 = var2.getItemInHand(var3);
            if (var3 == InteractionHand.MAIN_HAND && !var2.isSpectator()) {
                return var1.isClientSide || var2 instanceof ServerPlayer var5 && Combat.useRelic(var5, var4)
                    ? InteractionResultHolder.sidedSuccess(var1.isClientSide ? var4 : ItemStack.EMPTY, var1.isClientSide)
                    : InteractionResultHolder.fail(var4);
            } else {
                return InteractionResultHolder.pass(var4);
            }
        }

        public void appendHoverText(ItemStack var1, Level var2, List<Component> var3, TooltipFlag var4) {
            var3.add(Component.translatable("relic." + this.name).withStyle(this.colour));
            var3.add(Component.translatable("relic.stow").withStyle(ChatFormatting.GRAY));
        }
    }
}
