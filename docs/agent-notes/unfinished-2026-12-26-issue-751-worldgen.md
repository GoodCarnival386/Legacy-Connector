# Issue #751: fixed-seed village acceptance

Baseline: `dc8c4eed5c`, branch `task/751-worldgen`. Issue #751 was not edited.

The fixed-seed 1.12.2 village suite used to report mismatched layouts without failing and could pass with no legacy building. The strict comparison now requires a legacy building in each overworld fingerprint and rejects different village layouts. General fresh-world comparisons still only report permitted terrain differences.

## In-game runs still owed

- **1.12.2, dedicated server:** from a checkout whose path contains no spaces, provide the five JARs listed by `bash tools/dev/verify.sh --list samegen-village1122`. Use the regression CI job for `samegen-village1122` once its JAR manifest is available. After a manual run, validate both fingerprints with `python tools/dev/verify/world_compare.py --require-villages run-verify/samegen-village1122/fingerprint`.
- **1.7.10, client:** provide Thaumcraft 4.2.3.5 and its Baubles dependency and run `village1710-looks` with `VERIFY_EXTRA=-PshotSeed=7075129770057340151`, as specified in the scenario. Retain the result and compare screenshots of the banker homes before and after revisiting.
- Cross-chunk terrain and dimension return already have [server evidence](https://github.com/KyleBeep/Legacy-Connector/actions/runs/51858487690). That does not prove village extensions or searching ungenerated terrain. Keep the world-generation checkbox open until village acceptance is demonstrated.

No server or client was started; the required legacy JARs were not available in the local test search paths.