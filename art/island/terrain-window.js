import { BufferAttribute } from 'three';
import { refills, send } from './refill.js';

// Keep the original diagonal, winding and row order for rendering and ray hits.
export function gridRow(indices, cursor, stride, first, end) {
    for (let k=first; k<end; k++) {
        indices[cursor++] = k;
        indices[cursor++] = k+stride;
        indices[cursor++] = k+1;
        indices[cursor++] = k+stride;
        indices[cursor++] = k+stride+1;
        indices[cursor++] = k+1;
    }
    return cursor;
}

// center() may reuse a view after small camera movements. Bound the displacement
// of any grid point under that translation and rotation with the grid sphere.
export const cameraTravel = 1, cameraTurn = .024;

export function terrainWindow(grid, stride) {
    // The whole grid's index is only the sheet the visible part is written on.
    const sheet = grid.index.array, next = refills(length => new BufferAttribute(new sheet.constructor(length), 1));
    const side = stride-1;
    const pos = grid.attributes.position;
    const origin = pos.getX(0), step = pos.getX(1)-origin;
    if (!grid.boundingBox) grid.computeBoundingBox();
    if (!grid.boundingSphere) grid.computeBoundingSphere();
    const sphere = grid.boundingSphere;
    const lower = new Int32Array(side), upper = new Int32Array(side);
    let previousStart, previousEnd;
    // Two rows and two columns make one coarse square; `from` to `to` of each
    // pair of rows is drawn finely, the rest with a quarter of the triangles.
    const pairs = Math.ceil(side/2), from = new Int32Array(pairs+2), to = new Int32Array(pairs+2);
    const at = (row, column) => Math.min(row,side)*stride + Math.min(column,side);
    const corners = [[0,0],[1,0],[2,0],[2,1],[2,2],[1,2],[0,2],[0,1]];
    function coarse(cursor, pair, first, end) {
        const array = sheet, row = 2*pair;
        const fine = (p, c) => c >= from[p+1] && c < to[p+1];
        for (let c=first; c<end; c+=2) {
            // An edge shared with the fine grid keeps its middle point, so no gap opens.
            const west = fine(pair,c-2), south = fine(pair+1,c), east = fine(pair,c+2), north = fine(pair-1,c);
            if (row+2 <= side && c+2 <= side && !west && !south && !east && !north) {
                const a = row*stride+c, b = a+2*stride;
                array[cursor++] = a; array[cursor++] = b; array[cursor++] = a+2;
                array[cursor++] = b; array[cursor++] = b+2; array[cursor++] = a+2;
                continue;
            }
            const split = [west, south, east, north];
            const ring = corners.filter((_, i) => i%2 === 0 || split[i>>1]).map(([a,b]) => at(row+a,c+b));
            if (ring.length === 4) {
                array[cursor++] = ring[0]; array[cursor++] = ring[1]; array[cursor++] = ring[3];
                array[cursor++] = ring[1]; array[cursor++] = ring[2]; array[cursor++] = ring[3];
            } else for (let i=0; i<ring.length; i++) {
                array[cursor++] = at(row+1,c+1); array[cursor++] = ring[i]; array[cursor++] = ring[(i+1)%ring.length];
            }
        }
        return cursor;
    }

    // `clear` is the distance from the camera beyond which the haze hides the
    // difference. Without it every row keeps the full grid.
    return (start, end, camera, frustum, clear = Infinity) => {
        const margin = camera ? cameraTravel + cameraTurn *
            (sphere.center.distanceTo(camera.position) + sphere.radius) : 0;
        let changed = start !== previousStart || end !== previousEnd;
        for (let row=start; row<end; row++) {
            let lo = 0, hi = side;
            // Each plane clips an interval of columns. Take the most favourable
            // height and row edge so sloped triangles crossing a plane survive.
            if (camera) for (const plane of frustum.planes) {
                const {x,y,z} = plane.normal;
                const edge = origin + (z > 0 ? row+1 : row)*step;
                const height = y > 0 ? grid.boundingBox.max.y : grid.boundingBox.min.y;
                const d = plane.constant + y*height + z*edge + margin;
                if (x > 0) lo = Math.max(lo, Math.floor((-d/x-origin)/step));
                else if (x < 0) hi = Math.min(hi, Math.ceil((-d/x-origin)/step));
                else if (d < 0) hi = 0;
                if (lo >= hi) break;
            }
            if (lo >= hi) lo = hi = 0;
            if (lower[row] !== lo || upper[row] !== hi) changed = true;
            lower[row] = lo;
            upper[row] = hi;
        }
        const thin = camera && clear < Infinity;
        if (thin) {
            // Move the border in steps, or every small move would rebuild the index.
            const x = Math.round(camera.position.x/4)*4, z = Math.round(camera.position.z/4)*4;
            for (let p=0; p<pairs; p++) {
                const a = origin + 2*p*step - z, b = a + 2*step, dz = a > 0 ? a : b < 0 ? -b : 0;
                const half = clear > dz ? Math.sqrt(clear*clear - dz*dz) : -1;
                const lo = half < 0 ? 0 : Math.max(0, 2*Math.floor((x-half-origin)/step/2));
                const hi = half < 0 ? 0 : Math.max(lo, Math.min(2*pairs, 2*Math.ceil((x+half-origin)/step/2)));
                if (from[p+1] !== lo || to[p+1] !== hi) changed = true;
                from[p+1] = lo;
                to[p+1] = hi;
            }
        }
        if (!changed) return;
        previousStart = start;
        previousEnd = end;
        // One draw and no new per-row arrays. Three's raycaster honours the same draw range.
        let cursor = 0;
        if (thin) for (let pair=start>>1; 2*pair<end; pair++) {
            const row = 2*pair, next = Math.min(row+1,side-1);
            const empty = r => r < start || r >= end || lower[r] >= upper[r];
            if (empty(row) && empty(next)) continue;
            const lo = 2*Math.floor(Math.min(empty(row) ? side : lower[row], empty(next) ? side : lower[next])/2);
            const hi = 2*Math.ceil(Math.max(empty(row) ? 0 : upper[row], empty(next) ? 0 : upper[next])/2);
            const a = Math.min(hi,Math.max(lo,from[pair+1])), b = Math.max(a,Math.min(hi,to[pair+1]));
            cursor = coarse(cursor,pair,lo,a);
            for (let r=row; r<=next; r++) cursor = gridRow(sheet,cursor,stride,r*stride+a,r*stride+Math.min(b,side));
            cursor = coarse(cursor,pair,b,hi);
        } else for (let row=start; row<end; row++) {
            const offset = row*stride;
            cursor = gridRow(sheet,cursor,stride,offset+lower[row],offset+upper[row]);
        }
        grid.setDrawRange(0,cursor);
        if (!cursor) return;
        const index = next(cursor);
        index.array.set(sheet.subarray(0,cursor));
        send(index,cursor);
        grid.setIndex(index);
    };
}
