import test from 'node:test';
import assert from 'node:assert/strict';
import { landscape, isWater } from './landscape.js';
import { decoration } from './world.js';

test('waterline foliage stays low without replacing explicit map features', () => {
    for (const terrain of [5, 6, 12, 13, 14]) {
        assert.equal(decoration(64, terrain, 0.9), 'fronds');
        assert.equal(decoration(21, terrain, 0.9), 'palm');
        assert.equal(decoration(57, terrain, 0.9), 'rock');
        assert.equal(decoration(52, terrain, 0.9), 'log');
    }
    assert.equal(decoration(64, 0, 0.9), 'canopy');
});

test('undergrowth contact shading stays local and leaves the terrain untouched', () => {
    const cells = Array.from({ length: 25 }, () => [1, 0, 0, -1]);
    const { ground, shadeRoots } = landscape({ size: 5, cells }, { value: 0 }, { value: null });
    const { shade, position } = ground.geometry.attributes;
    const original = position.array.slice();
    shadeRoots(0, 0, 1);
    const first = shade.array.slice();
    assert.ok(first[16] > first[17] && first[17] > 0);
    assert.equal(first[14], 0);
    shadeRoots(0, 0, .6);
    assert.deepEqual(shade.array, first);
    assert.deepEqual(position.array, original);
});

test('surf follows the beach without flooding dry tiles or raising the channel', () => {
    const size = 12;
    const cells = Array.from({ length: size ** 2 }, (_, i) =>
        [i % size === 5 ? 5 : 4, 0, 0, -1]);
    const { height, field } = landscape({ size, cells }, { value: 0 }, { value: null });
    const { data, width } = field.image;
    for (let z = 0; z < size; z++) {
        for (let x = 0; x < size; x++) {
            const wet = isWater(cells[z * size + x][0]);
            // Wave displacement never exceeds 0.068 world units.
            assert.ok(wet ? height(x, z) < -0.068 : height(x, z) > 0.068);
            const sample = data[(z * 3 + 1) * width + x * 3 + 1];
            assert.ok(wet ? sample < 204 : sample > 204);
        }
    }
});

test('water darkens away from all four coasts without wrapping across map edges', () => {
    const size = 11;
    for (const [dx, dz] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) {
        const x0 = 5 - 5 * dx, z0 = 5 - 5 * dz;
        const cells = Array.from({ length: size ** 2 }, (_, i) => {
            const x = i % size, z = Math.floor(i / size);
            return [(dx ? x === x0 : z === z0) ? 0 : 5, 0, 0, -1];
        });
        const { field, sea, height } = landscape({ size, cells }, { value: 0 }, { value: null });
        assert.equal(sea.material.uniforms.field.value, field);
        const { data, width } = field.image;
        const sample = n => data[(3 * (z0 + n * dz) + 1) * width + 3 * (x0 + n * dx) + 1];
        assert.ok(sample(0) > 204 && sample(1) < 204);
        for (let n = 1; n <= 4; n++) {
            assert.ok(sample(n) < sample(n - 1), 'optical depth increases offshore');
            assert.ok(height(x0 + n * dx, z0 + n * dz) < -1, 'seabed height is unchanged');
        }
        assert.ok(sample(size - 1) < sample(3), 'the opposite edge stays deep');
    }
});

test('signed surf distance splits at the waterline and grows evenly both ways', () => {
    const size = 12;
    const cells = Array.from({ length: size ** 2 }, (_, i) => [i % size < 4 ? 0 : 5, 0, 0, -1]);
    const { surf, height } = landscape({ size, cells }, { value: 0 }, { value: null });
    const { data, width } = surf.image;
    assert.equal(width, size * 3);
    const at = (x, z) => data[(z * 3 + 1) * width + x * 3 + 1];
    for (let z = 0; z < size; z++) {
        assert.equal(at(1, z), 0, 'two tiles inland');
        // The bank lies half a tile before tile 4. Each sample is a third of a tile.
        assert.deepEqual([3, 4, 5, 6].map(x => at(x, z)), [85, 170, 234, 255]);
        assert.equal(at(size - 1, z), 255, 'open water is capped at two tiles');
        assert.ok(height(4, z) < 0);
    }
});

test('flooding a cove ford removes its local shoal without changing the open sea', () => {
    const size = 13, center = 6;
    function tide(tile) {
        const cells = Array.from({ length: size ** 2 }, (_, i) =>
            [i === center * size + center ? tile : 6, 0, 0, -1]);
        const { field, height } = landscape({ area: 'cove', size, cells }, { value: 0 }, { value: null });
        const { data, width } = field.image;
        const sample = (dx, dz) => data[(3 * (center + dz) + 1) * width + 3 * (center + dx) + 1];
        return { sample, height };
    }
    const low = tide(8), high = tide(6);
    assert.ok(low.height(center, center) > .068 && high.height(center, center) < -.068);
    assert.ok(low.sample(1, 0) > low.sample(1, 1));
    assert.ok(low.sample(1, 1) > high.sample(1, 1));
    assert.equal(low.sample(5, 0), high.sample(5, 0));
});

test('both rock layers leave a sandy apron instead of a patch of jungle', () => {
    const patch = (plant, rock, terrain = 0) => {
        const cells = Array.from({ length: 25 }, () => [terrain, 0, 0, -1]);
        cells[12] = [terrain, plant, rock, -1];
        return landscape({ size: 5, cells, area: 'island' }, { value: 0 }, { value: null })
            .ground.geometry.attributes;
    };
    const bare = patch(0, 0), block = patch(0, 1), decor = patch(57, 0), palm = patch(5, 0);
    const edge = 7 * 15 + 8;
    assert.deepEqual(block.position.array, bare.position.array);
    assert.deepEqual(block.color.array, decor.color.array);
    assert.ok(block.color.getX(edge) > block.color.getY(edge));
    assert.ok(block.color.getX(edge) < bare.color.getX(edge));
    assert.ok(palm.color.getY(edge) > palm.color.getX(edge));
    assert.ok(block.shade.getX(edge) > 0);
    assert.equal(block.color.getX(0), bare.color.getX(0));
    const wet = patch(0, 0, 4), ford = patch(0, 1, 4);
    assert.deepEqual(wet.position.array, ford.position.array);
    assert.equal(wet.color.getX(edge), ford.color.getX(edge));
});

test('canopy footprints are bounded, stable on overlap and skip water and the tidal crossing', () => {
    const size = 9, stride = size*3;
    const cells = Array.from({length: size*size}, () => [1,0,0,-1]);
    cells[4*size+3][0] = 4;
    cells[4*size+5][0] = 8;
    cells[5*size+4][0] = 5;
    const {ground, shadeCanopy} = landscape({size,cells,area:'cove'}, {value:0}, {value:null});
    const {shelter,position} = ground.geometry.attributes;
    const before = position.array.slice();
    const at = (x,z) => shelter.array[(z*3+1)*stride+x*3+1];
    shadeCanopy(4,4,4,.85);
    assert.ok(at(4,4) > at(4,3) && at(4,3) > 0);
    for (const [x,z] of [[3,4],[5,4],[4,5],[4,1]]) assert.equal(at(x,z),0);
    const once = shelter.array.slice();
    shadeCanopy(4,4,4,.6);
    assert.deepEqual(shelter.array,once);
    shadeCanopy(0,0,4,.85);
    assert.ok(at(0,0)>0);
    assert.equal(at(8,0),0);
    assert.deepEqual(position.array,before);
});

test('leaf and shore marks share a single stable texture with independent coverage', async () => {
    const {leafTexture} = await import('./foliage.js');
    const texture = leafTexture();
    const {data,width,height} = texture.image;
    assert.equal(data.length,4*width*height);
    assert.equal(data,leafTexture().image.data);
    let onlyLeaf = 0, onlySand = 0;
    for (let i=0; i<data.length; i+=4) {
        if (data[i+1] && !data[i+3]) onlyLeaf++;
        if (data[i+2] && !data[i+1]) onlySand++;
        assert.ok(data[i+2] <= data[i+3], 'shell tint cannot leak outside its coverage');
    }
    assert.ok(onlyLeaf && onlySand);
});
