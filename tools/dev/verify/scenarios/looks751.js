// Shared steps of the scenarios *-looks751 (KyleBeep/Legacy-Connector#751): the mod's items as its creative tabs list them, placed through the
// game's own use of an item, and what the screen shows. Loaded with: js load(String(mc.gameDirectory.toPath().resolve("../../tools/dev/verify/scenarios/looks751.js")...
var L751 = (function () {
    var BIR = Java.type("net.minecraft.core.registries.BuiltInRegistries"), IS = Java.type("net.minecraft.world.item.ItemStack");
    var Tabs = Java.type("net.minecraft.world.item.CreativeModeTabs"), Sup = Java.type("java.util.function.Supplier");
    var Hand = Java.type("net.minecraft.world.InteractionHand").MAIN_HAND, Dir = Java.type("net.minecraft.core.Direction");
    var BP = Java.type("net.minecraft.core.BlockPos"), Vec = Java.type("net.minecraft.world.phys.Vec3");
    var Hit = Java.type("net.minecraft.world.phys.BlockHitResult"), cache = {};

    function onServer(f) {
        return server.submit(new Sup({ get: function () { try { return f(server.getPlayerList().getPlayers().get(0)); } catch (e) { return "error " + e; } } })).get();
    }
    function id(st) { return String(BIR.ITEM.getKey(st.getItem())); }
    /** Every different stack of the namespace in the creative tabs, in the tabs' order. */
    function stacks(ns) {
        if (cache[ns]) return cache[ns];
        Tabs.tryRebuildTabContents(mc.player.connection.enabledFeatures(), true, mc.level.registryAccess());
        var out = [], seen = new (Java.type("java.util.HashSet"))(), tabs = BIR.CREATIVE_MODE_TAB.iterator();
        while (tabs.hasNext()) {
            var it = tabs.next().getDisplayItems().iterator();
            while (it.hasNext()) {
                var st = it.next();
                if (id(st).indexOf(ns + ":") !== 0) continue;
                if (seen.add(id(st) + "|" + st.getComponentsPatch())) out.push(st);
            }
        }
        return cache[ns] = out;
    }
    function label(st) { return id(st) + "|" + st.getHoverName().getString(); }
    function find(ns, re) { return stacks(ns).filter(function (st) { return re.test(label(st)); }); }
    /** Fills the player's 36 slots with page n (from 0) of the namespace's items; or with the given stacks. */
    function fill(list, n) {
        var part = list.slice(n * 36, n * 36 + 36);
        return onServer(function (p) {
            p.getInventory().clearContent();
            for (var i = 0; i < part.length; i++) p.getInventory().setItem((i + 9) % 36 | 0, part[i].copy());
            p.inventoryMenu.broadcastChanges();
            return "PAGE " + n + " HAS " + part.length + " OF " + list.length;
        });
    }
    /** The server's side of a player's right click with the stack on the top of the block below x y z, looking along yaw. */
    function use(st, x, y, z, yaw) {
        return onServer(function (p) {
            var had = p.getItemInHand(Hand), s = st.copy(), below = new BP(x | 0, (y - 1) | 0, z | 0);
            p.setYRot(yaw || 0); p.setYHeadRot(yaw || 0);
            p.setItemInHand(Hand, s);
            var r = p.gameMode.useItemOn(p, p.serverLevel(), s, Hand, new Hit(new Vec(x + 0.5, y, z + 0.5), Dir.UP, below, false));
            p.setItemInHand(Hand, had);
            return String(r) + " " + p.serverLevel().getBlockState(new BP(x | 0, y | 0, z | 0));
        });
    }
    /** Uses the first item matching each pattern on a row of places; answers how many places hold a block afterwards, and what is missing. */
    function row(ns, patterns, x, y, z, dx, yaw) {
        var bad = [], n = 0;
        patterns.forEach(function (re, i) {
            var f = find(ns, re), at = x + i * dx;
            if (!f.length) { bad.push("no item " + re); return; }
            var r = use(f[0], at, y, z, yaw);
            if (/minecraft:air|^error/.test(r)) bad.push(label(f[0]) + " -> " + r); else n++;
        });
        return "PLACED " + n + " OF " + patterns.length + (bad.length ? " NOT " + bad.join("; ") : "");
    }
    /** How many of the namespace's items have a quad with the missing texture. A lookup, not a picture: the pictures decide. */
    function missing(ns) {
        var bad = [], own = 0, all = stacks(ns), rnd = Java.type("net.minecraft.util.RandomSource").create(1);
        all.forEach(function (st) {
            var m = mc.getItemRenderer().getModel(st, mc.level, mc.player, 0);
            if (m.isCustomRenderer()) { own++; return; }
            var faces = [null, Dir.UP, Dir.DOWN, Dir.NORTH, Dir.SOUTH, Dir.EAST, Dir.WEST], hit = false;
            faces.forEach(function (d) {
                var q = m.getQuads(null, d, rnd).iterator();
                while (q.hasNext()) if (String(q.next().getSprite().contents().name()) === "minecraft:missingno") hit = true;
            });
            if (hit) bad.push(label(st));
        });
        return "MISSING " + bad.length + " OF " + all.length + " (own renderer " + own + ") " + bad.slice(0, 12).join("; ");
    }
    /** The mean colour of a part of the game's screen, in window pixels: "r,g,b". */
    function pixels(x, y, w, h) {
        var img = Java.type("net.minecraft.client.Screenshot").takeScreenshot(mc.getMainRenderTarget()), r = 0, g = 0, b = 0;
        for (var i = 0; i < w; i++) for (var j = 0; j < h; j++) {
            var c = img.getPixelRGBA((x + i) | 0, (y + j) | 0);
            r += c & 255; g += (c >> 8) & 255; b += (c >> 16) & 255;
        }
        img.close();
        var n = w * h;
        return [Math.round(r / n), Math.round(g / n), Math.round(b / n)];
    }
    /** A colour word for a mean colour, so an expect can ask for "RED". */
    function hue(c) {
        var r = c[0], g = c[1], b = c[2], name = "OTHER";
        if (r > 1.6 * g && r > 1.6 * b) name = "RED";
        else if (b > 1.4 * r && b > 1.2 * g) name = "BLUE";
        else if (g > 1.4 * r && g > 1.4 * b) name = "GREEN";
        return name + " " + c.join(",");
    }
    function field(o, names) {
        for (var c = o.getClass(); c !== null; c = c.getSuperclass()) {
            var fs = c.getDeclaredFields();
            for (var i = 0; i < fs.length; i++) if (names.indexOf(String(fs[i].getName())) >= 0) { fs[i].setAccessible(true); return fs[i].get(o); }
        }
        return null;
    }
    return { onServer: onServer, stacks: stacks, find: find, label: label, fill: fill, use: use, row: row, missing: missing, pixels: pixels, hue: hue,
        field: field, forget: function () { cache = {}; } };
})();
