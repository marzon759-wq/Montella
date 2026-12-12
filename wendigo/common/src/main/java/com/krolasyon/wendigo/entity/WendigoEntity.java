package com.krolasyon.wendigo.entity;

import com.krolasyon.wendigo.compat.Compat;
import com.krolasyon.wendigo.compat.CreatureBase;
import com.krolasyon.wendigo.game.Mimicry;
import com.krolasyon.wendigo.game.Senses;
import com.krolasyon.wendigo.game.Settings;
import com.krolasyon.wendigo.registry.ModItems;
import com.krolasyon.wendigo.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.network.chat.Component;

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
            FEED = 9, KNOCK = 10, BECKON = 11, EMERGE = 12, HUNT = 13, CARRY = 14, DISGUISE = 15, TEAR = 16, ROOF = 17, PEEK = 18;
    /** how long its borrowed shape takes to come apart, and when it bursts */
    public static final int TEAR_TICKS = 40, TEAR_BURST = 22;
    /** how long it watches someone before it will ever go for them (unless they hurt it) */
    static final int PATIENCE = 20 * 180;
    public static final int SCREAMING = 0x100, CAUGHT = 0x200;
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
    /** how long it has been watching each player */
    private final Map<UUID, Integer> known = new HashMap<>();
    private double lastD = -1;
    private int approachT;
    // feeding: the body it is at, and how long it has left to drag it
    private UUID feedOn;
    private int feedT, dragT;
    // hunting something that is not a person
    private UUID preyId;
    private int huntT, huntCd = 20 * 40;
    // carrying someone off
    private UUID carryId;
    private int carryT, struggle, struggleCd;
    private float carryDmg;
    private Vec3 lair;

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
        int keep = getState() & ~0xFF;
        if (s != ROOF) keep &= ~CAUGHT;
        setState(keep | s);
    }

    void flag(int f, boolean on) { setState(on ? getState() | f : getState() & ~f); }

    // ------------------------------------------------------------------ what it looks like it is doing (client)
    @Override
    public String loopAnim() {
        if (isDeadOrDying()) return "death";
        double dx = getX() - xo, dz = getZ() - zo;
        boolean moving = dx * dx + dz * dz > 0.0004;
        // a giant does not go down on all fours any more: it runs upright, too tall for the trees
        String fast = com.krolasyon.wendigo.game.Stage.giant(getGrowth()) > 0.5f ? "run" : "sprint";
        return switch (state()) {
            case CHASE, FLEE -> moving ? fast : "crouch";
            case STALK -> moving ? "stalk" : "crouch";
            case HIDE -> "hide";
            case STARE -> "stare";
            case MIMIC -> "mimic";
            case BECKON -> "beckon";
            case CIRCLE -> moving ? "circle" : "stare";
            case CROUCH -> "crouch";
            case FEED -> moving ? "carry" : "feed";
            case HUNT -> moving ? fast : "crouch";
            case CARRY -> moving ? "carry" : "stare";
            case KNOCK -> moving ? "walk" : "stare";
            case ROOF -> (getState() & CAUGHT) != 0 ? "stare" : moving ? "stalk" : "crouch";
            case PEEK -> moving ? "stalk" : "peek";
            case EMERGE -> "crouch";
            case TEAR -> "stare";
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
        if (level().isClientSide || !isAlive()) return;
        if (tickCount % 100 == 1) grow(false);
        if (isNoAi()) return;
        giantTick((ServerLevel) level());
        prints((ServerLevel) level());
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
        mimicCd--; screamCd--; attackCd--; douseCd--; knockCd--; ambientCd--; actCd--; guiseCd--; clawCd--;
        if (bloodyT > 0) bloodyT--;
        if (lureT > 0) lureT--;
        if (state() == TEAR) { tearTick(l); return; }
        if (state() == DISGUISE || isDisguised()) { disguiseTick(l); return; }

        // a scream holds it in place, then it drops to all fours and comes
        if (scream > 0) {
            getNavigation().stop();
            getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0);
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

        if (state() == CARRY) { carry(l); return; }

        ServerPlayer p = target(l);
        if (state() == FEED) { feed(l, p); return; }
        if (state() == HUNT) { hunt(l); return; }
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
            // nobody to hunt: something else, then
            if (huntCd <= 0 && tickCount % 40 == 0 && startHunt(l, 40)) return;
            if (++noTarget > 20 * 90) { discard(); return; }
            roam(l);
            return;
        }
        noTarget = 0;
        int acquainted = known.merge(p.getUUID(), 1, Integer::sum);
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

        // the hunger grows, slowly: faster when they are alone and in the dark; it is in no hurry
        aggression += (alone ? 0.00028f : 0.00008f) * (dark ? 1.5f : 0.6f) * (provoked ? 2f : 1f);
        aggression = Math.min(1.5f, aggression);
        huntCd--;

        // a lure is answered when the player has come a good way toward the voice: it remembers what worked
        if (lure != null && lureT == 0) {
            if (lureFrom - d > 6) {
                learned.merge(lure, 1, Integer::sum);
                if (lure.indexOf(':') < 0 && !lure.equals("real") && !lure.equals("creature") && !lure.equals("sound")) learned.merge("voice", 1, Integer::sum);
                aggression += 0.12f;
            }
            lure = null;
        }

        if (busy > 0) { getNavigation().stop(); return; }

        // out of sight and far off, it may come back to them as someone it has eaten
        if (guiseCd <= 0 && state() != CHASE && state() != FLEE && !raiding() && !seen && d > 22 && d < 80
                && random.nextInt(240) == 0 && tryDisguise(l, p)) return;

        // still getting to know them: now and then, while they are far off and not looking, it goes and kills something
        // else out in the fog instead; they hear it
        if (state() != CHASE && state() != FLEE && !raiding() && huntCd <= 0 && !seen && d > 24
                && (acquainted < PATIENCE || aggression < 0.5f) && random.nextInt(200) == 0 && startHunt(l, 36)) return;

        boolean patient = !provoked && acquainted < PATIENCE && aggression < 1.4f;
        switch (state()) {
            case CHASE -> chase(l, p, d, fire, torch, alone);
            case FLEE -> flee(l, p, d);
            case KNOCK -> knock(l, p, d);
            case ROOF -> roof(l, p, d, seen);
            case PEEK -> peek(l, p, d);
            default -> stalk(l, p, d, seen, fire, torch, alone, dark, patient);
        }
        lastD = d;
        sounds(l, p, d, seen);
    }

    // ------------------------------------------------------------------ out of sight, closing in
    void stalk(ServerLevel l, ServerPlayer p, double d, boolean seen, boolean fire, boolean torch, boolean alone, boolean dark, boolean patient) {
        int wariness = wary.getOrDefault(p.getUUID(), 0);
        // they are walking toward it: it does not let them come close, not yet; it slips back into the trees
        approachT = lastD > 0 && lastD - d > 0.05 ? approachT + 1 : Math.max(0, approachT - 2);
        if (approachT > 12 && d < 18 && (patient || aggression < 1.0f)) {
            approachT = 0;
            if (actCd <= 0) { act(random.nextBoolean() ? "leap_back" : "duck", 12); actCd = 40; }
            if (random.nextInt(3) == 0) l.playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("clack"), SoundSource.HOSTILE, 1.0f, deep(0.9f));
            startFlee(p, 50 + random.nextInt(60));
            return;
        }
        // seen: it freezes, ducks or hides; it never just walks on while you watch
        if (seen) {
            getNavigation().stop();
            if (seenTicks == 1) {
                if (d < 7 && !scareDone) {
                    // you turned round and it was right there; most nights it is simply gone again the next moment
                    scareDone = true;
                    l.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("stinger"), SoundSource.HOSTILE, 1.0f, 1f);
                    if (!fire && !torch && !patient && aggression > 0.9f) { startChase(p, true); return; }
                    act("leap_back", 12);
                    startFlee(p, 70);
                    return;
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
                if (a.equals("head_snap") || a.equals("head_turn")) l.playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("crack"), SoundSource.HOSTILE, 1.2f, deep(0.9f));
                if (a.equals("clack")) l.playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("clack"), SoundSource.HOSTILE, 1.2f, deep(1f));
            }
            if (seenTicks > 200) {
                // you looked too long: close, hungry and nothing burning - it comes; otherwise it melts back into the trees
                if (d < 12 && !patient && aggression > 0.9f && !fire && !torch) startChase(p, false);
                else { startFlee(p, 60); seenTicks = 0; }
            }
            return;
        }
        if ((state() == STARE || state() == HIDE || state() == CROUCH) && unseenTicks < 10) return;

        // close, unseen, and they are alone in the dark: now
        if (!patient && d < 6 + aggression * 4 && aggression > 0.75f && !fire && !torch && (alone || aggression > 1.1f) && dark) { startChase(p, false); return; }
        if (!patient && aggression >= 1.0f && !fire && !torch && alone && d < 40 && screamCd <= 0) { startChase(p, true); return; }

        // shut in, and no fire with them: it comes to the shelter - the door, the roof, a window
        if (Settings.raids && Senses.indoors(l, p.blockPosition()) && !fire && knockCd <= 0 && d < 48 && unseenTicks > 20) {
            if (raid(l, p)) return;
            knockCd = 600;
        }

        // fire, light or company: it circles outside the light, puts the torches out, and calls
        boolean bright = Senses.light(l, p.blockPosition()) >= 10;
        if (fire || bright || !alone) {
            state(CIRCLE);
            circle(l, p, 22 + wariness * 3);
            if (Settings.douse && douseCd <= 0 && (snuff(l, p) || douse(l))) douseCd = 300 + random.nextInt(300);
            if (mimicCd <= 0 && d > 16 && d < 56) mimic(l, p, d, 400);
            return;
        }

        // the voices
        if (mimicCd <= 0 && d > 14 && d < 52 && unseenTicks > 40) { mimic(l, p, d, 700); return; }
        if ((state() == MIMIC || state() == BECKON) && stateTicks < 60) { getNavigation().stop(); return; }

        // a lure is out: it waits, low, where the voice came from
        if (lure != null && d > 10) { getNavigation().stop(); state(CROUCH); return; }

        // closer, a tree at a time, from behind
        double want = Math.max(patient ? 18 : 10, 32 - aggression * 16 + wariness * 4);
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
            // waiting behind a tree, out of sight: it marks it
            if (clawCd <= 0 && unseenTicks > 60 && d > 12) clawCd = scratch(l, p) ? 20 * 50 + random.nextInt(20 * 60) : 100;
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
        if (what == null) {
            // no stolen voice yet: only its own throat, low, somewhere out there
            l.playSound(null, getX(), getY() + 2.5, getZ(), ModSounds.get(random.nextBoolean() ? "breath" : "growl"), SoundSource.HOSTILE, 1.4f, deep(0.85f + random.nextFloat() * 0.15f));
            return;
        }
        lure = what.startsWith("voice:") ? what.substring(6) : what.equals("real") || what.equals("creature") || what.equals("sound") ? what : null;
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
                l.playSound(null, m, ModSounds.get("whisper"), SoundSource.HOSTILE, 0.8f, deep(1f));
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
        // and drags its claws down the wall by the door
        if (t == 110 && knocks > 0) clawDoor(l, Direction.getNearest(out.x, 0, out.z));
        if (t == 60 && Settings.voiceMimic) {
            knocks++;
            Mimicry.call(this, p, learned);
        }
    }

    // ------------------------------------------------------------------ signs it leaves
    private int clawCd = 20 * 30, bloodyT;
    private double strideAcc;
    private boolean strideLeft;
    private Vec3 lastFoot;

    /** a hoof print in the snow at every stride, left and right in turn; red while it has blood on it */
    void prints(ServerLevel l) {
        if (!Settings.signs || !onGround() || getVehicle() != null || isInWater()) { lastFoot = null; return; }
        Vec3 now = position();
        if (lastFoot == null) { lastFoot = now; return; }
        double dx = now.x - lastFoot.x, dz = now.z - lastFoot.z;
        double moved = Math.sqrt(dx * dx + dz * dz);
        if (moved > 3) { lastFoot = now; strideAcc = 0; return; }       // it did not walk there
        if (moved < 1e-3) return;
        lastFoot = now;
        strideAcc += moved;
        float k = sizeScale();
        if (strideAcc < 1.05 * k) return;
        strideAcc = 0;
        strideLeft = !strideLeft;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        Vec3 side = Vec3.directionFromRotation(0, yaw + (strideLeft ? -90 : 90)).scale(0.32 * k);
        BlockPos at = BlockPos.containing(getX() + side.x, getY() + 0.05, getZ() + side.z);
        BlockState s = l.getBlockState(at);
        BlockState below = l.getBlockState(at.below());
        boolean snowy = (s.is(Blocks.SNOW) && s.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS) <= 2)
                || s.is(com.krolasyon.wendigo.registry.ModBlocks.TRACK.get())
                || (s.isAir() && (below.is(Blocks.SNOW_BLOCK) || (below.is(Blocks.SNOW) && below.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS) == 8)));
        if (!snowy) return;
        BlockState t = com.krolasyon.wendigo.registry.ModBlocks.TRACK.get().defaultBlockState()
                .setValue(com.krolasyon.wendigo.block.TrackBlock.FACING, Direction.fromYRot(yaw))
                .setValue(com.krolasyon.wendigo.block.TrackBlock.LEFT, strideLeft)
                .setValue(com.krolasyon.wendigo.block.TrackBlock.BLOODY, bloodyT > 0 || state() == CARRY);
        if (t.canSurvive(l, at)) l.setBlock(at, t, 2);
    }

    static boolean woody(BlockState s) { return s.is(BlockTags.LOGS) || s.is(BlockTags.PLANKS); }

    /** cut claw marks into the face `face` of the block at `on`; false if there is no room for them */
    boolean claw(ServerLevel l, BlockPos on, Direction face) {
        if (!woody(l.getBlockState(on))) return false;
        BlockPos at = on.relative(face);
        if (!l.getBlockState(at).isAir()) return false;
        BlockState c = com.krolasyon.wendigo.registry.ModBlocks.CLAW_MARKS.get().defaultBlockState().setValue(com.krolasyon.wendigo.block.ClawBlock.FACING, face);
        if (!c.canSurvive(l, at)) return false;
        l.setBlock(at, c, 3);
        return true;
    }

    /** out of sight, waiting by a tree: it rakes the bark, higher than anything else could reach */
    public boolean scratch(ServerLevel l, ServerPlayer p) {
        if (!Settings.signs || isDisguised()) return false;
        BlockPos me = blockPosition();
        float k = sizeScale();
        int lo = Math.round(1.6f * k), hi = Math.round(3.2f * k);
        List<BlockPos> logs = new ArrayList<>();
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            BlockPos q = me.offset(x, lo, z);
            if (l.getBlockState(q).is(BlockTags.LOGS)) logs.add(q);
        }
        logs.sort(Comparator.comparingDouble(q -> q.distToCenterSqr(getX(), q.getY() + 0.5, getZ())));
        for (BlockPos log : logs) {
            Direction face = Direction.getNearest(getX() - (log.getX() + 0.5), 0, getZ() - (log.getZ() + 0.5));
            int made = 0;
            for (int y = 0; y <= hi - lo; y++) if (claw(l, log.above(y), face)) made++;
            if (made == 0) continue;
            getLookControl().setLookAt(log.getX() + 0.5, log.getY() + 1, log.getZ() + 0.5);
            act(random.nextBoolean() ? "swipe_r" : "swipe_l", 10);
            BlockPos snd = log.above((hi - lo) / 2);
            l.playSound(null, snd, SoundEvents.AXE_STRIP, SoundSource.HOSTILE, 1.1f, 0.55f + random.nextFloat() * 0.1f);
            l.playSound(null, snd, SoundEvents.AXE_STRIP, SoundSource.HOSTILE, 0.8f, 0.45f);
            if (DEBUG) com.krolasyon.wendigo.WendigoMod.LOG.info("[SIGNS] claw marks on {} facing {} x{}", log, face, made);
            return true;
        }
        return false;
    }

    /** the wall beside the door, raked from outside */
    void clawDoor(ServerLevel l, Direction out) {
        if (!Settings.signs || door == null) return;
        for (Direction side : new Direction[]{out.getClockWise(), out.getCounterClockWise()})
            for (int y = 1; y >= 0; y--) {
                BlockPos wall = door.relative(side).above(y);
                if (claw(l, wall, out)) {
                    if (y == 1) claw(l, wall.above(), out);
                    l.playSound(null, wall, SoundEvents.AXE_STRIP, SoundSource.HOSTILE, 1.2f, 0.5f);
                    act("swipe_l", 10);
                    return;
                }
            }
    }

    // ------------------------------------------------------------------ the camp: fire out, then it comes
    /**
     * The campfire they sit by goes out: a gust from nowhere, while they are not looking at it. Only while it is out
     * of sight itself.
     */
    boolean snuff(ServerLevel l, ServerPlayer p) {
        if (unseenTicks < 40) return false;
        BlockPos c = p.blockPosition();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = -2; y <= 2; y++) for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) {
            m.set(c.getX() + x, c.getY() + y, c.getZ() + z);
            BlockState s = l.getBlockState(m);
            if (!(s.is(Blocks.CAMPFIRE) || s.is(Blocks.SOUL_CAMPFIRE)) || !s.getValue(net.minecraft.world.level.block.CampfireBlock.LIT)) continue;
            Vec3 fire = Vec3.atCenterOf(m);
            // they are watching it: not now
            for (ServerPlayer o : Senses.playersNear(l, fire, 24)) if (Senses.looksAt(o, fire, 0.55)) return false;
            l.setBlock(m, s.setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false), 11);
            l.playSound(null, m, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0f, 0.8f);
            l.playSound(null, p.getX(), p.getY() + 1, p.getZ(), ModSounds.get("wind"), SoundSource.AMBIENT, 0.9f, 0.8f);
            l.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, fire.x, fire.y, fire.z, 14, 0.25, 0.2, 0.25, 0.03);
            l.sendParticles(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE, fire.x, fire.y, fire.z, 4, 0.1, 0.1, 0.1, 0.01);
            if (random.nextBoolean()) l.playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("whisper"), SoundSource.HOSTILE, 1.0f, deep(0.9f));
            if (DEBUG) com.krolasyon.wendigo.WendigoMod.LOG.info("[RAID] snuffed the campfire at {}", m);
            return true;
        }
        return false;
    }

    private int lastRaid = -1, peekSeen, roofPause;
    private BlockPos window;
    private Vec3 peekAt;

    public boolean raiding() { int s = state(); return s == KNOCK || s == ROOF || s == PEEK; }

    /** they are shut in with no fire: the door, the roof over their head, or a face at the window */
    boolean raid(ServerLevel l, ServerPlayer p) {
        List<Integer> ways = new ArrayList<>();
        BlockPos d = findDoor(l, p.blockPosition());
        Vec3 roof = findRoof(l, p);
        boolean win = findWindow(l, p);
        if (d != null) ways.add(KNOCK);
        if (roof != null && Senses.nobodySees(l, position(), 96) && Senses.nobodySees(l, roof, 96)) ways.add(ROOF);
        if (win) ways.add(PEEK);
        if (ways.size() > 1) ways.remove((Integer) lastRaid);
        if (ways.isEmpty()) return false;
        int w = ways.get(random.nextInt(ways.size()));
        lastRaid = w;
        goal = null;
        if (DEBUG) com.krolasyon.wendigo.WendigoMod.LOG.info("[RAID] {} (door={} roof={} window={})", w == KNOCK ? "door" : w == ROOF ? "roof" : "window", d, roof, window);
        return startRaid(l, w, d, roof);
    }

    /** (command) come to p's shelter now, the given way: door, roof or window */
    public boolean raidNow(ServerPlayer p, String how) {
        if (!(level() instanceof ServerLevel l) || isDisguised() || state() == TEAR || state() == CARRY) return false;
        targetId = p.getUUID();
        goal = null;
        return switch (how) {
            case "door" -> startRaid(l, KNOCK, findDoor(l, p.blockPosition()), null);
            case "roof" -> startRaid(l, ROOF, null, findRoof(l, p));
            case "window" -> findWindow(l, p) && startRaid(l, PEEK, null, null);
            default -> false;
        };
    }

    boolean startRaid(ServerLevel l, int w, BlockPos d, Vec3 roof) {
        if (w == KNOCK && d == null || w == ROOF && roof == null) return false;
        if (w == KNOCK) { door = d; knocks = 0; state(KNOCK); return true; }
        if (w == ROOF) {
            // it is simply up there: nobody saw it climb
            moveTo(roof.x, roof.y, roof.z, getYRot(), 0);
            getNavigation().stop();
            roofPause = 30;
            state(ROOF);
            l.playSound(null, roof.x, roof.y, roof.z, ModSounds.get("step"), SoundSource.HOSTILE, 2.2f, 0.5f);
            thump(l, blockPosition().below(), 2.0f);
            return true;
        }
        peekSeen = 0;
        state(PEEK);
        return true;
    }

    /** the roof over p's head: a stretch of it big enough to walk on, open sky above; null if there is none */
    Vec3 findRoof(ServerLevel l, ServerPlayer p) {
        BlockPos pp = p.blockPosition();
        int top = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pp.getX(), pp.getZ());
        if (top <= pp.getY() + 2 || top > pp.getY() + 14) return null;
        int flat = 0;
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
            if (Math.abs(l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pp.getX() + x, pp.getZ() + z) - top) <= 1) flat++;
        if (flat < 7) return null;
        BlockPos at = new BlockPos(pp.getX(), top, pp.getZ());
        for (int y = 0; y < 4; y++) if (!l.getBlockState(at.above(y)).getCollisionShape(l, at.above(y)).isEmpty()) return null;
        return Vec3.atBottomCenterOf(at);
    }

    /** dust shaken down off the ceiling under it, and the boards creak */
    void thump(ServerLevel l, BlockPos ceiling, float vol) {
        BlockState c = l.getBlockState(ceiling);
        if (c.isAir()) return;
        l.playSound(null, ceiling, c.getSoundType().getStepSound(), SoundSource.HOSTILE, vol, 0.5f + random.nextFloat() * 0.1f);
        if (woody(c)) l.playSound(null, ceiling, SoundEvents.WOODEN_DOOR_CLOSE, SoundSource.HOSTILE, vol * 0.25f, 0.4f);
        l.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.FALLING_DUST, c),
                ceiling.getX() + 0.5, ceiling.getY() - 0.05, ceiling.getZ() + 0.5, 6, 0.4, 0, 0.4, 0);
    }

    /** up on the roof: it walks to and fro over their head, stops, sniffs at the boards; it leaves when it likes */
    void roof(ServerLevel l, ServerPlayer p, double d, boolean seen) {
        if (seen) {
            // they came out and looked up
            getNavigation().stop();
            if (seenTicks == 1) {
                // caught up there: it straightens, and looks down at them
                flag(CAUGHT, true);
                l.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("stinger"), SoundSource.HOSTILE, 1.0f, 1f);
            }
            if (seenTicks == 16) act("head_snap", 10);
            if (seenTicks > 44) { flag(CAUGHT, false); knockCd = 20 * 150; leapOff(p); startFlee(p, 90); }
            return;
        }
        if (!Senses.indoors(l, p.blockPosition()) || stateTicks > 20 * 40 || Senses.fireNear(l, p.blockPosition(), 5)) { leaveRoof(l, p); return; }
        boolean moving = getDeltaMovement().horizontalDistanceSqr() > 1e-4;
        if (moving && tickCount % 9 == 0) thump(l, blockPosition().below(), 1.4f);
        if (roofPause > 0) {
            roofPause--;
            getNavigation().stop();
            if (roofPause == 12 && random.nextInt(3) == 0) {
                // it scrapes at the boards, right over them
                l.playSound(null, blockPosition().below(), SoundEvents.AXE_STRIP, SoundSource.HOSTILE, 1.0f, 0.5f);
                act("swipe_r", 8);
            } else if (roofPause == 12 && random.nextBoolean())
                l.playSound(null, getX(), getY() + 1, getZ(), ModSounds.get(random.nextBoolean() ? "sniff" : "breath"), SoundSource.HOSTILE, 1.4f, deep(0.85f));
            return;
        }
        if (goal == null || position().distanceTo(goal) < 0.9 || ++goalAge > 100) {
            if (goal != null) roofPause = 20 + random.nextInt(50);
            goal = null;
            goalAge = 0;
            BlockPos pp = p.blockPosition();
            int top = blockPosition().getY();
            for (int tries = 0; tries < 8 && goal == null; tries++) {
                int x = pp.getX() + random.nextInt(7) - 3, z = pp.getZ() + random.nextInt(7) - 3;
                int h = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (Math.abs(h - top) <= 1 && h > pp.getY() + 2) goal = new Vec3(x + 0.5, h, z + 0.5);
            }
            if (goal == null) goal = position();
            return;
        }
        getNavigation().moveTo(goal.x, goal.y, goal.z, 0.7);
    }

    /** down off the roof and away: while nobody is looking it is simply gone from up there */
    void leaveRoof(ServerLevel l, ServerPlayer p) {
        flag(CAUGHT, false);
        knockCd = 20 * 120;
        goal = null;
        Vec3 off = Senses.away(l, position(), p.position(), 22 + random.nextInt(10));
        if (Senses.nobodySees(l, position(), 96) && Senses.nobodySees(l, off, 96)) {
            thump(l, blockPosition().below(), 1.8f);
            moveTo(off.x, off.y, off.z, getYRot(), 0);
            state(STALK);
        } else { leapOff(p); startFlee(p, 80); }
    }

    /** off the edge of the roof, away from them, in one bound */
    void leapOff(ServerPlayer p) {
        act("leap_back", 12);
        Vec3 away = position().subtract(p.position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 1e-3 ? Vec3.directionFromRotation(0, getYRot()) : away.normalize();
        setDeltaMovement(away.x * 0.9, 0.55, away.z * 0.9);
        hurtMarked = true;
        level().playSound(null, getX(), getY(), getZ(), ModSounds.get("step"), SoundSource.HOSTILE, 2f, 0.5f);
    }

    /** a fall does it no harm: it will drop off a roof or a ledge to get where it is going */
    @Override public int getMaxFallDistance() { return 10; }

    /**
     * A window into the room they are in: glass with the room on one side, the night on the other, ground under it
     * outside where something could stand, and p able to see out through it. Sets `window` and `peekAt`.
     */
    boolean findWindow(ServerLevel l, ServerPlayer p) {
        BlockPos pp = p.blockPosition();
        double bd = 1e9;
        window = null;
        peekAt = null;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = 0; y <= 3; y++) for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) {
            m.set(pp.getX() + x, pp.getY() + y, pp.getZ() + z);
            if (!Senses.isGlass(l.getBlockState(m))) continue;
            BlockPos w = m.immutable();
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos out = w.relative(dir), in = w.relative(dir.getOpposite());
                if (in.distSqr(pp) >= out.distSqr(pp)) continue;
                if (!l.getBlockState(out).isAir() || l.getBlockState(in).isCollisionShapeFullBlock(l, in)) continue;
                if (!Senses.indoors(l, in)) continue;
                if (!l.canSeeSky(out) && !l.canSeeSky(out.relative(dir, 2))) continue;
                // ground outside, two steps back from the glass: stooped, its face comes up against it
                BlockPos out2 = out.relative(dir);
                if (!l.getBlockState(out2).getCollisionShape(l, out2).isEmpty()) continue;
                BlockPos g = null;
                for (int k = 1; k <= 5; k++) {
                    BlockPos q = out2.below(k);
                    BlockState qs = l.getBlockState(q);
                    if (qs.is(Blocks.SNOW) || qs.is(com.krolasyon.wendigo.registry.ModBlocks.TRACK.get()) || qs.getBlock() instanceof com.krolasyon.wendigo.block.BloodBlock) { g = q; break; }
                    if (!qs.getCollisionShape(l, q).isEmpty()) { g = q.above(); break; }
                }
                if (g == null || w.getY() - g.getY() > 2 || w.getY() - g.getY() < 1) continue;
                boolean room = true;
                for (int k = 0; k < 3; k++) room &= !l.getBlockState(g.above(k)).isCollisionShapeFullBlock(l, g.above(k));
                if (!room) continue;
                Vec3 glass = Vec3.atCenterOf(w);
                if (!Senses.clearThroughGlass(l, p.getEyePosition(), glass)) continue;
                double dd = w.distSqr(pp);
                if (dd < bd) { bd = dd; window = w; peekAt = Vec3.atBottomCenterOf(g); }
            }
        }
        return window != null;
    }

    /** at the window, looking in; when they see it, it holds their eye a moment, and is gone */
    void peek(ServerLevel l, ServerPlayer p, double d) {
        if (window == null || peekAt == null || !Senses.isGlass(l.getBlockState(window)) || !Senses.indoors(l, p.blockPosition())
                || Senses.fireNear(l, p.blockPosition(), 5) || stateTicks > 20 * 45) {
            knockCd = 20 * 120;
            window = null;
            state(STALK);
            return;
        }
        double off = Math.hypot(getX() - peekAt.x, getZ() - peekAt.z);
        if (off > 1.6 || Math.abs(getY() - peekAt.y) > 0.9) {
            peekSeen = 0;
            getNavigation().moveTo(peekAt.x, peekAt.y, peekAt.z, 0.8);
            if (stateTicks > 20 * 25) stateTicks = 20 * 46;          // cannot get there
            return;
        }
        // the last step up to it, then square on to the glass
        getNavigation().stop();
        if (off > 0.25) {
            getMoveControl().setWantedPosition(peekAt.x, peekAt.y, peekAt.z, 0.5);
            if (off > 0.45) return;
        }
        Vec3 glass = Vec3.atCenterOf(window);
        float yaw = (float) Math.toDegrees(Math.atan2(glass.z - getZ(), glass.x - getX())) - 90f;
        setYRot(yaw);
        yBodyRot = yaw;
        getLookControl().setLookAt(p, 30, 30);
        Vec3 face = getEyePosition();
        if (Senses.looksAt(p, face, 0.8) || Senses.looksAt(p, Vec3.atCenterOf(window), 0.9)) {
            if (++peekSeen == 1) {
                l.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("stinger"), SoundSource.HOSTILE, 1.0f, 1f);
                l.playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("breath"), SoundSource.HOSTILE, 1.2f, deep(0.8f));
                if (DEBUG) com.krolasyon.wendigo.WendigoMod.LOG.info("[RAID] seen at the window");
            }
            if (peekSeen == 12 && actCd <= 0) { act(random.nextBoolean() ? "head_turn" : "twitch", 16); actCd = 40; }
            if (peekSeen >= 50) {
                act("leap_back", 12);
                knockCd = 20 * 150;
                window = null;
                startFlee(p, 60);
            }
            return;
        }
        // they have not looked round: it taps at the glass
        if (stateTicks % 70 == 35) {
            l.playSound(null, window, SoundEvents.GLASS_HIT, SoundSource.HOSTILE, 1.0f, 0.6f);
            l.playSound(null, window, SoundEvents.GLASS_HIT, SoundSource.HOSTILE, 0.8f, 0.55f);
            act("point", 10);
        }
        if (stateTicks % 70 == 0 && random.nextBoolean())
            l.playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("breath"), SoundSource.HOSTILE, 0.9f, deep(0.85f));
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
            level().playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("scream"), SoundSource.HOSTILE, 6.0f, deep(0.95f + random.nextFloat() * 0.1f));
        } else {
            act("drop", 8);
            level().playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("roar"), SoundSource.HOSTILE, 2.5f, deep(1f));
        }
    }

    void chase(ServerLevel l, ServerPlayer p, double d, boolean fire, boolean torch, boolean alone) {
        // fire in its face: it will not; it backs off and goes round
        if (fire || (torch && d < 9 && Senses.seenBy(p, this))) {
            act("leap_back", 18);
            l.playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("hurt"), SoundSource.HOSTILE, 1.2f, deep(1.2f));
            aggression *= 0.5f;
            startFlee(p, 80);
            return;
        }
        if (stateTicks > 20 * 30 || d > 70) { startFlee(p, 100); return; }
        if (plow(l, p, d)) getMoveControl().setWantedPosition(p.getX(), p.getY(), p.getZ(), d > 6 ? 1.45 : 1.15);
        else getNavigation().moveTo(p, d > 6 ? 1.45 : 1.15);
        // instead of killing them here, it may take them: alone, nothing burning, after it has drawn blood
        if (d < 3.0 && attackCd <= 0 && hits >= 1 && Settings.kidnap && alone && !torch && p.getVehicle() == null
                && !Senses.indoors(l, p.blockPosition()) && random.nextInt(3) == 0 && hasLineOfSight(p)) {
            kidnap(l, p);
            return;
        }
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
                l.playSound(null, p.getX(), p.getY() + 1, p.getZ(), ModSounds.get("growl"), SoundSource.HOSTILE, 1.5f, deep(1.1f));
            }
            // a few strikes and it is gone, before the others come running
            if (hits >= 3 || (!alone && hits >= 2)) {
                aggression = 0.15f;
                startFlee(p, 120);
                if (random.nextBoolean() && com.krolasyon.wendigo.game.Memory.human())
                    l.playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("own.en." + ModSounds.OWN[random.nextInt(3)]), SoundSource.HOSTILE, 3f, 1f);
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
        l.playSound(null, getX(), getY() + 2, getZ(), ModSounds.get("whisper"), SoundSource.HOSTILE, 1.0f, deep(0.8f));
        discard();
    }

    void sounds(ServerLevel l, ServerPlayer p, double d, boolean seen) {
        if (ambientCd > 0) return;
        ambientCd = 120 + random.nextInt(240);
        int s = state();
        String snd = s == CHASE ? "growl" : s == STARE || s == HIDE ? (random.nextBoolean() ? "clack" : "breath")
                : s == CROUCH ? "breath" : d < 20 ? (random.nextBoolean() ? "breath" : "sniff") : random.nextInt(4) == 0 ? "growl" : null;
        if (snd != null) l.playSound(null, getX(), getY() + 3, getZ(), ModSounds.get(snd), SoundSource.HOSTILE, 1.0f, deep(0.9f + random.nextFloat() * 0.2f));
        if (s == ROAM && random.nextInt(3) == 0 && actCd <= 0) { act("sniff".equals(snd) ? "notice" : "head_snap", 10); actCd = 200; }
    }

    // ------------------------------------------------------------------ other prey
    /** something to kill that is not a person: a deer of a cow, a villager, a zombie; never anything near the fire */
    boolean startHunt(ServerLevel l, double r) { return startHunt(l, r, false); }

    boolean startHunt(ServerLevel l, double r, boolean anywhere) {
        LivingEntity best = null;
        double bd = 1e9;
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r),
                e -> e.isAlive() && (e instanceof net.minecraft.world.entity.animal.Animal || e instanceof net.minecraft.world.entity.npc.AbstractVillager
                        || (e instanceof net.minecraft.world.entity.monster.Monster && !(e instanceof net.minecraft.world.entity.monster.Creeper)))
                        && !(e instanceof WendigoEntity) && !Senses.fireNear(l, e.blockPosition(), 4))) {
            if (!anywhere && !Senses.playersNear(l, e.position(), 14).isEmpty()) continue;
            double dd = distanceToSqr(e);
            if (dd < bd) { bd = dd; best = e; }
        }
        huntCd = 20 * 60 + random.nextInt(20 * 90);
        if (best == null) return false;
        preyId = best.getUUID();
        huntT = 0;
        goal = null;
        state(HUNT);
        return true;
    }

    void hunt(ServerLevel l) {
        Entity e = preyId == null ? null : l.getEntity(preyId);
        if (!(e instanceof LivingEntity prey) || !prey.isAlive() || ++huntT > 20 * 30 || distanceTo(prey) > 64) {
            preyId = null;
            state(STALK);
            return;
        }
        double d = distanceTo(prey);
        getLookControl().setLookAt(prey, 30, 30);
        getNavigation().moveTo(prey, d > 8 ? 1.4 : 1.2);
        if (d < 3.2 && attackCd <= 0) {
            String a = random.nextBoolean() ? "swipe_l" : "lunge";
            act(a, 8);
            attackCd = 16;
            prey.hurt(damageSources().mobAttack(this), 16f);
            l.playSound(null, prey.getX(), prey.getY() + 1, prey.getZ(), ModSounds.get("tear"), SoundSource.HOSTILE, 1.4f, deep(0.9f + random.nextFloat() * 0.2f));
        }
    }

    /** (commands) go and kill something now; take this player now */
    public boolean huntNow() { undisguise(); if (state() == DISGUISE || state() == TEAR) state(STALK); huntCd = 0; return startHunt((ServerLevel) level(), 64, true); }

    public boolean grabNow(ServerPlayer p) {
        undisguise();
        if (state() == DISGUISE || state() == TEAR) state(STALK);
        if (p.getVehicle() != null) return false;
        kidnap((ServerLevel) level(), p);
        return state() == CARRY;
    }

    // ------------------------------------------------------------------ eating
    /** it has killed something: it goes to the body and eats */
    public void feedOn(CorpseEntity c) {
        if (state() == CARRY) return;
        feedOn = c.getUUID();
        feedT = 0;
        dragT = 0;
        preyId = null;
        state(FEED);
    }

    CorpseEntity food(ServerLevel l) {
        Entity e = feedOn == null ? null : l.getEntity(feedOn);
        return e instanceof CorpseEntity c && c.isAlive() && !c.isDone() ? c : null;
    }

    void feed(ServerLevel l, ServerPlayer p) {
        CorpseEntity c = food(l);
        if (c == null) { leaveFood(l); return; }
        feedT++;
        double d = p == null ? 1e9 : distanceTo(p);
        // dragging it off somewhere quiet
        if (dragT > 0) {
            dragT--;
            c.setFeeding(false);
            Vec3 fwd = Vec3.directionFromRotation(0, yBodyRot).scale(1.1);
            Vec3 from = c.position();
            c.carried = 3;
            c.setPos(getX() + fwd.x, getY(), getZ() + fwd.z);
            if (random.nextInt(5) == 0) com.krolasyon.wendigo.game.Gore.trail(l, from, c.position());
            if (goal == null || position().distanceTo(goal) < 2 || dragT == 0) { dragT = 0; goal = null; getNavigation().stop(); }
            else getNavigation().moveTo(goal.x, goal.y, goal.z, 1.15);
            return;
        }
        double cd = distanceTo(c);
        if (cd > 2.4) {
            c.setFeeding(false);
            getNavigation().moveTo(c.getX(), c.getY(), c.getZ(), 1.0);
            if (feedT > 20 * 20) leaveFood(l);
            return;
        }
        getNavigation().stop();
        getLookControl().setLookAt(c.getX(), c.getY(), c.getZ());
        c.setFeeding(true);
        bloodyT = 20 * 150;
        c.setEaten(c.getEaten() + (c.isPerson() ? 1f / (20 * 32) : 1f / (20 * 18)));
        aggression = Math.max(0f, aggression - 0.0025f);
        if (feedT % 24 == 0) {
            String snd = random.nextInt(3) == 0 ? "tear" : "eat";
            l.playSound(null, c.getX(), c.getY() + 0.5, c.getZ(), ModSounds.get(snd), SoundSource.HOSTILE, 1.6f, deep(0.85f + random.nextFloat() * 0.2f));
            if (random.nextInt(4) == 0) l.playSound(null, c.getX(), c.getY() + 0.5, c.getZ(), ModSounds.get("crack"), SoundSource.HOSTILE, 1.2f, deep(0.9f));
        }
        if (random.nextInt(50) == 0) com.krolasyon.wendigo.game.Gore.splatter(l, c.position(), 1, 1.2);
        // half eaten: its voice is in it now
        if (!c.tasted && c.getEaten() >= 0.45f) taste(c);
        if (c.getEaten() >= 1f) {
            c.finish(l);
            leaveFood(l);
            l.playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("breath"), SoundSource.HOSTILE, 1.4f, deep(0.8f));
            return;
        }
        // someone is coming: it lifts its head, and either drags the body away or comes for them
        if (p != null && d < 16 && (Senses.seenBy(p, this) || d < 8)) {
            if ((provoked || aggression > 1.2f) && !Senses.holdsFire(p)) {
                leaveFood(l);
                startChase(p, d > 8);
            } else {
                act("notice", 10);
                l.playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("growl"), SoundSource.HOSTILE, 1.8f, deep(0.85f));
                dragT = 20 * 8;
                goal = Senses.away(l, position(), p.position(), 26);
            }
        }
    }

    // ------------------------------------------------------------------ wearing someone it has eaten
    private UUID guiseId;
    private String guiseName;
    private int guiseT, guiseStare, guiseSay, guiseCd = 20 * 60;
    private boolean guiseLeaving;

    /** come to p as someone it has eaten: never as p, and only while nobody can see it change */
    boolean tryDisguise(ServerLevel l, ServerPlayer p) {
        if (!Settings.disguise || !com.krolasyon.wendigo.game.Memory.human()) return false;
        List<UUID> ids = com.krolasyon.wendigo.game.Memory.eatenIds();
        ids.remove(p.getUUID());
        if (ids.isEmpty()) return false;
        for (ServerPlayer o : Senses.playersNear(l, position(), 160)) if (Senses.seenBy(o, this)) return false;
        // a friend of theirs who is not here right now, if it has one
        List<UUID> absent = new ArrayList<>();
        for (UUID id : ids) {
            ServerPlayer on = l.getServer().getPlayerList().getPlayer(id);
            if (on == null || on.distanceTo(p) > 64) absent.add(id);
        }
        // never someone standing beside them: the one it comes as is always somewhere else
        if (absent.isEmpty()) return false;
        UUID id = absent.get(random.nextInt(absent.size()));
        String name = com.krolasyon.wendigo.game.Memory.nameOf(id);
        if (name == null) return false;
        disguiseAs(l, p, id, name);
        return true;
    }

    /** take the shape of `name` (their skin if it ever saw it) and walk to p */
    public void disguiseAs(ServerLevel l, ServerPlayer p, UUID id, String name) {
        if (state() == CARRY) dropCarried(l, false);
        if (state() == FEED) leaveFood(l);
        String[] skin = com.krolasyon.wendigo.game.Memory.look(id);
        setDisguise(id + "|" + name + "|" + (skin == null ? "" : skin[0]) + "|" + (skin == null ? "" : skin[1]));
        guiseId = id;
        guiseName = name;
        guiseT = 0;
        guiseStare = 0;
        guiseSay = 50 + random.nextInt(60);
        guiseLeaving = false;
        targetId = p.getUUID();
        scream = 0;
        flag(SCREAMING, false);
        busy = 0;
        lure = null;
        setAnim("");
        getNavigation().stop();
        state(DISGUISE);
    }

    void disguiseTick(ServerLevel l) {
        if (!isDisguised() || guiseId == null) {
            // the shape was lost (it was loaded from disk, or cleared): be itself again
            if (isDisguised()) undisguise();
            state(STALK);
            return;
        }
        guiseT++;
        // whoever comes right up to it, or looks at it from close for long, sees what it is
        boolean watched = false;
        for (ServerPlayer o : Senses.playersNear(l, position(), 9)) {
            if (o.isCreative()) continue;
            double d = distanceTo(o);
            if (d < 2.4) { reveal(l, o); return; }
            if (d < 7 && Senses.seenBy(o, this)) {
                watched = true;
                if (++guiseStare > 70) { reveal(l, o); return; }
            }
        }
        if (!watched) guiseStare = Math.max(0, guiseStare - 1);
        ServerPlayer p = target(l);
        if (p == null || guiseT > 20 * 100) guiseLeaving = true;
        if (guiseLeaving) {
            // it gives the shape up only where nobody sees, and well away
            boolean seen = false;
            ServerPlayer near = null;
            for (ServerPlayer o : Senses.playersNear(l, position(), 160)) {
                seen |= Senses.seenBy(o, this);
                if (near == null || o.distanceTo(this) < near.distanceTo(this)) near = o;
            }
            if (!seen && (near == null || distanceTo(near) > 24)) {
                undisguise();
                guiseCd = 20 * (240 + random.nextInt(240));
                state(STALK);
                return;
            }
            if (near != null && (getNavigation().isDone() || tickCount % 40 == 0)) {
                Vec3 g = Senses.away(l, position(), near.position(), 32);
                getNavigation().moveTo(g.x, g.y, g.z, walkSpeed());
            }
            return;
        }
        double d = distanceTo(p);
        getLookControl().setLookAt(p, 30, 30);
        if (d > 2.0) {
            if (getNavigation().isDone() || tickCount % 10 == 0) getNavigation().moveTo(p, walkSpeed());
        } else getNavigation().stop();
        if (--guiseSay <= 0) {
            speakAs(l, p);
            guiseSay = 20 * (7 + random.nextInt(8));
        }
    }

    /** a person's walk, whatever it has grown into */
    double walkSpeed() {
        double a = getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        // a mob's push goes with the square of its speed: 0.33 is an unhurried person, about 3.4 blocks a second
        return a <= 0 ? 1 : 0.33 / a;
    }

    /** in their voice: what the microphone caught of them, the last things they wrote, the lines it has */
    void speakAs(ServerLevel l, ServerPlayer p) {
        Vec3 at = position().add(0, 1.6, 0);
        if (Settings.realVoice && com.krolasyon.wendigo.voice.VoiceBridge.available() && com.krolasyon.wendigo.voice.VoiceBridge.hasClips(guiseId)
                && random.nextFloat() < 0.7f && com.krolasyon.wendigo.voice.VoiceBridge.play(l, at, guiseId, p.getUUID(), 0.1f)) return;
        List<String> words = new ArrayList<>(com.krolasyon.wendigo.game.Memory.words(guiseId));
        words.addAll(Mimicry.said(guiseId));
        if (Settings.chatMimic && !words.isEmpty() && random.nextFloat() < 0.45f) {
            Component line = Component.literal(words.get(random.nextInt(words.size())));
            for (ServerPlayer o : Senses.playersNear(l, position(), 64)) Mimicry.fakeChat(o, guiseName, line);
            return;
        }
        if (Settings.voiceMimic) {
            String line = Mimicry.pickLine(learned, random, Senses.indoors(l, p.blockPosition()));
            Mimicry.play(l, at, ModSounds.get("voice.en." + line + "." + Mimicry.voiceOf(guiseName)), 2.5f, 1f);
            if (Settings.chatMimic && random.nextFloat() < 0.4f)
                for (ServerPlayer o : Senses.playersNear(l, position(), 64)) Mimicry.fakeChat(o, guiseName, Component.translatable("wendigo.say." + line));
        }
    }

    /** the shape splits open: smoke, a crack of bone, and it is itself, and on them */
    /** found out: the shape it wears starts to come apart (see tearTick), and then it comes for whoever saw */
    void reveal(ServerLevel l, ServerPlayer who) {
        if (state() == TEAR) return;
        guiseCd = 20 * (300 + random.nextInt(300));
        targetId = who.getUUID();
        provoked = true;
        aggression = Math.max(aggression, 1.0f);
        getNavigation().stop();
        state(TEAR);
        l.playSound(null, who.getX(), who.getY() + 1, who.getZ(), ModSounds.get("stinger"), SoundSource.HOSTILE, 1.2f, 1f);
        // the last sound it makes in their shape is theirs
        l.playSound(null, getX(), getY() + 1.6, getZ(), ModSounds.get("scream"), SoundSource.HOSTILE, 1.6f, 1.6f);
    }

    /**
     * Two seconds: the person it is wearing jerks, the head goes back too far, the body stretches and the bones crack;
     * then it bursts, the pieces of them fly off, and the Wendigo straightens up out of the middle and roars.
     */
    void tearTick(ServerLevel l) {
        getNavigation().stop();
        setDeltaMovement(getDeltaMovement().multiply(0, 1, 0));
        ServerPlayer p = target(l);
        if (p != null) getLookControl().setLookAt(p, 30, 30);
        int t = stateTicks;
        var blood = new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK,
                net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK.defaultBlockState());
        if (t < TEAR_BURST) {
            if (t % 5 == 1) l.playSound(null, getX(), getY() + 1.2, getZ(), ModSounds.get("crack"), SoundSource.HOSTILE, 1.6f + t * 0.05f, 0.8f + t * 0.03f);
            if (t % 3 == 0) l.sendParticles(blood, getX(), getY() + 1.0 + random.nextDouble() * 0.8, getZ(), 4, 0.2, 0.3, 0.2, 0.05);
            if (t == TEAR_BURST - 8) l.playSound(null, getX(), getY() + 1.2, getZ(), ModSounds.get("tear"), SoundSource.HOSTILE, 2f, 0.9f);
        } else if (t == TEAR_BURST) {
            // it bursts out of them
            l.sendParticles(blood, getX(), getY() + 1.2, getZ(), 90, 0.5, 0.8, 0.5, 0.25);
            l.sendParticles(new net.minecraft.core.particles.ItemParticleOption(net.minecraft.core.particles.ParticleTypes.ITEM,
                    new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BEEF)), getX(), getY() + 1.2, getZ(), 25, 0.4, 0.6, 0.4, 0.2);
            l.sendParticles(new net.minecraft.core.particles.ItemParticleOption(net.minecraft.core.particles.ParticleTypes.ITEM,
                    new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BONE)), getX(), getY() + 1.2, getZ(), 12, 0.4, 0.6, 0.4, 0.2);
            l.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.4, getZ(), 30, 0.5, 1.2, 0.5, 0.03);
            l.playSound(null, getX(), getY() + 1.5, getZ(), ModSounds.get("tear"), SoundSource.HOSTILE, 3f, deep(0.75f));
            l.playSound(null, getX(), getY() + 1.5, getZ(), ModSounds.get("crack"), SoundSource.HOSTILE, 3f, deep(0.6f));
            l.playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("roar"), SoundSource.HOSTILE, 3.5f, deep(0.95f));
            act("roar", TEAR_TICKS - TEAR_BURST);
        } else if (t >= TEAR_TICKS) {
            // done: itself again, full size, and after them
            undisguise();
            state(STALK);
            if (p != null) startChase(p, true);
        }
    }

    void undisguise() {
        if (isDisguised()) setDisguise("");
        guiseId = null;
        guiseName = null;
    }

    // ------------------------------------------------------------------ growing on what it eats
    private double baseHp = -1, baseDmg, baseSpd, baseKb;

    /**
     * Every meal fills it out: taller, heavier through the shoulders and haunches, the antlers wider, the voice deeper,
     * harder to kill and harder hitting. Its size is the world's memory of what it has eaten, so a new one is as big.
     */
    public void grow(boolean loud) {
        float g = com.krolasyon.wendigo.game.Memory.growth();
        float was = getGrowth();
        if (Math.abs(g - was) < 0.004f && baseHp > 0) return;
        var hp = getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        var dmg = getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        var spd = getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        if (baseHp < 0) {
            baseHp = hp.getBaseValue();
            baseDmg = dmg == null ? 0 : dmg.getBaseValue();
            baseSpd = spd.getBaseValue();
        }
        float frac = getHealth() / getMaxHealth();
        int stageWas = com.krolasyon.wendigo.game.Stage.of(was);
        hp.setBaseValue(baseHp * (1 + 1.6 * g));
        if (dmg != null) dmg.setBaseValue(baseDmg * (1 + 1.1 * g));
        spd.setBaseValue(baseSpd * (1 + 0.12 * g));
        setGrowth(g);
        setHealth(Math.max(1, frac * getMaxHealth()));
        if (loud && g > was + 0.004f && level() instanceof ServerLevel l) {
            // it straightens up into its new size: bones cracking, then a roar
            act("roar", 40);
            l.playSound(null, getX(), getY() + 2, getZ(), ModSounds.get("crack"), SoundSource.HOSTILE, 2f, deep(0.7f));
            l.playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("roar"), SoundSource.HOSTILE, 4f, deep(0.85f));
            int stage = com.krolasyon.wendigo.game.Stage.of(g);
            if (stage > stageWas) {
                // it has become something else: the whole forest hears it
                act("roar", 60);
                l.playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("roar"), SoundSource.HOSTILE, 14f, deep(0.7f));
                l.playSound(null, getX(), getY() + 2, getZ(), ModSounds.get("tear"), SoundSource.HOSTILE, 3f, 0.6f);
                var blood = new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK,
                        net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK.defaultBlockState());
                double top = getBbHeight();
                if (stage == 2) l.sendParticles(blood, getX(), getY() + top * 0.75, getZ(), 70, 0.5, 0.6, 0.5, 0.2);   // the back splits
                l.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, getX(), getY() + top * 0.5, getZ(), 30, 0.6, 1.0, 0.6, 0.02);
                for (ServerPlayer o : Senses.playersNear(l, position(), 200))
                    o.displayClientMessage(Component.translatable("wendigo.stage." + com.krolasyon.wendigo.game.Stage.NAMES[stage])
                            .withStyle(net.minecraft.ChatFormatting.DARK_RED, net.minecraft.ChatFormatting.ITALIC), true);
            }
        }
    }

    boolean giant() { return com.krolasyon.wendigo.game.Stage.of(getGrowth()) == 2; }

    private boolean plowing;
    private int plowCd, plowStuck, lastBroke = -1000;

    /**
     * Whether a giant goes for p in a straight line, through the trees between (giantTick breaks them), rather than
     * the long way round: when the way round is much longer, or there is none. It gives that up for a while if it
     * runs into something that is not a tree (rock, a wall) and gets nowhere.
     */
    boolean plow(ServerLevel l, ServerPlayer p, double d) {
        if (!giant() || !Settings.treeBreak || d < 2.5 || d > 48
                || !l.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING)) return plowing = false;
        if (plowCd > 0) { plowCd--; return plowing = false; }
        if (plowing) {
            plowStuck = horizontalCollision && tickCount - lastBroke > 12 ? plowStuck + 1 : 0;
            if (plowStuck > 25) { plowStuck = 0; plowCd = 100; return plowing = false; }
        }
        if (tickCount % 10 == 0 || (!plowing && getNavigation().isDone())) {
            var path = getNavigation().createPath(p, 0);
            double along = 0;
            if (path != null && path.canReach()) {
                Vec3 at = position();
                for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
                    Vec3 n = Vec3.atBottomCenterOf(path.getNodePos(i));
                    along += at.distanceTo(n);
                    at = n;
                }
            }
            boolean was = plowing;
            int line = throughTrees(l, p);
            // trees and nothing else between: straight through them. Otherwise only if the way round is long, or none
            plowing = line > 0 || (line == 0 && (path == null || !path.canReach() || along > d * 1.35 + 3));
            if (plowing && !was) getNavigation().stop();

        }
        return plowing;
    }

    /**
     * A giant on the move comes through the forest rather than round it: the leaves and trunks in its way give, a few
     * a tick, with the sound of wood going. Only trees (logs with live leaves about them) and natural leaves; never a
     * thing anyone built. Off with the gamerule mobGriefing or the setting treeBreak.
     */
    void giantTick(ServerLevel l) {
        if (!giant() || !Settings.treeBreak || isDisguised() || tickCount % 3 != 0) return;
        if (!l.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING)) return;
        Vec3 v = getDeltaMovement();
        double sp = v.horizontalDistance();
        boolean pushing = horizontalCollision || getNavigation().isInProgress() || getMoveControl().hasWanted();
        if (sp < 0.02 && !horizontalCollision) return;
        if (!pushing) return;
        // which way it is going: at whoever it is plowing toward, else where it wants to be, else moving, else facing
        Vec3 dir = null;
        ServerPlayer at = plowing && state() == CHASE ? target(l) : null;
        if (at != null) {
            Vec3 w = new Vec3(at.getX() - getX(), 0, at.getZ() - getZ());
            if (w.lengthSqr() > 0.01) dir = w.normalize();
        }
        if (dir == null && getMoveControl().hasWanted()) {
            Vec3 w = new Vec3(getMoveControl().getWantedX() - getX(), 0, getMoveControl().getWantedZ() - getZ());
            if (w.lengthSqr() > 0.01) dir = w.normalize();
        }
        if (dir == null) dir = sp > 0.01 ? new Vec3(v.x / sp, 0, v.z / sp) : Vec3.directionFromRotation(0, getYRot());
        var box = getBoundingBox().expandTowards(dir.scale(1.0)).deflate(0.05, 0, 0.05);
        int minY = (int) Math.floor(box.minY + 0.6), maxY = (int) Math.floor(box.maxY);   // not the ground it stands on
        int broke = 0;
        var pos = new BlockPos.MutableBlockPos();
        for (int y = minY; y <= maxY && broke < 6; y++)
            for (int x = (int) Math.floor(box.minX); x <= (int) Math.floor(box.maxX) && broke < 6; x++)
                for (int z = (int) Math.floor(box.minZ); z <= (int) Math.floor(box.maxZ) && broke < 6; z++) {
                    pos.set(x, y, z);
                    BlockState st = l.getBlockState(pos);
                    if (st.isAir() || !breakable(l, pos, st)) continue;
                    boolean log = st.is(net.minecraft.tags.BlockTags.LOGS);
                    l.destroyBlock(pos.immutable(), log && random.nextInt(3) == 0, this);
                    lastBroke = tickCount;
                    if (log) l.playSound(null, pos, ModSounds.get("crack"), SoundSource.HOSTILE, 1.4f, 0.55f + random.nextFloat() * 0.2f);
                    broke++;
                }
    }

    /** along the straight line to p at its own height: 1 if only trees stand in the way, 0 if nothing, -1 if anything else does */
    int throughTrees(ServerLevel l, ServerPlayer p) {
        Vec3 a = position(), b = p.position();
        double len = Math.sqrt((b.x - a.x) * (b.x - a.x) + (b.z - a.z) * (b.z - a.z));
        if (len < 1) return 0;
        boolean tree = false;
        var pos = new BlockPos.MutableBlockPos();
        int top = (int) Math.ceil(getBbHeight());
        for (double t = 0.8; t < len - 0.8; t += 0.6) {
            double x = a.x + (b.x - a.x) * t / len, z = a.z + (b.z - a.z) * t / len;
            double y = a.y + (b.y - a.y) * t / len;
            for (int dy = 1; dy <= top; dy++) {
                pos.set(Math.floor(x), Math.floor(y) + dy, Math.floor(z));
                BlockState st = l.getBlockState(pos);
                if (st.isAir() || st.getCollisionShape(l, pos).isEmpty()) continue;
                if (naturalLeaves(st) || st.is(net.minecraft.tags.BlockTags.LOGS)) tree = true;
                else return -1;
            }
        }
        return tree ? 1 : 0;
    }

    static boolean naturalLeaves(BlockState st) {
        return st.is(net.minecraft.tags.BlockTags.LEAVES) && !(st.hasProperty(net.minecraft.world.level.block.LeavesBlock.PERSISTENT)
                && st.getValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT));
    }

    static boolean breakable(ServerLevel l, BlockPos pos, BlockState st) {
        if (naturalLeaves(st)) return true;
        if (!st.is(net.minecraft.tags.BlockTags.LOGS) || st.getDestroySpeed(l, pos) < 0) return false;
        // a trunk: a tree's own leaves somewhere above it
        var q = new BlockPos.MutableBlockPos();
        for (int dy = 0; dy <= 8; dy++)
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++)
                    if (naturalLeaves(l.getBlockState(q.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz)))) return true;
        return false;
    }

    /** its voice drops as it grows */
    float deep(float pitch) { return pitch * (1 - 0.22f * getGrowth()); }

    void taste(CorpseEntity c) {
        c.tasted = true;
        if (c.isPerson()) {
            UUID id = c.ownerId();
            if (id != null) {
                if (level().getServer() != null && level().getServer().getPlayerList().getPlayer(id) != null)
                    com.krolasyon.wendigo.game.Memory.rememberLook(level().getServer().getPlayerList().getPlayer(id));
                com.krolasyon.wendigo.game.Memory.ateHuman(id, c.ownerName(), Mimicry.said(id));
            }
        } else com.krolasyon.wendigo.game.Memory.ate(c.getKind());
        if (DEBUG) com.krolasyon.wendigo.WendigoMod.LOG.info("[WENDIGO] tasted {} -> {}", c.getKind(), com.krolasyon.wendigo.game.Memory.describe());
        grow(true);
    }

    void leaveFood(ServerLevel l) {
        CorpseEntity c = food(l);
        if (c != null) {
            c.setFeeding(false);
            if (!c.tasted && c.getEaten() >= 0.3f) taste(c);
        }
        feedOn = null;
        dragT = 0;
        goal = null;
        if (state() == FEED) state(STALK);
    }

    // ------------------------------------------------------------------ taking someone
    void kidnap(ServerLevel l, ServerPlayer p) {
        act("grab", 16);
        bloodyT = 20 * 150;
        if (!p.startRiding(this, true)) return;
        carryId = p.getUUID();
        carryT = 0;
        struggle = 0;
        carryDmg = 0;
        // its lair: a long way off, away from everyone else
        Vec3 others = Vec3.ZERO;
        int n = 0;
        for (ServerPlayer o : Senses.playersNear(l, position(), 128)) if (o != p) { others = others.add(o.position()); n++; }
        Vec3 from = n > 0 ? others.scale(1.0 / n) : p.position().add(p.getViewVector(1f));
        lair = Senses.away(l, position(), from, 56 + random.nextInt(20));
        state(CARRY);
        p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 20 * 14, 0, false, false));
        l.playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("roar"), SoundSource.HOSTILE, 2.5f, deep(0.9f));
        if (DEBUG) com.krolasyon.wendigo.WendigoMod.LOG.info("[WENDIGO] took {} toward {}", p.getGameProfile().getName(), lair);
    }

    ServerPlayer carried(ServerLevel l) {
        if (carryId == null) return null;
        var p = l.getPlayerByUUID(carryId);
        return p instanceof ServerPlayer sp && sp.isAlive() && !sp.isSpectator() ? sp : null;
    }

    void carry(ServerLevel l) {
        ServerPlayer v = carried(l);
        if (v == null || lair == null) { dropCarried(l, false); state(STALK); return; }
        carryT++;
        if (struggleCd > 0) struggleCd--;
        // they fought free for a moment (sneaking): it takes them again, until they have fought enough
        if (v.getVehicle() != this) {
            if (struggleCd == 0) {
                struggle++;
                struggleCd = 10;
                act(random.nextBoolean() ? "flinch" : "twitch", 4);
            }
            if (struggle >= 12 || v.distanceTo(this) > 4) {
                dropCarried(l, false);
                l.playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("hurt"), SoundSource.HOSTILE, 2f, deep(0.9f));
                startFlee(v, 60);
                return;
            }
            v.startRiding(this, true);
        }
        getNavigation().moveTo(lair.x, lair.y, lair.z, 1.4);
        if (carryT % 50 == 0) l.playSound(null, getX(), getY() + 3, getZ(), ModSounds.get(random.nextBoolean() ? "breath" : "growl"), SoundSource.HOSTILE, 1.5f, deep(0.9f));
        if (carryT % 100 == 0) v.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0, false, false));
        if (position().distanceTo(lair) < 3.5 || carryT > 20 * 30 || (carryT > 60 && getNavigation().isDone() && position().distanceTo(lair) > 6 && carryT % 40 == 0 && random.nextInt(3) == 0)) {
            // there: it puts them down in the dark, far from the others, and leaves them to find their way back. For now.
            dropCarried(l, true);
            targetId = v.getUUID();
            aggression = 0.55f;
            known.put(v.getUUID(), Math.max(known.getOrDefault(v.getUUID(), 0), PATIENCE));
            startFlee(v, 60);
        }
    }

    void dropCarried(ServerLevel l, boolean atLair) {
        ServerPlayer v = carried(l);
        carryId = null;
        lair = null;
        if (v != null) {
            if (v.getVehicle() == this) v.stopRiding();
            if (atLair) {
                v.hurt(damageSources().mobAttack(this), 3f);
                v.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 20 * 10, 0, false, true));
                v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 6, 1, false, true));
                act("leap_back", 12);
            }
        }
        if (state() == CARRY) state(STALK);
    }

    /** whoever it carries is held against its chest */
    @Override
    protected void positionRider(Entity e, MoveFunction f) {
        if (!hasPassenger(e)) return;
        Vec3 fwd = Vec3.directionFromRotation(0, yBodyRot).scale(0.45);
        f.accept(e, getX() + fwd.x, getY() + 1.35, getZ() + fwd.z);
    }

    @Override
    protected boolean canAddPassenger(Entity e) { return getPassengers().isEmpty() && e instanceof net.minecraft.world.entity.player.Player; }

    // ------------------------------------------------------------------ being hurt, dying
    @Override
    public boolean hurt(DamageSource src, float amt) {
        if (src.is(DamageTypeTags.IS_FALL) || src.is(DamageTypeTags.IS_DROWNING) || src.is(DamageTypeTags.IS_FREEZING)) return false;
        if (src.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)) return false;
        if (!level().isClientSide && isDisguised() && state() != TEAR && level() instanceof ServerLevel sl) {
            ServerPlayer who = src.getEntity() instanceof ServerPlayer sp ? sp : target(sl);
            if (who != null && !who.isCreative()) reveal(sl, who);
            else { undisguise(); state(STALK); }
        }
        boolean burn = src.is(DamageTypeTags.IS_FIRE);
        if (burn) amt *= 2.5f;
        boolean r = super.hurt(src, amt);
        // coming out of someone's shape, nothing else gets in the way of it: it will chase once it is out
        if (state() == TEAR) return r;
        if (r && !level().isClientSide && isAlive()) {
            Entity by = src.getEntity();
            // hurt enough, or burnt, it lets go of whoever it is carrying
            if (state() == CARRY) {
                carryDmg += amt;
                if (burn || carryDmg >= 10) {
                    ServerPlayer v = carried((ServerLevel) level());
                    dropCarried((ServerLevel) level(), false);
                    level().playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("scream"), SoundSource.HOSTILE, 3f, deep(1.2f));
                    if (by instanceof ServerPlayer sp) startFlee(sp, 200);
                    else if (v != null) startFlee(v, 200);
                    return r;
                }
            }
            if (state() == FEED) leaveFood((ServerLevel) level());
            if (by instanceof ServerPlayer sp) {
                targetId = sp.getUUID();
                wary.merge(sp.getUUID(), src.getDirectEntity() != by ? 2 : 1, Integer::sum);   // arrows teach it more
                provoked = true;
            }
            if (actCd <= 0 || burn) { act(random.nextBoolean() ? "flinch" : "twitch", 6); actCd = 20; }
            if (burn || getHealth() < getMaxHealth() * 0.35f) {
                if (by instanceof ServerPlayer sp) { act("leap_back", 14); startFlee(sp, 300); }
                level().playSound(null, getX(), getY() + 3, getZ(), ModSounds.get("scream"), SoundSource.HOSTILE, 3f, deep(1.25f));
            } else if (by instanceof ServerPlayer sp && state() != CHASE && state() != FLEE) {
                if (aggression > 0.3f || distanceTo(sp) < 6) startChase(sp, distanceTo(sp) > 10);
                else { act("leap_back", 14); startFlee(sp, 100); }
            }
        }
        return r;
    }

    @Override
    public void die(DamageSource src) {
        undisguise();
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
        if (isDisguised()) { super.playStepSound(pos, st); return; }       // a person's footsteps
        float v = state() == STALK || state() == CROUCH ? 0.25f : state() == CHASE ? 0.9f : 0.5f;
        if (giant()) {
            // a giant's tread: heavy, low, and heard a long way off
            playSound(ModSounds.get("step"), v * 2.2f, 0.55f + random.nextFloat() * 0.1f);
            return;
        }
        playSound(ModSounds.get("step"), v, 0.85f + random.nextFloat() * 0.2f);
    }

    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean isPushable() { return state() != CHASE; }
    @Override public int getMaxHeadYRot() { return 70; }

    /** spawned by the forest: it unfolds out of the snow */
    public void emerge() {
        state(EMERGE);
        playAction("emerge");
        level().playSound(null, getX(), getY() + 1, getZ(), ModSounds.get("crack"), SoundSource.HOSTILE, 1.2f, deep(0.8f));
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
