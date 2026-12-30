package com.krolasyon.wendigo.entity;

import com.krolasyon.wendigo.mind.Phase;
import com.krolasyon.wendigo.mind.Tree;
import java.util.EnumSet;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/** One way to hunt: when it fits, what it needs, what it brings about, what it is worth, and how it is done. */
final class Tactic {
   final String name;
   final EnumSet<Phase> phases;
   int needs;
   int gives;
   int clears;
   /** goes on even with a torch or a stare in its face */
   boolean brave;
   ToDoubleFunction<Hunter> worth = h -> 0.0;
   Predicate<Hunter> only = h -> true;
   Function<Hunter, Tree<Hunter>> make;

   Tactic(String name, Phase from, Phase to) {
      this.name = name;
      this.phases = EnumSet.range(from, to);
   }

   Tactic also(Phase p) {
      this.phases.add(p);
      return this;
   }

   Tactic needs(int f) {
      this.needs = f;
      return this;
   }

   Tactic gives(int f) {
      this.gives = f;
      return this;
   }

   Tactic clears(int f) {
      this.clears = f;
      return this;
   }

   Tactic brave() {
      this.brave = true;
      return this;
   }

   Tactic worth(ToDoubleFunction<Hunter> w) {
      this.worth = w;
      return this;
   }

   Tactic only(Predicate<Hunter> p) {
      this.only = p;
      return this;
   }

   Tactic does(Function<Hunter, Tree<Hunter>> m) {
      this.make = m;
      return this;
   }

   boolean allowed(Hunter h) {
      return this.only.test(h);
   }
}
