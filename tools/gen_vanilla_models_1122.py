"""Writes vanilla-model-renames.tsv: every vanilla model of 1.12.2 that 1.21.1 has under another name.

  py -3 tools/gen_vanilla_models_1122.py <1.12.2 client jar> <1.21.1 client jar> [--check]

Both models are resolved to their end (parents, texture variables, texture names after the flattening) and compared; a model with the same
elements, textures and rotations is a rename. The names below in BY_HAND are the ones 1.13 or later also redrew a little (other texture
coordinates, doors, stairs, potted plants) or that the game draws by code (skulls, beds, banners). --check only says whether the file is current.
Only names are written, nothing of the models. A name with no counterpart is printed.
"""

import json
import os
import re
import sys
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, 'loader', 'src', 'main', 'resources', 'legacyconnector', 'resource')
OUT = os.path.join(RES, 'vanilla-model-renames.tsv')
WOODS = ('oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak')

BY_HAND = {
    'block/cauldron_empty': 'block/cauldron', 'block/cauldron_level1': 'block/water_cauldron_level1',
    'block/cauldron_level2': 'block/water_cauldron_level2', 'block/cauldron_level3': 'block/water_cauldron_full',
    'block/cocoa_age2_s': 'block/cocoa_stage2', 'block/mob_spawner_cage': 'block/spawner', 'block/lever_off': 'block/lever_on',
    'block/quartz_normal': 'block/quartz_block', 'block/half_slab_quartz': 'block/quartz_slab', 'block/upper_slab_quartz': 'block/quartz_slab_top',
    'block/half_slab_oak': 'block/oak_slab', 'block/upper_slab_oak': 'block/oak_slab_top',
    'block/wooden_button': 'block/oak_button', 'block/wooden_button_pressed': 'block/oak_button_pressed',
    'block/tripwire_hook_attached_powered': 'block/tripwire_hook_attached_on',
    'block/anvil_undamaged': 'block/anvil', 'block/anvil_slightly_damaged': 'block/chipped_anvil', 'block/anvil_very_damaged': 'block/damaged_anvil',
    'block/grass': 'block/grass_block', 'block/hopper_down': 'block/hopper', 'block/waterlily': 'block/lily_pad',
    'block/redstone_dot': 'block/redstone_dust_dot', 'block/redstone_up': 'block/redstone_dust_up',
    'item/anvil_intact': 'item/anvil', 'item/anvil_slightly_damaged': 'item/chipped_anvil', 'item/anvil_very_damaged': 'item/damaged_anvil',
    'item/clownfish': 'item/tropical_fish', 'item/mob_spawner': 'item/spawner', 'item/sign': 'item/oak_sign',
    'item/spawn_egg': 'item/template_spawn_egg', 'item/skull': 'item/template_skull', 'item/skull_char': 'item/player_head',
    'item/skull_creeper': 'item/creeper_head', 'item/skull_dragon': 'item/dragon_head', 'item/skull_skeleton': 'item/skeleton_skull',
    'item/skull_wither': 'item/wither_skeleton_skull', 'item/skull_zombie': 'item/zombie_head', 'item/bed': 'item/template_bed',
    'item/banner': 'item/template_banner', 'item/silver_shulker_box': 'item/light_gray_shulker_box',
}
for side in ('side0', 'side1', 'side_alt0', 'side_alt1', 'side', 'side_alt'):
    BY_HAND['block/redstone_' + side] = 'block/redstone_dust_' + side
for half in ('bottom', 'top'):
    for old, new in (('', '_left'), ('_rh', '_right')):
        BY_HAND['block/door_%s%s' % (half, old)] = 'block/door_%s%s' % (half, new)
        for wood in WOODS + ('wooden', 'iron'):
            BY_HAND['block/%s_door_%s%s' % (wood, half, old)] = 'block/%s_door_%s%s' % ('oak' if wood == 'wooden' else wood, half, new)
for old, new in dict({w: w for w in WOODS}, sandstone='sandstone', red_sandstone='red_sandstone', purpur='purpur', quartz='quartz', brick='brick',
                     stone_brick='stone_brick', nether_brick='nether_brick', stone='cobblestone').items():
    for shape in ('inner', 'outer'):
        BY_HAND['block/%s_%s_stairs' % (old, shape)] = 'block/%s_stairs_%s' % (new, shape)
for old, new in dict({w: w + '_sapling' for w in WOODS}, rose='poppy', orchid='blue_orchid', allium='allium', houstonia='azure_bluet',
                     daisy='oxeye_daisy', dandelion='dandelion', tulip_red='red_tulip', tulip_orange='orange_tulip', tulip_white='white_tulip',
                     tulip_pink='pink_tulip', mushroom_red='red_mushroom', mushroom_brown='brown_mushroom', dead_bush='dead_bush',
                     cactus='cactus', fern='fern').items():
    BY_HAND['block/flower_pot_' + old] = 'block/potted_' + new

# cubes 1.21.1 draws from single faces: the runtime writes them (Assets1122.vanillaModelAliases); vines come from vineModelPath
DEFINED = re.compile(r'block/((red|brown)_mushroom_block_(n|s|e|w|ne|nw|se|sw|c|stem|inside_all)|quartz_top|vine_([1-4])?(u)?(_opposite)?)')


def models(jar):
    prefix = 'assets/minecraft/models/'
    with zipfile.ZipFile(jar) as z:
        return {n[len(prefix):-5]: json.loads(z.read(n)) for n in z.namelist() if n.startswith(prefix) and n.endswith('.json')}


def texture_renames():
    rows = {}
    with open(os.path.join(RES, 'vanilla-texture-renames.tsv'), encoding='utf-8') as f:
        for line in f:
            if line.strip() and not line.startswith('#'):
                kind, old, new = line.rstrip('\n').split('\t')[:3]
                rows[kind, old] = new
    return rows


def default_uv(side, a, b):
    return {'north': (16 - b[0], 16 - b[1], 16 - a[0], 16 - a[1]), 'south': (a[0], 16 - b[1], b[0], 16 - a[1]),
            'west': (a[2], 16 - b[1], b[2], 16 - a[1]), 'east': (16 - b[2], 16 - b[1], 16 - a[2], 16 - a[1]),
            'up': (a[0], a[2], b[0], b[2]), 'down': (a[0], 16 - b[2], b[0], 16 - a[2])}[side]


def resolved(all_models, name, renames):
    """What the model draws, comparable between versions; None when it draws nothing of its own (or a parent is missing)."""
    textures, elements, builtin, at, depth = {}, None, None, name, 0
    while at and depth < 16:
        at = at[10:] if at.startswith('minecraft:') else at
        depth += 1
        if at.startswith('builtin/'):
            builtin = at
            break
        model = all_models.get(at)
        if model is None:
            return None
        for key, value in model.get('textures', {}).items():
            value = value[10:] if value.startswith('minecraft:') else value
            for folder, kind in (('blocks/', 'block'), ('items/', 'item')):
                if value.startswith(folder):
                    value = kind + '/' + renames.get((kind, value[len(folder):]), value[len(folder):])
            textures.setdefault(key, value)
        if elements is None:
            elements = model.get('elements')
        at = model.get('parent')

    def texture(ref):
        for _ in range(16):
            if ref is None or not ref.startswith('#'):
                break
            ref = textures.get(ref[1:])
        return ref

    if elements is None:
        layers = tuple(sorted((k, texture(v)) for k, v in textures.items() if k.startswith('layer')))
        return (builtin, layers) if layers else None
    out = []
    for e in elements:
        faces = tuple((side, tuple(map(float, face.get('uv') or default_uv(side, e['from'], e['to']))), texture(face['texture']),
                       face.get('rotation', 0), face.get('tintindex', -1)) for side, face in sorted(e['faces'].items()))
        out.append((tuple(map(float, e['from'])), tuple(map(float, e['to'])), json.dumps(e.get('rotation'), sort_keys=True), faces))
    return tuple(sorted(out, key=str))


def main():
    jars = [a for a in sys.argv[1:] if not a.startswith('--')]
    old, new, renames = models(jars[0]), models(jars[1]), texture_renames()
    same = {}
    for name in sorted(new):
        shape = resolved(new, name, renames)
        if shape is not None:
            same.setdefault((name.split('/')[0], shape), []).append(name)
    rows, missing = [], []
    for name in sorted(old):
        if name in new or DEFINED.fullmatch(name):
            continue
        target = BY_HAND.get(name)
        if target is None:
            found = same.get((name.split('/')[0], resolved(old, name, renames)), [])
            infested = 'monster_egg' in name
            target = next((n for n in found if ('infested' in n) == infested), found[0] if found else None)
        if target is None or target not in new:
            missing.append('%s (%s)' % (name, target))
        else:
            rows.append(name + '\t' + target)
    text = ('# Vanilla models of 1.12.2 that 1.21.1 has under another name: OLD<TAB>NEW, paths below models/.\n'
            '# Generated by tools/gen_vanilla_models_1122.py from the two client jars; the runtime reads it (Assets1122.vanillaModelAliases).\n'
            + '\n'.join(rows) + '\n')
    print(len(rows), 'renames; no counterpart:', missing or 'none')
    if '--check' in sys.argv:
        with open(OUT, encoding='utf-8') as f:
            sys.exit(0 if f.read() == text else 'vanilla-model-renames.tsv is out of date')
    with open(OUT, 'w', encoding='utf-8', newline='\n') as f:
        f.write(text)


if __name__ == '__main__':
    main()
