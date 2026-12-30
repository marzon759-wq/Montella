package com.krolasyon.wendigo.entity;

final class CorpseRules {
   static final int FRESH = 12000;
   static final int REMAINS = 6000;
   static final long UNKNOWN = Long.MIN_VALUE;

   private CorpseRules() {
   }

   static int advance(int previousAge, long last, long now) {
      int limit = 18000;
      int base = Math.max(0, Math.min(previousAge, limit));
      return last >= 0L && now > last ? Math.min(limit, base + (int)Math.min((long)limit, now - last)) : base;
   }

   static int meat(int age, float eaten, boolean small) {
      if (age < 12000 && eaten >= 0.0F && eaten < 0.85F) {
         return !small && age < 6000 && eaten < 0.3F ? 2 : 1;
      } else {
         return 0;
      }
   }

   static int boneBudget(boolean done, boolean hasBudget, int saved, boolean eligible) {
      return !eligible ? 0 : (hasBudget ? Math.max(0, Math.min(saved, 3)) : (done ? 0 : 1));
   }
}
