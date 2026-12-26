import { DynamicDrawUsage } from 'three';

// The graphics chip is one or two pictures behind. A buffer it still reads cannot simply be
// written over: the driver waits for the chip, or copies all of it first, and the ground alone
// had seven megabytes. So every new list goes into the next of three buffers, each only as
// large as the lists really are.
const SPARES = 3;

// `make(length)` gives an empty attribute for that many entries.
export function refills(make) {
    const spares = [];
    let turn = 0;
    // The attribute to write `count` entries into. Its old content is of no use any more.
    return count => {
        turn = (turn + 1) % SPARES;
        if (!spares[turn] || spares[turn].count < count) spares[turn] = make(Math.max(16, Math.ceil(count * 1.4))).setUsage(DynamicDrawUsage);
        return spares[turn];
    };
}

// Sends the first `length` numbers of the attribute, not its spare room.
export function send(attribute, length) {
    attribute.clearUpdateRanges();
    attribute.addUpdateRange(0, length);
    attribute.needsUpdate = true;
}
