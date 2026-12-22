package com.krolasyon.palethorn.item;

import com.krolasyon.palethorn.Palethorn;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.common.Tags;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** The creature's own blade on a shaft. Wounds bleed; use it to lunge. */
public class ImpalerItem extends SwordItem {
    private static final Tier TIER = new ForgeTier(4, 1800, 9, 4, 16, Tags.Blocks.NEEDS_NETHERITE_TOOL, () -> Ingredient.of(Palethorn.BLADE.get()));

    public ImpalerItem(Properties p) { super(TIER, 6, -2.8f, p); }

    @Override
    public boolean hurtEnemy(ItemStack s, LivingEntity target, LivingEntity by) {
        target.addEffect(new MobEffectInstance(Palethorn.BLEEDING.get(), 120), by);
        return super.hurtEnemy(s, target, by);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        Vec3 look = p.getLookAngle();
        double f = p.onGround() ? 1.5 : 0.9;
        p.push(look.x * f, Math.max(0.15, look.y * f * 0.6 + 0.2), look.z * f);
        p.getCooldowns().addCooldown(this, 50);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), Palethorn.S_SWING.get(), SoundSource.PLAYERS, 0.9f, 1.15f);
        if (!level.isClientSide) {
            Vec3 a = p.getEyePosition(), b = a.add(look.scale(5));
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().expandTowards(look.scale(5)).inflate(1), x -> x != p && x.isAlive() && !x.isAlliedTo(p) && !p.isPassengerOfSameVehicle(x))) {
                if (e.getBoundingBox().inflate(0.6).clip(a, b).isEmpty() && !e.getBoundingBox().inflate(0.6).contains(a) || !p.hasLineOfSight(e)) continue;
                if (e.hurt(level.damageSources().playerAttack(p), 12)) {
                    e.addEffect(new MobEffectInstance(Palethorn.BLEEDING.get(), 200, 1), p);
                    e.knockback(0.8, -look.x, -look.z);
                    level.playSound(null, e.getX(), e.getY(), e.getZ(), Palethorn.S_IMPALE.get(), SoundSource.PLAYERS, 0.8f, 1.2f);
                }
            }
            s.hurtAndBreak(2, p, x -> x.broadcastBreakEvent(hand));
        }
        p.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> t, TooltipFlag f) {
        t.add(Component.translatable("item.palethorn.impaler.tip").withStyle(ChatFormatting.GRAY));
    }
}
