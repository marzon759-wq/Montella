package com.krolasyon.wendigo.mind;

import java.util.function.Consumer;
import java.util.function.Predicate;

/** A small behaviour tree. T is whoever acts. A node is made fresh for every plan, so it may keep its own state. */
public abstract class Tree<T> {
   public enum Status {
      RUN,
      DONE,
      FAIL
   }

   private boolean open;
   protected int age;

   protected void enter(T t) {
   }

   protected abstract Status run(T t);

   protected void leave(T t) {
   }

   public final Status tick(T t) {
      if (!this.open) {
         this.open = true;
         this.age = 0;
         this.enter(t);
      }

      Status s = this.run(t);
      this.age++;
      if (s != Status.RUN) {
         this.stop(t);
      }

      return s;
   }

   public final void stop(T t) {
      if (this.open) {
         this.open = false;
         this.leave(t);
      }
   }

   /** the innermost running step, for debugging and tests */
   public String where() {
      return this.getClass().getSimpleName();
   }

   @FunctionalInterface
   public interface Body<T> {
      Status run(T t, int age);
   }

   public static <T> Tree<T> step(String name, Body<T> body) {
      return new Tree<>() {
         @Override
         protected Status run(T t) {
            return body.run(t, this.age);
         }

         @Override
         public String where() {
            return name;
         }
      };
   }

   public static <T> Tree<T> once(Consumer<T> c) {
      return step("once", (t, a) -> {
         c.accept(t);
         return Status.DONE;
      });
   }

   /** all in order */
   @SafeVarargs
   public static <T> Tree<T> seq(Tree<T>... kids) {
      return new Tree<>() {
         private int i;

         @Override
         protected void enter(T t) {
            this.i = 0;
         }

         @Override
         protected Status run(T t) {
            while (this.i < kids.length) {
               Status s = kids[this.i].tick(t);
               if (s != Status.DONE) {
                  return s;
               }

               this.i++;
            }

            return Status.DONE;
         }

         @Override
         protected void leave(T t) {
            if (this.i < kids.length) {
               kids[this.i].stop(t);
            }
         }

         @Override
         public String where() {
            return this.i < kids.length ? kids[this.i].where() : "end";
         }
      };
   }

   /** the first that works */
   @SafeVarargs
   public static <T> Tree<T> any(Tree<T>... kids) {
      return new Tree<>() {
         private int i;

         @Override
         protected void enter(T t) {
            this.i = 0;
         }

         @Override
         protected Status run(T t) {
            while (this.i < kids.length) {
               Status s = kids[this.i].tick(t);
               if (s != Status.FAIL) {
                  return s;
               }

               this.i++;
            }

            return Status.FAIL;
         }

         @Override
         protected void leave(T t) {
            if (this.i < kids.length) {
               kids[this.i].stop(t);
            }
         }

         @Override
         public String where() {
            return this.i < kids.length ? kids[this.i].where() : "end";
         }
      };
   }

   /** runs only while the condition holds; otherwise the other branch takes over */
   public static <T> Tree<T> unless(Predicate<T> broken, Tree<T> main, Tree<T> then) {
      return new Tree<>() {
         private boolean fell;

         @Override
         protected void enter(T t) {
            this.fell = false;
         }

         @Override
         protected Status run(T t) {
            if (!this.fell && broken.test(t)) {
               this.fell = true;
               main.stop(t);
            }

            return this.fell ? then.tick(t) : main.tick(t);
         }

         @Override
         protected void leave(T t) {
            main.stop(t);
            then.stop(t);
         }

         @Override
         public String where() {
            return (this.fell ? then : main).where();
         }
      };
   }

   /** gives up after some time, as a success or as a failure */
   public static <T> Tree<T> within(int ticks, Status late, Tree<T> kid) {
      return new Tree<>() {
         @Override
         protected Status run(T t) {
            return this.age >= ticks ? late : kid.tick(t);
         }

         @Override
         protected void leave(T t) {
            kid.stop(t);
         }

         @Override
         public String where() {
            return kid.where();
         }
      };
   }
}
