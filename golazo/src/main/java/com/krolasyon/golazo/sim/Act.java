package com.krolasyon.golazo.sim;

/** What a footballer's body can be doing besides running. ticks = how long, hit = the tick the ball is struck. */
public enum Act {
    NONE(0, 0), PASS(11, 3), LONG(16, 4), SHOT(18, 5), VOLLEY(16, 3), HEADER(16, 4), TRAP(8, 0),
    TACKLE(13, 3), SLIDE(28, 4), FALL(44, 0), THROW(18, 8), DIVE(34, 0), CATCH(12, 0),
    GK_THROW(18, 8), GK_KICK(20, 8), ROULETTE(16, 0), STEPOVER(14, 0),
    JOY_SLIDE(90, 0), JOY_PLANE(90, 0), JOY_FIST(90, 0), SAD(90, 0), APPEAL(34, 0);

    public final int ticks, hit;
    Act(int ticks, int hit) { this.ticks = ticks; this.hit = hit; }
    public static final Act[] ALL = values();
}
