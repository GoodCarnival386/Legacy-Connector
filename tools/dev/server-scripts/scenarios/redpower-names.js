// #312: RedPower 2.0pr5b2 (1.2.5): names and creative-tab entries of flax and the batteries. Jars in run-subtest/mods/1.2.5.
if (tick == 15) {
  var R = Java.type("net.minecraft.core.registries.BuiltInRegistries");
  var Ctx = Java.type("net.minecraft.world.item.Item$TooltipContext");
  var IS = Java.type("net.minecraft.world.item.ItemStack");
  var seen = {}, ns = {};
  R.ITEM.keySet().forEach(function (k) {
    var s = "" + k, n = k.getNamespace(); ns[n] = (ns[n] || 0) + 1;
    var it = R.ITEM.get(k), nm = "" + new IS(it).getHoverName().getString();
    if (/flax|batter|seed/i.test(s + " " + nm) && n != "minecraft") log.info("RP item " + s + " -> '" + nm + "'");
  });
  var o = []; for (var n in ns) o.push(n + "=" + ns[n]); log.info("RP namespaces " + o.join(" "));
  var tabs = R.CREATIVE_MODE_TAB, cnt = {};
  tabs.forEach(function (t) {
    try {
      var items = t.getDisplayItems();
      for (var i = 0; i < items.size(); i++) {
        var st = items.get(i), nm = "" + st.getHoverName().getString(), key = "" + R.ITEM.getKey(st.getItem());
        if (/batter|flax/i.test(nm)) log.info("RP tab " + t.getDisplayName().getString() + " lists " + key + " '" + nm + "' " + st.getComponentsPatch());
      }
    } catch (e) { log.info("RP tab " + e); }
  });
}
