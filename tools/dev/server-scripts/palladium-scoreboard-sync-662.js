// worker G probe (issue 662): Palladium's score sync on the 1.20.1 lane. Lists the Palladium handlers merged into ServerScoreboard and PlayerList, then creates a tracked
// objective the way AlienEvo does (scoreboard objectives add), sets a score and prints the packets a joined player receives.
// Run: LIBS=lib bash tools/dev/run-server-script.sh tools/dev/server-scripts/palladium-scoreboard-sync-662.js 400 150
var sp662 = null;
var _o = function (s) { log.info("SERVERSCRIPT: " + s); };
function methodsOf(cls, needle) {
  var found = [];
  var ms = T(cls).class.getDeclaredMethods();
  for (var i = 0; i < ms.length; i++) if (String(ms[i].getName()).toLowerCase().indexOf(needle) >= 0) found.push(String(ms[i].getName()));
  return found.join(",");
}
function drain(sp, label) {
  var ch = sp.connection.connection.channel();
  var n = 0, o;
  while ((o = ch.readOutbound()) != null) {
    var nm = String(o.getClass().getName());
    if (nm.indexOf("Score") >= 0 || nm.indexOf("Objective") >= 0 || nm.indexOf("Bundle") >= 0 || nm.indexOf("Custom") >= 0) _o(label + " packet " + nm + " " + (nm.indexOf("Score") >= 0 || nm.indexOf("Objective") >= 0 ? String(o) : ""));
    n++;
  }
  _o(label + " total packets " + n);
}
if (tick == 0) {
  _o("ServerScoreboard methods: " + methodsOf("net.minecraft.server.ServerScoreboard", "objective"));
  _o("ServerScoreboard track/display: " + methodsOf("net.minecraft.server.ServerScoreboard", "track") + " | " + methodsOf("net.minecraft.server.ServerScoreboard", "display"));
  _o("PlayerList updateEntireScoreboard-ish: " + methodsOf("net.minecraft.server.players.PlayerList", "scoreboard"));
  var TSM = T("net.threetag.palladium.world.TrackedScoresManager");
  _o("tracked: " + TSM.INSTANCE.getTracked());
  var sb = server.getScoreboard();
  _o("Timer objective before: " + sb.getObjective("AlienEvo.Timer"));
  var EXTRA_CH = [];
  for (var attempt = 0; attempt < 8 && !sp662; attempt++) {
    try { sp662 = realPlayer("Pal662" + attempt); } catch (e) {
      var m = /Payload (\S+) may not/.exec(String(e)); if (!m) { _o("join failed: " + e); break; }
      _o("join needed channel " + m[1]); EXTRA_CH.push(m[1]);
    }
  }
  drain(sp662, "join");
}
if (tick == 5) {
  var sb = server.getScoreboard();
  server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "scoreboard objectives add AlienEvo.Timer dummy");
  var obj = sb.getObjective("AlienEvo.Timer");
  _o("Timer objective after add: " + obj + " trackedObjectives contains: " + (function () { try { var f = T("net.minecraft.server.ServerScoreboard").class.getDeclaredField("trackedObjectives"); f.setAccessible(true); return f.get(sb).contains(obj); } catch (e) { return "err " + e; } })());
  drain(sp662, "after objective add");
  server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "scoreboard players set " + sp662.getScoreboardName() + " AlienEvo.Timer 1200");
  drain(sp662, "after score set 1200");
  server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "scoreboard players set " + sp662.getScoreboardName() + " AlienEvo.Timer 0");
  drain(sp662, "after score set 0");
}
