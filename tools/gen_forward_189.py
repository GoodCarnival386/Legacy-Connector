#!/usr/bin/env python3
"""Generates loader/src/main/resources/legacyconnector/forward/1.8.9/class-renames.tsv: the classes of Minecraft/Forge 1.8.9 the 1.12.2 API moved or renamed.

usage: gen_forward_189.py <mcp-1.8.9-srg.zip> [--used report.json] [--write]

<mcp-1.8.9-srg.zip> is de.oceanlabs.mcp:mcp:1.8.9:srg from maven.minecraftforge.net (never committed): its joined.srg lists every class of 1.8.9 under the MCP
names mods were compiled against. Each class the 1.12.2 shim lacks is paired by, in order: the hand table below (renames MCP made), a rule (packets
`S35PacketUpdateTileEntity` -> `SPacketUpdateTileEntity`, `BiomeGenX` -> `BiomeX`, `EntityXFX` -> `ParticleX`), a unique simple name (package moves). What stays unpaired is
printed (with the number of corpus jars that use it when --used is given, the JSON of tools/compat/forward_delta.py --json): classes 1.12 removed, that the
layer synthesizes or needs a shim class for. The table is committed; this script is the way it was made.
"""
import argparse, collections, json, pathlib, re, sys, zipfile

ROOT = pathlib.Path(__file__).resolve().parents[1]
HIER = ROOT / "loader/src/main/resources/legacyconnector/legacy/1.12.2/hierarchy.txt"
OUT = ROOT / "loader/src/main/resources/legacyconnector/forward/1.8.9/class-renames.tsv"
M = "net/minecraft/"

# renames MCP made between 1.8.9 and 1.12.2 (and moves a simple name cannot find)
MANUAL = {
    M + "util/IChatComponent": M + "util/text/ITextComponent",
    M + "util/IChatComponent$Serializer": M + "util/text/ITextComponent$Serializer",
    M + "util/ChatComponentText": M + "util/text/TextComponentString",
    M + "util/ChatComponentTranslation": M + "util/text/TextComponentTranslation",
    M + "util/ChatComponentStyle": M + "util/text/TextComponentBase",
    M + "util/ChatComponentScore": M + "util/text/TextComponentScore",
    M + "util/ChatComponentSelector": M + "util/text/TextComponentSelector",
    M + "util/ChatStyle": M + "util/text/Style",
    M + "util/EnumChatFormatting": M + "util/text/TextFormatting",
    M + "util/StatCollector": M + "util/text/translation/I18n",
    M + "util/MovingObjectPosition": M + "util/math/RayTraceResult",
    M + "util/MovingObjectPosition$MovingObjectType": M + "util/math/RayTraceResult$Type",
    M + "util/Vec3": M + "util/math/Vec3d",
    M + "util/EnumWorldBlockLayer": M + "util/BlockRenderLayer",
    M + "block/state/BlockState": M + "block/state/BlockStateContainer",
    M + "block/state/BlockState$StateImplementation": M + "block/state/BlockStateContainer$StateImplementation",
    M + "client/renderer/WorldRenderer": M + "client/renderer/BufferBuilder",
    M + "server/management/ServerConfigurationManager": M + "server/management/PlayerList",
    M + "server/dedicated/DedicatedPlayerList": M + "server/dedicated/DedicatedPlayerList",
    M + "world/biome/BiomeGenBase": M + "world/biome/Biome",
    M + "world/biome/BiomeGenBase$SpawnListEntry": M + "world/biome/Biome$SpawnListEntry",
    M + "world/biome/BiomeGenBase$TempCategory": M + "world/biome/Biome$TempCategory",
    M + "world/biome/BiomeGenBase$Height": M + "world/biome/Biome$BiomeProperties",
    M + "world/biome/WorldChunkManager": M + "world/biome/BiomeProvider",
    M + "world/biome/WorldChunkManagerHell": M + "world/biome/BiomeProviderSingle",
    M + "world/ChunkCoordIntPair": M + "util/math/ChunkPos",
    M + "world/gen/ChunkProviderGenerate": M + "world/gen/ChunkGeneratorOverworld",
    M + "world/gen/ChunkProviderHell": M + "world/gen/ChunkGeneratorHell",
    M + "world/gen/ChunkProviderEnd": M + "world/gen/ChunkGeneratorEnd",
    M + "world/gen/ChunkProviderFlat": M + "world/gen/ChunkGeneratorFlat",
    M + "world/gen/ChunkProviderSettings": M + "world/gen/ChunkGeneratorSettings",
    M + "world/gen/ChunkProviderSettings$Factory": M + "world/gen/ChunkGeneratorSettings$Factory",
    M + "world/gen/ChunkProviderDebug": M + "world/gen/ChunkGeneratorDebug",
    M + "client/particle/EffectRenderer": M + "client/particle/ParticleManager",
    M + "client/particle/EntityFX": M + "client/particle/Particle",
    M + "client/renderer/entity/RendererLivingEntity": M + "client/renderer/entity/RenderLivingBase",
    M + "inventory/ICrafting": M + "inventory/IContainerListener",
    M + "server/management/ItemInWorldManager": M + "server/management/PlayerInteractionManager",
    M + "entity/ai/attributes/BaseAttributeMap": M + "entity/ai/attributes/AbstractAttributeMap",
    M + "entity/ai/EntityAIAttackOnCollide": M + "entity/ai/EntityAIAttackMelee",
    M + "entity/ai/EntityAIArrowAttack": M + "entity/ai/EntityAIAttackRanged",
    M + "entity/ai/EntityAIFollowOwner": M + "entity/ai/EntityAIFollowOwner",
    M + "pathfinding/PathEntity": M + "pathfinding/Path",
    M + "client/audio/SoundEventAccessorComposite": M + "client/audio/SoundEventAccessor",
    M + "client/resources/model/IBakedModel": M + "client/renderer/block/model/IBakedModel",
    M + "client/renderer/entity/RenderItem": M + "client/renderer/RenderItem",
    M + "client/gui/achievement/GuiAchievement": M + "client/gui/toasts/GuiToast",
    M + "stats/StatFileWriter": M + "stats/StatisticsManager",
    M + "stats/StatisticsFile": M + "stats/StatisticsManagerServer",
    M + "command/server/CommandBlockLogic": M + "tileentity/CommandBlockBaseLogic",
    M + "command/PlayerSelector": M + "command/EntitySelector",
    M + "util/WeightedRandomChestContent": M + "util/WeightedRandomChestContent",
    M + "util/LongHashMap": M + "util/LongHashMap",
    M + "entity/boss/BossStatus": M + "entity/boss/BossStatus",
    M + "block/state/pattern/BlockHelper": M + "block/state/pattern/BlockMatcher",
    M + "block/state/pattern/BlockStateHelper": M + "block/state/pattern/BlockStateMatcher",
    M + "client/entity/EntityClientPlayerMP": M + "client/entity/EntityPlayerSP",
    M + "item/ItemReed": M + "item/ItemBlockSpecial",
    M + "client/stream/ChatController": M + "client/stream/IStream",
    M + "client/network/OldServerPinger": M + "client/network/ServerPinger",
    M + "world/storage/SaveFormatComparator": M + "world/storage/WorldSummary",
    M + "world/SpawnerAnimals": M + "world/WorldEntitySpawner",
    M + "client/renderer/texture/IIconRegister": M + "client/renderer/texture/TextureMap",
    M + "network/play/client/C08PacketPlayerBlockPlacement": M + "network/play/client/CPacketPlayerTryUseItemOnBlock",
    M + "network/play/server/S29PacketSoundEffect": M + "network/play/server/SPacketCustomSound",
    M + "network/play/server/S3FPacketCustomPayload": M + "network/play/server/SPacketCustomPayload",
    M + "network/play/client/C17PacketCustomPayload": M + "network/play/client/CPacketCustomPayload",
    "net/minecraftforge/common/ChestGenHooks": "net/minecraftforge/common/ChestGenHooks",
    "net/minecraftforge/fluids/FluidContainerRegistry": "net/minecraftforge/fluids/FluidContainerRegistry",
    "net/minecraftforge/client/ClientCommandHandler": "net/minecraftforge/client/ClientCommandHandler",
    "net/minecraftforge/client/model/IFlexibleBakedModel": M + "client/renderer/block/model/IBakedModel",
    "net/minecraftforge/client/model/ISmartBlockModel": M + "client/renderer/block/model/IBakedModel",
    "net/minecraftforge/client/model/ISmartItemModel": M + "client/renderer/block/model/IBakedModel",
    "net/minecraftforge/client/model/IPerspectiveAwareModel": M + "client/renderer/block/model/IBakedModel",
    "net/minecraftforge/client/model/IPerspectiveAwareModel$MapWrapper": "net/minecraftforge/client/model/PerspectiveMapWrapper",
    "net/minecraftforge/fml/common/registry/FMLControlledNamespacedRegistry": "net/minecraftforge/fml/common/registry/FMLControlledNamespacedRegistry",
    "net/minecraftforge/fml/common/registry/RegistryDelegate": "net/minecraftforge/registries/IRegistryDelegate",
    "net/minecraftforge/fml/common/registry/IForgeRegistryEntry": "net/minecraftforge/registries/IForgeRegistryEntry",
    "net/minecraftforge/fml/common/registry/IForgeRegistryEntry$Impl": "net/minecraftforge/registries/IForgeRegistryEntry$Impl",
    "net/minecraftforge/event/entity/player/PlayerUseItemEvent$Finish": "net/minecraftforge/event/entity/living/LivingEntityUseItemEvent$Finish",
    "net/minecraftforge/event/entity/player/PlayerUseItemEvent$Start": "net/minecraftforge/event/entity/living/LivingEntityUseItemEvent$Start",
    "net/minecraftforge/event/entity/player/PlayerUseItemEvent$Tick": "net/minecraftforge/event/entity/living/LivingEntityUseItemEvent$Tick",
    "net/minecraftforge/event/entity/player/PlayerUseItemEvent$Stop": "net/minecraftforge/event/entity/living/LivingEntityUseItemEvent$Stop",
    "net/minecraftforge/event/entity/player/PlayerUseItemEvent": "net/minecraftforge/event/entity/living/LivingEntityUseItemEvent",
    "net/minecraftforge/event/terraingen/ChunkProviderEvent": "net/minecraftforge/event/terraingen/ChunkGeneratorEvent",
    "net/minecraftforge/event/terraingen/ChunkProviderEvent$InitNoiseField": "net/minecraftforge/event/terraingen/ChunkGeneratorEvent$InitNoiseField",
    "net/minecraftforge/event/terraingen/ChunkProviderEvent$ReplaceBiomeBlocks": "net/minecraftforge/event/terraingen/ChunkGeneratorEvent$ReplaceBiomeBlocks",
    "net/minecraftforge/fml/common/gameevent/PlayerEvent": "net/minecraftforge/fml/common/gameevent/PlayerEvent",
}
# 1.8.9 classes whose 1.12.2 equivalents do not exist (removed or reshaped): never paired by simple name, left to the shim and the synthesizer
NO_PAIR = {M + "util/MathHelper$1", "net/minecraftforge/fml/common/event/FMLMissingMappingsEvent"}

PACKET = re.compile(r"^(net/minecraft/network/(?:play|login|handshake|status)/(?:server|client))/([SC])[0-9A-F]{2}Packet(\w+?)(\$.*)?$")
BIOME = re.compile(r"^(net/minecraft/world/biome)/BiomeGen(\w+)$")
FX = re.compile(r"^(net/minecraft/client/particle)/Entity(\w+?)FX$")
PREFIXES = ("net/minecraft/", "net/minecraftforge/")


def load(srg):
    with zipfile.ZipFile(srg) as z:
        text = z.read("joined.srg").decode("utf-8")
    return sorted({line.split()[2] for line in text.splitlines() if line.startswith("CL:")})


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("srg")
    ap.add_argument("--used")
    ap.add_argument("--write", action="store_true")
    a = ap.parse_args()
    shim = {line.split()[0] for line in HIER.read_text(encoding="utf-8").splitlines() if line.strip()}
    old = [c for c in load(a.srg) if c.startswith(PREFIXES) and not re.search(r"\$\d+$", c)]
    by_simple = collections.defaultdict(list)
    for c in shim:
        if c.startswith(PREFIXES) and "$" not in c:
            by_simple[c.rsplit("/", 1)[-1]].append(c)
    out, unpaired = {}, []
    for c in old:
        if c in MANUAL:
            t = MANUAL[c]
        elif c in shim:
            continue
        else:
            t = None
            m = PACKET.match(c)
            if m:
                t = f"{m.group(1)}/{m.group(2)}Packet{m.group(3)}{m.group(4) or ''}"
            elif BIOME.match(c):
                m = BIOME.match(c)
                t = f"{m.group(1)}/Biome{m.group(2)}"
            elif FX.match(c):
                m = FX.match(c)
                t = f"{m.group(1)}/Particle{m.group(2)}"
            if t is None or t not in shim:
                outer, _, inner = c.partition("$")
                cands = by_simple.get(outer.rsplit("/", 1)[-1], [])
                t = (cands[0] + ("$" + inner if inner else "")) if len(cands) == 1 and c not in NO_PAIR else None
        if t is None or t not in shim or t == c:
            if c not in shim:
                unpaired.append(c)
            continue
        out[c] = t
    used = {}
    if a.used:
        data = json.load(open(a.used, encoding="utf-8"))
        used = {k: len(v) for k, v in data.get("class", {}).items()}
    print(f"1.8.9 classes: {len(old)}, paired: {len(out)}, unpaired (not in the 1.12.2 shim, no pairing): {len(unpaired)}")
    for c in sorted(unpaired, key=lambda x: (-used.get(x, 0), x)):
        if used.get(c) or not a.used:
            print(f"  {used.get(c, 0):3d} {c}")
    if a.write:
        lines = ["# Forge 1.8.9 -> 1.12.2 class renames (old<TAB>new, internal names): classes MCP renamed or moved between 1.8.9 and 1.12.2, generated by tools/gen_forward_189.py from the 1.8.9 SRG class list",
                 "# (hand table + packet / BiomeGen / FX rules + unique simple names). Targets are checked against legacy/1.12.2/hierarchy.txt by Mc189JarsTest. Classes 1.12 removed are not listed:",
                 "# the shim (ChestGenHooks, FluidContainerRegistry, DataWatcher facade, ...) or the synthesizer stands in for them. Applied after the 1.11.2/1.10.2/1.9.4 tables, which map the older names they know."]
        lines += [f"{k}\t{v}" for k, v in sorted(out.items())]
        OUT.parent.mkdir(parents=True, exist_ok=True)
        OUT.write_text("\n".join(lines) + "\n", encoding="utf-8")
        print(f"wrote {OUT} ({len(out)} rows)")


if __name__ == "__main__":
    main()
