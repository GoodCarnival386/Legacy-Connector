// Shared steps of the scenarios techguns1122-*: what the player of Techguns (1.12.2) carries, shoots and hears, asked of the mod's own classes.
// Loaded after real1122.js (R), with: js load(String(mc.gameDirectory.toPath().resolve("../../tools/dev/verify/scenarios/techguns1122.js")...
var T = (function () {
    var L = "legacyconnector.v1_12_2.";
    var S = Java.type(L + "net.minecraft.item.ItemStack"), Hand = Java.type(L + "net.minecraft.util.EnumHand");
    var Bridge = Java.type("org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122");
    var Stacks = Java.type("org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122");
    var Caps = { energy: "Capabilities$EnergyStorage", items: "Capabilities$ItemHandler", fluid: "Capabilities$FluidHandler" };
    function cap(kind, level, x, y, z) {
        var C = Java.type("net.neoforged.neoforge.capabilities." + Caps[kind]);
        return level.getCapability(C.BLOCK, new R.BP(x | 0, y | 0, z | 0), null);
    }
    function w(p) { return Bridge.wrap(p); }
    function guns(name) { return R.type("techguns.TGuns")[name]; }
    function item(name) { return R.type("techguns.TGItems")[name]; }
    function armor(name) { return R.type("techguns.TGArmors")[name]; }
    /** A legacy stack of a static field of TGItems (an ItemStack there), n of it. */
    function stack(name, n) { var s = item(name).copy(); s.setCount(n || 1); return s; }
    function modern(s) { return Stacks.toModern(s); }
    /** Puts the modern form of a legacy stack into the player's inventory, as /give would. */
    function give(p, s) { var m = modern(s); var n = m.getCount(); var ok = p.getInventory().add(m); return (ok ? "gave " : "not added ") + n + " " + R.id(modern(s)); }
    function gunStack(p) { return w(p).getHeldItemMainhand(); }
    function ammo(p) { var s = gunStack(p); return s.isEmpty() || !s.getItem().getCurrentAmmo ? -1 : s.getItem().getCurrentAmmo(s); }
    /** Leaves the held gun this many rounds. */
    function setAmmo(p, n) { var s = gunStack(p), g = s.getItem(); g.useAmmo(s, g.getCurrentAmmo(s) - n); return g.getCurrentAmmo(s); }
    /** How many of a legacy stack's item the player carries: the inventory (armour and off hand too) and the mod's own slots. */
    function count(p, s) {
        var m = modern(s), inv = p.getInventory(), n = 0;
        for (var i = 0; i < inv.getContainerSize(); i++) { var t = inv.getItem(i); if (!t.isEmpty() && t.getItem() === m.getItem()) n += t.getCount(); }
        var props = R.type("techguns.capabilities.TGExtendedPlayer").get(w(p)), own = props.tg_inventory.inventory;
        for (var j = 0; j < own.size(); j++) { var u = own.get(j); if (!u.isEmpty() && u.getItem() === s.getItem() && u.getItemDamage() === s.getItemDamage()) n += u.getCount(); }
        return n;
    }
    /** The ammo items a held gun loads, as the mod names them, and how many the player carries of the first. */
    function reloadItem(p) { var s = gunStack(p); return s.getItem().getReloadItem(s)[0]; }
    function giveAmmo(p, n) { var s = reloadItem(p).copy(); s.setCount(n); return give(p, s); }
    function spare(p) { return count(p, reloadItem(p)); }
    function mobs(p, test) {
        var out = [], it = p.serverLevel().getAllEntities().iterator();
        while (it.hasNext()) { var e = it.next(); if (test(e)) out.push(e); }
        return out;
    }
    function tagged(p, tag) { return mobs(p, function (e) { return e.getTags().contains(tag) && e.isAlive(); }); }
    function health(p, tag) { var m = tagged(p, tag); return m.length ? Number(m[0].getHealth()).toFixed(1) : "dead"; }
    /** Experience the player has plus the orbs lying or flying: above 0 only when a kill counted as the player's. */
    function experience(p) {
        var n = p.totalExperience;
        mobs(p, function (e) { return String(e.getType().getDescriptionId()) === "entity.minecraft.experience_orb"; }).forEach(function (o) { n += o.getValue(); });
        return n;
    }
    /** The registry name of an entity. */
    function kind(e) { return String(Java.type("net.minecraft.core.registries.BuiltInRegistries").ENTITY_TYPE.getKey(e.getType())); }
    function entities(p, re) {
        var all = {};
        mobs(p, function (e) { return e.isAlive() && new RegExp(re, "i").test(kind(e)); }).forEach(function (e) { all[kind(e)] = (all[kind(e)] || 0) + 1; });
        return Object.keys(all).sort().map(function (k) { return k + "=" + all[k]; }).join(",");
    }
    var heard = null;
    /** Collects the ids of the sounds the client is asked to play from now on. */
    function listen() {
        if (heard) { heard.clear(); return "listening"; }
        heard = new (Java.type("java.util.concurrent.CopyOnWriteArrayList"))();
        var Event = Java.type("net.neoforged.neoforge.client.event.sound.PlaySoundEvent");
        var Priority = Java.type("net.neoforged.bus.api.EventPriority"), Consumer = Java.type("java.util.function.Consumer");
        Java.type("net.neoforged.neoforge.common.NeoForge").EVENT_BUS.addListener(Priority.NORMAL, false, Event.class, new Consumer({ accept: function (e) {
            var s = e.getOriginalSound();
            if (s != null && String(s.getLocation()).indexOf("techguns") === 0) heard.add(String(s.getLocation()));
        } }));
        return "listening";
    }
    /** "yes" when a sound whose id holds the text was asked for, and its file is known to the game. */
    function sound(text) {
        for (var i = 0; heard && i < heard.size(); i++) {
            var id = String(heard.get(i));
            if (id.indexOf(text) >= 0) {
                var known = mc.getSoundManager().getSoundEvent(Java.type("net.minecraft.resources.ResourceLocation").parse(id));
                return known ? "yes " + id : "unknown " + id;
            }
        }
        return "no " + text + " in " + heard;
    }
    function clientPlayer() { return R.type("techguns.client.ClientProxy").get().getPlayerClient(); }
    function zoom() { return Number(R.type("techguns.client.ClientProxy").get().player_zoom).toFixed(2) + " fov " + Number(mc.player.getFieldOfViewModifier()).toFixed(2); }
    /** The age in ms of the last muzzle flash and recoil of the player's main hand ("none" when there never was one). */
    function flash() {
        var V = R.type("techguns.client.ShooterValues"), now = Java.type("java.lang.System").currentTimeMillis();
        var f = V.getMuzzleFlashTime(clientPlayer(), false), r = V.getRecoiltime(clientPlayer(), false);
        return "flash " + (f > 0 ? (now - f < 5000 ? "recent" : "old") : "none") + " recoil " + (r > 0 ? (now - r < 5000 ? "recent" : "old") : "none");
    }
    return { S: S, Hand: Hand, cap: cap, wrap: w, guns: guns, item: item, armor: armor, stack: stack, modern: modern, give: give, gunStack: gunStack,
        ammo: ammo, setAmmo: setAmmo, count: count, reloadItem: reloadItem, giveAmmo: giveAmmo, spare: spare, mobs: mobs, tagged: tagged, health: health,
        experience: experience, kind: kind, entities: entities, listen: listen, sound: sound, zoom: zoom, flash: flash, clientPlayer: clientPlayer };
})();
// machines and mobs: what a block offers to pipes and wires (NeoForge capabilities), and what stands around the player
(function () {
    /** Puts a modern stack into a machine as a pipe would; answers what did not fit. */
    T.insert = function (p, x, y, z, st) {
        var h = T.cap("items", p.serverLevel(), x, y, z);
        if (h == null) return "no item handler";
        for (var i = 0; i < h.getSlots() && !st.isEmpty(); i++) st = h.insertItem(i, st, false);
        return "left " + st.getCount();
    };
    /** Offers a machine this much energy, as a cable would; answers what it took. */
    T.power = function (p, x, y, z, fe) {
        var h = T.cap("energy", p.serverLevel(), x, y, z);
        return h == null ? "no energy storage" : "took " + h.receiveEnergy(fe | 0, false);
    };
    T.energy = function (p, x, y, z) { var h = T.cap("energy", p.serverLevel(), x, y, z); return h == null ? -1 : h.getEnergyStored(); };
    /** "slot:id*count" of every filled slot a pipe sees. */
    T.slots = function (p, x, y, z) {
        var h = T.cap("items", p.serverLevel(), x, y, z), out = [];
        if (h == null) return "no item handler";
        for (var i = 0; i < h.getSlots(); i++) { var s = h.getStackInSlot(i); if (!s.isEmpty()) out.push(i + ":" + R.id(s) + "*" + s.getCount()); }
        return out.join(" ");
    };
    /** How many of a legacy stack's item the machine holds. */
    T.holds = function (p, x, y, z, legacy) {
        var h = T.cap("items", p.serverLevel(), x, y, z), m = T.modern(legacy), n = 0;
        for (var i = 0; h != null && i < h.getSlots(); i++) { var s = h.getStackInSlot(i); if (!s.isEmpty() && s.getItem() === m.getItem()) n += s.getCount(); }
        return n;
    };
    T.vanilla = function (id, n) {
        var IS = Java.type("net.minecraft.world.item.ItemStack"), Items = Java.type("net.minecraft.world.item.Items");
        return new IS(Items[id], n);
    };
    T.water = function (p, x, y, z, mb) {
        var h = T.cap("fluid", p.serverLevel(), x, y, z);
        if (h == null) return "no fluid handler";
        var FS = Java.type("net.neoforged.neoforge.fluids.FluidStack"), Fluids = Java.type("net.minecraft.world.level.material.Fluids");
        var Action = Java.type("net.neoforged.neoforge.fluids.capability.IFluidHandler$FluidAction");
        return "filled " + h.fill(new FS(Fluids.WATER, mb | 0), Action.EXECUTE);
    };
    /** Presses the button of the open legacy screen that has this id. */
    T.button = function (id) {
        var list = R.field(R.gui(), "buttonList");
        for (var i = 0; i < list.size(); i++) { var b = list.get(i); if (b.id === id) return R.press(b.x + 3, b.y + 3); }
        return "no button " + id;
    };
    /** Stops the mobs of the mod where they stand and tags them; answers "kind main-hand-item" of each. */
    T.freeze = function (p, tag) {
        var out = [];
        T.mobs(p, function (e) { return T.kind(e).indexOf("techguns:") === 0 && e.isAlive() && e.setNoAi; }).forEach(function (e) {
            e.setNoAi(true); e.addTag(tag);
            out.push(T.kind(e).substring(9) + " " + (e.getMainHandItem().isEmpty() ? "-" : R.id(e.getMainHandItem())));
        });
        return out.sort().join("; ");
    };
    /** A blow of the player's that kills, for every living thing with the tag. */
    T.slay = function (p, tag) {
        var n = 0;
        T.tagged(p, tag).forEach(function (e) { e.invulnerableTime = 0; e.hurt(p.damageSources().playerAttack(p), 100000); n++; });
        return n;
    };
})();
