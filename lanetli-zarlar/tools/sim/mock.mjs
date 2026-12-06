// A small stand-in for @minecraft/server: enough of the game for the dice script to run in node. Flat ground at
// y = 0 (solid below, air above), simple physics for entities, a player with a 36-slot inventory. Calls on removed
// entities throw, as in the game. Everything that happens is logged so the tests can check it.
export const LOG = [];
const log = (...a) => LOG.push(a.join(" "));

let tickNo = 0;
let timers = [];
let nextId = 1;
export const KNOWN_ITEMS = new Set();

export class ItemStack {
    constructor(typeId, amount = 1) {
        if (!typeId.includes(":")) throw new Error("bad item id " + typeId);
        if (amount < 1 || amount > 64 || !Number.isInteger(amount)) throw new Error(`bad amount ${amount} for ${typeId}`);
        this.typeId = typeId;
        this._amount = amount;
        this.ench = [];
        KNOWN_ITEMS.add(typeId);
    }
    get amount() { return this._amount; }
    set amount(v) { if (v < 1 || v > 64) throw new Error("bad amount " + v); this._amount = v; }
    getComponent(id) {
        if (id === "minecraft:enchantable") return { addEnchantment: e => { if (!e.type?.id) throw new Error("bad ench"); this.ench.push([e.type.id, e.level]); } };
        return undefined;
    }
}
export class EnchantmentType { constructor(id) { this.id = id; } }
export class MolangVariableMap { constructor() { this.v = {}; } setFloat(k, n) { if (!k.startsWith("variable.")) throw new Error("molang var " + k); this.v[k] = n; } setColorRGB() { } }
export const EquipmentSlot = { Offhand: "Offhand", Mainhand: "Mainhand" };
export const GameMode = { creative: "creative", survival: "survival" };

class Container {
    constructor(size) { this.size = size; this.items = new Array(size).fill(undefined); }
    getItem(i) { return this.items[i]; }
    setItem(i, s) { this.items[i] = s; }
    addItem(s) {
        for (let i = 0; i < this.size; i++) {
            const it = this.items[i];
            if (it && it.typeId === s.typeId && it.amount + s.amount <= 64) { it.amount += s.amount; return undefined; }
        }
        const i = this.items.findIndex(x => !x);
        if (i < 0) return s;
        this.items[i] = s;
        return undefined;
    }
    count(id) { return this.items.filter(x => x && x.typeId === id).reduce((a, b) => a + b.amount, 0); }
}

class Signal {
    constructor() { this.fns = []; }
    subscribe(fn, opts) { this.fns.push([fn, opts]); return fn; }
    fire(ev) {
        for (const [fn, opts] of this.fns) {
            if (opts?.entityTypes && !opts.entityTypes.includes(ev.deadEntity?.typeId)) continue;
            fn(ev);
        }
    }
}

export class Entity {
    constructor(dim, typeId, loc) {
        this.dimension = dim; this.typeId = typeId; this.id = String(nextId++);
        this.location = { ...loc }; this.vel = { x: 0, y: 0, z: 0 };
        this.props = {}; this.dprops = {}; this._valid = true; this._name = "";
        this.physics = !["minecraft:lightning_bolt"].includes(typeId);
    }
    _chk() { if (!this._valid) throw new Error(`entity ${this.typeId} is not valid`); }
    isValid() { return this._valid; }
    get nameTag() { this._chk(); return this._name; }
    set nameTag(v) { this._chk(); this._name = v; }
    get isOnGround() { this._chk(); return this.location.y <= 0.0001 && this.vel.y <= 0; }
    getVelocity() { this._chk(); return { ...this.vel }; }
    applyImpulse(v) { this._chk(); if (this.typeId === "minecraft:player") throw new Error("applyImpulse on a player"); this.vel.x += v.x; this.vel.y += v.y; this.vel.z += v.z; }
    clearVelocity() { this._chk(); this.vel = { x: 0, y: 0, z: 0 }; }
    setProperty(k, v) {
        this._chk();
        const R = { "zar:face": [0, 20], "zar:kind": [0, 2], "zar:state": [0, 2] }[k];
        if (!R) throw new Error("unknown property " + k);
        if (!Number.isInteger(v) || v < R[0] || v > R[1]) throw new Error(`property ${k} out of range: ${v}`);
        this.props[k] = v;
    }
    getProperty(k) { this._chk(); return this.props[k]; }
    setDynamicProperty(k, v) { this._chk(); this.dprops[k] = v; }
    getDynamicProperty(k) { this._chk(); return this.dprops[k]; }
    remove() { this._chk(); this._valid = false; this.dimension.ents = this.dimension.ents.filter(e => e !== this); }
    getComponent(id) {
        this._chk();
        if (id === "minecraft:tamemount" && this.typeId === "minecraft:horse") return { tame: () => { this.tamed = true; log("tamed", this.typeId); } };
        return undefined;
    }
    _step() {
        if (!this.physics || this.typeId === "minecraft:player") return;
        this.vel.y -= 0.04;
        this.location.x += this.vel.x; this.location.y += this.vel.y; this.location.z += this.vel.z;
        if (this.location.y <= 1e-4) {
            this.location.y = 0; if (this.vel.y < 0) this.vel.y = 0;
            this.vel.x *= 0.6; this.vel.z *= 0.6;
        } else { this.vel.x *= 0.98; this.vel.z *= 0.98; }
        this.vel.y *= 0.98;
    }
}

class Block {
    constructor(dim, l) { this.dim = dim; this.l = l; }
    get type() { return this.dim.blocks.get(key(this.l)) ?? (this.l.y < 0 ? "minecraft:grass_block" : "minecraft:air"); }
    get isAir() { return this.type === "minecraft:air"; }
    get isLiquid() { return false; }
    setType(t) { this.dim.blocks.set(key(this.l), t); log("block", t); }
}
const key = l => `${Math.floor(l.x)},${Math.floor(l.y)},${Math.floor(l.z)}`;

class Dimension {
    constructor(id) { this.id = id; this.ents = []; this.blocks = new Map(); this.heightRange = { min: -64, max: 320 }; }
    spawnEntity(id, loc) {
        if (!id.includes(":")) throw new Error("bad entity id " + id);
        for (const v of Object.values(loc)) if (!Number.isFinite(v)) throw new Error("bad location");
        const e = new Entity(this, id, loc); this.ents.push(e); log("spawn", id); return e;
    }
    spawnItem(s, loc) {
        if (!(s instanceof ItemStack)) throw new Error("spawnItem needs an ItemStack");
        const e = new Entity(this, "minecraft:item", loc); e.item = s; this.ents.push(e); log("item", s.typeId, s.amount); return e;
    }
    spawnParticle(id, loc, vars) { if (!id.includes(":")) throw new Error("particle " + id); log("particle", id); }
    playSound(id, loc, o) { log("sound", id); }
    getBlock(l) { return new Block(this, l); }
    getEntities(q) { return this.ents.filter(e => !q?.type || e.typeId === q.type); }
    createExplosion(l, r, o) { if (o?.breaksBlocks !== false) throw new Error("explosion would break blocks"); log("explosion", r); return true; }
}

export class Player extends Entity {
    constructor(dim, name) {
        super(dim, "minecraft:player", { x: 0.5, y: 0, z: 0.5 });
        this.name = name; this.inv = new Container(36); this.offhand = undefined; this.effects = {};
        this.selectedSlotIndex = 0; this.gm = "survival"; this.levels = 0; this.health = 8; this.titles = []; this.bars = []; this.msgs = [];
        this.onScreenDisplay = {
            setTitle: (t, o) => { this.titles.push([t, o]); log("title", JSON.stringify(t)); },
            setActionBar: t => { this.bars.push(t); },
        };
    }
    getComponent(id) {
        this._chk();
        if (id === "minecraft:inventory") return { container: this.inv };
        if (id === "minecraft:equippable") return { getEquipment: s => (s === "Offhand" ? this.offhand : this.inv.getItem(this.selectedSlotIndex)) };
        if (id === "minecraft:health") return { effectiveMax: 20, setCurrentValue: v => { this.health = v; } };
        return undefined;
    }
    getViewDirection() { return { x: 0, y: -0.2, z: 0.98 }; }
    getHeadLocation() { return { x: this.location.x, y: this.location.y + 1.62, z: this.location.z }; }
    getGameMode() { return this.gm; }
    addEffect(id, ticks, o) {
        const ok = ["darkness", "weakness", "slowness", "mining_fatigue", "hunger", "nausea", "slow_falling", "blindness", "speed",
            "jump_boost", "strength", "resistance", "regeneration", "absorption", "luck"];
        if (!ok.includes(id)) throw new Error("unknown effect " + id);
        if (o.amplifier < 0 || o.amplifier > 255) throw new Error("bad amplifier");
        this.effects[id] = [ticks, o.amplifier];
    }
    setOnFire(s) { this.fire = s; return true; }
    applyKnockback(x, z, h, v) { this.launched = v; }
    runCommand(c) { log("cmd", c); return { successCount: 1 }; }
    addLevels(n) { this.levels += n; return this.levels; }
    playSound(id) { log("psound", id); }
    sendMessage(m) { this.msgs.push(m); }
}

export const overworld = new Dimension("minecraft:overworld");
const dims = { overworld, nether: new Dimension("minecraft:nether"), the_end: new Dimension("minecraft:the_end") };
const players = [];
export const chat = [];

export const world = {
    afterEvents: { itemUse: new Signal(), playerSpawn: new Signal(), entityDie: new Signal() },
    getPlayers: () => players.filter(p => p._valid),
    getDimension: id => { const d = dims[id.replace("minecraft:", "")]; if (!d) throw new Error("dim " + id); return d; },
    sendMessage: m => chat.push(m),
};
export const system = {
    get currentTick() { return tickNo; },
    runInterval(fn, n = 1) { timers.push({ fn, at: tickNo + n, every: n }); },
    runTimeout(fn, n = 1) { timers.push({ fn, at: tickNo + n }); },
    run(fn) { timers.push({ fn, at: tickNo + 1 }); },
    afterEvents: { scriptEventReceive: new Signal() },
};

export function addPlayer(name = "Steve") {
    const p = new Player(overworld, name);
    overworld.ents.push(p);
    players.push(p);
    return p;
}

export function tick(n = 1) {
    for (let k = 0; k < n; k++) {
        tickNo++;
        for (const d of Object.values(dims)) for (const e of [...d.ents]) e._step();
        const due = timers.filter(t => t.at <= tickNo);
        timers = timers.filter(t => t.at > tickNo || t.every);
        for (const t of due) {
            t.fn();
            if (t.every) t.at = tickNo + t.every;
        }
    }
}
