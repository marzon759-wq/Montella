// @minecraft/server-ui stand-in: every form records what it showed and answers with the next queued choice
export const SHOWN = [];
export const ANSWERS = [];
export class ActionFormData {
    constructor() { this.f = { buttons: [] }; }
    title(t) { this.f.title = t; return this; }
    body(b) { this.f.body = b; return this; }
    button(t, icon) { this.f.buttons.push([t, icon]); return this; }
    show(p) {
        SHOWN.push(this.f);
        const a = ANSWERS.length ? ANSWERS.shift() : undefined;
        return Promise.resolve(a === undefined ? { canceled: true } : { canceled: false, selection: a });
    }
}
