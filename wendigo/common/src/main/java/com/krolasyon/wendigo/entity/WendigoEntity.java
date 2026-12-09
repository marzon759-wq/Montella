package com.krolasyon.wendigo.entity;

import com.krolasyon.wendigo.compat.Compat;
import com.krolasyon.wendigo.compat.CreatureBase;
import com.krolasyon.wendigo.game.Mimicry;
import com.krolasyon.wendigo.game.Senses;
import com.krolasyon.wendigo.game.Settings;
import com.krolasyon.wendigo.registry.ModItems;
import com.krolasyon.wendigo.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * The Wendigo. It hunts the way something patient and starving would:
 * <ul>
 * <li>it keeps to the trees, at the edge of the fog, and moves only while you are not looking; look at it and it stops,
 * or ducks behind a trunk, or stares back until you look away; stare too long and it does something you will not like;</li>
 * <li>it calls to you in your friends' voices and writes in the chat under their names, and it remembers which lines
 * brought you closer and uses them again;</li>
 * <li>it hates fire: it will not come near a lit campfire or anyone holding a torch to its face, so it circles out of
 * the light and puts the torches out at the edge of your camp;</li>
 * <li>if you shut yourself in, it knocks on the door and asks to be let in;</li>
 * <li>it picks the one who is alone and in the dark; when it is hungry enough it screams, drops to all fours and runs
 * them down, strikes a few times, and is gone before the others get there; hurt it badly and it runs and comes back
 * healed, keeping further off from whoever hurt it;</li>
 * <li>at dawn it goes back into the forest.</li>
 * </ul>
 */
public class WendigoEntity extends CreatureBase {
    public static final int ROAM = 0, STALK = 1, HIDE = 2, STARE = 3, MIMIC = 4, CIRCLE = 5, CHASE = 6, FLEE = 7, CROUCH = 8,
            FEED = 9, KNOCK = 10, BECKON = 11, EMERGE = 12;
    public static final int SCREAMING = 0x100;
    static final boolean DEBUG = System.getProperty("wendigo.test") != null;

    private static final String[] ACTIONS = {"scream", "roar", "swipe_l", "swipe_r", "lunge", "grab", "head_snap", "head_turn",
            "twitch", "flinch", "notice", "point", "leap_back", "rise", "drop", "emerge", "clack", "duck", "laugh"};

    // ------------------------------------------------------------------ memory
    private UUID targetId;
    private int stateTicks, think, seenTicks, unseenTicks, busy, scream;
    private int mimicCd = 160, screamCd, attackCd, douseCd, knockCd, ambientCd = 100, actCd, noTarget;
    private int hits, fleeT, knocks;
    private float aggression;
    private boolean provoked, scareDone, quad;
    private Vec3 goal;
    private int goalAge;
    private String lure;
    private int lureT;
    private double lureFrom;
    private BlockPos door;
    private int voiceSeed;
    /** how far it keeps from each player, grown by every hurt they have done it */
    private final Map<UUID, Integer> wary = new HashMap<>();
    /** which of its lines have worked: the line -> times a player came toward it */
    private final Map<String, Integer> learned = new HashMap<>();

    public WendigoEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        Compat.stepHeight(this, 1.1f);
        this.xpReward = 40;
        if (getNavigation() instanceof GroundPathNavigation g) {
            g.setCanOpenDoors(true);
            g.setCanPassDoors(true);
        }
        this.voiceSeed = level.random.nextInt(3);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, true));
    }

    @Override public String kind() { return "wendigo"; }
    @Override public String[] actionNames() { return ACTIONS; }
    @Override public boolean holds(String a) { return a.equals("death"); }
    @Override public String[] lookBones() { return new String[]{"neck", "head"}; }
    @Override public float lookWeight() { return 0.5f; }

    public int state() { return getState() & 0xFF; }
    public boolean screaming() { return (getState() & SCREAMING) != 0; }
    public float aggression() { return aggression; }
    public String voice() { return ModSounds.VOICES[voiceSeed]; }

    void state(int s) {
        if (state() != s) stateTicks = 0;
        setState((getState() & ~0xFF) | s);
    }

    void flag(int f, boolean on) { setState(on ? getState() | f : getState() & ~f); }

    // ------------------------------------------------------------------ what it looks like it is doing (client)
    @Override
    public String loopAnim() {
        if (isDeadOrDying()) return "death";
        double dx = getX() - xo, dz = getZ() - zo;
        boolean moving = dx * dx + dz * dz > 0.0004;
        return switch (state()) {
            case CHASE, FLEE -> moving ? "sprint" : "crouch";
            case STALK -> moving ? "stalk" : "crouch";
            case HIDE -> "hide";
            case STARE -> "stare";
            case MIMIC -> "mimic";
            case BECKON -> "beckon";
            case CIRCLE -> moving ? "circle" : "stare";
            case CROUCH -> "crouch";
            case FEED -> "feed";
            case KNOCK -> moving ? "walk" : "stare";
            case EMERGE -> "crouch";
            default -> moving ? "walk" : switch ((int) ((tickCount / 160 + getId()) % 3)) {
                case 0 -> "idle";
                case 1 -> "look";
                default -> "sniff";
            };
        };
    }

    void act(String a, int hold) {
        playAction(a);
        busy = Math.max(busy, hold);
    }

    // ------------------------------------------------------------------ the brain
    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !isAlive() || isNoAi()) return;
        brain((ServerLevel) level());
        if (DEBUG && tickCount % 20 == 0) {
            ServerPlayer p = target((ServerLevel) level());
            com.krolasyon.wendigo.WendigoMod.LOG.info("[WENDIGO] state={} anim={} hunger={} dist={} seen={} hp={} lure={} learned={}", state(), loopAnim(),
                    String.format("%.2f", aggression), p == null ? -1 : (int) distanceTo(p), p != null && Senses.seenBy(p, this), (int) getHealth(), lure, learned);
        }
    }

    ServerPlayer target(ServerLevel l) {
        if (targetId == null) return null;
        var p = l.getPlayerByUUID(targetId);
        return p instanceof ServerPlayer sp && sp.isAlive() && !sp.isSpectator() && !sp.isCreative() && sp.distanceTo(this) < 160 ? sp : null;
    }

    /** the one to hunt: alone, in the dark, away from fire; and not the one who hurt it most, if there is a choice */
    ServerPlayer choose(ServerLevel l) {
        ServerPlayer best = null;
        double bs = -1e9;
        List<ServerPlayer> all = Senses.playersNear(l, position(), 128);
        for (ServerPlayer p : all) {
            int near = 0;
            for (ServerPlayer o : all) if (o != p && o.distanceTo(p) < 16) near++;
            double s = -distanceTo(p) * 0.05 - near * 3 - Senses.light(l, p.blockPosition()) * 0.3
                    - (Senses.holdsFire(p) ? 3 : 0) - wary.getOrDefault(p.getUUID(), 0) * 1.5
                    + (p.getUUID().equals(targetId) ? 2 : 0)
                    // it hears you talking
                    + (com.krolasyon.wendigo.voice.VoiceBridge.spokeWithin(p.getUUID(), 8000) && distanceTo(p) < 48 ? 2.5 : 0);
            if (s > bs) { bs = s; best = p; }
        }
        return best;
    }

    void brain(ServerLevel l) {
        stateTicks++;
        if (busy > 0) busy--;
        mimicCd--; screamCd--; attackCd--; douseCd--; knockCd--; ambientCd--; actCd--;
        if (lureT > 0) lureT--;

        // a scream holds it in place, then it drops to all fours and comes
        if (scream > 0) {
            getNavigation().stop();
            if (--scream == 0) {
                flag(SCREAMING, false);
                act("drop", 10);
            }
            return;
        }
        if (state() == EMERGE) {
            getNavigation().stop();
            if (stateTicks > 60) state(STALK);
            return;
        }

        ServerPlayer p = target(l);
        if (p == null || tickCount % 60 == 0) {
            ServerPlayer c = choose(l);
            if (c != null && c != p) {
                p = c;
                targetId = c.getUUID();
                if (state() != CHASE && distanceTo(c) < 48 && actCd <= 0) { act("notice", 10); actCd = 100; }
            }
        }
        if (p == null) {
            targetId = null;
            if (++noTarget > 20 * 60) { discard(); return; }
            roam(l);
            return;
        }
        noTarget = 0;
        getLookControl().setLookAt(p, 20, 20);
        double d = distanceTo(p);
        boolean seen = Senses.seenBy(p, this);
        seenTicks = seen ? seenTicks + 1 : 0;
        unseenTicks = seen ? 0 : unseenTicks + 1;
        boolean fire = Senses.fireNear(l, p.blockPosition(), 5);
        boolean torch = Senses.holdsFire(p);
        int others = 0;
        for (ServerPlayer o : Senses.playersNear(l, p.position(), 14)) if (o != p) others++;
        boolean alone = others == 0;
        boolean dark = Senses.light(l, p.blockPosition()) < 8;

        // the light of day sends it back into the forest
        if (!Settings.daytime && !Senses.night(l) && !l.isThundering()) {
            boolean anySee = false;
            for (ServerPlayer o : Senses.playersNear(l, position(), 96)) anySee |= Senses.seenBy(o, this);
            if (!anySee && d > 20) { vanish(l); return; }
            if (state() != FLEE) startFlee(p, 200);
        }

        // it heals in the cold, faster while nobody can see it
        if (tickCount % (unseenTicks > 40 ? 30 : 80) == 0 && getHealth() < getMaxHealth()) heal(1);

        // the hunger grows: faster when they are alone and in the dark, slowly even when they are not
        aggression += (alone ? 0.0011f : 0.0003f) * (dark ? 1.6f : 0.6f) * (provoked ? 2f : 1f);
        aggression = Math.min(1.5f, aggression);

        // a lure is answered when the player has come a good way toward the voice: it remembers what worked
        if (lure != null && lureT == 0) {
            if (lureFrom - d > 6) {
                learned.merge(lure, 1, Integer::sum);
                aggression += 0.25f;
            }
            lure = null;
        }

        if (busy > 0) { getNavigation().stop(); return; }

        switch (state()) {
            case CHASE -> chase(l, p, d, fire, torch, alone);
            case FLEE -> flee(l, p, d);
            case KNOCK -> knock(l, p, d);
            default -> stalk(l, p, d, seen, fire, torch, alone, dark);
        }
        sounds(l, p, d, seen);
    }

    // ------------------------------------------------------------------ out of sight, closing in
    void stalk(ServerLevel l, ServerPlayer p, double d, boolean seen, boolean fire, boolean torch, boolean alone, boolean dark) {
        int wariness = wary.getOrDefault(p.getUUID(), 0);
        // seen: it freezes, ducks or hides; it never just walks on while you watch
        if (seen) {
            getNavigation().stop();
            if (seenTicks == 1) {
                if (d < 6 && !scareDone) {
                    // you turned round and it was right there
                    scareDone = true;
                    l.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("stinger"), SoundSource.HOSTILE, 1.0f, 1f);
                    if (!fire && !torch) { startChase(p, true); return; }
                }
                BlockPos trunk = Senses.trunkNear(l, blockPosition(), 2);
                float r = random.nextFloat();
                if (trunk != null && r < 0.6f) state(HIDE);
                else if (r < 0.75f && actCd <= 0) { act("duck", 16); state(CROUCH); actCd = 60; }
                else state(STARE);
            }
            // it is being stared down
            if (seenTicks == 70 + random.nextInt(40)) {
                String[] uncanny = {"head_snap", "twitch", "point", "head_turn", "clack"};
                String a = uncanny[random.nextInt(uncanny.length)];
                act(a, a.equals("head_turn") ? 52 : a.equals("point") ? 48 : 16);
                if (a.equals("head_snap") || a.equals("head_turn")) l.playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("crack"), SoundSource.HOSTILE, 1.2f, 0.9f);
                if (a.equals("clack")) l.playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("clack"), SoundSource.HOSTILE, 1.2f, 1f);
            }
            if (seenTicks > 200) {
                // you looked too long: close, hungry and nothing burning - it comes; otherwise it melts back into the trees
                if (d < 16 && aggression > 0.5f && !fire && !torch) startChase(p, false);
                else { startFlee(p, 60); seenTicks = 0; }
            }
            return;
        }
        if ((state() == STARE || state() == HIDE || state() == CROUCH) && unseenTicks < 10) return;

        // close, unseen, and they are alone in the dark: now
        if (d < 8 + aggression * 4 && !fire && !torch && (alone || aggression > 0.9f) && dark) { startChase(p, false); return; }
        if (aggression >= 1.0f && !fire && !torch && alone && d < 40 && screamCd <= 0) { startChase(p, true); return; }

        // shut in: it goes to the door
        if (Senses.indoors(l, p.blockPosition()) && knockCd <= 0 && d < 48) {
            door = findDoor(l, p.blockPosition());
            if (door != null) { state(KNOCK); knocks = 0; return; }
            knockCd = 600;
        }

        // fire, light or company: it circles outside the light, puts the torches out, and calls
        boolean bright = Senses.light(l, p.blockPosition()) >= 10;
        if (fire || bright || !alone) {
            state(CIRCLE);
            circle(l, p, 22 + wariness * 3);
            if (Settings.douse && douseCd <= 0 && douse(l)) douseCd = 300 + random.nextInt(300);
            if (mimicCd <= 0 && d > 16 && d < 56) mimic(l, p, d, 400);
            return;
        }

        // the voices
        if (mimicCd <= 0 && d > 14 && d < 52 && unseenTicks > 40) { mimic(l, p, d, 700); return; }
        if ((state() == MIMIC || state() == BECKON) && stateTicks < 60) { getNavigation().stop(); return; }

        // a lure is out: it waits, low, where the voice came from
        if (lure != null && d > 10) { getNavigation().stop(); state(CROUCH); return; }

        // closer, a tree at a time, from behind
        double want = Math.max(10, 30 - aggression * 16 + wariness * 4);
        if (goal == null || ++goalAge > 120 || position().distanceTo(goal) < 1.5) {
            goal = Senses.cover(l, this, p, want);
            goalAge = 0;
            if (goal == null) goal = Senses.away(l, p.position(), p.position().add(p.getViewVector(1f)), want);
        }
        double gd = position().distanceTo(goal);
        if (gd > 1.5) {
            getNavigation().moveTo(goal.x, goal.y, goal.z, d > 50 ? 1.25 : 0.85);
            state(d > 50 ? ROAM : STALK);
        } else {
            getNavigation().stop();
            state(random.nextInt(3) == 0 ? HIDE : CROUCH);
        }
    }

    void circle(ServerLevel l, ServerPlayer p, double r) {
        double a = Senses.angleTo(p.position(), position()) + 0.35;
        Vec3 t = p.position().add(Math.cos(a) * r, 0, Math.sin(a) * r);
        BlockPos g = Senses.ground(l, t.x, t.z);
        if (Senses.fireNear(l, g, 4) || Senses.light(l, g) > 9) { a += 0.6; t = p.position().add(Math.cos(a) * (r + 6), 0, Math.sin(a) * (r + 6)); g = Senses.ground(l, t.x, t.z); }
        getNavigation().moveTo(g.getX() + 0.5, g.getY(), g.getZ() + 0.5, 0.9);
    }

    void mimic(ServerLevel l, ServerPlayer p, double d, int cd) {
        getNavigation().stop();
        String what = Mimicry.call(this, p, learned);
        mimicCd = cd + random.nextInt(cd);
        if (what == null) return;
        lure = what.startsWith("voice:") ? what.substring(6) : what.equals("real") ? "real" : null;
        lureT = 160;
        lureFrom = d;
        state(random.nextInt(3) == 0 ? BECKON : MIMIC);
    }

    /** torches and lanterns around it go out, one by one: who put them out? */
    boolean douse(ServerLevel l) {
        BlockPos c = blockPosition();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = -1; y <= 3; y++) for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            m.set(c.getX() + x, c.getY() + y, c.getZ() + z);
            BlockState s = l.getBlockState(m);
            if (s.is(Blocks.TORCH) || s.is(Blocks.WALL_TORCH) || s.is(Blocks.SOUL_TORCH) || s.is(Blocks.SOUL_WALL_TORCH)
                    || s.is(Blocks.LANTERN) || s.is(Blocks.SOUL_LANTERN)) {
                l.destroyBlock(m, true);
                l.playSound(null, m, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6f, 0.7f);
                l.playSound(null, m, ModSounds.get("whisper"), SoundSource.HOSTILE, 0.8f, 1f);
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ the door
    BlockPos findDoor(ServerLevel l, BlockPos c) {
        BlockPos best = null;
        double bd = 1e9;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = -3; y <= 3; y++) for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) {
            m.set(c.getX() + x, c.getY() + y, c.getZ() + z);
            BlockState s = l.getBlockState(m);
            if (s.is(BlockTags.WOODEN_DOORS) && s.getValue(DoorBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER) {
                double dd = m.distSqr(c);
                if (dd < bd) { bd = dd; best = m.immutable(); }
            }
        }
        return best;
    }

    void knock(ServerLevel l, ServerPlayer p, double d) {
        if (door == null || !l.getBlockState(door).is(BlockTags.WOODEN_DOORS) || stateTicks > 20 * 50 || !Senses.indoors(l, p.blockPosition())) {
            knockCd = 20 * 120;
            door = null;
            state(STALK);
            return;
        }
        // the door is open: it is coming in
        if (l.getBlockState(door).getValue(DoorBlock.OPEN) && d < 10) { knockCd = 20 * 120; startChase(p, false); return; }
        // stand on the outside of the door, the side away from them
        Vec3 dc = Vec3.atBottomCenterOf(door);
        Vec3 out = dc.subtract(p.position()).multiply(1, 0, 1);
        out = out.lengthSqr() < 1e-3 ? new Vec3(1, 0, 0) : out.normalize();
        Vec3 spot = dc.add(out.scale(1.6));
        if (position().distanceTo(spot) > 1.6) { getNavigation().moveTo(spot.x, spot.y, spot.z, 0.9); return; }
        getNavigation().stop();
        getLookControl().setLookAt(dc.x, dc.y + 1.5, dc.z);
        int t = stateTicks % 200;
        if (t == 10 || t == 18 || t == 26) {
            l.playSound(null, door, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.HOSTILE, 0.55f, 1.6f);
            act(knocks % 2 == 0 ? "swipe_r" : "swipe_l", 6);
        }
        if (t == 60 && Settings.voiceMimic) {
            knocks++;
            Mimicry.call(this, p, learned);
        }
    }

    // ------------------------------------------------------------------ the hunt
    void startChase(ServerPlayer p, boolean withScream) {
        targetId = p.getUUID();
        hits = 0;
        goal = null;
        state(CHASE);
        if (withScream && screamCd <= 0) {
            screamCd = 20 * 90;
            scream = 50;
            flag(SCREAMING, true);
            playAction("scream");
            level().playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("scream"), SoundSource.HOSTILE, 6.0f, 0.95f + random.nextFloat() * 0.1f);
        } else {
            act("drop", 8);
            level().playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("roar"), SoundSource.HOSTILE, 2.5f, 1f);
        }
    }

    void chase(ServerLevel l, ServerPlayer p, double d, boolean fire, boolean torch, boolean alone) {
        // fire in its face: it will not; it backs off and goes round
        if (fire || (torch && d < 9 && Senses.seenBy(p, this))) {
            act("leap_back", 18);
            l.playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("hurt"), SoundSource.HOSTILE, 1.2f, 1.2f);
            aggression *= 0.5f;
            startFlee(p, 80);
            return;
        }
        if (stateTicks > 20 * 30 || d > 70) { startFlee(p, 100); return; }
        getNavigation().moveTo(p, d > 6 ? 1.45 : 1.15);
        if (d < 3.4 && attackCd <= 0 && hasLineOfSight(p)) {
            String[] hit = {"swipe_l", "swipe_r", "lunge"};
            String a = hit[random.nextInt(hit.length)];
            act(a, 8);
            attackCd = 22;
            float base = (float) (getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * Settings.damage);
            if (p.hurt(damageSources().mobAttack(this), a.equals("lunge") ? base * 1.3f : base)) {
                hits++;
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1, false, true));
                if (hits == 2) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0, false, true));
                p.setDeltaMovement(p.getDeltaMovement().add(getLookAngle().scale(0.6)).add(0, 0.2, 0));
                l.playSound(null, p.getX(), p.getY() + 1, p.getZ(), ModSounds.get("growl"), SoundSource.HOSTILE, 1.5f, 1.1f);
            }
            // a few strikes and it is gone, before the others come running
            if (hits >= 3 || (!alone && hits >= 2)) {
                aggression = 0.15f;
                startFlee(p, 120);
                if (random.nextBoolean()) l.playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("own.en." + ModSounds.OWN[random.nextInt(3)]), SoundSource.HOSTILE, 3f, 1f);
            }
        }
    }

    void startFlee(ServerPlayer p, int ticks) {
        state(FLEE);
        fleeT = ticks;
        goal = Senses.away((ServerLevel) level(), position(), p.position(), 56);
        provoked = false;
    }

    void flee(ServerLevel l, ServerPlayer p, double d) {
        if (goal == null || stateTicks % 40 == 0) goal = Senses.away(l, position(), p.position(), 40);
        getNavigation().moveTo(goal.x, goal.y, goal.z, 1.5);
        if (--fleeT <= 0 && (d > 44 || stateTicks > 400)) {
            state(STALK);
            goal = null;
            mimicCd = Math.min(mimicCd, 200);
            scareDone = false;
        }
    }

    void roam(ServerLevel l) {
        if (goal == null || stateTicks % 200 == 0 || position().distanceTo(goal) < 2) {
            goal = Senses.away(l, position(), position().add(random.nextGaussian(), 0, random.nextGaussian()), 12 + random.nextInt(12));
            stateTicks = 1;
        }
        state(ROAM);
        getNavigation().moveTo(goal.x, goal.y, goal.z, 0.7);
    }

    /** gone back into the trees: only ever while nobody is looking */
    void vanish(ServerLevel l) {
        l.playSound(null, getX(), getY() + 2, getZ(), ModSounds.get("whisper"), SoundSource.HOSTILE, 1.0f, 0.8f);
        discard();
    }

    void sounds(ServerLevel l, ServerPlayer p, double d, boolean seen) {
        if (ambientCd > 0) return;
        ambientCd = 120 + random.nextInt(240);
        int s = state();
        String snd = s == CHASE ? "growl" : s == STARE || s == HIDE ? (random.nextBoolean() ? "clack" : "breath")
                : s == CROUCH ? "breath" : d < 20 ? (random.nextBoolean() ? "breath" : "sniff") : random.nextInt(4) == 0 ? "growl" : null;
        if (snd != null) l.playSound(null, getX(), getY() + 3, getZ(), ModSounds.get(snd), SoundSource.HOSTILE, 1.0f, 0.9f + random.nextFloat() * 0.2f);
        if (s == ROAM && random.nextInt(3) == 0 && actCd <= 0) { act("sniff".equals(snd) ? "notice" : "head_snap", 10); actCd = 200; }
    }

    // ------------------------------------------------------------------ being hurt, dying
    @Override
    public boolean hurt(DamageSource src, float amt) {
        if (src.is(DamageTypeTags.IS_FALL) || src.is(DamageTypeTags.IS_DROWNING) || src.is(DamageTypeTags.IS_FREEZING)) return false;
        boolean burn = src.is(DamageTypeTags.IS_FIRE);
        if (burn) amt *= 2.5f;
        boolean r = super.hurt(src, amt);
        if (r && !level().isClientSide && isAlive()) {
            Entity by = src.getEntity();
            if (by instanceof ServerPlayer sp) {
                targetId = sp.getUUID();
                wary.merge(sp.getUUID(), src.getDirectEntity() != by ? 2 : 1, Integer::sum);   // arrows teach it more
                provoked = true;
            }
            if (actCd <= 0 || burn) { act(random.nextBoolean() ? "flinch" : "twitch", 6); actCd = 20; }
            if (burn || getHealth() < getMaxHealth() * 0.35f) {
                if (by instanceof ServerPlayer sp) { act("leap_back", 14); startFlee(sp, 300); }
                level().playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("scream"), SoundSource.HOSTILE, 3f, 1.25f);
            } else if (by instanceof ServerPlayer sp && state() != CHASE && state() != FLEE) {
                if (aggression > 0.3f || distanceTo(sp) < 6) startChase(sp, distanceTo(sp) > 10);
                else { act("leap_back", 14); startFlee(sp, 100); }
            }
        }
        return r;
    }

    @Override
    public void die(DamageSource src) {
        super.die(src);
        if (!level().isClientSide) {
            spawnAtLocation(new ItemStack(ModItems.ANTLER.get(), 1 + random.nextInt(2)));
            spawnAtLocation(new ItemStack(Items.BONE, 2 + random.nextInt(3)));
            if (random.nextBoolean()) spawnAtLocation(new ItemStack(Items.ROTTEN_FLESH, 1 + random.nextInt(3)));
        }
    }

    @Override
    protected void tickDeath() {
        ++this.deathTime;
        if (this.deathTime >= 66 && !this.level().isClientSide()) {
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(RemovalReason.KILLED);
        }
    }

    @Override protected SoundEvent getHurtSound(DamageSource s) { return ModSounds.get("hurt"); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.get("death"); }
    @Override protected SoundEvent getAmbientSound() { return null; }

    @Override
    protected void playStepSound(BlockPos pos, BlockState st) {
        float v = state() == STALK || state() == CROUCH ? 0.25f : state() == CHASE ? 0.9f : 0.5f;
        playSound(ModSounds.get("step"), v, 0.85f + random.nextFloat() * 0.2f);
    }

    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean isPushable() { return state() != CHASE; }
    @Override public int getMaxHeadYRot() { return 70; }

    /** spawned by the forest: it unfolds out of the snow */
    public void emerge() {
        state(EMERGE);
        playAction("emerge");
        level().playSound(null, getX(), getY() + 1, getZ(), ModSounds.get("crack"), SoundSource.HOSTILE, 1.2f, 0.8f);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putFloat("Hunger", aggression);
        t.putInt("Voice", voiceSeed);
        CompoundTag lt = new CompoundTag();
        learned.forEach(lt::putInt);
        t.put("Learned", lt);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        aggression = t.getFloat("Hunger");
        voiceSeed = Math.floorMod(t.getInt("Voice"), 3);
        CompoundTag lt = t.getCompound("Learned");
        for (String k : lt.getAllKeys()) learned.put(k, lt.getInt(k));
    }
}
