package com.krolasyon.wendigo.entity;

import com.krolasyon.wendigo.compat.CorpseBase;
import com.krolasyon.wendigo.game.Gore;
import com.krolasyon.wendigo.registry.ModEntities;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What is left of something the Wendigo killed. It does not go away when it dies: the body lies where it fell, red and
 * open, and the Wendigo comes back to it and eats, a piece at a time, until there is nothing on the snow but bones and
 * blood. It can drag it off into the trees to finish somewhere quiet. Whatever it eats, it can speak with.
 */
public class CorpseEntity extends CorpseBase {
    /** how long a body lies untouched, and how long the bones stay after */
    public static final int FRESH = 20 * 60 * 20, REMAINS = 20 * 60 * 15;
    private int age;
    private boolean done;
    /** its voice has been taken (counted into the Wendigo's memory) */
    public boolean tasted;
    /** ticks left that something is carrying it (no falling meanwhile) */
    public int carried;

    public CorpseEntity(EntityType<? extends CorpseEntity> type, Level level) {
        super(type, level);
    }

    /** a body where v fell */
    public static CorpseEntity of(ServerLevel l, LivingEntity v) {
        CorpseEntity c = ModEntities.CORPSE.get().create(l);
        if (c == null) return null;
        c.moveTo(v.getX(), v.getY(), v.getZ(), v.yBodyRot, 0);
        if (v instanceof Player p) {
            c.setKind("player");
            c.setOwner(p.getUUID() + "|" + p.getGameProfile().getName());
        } else c.setKind(EntityType.getKey(v.getType()).toString());
        l.addFreshEntity(c);
        Gore.splatter(l, v.position(), 6, 1.4);
        return c;
    }

    /** something it left in the forest earlier: a carcass already half gone */
    public static CorpseEntity left(ServerLevel l, Vec3 at, String kind, float eaten, float yaw) {
        CorpseEntity c = ModEntities.CORPSE.get().create(l);
        if (c == null) return null;
        c.moveTo(at.x, at.y, at.z, yaw, 0);
        c.setKind(kind);
        c.setEaten(eaten);
        c.tasted = true;
        l.addFreshEntity(c);
        Gore.splatter(l, at, 9, 2.0);
        return c;
    }

    /**
     * Hung up in a tree by the hind legs, from a strip of its own gut: `len` blocks of it down from the branch, the
     * body below that. Blood drips into the snow underneath.
     */
    public static CorpseEntity hung(ServerLevel l, net.minecraft.core.BlockPos branch, int len, String kind, float eaten, float yaw) {
        CorpseEntity c = ModEntities.CORPSE.get().create(l);
        if (c == null) return null;
        c.moveTo(branch.getX() + 0.5, branch.getY() - len, branch.getZ() + 0.5, yaw, 0);
        c.setKind(kind);
        c.setEaten(eaten);
        c.setHang(len);
        c.tasted = true;
        l.addFreshEntity(c);
        var g = com.krolasyon.wendigo.game.Senses.ground(l, c.getX(), c.getZ());
        Gore.splatter(l, Vec3.atBottomCenterOf(g), 4, 0.7);
        return c;
    }

    /** what it hangs from is still there */
    boolean held() {
        var b = net.minecraft.core.BlockPos.containing(getX(), getY() + getHang() + 0.05, getZ());
        var s = level().getBlockState(b);
        return s.isSolid() || s.is(net.minecraft.tags.BlockTags.LEAVES);
    }

    public boolean isPerson() { return "player".equals(getKind()); }

    public String ownerName() {
        String[] o = getOwner().split("\\|", 2);
        return o.length == 2 ? o[1] : "";
    }

    public java.util.UUID ownerId() {
        try {
            return java.util.UUID.fromString(getOwner().split("\\|", 2)[0]);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (carried > 0) carried--;
        else if (getHang() > 0) {
            setDeltaMovement(Vec3.ZERO);
            // the branch is gone: it drops
            if (!level().isClientSide && tickCount % 20 == 0 && !held()) setHang(0);
        } else {
            Vec3 v = getDeltaMovement();
            if (!onGround()) v = v.add(0, -0.06, 0);
            move(MoverType.SELF, v);
            setDeltaMovement(v.multiply(0.5, 0.98, 0.5));
            if (onGround()) setDeltaMovement(getDeltaMovement().multiply(0.5, 0, 0.5));
        }
        Level l = level();
        if (l.isClientSide) {
            // while something eats: scraps of meat and blood thrown up off it
            if (isFeeding() && random.nextInt(3) == 0) {
                Vec3 at = position().add(random.nextGaussian() * 0.25, 0.3, random.nextGaussian() * 0.25);
                if (random.nextBoolean())
                    l.addParticle(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(random.nextInt(3) == 0 ? Items.BONE : Items.BEEF)),
                            at.x, at.y, at.z, random.nextGaussian() * 0.08, 0.18 + random.nextFloat() * 0.1, random.nextGaussian() * 0.08);
                else
                    l.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()),
                            at.x, at.y, at.z, random.nextGaussian() * 0.1, 0.2, random.nextGaussian() * 0.1);
            }
            // hanging: it drips
            if (getHang() > 0 && getEaten() < 1f && random.nextInt(6) == 0)
                l.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.REDSTONE_BLOCK.defaultBlockState()),
                        getX() + random.nextGaussian() * 0.12, getY() - 1.3 - random.nextFloat() * 0.2, getZ() + random.nextGaussian() * 0.12, 0, 0, 0);
            return;
        }
        age++;
        if (getEaten() >= 1f && !done) finish((ServerLevel) l);
        if (age > (done ? REMAINS : FRESH)) discard();
    }

    /** eaten down to the bones */
    public void finish(ServerLevel l) {
        if (done) return;
        done = true;
        age = 0;
        setEaten(1f);
        setFeeding(false);
        Gore.splatter(l, position(), 8, 1.8);
        int n = 1 + random.nextInt(3);
        for (int i = 0; i < n; i++) {
            ItemEntity it = new ItemEntity(l, getX() + random.nextGaussian() * 0.5, getY() + 0.2, getZ() + random.nextGaussian() * 0.5, new ItemStack(Items.BONE));
            it.setDeltaMovement(random.nextGaussian() * 0.05, 0.15, random.nextGaussian() * 0.05);
            l.addFreshEntity(it);
        }
    }

    public boolean isDone() { return done; }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean hurt(DamageSource s, float a) { return false; }
    @Override public boolean isPushable() { return false; }

    @Override
    protected void readAdditionalSaveData(CompoundTag t) {
        setKind(t.getString("Kind"));
        setOwner(t.getString("Owner"));
        setEaten(t.getFloat("Eaten"));
        age = t.getInt("Age");
        done = t.getBoolean("Done");
        tasted = t.getBoolean("Tasted");
        setHang(t.getInt("Hang"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {
        t.putString("Kind", getKind());
        t.putString("Owner", getOwner());
        t.putFloat("Eaten", getEaten());
        t.putInt("Age", age);
        t.putBoolean("Done", done);
        t.putBoolean("Tasted", tasted);
        t.putInt("Hang", getHang());
    }
}
