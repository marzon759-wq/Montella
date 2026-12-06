import { Player, RawMessage } from "@minecraft/server";
import { ActionFormData } from "@minecraft/server-ui";
import { byTier, OUTCOMES, Tier, TIER_COLOR, TIERS, tierOf } from "./outcomes";
import { getStats, Stats } from "./stats";
import { safe, tr } from "./util";

const NL: RawMessage = { text: "\n" };
const lines = (...parts: RawMessage[]): RawMessage => ({ rawtext: parts.flatMap((p, i) => (i ? [NL, p] : [p])) });
const found = (s: Stats, list = OUTCOMES) => list.filter(o => s.seen.includes(o.id)).length;
const ICON: Record<Tier, string> = {
    fail: "textures/items/zar_kara", bad: "textures/items/zar_lanetli", odd: "textures/items/zar_defter",
    good: "textures/items/zar_tilsim", great: "textures/items/zar_altin", crit: "textures/items/zar_altin",
};

/** the Dice Journal: what you have thrown, what you have found, and how to play */
export function openBook(p: Player) {
    const s = getStats(p);
    const body = lines(
        tr("zar.book.intro"), { text: "" },
        tr("zar.book.rolls", s.rolls),
        tr("zar.book.n20", s.n20),
        tr("zar.book.n1", s.n1),
        tr("zar.book.seen", found(s), OUTCOMES.length),
        ...(s.last && s.lastId ? [{ rawtext: [tr("zar.book.last", `${TIER_COLOR[tierOf(s.last)]}${s.last}`), { text: "§7 - " }, { translate: `zar.o.${s.lastId}.name` }] }] : []),
    );
    const form = new ActionFormData().title(tr("zar.book.title")).body(body);
    for (const t of TIERS) {
        const list = byTier(t);
        form.button({ rawtext: [{ text: TIER_COLOR[t] }, { translate: `zar.tier.${t}` }, { text: `\n§8${found(s, list)}/${list.length}` }] }, ICON[t]);
    }
    form.button(tr("zar.book.btn.dice"), "textures/items/zar_altin").button(tr("zar.book.btn.how"), "textures/items/zar_defter");
    p.playSound("item.book.page_turn");
    form.show(p).then(r => {
        if (r.canceled || r.selection === undefined) return;
        if (r.selection < TIERS.length) tierPage(p, TIERS[r.selection]);
        else if (r.selection === TIERS.length) dice(p);
        else how(p);
    }).catch(e => console.warn(`[zar] book: ${e}`));
}

function page(p: Player, body: RawMessage) {
    p.playSound("item.book.page_turn");
    new ActionFormData().title(tr("zar.book.title")).body(body).button(tr("zar.book.btn.back"))
        .show(p).then(r => {
            if (!r.canceled) safe("book back", () => openBook(p));
        }).catch(e => console.warn(`[zar] book page: ${e}`));
}

function tierPage(p: Player, t: Tier) {
    const s = getStats(p);
    const list = byTier(t);
    const col = TIER_COLOR[t];
    const rows: RawMessage[] = list.map(o => s.seen.includes(o.id)
        ? { rawtext: [{ text: `${col}§l✦ §r${col}` }, { translate: `zar.o.${o.id}.name` }, { text: "\n§7   " }, { translate: `zar.o.${o.id}.desc` }] }
        : { rawtext: [{ text: "§8✦ " }, { translate: "zar.book.unknown" }] });
    page(p, lines({ rawtext: [{ text: `${col}§l` }, { translate: `zar.tier.${t}` }, { text: `§r§8  ${found(s, list)}/${list.length}` }] }, { text: "" }, ...rows));
}

function dice(p: Player) {
    page(p, lines(
        tr("zar.book.d.cursed"), tr("zar.book.d.golden"), tr("zar.book.d.black"), tr("zar.book.d.charm"), { text: "" },
        tr("zar.book.r.title"), tr("zar.book.r.cursed"), tr("zar.book.r.golden"), tr("zar.book.r.black"),
        tr("zar.book.r.charm"), tr("zar.book.r.book"), { text: "" }, tr("zar.book.r.witch"),
    ));
}

function how(p: Player) {
    page(p, lines(tr("zar.book.how.1"), tr("zar.book.how.2"), tr("zar.book.how.3"), tr("zar.book.how.4"), tr("zar.book.how.5")));
}
