# Worker shaders 2026-12-12: legacy mod shader programs

Task (owner, "start on it"): make the GLSL programs of 1.7.10 / 1.12.2 mods work. Design is in `docs/wiki/Rendering.md`, section "Legacy shader
programs"; config `render.legacyShaders` (default on).

## Design as built

| Piece | Where |
|---|---|
| GLSL 1.10/1.20/1.30 compatibility -> 1.50 core translator (pure Java, link-time for a vertex+fragment pair, `stage()` for one stage) | `src/main/java/.../core/glsl/GlslTranslator.java`, test `GlslTranslatorTest` (also translates every shader stage of the local mod jars when present) |
| Virtual shader/program objects, translation at `glLinkProgram`, virtual uniform locations and values, texture-unit bookkeeping | `core/glsl/LegacyPrograms.java` |
| Entry points (LWJGL 2 GL20 / ARBShaderObjects / ARBVertexShader redirects) | `compat/jdk/GlCompat.java`, `loader/.../JavaCompatRedirects.java`, `OpenGlHelper` of 1.7.10 and 1.12.2 |
| Real program per vertex format (a `ShaderInstance` subclass over in-memory sources): uniforms, samplers, fog/light structs, default vertex colour | `core/glsl/LegacyProgramShader.java` |
| Draw hook: while a mod program is bound `RenderContext.stated` wraps the chosen `RenderType` | `core/glsl/LegacyProgramTypes.java`, one line in `RenderContext.stated`; unit>0 texture binds in `RenderContext.bindTexture` and the 1.7.10 `GL11.glBindTexture` shim |
| Post chains / core shader sources in old GLSL | `mixin/ProgramLegacyGlslMixin` (`Program.compileShaderInternal`), `core/glsl/LegacyShaderSources`, `PostShaders1122` stops refusing old-GLSL chains |
| Capabilities (`OpenGL20`, `GL_ARB_shader_objects`..., `OpenGlHelper.shadersSupported/arbShaders/shadersAvailable` of 1.12.2) | follow `render.legacyShaders` |

Decisions: virtual ids so programs can be made on any thread; the real GL program is made lazily on the render thread per vertex format (attribute
locations are the element index of the format, as `ShaderInstance` binds them); compile status the mod reads is the translation's plus a trial driver compile
at link when on the render thread (so a mod's own link check is truthful); failure -> unshaded, logged once (first 40). Uniform change while geometry of
the program is batched flushes the batch first (`RenderContext.flushPending`).

## Audit (entry points read with javap; shaders extracted from the jars)

| Mod | Programs | How used | Entry points | Translated (offline, all stages) |
|---|---|---|---|---|
| Botania 1.12.2 (#470) | 13 stages (alpha, doppleganger, gold, mana_pool, halo, pylon_glow, runes, film_grain, ...), `#version 120`, `ARBShaderObjects` | `ShaderHelper.useShader(prog, callback)` around model/tessellator draws; fragment-only programs get a generated vertex stage; `time`, `alpha`, `disfiguration`, `grainIntensity` uniforms; samples unit 0 as `bgl_RenderedTexture` | glCreateShaderObjectARB .. glUseProgramObjectARB, glUniform1i/1fARB | yes |
| The Betweenlands 3.9.6 (#316, #252) | 22 stages under `shaders/postprocessing/*` (world, gauss, godray, ground fog, starfield, swirl, tonemapper, warp, ...) | own framebuffers (`GeometryBuffer`, `FloatFramebuffer`), fullscreen quads and world geometry; gated on `ContextCapabilities`/`OpenGlHelper` | OpenGlHelper program + FBO functions, GL20.glVertexAttribPointer (VertexBatchRenderer, not supported) | yes |
| NTM CE 2.6.1.0 (#114) | 77+ stages (`#version 120/130/150`), deferred lighting, GPU particles, blood, flashlight | `HbmShaderManager`, `GLCompat` | GL20 + ARBShaderObjects + ARBVertexShader.glBindAttribLocationARB (redirect added), glUniformMatrix3/4 | yes |
| Fisk's Superheroes 2.4.0 (#151) | 4 + 4 stages | `ShaderProgram` helper, OpenGlHelper + GL20 | GL20.glUniform*, glBindAttribLocation, glDetachShader | yes |
| Mystcraft 0.12.3.04 | linkeffect, linkingpanel | `ShaderUtils` | ARBShaderObjects | yes |
| Avaritia 1.13 | cosmic.vert/frag (lights, `gl_LightSource`) | `ShaderHelper` / cosmic armour and Infinity items | ARBShaderObjects, glUniformMatrix2ARB | yes |
| Thaumcraft 4.2.3.5 | post chains in `assets/minecraft/shaders` (bloom, desaturate, blur, hunger) | `EntityRenderer.func_147705_c` (loadShader) -> post chain | no raw GL | stage translation by mixin |
| OpenBlocks 1.6 | 4 shader files | no GL20/ARB call found in the class files | none | files translate |
| Advanced Lightsabers (#403), Legends (#103), SRParasites (#158) | post chains only (28/34/4 post JSON, 58+10/63/9 programs) | `loadShader` | no raw GL | stage translation by mixin |

Offline result: every stage of all of the above translates (`GlslTranslatorTest.translatesTheShadersOfLocalModJars`: 524 stages of 453 local jars,
no legacy built-in left in the output). That is a textual check; no GL driver was available offline (glslang could not be installed here), so
"compiles" is only known from the client session below.

## Client session

(see the end of this file)

## Not done / left

- Legacy `glLight`/`glMaterial` state is not emulated, so `gl_LightSource`/`gl_FrontMaterial` carry GL's initial values (Avaritia's cosmic shader lights).
- User vertex attributes fed by `glVertexAttribPointer` (Betweenlands `VertexBatchRenderer`, NTM GPU particles) reach no program; geometry shaders, `#include`, uniform blocks.
- Draws that skip `RenderContext.stated` (model buffer, lines) stay unshaded.
- Not verified with Sodium + Iris in the loop (the docker session has neither).
