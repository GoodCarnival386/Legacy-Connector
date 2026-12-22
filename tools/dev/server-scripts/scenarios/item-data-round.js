// The other item data old mods keep in a stack's tag (name, lore, colour, books, repair cost, unbreakable, attribute modifiers, potion effects,
// heads, fireworks) between a legacy mod's tag and the game: the mod writes it, the game reads and changes it (its own anvil renames), the mod writes
// another key, the server saves and loads, the mod reads and removes it. No mod needed; enchantments have their own script (enchantments-round.js).
//   rm -rf run-subtest/world; LIBS=lib tools/dev/run-server-script.sh item-data-round 200 100   (first run: the round, stacks go in chests)
//   LIBS=lib tools/dev/run-server-script.sh item-data-round 200 100                             (second run, same world: read back, then removed)
// Every line is "OK ..." or "BAD ...".
var S7 = "legacyconnector.v1_7_10.net.minecraft.", S12 = "legacyconnector.v1_12_2.net.minecraft.", X12 = "org.kylepitcock.legacyconnector.v1_12_2.bridge.Stacks1122";
var DC = T("net.minecraft.core.component.DataComponents"), TP = T("net.minecraft.nbt.TagParser");
var AT = {"1.7.10": bp(4, 200, 6), "1.12.2": bp(8, 200, 6)};
var MOD = "{UUIDMost:1L,UUIDLeast:2L,Name:\"Weapon modifier\",Amount:5.0d,Operation:0,AttributeName:\"generic.attackDamage\"}";
// a whole profile: the game looks one with only a name up online
var HEAD = "{SkullOwner:{Id:\"00000000-0000-0001-0000-000000000002\",Name:\"Someone\",Properties:{textures:[{Value:\"e30=\"}]}}}";
var out = "";
function check(what, got, want) { out += (String(got) === String(want) ? "OK " : "BAD ") + what + ": " + got + (String(got) === String(want) ? "" : ", expected " + want) + "\n"; }
var V = {
  "1.7.10": {
    make: function (item, damage) { return new (T(S7 + "item.ItemStack"))(T(S7 + "init.Items")[item], 1, damage); },
    wrap: function (m) { return T(S7 + "item.ItemStack").mcc$wrap(m); },
    modern: function (l) { return l.mcc$modern(); },
    setTag: function (l, snbt) { l.setTagCompound(new (T(S7 + "nbt.NBTTagCompound"))(TP.parseTag(snbt))); },
    tag: function (l) { var t = l.getTagCompound(); return t === null ? "null" : t.mcc$modern(); },
    flush: function () {},
    damage: function (l) { return l.getItemDamage(); },
    // item, damage, the mod's tag, what the game must hold
    rows: [
      ["diamond_sword", 5, "{Unbreakable:1b,RepairCost:3,AttributeModifiers:[" + MOD + "],display:{Name:\"\u00a7cBlade\",Lore:[\"one\",\"two\"]}}", function (m) {
        return [m.getHoverName().getString(), m.get(DC.LORE).lines().size(), m.get(DC.REPAIR_COST), m.has(DC.UNBREAKABLE), m.get(DC.ATTRIBUTE_MODIFIERS).modifiers().size(), m.getDamageValue()].join(" ");
      }, "\u00a7cBlade 2 3 true 2 5"],
      ["leather_chestplate", 0, "{display:{color:1122867}}", function (m) { return m.get(DC.DYED_COLOR).rgb(); }, "1122867"],
      ["written_book", 0, "{title:\"T\",author:\"A\",pages:[\"p1\",\"p2\"]}", function (m) {
        var b = m.get(DC.WRITTEN_BOOK_CONTENT); return [b.title().raw(), b.author(), b.pages().size(), b.pages().get(1).raw().getString()].join(" ");
      }, "T A 2 p2"],
      ["writable_book", 0, "{pages:[\"q1\"]}", function (m) { return m.get(DC.WRITABLE_BOOK_CONTENT).pages().get(0).raw(); }, "q1"],
      ["potionitem", 0, "{CustomPotionEffects:[{Id:1b,Amplifier:2b,Duration:300,Ambient:0b}]}", function (m) {
        var e = m.get(DC.POTION_CONTENTS).customEffects().get(0); return e.getEffect().unwrapKey().get().location() + " " + e.getAmplifier() + " " + e.getDuration();
      }, "minecraft:speed 2 300"],
      ["skull", 3, HEAD, function (m) { return m.get(DC.PROFILE).name().get(); }, "Someone"],
      ["fireworks", 0, "{Fireworks:{Flight:2b,Explosions:[{Type:1b,Colors:[I;255]}]}}", function (m) {
        var f = m.get(DC.FIREWORKS); return f.flightDuration() + " " + f.explosions().size();
      }, "2 1"]
    ]
  },
  "1.12.2": {
    make: function (item, damage) { return new (T(S12 + "item.ItemStack"))(item === "CHEST" ? T(S12 + "item.Item").getItemFromBlock(T(S12 + "init.Blocks").CHEST) : T(S12 + "init.Items")[item], 1, damage); },
    wrap: function (m) { return T(X12).view(m); },
    modern: function (l) { return T(X12).toModern(l); },
    setTag: function (l, snbt) { l.setTagCompound(new (T(S12 + "nbt.NBTTagCompound"))(TP.parseTag(snbt))); },
    tag: function (l) { var t = l.getTagCompound(); return t === null ? "null" : t.mcc$modern(); },
    flush: function (l) { l.mcc$commit(); },
    damage: function (l) { return l.getItemDamage(); },
    rows: [
      ["DIAMOND_SWORD", 5, "{Unbreakable:1b,HideFlags:6,RepairCost:3,AttributeModifiers:[" + MOD + "],display:{Name:\"\u00a7cBlade\",LocName:\"a.b\",Lore:[\"one\",\"two\"]}}", function (m) {
        return [m.getHoverName().getString(), m.get(DC.LORE).lines().size(), m.get(DC.REPAIR_COST), m.get(DC.UNBREAKABLE).showInTooltip(), m.get(DC.ATTRIBUTE_MODIFIERS).modifiers().size(), m.getDamageValue()].join(" ");
      }, "Blade 2 3 false 1 5"],
      ["DIAMOND_PICKAXE", 0, "{CanDestroy:[\"minecraft:stone\"],CanPlaceOn:[\"minecraft:dirt\"]}", function (m) { return m.has(DC.CAN_BREAK) + " " + m.has(DC.CAN_PLACE_ON); }, "true true"],
      ["LEATHER_CHESTPLATE", 0, "{display:{color:1122867}}", function (m) { return m.get(DC.DYED_COLOR).rgb(); }, "1122867"],
      ["WRITABLE_BOOK", 0, "{pages:[\"q1\"]}", function (m) { return m.get(DC.WRITABLE_BOOK_CONTENT).pages().get(0).raw(); }, "q1"],
      ["POTIONITEM", 0, "{Potion:\"minecraft:long_swiftness\",CustomPotionColor:255,CustomPotionEffects:[{Id:19b,Amplifier:1b,Duration:40,Ambient:0b,ShowParticles:1b}]}", function (m) {
        var p = m.get(DC.POTION_CONTENTS); return p.potion().get().unwrapKey().get().location() + " " + p.customColor().get() + " " + p.customEffects().size();
      }, "minecraft:long_swiftness 255 1"],
      ["SKULL", 3, HEAD, function (m) { return m.get(DC.PROFILE).name().get(); }, "Someone"],
      ["FIREWORKS", 0, "{Fireworks:{Flight:2b,Explosions:[{Type:1b,Colors:[I;255]}]}}", function (m) {
        var f = m.get(DC.FIREWORKS); return f.flightDuration() + " " + f.explosions().size();
      }, "2 1"],
      ["CHEST", 0, "{BlockEntityTag:{Items:[{Slot:2b,id:\"minecraft:diamond\",Count:3b,Damage:0s}]}}", function (m) { return m.get(DC.CONTAINER).getStackInSlot(2).toString(); }, "3 minecraft:diamond"],
      ["SHIELD", 0, "{BlockEntityTag:{Base:14,Patterns:[{Pattern:\"cr\",Color:1}]}}", function (m) {
        return m.get(DC.BASE_COLOR) + " " + m.get(DC.BANNER_PATTERNS).layers().get(0).pattern().unwrapKey().get().location() + " " + m.get(DC.BANNER_PATTERNS).layers().get(0).color();
      }, "orange minecraft:cross red"]
    ]
  }
};
/** The same data, whatever the order of the keys. */
function same(what, l, v, snbt) { var want = TP.parseTag(snbt), got = v.tag(l); check(what, want.equals(got) ? "same" : got, "same"); }
function rename(sp, stack, name) {
  var menu = new (T("net.minecraft.world.inventory.AnvilMenu"))(1, sp.getInventory());
  menu.getSlot(0).set(stack);
  menu.setItemName(name);
  menu.createResult();
  return menu.getSlot(2).getItem().copy();
}
function round(version) {
  var v = V[version], sp = realPlayer("data" + version.replace(/\./g, "")), level = server.overworld();
  sp.getAbilities().instabuild = true;
  level.setBlockAndUpdate(AT[version], T("net.minecraft.world.level.block.Blocks").CHEST.defaultBlockState());
  var be = level.getBlockEntity(AT[version]);
  v.rows.forEach(function (row, i) {
    var l = v.make(row[0], row[1]), what = version + " " + row[0];
    v.setTag(l, row[2]); v.flush(l);
    var m = v.modern(l).copy();
    check(what + " in the game", row[3](m), row[4]);
    same(what + " read back", v.wrap(m), v, row[2]);
    // another key of the mod changes nothing
    var view = v.wrap(m);
    view.getTagCompound().setInteger("charge", 1); v.flush(view);
    check(what + " after another write", row[3](m), row[4]);
    be.setItem(i, m);
  });
  // the game's anvil renames what the mod named; the mod sees it and its next write keeps it
  var l = v.make(v.rows[0][0], 0); v.setTag(l, "{display:{Name:\"Old\",Lore:[\"mine\"]}}"); v.flush(l);
  var renamed = rename(sp, v.modern(l).copy(), "New"), view = v.wrap(renamed);
  check(version + " the mod reads the anvil's name", view.getDisplayName(), "New");
  view.getTagCompound().setInteger("charge", 1); v.flush(view);
  check(version + " the anvil's name after a write", renamed.getHoverName().getString() + " " + renamed.get(DC.LORE).lines().get(0).getString(), "New mine");
  be.setItem(20, renamed);
  be.setChanged();
}
function reload(version) {
  var v = V[version], be = server.overworld().getBlockEntity(AT[version]);
  v.rows.forEach(function (row, i) {
    var m = be.getItem(i), what = version + " loaded " + row[0], view = v.wrap(m);
    check(what, row[3](m), row[4]);
    check(what + " damage", v.damage(view), row[1]);
    view.getTagCompound().removeTag("charge"); v.flush(view);
    same(what + " read by the mod", view, v, row[2]);
    view.setTagCompound(null); v.flush(view);
    var plain = v.modern(v.make(row[0], row[1]));
    check(what + " without its tag", T("net.minecraft.world.item.ItemStack").isSameItemSameComponents(m, plain), true);
  });
  check(version + " loaded anvil name", v.wrap(be.getItem(20)).getDisplayName(), "New");
}
if (tick == 1) {
  server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "forceload add 0 0 15 15");
  var again = server.overworld().getBlockState(AT["1.7.10"]).is(T("net.minecraft.world.level.block.Blocks").CHEST);
  out += "PHASE " + (again ? "2 (loaded)" : "1 (round)") + "\n";
  Object.keys(V).forEach(function (version) {
    var ran = P(version, function () { if (again) reload(version); else round(version); });
    out += ran;
  });
}
out === "" ? null : out;
