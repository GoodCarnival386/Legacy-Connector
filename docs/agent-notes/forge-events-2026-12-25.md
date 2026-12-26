# Forge events nobody posts (2026-12-25)

Every event class of Forge 1.13.2 to 1.20.1 that a handler of a local test jar names, taken through the rename tables, against every class NeoForge
21.1.268 or the layer constructs. "Forge" is the original jar: which class constructs the event, and whether a patched game class calls it.

## Posted now

| Event | Versions | Heard by | Forge posted it | Now |
| --- | --- | --- | --- | --- |
| `FMLModIdMappingEvent`, `RegistryEvent.IdMappingEvent`, `IdMappingEvent` | 1.13.2 to 1.20.1 | Thermal, Botania, Tropicraft, Futurepack, SuperMartijn642's Core Lib | after a world's or a server's ids were loaded, and when a client goes back to its own | `IdMappings1201` |
| `ClientPlayerChangeGameModeEvent` | 1.16.5, 1.17.1 | Draconic Evolution | the client's player list entry gets another mode | renamed to `ClientPlayerChangeGameTypeEvent` |
| `PlayerDropsEvent` | 1.13.2 | Curios, Corail Tombstone | a dead player's drops, without `keepInventory` | `PlayerDrops1132` |
| `PlayerNegotiationEvent` | 1.18.2 to 1.20.1 | Xiaoxiang Cultivation | first login tick of a connection | `Negotiation1201` |
| painting registry event | 1.14.4 to 1.18.2 | several | registry events | `Paintings1182` |

None of the first four has been seen in a game yet.

## Nothing to post

| Event | Why |
| --- | --- |
| `FMLFingerprintViolationEvent` | no class of Forge 25, 28, 31 or 36 constructs it |
| `ConfigChangedEvent` (1.13.2, 1.14.4) | Forge 25 and 28 construct it nowhere |
| `EntityEvent.CanUpdate` (1.16.5) | only `ForgeEventFactory.canEntityUpdate` does, and no patched class has called it since Forge 28 (Forge 25's `World` did; no 1.13.2 test jar listens) |
| `BlockEvent.PlaceEvent` (HammerLib 1.13.2), `EntityInteractEvent` (InstaRestock) | not classes of the Forge of that version |
| `GuiScreenEvent.ActionPerformedEvent` | not constructed since 1.13 |
| `PotionShiftEvent` | the game no longer moves the screen for effects |
| `ServerChatEvent.Preview` | chat preview is gone from the game |
| `HarvestDropsEvent` (1.14.4, 1.15.2), `GetCollisionBoxesEvent`, `PlayerEvent.Visibility`, `NetworkEvent.ChannelRegistrationChangeEvent` | decided earlier, see the wiki pages of 1.15.2 and 1.16.5 |

Seen in passing: when a client takes a server's ids NeoForge posts no event at all, and listeners of its `IdMappingEvent` in the 1.7.10 bridge
(`EventBridge1710`, its id cache) and in the Fabric remap callback (`FabricRegistryEvents`) wait for one.
