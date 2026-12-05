package com.krolasyon.beyblade.item;

import com.krolasyon.beyblade.compat.V;
import com.krolasyon.beyblade.entity.BeybladeEntity;
import com.krolasyon.beyblade.entity.LightningEntity;
import com.krolasyon.beyblade.entity.Px;
import com.krolasyon.beyblade.parts.Loadout;
import com.krolasyon.beyblade.registry.ModSounds;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.joml.Vector3f;

/**
 * Ryuga's dragon gauntlet: a bracer worn on the wrist that carries a bey. The bey can be launched straight off the
 * arm by hand (hold right click, release), or a launcher takes it from the gauntlet. Sneak + right click puts a bey on
 * the gauntlet or takes it off; in the inventory, click a bey onto it, or right click it to take the bey out.
 */
public class GauntletItem extends com.krolasyon.beyblade.compat.BeyItem {
   private static final String KEY = "GauntletBey";
   private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.55F, 0.08F, 0.95F), 1.4F);

   public GauntletItem(Properties props) {
      super(props);
   }

   // ------------------------------------------------------------------ the bey on the gauntlet
   public static ItemStack docked(@Nullable Level level, ItemStack g) {
      CompoundTag t = V.tag(g);
      if (level == null || t == null || !t.contains(KEY)) {
         return ItemStack.EMPTY;
      }
      return V.loadStack(level, t.getCompound(KEY));
   }

   public static boolean loaded(ItemStack g) {
      CompoundTag t = V.tag(g);
      return t != null && t.contains(KEY);
   }

   public static void dock(Level level, ItemStack g, ItemStack bey) {
      CompoundTag saved = V.saveStack(level, bey);
      V.editTag(g, t -> t.put(KEY, saved));
   }

   /** Takes the bey off the gauntlet. */
   public static ItemStack take(Level level, ItemStack g) {
      ItemStack b = docked(level, g);
      V.editTag(g, t -> t.remove(KEY));
      return b;
   }

   private static boolean dockable(ItemStack s) {
      return s.getItem() instanceof LibraItem && s.getCount() == 1;
   }

   /** A gauntlet of the player's with a bey on it the test accepts (the off hand first), or null. */
   @Nullable
   public static ItemStack findLoaded(Level level, Player p, Predicate<ItemStack> test) {
      ItemStack off = p.getOffhandItem();
      if (off.getItem() instanceof GauntletItem && loaded(off) && test.test(docked(level, off))) {
         return off;
      }
      for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
         ItemStack s = p.getInventory().getItem(i);
         if (s.getItem() instanceof GauntletItem && loaded(s) && test.test(docked(level, s))) {
            return s;
         }
      }
      return null;
   }

   /** A bey coming back to its blader goes onto an empty gauntlet they wear (in the off hand). */
   public static boolean autoDock(Player p, ItemStack bey) {
      ItemStack off = p.getOffhandItem();
      if (off.getItem() instanceof GauntletItem && !loaded(off) && dockable(bey)) {
         dock(p.level(), off, bey);
         return true;
      }
      return false;
   }

   // ------------------------------------------------------------------ use
   @Override
   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack g = player.getItemInHand(hand);
      BeybladeEntity active = BeybladeEntity.findActive(player);
      if (player.isShiftKeyDown()) {
         if (active != null) {
            if (!level.isClientSide()) {
               active.recall();
            }
            return InteractionResultHolder.sidedSuccess(g, level.isClientSide());
         }
         if (!level.isClientSide()) {
            if (loaded(g)) {
               // take the bey off the gauntlet
               ItemStack b = take(level, g);
               if (!player.getInventory().add(b)) {
                  player.drop(b, false);
               }
               level.playSound(null, player.getX(), player.getY(), player.getZ(), (SoundEvent)ModSounds.CATCH.get(), SoundSource.PLAYERS, 0.8F, 1.3F);
            } else {
               // put a bey on it: the one in the other hand, else the first one in the inventory
               ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
               ItemStack src = dockable(other) ? other : ItemStack.EMPTY;
               if (src.isEmpty()) {
                  for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                     ItemStack s = player.getInventory().getItem(i);
                     if (dockable(s)) {
                        src = s;
                        break;
                     }
                  }
               }
               if (!src.isEmpty()) {
                  ItemStack one = src.copy();
                  src.shrink(1);
                  dock(level, g, one);
                  level.playSound(null, player.getX(), player.getY(), player.getZ(), (SoundEvent)ModSounds.LAND.get(), SoundSource.PLAYERS, 0.9F, 1.5F);
               }
            }
         }
         return InteractionResultHolder.sidedSuccess(g, level.isClientSide());
      }
      if (active != null || !loaded(g) || !Loadout.of(docked(level, g)).complete()) {
         return InteractionResultHolder.pass(g);
      }
      player.startUsingItem(hand);
      LaunchPlan.reset(player);
      if (!level.isClientSide()) {
         level.playSound(null, player.getX(), player.getY(), player.getZ(), (SoundEvent)ModSounds.CHARGE.get(), SoundSource.PLAYERS, 0.8F, 0.8F);
      }
      return InteractionResultHolder.consume(g);
   }

   @Override
   public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
      if (entity instanceof Player p) {
         LaunchPlan.track(p);
         int used = this.useDuration(stack) - remaining;
         if (!level.isClientSide() && used == 40) {
            level.playSound(null, p.getX(), p.getY(), p.getZ(), (SoundEvent)ModSounds.AURA.get(), SoundSource.PLAYERS, 0.8F, 1.4F);
            Px.send((ServerLevel)level, ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getEyeY() - 0.4, p.getZ(), 10, 0.3, 0.2, 0.3, 0.1);
         }
      }
   }

   @Override
   public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
      if (!(entity instanceof Player player) || level.isClientSide()) {
         return;
      }
      int used = this.useDuration(stack) - remaining;
      if (used < 4 || !loaded(stack) || BeybladeEntity.findActive(player) != null) {
         return;
      }
      LaunchPlan plan = LaunchPlan.of(player, used);
      ItemStack bey = take(level, stack);
      // the bey leaves from the wrist of the arm wearing the gauntlet, thrown with a swing of that arm
      boolean leftArm = player.getUsedItemHand() == InteractionHand.OFF_HAND ^ player.getMainArm() == HumanoidArm.LEFT;
      Vec3 look = player.getLookAngle();
      Vec3 flat = new Vec3(look.x, 0.0, look.z);
      flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : flat.normalize();
      Vec3 side = new Vec3(-flat.z, 0.0, flat.x).scale(leftArm ? -0.35 : 0.35);
      Vec3 from = player.getEyePosition().add(flat.scale(0.8)).add(side).add(0.0, -0.7, 0.0);
      BeybladeEntity b = LauncherItem.fire(player, level, bey, null, plan, this, 0.88, from);
      ServerLevel sl = (ServerLevel)level;
      Px.send(sl, ParticleTypes.CLOUD, from.x, from.y, from.z, 8, 0.1, 0.1, 0.1, 0.05);
      if (b instanceof LightningEntity) {
         // Ryuga's dark launch: the dragon's power bursts off his arm
         Px.send(sl, VIOLET, from.x, from.y, from.z, 30, 0.3, 0.3, 0.3, 0.0);
         Px.send(sl, ParticleTypes.DRAGON_BREATH, from.x, from.y, from.z, 20, 0.2, 0.2, 0.2, 0.05);
         level.playSound(null, player.getX(), player.getY(), player.getZ(), (SoundEvent)ModSounds.DRAGON_ROAR.get(), SoundSource.PLAYERS, 1.2F, 0.7F);
      }
   }

   @Override
   protected int useDuration(ItemStack stack) {
      return 72000;
   }

   @Override
   public UseAnim getUseAnimation(ItemStack stack) {
      return UseAnim.SPEAR;
   }

   // ------------------------------------------------------------------ inventory
   @Override
   public boolean overrideOtherStackedOnMe(ItemStack g, ItemStack carried, Slot slot, ClickAction action, Player player, SlotAccess access) {
      if (action == ClickAction.PRIMARY && dockable(carried) && !loaded(g)) {
         dock(player.level(), g, carried.copy());
         carried.shrink(1);
         player.playSound((SoundEvent)ModSounds.LAND.get(), 0.6F, 1.5F);
         return true;
      }
      if (action == ClickAction.SECONDARY && carried.isEmpty() && loaded(g)) {
         access.set(take(player.level(), g));
         player.playSound((SoundEvent)ModSounds.CATCH.get(), 0.6F, 1.3F);
         return true;
      }
      return false;
   }

   @Override
   protected void tooltip(ItemStack stack, List<Component> tip, TooltipFlag flag) {
      net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
      ItemStack b = docked(mc.level, stack);
      if (!b.isEmpty()) {
         tip.add(Component.translatable("item.librabeyblade.dragon_gauntlet.loaded", b.getHoverName()).withStyle(ChatFormatting.LIGHT_PURPLE));
      } else {
         tip.add(Component.translatable("item.librabeyblade.dragon_gauntlet.empty").withStyle(ChatFormatting.DARK_GRAY));
      }
      tip.add(Component.translatable("item.librabeyblade.dragon_gauntlet.desc").withStyle(ChatFormatting.GRAY));
      tip.add(Component.translatable("item.librabeyblade.dragon_gauntlet.desc2").withStyle(ChatFormatting.DARK_GRAY));
   }

   @Override
   public void initializeClient(Consumer<IClientItemExtensions> consumer) {
      consumer.accept(new IClientItemExtensions() {
         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            return com.krolasyon.beyblade.client.GauntletRenderer.get();
         }
      });
   }
}
