# Worker notes: audit packages P5 (dimension/provider hooks) and P6 (fluid tank interfaces), 2026-12-13

Gate green (compile, index, check). No server run, no audit rerun (usage cut-off; not verified in a game or on a server).

P5
- Teleporter 1.7.10: base placeInPortal now runs 1.7.10's flow (placeInExistingPortal, else makePortal + placeInExistingPortal; not in dim 1), so subclasses that override only the two hooks work. 1.12.2 base already did.
- removeStalePortalLocations: WorldServer.mcc$rememberTeleporter (Forge customTeleporters, bounded 64) + `DimensionHooks1710/1122` tick every 20 ticks over the world's and custom teleporters.
- canRespawnHere / getRespawnDimension: NeoForge `PlayerRespawnPositionEvent` (only when no valid bed): same level when the provider allows, else getRespawnDimension (overworld = native). Dimension type `bed_works` = provider.canRespawnHere (bed explodes natively). 1.7.10 shim default fixed (true except Nether/End).
- findClosestStructure: World.findClosestStructure asks a mod chunk provider that overrides it (ClassValue check), else the modern locator (`mcc$locateStructure`); ChunkProviderServer forwards. /locate stays native (modern structures only).
- recreateStructures 1.7.10: ChunkEvent.Load of non-new chunks queued, drained 8/tick on the server thread under the provider's generation monitor, only when the provider overrides it. 1.12.2: not done (lane replay exists; load-from-disk hook left).
P6
- 1.7.10 IFluidHandler adapter already honours canFill/canDrain/tank info; 1.6.4 ITankContainer already adapted (Liquids164). 1.12.2: isFluidValid also needs IFluidTankProperties.canFill().
- Remaining tank-object members (getFluidAmount, getInfo, ILiquidTank, index fill/drain, canDrain) allowlisted with reasons.
