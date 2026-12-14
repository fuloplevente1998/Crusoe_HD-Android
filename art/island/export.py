"""Blender 4.3: generate the editable model library and compact Three.js asset."""

from pathlib import Path
import sys
import bpy

ROOT = Path(__file__).resolve().parent
sys.path.insert(0, str(ROOT))
from castaway import character
from fauna import bird, mammal, reptile, crab, snake, shark
from flora import palm, rock, bush
from props import nautical, chest, find, gear
from camp import CAMP, camp
from supplies import FISH, SHELLS, SUPPLIES, CLOTHES, fish, shell, supplies, clothes
from south import coastal_tent, stone_tool, sea_chest, lash_raft, beach_grass
from expedition import EXPEDITION, expedition

bpy.ops.wm.read_factory_settings(use_empty=True)
scene = bpy.context.scene
scene.render.fps = 24
scene.frame_end = 73


def collection(name):
    group = bpy.data.collections.new(name)
    scene.collection.children.link(group)
    return group


rig = character(collection("01 Robinson"))
wildlife = collection("02 Állatvilág")
grove = collection("03 Növények és sziklák")
harbor = collection("04 Kikötő")
salvage = collection("05 Felszerelés")
harvest = collection("06 Gyűjthető tárgyak")
village = collection("07 Tábor")
goods = collection("08 Készletek")
south = collection("09 Déli part · mintaszakasz")
expedition_goods = collection("10 Expedíciós tárgyak")


def variants(group, build, names):
    for name in names.split():
        build(name).object(name, group)


variants(wildlife, bird, "parrot toucan ibis gull pelican")
variants(wildlife, mammal, "goat jaguar peccary porcupine")
variants(wildlife, reptile, "iguana gator turtle")
snake(True).object("boa", wildlife)
snake(False).object("snake", wildlife)
crab().object("crab", wildlife)
shark().object("shark", wildlife)
palm().object("palm", grove)
rock().object("rock", grove)
variants(grove, bush, "canopy flower fern tuft bamboo groundcover fronds")
variants(harbor, nautical, "bridge flag wreck ship raft brokenRaft")
variants(village, camp, CAMP)
variants(goods, fish, " ".join(FISH))
variants(goods, shell, SHELLS)
variants(goods, supplies, SUPPLIES)
variants(goods, clothes, " ".join(CLOTHES))
chest().object("chest", harbor)
coastal_tent().object("southTent", south)
stone_tool().object("southHatchet", south)
sea_chest().object("southChest", south)
lash_raft().object("southRaft", south)
beach_grass().object("strandGrass", south)
palm(coastal=True).object("southPalm", south)
variants(
    salvage,
    gear,
    "hammer saw knife machete plane needle nails shears anchor compass sextant map canvas powder",
)
variants(
    harvest,
    find,
    "log giantLog branch root banana vine star urchin worm capFFF1CE capE04228 capE2B36E capF88736",
)
variants(harvest, find, "mango coconut clay berry potato egg cotton papaya pineapple moss")

variants(expedition_goods, expedition, EXPEDITION)

# Keep the kit laid out for editing. The viewer instances only local mesh geometry.
for group, y, step, width in [
    (grove, 12, 6, 7),
    (wildlife, 4, 2.25, 8),
    (harbor, 20, 7, 5),
    (salvage, -3, 1.66, 8),
    (harvest, -7, 1.71, 8),
    (village, -15, 3.2, 6),
    (goods, -21, 1.85, 10),
    (south, -32, 3.5, 5),
    (expedition_goods, -40, 3.2, 6),
]:
    for i, obj in enumerate(group.objects):
        obj.location = ((i % width - width / 2 + 0.5) * step, y - i // width * step, 0)
for obj in scene.objects:
    if obj.type == 'MESH' and obj.data.validate():
        raise ValueError(f"Invalid mesh: {obj.name}")
scene.frame_set(1)
target = ROOT / "build"
target.mkdir(exist_ok=True)
layers = [bpy.data.objects[name] for name in ('Linen', 'Boots', 'Rucksack')]
for layer in layers:
    layer.hide_set(True)
for area in bpy.context.screen.areas:
    if area.type == 'VIEW_3D':
        area.spaces.active.shading.color_type = 'VERTEX'
        area.spaces.active.shading.show_cavity = True
        area.spaces.active.overlay.show_overlays = False
        area.spaces.active.region_3d.view_distance = 13
bpy.ops.wm.save_as_mainfile(filepath=str(target / 'Crusoe.blend'), compress=True)
for layer in layers:
    layer.hide_set(False)
bpy.ops.export_scene.gltf(
    filepath=str(ROOT / "Crusoe.glb"),
    export_format='GLB',
    export_animation_mode='NLA_TRACKS',
    export_force_sampling=True,
    export_yup=True,
    export_vertex_color='MATERIAL',
)
print(f"Exported {len(scene.objects)} nodes with {len(rig.pose.bones)} bones")
