package dev.rev.denji;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.*; import java.lang.reflect.*; import java.nio.file.*; import java.util.*; import java.util.concurrent.*;
import net.minecraft.client.*; import net.minecraft.client.gui.screens.TitleScreen; import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos; import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.*; import net.minecraft.world.*; import net.minecraft.world.entity.*; import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand; import net.minecraft.world.level.*; import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.*; import net.minecraft.world.level.levelgen.presets.*; import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist; import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent; import net.minecraftforge.eventbus.api.*; import net.minecraftforge.fml.common.Mod;
import net.minecraft.world.item.ItemStack;

/** test driver only; never part of the delivered jar. */
@Mod.EventBusSubscriber(modid="denji", value=Dist.CLIENT)
public final class Probe {
  record Case(int form,String kind,String cam,double fps,String clip,int len){}
  static final List<Case> CASES=new ArrayList<>(); static int at=-1, clock=-40; static int slow=1; static File dir; static PrintWriter log;
  static LivingEntity prey; static double lane=0; static volatile int shotId=-1; static volatile double sceneT=-1; static double lastShot=-1; static Vec3 center=Vec3.ZERO; static Vec3 spot=Vec3.ZERO;
  static ArmorStand cam; static ExecutorService io=Executors.newFixedThreadPool(2); static int shots; static boolean made; static int startAge; static long t0=System.nanoTime();
  static Object timer; static Field ms; static int done=-1; static float maxHp; static int frames; static long worst,lastFrame; static double sum;
  static { try { dir=new File(System.getProperty("probe.out","probe_out")); dir.mkdirs(); slow=Integer.getInteger("probe.slow",1); log=new PrintWriter(new FileWriter(new File(dir,"log.txt")),true);
      for(String l:Files.readAllLines(Path.of(System.getProperty("probe.cases")))){ l=l.trim(); if(l.isEmpty()||l.startsWith("#"))continue; String[] a=l.split("\\s+"); String c=a.length>4?a[4]:"execution"; CASES.add(new Case(Integer.parseInt(a[0]),a[1],a[2],Double.parseDouble(a[3]),c,a.length>5?Integer.parseInt(a[5]):0)); }
    } catch(Exception e){ e.printStackTrace(); } }
  static void say(String s){ log.println(s); }

  @SubscribeEvent public static void screen(net.minecraftforge.client.event.ScreenEvent.Init.Post e){
    if(!made && e.getScreen() instanceof TitleScreen){ made=true; Minecraft mc=Minecraft.getInstance(); say("title "+(System.nanoTime()-t0)/1000000);
      mc.tell(()->{ GameRules g=new GameRules(); 
        mc.createWorldOpenFlows().createFreshLevel("probe"+System.currentTimeMillis(), new LevelSettings("probe",GameType.SURVIVAL,false,Difficulty.NORMAL,true,g,WorldDataConfiguration.DEFAULT), new WorldOptions(7L,false,false),
          r->r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions()); }); } }

  static void pace(){ try{ if(timer==null){ Minecraft mc=Minecraft.getInstance(); for(Field f:Minecraft.class.getDeclaredFields()) if(f.getType()==net.minecraft.client.Timer.class){ f.setAccessible(true); timer=f.get(mc);} for(Field f:net.minecraft.client.Timer.class.getDeclaredFields()) if(f.getType()==float.class&&Modifier.isFinal(f.getModifiers())){ f.setAccessible(true); ms=f; } } ms.setFloat(timer,50f*slow);}catch(Exception x){ say("pace "+x);} }

  @SubscribeEvent public static void server(TickEvent.ServerTickEvent e){
    if(e.phase!=TickEvent.Phase.END) return;
    if(e.getServer().getPlayerList().getPlayers().isEmpty()) return; ServerPlayer p=e.getServer().getPlayerList().getPlayers().get(0); ServerLevel l=p.serverLevel();
    try{ if(slow>1&&made) Thread.sleep(50L*slow-45); step(p,l);}catch(Throwable x){ StringWriter w=new StringWriter(); x.printStackTrace(new PrintWriter(w)); say("ERR "+w); clock=9999; } }

  static void step(ServerPlayer p,ServerLevel l) throws Exception{
    clock++;
    if(at<0){ if(clock==-39){ Trials.grant(p,true); GameRules g=l.getGameRules(); g.getRule(GameRules.RULE_DOMOBSPAWNING).set(false,l.getServer()); g.getRule(GameRules.RULE_DAYLIGHT).set(false,l.getServer()); g.getRule(GameRules.RULE_MOBGRIEFING).set(!Boolean.getBoolean("probe.noterrain"),l.getServer()); l.setDayTime(4000); } if(clock<0) return; at=0; clock=0; }
    if(at>=CASES.size()){ if(clock==40){ say("DONE frames="+frames); log.flush(); Minecraft.getInstance().tell(()->{ io.shutdown(); try{io.awaitTermination(60,TimeUnit.SECONDS);}catch(Exception x){} Minecraft.getInstance().stop(); }); } return; }
    Case c=CASES.get(at); boolean mori=c.form>=98; int len=c.len>0?c.len:Kata.length(c.form); Combat k=Combat.players.computeIfAbsent(p,x->new Combat());
    if(clock==0){ lane+=48; Vec3 s=new Vec3(lane+.5,-60,.5); spot=s; if(prey!=null) prey.discard(); for(Entity o:l.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(90),q->!(q instanceof net.minecraft.world.entity.player.Player))) o.discard();
      if(p.isDeadOrDying()) say("PLAYER DEAD"); p.setHealth(20); p.getFoodData().setFoodLevel(20); Ichigo.progress(p).putInt("CrossedBladesLinks",2046); k.drive=100; k.clearAction(); k.move=Denji.Move.IDLE; k.bound=mori?10:5; k.form=c.form; k.energy=100; k.finisherReady=0; k.lockId=-1; p.removeAllEffects();
      p.getInventory().clearContent(); if(mori) p.getInventory().setItem(0,new ItemStack(Mori.goggles.get()));
      for(int z=-6;z<14;z++) for(int x=-6;x<7;x++) for(int y=0;y<7;y++) l.setBlock(BlockPos.containing(s.add(x,y,z)),Blocks.AIR.defaultBlockState(),2);
      p.teleportTo(l,s.x,s.y,s.z,0,0); p.setDeltaMovement(Vec3.ZERO); k.sync(p); }
    if(clock==4){ double d=c.kind.equals("miss")?4.5:(c.kind.equals("far")?5.5:2.8);
      if(c.kind.equals("wall")) for(int x=-5;x<6;x++) for(int y=0;y<6;y++) for(int z=0;z<2;z++) l.setBlock(BlockPos.containing(spot.add(x,y,5+z)),Blocks.STONE_BRICKS.defaultBlockState(),2);
      if(c.kind.equals("guard")||c.kind.equals("rival")){ Rival r=(Rival)((EntityType<?>)Rival.BLADE.get()).create(l); prey=r; }
      else if(c.kind.equals("attacked")){ Rival r=(Rival)((EntityType<?>)Rival.BLADE.get()).create(l); prey=r; }
      else prey=(LivingEntity)(c.kind.equals("golem")?EntityType.IRON_GOLEM:EntityType.HUSK).create(l);
      if(prey instanceof Rival){ Field sf=Rival.class.getDeclaredField("summoner"); sf.setAccessible(true); sf.set(prey,p.getUUID()); }
      prey.getAttribute(Attributes.MAX_HEALTH).setBaseValue(c.kind.equals("kill")?20:400); prey.setHealth(400); maxHp=prey.getHealth();
      prey.moveTo(spot.x,spot.y+(c.kind.equals("air")?1.8:0),spot.z+d,180,0); prey.setYHeadRot(180); if(!c.kind.equals("moving")&&!c.kind.equals("rival")) { if(prey instanceof Mob m){ m.goalSelector.removeAllGoals(g->true); m.targetSelector.removeAllGoals(g->true);} }
      l.addFreshEntity(prey); }
    if(clock>4&&clock<14&&c.kind.equals("air")){ prey.teleportTo(spot.x,spot.y+2.2,spot.z+2.8); prey.setDeltaMovement(0,.25,0); }
    if(clock>=10&&c.kind.equals("moving")&&prey.isAlive()&&k.age<Finale.beats(c.form)[0]) prey.setDeltaMovement(.17,prey.getDeltaMovement().y,.04);
    if(c.kind.equals("guard")&&clock>8&&prey instanceof Rival r){ Method m=Rival.class.getDeclaredMethod("begin",String.class,int.class,int.class); m.setAccessible(true); if(!r.move().equals("guard")&&clock<20) m.invoke(r,"guard",400,1); }
    if(clock==14){ k.drive=100; k.energy=100; k.finisherReady=0; k.form=c.form; k.move=Denji.Move.IDLE; double before=prey.getHealth(); maxHp=(float)before;
      if(c.clip.equals("roam")); else if(c.clip.equals("execution")) Combat.input(p,Denji.Key.EXECUTION); else if(c.clip.equals("shift")) Luffy.is(c.form); else Combat.input(p,Denji.Key.valueOf(c.clip.toUpperCase()));
      say("CASE "+at+" form="+c.form+" "+c.kind+" clip="+c.clip+" move="+k.move+" target="+k.target); if(k.move==Denji.Move.IDLE&&c.clip.equals("execution")) say("  NOT STARTED energy="+k.energy+" form="+k.form+" bound="+k.bound);
    }
    if(clock==17&&c.kind.equals("miss")) prey.teleportTo(spot.x+14,spot.y,spot.z+3);
    int t=clock-14;
    if(c.clip.equals("roam")){ if(t==1) prey.teleportTo(spot.x+6,spot.y,spot.z+5); if(t==46){ p.setInvulnerable(false); p.invulnerableTime=0; Vec3 q=p.position(); prey.teleportTo(q.x+1.2,q.y,q.z+.6); say("hurt "+p.hurt(l.damageSources().mobAttack(prey),3f)); } }
    if(t>=0&&t<=len+30){ Vec3 a=p.position().subtract(spot), v=prey.position().subtract(spot); say(String.format(Locale.ROOT,"  t=%d %s/%d a=(%.2f %.2f %.2f) v=(%.2f %.2f %.2f) hp=%.1f d=%.2f vg=%b ag=%b yaw=%.0f in=%b",t,k.move,k.age,a.x,a.y,a.z,v.x,v.y,v.z,prey.getHealth(),p.position().subtract(prey.position()).horizontalDistance(),prey.onGround(),p.onGround(),p.getYRot(),prey.isInWall())); 
      if(t==0){ sceneT=0; shotId=at; lastShot=-1; } }
    if(t>len+30){ say(String.format(Locale.ROOT,"END %d form=%d %s dealt=%.1f of whole=%.1f alive=%b move=%s inwall=%b playerhp=%.1f",at,c.form,c.kind,maxHp-prey.getHealth(),Finale.get(c.form).damage(),prey.isAlive(),k.move,prey.isInWall(),p.getHealth())); at++; clock=-1; shotId=-1; }
  }

  static int base=-1; static int baseId=-2;
  @SubscribeEvent public static void client(TickEvent.ClientTickEvent e){ if(e.phase==TickEvent.Phase.START){ pace(); Minecraft mc=Minecraft.getInstance(); if(mc.screen!=null&&mc.level!=null&&mc.player!=null) mc.setScreen(null); mc.options.hideGui=true; Case rc=shotId>=0&&shotId<CASES.size()?CASES.get(shotId):null; if(rc!=null&&rc.clip.equals("roam")){ int q=sceneTick-roam; mc.options.keyUp.setDown(q>2&&q<34); mc.options.keySprint.setDown(q>2&&q<34); mc.options.keyJump.setDown(q>16&&q<20); } } else if(slow>=1&&Minecraft.getInstance().level!=null) sceneTick++; }
  static int sceneTick; static int roam;
  @SubscribeEvent public static void sound(PlaySoundEvent e){ if(shotId>=0&&base>=0) say("   snd "+(sceneTick-base)+" "+e.getName()); }
  @SubscribeEvent public static void frame(TickEvent.RenderTickEvent e){ try { frame0(e); } finally { Minecraft q=Minecraft.getInstance(); if(e.phase==TickEvent.Phase.END&&q.player!=null&&q.getCameraEntity()!=q.player) q.setCameraEntity(q.player); } }
  static void frame0(TickEvent.RenderTickEvent e){ Minecraft mc=Minecraft.getInstance(); if(mc.level==null||mc.player==null) return;
    if(e.phase==TickEvent.Phase.START){ long n=System.nanoTime(); if(shotId>=0&&lastFrame!=0){ frames++; } lastFrame=n; camera(mc,e.renderTickTime); return; }
    if(shotId<0||shotId>=CASES.size()) { baseId=-2; return; }
    Client.View v=Client.VIEWS.get(mc.player.getId());
    if(baseId!=shotId){ boolean ro=CASES.get(shotId).clip.equals("roam"); if(!ro&&(v==null||v.packet().move()==Denji.Move.IDLE)){ return; } baseId=shotId; base=sceneTick-(ro?0:v.packet().age()); roam=sceneTick; lastShot=-1; }
    Case c=CASES.get(shotId); if(c.fps<=0) return; double now=sceneTick-base+e.renderTickTime; double stepT=20.0/c.fps; int idx=(int)Math.floor(now/stepT); int max=(int)((c.len>0?c.len:Kata.length(c.form)+22)/stepT);
    if(idx>lastShot&&idx<=max){ lastShot=idx; NativeImage im=Screenshot.takeScreenshot(mc.getMainRenderTarget()); File f=new File(dir,String.format("%03d_%d_%s_%s",shotId,c.form,c.kind,c.cam)); f.mkdirs(); shots++; String nm=String.format("%04d.png",idx); io.submit(()->{ try{ im.writeToFile(new File(f,nm)); }catch(Exception x){ x.printStackTrace(); } finally{ im.close(); } }); } }

  static void camera(Minecraft mc,float part){ if(at<0||at>=CASES.size()) return; Case c=CASES.get(at);
    if(c.cam.equals("first")){ mc.options.setCameraType(CameraType.FIRST_PERSON); mc.setCameraEntity(mc.player); mc.options.hideGui=false; return; }
    if(c.cam.equals("third")){ mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); mc.setCameraEntity(mc.player); return; }
    if(cam==null||cam.level()!=mc.level) cam=new ArmorStand(mc.level,0,0,0); Vec3 a=mc.player.getPosition(part); if(c.clip.equals("roam")){ Vec3 q=a.add(4.2,.2,.8); cam.setPos(q); cam.xo=cam.xOld=q.x; cam.yo=cam.yOld=q.y; cam.zo=cam.zOld=q.z; float w=100; cam.setYRot(w); cam.yRotO=w; cam.setXRot(8); cam.xRotO=8; cam.yHeadRot=cam.yHeadRotO=w; mc.options.setCameraType(CameraType.FIRST_PERSON); mc.setCameraEntity(cam); return; } Vec3 m=spot.add(0,0,1.5).lerp(new Vec3(a.x,spot.y+(a.y-spot.y)*.5,a.z),.35);
    double r=c.form==59?13:(c.form>=50&&c.form<60?6.6:4.9), an=c.cam.equals("side")?Math.PI*.03:(c.cam.equals("back")?Math.PI*1.25:Math.PI*.22); Vec3 q=new Vec3(m.x+Math.cos(an)*r,m.y+(c.form==59?3.4:1.5),m.z+Math.sin(an)*r*(c.cam.equals("back")?1:-1)); 
    Vec3 look=m.add(0,c.form==59?3.6:1.25,0).subtract(q.add(0,cam.getEyeHeight(),0)); float yaw=(float)Math.toDegrees(Math.atan2(-look.x,look.z)), pitch=(float)-Math.toDegrees(Math.atan2(look.y,look.horizontalDistance()));
    cam.setPos(q); cam.xo=cam.xOld=q.x; cam.yo=cam.yOld=q.y; cam.zo=cam.zOld=q.z; cam.setYRot(yaw); cam.yRotO=yaw; cam.setXRot(pitch); cam.xRotO=pitch; cam.yHeadRot=cam.yHeadRotO=yaw; cam.yBodyRot=cam.yBodyRotO=yaw;
    mc.options.setCameraType(CameraType.FIRST_PERSON); mc.setCameraEntity(cam); }
}
