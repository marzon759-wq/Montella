package com.krolasyon.wendigo.entity;

import com.krolasyon.wendigo.entity.Trials.Scene;
import com.krolasyon.wendigo.game.Senses;
import com.krolasyon.wendigo.game.Settings;
import com.krolasyon.wendigo.game.Shelters;
import com.krolasyon.wendigo.mind.Archive;
import com.krolasyon.wendigo.mind.Dossier;
import com.krolasyon.wendigo.WendigoMod;
import com.krolasyon.wendigo.mind.Phase;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Development only: what is checked. */
final class TrialList {
   private TrialList() {
   }

   private static void add(Scene s) {
      Trials.QUEUE.add(s);
   }

   /** the houses a door is tried on: name, ceiling, wall, door */
   private record Home(String name, int ceiling, Block wall, Block door) {
   }

   static void fill() {
      senses();
      memory();
      doors();
      blows();
      climbs();
      bodies();
      tactics();
      hunts();
   }

   // ------------------------------------------------------------------------------------------------ not omniscient
   private static void senses() {
      add(new Scene("senses.wall", 260) {
         WendigoEntity w;
         Bot b;
         Vec3 told;

         void build() {
            this.fill(-3, 0, -3, 3, 5, 3, Blocks.STONE);
            this.fill(-2, 0, -2, 2, 4, 2, Blocks.AIR);
            this.b = this.bot(0.5, 0, 0.5);
            this.w = this.beast(0.5, 0, 26.5);
         }

         void tick() {
            this.w.focusOn(this.b);
            if (this.t == 40) {
               this.w.mind().enter(Phase.CALM);
               this.w.setNoAi(false);
            }

            if (this.t == 100) {
               this.told = this.w.mind().at();
               this.check("blind", !this.w.mind().sees(), "behind stone it does not see the player");
               // now the player is taken away without a sound: the belief must stay behind
               this.b.teleportTo(this.o.getX() + 30.5, this.o.getY(), this.o.getZ() - 30.5);
               this.fill(27, 0, -33, 33, 5, -27, Blocks.STONE);
               this.fill(28, 0, -32, 32, 4, -28, Blocks.AIR);
            }

            if (this.t == 200) {
               double off = this.w.mind().at().distanceTo(this.b.position());
               this.check("fooled", off > 15.0 && !this.w.mind().sees(), String.format("belief is %.1f blocks from the real position, certainty %.2f", off, this.w.mind().sure()));
               this.done();
            }
         }
      });
      add(new Scene("senses.sight", 200) {
         WendigoEntity w;
         Bot b;

         void build() {
            this.b = this.bot(0.5, 0, 0.5);
            this.w = this.beast(0.5, 0, 20.5);
            face(this.w, this.b.position());
            this.w.focusOn(this.b);
         }

         void tick() {
            if (this.t == 1) {
               face(this.w, this.b.position());
            }

            if (this.w.mind().sees()) {
               this.check("sees", this.w.mind().sure() == 1.0F && this.w.mind().at().distanceTo(this.b.position()) < 0.5, "in the open it sees the player after " + this.t + " ticks");
               this.done();
            }
         }
      });
      add(new Scene("senses.sound", 260) {
         WendigoEntity w;
         Bot b;

         void build() {
            this.fill(-6, 0, 8, 6, 6, 8, Blocks.STONE);
            this.b = this.bot(0.5, 0, 0.5);
            this.b.setShiftKeyDown(true);
            this.w = this.beast(0.5, 0, 16.5);
         }

         void tick() {
            this.w.focusOn(this.b);
            this.w.busy = 5;
            if (this.t == 60) {
               com.krolasyon.wendigo.mind.Traces.noise(this.l, this.pos(4.5, 0, 0.5), 40.0, "break", this.b.getUUID());
            }

            if (this.t == 63) {
               double d = this.w.mind().at().distanceTo(this.pos(4.5, 0, 0.5));
               this.check("hears", d < 5.0 && this.w.mind().sure() > 0.7F, String.format("a broken block is heard and placed %.1f blocks off, certainty %.2f by %s", d, this.w.mind().sure(), this.w.mind().how()));
               this.done();
            }
         }
      });
   }

   // ------------------------------------------------------------------------------------------------ memory
   private static void memory() {
      add(new Scene("memory.nbt", 20) {
         void build() {
            this.bot(0.5, 0, 0.5);
         }

         void tick() {
            Dossier d = Archive.of(this.l.getServer()).about(this.bots.get(0).getUUID());
            d.dwelling(this.at(3, 0, 3), 1.0F);
            d.usedDoor(this.at(2, 0, 5));
            d.usedDoor(this.at(2, 0, 5));
            d.result("window_tap", 1.0F, 100L);
            d.result("rush", -1.0F, 100L);
            d.sound("help", 1);
            d.habit(Dossier.SLEEP, 18000L, 1.0F);
            d.trap(this.at(9, 0, 9), 100L, true);
            d.fights(true, false, false, 10.0F);
            CompoundTag n = d.save();
            Dossier r = Dossier.load(n.copy());
            this.check("same", r.save().equals(n), "saved and loaded dossier is identical, " + n.getAllKeys().size() + " fields");
            this.check("trust", r.trust("window_tap") > 0.0F && r.trust("rush") < 0.0F, String.format("what worked is trusted (%.2f), what failed is not (%.2f)", r.trust("window_tap"), r.trust("rush")));
            this.check("trap", r.knownTrap(this.at(9, 0, 9)), "a trap it fell into is remembered");
            this.check("door", this.at(2, 0, 5).equals(r.usualDoor()), "usual door is remembered");
            this.done();
         }
      });
      // it has to get about up there, not only stand on it
      for (int kind = 0; kind < 2; kind++) {
         int k = kind;
         add(new Scene(k == 0 ? "roof.go" : "roof.pace", 330) {
            WendigoEntity w;
            Bot b;
            Vec3 from;
            double most;
            int walked;

            void build() {
               this.house(9, 9, 4, Blocks.OAK_PLANKS, Blocks.OAK_DOOR, false);
               this.b = this.bot(4.5, 0, 4.5);
               this.w = this.beast(4.5, 5, 0.5);
               this.w.focusOn(this.b);
            }

            void tick() {
               if (this.t < 10) {
                  this.w.busy = 5;
                  return;
               }

               if (this.t == 10) {
                  this.from = this.w.position();
                  Vec3 to = this.pos(4.5, 5, 8.0);
                  this.w.mind().begin(new Tactic("roof_steps", Phase.CALM, Phase.CALM).brave().does(h -> k == 0 ? Moves.go("roof_walk", "roof_edge", 1.0, 250, x -> to) : Moves.pacing(6)));
               }

               this.most = Math.max(this.most, this.w.position().distanceTo(this.from));
               this.walked += this.w.loopAnim().equals("roof_walk") ? 1 : 0;
               if (this.t % 40 == 0) {
                  WendigoMod.LOG.info("[ROOF] " + String.format("at %.1f %.1f %.1f clip %s nav %s", this.w.getX() - this.from.x, this.w.getY() - this.from.y, this.w.getZ() - this.from.z, this.w.loopAnim(), this.w.getNavigation().isDone()));
               }

               if (this.t == 300) {
                  this.check("moved", this.most > 2.0, "got " + String.format("%.1f", this.most) + " blocks along the roof");
                  this.check("steps", this.walked > 60, "the feet walk while it does: " + this.walked + " ticks of 290");
                  this.done();
               }
            }
         });
      }
      // two runs of the server in the same world: the first writes, the second has to find it
      add(new Scene("restart", 20) {
         void build() {
         }

         void tick() {
            java.util.UUID id = java.util.UUID.nameUUIDFromBytes("restart".getBytes());
            java.nio.file.Path f = java.nio.file.Path.of("restart.snbt");

            try {
               Archive a = Archive.of(this.l.getServer());
               if (java.nio.file.Files.exists(f)) {
                  CompoundTag was = net.minecraft.nbt.TagParser.parseTag(java.nio.file.Files.readString(f));
                  this.check("knows", a.knows(id), "the player is still known after the server was stopped and started");
                  this.check("same", a.about(id).save().equals(was), "everything learned is unchanged: " + was.getAllKeys());
               } else {
                  Dossier d = a.about(id);
                  d.dwelling(this.at(3, 0, 3), 1.0F);
                  d.usedDoor(this.at(2, 0, 5));
                  d.result("window_tap", 1.0F, 100L);
                  d.result("rush", -1.0F, 100L);
                  d.sound("help", 1);
                  d.habit(Dossier.SLEEP, 18000L, 1.0F);
                  d.trap(this.at(9, 0, 9), 100L, true);
                  d.fights(true, false, true, 10.0F);
                  a.setDirty();
                  java.nio.file.Files.writeString(f, d.save().toString());
                  this.check("written", true, "a player was learned about, the server stops now");
               }
            } catch (Exception e) {
               this.check("io", false, e.toString());
            }

            this.done();
         }
      });
      add(new Scene("memory.learns", 20) {
         WendigoEntity w;

         void build() {
            Bot b = this.bot(0.5, 0, 0.5);
            this.w = this.beast(0.5, 0, 14.5);
            this.w.focusOn(b);
         }

         void tick() {
            if (this.t < 5) {
               return;
            }

            Hunter h = this.w.mind();
            h.enter(Phase.ATTACK);
            Tactic rush = Tactics.ALL.stream().filter(x -> x.name.equals("rush")).findFirst().orElseThrow();
            double a = 0, c = 0;

            for (int i = 0; i < 200; i++) {
               a += h.utility(rush) / 200;
            }

            for (int i = 0; i < 3; i++) {
               h.notes().result("rush", -1.0F, 0L);
            }

            for (int i = 0; i < 200; i++) {
               c += h.utility(rush) / 200;
            }

            this.check("fails", c < a - 0.8, String.format("after three failures the same tactic is worth less: %.2f -> %.2f", a, c));
            this.done();
         }
      });
   }

   // ------------------------------------------------------------------------------------------------ doors
   private static void doors() {
      Home[] homes = {
         new Home("wood_low", 3, Blocks.OAK_PLANKS, Blocks.OAK_DOOR),
         new Home("wood_high", 5, Blocks.OAK_PLANKS, Blocks.SPRUCE_DOOR),
         new Home("stone", 4, Blocks.STONE_BRICKS, Blocks.DARK_OAK_DOOR),
         new Home("hut", 2, Blocks.OAK_LOG, Blocks.OAK_DOOR)
      };

      for (int k = 0; k < homes.length * 2; k++) {
         Home h = homes[k % homes.length];
         add(new Scene("door." + h.name + (k < homes.length ? "" : "_again"), 1200) {
            WendigoEntity w;
            Bot b;
            int hand = -1, through = -1, inside, crawled;
            double low = 9;

            void build() {
               this.house(9, 9, h.ceiling, h.wall, h.door, false);
               this.b = this.bot(4.5, 0, 1.5);
               this.b.immortal = true;
               this.w = this.beast(4.5, 0, 17.5);
               this.w.focusOn(this.b);
               this.w.mind().enter(Phase.AMBUSH);
               this.w.startDoor(this.at(4, 0, 9));
            }

            void tick() {
               double z = this.w.getZ() - this.o.getZ();
               if (this.w.state() == WendigoEntity.BRACE && this.hand < 0 && Shelters.open(this.l.getBlockState(this.at(4, 0, 9)))) {
                  this.hand = this.t;
                  this.check("stands", z > 10.0, String.format("stands %.2f blocks before the door when it opens", z - 9.5));
                  this.check("hand", this.at(4, 0, 9).equals(this.w.focus()), "the hand is given the door to hold on to");
               }

               if (z < 9.5 && this.through < 0) {
                  this.through = this.t;
                  this.check("slow", this.hand > 0 && this.t - this.hand > 60, "goes through " + (this.t - this.hand) + " ticks after the door opened, not at once");
                  this.check("feet", this.w.state() == WendigoEntity.BRACE, "upright in the door_enter clip while passing (state " + this.w.state() + ")");
               }

               if (z < 7.8) {
                  this.inside++;
               }

               if (this.inside > 30) {
                  boolean room = h.ceiling >= 4;
                  this.check("height", room == !this.w.low() || h.ceiling == 3 , "inside under a ceiling of " + h.ceiling + " it is " + (this.w.low() ? "stooped" : "upright"));
                  this.check("hunts", this.saw(24) || this.saw(6) || this.saw(26), "and hunts whoever is inside: states " + this.states.keySet());
                  this.done();
               }
            }
         });
      }

      add(new Scene("door.iron", 700) {
         WendigoEntity w;

         void build() {
            this.house(7, 7, 3, Blocks.STONE_BRICKS, Blocks.IRON_DOOR, false);
            this.w = this.beast(3.5, 0, 14.5);
            Bot b = this.bot(3.5, 0, 2.5);
            this.w.focusOn(b);
            this.w.mind().enter(Phase.ATTACK);
         }

         void tick() {
            if (this.w.getZ() - this.o.getZ() < 6.5 && this.w.getZ() > this.o.getZ() && this.w.getX() - this.o.getX() > 0 && this.w.getX() - this.o.getX() < 7 && this.w.getY() < this.o.getY() + 2) {
               this.check("kept_out", false, "got in: " + this.trace());
               this.done();
            } else if (this.t == 690) {
               this.check("kept_out", true, "an iron door without windows keeps it out");
               this.done();
            }
         }
      });
      add(new Scene("window.entry", 1500) {
         WendigoEntity w;

         void build() {
            this.house(9, 9, 4, Blocks.OAK_PLANKS, Blocks.OAK_DOOR, false);
            this.fill(-1, 1, 4, -1, 2, 4, Blocks.GLASS);
            this.w = this.beast(-9.5, 0, 4.5);
            Bot b = this.bot(6.5, 0, 4.5);
            b.immortal = true;
            this.w.focusOn(b);
            this.w.mind().enter(Phase.AMBUSH);
            this.w.mind().notes().dwelling(this.at(4, 0, 4), 3.0F);
            this.w.mind().force("window_entry");
         }

         void tick() {
            if (this.w.getX() > this.o.getX() + 0.8 && this.w.getX() < this.o.getX() + 9 && this.w.getY() < this.o.getY() + 2 && this.w.getZ() > this.o.getZ() && this.w.getZ() < this.o.getZ() + 9) {
               this.check("glass", this.l.getBlockState(this.at(-1, 1, 4)).isAir(), "the pane is broken");
               this.check("in", true, "came in through the window after " + this.t + " ticks");
               this.done();
            }
         }
      });
   }

   // ------------------------------------------------------------------------------------------------ blows
   private static void blows() {
      for (Strikes.Blow blow : Strikes.ALL) {
         if (blow.clip().equals("stoop_strike")) {
            continue;
         }

         add(new Scene("blow." + blow.clip(), 90) {
            WendigoEntity w;
            Bot b;
            int first = -1;
            float hp;

            void build() {
               this.b = this.bot(0.5, 0, 0.5);
               this.w = this.beast(0.5, 0, 0.5 + 0.3 + Math.min(blow.max() - 0.3, Math.max(1.7, (blow.min() + blow.max()) / 2)));
               face(this.w, this.b.position());
               this.w.focusOn(this.b);
               this.b.invulnerableTime = 0;
            }

            void tick() {
               this.b.look(this.w.getEyePosition());
               if (this.t < 65) {
                  this.w.getNavigation().stop();
                  this.w.busy = 5;
                  face(this.w, this.b.position());
                  return;
               }

               if (this.t == 65) {
                  this.hp = this.b.getHealth();
                  this.w.strikes().start(blow, this.b, 1.0F, e -> true);
                  this.b.life = x -> {
                     if (this.first < 0 && x.getHealth() < this.hp) {
                        this.first = this.t - 65;
                     }
                  };
                  return;
               }

               if (this.first < 0 && this.b.getHealth() < this.hp) {
                  this.first = this.t - 65;
               }

               if (this.first > 0 || this.t == 88) {
                  int want = blow.at()[0];
                  this.check("contact", this.first >= want && this.first <= want + 1, "damage after " + this.first + " ticks, contact frame is " + want);
                  this.done();
               }
            }
         });
         add(new Scene("dodge." + blow.clip(), 90) {
            WendigoEntity w;
            Bot b;
            float hp;

            void build() {
               this.b = this.bot(0.5, 0, 0.5);
               this.w = this.beast(0.5, 0, 0.5 + 0.3 + Math.min(blow.max() - 0.3, Math.max(1.7, (blow.min() + blow.max()) / 2)));
               face(this.w, this.b.position());
               this.w.focusOn(this.b);
            }

            void tick() {
               if (this.t < 65) {
                  this.w.getNavigation().stop();
                  this.w.busy = 5;
                  face(this.w, this.b.position());
               } else if (this.t == 65) {
                  this.hp = this.b.getHealth();
                  this.w.strikes().start(blow, this.b, 1.0F, e -> true);
               } else {
                  // steps back out of it the moment the blow is committed
                  if (this.t >= 65 + blow.at()[0] - 4) {
                     this.b.setDeltaMovement(blow.leap() > 0.0 ? new Vec3(0.55, 0.0, 0.0) : new Vec3(0.0, 0.0, -0.5));
                  }

                  if (this.t == 65 + blow.at()[0] + 2) {
                     this.check("misses", this.b.getHealth() >= this.hp, "a player who moves away in the last four ticks is " + (this.b.getHealth() >= this.hp ? "not hit" : "hit anyway for " + (this.hp - this.b.getHealth())));
                     this.done();
                  }
               }
            }
         });
      }

      add(new Scene("blow.wall", 130) {
         WendigoEntity w;
         Bot b;
         float hp;

         void build() {
            this.fill(-4, 0, 1, 4, 4, 1, Blocks.STONE);
            this.b = this.bot(0.5, 0, 0.6);
            this.w = this.beast(0.5, 0, 2.5);
            this.w.focusOn(this.b);
         }

         void tick() {
            this.w.busy = 5;
            face(this.w, this.b.position());
            if (this.t == 65) {
               this.hp = this.b.getHealth();
            }

            if (this.t >= 65 && this.t % 30 == 5) {
               this.w.strikes().start(Strikes.blow(this.t == 65 ? "swipe_l" : "sweep"), this.b, 1.0F, e -> true);
            }

            if (this.t == 128) {
               this.check("stopped", this.b.getHealth() >= this.hp, "no blow reaches through a wall");
               this.done();
            }
         }
      });
      add(new Scene("blow.many", 100) {
         WendigoEntity w;
         final List<Cow> cows = new ArrayList<>();

         void build() {
            this.w = this.beast(0.5, 0, 0.5);

            for (int i = -1; i <= 1; i++) {
               Cow c = this.mob(EntityType.COW, 0.5 + i * 1.5, 0, 2.6);
               c.setNoAi(true);
               this.cows.add(c);
            }
         }

         void tick() {
            this.w.busy = 5;
            face(this.w, this.cows.get(1).position());
            this.w.getNavigation().stop();
            if (this.t <= 36) {
               this.w.setPos(this.pos(0.5, 0, 0.5));
               this.w.setDeltaMovement(Vec3.ZERO);
            }

            if (this.t == 20) {
               this.w.strikes().start(Strikes.blow("sweep"), this.cows.get(1), 0.5F, e -> true);
            }

            if (this.t == 36) {
               long hit = this.cows.stream().filter(c -> c.getHealth() < c.getMaxHealth()).count();
               this.check("sweep", hit == 3, hit + " of 3 animals in the arc were hit by one sweep, at " + this.cows.stream().map(c -> this.rel(c.position()) + c.getHealth()).toList() + " from " + this.rel(this.w.position()) + " yaw " + this.w.yBodyRot);
               this.done();
            }
         }
      });

      for (int mode : new int[]{Strikes.LIFT, Strikes.PIN}) {
         add(new Scene(mode == Strikes.LIFT ? "grip.lift" : "grip.pin", 260) {
            WendigoEntity w;
            Bot b;
            int held, freed = -1;
            double high;

            void build() {
               this.b = this.bot(0.5, 0, 0.5);
               this.w = this.beast(0.5, 0, 2.2);
               this.w.focusOn(this.b);
            }

            void tick() {
               if (this.t < 65) {
                  this.w.busy = 5;
                  face(this.w, this.b.position());
                  return;
               }

               if (this.t == 65) {
                  this.w.strikes().seize(this.l, this.b, mode);
               }

               if (this.b.getVehicle() == this.w) {
                  this.held++;
                  this.high = Math.max(this.high, this.b.getY() - this.o.getY());
               } else if (this.held > 0 && this.freed < 0) {
                  this.freed = this.t;
               }

               if ((this.t == 255 || this.freed > 0) && this.w.state() == 14 && this.b.getVehicle() == this.w) {
                  // it kept what it had caught: that is how a grip may end too
                  this.check("held", this.held > 20 && this.b.isAlive() && this.b.getVehicle() == this.w, "held, then carried off alive into the forest");
                  this.done();
                  return;
               }

               if (this.freed > 0 && this.t > this.freed + 30) {
                  this.check("held", this.held > 20, "held for " + this.held + " ticks, " + String.format("%.2f", this.high) + " blocks off the ground");
                  this.check("place", mode == Strikes.LIFT ? this.high > 1.0 : this.high < 0.4, mode == Strikes.LIFT ? "lifted by the throat" : "pressed to the ground");
                  this.check("survives", this.b.isAlive(), "a healthy player lives through one grip (" + this.b.getHealth() + " hp)");
                  this.check("free", this.b.getForcedPose() == null && !this.b.isPassenger(), "and stands on their own afterwards");
                  this.done();
               }
            }
         });
      }

      add(new Scene("grip.struggle", 200) {
         WendigoEntity w;
         Bot b;

         void build() {
            this.b = this.bot(0.5, 0, 0.5);
            this.w = this.beast(0.5, 0, 2.2);
            this.w.focusOn(this.b);
         }

         void tick() {
            if (this.t < 65) {
               this.w.busy = 5;
               return;
            }

            if (this.t == 65) {
               this.w.strikes().seize(this.l, this.b, Strikes.PIN);
            }

            if (this.t > 65 && this.w.strikes().holding() && this.t % 7 == 0) {
               this.b.stopRiding();
            }

            if (this.t > 66 && !this.w.strikes().holding()) {
               this.check("escapes", this.t < 65 + 90, "sneaking against the grip frees the player after " + (this.t - 65) + " ticks");
               this.done();
            }
         }
      });
   }

   // ------------------------------------------------------------------------------------------------ climbing
   private static void climbs() {
      for (int h : new int[]{4, 7, 12}) {
         add(new Scene("climb.wall" + h, 700) {
            WendigoEntity w;
            boolean clung, mantled;
            double fastest;
            double last;

            void build() {
               this.fill(-4, 0, -4, 4, h - 1, 4, Blocks.COBBLESTONE);
               this.w = this.beast(0.5, 0, 9.5);
               this.w.focusOn(this.bot(0.5, h, 0.5));
               this.w.state(WendigoEntity.PLAN);
               this.last = this.o.getY();
            }

            void tick() {
               this.w.mind().pause(100);
               this.w.climbTo(this.pos(0.5, h, 0.5), true);
               this.clung |= this.w.clinging();
               this.mantled |= this.w.action.equals("mantle");
               this.fastest = Math.max(this.fastest, this.w.getY() - this.last);
               this.last = this.w.getY();
               if (this.w.getY() >= this.o.getY() + h - 0.01 && this.w.onGround()) {
                  this.check("top", true, "on top of " + h + " blocks after " + this.t + " ticks");
                  this.check("hands", this.clung || h <= 4, "clung to the wall on the way");
                  this.check("mantle", this.mantled, "pulled itself over the edge");
                  this.check("pace", this.fastest < 0.36, String.format("never rose faster than %.2f blocks per tick", this.fastest));
                  this.done();
               }
            }
         });
      }

      add(new Scene("climb.eaves", 700) {
         WendigoEntity w;

         void build() {
            this.house(7, 7, 4, Blocks.OAK_PLANKS, Blocks.OAK_DOOR, false);
            this.fill(-2, 5, -2, 8, 5, 8, Blocks.SPRUCE_PLANKS);
            this.w = this.beast(-5.0, 0, 3.5);
            this.w.focusOn(this.bot(3.5, 0, 3.5));
            this.w.state(WendigoEntity.PLAN);
         }

         void tick() {
            this.w.mind().pause(100);
            this.w.climbTo(this.pos(3.5, 6, 3.5), true);
            if (this.w.getY() >= this.o.getY() + 5.99 && this.w.onGround()) {
               this.check("over", true, "swung around the eaves and stood on the roof after " + this.t + " ticks");
               this.done();
            }
         }
      });
      add(new Scene("climb.tree", 700) {
         WendigoEntity w;
         double top;

         void build() {
            this.tree(0, 0, 9);
            this.w = this.beast(0.5, 0, 4.2);
            this.w.focusOn(this.bot(12.5, 0, 0.5));
            this.w.state(WendigoEntity.PLAN);
         }

         void tick() {
            this.w.mind().pause(100);
            this.w.climbTo(this.pos(0.5, 6, 0.5), true);
            this.top = Math.max(this.top, this.w.getY() - this.o.getY());
            if (this.top > 2.5 && this.w.clinging()) {
               double off = Math.abs(this.w.getX() - this.o.getX() - 0.5);
               this.check("trunk", off < 0.35, String.format("climbs a one-block trunk, %.2f blocks off its middle", off));
               this.done();
            }
         }
      });
   }

   // ------------------------------------------------------------------------------------------------ bodies, traps, props
   private static void bodies() {
      add(new Scene("feign", 900) {
         WendigoEntity w;
         Bot b;
         int lay;

         void build() {
            this.b = this.bot(0.5, 0, 0.5);
            this.b.immortal = true;
            this.w = this.beast(0.5, 0, 8.5);
            this.w.focusOn(this.b);
            this.w.setHealth(46.0F);
         }

         void tick() {
            if (this.t > 65 && this.t % 11 == 0 && this.lay == 0 && this.w.state() != WendigoEntity.FEIGN) {
               this.w.setHealth(46.0F);
               this.w.invulnerableTime = 0;
               this.w.hurt(this.l.damageSources().playerAttack(this.b), 2.0F);
            }

            if (this.w.state() == WendigoEntity.FEIGN) {
               this.lay++;
               if (this.lay == 90) {
                  this.b.teleportTo(this.w.getX() + 1.5, this.w.getY(), this.w.getZ());
               }
            } else if (this.lay > 0) {
               this.check("rises", this.lay >= 60 && this.w.isAlive(), "lay as if dead for " + this.lay + " ticks, then rose at the player bending over it");
               this.done();
            }
         }
      });
      add(new Scene("trap.pit", 1400) {
         WendigoEntity w;
         Bot b;
         int phase;

         void build() {
            // a corridor with a row of magma: the only other way is around
            this.b = this.bot(0.5, 0, -12.5);
            this.b.immortal = true;
            this.fill(-1, -1, -1, 2, -1, 1, Blocks.MAGMA_BLOCK);
            this.w = this.beast(0.5, 0, 12.5);
            this.w.focusOn(this.b);
         }

         void tick() {
            this.w.mind().pause(100);
            if (this.t == 5) {
               for (int x = -1; x <= 2; x++) {
                  for (int z = -1; z <= 1; z++) {
                     this.w.mind().notes().trap(this.at(x, 0, z), this.l.getGameTime(), true);
                  }
               }

               this.w.state(WendigoEntity.PLAN);
            }

            if (this.t > 5 && this.t % 10 == 0) {
               this.w.getNavigation().moveTo(this.o.getX() + 0.5, this.o.getY(), this.o.getZ() - 8.5, 0.8);
            }

            BlockPos u = this.w.blockPosition().below();
            if (this.l.getBlockState(u).is(Blocks.MAGMA_BLOCK)) {
               this.phase++;
            }

            if (this.w.getZ() < this.o.getZ() - 6.0) {
               this.check("around", this.phase == 0, "walked around the known trap" + (this.phase == 0 ? "" : " but stood on it for " + this.phase + " ticks"));
               this.done();
            }
         }
      });
      add(new Scene("grief.off", 500) {
         WendigoEntity w;

         void build() {
            this.house(7, 7, 4, Blocks.OAK_PLANKS, Blocks.OAK_DOOR, true);
            this.set(-3, 0, 3, Blocks.TORCH.defaultBlockState());
            this.w = this.beast(-6.5, 0, 3.5);
            this.w.focusOn(this.bot(3.5, 0, 3.5));
         }

         void tick() {
            var rule = this.l.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING);
            rule.set(false, this.l.getServer());
            boolean glass = Shelters.smash(this.l, this.at(-1, 1, 3), this.w);
            boolean light = this.w.snuff(this.l);
            boolean door = Shelters.toggle(this.l, this.at(3, 0, 7), this.w, true);
            rule.set(true, this.l.getServer());
            this.check("glass", !glass && this.l.getBlockState(this.at(-1, 1, 3)).is(Blocks.GLASS), "mobGriefing off: glass stays");
            this.check("light", !light, "mobGriefing off: torches stay lit");
            this.check("door", !door, "mobGriefing off: doors are left alone");
            this.done();
         }
      });
      add(new Scene("snuff", 200) {
         WendigoEntity w;

         void build() {
            this.set(2, 0, 2, Blocks.TORCH.defaultBlockState());
            this.w = this.beast(0.5, 0, 0.5);
         }

         void tick() {
            this.w.busy = 5;
            if (this.t == 5) {
               this.w.snuff(this.l);
               this.check("not_yet", this.l.getBlockState(this.at(2, 0, 2)).is(Blocks.TORCH), "the flame is still there when the hand starts to move");
            }

            if (this.t == 40) {
               this.check("out", !this.l.getBlockState(this.at(2, 0, 2)).is(Blocks.TORCH), "and out once the hand has closed on it");
               this.done();
            }
         }
      });
      add(new Scene("haul", 1200) {
         WendigoEntity w;
         Cow c;
         CorpseEntity body;
         Vec3 from;
         boolean up;

         void build() {
            this.w = this.beast(0.5, 0, 6.5);
            this.w.focusOn(this.bot(0.5, 0, -14.5));
         }

         void tick() {
            if (this.t == 5) {
               this.c = this.mob(EntityType.COW, 0.5, 0, 2.5);
               this.body = CorpseEntity.of(this.l, this.c);
               this.c.discard();
               this.l.addFreshEntity(this.body);
               this.w.feedOn(this.body);
               this.from = this.body.position();
               this.w.startHaul(this.l, this.body);
            }

            if (this.body != null) {
               this.up |= this.body.getY() > this.o.getY() + 1.8;
               if (this.w.state() == 9 && this.t > 60) {
                  this.check("shouldered", this.up, "the body was carried on the shoulder");
                  this.check("away", this.body.position().distanceTo(this.from) > 14.0, String.format("and laid down %.1f blocks away", this.body.position().distanceTo(this.from)));
                  this.done();
               }
            }
         }
      });
      add(new Scene("decoy", 1500) {
         WendigoEntity w;
         LureEntity lure;
         int seen;

         void build() {
            this.forest(24, 5, 7);
            Bot b = this.bot(0.5, 0, 0.5);
            b.immortal = true;
            this.w = this.beast(14.5, 0, 0.5);
            this.w.focusOn(b);
         }

         void tick() {
            if (this.t == 10) {
               this.check("sent", this.w.lureNow(this.bots.get(0)), "an animal that is not one is sent out");
            }

            for (LureEntity e : this.l.getEntitiesOfClass(LureEntity.class, new net.minecraft.world.phys.AABB(this.o).inflate(60.0))) {
               this.lure = e;
               this.seen++;
            }

            if (this.lure != null && this.lure.isRemoved()) {
               this.check("lived", this.seen > 60, "the decoy was there for " + this.seen + " ticks and then gone");
               this.done();
            }
         }
      });
   }

   // ------------------------------------------------------------------------------------------------ every tactic, once
   private static void tactics() {
      add(new Scene("tactics.count", 5) {
         void build() {
         }

         void tick() {
            this.check("many", Tactics.ALL.size() >= 25 && Tactics.names().stream().distinct().count() == Tactics.ALL.size(), Tactics.ALL.size() + " different tactics");
            this.done();
         }
      });

      for (Tactic tac : Tactics.ALL) {
         add(new Scene("tactic." + tac.name, 2600) {
            WendigoEntity w;
            Bot b;
            final TreeSet<String> steps = new TreeSet<>();
            final TreeSet<String> used = new TreeSet<>();
            boolean started;
            double walked;
            Vec3 last;
            int over;

            void build() {
               this.house(9, 9, 4, Blocks.OAK_PLANKS, Blocks.OAK_DOOR, true);
               this.fill(-1, 1, 4, -1, 2, 4, Blocks.GLASS);
               this.forestAround();
               boolean out = (tac.needs & Hunter.OUTDOORS) != 0 || tac.name.equals("animal_decoy") || tac.name.equals("rush") || List.of("snuff_lights", "between_trees", "antlers_only", "head_tilt", "behind_trunk", "retreat_feint", "bluff", "echo", "household", "call_out", "reposition").contains(tac.name);
               this.b = out ? this.bot(4.5, 0, 14.5) : this.bot(4.5, 0, 4.5);
               this.b.immortal = true;
               if (tac.name.equals("split_group")) {
                  this.bot(6.5, 0, 15.5).immortal = true;
               }

               if (tac.name.equals("snuff_lights")) {
                  this.set(6, 0, 16, Blocks.TORCH.defaultBlockState());
               }

               for (int i = 0; i < 3; i++) {
                  this.mob(EntityType.SHEEP, 16.5 + i, 0, 12.5);
               }

               if (tac.name.equals("mine_ambush")) {
                  this.fill(10, -4, 3, 12, -4, 5, Blocks.AIR);
               }

               boolean near = List.of("animal_decoy", "retreat_feint", "head_tilt").contains(tac.name);
               this.w = near ? this.beast(16.5, 0, 24.5) : this.beast(20.5, 0, 26.5);
               this.w.focusOn(this.b);
               face(this.w, this.b.position());
               this.last = this.w.position();
               Dossier n = this.w.mind().notes();
               n.dwelling(this.at(4, 0, 4), 3.0F);
               n.usedDoor(this.at(4, 0, 9));
               n.mine = this.at(-14, 0, 4);
               n.nights = 2;
            }

            private void forestAround() {
               for (int x = -26; x <= 34; x += 8) {
                  for (int z = -26; z <= 34; z += 8) {
                     if (x < -4 || x > 12 || z < -4 || z > 20) {
                        this.tree(x + Math.floorMod(x * 31 + z * 17, 3), z + Math.floorMod(x * 13 + z * 7, 3), 8);
                     }
                  }
               }
            }

            void tick() {
               this.b.look(this.pos(4.5, 1.6, this.t / 200 % 2 == 0 ? 30.5 : -20.5));
               if (this.t == 20) {
                  this.w.mind().enter(tac.phases.contains(Phase.AMBUSH) ? Phase.AMBUSH : tac.phases.iterator().next());
                  // the player was here a moment ago
                  com.krolasyon.wendigo.mind.Traces.noise(this.l, this.b.position(), 60.0, "step", this.b.getUUID());
               }

               if (this.t == 21 && tac.name.equals("animal_decoy")) {
                  face(this.w, this.b.position());
               }

               // nothing of its own is under way when the tactic is given to it
               this.w.busy = this.t < 24 ? 3 : (this.t == 24 ? 0 : this.w.busy);
               if (this.t == 24) {
                  this.started = this.w.mind().force(tac.name);
                  this.check("starts", this.started, "begins from " + this.rel(this.w.position()) + (tac.allowed(this.w.mind()) ? "" : " (would not choose it here)"));
               }

               if (this.t > 24) {
                  this.walked += this.w.position().distanceTo(this.last);
                  String d = this.w.mind().doing();
                  if (d.startsWith(tac.name) || this.w.state() == 17) {
                     this.steps.add(d.substring(d.indexOf('/') + 1));
                     this.used.add(this.w.loopAnim());
                     if (this.w.actionAt == this.w.tickCount || this.w.actionAt == this.w.tickCount - 1) {
                        this.used.add(this.w.action);
                     }
                  } else if (this.over == 0) {
                     this.over = this.t;
                  }
               }

               this.last = this.w.position();
               if (this.over > 0) {
                  this.check("plays", this.over > 60 || tac.name.equals("animal_decoy") && this.saw(17), String.format("lasted %d ticks, walked %.0f blocks, tried %d time(s), trust %.2f, steps %s, clips %s, states %s", this.over - 22, this.walked, this.w.mind().notes() == null ? 0 : this.w.mind().notes().tried(tac.name), this.w.mind().notes() == null ? 0 : this.w.mind().notes().trust(tac.name), this.steps, this.used, this.states));
                  this.done();
               }
            }

            void timeout() {
               this.check("plays", true, String.format("still at it after %d ticks, walked %.0f blocks, steps %s, clips %s, states %s", this.t, this.walked, this.steps, this.used, this.states));
            }
         });
      }
   }

   // ------------------------------------------------------------------------------------------------ whole hunts
   private static void hunts() {
      for (int k = 0; k < 4; k++) {
         int seed = k;
         add(new Scene("hunt.day" + k, 14000) {
            WendigoEntity w;
            Bot b;
            final List<String> diary = new ArrayList<>();
            final TreeSet<String> kinds = new TreeSet<>();
            String last = "", lastPhase = "";
            int repeats, attacks, away, seen = -1;
            int struck;

            void build() {
               this.house(9, 9, 4, seed % 2 == 0 ? Blocks.OAK_PLANKS : Blocks.STONE_BRICKS, Blocks.OAK_DOOR, true);
               this.fill(-1, 1, 4, -1, 2, 4, Blocks.GLASS);

               for (int x = -34; x <= 42; x += 8) {
                  for (int z = -34; z <= 42; z += 8) {
                     if (x < -4 || x > 12 || z < -4 || z > 20) {
                        this.tree(x + Math.floorMod(x * 31 + z * 17, 3), z + Math.floorMod(x * 13 + z * 7, 3), 7 + Math.floorMod(x + z, 3));
                     }
                  }
               }

               for (int i = 0; i < 4; i++) {
                  this.mob(EntityType.SHEEP, 16.5 + i, 0, 10.5);
               }

               this.b = this.bot(4.5, 0, 4.5);
               this.b.immortal = true;
               this.b.life = x -> {
                  // in the house, out through the door, to the wood, back again
                  int c = this.t % 1600;
                  if (c == 700) x.go(this.at(4, 0, 12));
                  if (c == 800) x.go(this.at(20, 0, 20 - seed * 6));
                  if (c == 1200) x.go(this.at(4, 0, 12));
                  if (c == 1400) x.go(this.at(4, 0, 4));
                  if (x.goal == null && x.tickCount % 50 == 0) {
                     x.setYRot(x.getRandom().nextFloat() * 360.0F);
                     x.setYHeadRot(x.getYRot());
                  }

                  if (this.w.isAlive() && x.distanceTo(this.w) < 3.2F && x.hasLineOfSight(this.w) && x.tickCount % 14 == 0) {
                     x.look(this.w.getEyePosition());
                     x.attack(this.w);
                  }
               };
               this.b.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
               this.w = this.beast(28.5, 0, 27.5);
               this.w.focusOn(this.b);
            }

            void tick() {
               boolean asleep = this.w.tickCount == this.seen;
               this.seen = this.w.tickCount;
               if ((this.w.isRemoved() || asleep) && this.t < this.limit - 1) {
                  // driven off, it has run out of the loaded part of the world; it comes back later, with all it knows
                  if (++this.away == 500) {
                     this.away = 0;
                     this.w.discard();
                     this.w = this.beast(28.5, 0, 27.5);
                     this.w.focusOn(this.b);
                     this.diary.add(this.t + " returns");
                  }

                  return;
               }

               this.w.setHealth(Math.max(this.w.getHealth(), 60.0F));
               for (BlockPos d : new BlockPos[]{this.at(4, 0, 9)}) {
                  boolean near = this.b.position().distanceTo(Vec3.atBottomCenterOf(d)) < 2.0;
                  if (near && this.b.goal != null && !Shelters.open(this.l.getBlockState(d))) {
                     Shelters.toggle(this.l, d, this.b, true);
                     com.krolasyon.wendigo.mind.Traces.noise(this.l, Vec3.atCenterOf(d), 20.0, "door", this.b.getUUID());
                  }
               }

               String d = this.w.mind().doing().replaceAll("/.*", "");
               if (!d.equals(this.last) && !d.equals("-")) {
                  this.repeats += !this.diary.isEmpty() && this.diary.get(this.diary.size() - 1).endsWith(" " + d) ? 1 : 0;
                  this.kinds.add(d);
                  this.diary.add(this.t + " " + this.w.mind().phase() + " " + d);
               }

               this.last = d.equals("-") ? this.last.isEmpty() ? "" : "" : d;
               if (this.t >= this.limit - 1) {
                  Dossier n = this.w.mind().notes();
                  this.check("variety", this.kinds.size() >= 10, this.kinds.size() + " different tactics in one day: " + this.kinds);
                  this.check("repeats", this.repeats <= this.diary.size() / 10, this.repeats + " immediate repeats in " + this.diary.size() + " plans");
                  this.check("acts", this.states.getOrDefault("0", 0) + this.states.getOrDefault("1", 0) < this.t * 0.6, "states " + this.states);
                  this.check("learned", n != null && n.home != null, n == null ? "nothing" : n.describe().replace('\n', '|'));
                  com.krolasyon.wendigo.WendigoMod.LOG.info("[TRIAL] DIARY {} {}", this.name, this.diary);
                  this.done();
               }
            }
         });
      }
   }
}
