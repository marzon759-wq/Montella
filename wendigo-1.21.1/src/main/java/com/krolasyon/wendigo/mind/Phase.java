package com.krolasyon.wendigo.mind;

/** The dread director's stations. The number is roughly how long each lasts at least, in ticks of its presence. */
public enum Phase {
   CALM(1200),
   SUSPICION(2000),
   WATCHED(3000),
   FOLLOWED(2600),
   MANIPULATION(3000),
   AMBUSH(2400),
   ATTACK(1800),
   SILENCE(4200);

   public final int stay;

   Phase(int stay) {
      this.stay = stay;
   }

   public Phase next() {
      return values()[Math.min(this.ordinal() + 1, SILENCE.ordinal())];
   }
}
