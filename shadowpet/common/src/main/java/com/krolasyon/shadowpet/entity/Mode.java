package com.krolasyon.shadowpet.entity;

/** What its owner told it to do. */
public enum Mode {
    FOLLOW, STAY, PROTECT;

    private static final Mode[] ALL = values();

    public static Mode byId(int id) { return id >= 0 && id < ALL.length ? ALL[id] : FOLLOW; }

    public String key() { return "shadowpet.mode." + name().toLowerCase(java.util.Locale.ROOT); }
}
