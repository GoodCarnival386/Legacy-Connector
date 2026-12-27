# Worker vb-engine: running Minecraft's original code for missing functions (design, not built)

Idea: when a mod calls a Minecraft function the shim lacks, or has only as an empty stub, run the original body, taken at load time from the official jar on the
player's own computer. **Decision (lead, 2026-12-26): the loader pass is not built.** Nothing here was compiled or run; the design comes from reading the code.

## Why not

The question was measured before, in [worker-ncopy-2026-12-21n](worker-ncopy-2026-12-21n.md) (tool `tools/compat/copy_survey.py`, rules `CopyRules`, wiki Development, "Copy survey"):

- 34 copyable members over nine versions (25 of them 1.12.2, 2 of them 1.7.10); no member serves more than 3 mods; 4 of about 1540 mods would lose their last stub.
- In the hand checks about one copyable row in six was wrong before each round of rule fixes (mostly shim objects that are views and keep their state elsewhere). A wrong body is
  worse than a stub: it can damage a world silently.
- All of the 34 but `AdvancementTreeNode.layout` have been written by hand since, so little is left for the pass to fill.
- Most stubs are out of reach whatever the pass does: other mods' APIs, members the old game never had, Forge's own members, and Minecraft members that need state the shim
  object does not hold (`INSTANCE_STATE`) or client code (`CLIENT`).

That survey covers members the shim **lacks**. Members the shim **has as empty stubs** were not counted as candidates; they are the open part of the question.

## What would change the decision

Run the copy survey again on a larger mod set, and count the empty shim stubs too. These thresholds are a proposal by judgement, not derived from a measurement. Build it when both hold:

1. at least 50 copyable members that are not written by hand yet in one version, or 10 that serve 10 or more mods each (the 34 were few enough to write by hand);
2. a check of original against shim results finds fewer than 1 wrong in 50 on members the rules were not fitted to (it was about 1 in 6).

## Design, if it is built

1. **Where the body lands.** Only in the generated API jar (`SynthJarBuilder`, one jar per version, local cache; the shared cache holds translated mod jars and demand lists, not
   this jar). One generated class `X$$Original` per old class, each body a static method with the receiver as first argument: the local variable slots stay the same, so the
   original stack frames stay valid. Keep the source class's file version and frames and recompute only the maximums; `SynthJarBuilder.writer()` merges every type to `Object`,
   which is wrong for real bodies.
2. **How the call reaches it.** Mod jars are translated as today. The generated stub calls the body as its last step, in place of `Synth.stub` and the default value. A mod's
   override (`Synth.dispatch`), a runtime resolver (`callStatic`, `callInstance`) and a shim method above (`implementedAbove`) therefore still win.
3. **Names.** Obfuscated to SRG (`CoremodHookScan.oldClasses`), then MCP and relocated, as `CopySurvey.read` does. Then the real `ShimLinker` runs over the body as over mod
   code, so a virtual field becomes the shim's accessor.
4. **Closure.** Whatever the body needs that the shim lacks appears as `SynthDemand` and must itself be on the allow list; repeat until nothing changes. One member that cannot
   be filled leaves all that need it as stubs, with one report line each.
5. **Refused:** instance fields the shim lacks; calls that reach an empty shim method (`ShimLiveness`); writes to static state; `super.x()` (not possible from a static method);
   lambdas; constructors, casts and type tests of synthesized classes; native, abstract and synchronized methods; members whose code Forge patched (the vanilla body is not
   what mods ran against; the survey's `forge` column shows them).
6. **Allow list.** A resource table with version, member, tested yes/no and reason. Nothing outside it is ever filled.
7. **Switch.** `experimental.originalBodies` = `false` (default), `true` (tested rows only) or `all` (untested rows too, for the check harness).
8. **Original jar.** `VanillaJar`, downloading only when `coremods.downloadVanilla` allows it. Its message for a missing jar speaks of coremods and would need its own text. Open:
   whether a dedicated server should download for this; a client and a server that differ here would compute different results.
9. **Cache.** The key of the generated jar (`synthJarPath`) gets the mode, the pass version, the list and whether bodies were filled, and only when a listed member is demanded; otherwise
   the key stays as it is and the original jar is not opened. The key is computed again in `carryOverToNewRuntimeKey`, which must pass the same values.
10. **Second step, empty shim stubs.** Their calls link to the shim directly, so `ShimLinker` would have to send listed members to the helper class. That changes translated mod jars,
    so the switch and the list would then belong in their cache key as well, and the shim's own callers would still get the stub.

Tests planned: synthetic classes only (pure body, private field, closure of two methods, closure that cannot be resolved, missing jar). End to end: a small mod of our own from a
`gen_*_mod.py` generator in a server suite; `tools/dev/verify/jars/*.json` accepts generators, so no mod jar is needed.
