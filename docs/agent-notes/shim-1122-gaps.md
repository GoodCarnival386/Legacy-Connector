# 1.12.2 shim gaps (2026-12-17)

Where the hand-written 1.12.2 shim (`src/main/java/legacyconnector/v1_12_2`) differs from real Forge 1.12.2 (14.23.5.2860) and vanilla 1.12.2
(MCP stable_39), which of those differences mods actually reach, and what this branch filled. Nothing here was tested in a game client.

## Method

1. **Full API diff.** Forge's universal jar (classes, methods, fields; descriptors mapped from notch to MCP through
   `legacy/1.12.2/notch.txt`) and the vanilla listings (`legacy/1.12.2/methods.txt`, `fields.txt`) were compared with the shim index
   (`build/generated/shimIndex`). Virtual fields count as present when the shim has `mcc$get$<name>`. Result: 3529 public/protected members
   absent from the shim (280 Forge classes, 1205 Forge methods, 35 Forge fields, 1359 vanilla methods, 650 vanilla fields). Most are never
   referenced by a mod: the synthesizer supplies those on demand. So the list is only the starting set, not the priority.
2. **What mods reach.** 188 1.12.2 jars (the local test folders plus 1.12.2 jars copied out of a Prism instance) went through
   `./gradlew checkLegacyMod -PlegacyJar=@list -PcheckJson=...` as one mod set. Result: 166 link, 9 obsolete (engine mods), 4 unresolved,
   3 missing a dependency, 1 not legacy. The unresolved four are mod-vs-mod version mismatches (a library and its addon from different
   releases), not shim gaps. The run's audit (`call-to-stub`, `call-to-constant-stub`, `override-shim-only`, `reflection-unresolved`, ...)
   and its synthesized-stub list are the gap list below, ranked by the number of jars that hit each member.
3. **Priority.** High = many mods call the member and the shim's answer is wrong in play (empty body or wrong constant where Forge
   does work). Medium = a few mods, or the wrong answer only shows in rare paths. Low = one mod, client cosmetics, or the current
   fallback already degrades harmlessly (`ReflectionHelper.findField` hands a shared dummy field for missing shim fields; synthesized
   stubs return defaults).

The audit was taken on the branch base, before the fixes below; rows this branch fixes are marked.

## Implemented here (with real behaviour)

| Member | Mods (jars) | What it does now |
|---|---:|---|
| `EnumHelper`: `addMovingObjectType`, `addSkyBlock`, `addStatus`, `testEnum`, private `addEnum(boolean,...)`, `setup`, `getConstructorAccessor`, `makeEnum`, `blankField`, `cleanEnumCache`, fields `reflectionFactory`, `newConstructorAccessor`, `newInstance`, `newFieldAccessor`, `fieldAccessorSet`, `isSetup`, `commonTypes` | reflection by enum-extension libraries | Forge's full member set. The private chain (`newInstance.invoke(getConstructorAccessor(...), args)`) works through `LegacyEnums`' stand-ins as in the 1.7.10 shim. `testEnum` checks the constructor and throws Forge's `EnhancedRuntimeException` listing the constructors it found. |
| `EnumHelperClient`: `addGameType`, `addOptions` (both), `addOS2` | client enum extension | New constants of `GameType`, `GameSettings.Options`, `Util.EnumOS`. |
| `EnumSkyBlock` constants added by mods; `World.getLightFor`, `getLightFromNeighborsFor`, `Chunk.getLightFor` | follows `addSkyBlock` | As vanilla 1.12: a light kind that is neither SKY nor BLOCK reads its `defaultLightValue` (the modern level stores only those two). |
| `EntityRenderer.setupFogColor(boolean)` | 13 (71 sites) | `true` switches fog to black, `false` restores the previous fog colour. **Approximation**: the modern renderer recomputes fog each frame, so the black fog only lasts for the mod's own draw calls between the two calls (which is how mods use it: around their own rendering). |
| `Block.onPlantGrow` | 9 | Forge's default: grass and farmland under a growing plant become dirt (flag 2). |
| `Entity.setDropItemsWhenDead` (on `EntityMinecartContainer`) | 6 | Stores the flag; a container minecart killed with the flag off has its contents cleared before the modern removal, so nothing drops (vanilla behaviour, no duplication). |
| `EntityPlayer.getPortalCooldown`, `getMaxInPortalTime` | 6 / 3 | Vanilla player values: cooldown 10, portal time 1 in creative (no damage), else 80. |
| `ItemStack.areCapsCompatible` | 5 | Forge's comparison of both stacks' capability dispatchers instead of constant `true`. |
| `ForgeEventFactory.onHoeUse` | 4 | Posts `UseHoeEvent` on the legacy bus: cancelled -1, `ALLOW` damages the hoe by 1 and returns 1, else 0 (Forge's code). |
| `Entity.replaceItemInInventory` | 3 | Writes the stack into the modern entity's slot of the same number (the modern `getSlot` numbering follows 1.12's). False without a modern entity. |

Not added: `EnumHelper.addDoor`. The stronghold `Door` enum is not part of the 1.12.2 shim (only synthesized), so there is nothing real to extend; a mod calling it gets the synthesized stub.

Unit tests: `src/test/java/legacyconnector/v1_12_2/net/minecraftforge/common/util/EnumHelper1122Test.java` (reflection on the private members,
`makeEnum`, the add methods, `testEnum`, the client helpers, `mcc$stored`) and `.../net/minecraftforge/event/HoeUseEvent1122Test.java`
(-1 / 0 / 1 results of `onHoeUse`).

## Template and PlacementSettings

Compared line by line with vanilla 1.12.2 (`Template`, `PlacementSettings` decompiled from the client jar). Position maths matches vanilla
exactly: `transformedBlockPos`, `getZeroPositionWithTransform`, `transformedSize`, `calculateConnectedPos`, `transformedVec3d`, the
integrity random seed, `getBoundingBox`, `getDataBlocks`. So a structure whose spawn points come from data blocks (`getDataBlocks`) gets
the same positions as in 1.12.2: **Template's coordinates do not put mobs outside a tower.**

Differences from vanilla in `addBlocksToWorld`; 1-3 are fixed on this branch:

1. **Fixed.** `ignoreStructureBlock` tested only the block's modern state. A template processor that returns a new `BlockInfo` has none,
   so a structure block coming out of a processor was placed. Now the legacy block decides too.
2. **Fixed.** Vanilla's second pass was missing. Now, after placing, every template block inside the box notifies its neighbours and its
   tile entity is marked changed. This runs only on a live level on its own thread: in a generation region (or from a generator thread)
   it is skipped, as modern structure placement does no neighbour updates there either. A block whose neighbours are in unloaded chunks
   is skipped, so no chunk is loaded for an update.
3. **Fixed.** Vanilla empties an existing inventory tile entity and writes a barrier (flag 4) before a block with tile data replaces it.
   The shim did not, so an old inventory could drop and the old tile entity could survive. Now it does both, and the barrier goes through
   the same `mcc$setModernState` path as the template's own blocks (generation region included). Game block entities seen through a
   view are emptied through their modern container.
4. Open: `takeBlocksFromWorld` ordering (full blocks, then others, then those needing support) and the `EntityHanging` anchor differ
   slightly.
5. Open: `setBoundingBoxFromChunk(null)` keeps the box; vanilla clears it.

Unit test: `TemplateSecondPass1122Test` (the second pass never touches an accessor that is not a live level). The placement paths
themselves need a world and were not exercised by a test or a game client.

**Cause of the wizards outside the tower** (found by the main session, not Template): the 1.12.2 world's shifted deep passes re-run
legacy generators and keep only ore writes, but `World.spawnEntity` did not check for them, so each tower got its wizard plus copies 32
and 64 blocks higher. That is fixed on `integration/all-lanes`, not here. Other possible contributors noted while reading (unverified): the mob has no home restriction and wanders through doors it can
open; doors pass through a block processor that returns new `BlockInfo`s, so their legacy state (half, hinge, open) is rebuilt from meta
and a wrong rebuild leaves doorways open or broken; and flag 16 means "don't update shape" in the modern game, which is not what 1.12
mods mean by it.

## Remaining gaps, ranked

### High (many mods, wrong answer in play)

- `World.updateEntityWithOptionalForce` / `updateEntity` (11 jars, 22 sites): empty. Mods use it to tick entities themselves (previews,
  riders, entities outside the normal list). Running the legacy `onUpdate` from here would double-tick entities the modern level also
  ticks; needs a design that knows which entities the level does not tick. Same gap in the 1.7.10 shim.
- `World.setSkylightSubtracted` (7 jars): empty. The modern level recomputes `skyDarken` every tick, and vanilla 1.12 also did, so a write
  only lasted until the next tick there too; the remaining difference is the in-between frame. Needs an accessor to a private modern
  field.
- Overrides never called from the modern game (`override-shim-only`): `IRecipe.canFit` (25 jars), `IRenderFactory.createRenderFor` (18),
  `Item.getArmorTexture` (14), `ItemBlock.canPlaceBlockOnSide` (13), `Block.getSelectedBoundingBox` (11), `IBlockAccess.getBiome` (9),
  `ICommand.isUsernameIndex` (8). These are hook gaps (the shim has the method, the modern game never asks it); another session works
  on 1.12.2 hooks, so they are listed, not changed.

### Medium

- `WorldServer.resetUpdateEntityTick` (5), `PlayerList.preparePlayer` (4), `EntityLiving.registerFixesMob` (3; data fixers have no modern
  counterpart, the empty body is correct in effect), `EntityLivingBase.updateArmSwingProgress` (2), `collideWithNearbyEntities` (2),
  `EntityLiving.updateEntityActionState` (2): empty bodies reached by mods' own entity code.
- `FMLClientHandler.hasOptifine` constant false (7) is correct unless OptiFine runs, which it cannot on NeoForge.
- `Entity.isImmuneToExplosions`, `canExplosionDestroyBlock`, `EntityLivingBase.isPlayer`, `canBeHitWithPotion` return vanilla's
  defaults; mods calling them on other mods' entities still get the defaults instead of the target's override when the target is a
  modern entity.
- Reflection on members the layer lacks (28; all degrade to the dummy field): `GameSettings.soundLevels`, `EntityLivingBase.prevBlockpos`,
  `GuiScreen.clickedLinkURI`, `LanguageManager.currentLanguage`, `PlayerControllerMP.currentPlayerItem`/`syncCurrentPlayItem`,
  `NetHandlerPlayServer.chatSpamThresholdCount`/`floating`/`vehicleFloating`/`vehicleFloatingTickCount`, `EntityPlayer.flyToggleTimer`,
  `EntityZombie.getSkullDrop`, `RenderGlobal.pre/postRenderDamagedBlocks`, `BufferBuilder.quadSprites` (OptiFine-only field, correct to
  miss), `ForgeHooks.seed`, `BlockStateBase.getBlockId`, `EntityAreaEffectCloud.potion`, `WorldClient.entityList`, `Minecraft.toastGui`,
  `KeyBinding.unpressKey`, `DragonFightManager.bossInfo`, `PotionEffect.isSplashPotion`, `EntityItem.skipPhysicRenderer` (also
  OptiFine), `GuiButton.selected`. Most are one mod each; the server ones (`floating`, `vehicleFloating`) silence the flying kick for
  mods' flight and matter most.

### Low

- 318 synthesized stubs referenced by the corpus (list below); 308 of them by one mod each (render-chunk internals, advancement
  predicates, Realms, FML config GUI factory, network handler internals). `RealmsBridge` (3) is a menu button; `MovementInputFromOptions`
  (2) is client input.
- Notch-named references in one coremod-style client mod are not shim gaps.

## Audit tables (corpus run, before this branch)

#### Calls into empty shim bodies (`call-to-stub`, 50 symbols)

| Member | Jars | Sites | Example mods |
|---|---:|---:|---|
| **fixed here:** `client/renderer/EntityRenderer.setupFogColor(Z)V` | 13 | 71 | Bookshelf, NaturalPledge-r, TConstruct, WailaHarvestability-mc (+9) |
| `world/World.updateEntityWithOptionalForce(Lentity/Entity;Z)V` | 11 | 22 | BiomeTweaker, BloodMagic, CustomMainMenu-MC, FTBBackups (+7) |
| **fixed here:** `block/Block.onPlantGrow(...)V` | 9 | 12 | AkashicTome, BetterBuildersWands, CreativeCore, LunatriusCore (+5) |
| `util/math/BlockPos$PooledMutableBlockPos.release()V` | 8 | 65 | MetalChests, QualityTools, ThaumicJEI, architecturecraft (+4) |
| `world/World.setSkylightSubtracted(I)V` | 7 | 22 | Earthworks, ElectroblobsWizardry, QualityTools, TamModized (+3) |
| **fixed here:** `entity/Entity.setDropItemsWhenDead(Z)V` | 6 | 17 | JustEnoughResources, ThaumicJEI, mysticallib, platforms (+2) |
| `mezz/jei/api/recipe/transfer/IRecipeTransferRegistry.addRecipeTransferHandler(...)V` | 6 | 6 | ElectroblobsWizardry, ResourceReloader, TBone, aether (+2) |
| `world/WorldServer.resetUpdateEntityTick()V` | 5 | 12 | BiomeTweaker, CustomMainMenu-MC, PortalGun, magicalsculpture (+1) |
| `mezz/jei/api/recipe/transfer/IRecipeTransferRegistry.addRecipeTransferHandler(...)V` | 4 | 15 | EnchantmentDescriptions, QualityTools, architecturecraft, twilightforest |
| `server/management/PlayerList.preparePlayer(...)V` | 4 | 4 | BloodMagic, PortalGun, TFSpellPack, itemzoom |
| `entity/EntityLiving.registerFixesMob(...)V` | 3 | 22 | JustEnoughResources, blockcraftery, platforms |
| `entity/EntityLivingBase.updateArmSwingProgress()V` | 2 | 9 | MetalChests, TamModized |
| `client/renderer/vertex/VertexFormatElement$EnumUsage.postDraw(...)V` | 2 | 4 | Botania r, diethopper |
| `client/renderer/vertex/VertexFormatElement$EnumUsage.preDraw(...)V` | 2 | 4 | Botania r, diethopper |
| `client/renderer/EntityRenderer.setupOverlayRendering()V` | 2 | 2 | Animus, KleeSlabs |
| `block/Block.onNeighborChange(...)V` | 2 | 2 | BiomeTweaker, LunatriusCore |
| `world/chunk/Chunk.populate(...)V` | 2 | 2 | CraftingTweaks, Inspirations |
| `entity/projectile/EntityThrowable.registerFixesThrowable(...)V` | 2 | 2 | CreativeCore, JustEnoughResources |
| `entity/EntityLiving.updateEntityActionState()V` | 2 | 2 | Earthworks, ElectroblobsWizardry |
| `entity/EntityLivingBase.collideWithNearbyEntities()V` | 2 | 2 | Earthworks, Thaumcraft |

#### Calls into shim methods that return a constant (`call-to-constant-stub`, 46 symbols)

| Member | Jars | Sites | Example mods |
|---|---:|---:|---|
| `item/Item.getFontRenderer(Litem/ItemStack;)Lclient/gui/FontRenderer;  [const null]` | 13 | 25 | EquipmentTooltips, FTBBackups, Kathairis, MTLib (+9) |
| `world/World.checkLight(Lutil/math/BlockPos;)Z  [const 1]` | 9 | 23 | BiomeTweaker, Bookshelf, ElectroblobsWizardry, KleeSlabs (+5) |
| `net/minecraftforge/fml/client/FMLClientHandler.hasOptifine()Z  [const 0]` | 7 | 30 | BuildingGadgets, CraftingTweaks, Earthworks, KleeSlabs (+3) |
| `client/renderer/OpenGlHelper.useVbo()Z  [const 1]` | 6 | 17 | Bookshelf, MetalChests, ThaumicJEI, architecturecraft (+2) |
| **fixed here:** `entity/Entity.getPortalCooldown()I  [const 300]` | 6 | 14 | JustEnoughResources, Thaumcraft, WailaHarvestability-mc, arcanearchives (+2) |
| `entity/player/EntityPlayer.getDefaultEyeHeight()F  [const 1.62]` | 6 | 8 | Animus, Arcane Essentials, Bookshelf, Earthworks (+2) |
| `entity/EntityLivingBase.canBeHitWithPotion()Z  [const 1]` | 6 | 7 | BiomeTweaker, CreativeCore, SimilsaxTranstructors, TamModized (+2) |
| `entity/player/InventoryPlayer.getHotbarSize()I  [const 9]` | 5 | 10 | BNBGamingCore, EnchantmentDescriptions, QualityTools, TBone (+1) |
| **fixed here:** `item/ItemStack.areCapsCompatible(Litem/ItemStack;)Z  [const 1]` | 5 | 9 | CraftingTweaks, arcaneworld, architecturecraft, mystgears (+1) |
| `item/Item.getShareTag()Z  [const 1]` | 4 | 8 | FTBBackups, SoundFilters, Thaumcraft, aether |
| `entity/Entity.isImmuneToExplosions()Z  [const 0]` | 4 | 5 | BloodMagic, TBone, TFSpellPack, randomportals |
| **fixed here:** `net/minecraftforge/event/ForgeEventFactory.onHoeUse(...)I  [const 0]` | 4 | 4 | JustEnoughResources, blockcraftery, mystgears, mysticallib |
| **fixed here:** `entity/Entity.replaceItemInInventory(ILitem/ItemStack;)Z  [const 0]` | 3 | 9 | Earthworks, ElectroblobsWizardry, togetherforever |
| `world/World.checkLightFor(Lworld/EnumSkyBlock;Lutil/math/BlockPos;)Z  [const 1]` | 3 | 8 | EnchantmentDescriptions, TamModized, rusticwitcraft |
| `entity/Entity.canExplosionDestroyBlock(...)Z  [const 1]` | 3 | 5 | BloodMagic, TBone, randomportals |
| `entity/EntityLivingBase.isPlayer()Z  [const 0]` | 3 | 5 | TamModized, ThaumicJEI, tombstone |
| **fixed here:** `entity/Entity.getMaxInPortalTime()I  [const 1]` | 3 | 4 | arcanearchives, blockcraftery, randompatches |
| `entity/EntityLiving.getRenderSizeModifier()F  [const 1]` | 2 | 4 | Animus, CustomMainMenu-MC |
| `world/chunk/Chunk.isEmpty()Z  [const 0]` | 2 | 4 | MetalChests, NaturalPledge-r |
| `net/minecraftforge/common/ForgeVersion.getVersion()Ljava/lang/String;  [const 14.23.5.2860]` | 2 | 2 | Cuisine, itemzoom |

#### Overrides the shim never calls from the modern game (`override-shim-only`, 91 symbols)

| Member | Jars | Sites | Example mods |
|---|---:|---:|---|
| `item/crafting/IRecipe.canFit(II)Z` | 25 | 111 | AuraControl, Bookshelf, CraftingTweaks, CreativeCore (+21) |
| `net/minecraftforge/fml/client/registry/IRenderFactory.createRenderFor(Lclient/renderer/entity/RenderManager;)Lclient/renderer/entity/Render;` | 18 | 83 | ArtemisLib, BiomeTweaker, Botania r, EnchantmentDescriptions (+14) |
| `item/Item.getArmorTexture(...)Ljava/lang/String;` | 14 | 38 | BiomeTweaker, Earthworks, ElectroblobsWizardry, EquipmentTooltips (+8) |
| `item/ItemBlock.canPlaceBlockOnSide(...)Z` | 13 | 16 | CTM-MC, DynamicTreesTC, LunatriusCore, MTLib (+9) |
| `block/Block.getSelectedBoundingBox(...)Lutil/math/AxisAlignedBB;` | 11 | 22 | Botania r, ElectroblobsWizardry, Neat, OpenComputers-MC (+7) |
| `world/IBlockAccess.getBiome(Lutil/math/BlockPos;)Lworld/biome/Biome;` | 9 | 16 | Bookshelf, Botania r, ChestTransporter, CraftingTweaks (+5) |
| `command/ICommand.isUsernameIndex([Ljava/lang/String;I)Z` | 8 | 20 | BNBGamingCore, BetterBuildersWands, LittleTiles, Thaumcraft (+4) |
| `command/CommandBase.isUsernameIndex([Ljava/lang/String;I)Z` | 8 | 18 | Animus, Controlling, FTBBackups, FTBLib (+4) |
| `client/particle/IParticleFactory.createParticle(ILworld/World;DDDDDD[I)Lclient/particle/Particle;` | 6 | 13 | EquipmentTooltips, JustEnoughResources, KleeSlabs, MetalChests (+2) |
| `util/datafix/IFixableData.fixTagCompound(Lnbt/NBTTagCompound;)Lnbt/NBTTagCompound;` | 5 | 7 | Mantle, arcaneworld, togetherforever, tombstone (+1) |
| `world/WorldProvider.getDimensionType()Lworld/DimensionType;` | 4 | 8 | BetterBuildersWands, CustomMainMenu-MC, Inspirations, wings |
| `block/Block.hasCustomBreakingProgress(Lblock/state/IBlockState;)Z` | 4 | 5 | LunatriusCore, Mantle, base, colytra |
| `world/Teleporter.placeInPortal(Lentity/Entity;F)V` | 4 | 5 | PortalGun, arcanearchives, dynamictreesTheAether, vaultopic |
| `client/renderer/entity/Render.doRenderShadowAndFire(Lentity/Entity;DDDFF)V` | 4 | 4 | ElectroblobsWizardry, QualityTools, mystgears, mysticallib |
| `command/ICommandSender.getName()Ljava/lang/String;` | 4 | 4 | QualityTools, Rustic Thaumaturgy, autonetworklib, iChunUtil |
| `net/minecraftforge/fml/common/eventhandler/Event.isCancelable()Z` | 3 | 9 | AutoRegLib, ResourceReloader, aether |
| `world/IWorldEventListener.broadcastSound(ILutil/math/BlockPos;I)V` | 3 | 4 | ChestTransporter, DimensionalDoors, Guidebook |
| `world/IWorldEventListener.notifyBlockUpdate(...)V` | 3 | 4 | ChestTransporter, DimensionalDoors, Guidebook |
| `inventory/Slot.isHere(Linventory/IInventory;I)Z` | 3 | 3 | MTLib, aether, arcaneworld |
| `net/minecraftforge/common/capabilities/Capability$IStorage.readNBT(...)V` | 3 | 3 | NaturalPledge-r, incontrol, voidislandcontrol |
| `command/ICommandSender.getDisplayName()Lutil/text/ITextComponent;` | 3 | 3 | Rustic Thaumaturgy, arcanearchives, iChunUtil |
| `command/ICommandSender.getServer()Lserver/MinecraftServer;` | 3 | 3 | Rustic Thaumaturgy, autonetworklib, iChunUtil |
| `entity/Entity.getRenderBoundingBox()Lutil/math/AxisAlignedBB;` | 2 | 13 | ThaumicJEI, moreoverlays |
| `net/minecraftforge/fml/client/GuiScrollingList.drawBackground()V` | 2 | 4 | librikka, spawntabletweaker |
| `net/minecraftforge/fml/client/GuiScrollingList.drawSlot(IIIILclient/renderer/Tessellator;)V` | 2 | 4 | librikka, spawntabletweaker |

#### Reflection on members the layer does not have (`reflection-unresolved`, 28 symbols)

| Member | Jars | Sites | Example mods |
|---|---:|---:|---|
| `client/settings/GameSettings.soundLevels [field]` | 2 | 2 | Earthworks, ElectroblobsWizardry |
| `entity/EntityLivingBase.prevBlockpos [field]` | 2 | 2 | Earthworks, ElectroblobsWizardry |
| `client/gui/GuiScreen.clickedLinkURI [field]` | 2 | 2 | Guide-API, aether |
| `client/resources/LanguageManager.currentLanguage [field]` | 2 | 2 | Guide-API, aether |
| `client/multiplayer/PlayerControllerMP.currentPlayerItem|currentPlayerItem [field]` | 1 | 2 | PortalGun |
| `network/NetHandlerPlayServer.chatSpamThresholdCount [field]` | 1 | 2 | QualityTools |
| `client/renderer/BlockModelRenderer.vertexColorMultiplier|vertexColorMultiplier [field]` | 1 | 1 | CraftingTweaks |
| `client/renderer/BufferBuilder.quadSpritesPrev|quadSpritesPrev [field]` | 1 | 1 | CraftingTweaks |
| `client/renderer/BufferBuilder.quadSprites|quadSprites [field]` | 1 | 1 | CraftingTweaks |
| `client/renderer/RenderGlobal.postRenderDamagedBlocks|postRenderDamagedBlocks [method]` | 1 | 1 | DimensionalDoors |
| `client/renderer/RenderGlobal.preRenderDamagedBlocks|preRenderDamagedBlocks [method]` | 1 | 1 | DimensionalDoors |
| `entity/monster/EntityZombie.getSkullDrop|getSkullDrop [method]` | 1 | 1 | EnchantmentDescriptions |
| `entity/player/EntityPlayer.flyToggleTimer|flyToggleTimer [field]` | 1 | 1 | EnchantmentDescriptions |
| `net/minecraftforge/common/ForgeHooks.seed [field]` | 1 | 1 | Inspirations |
| `block/state/BlockStateBase.getBlockId|getBlockId [method]` | 1 | 1 | KleeSlabs |
| `client/multiplayer/PlayerControllerMP.syncCurrentPlayItem|syncCurrentPlayItem [method]` | 1 | 1 | KleeSlabs |
| `client/renderer/BufferBuilder.blockLayerManager [field]` | 1 | 1 | KleeSlabs |
| `entity/EntityAreaEffectCloud.potion|potion [field]` | 1 | 1 | NaturalPledge-r |
| `client/multiplayer/WorldClient.entityList|entityList|J [field]` | 1 | 1 | NaturesAura |
| `client/gui/GuiButton.selected [field]` | 1 | 1 | QualityTools |
| `network/NetHandlerPlayServer.floating|floating|B [field]` | 1 | 1 | ThaumicJEI |
| `network/NetHandlerPlayServer.vehicleFloatingTickCount|vehicleFloatingTickCount|E [field]` | 1 | 1 | ThaumicJEI |
| `network/NetHandlerPlayServer.vehicleFloating|vehicleFloating|D [field]` | 1 | 1 | ThaumicJEI |
| `client/Minecraft.toastGui|toastGui [field]` | 1 | 1 | WailaHarvestability-mc |
| `entity/item/EntityItem.skipPhysicRenderer [field]` | 1 | 1 | architecturecraft |
| `client/settings/KeyBinding.unpressKey|unpressKey [method]` | 1 | 1 | botaniatweaks |
| `world/end/DragonFightManager.bossInfo|bossInfo [field]` | 1 | 1 | dynamictreesTheAether |
| `potion/PotionEffect.isSplashPotion [field]` | 1 | 1 | taiga |

#### Reflection on virtual fields (`reflection-phantom-field`, 30 symbols)

| Member | Jars | Sites | Example mods |
|---|---:|---:|---|
| `entity/item/EntityFallingBlock.fallTile [field]` | 2 | 2 | Earthworks, ElectroblobsWizardry |
| `util/FoodStats.foodTimer [field]` | 2 | 2 | Earthworks, ElectroblobsWizardry |
| `client/multiplayer/ClientAdvancementManager.advancementToProgress [field]` | 2 | 2 | Guide-API, aether |
| `entity/EntityLivingBase.isJumping|isJumping [field]` | 2 | 2 | base, blockcraftery |
| `entity/player/EntityPlayerMP.invulnerableDimensionChange|invulnerableDimensionChange [field]` | 1 | 3 | JustEnoughResources |
| `entity/EntityLivingBase.ticksSinceLastSwing [field]` | 1 | 3 | QualityTools |
| `entity/Entity.lastPortalPos|lastPortalPos [field]` | 1 | 2 | PortalGun |
| `entity/Entity.isImmuneToFire [field]` | 1 | 1 | Animus |
| `util/FoodStats.foodExhaustionLevel|foodExhaustionLevel|c [field]` | 1 | 1 | AoV |
| `client/Minecraft.modelManager|modelManager [field]` | 1 | 1 | CraftingTweaks |
| `entity/item/EntityFireworkRocket.lifetime|lifetime [field]` | 1 | 1 | EnchantmentDescriptions |
| `client/Minecraft.leftClickCounter|leftClickCounter [field]` | 1 | 1 | KleeSlabs |
| `client/multiplayer/PlayerControllerMP.blockHitDelay|blockHitDelay [field]` | 1 | 1 | KleeSlabs |
| `entity/player/EntityPlayer.sleepTimer|sleepTimer [field]` | 1 | 1 | KleeSlabs |
| `entity/item/EntityItem.age|age [field]` | 1 | 1 | NaturalPledge-r |

### Synthesized stubs (link, do nothing), referenced by 2+ mods

| Symbol | Mods | Example mods |
|---|---:|---|
| `realms.RealmsBridge.<init>()V` | 3 | Custom Main Menu, The Aether, The Betweenlands |
| `realms.RealmsBridge.switchToRealms(Lclient.gui.GuiScreen;)V` | 3 | Custom Main Menu, The Aether, The Betweenlands |
| `client.renderer.RenderGlobal.lastViewEntityYaw:D` | 2 | PortalGun, iChunUtil |
| `client.renderer.RenderGlobal.viewFrustum:Lclient.renderer.ViewFrustum;` | 2 | Inspirations, iChunUtil |
| `client.settings.GameSettings.chatLinks:Z` | 2 | Arcane Archives, Guidebook |
| `baubles.common.network.PacketHandler.INSTANCE:Lnet.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;` | 2 | Arcane Archives, Botania |
| `baubles.common.network.PacketSync.<init>(...)V` | 2 | Arcane Archives, Botania |
| `realms.RealmsBridge.getNotificationScreen(Lclient.gui.GuiScreen;)Lclient.gui.GuiScreenRealmsProxy;` | 2 | The Aether, The Betweenlands |
| `util.MovementInputFromOptions.<init>(Lclient.settings.GameSettings;)V` | 2 | Chisel, Wizardry |
| `net.minecraftforge.fml.client.FMLConfigGuiFactory.<init>()V` | 2 | Chisels & Bits, Login Shield |

308 more symbols are used by one mod each.
