package org.kylebeep.legacyconnector.core.synth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * On a synthesized class the legacy game and its Forge never had: some mod of the pack names it in code it only runs elsewhere (a build for several
 * loaders or game versions), so it exists for linking only. A lookup by name ({@code Class.forName}) reports it as absent, as the legacy game did: mods
 * ask that way which loader or version they run on. Written by the loader's {@code SynthJarBuilder}.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface NeverInGame {}
