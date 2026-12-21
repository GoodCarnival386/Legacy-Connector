// QuantumFlux (1.12.2, #695): the Netherbane ritual. A player in the Nether tosses a diamond sword named "Netherbane": the mod's ItemTossEvent
// handler cancels the toss and spawns its own EntityItem subclass (EntityItemNetherbane: fire-immune, a step machine in onUpdate that
// summons lightning and seven named skeletons, then turns the stack into the Netherbane). Lines start with NBANE; they list what stands near
// the player every 100 ticks after the toss.
//   cat tools/dev/server-scripts/lib.js tools/dev/server-scripts/quantumflux-netherbane-1122.js > run.js
//   ./gradlew runServerSubTest -PautostopTicks=1200 -PserverTickScriptFrom=100 -PserverTickScript=<abs path of run.js>   (QuantumFlux in mods/1.12.2)
var NB_Registries = Java.type("net.minecraft.core.registries.Registries");
var NB_RK = Java.type("net.minecraft.resources.ResourceKey");
var NB_RL = Java.type("net.minecraft.resources.ResourceLocation");
var NB_BIR = Java.type("net.minecraft.core.registries.BuiltInRegistries");
function nbOut(s) { log.info("NBANE: " + s); }
if (typeof nbPlayer === "undefined") { nbPlayer = null; nbT0 = -1; }
function nbRun(label, fn) { try { fn(); } catch (e) { nbOut(label + " threw " + e); } }
if (tick == 20) nbRun("toss", function () {
  var nether = server.getLevel(NB_RK.create(NB_Registries.DIMENSION, NB_RL.parse("minecraft:the_nether")));
  nbPlayer = realPlayer("nbwatch");
  nether.getChunk(0, 0);
  nbPlayer.teleportTo(nether, 8.5, 70, 8.5, 0.0, 0.0);
  nbPlayer.setGameMode(Java.type("net.minecraft.world.level.GameType").CREATIVE);
  nbOut("player in " + nbPlayer.level().dimension().location() + " at " + nbPlayer.blockPosition());
});
if (tick == 60 && nbPlayer != null) nbRun("toss", function () {
  var Items = Java.type("net.minecraft.world.item.Items");
  var stack = new (Java.type("net.minecraft.world.item.ItemStack"))(Items.DIAMOND_SWORD);
  stack.set(Java.type("net.minecraft.core.component.DataComponents").CUSTOM_NAME, Java.type("net.minecraft.network.chat.Component").literal("Netherbane"));
  nbT0 = tick;
  var item = nbPlayer.drop(stack, true, true);
  nbOut("drop returned " + item);
});
function nbLegacy(e) {
  try {
    var w = Java.type("org.kylepitcock.legacyconnector.v1_12_2.bridge.EntityBridge1122").wrap(e);
    return w.getClass().getName() + " item=" + w.getItem() + " dead=" + w.isDead + " age=" + w.age;
  } catch (x) { return "unreadable " + x; }
}
if (nbT0 > 0 && (tick - nbT0) % 100 == 0 && tick - nbT0 <= 900) nbRun("census", function () {
  var lvl = nbPlayer.level(), p = nbPlayer.blockPosition();
  var box = new (Java.type("net.minecraft.world.phys.AABB"))(p.getX() - 40, 0, p.getZ() - 40, p.getX() + 40, 255, p.getZ() + 40);
  var counts = {};
  lvl.getAllEntities().forEach(function (e) {
    if (!box.contains(e.getX(), e.getY(), e.getZ())) return;
    var id = "" + NB_BIR.ENTITY_TYPE.getKey(e.getType()) + (e instanceof Java.type("net.minecraft.world.entity.item.ItemEntity") ? "[" + e.getItem() + " class=" + e.getClass().getSimpleName() + " legacy=" + nbLegacy(e) + "]" : "");
    counts[id] = (counts[id] || 0) + 1;
  });
  nbOut("tick +" + (tick - nbT0) + ": " + JSON.stringify(counts));
});
