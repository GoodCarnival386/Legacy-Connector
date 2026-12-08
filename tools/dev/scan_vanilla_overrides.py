"""Vanilla block classes whose 1.7.10 class overrides a query method that the shim class chain does not (so the vanilla wrapper answers
Block's default). Usage: py -3 tools/dev/scan_vanilla_overrides.py <repo>"""
import os, re, sys
repo = sys.argv[1]
legacy = os.path.join(repo, "loader/src/main/resources/legacyconnector/legacy/1.7.10")
shim = os.path.join(repo, "src/main/java/legacyconnector/v1_7_10/net/minecraft/block")

IMPORTANT = {
    "getCollisionBoundingBoxFromPool", "getSelectedBoundingBoxFromPool", "isCollidable", "canCollideCheck", "setBlockBoundsBasedOnState",
    "setBlockBoundsForItemRender", "addCollisionBoxesToList", "collisionRayTrace", "isOpaqueCube", "renderAsNormalBlock", "isNormalCube",
    "getBlocksMovement", "canProvidePower", "isProvidingWeakPower", "isProvidingStrongPower", "canConnectRedstone",
    "hasComparatorInputOverride", "getComparatorInputOverride", "isReplaceable", "isLadder", "isBurning", "isFlammable", "getFlammability",
    "getFireSpreadSpeed", "isFireSource", "isBed", "canSustainPlant", "canSustainLeaves", "isSideSolid", "isWood", "isLeaves", "isFoliage",
    "canBeReplacedByLeaves", "isAir", "getMobilityFlag", "canPlaceBlockAt", "canBlockStay", "canPlaceBlockOnSide", "getRenderType",
    "getLightOpacity", "getLightValue", "isBlockSolid", "getPlantType", "getPlant", "getPlantMetadata", "isBeaconBase", "canEntityDestroy",
    "isToolEffective", "getExplosionResistance", "func_149730_j", "isBlockNormalCube", "getRenderBlockPass", "canRenderInPass",
    "onEntityCollidedWithBlock", "onEntityWalking", "onFallenUpon", "velocityToAddToEntity", "isSilkHarvestable", "canSilkHarvest",
    "quantityDropped", "getItemDropped", "damageDropped", "getDrops", "isReplaceableOreGen", "canDropFromExplosion", "getEnchantPowerBonus",
}

# answered for every vanilla wrapper by Block itself, from the modern block (Block.mcc$vanillaShell), or from 1.7.10's constant table
# (VanillaBlockConstants), or through the modern loot table (Block.getDrops)
GENERIC = {
    "getCollisionBoundingBoxFromPool", "getSelectedBoundingBoxFromPool", "setBlockBoundsBasedOnState", "addCollisionBoxesToList",
    "collisionRayTrace", "getBlocksMovement", "canProvidePower", "isProvidingWeakPower", "isProvidingStrongPower",
    "hasComparatorInputOverride", "getComparatorInputOverride", "isOpaqueCube", "renderAsNormalBlock", "getRenderType",
    "getRenderBlockPass", "canPlaceBlockAt", "canBlockStay", "getMobilityFlag", "getDrops", "quantityDropped", "getItemDropped", "damageDropped",
}
IMPORTANT -= GENERIC

methods = {}
for line in open(os.path.join(legacy, "methods.txt"), encoding="utf-8"):
    p = line.split()
    if len(p) < 3 or not p[0].startswith("net/minecraft/block/") or p[0].count("/") != 3: continue
    methods.setdefault(p[0].split("/")[-1], set()).add(p[1])
supers = {}
for line in open(os.path.join(legacy, "hierarchy.txt"), encoding="utf-8"):
    p = line.split()
    if len(p) >= 2 and p[0].startswith("net/minecraft/block/") and p[0].count("/") == 3:
        supers[p[0].split("/")[-1]] = p[1].split("/")[-1]

# runtime classes the wrappers use
bb = open(os.path.join(repo, "src/main/java/org/kylepitcock/legacyconnector/v1_7_10/bridge/BlockBridge.java"), encoding="utf-8").read()
i = bb.index("RUNTIME_CLASSES = Map.ofEntries("); j = bb.index(");", i)
runtime = re.findall(r'entry\("(\w+)",\s*"(\w+)"\)', bb[i:j])

def shim_src(c):
    p = os.path.join(shim, c + ".java")
    return open(p, encoding="utf-8").read() if os.path.exists(p) else None

def shim_super(c):
    s = shim_src(c)
    if s is None: return None
    m = re.search(r"class " + c + r"\b[^{]*?extends\s+([\w.]+)", s)
    return m.group(1).split(".")[-1] if m else None

def shim_declares(c, name):
    s = shim_src(c)
    return s is not None and re.search(r"\b(public|protected)\s+[\w.<>\[\]]+\s+" + name + r"\s*\(", s) is not None

def resolved_class(simple):
    # as BlockBridge.runtimeClass: the class, else its nearest superclass with a shim file and a VanillaInfo constructor
    c = simple
    while c and c != "Block":
        s = shim_src(c)
        if s is not None and "VanillaInfo" in s: return c
        c = supers.get(c)
    return "Block"

report = {}
for name, cls in runtime:
    rc = resolved_class(cls)
    # 1.7.10 methods along the real chain up to Block
    real = set(); c = cls
    while c and c != "Block":
        real |= methods.get(c, set()) & IMPORTANT
        c = supers.get(c)
    # shim overrides along the shim chain up to Block
    have = set(); c = rc
    while c and c != "Block":
        for m in real:
            if shim_declares(c, m): have.add(m)
        c = shim_super(c)
    missing = sorted(real - have)
    if missing: report.setdefault((cls, rc), []).append((name, missing))

for (cls, rc), entries in sorted(report.items()):
    names = ", ".join(n for n, _ in entries)
    print(f"{cls} (runtime {rc}) [{names}]: {', '.join(entries[0][1])}")
