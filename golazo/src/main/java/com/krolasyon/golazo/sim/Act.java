package com.krolasyon.golazo.sim;

/** What a footballer's body can be doing besides running. ticks = how long, hit = the tick the ball is struck. */
public enum Act {
    NONE(0, 0), PASS(11, 3), LONG(16, 4), SHOT(18, 5), VOLLEY(16, 3), FINESSE(17, 5), KNUCKLE(16, 5), TRIVELA(17, 5), CHIP(14, 4), RABONA(18, 6), BACKHEEL(11, 4),
    BICYCLE(38, 5), DIVING(40, 4), HEADER(16, 4), TRAP(8, 0),
    TACKLE(13, 3), SLIDE(28, 4), FALL(44, 0), STUMBLE(15, 0), THROW(18, 8), DIVE(34, 0), CATCH(12, 0), GK_THROW(18, 8), GK_KICK(20, 8),
    STEPOVER(14, 0), ELASTICO(12, 0), DRAGBACK(14, 0), RAINBOW(18, 0), BALLROLL(12, 0), ROULETTE(16, 0), HEEL(12, 0), FAKE(13, 0),
    JOY_SLIDE(90, 0), JOY_PLANE(90, 0), JOY_FIST(90, 0), JOY_FLIP(90, 0), JOY_SKY(90, 0), SAD(90, 0), APPEAL(34, 0);

    public final int ticks, hit;
    Act(int ticks, int hit) { this.ticks = ticks; this.hit = hit; }
    public static final Act[] ALL = values();

    /** struck with a foot that is on or near the grass */
    public boolean kick() { return ordinal() >= PASS.ordinal() && ordinal() <= BACKHEEL.ordinal(); }
    public boolean skill() { return ordinal() >= STEPOVER.ordinal() && ordinal() <= FAKE.ordinal(); }
    /** met in the air with the head or over the head */
    public boolean air() { return this == HEADER || this == BICYCLE || this == DIVING; }
    /** ends on the grass, so nothing else can be done meanwhile */
    public boolean down() { return this == FALL || this == SLIDE || this == DIVE || this == STUMBLE || this == BICYCLE || this == DIVING; }
}
