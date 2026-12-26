// What he puts down falls from his hand, bounces a little and comes to rest.
const FROM = .95, GRAVITY = 14, BOUNCE = .3, SWAY = .5;

// Height above the ground and what is left of the swing, `t` seconds after letting go.
export function fallAt(t) {
    let speed = 0, height = FROM, left = t;
    for (let hop = 0; hop < 4; hop++) {
        const lasts = (speed + Math.sqrt(speed * speed + 2 * GRAVITY * height)) / GRAVITY;
        if (left < lasts) return { height: height + speed * left - GRAVITY * left * left / 2, swing: SWAY * BOUNCE ** hop * (hop ? Math.sin(Math.PI * left / lasts) : 1 - left / lasts), done: false };
        left -= lasts;
        speed = (hop ? speed : Math.sqrt(2 * GRAVITY * FROM)) * BOUNCE;
        height = 0;
    }
    return { height: 0, swing: 0, done: true };
}

export function falls(clock = () => performance.now()) {
    const falling = new Map();
    return {
        drop(model) {
            falling.set(model, { from: clock(), y: model.position.y, z: model.rotation.z });
            this.step();
        },
        step() {
            for (const [model, { from, y, z }] of falling) {
                const { height, swing, done } = fallAt((clock() - from) / 1000);
                model.position.y = y + height;
                model.rotation.z = z + swing;
                if (done) falling.delete(model);
            }
        },
    };
}
