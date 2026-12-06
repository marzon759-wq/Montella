import { Player, RawMessage } from "@minecraft/server";
import { ActionFormData } from "@minecraft/server-ui";
import { TIER_COLOR, tierOf } from "./outcomes";
import { getStats, seenCount } from "./stats";
import { safe, tr } from "./util";

const NL: RawMessage = { text: "\n" };
const lines = (...parts: RawMessage[]): RawMessage => ({ rawtext: parts.flatMap((p, i) => (i ? [NL, p] : [p])) });

/** the Dice Journal: what you have thrown, what you have found, and how to play */
export function openBook(p: Player) {
    const s = getStats(p);
    const body = lines(
        tr("zar.book.intro"), { text: "" },
        tr("zar.book.rolls", s.rolls),
        tr("zar.book.n20", s.n20),
        tr("zar.book.n1", s.n1),
        tr("zar.book.seen", seenCount(s)),
        ...(s.last ? [tr("zar.book.last", `${TIER_COLOR[tierOf(s.last)]}${s.last}`)] : []),
    );
    const form = new ActionFormData()
        .title(tr("zar.book.title"))
        .body(body)
        .button(tr("zar.book.btn.table"), "textures/items/zar_lanetli")
        .button(tr("zar.book.btn.dice"), "textures/items/zar_altin")
        .button(tr("zar.book.btn.how"), "textures/items/zar_defter");
    p.playSound("item.book.page_turn");
    form.show(p).then(r => {
        if (r.canceled) return;
        if (r.selection === 0) table(p);
        else if (r.selection === 1) dice(p);
        else if (r.selection === 2) how(p);
    }).catch(e => console.warn(`[zar] book: ${e}`));
}

function page(p: Player, body: RawMessage) {
    p.playSound("item.book.page_turn");
    new ActionFormData().title(tr("zar.book.title")).body(body).button(tr("zar.book.btn.back"))
        .show(p).then(r => {
            if (!r.canceled) safe("book back", () => openBook(p));
        }).catch(e => console.warn(`[zar] book page: ${e}`));
}

function table(p: Player) {
    const s = getStats(p);
    const rows: RawMessage[] = [];
    for (let n = 1; n <= 20; n++) {
        const col = TIER_COLOR[tierOf(n)];
        const num = { text: `${col}§l${n < 10 ? " " : ""}${n}§r  ` };
        if (s.seen & (1 << (n - 1))) {
            rows.push({ rawtext: [num, { text: col }, { translate: `zar.out.${n}.name` }, { text: "\n§7      " }, { translate: `zar.out.${n}.desc` }] });
        } else rows.push({ rawtext: [num, { translate: "zar.book.unknown" }] });
    }
    page(p, lines(tr("zar.book.seen", seenCount(s)), { text: "" }, ...rows));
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
