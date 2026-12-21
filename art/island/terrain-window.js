import { DynamicDrawUsage } from 'three';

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
    const index = grid.index.setUsage(DynamicDrawUsage);
    const side = stride-1;
    const pos = grid.attributes.position;
    const origin = pos.getX(0), step = pos.getX(1)-origin;
    if (!grid.boundingBox) grid.computeBoundingBox();
    if (!grid.boundingSphere) grid.computeBoundingSphere();
    const sphere = grid.boundingSphere;
    const lower = new Int32Array(side), upper = new Int32Array(side);
    let previousStart, previousEnd;

    return (start, end, camera, frustum) => {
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
        if (!changed) return;
        previousStart = start;
        previousEnd = end;
        // Reuse the index storage used for full-grid normals, one draw and no
        // new per-row arrays. Three's raycaster honours the same draw range.
        let cursor = 0;
        for (let row=start; row<end; row++) {
            const offset = row*stride;
            cursor = gridRow(index.array,cursor,stride,offset+lower[row],offset+upper[row]);
        }
        grid.setDrawRange(0,cursor);
        index.clearUpdateRanges();
        if (cursor) {
            index.addUpdateRange(0,cursor);
            index.needsUpdate = true;
        }
    };
}
