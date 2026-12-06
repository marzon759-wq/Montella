import { ItemStack, Player, system, world } from "@minecraft/server";
import { openBook } from "./book";
import { DICE, startDice, throwDie } from "./dice";
import { shadowHurt } from "./outcomes";
import { giveOrDrop, later, safe, tr } from "./util";

const BOOK = "zar:zar_defteri";

world.afterEvents.itemUse.subscribe(ev => {
    const p = ev.source;
    if (!(p instanceof Player)) return;
    const id = ev.itemStack.typeId;
    const kind = DICE.indexOf(id);
    if (kind >= 0) safe("throw", () => throwDie(p, kind));
    else if (id === BOOK) system.run(() => safe("book", () => openBook(p)));
});

// the first time a player joins a world with the add-on: the journal and one Cursed Die
world.afterEvents.playerSpawn.subscribe(ev => {
    const p = ev.player;
    if (!ev.initialSpawn || p.getDynamicProperty("zar:gift")) return;
    later(60, () => {
        if (!p.isValid()) return;
        p.setDynamicProperty("zar:gift", true);
        giveOrDrop(p, new ItemStack(BOOK, 1));
        giveOrDrop(p, new ItemStack(DICE[0], 1));
        p.sendMessage(tr("zar.msg.welcome"));
        p.playSound("zar.reveal");
    }, "gift");
});

// witches sometimes carry a die
world.afterEvents.entityDie.subscribe(ev => {
    safe("witch", () => {
        if (ev.damageSource.damagingEntity?.typeId !== "minecraft:player" || Math.random() > 0.25) return;
        const e = ev.deadEntity;
        e.dimension.spawnItem(new ItemStack(DICE[0], 1), e.location);
    });
}, { entityTypes: ["minecraft:witch"] });

// a shadow twin melts away before it can die (and drop the gear it copied)
world.afterEvents.entityHurt.subscribe(ev => {
    if (ev.hurtEntity.hasTag("zar_shadow")) safe("shadow", () => shadowHurt(ev.hurtEntity));
}, { entityTypes: ["minecraft:zombie"] });

startDice();

// /scriptevent zar:selftest in the console: proves the script is running
system.afterEvents.scriptEventReceive.subscribe(ev => {
    if (ev.id === "zar:selftest") console.warn("[zar] script ok");
});
