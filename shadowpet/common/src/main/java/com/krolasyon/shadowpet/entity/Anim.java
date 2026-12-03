package com.krolasyon.shadowpet.entity;

/** Everything the shadow's body can do. A duration of 0 means "held until something else is chosen". */
public enum Anim {
    NONE(0), SIT(0), CROUCH(0), STRETCH(50), LOOK_AROUND(60), WAVE(40), POINT(0), SCARED(40), HIDE(0),
    SINK(20), RISE(20), SUNK(0), HEAD_TURN(70), STORM(60), FLINCH(14), BOW(40), SALUTE(36), HOP(30), TILT(40),
    EVOLVE(100), LEVITATE(120), SPLIT(60), SCAN(40), STARE(0), SHIVER(30), DODGE(14), GRIP(20), GUARD(40), FLAT(0), MOURN(0);

    public final int duration;

    Anim(int duration) { this.duration = duration; }

    private static final Anim[] ALL = values();

    public static Anim byId(int id) { return id >= 0 && id < ALL.length ? ALL[id] : NONE; }

    /** poses that keep the shadow close to the ground: it should not be walking while in them */
    public boolean grounded() { return this == SIT || this == FLAT || this == SUNK || this == MOURN; }
}
