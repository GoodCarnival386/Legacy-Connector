// Measures what a 1.12.2 mod draws in RenderSpecificHandEvent (Epic Fight's body in first person): scenario real1122-epic-fight-hand.
var HAND = (function () {
    var RC = Java.type("org.kylebeep.legacyconnector.v1_7_10.client.RenderContext"), Neo = Java.type("net.neoforged.neoforge.client.event.RenderHandEvent");
    var Models = R.type("maninthehouse.epicfight.client.model.ClientModels"), Engine = R.type("maninthehouse.epicfight.client.ClientEngine");
    var FP = R.type("maninthehouse.epicfight.client.renderer.FirstPersonRenderer"), V4 = Java.type("org.joml.Vector4f"), M4 = Java.type("org.joml.Matrix4f");
    var RS = Java.type("com.mojang.blaze3d.systems.RenderSystem"), own = null;
    var self = { mode: "off", last: "none" };
    function n(v) { return Number(v).toFixed(2); }
    function row(m) { return ["m00", "m01", "m02", "m10", "m11", "m12", "m20", "m21", "m22", "m30", "m31", "m32"].map(function (k) { return n(m[k]); }).join(","); }
    function measure(e) {
        var p = Engine.INSTANCE.getPlayerData(), arm = p.getEntityModel(Models.LOGICAL_CLIENT).getArmature(), j = arm.getJointTransforms();
        var mesh = R.field(Models.LOGICAL_CLIENT.ENTITY_BIPED_FIRST_PERSON, "mesh"), pos = R.field(mesh, "positionList");
        var mvp = new M4(RS.getProjectionMatrix()).mul(RS.getModelViewMatrix()).mul(e.getPoseStack().last().pose());
        var lo = [9, 9, 9], hi = [-9, -9, -9];
        for (var i = 0; i < pos.length; i++) { lo[i % 3] = Math.min(lo[i % 3], pos[i]); hi[i % 3] = Math.max(hi[i % 3], pos[i]); }
        var ahead = mvp.transform(new V4(0, 0, -1, 1));
        return "vertices " + R.field(mesh, "vertexCount") + " indices " + R.field(mesh, "indexCount") + " box " + lo.map(n) + ".." + hi.map(n) + " joints " + j.length + " root " + row(j[0]) + " head " + row(j[9])
            + " ahead " + n(ahead.x) + "," + n(ahead.y) + "," + n(ahead.z) + "," + n(ahead.w) + " cull " + RC.cull();
    }
    Java.type("net.neoforged.neoforge.common.NeoForge").EVENT_BUS.addListener(Java.type("net.neoforged.bus.api.EventPriority").HIGHEST, false, Neo.class,
        new (Java.extend(Java.type("java.util.function.Consumer"), { accept: function (e) {
            if (self.mode == "off" || String(e.getHand()) != "MAIN_HAND") return;
            try {
                if (self.mode == "nocull") {
                    if (own == null) own = new FP();
                    RC.beginWorld(e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), Java.type("net.minecraft.client.renderer.texture.OverlayTexture").NO_OVERLAY);
                    try {
                        RC.setCull(false);
                        own.render(Java.type("legacyconnector.v1_12_2.net.minecraft.client.Minecraft").mcc$get$player(Java.type("legacyconnector.v1_12_2.net.minecraft.client.Minecraft").getMinecraft()),
                            Engine.INSTANCE.getPlayerData(), null, e.getPartialTick());
                    } finally { RC.end(); }
                    e.setCanceled(true);
                }
                self.last = measure(e);
            } catch (x) { self.last = "ERROR " + x; }
        } }))());
    return self;
})();
