// The names and calls of KubeJS for Minecraft 1.14 to 1.20.1 that KubeJS 2101 (1.21.1) no longer has, made of the ones it has. Evaluated once per script
// type by OldScope, only when a script of an old version is there; scripts written for 1.21.1 never see any of it.
//   api  the scope around the old scripts: a name put here is theirs
//   N    KubeJS's own scope
//   LC   the Java side (OldHost)
(function (api, N, LC) {
  const K = 'dev.latvian.mods.kubejs.'
  const isClient = LC.type() === 'client'
  const isServer = LC.type() === 'server'

  // ---- helpers --------------------------------------------------------------------------------------------------------------------------------------
  function has(o, k) { return Object.prototype.hasOwnProperty.call(o, k) }
  function isFn(o) { return typeof o === 'function' }
  function nothing(o) { return o === undefined || o === null }
  function arr(o) {
    let r = []
    if (nothing(o)) return r
    let l = LC.list(o)
    for (let i = 0; i < l.length; i++) r.push(l[i])
    return r
  }
  function rest(args, from) {
    let r = []
    for (let i = from; i < args.length; i++) arr(args[i]).forEach(function (x) { r.push(x) })
    return r
  }
  /** Create's add-on has a type of its own for results with a chance; for the others the layer's. */
  function chanced(stack, chance) { return N.CreateItem !== undefined ? N.CreateItem.of(stack, chance) : LC.chanced(stack, chance) }
  /** `own` in front of the native object: its other names stay the native ones. */
  function over(native, own, call) {
    return LC.answers(function (k) { return has(own, k) ? own[k] : nothing(native) ? undefined : native[k] }, call)
  }
  function getter(o, k, f) { Object.defineProperty(o, k, { enumerable: true, configurable: true, get: f }) }
  function setter(o, k, f) { Object.defineProperty(o, k, { enumerable: true, configurable: true, set: f }) }
  /** A name that was a method and could be assigned as well. */
  function both(o, k, f) { Object.defineProperty(o, k, { enumerable: true, configurable: true, get: function () { return f }, set: function (v) { f(v) } }) }
  /** An event made here: its methods, its properties (functions that give the value), and a said-once nothing for any other name. */
  function oldEvent(methods, properties) {
    return LC.answers(function (k) { return has(methods, k) ? methods[k] : has(properties, k) ? properties[k]() : LC.missing(k) })
  }
  /** Runs a handler the script gave, with its errors named by file and line; a returned value goes back. */
  function run(handler, event) { return LC.guard(handler)(event) }
  function withNamespace(id, ns) { id = String(id); return id.indexOf(':') < 0 ? (ns || 'minecraft') + ':' + id : id }

  // ---- values ---------------------------------------------------------------------------------------------------------------------------------------
  const itemOf = function (item, a, b) {
    let nbt = arguments.length > 2 ? b : LC.isNbt(a) ? a : undefined
    let count = typeof a === 'number' ? a : undefined
    if (nbt !== undefined && nbt !== null && LC.isNbt(nbt)) {
      let base = N.Item.of(item)
      return LC.stack(base, count === undefined ? base.count : count, nbt)
    }
    if (nbt !== undefined && nbt !== null && arguments.length > 2) return N.Item.of(item, a, b)
    return count !== undefined ? N.Item.of(item, count) : a === undefined || a === null ? N.Item.of(item) : N.Item.of(item, a)
  }
  api.Item = over(N.Item, {
    of: itemOf,
    withNBT: function (item, nbt) { return itemOf(item, nbt) },
    withChance: function (item, chance) { return chanced(N.Item.of(item), chance) },
    exists: function (id) { return N.Item.exists(LC.item(String(id))) },
    getItem: function (id) { return N.Item.getItem(LC.item(String(id))) },
    isItem: function (o) { return LC.isStack(o) },
    getEmpty: function () { return N.Item.empty },
    getList: function () { return N.Item.list },
    getTypeList: function () { return N.Item.typeList },
    clearListCache: function () {}
  }, function (item, a, b) { return arguments.length > 2 ? itemOf(item, a, b) : arguments.length > 1 ? itemOf(item, a) : itemOf(item) })
  api.Ingredient = over(N.Ingredient, {
    of: function (o, count) { return count === undefined ? N.Ingredient.of(o) : N.Ingredient.of(o, count) },
    matchAny: function (o) { return N.Ingredient.of(o) },
    getNone: function () { return N.Ingredient.none },
    getAll: function () { return N.Ingredient.all },
    custom: function (parent, test) {
      LC.say('Ingredient.custom: an ingredient that asks the script does not exist in 1.21.1; ' + (test === undefined ? 'it matches nothing' : 'it matches its parent'))
      return test === undefined ? N.Ingredient.none : N.Ingredient.of(parent)
    },
    customNBT: function (parent) {
      LC.say('Ingredient.customNBT: an ingredient that asks the script does not exist in 1.21.1; it matches the item whatever its data')
      return N.Ingredient.of(parent)
    },
    isIngredient: function (o) { return LC.isIngredient(o) }
  }, function (o, count) { return count === undefined ? N.Ingredient.of(o) : N.Ingredient.of(o, count) })
  api.Fluid = over(N.Fluid, {
    of: function (id, amount) { return amount === undefined || typeof amount !== 'number' ? N.Fluid.of(id) : N.Fluid.of(id, amount) },
    exists: function (id) { return LC.registered('minecraft:fluid', String(id)) },
    getEmpty: function () { return N.Fluid.empty },
    lava: function (n) { return N.Fluid.of('minecraft:lava', n === undefined ? 1000 : n) },
    water: function (n) { return N.Fluid.of('minecraft:water', n === undefined ? 1000 : n) }
  })
  const strings = N.StringUtils
  api.Utils = over(N.Utils, {
    getServer: function () { return LC.server() },
    get server() { return LC.server() },
    queueIO: function (task) { run(task) },
    parseInt: function (o, d) { return strings.parseInt(o, d === undefined ? 0 : d) },
    parseDouble: function (o, d) { return strings.parseDouble(o, d === undefined ? 0 : d) },
    toTitleCase: function (s, special) { return special === undefined ? strings.toTitleCase(s) : strings.toTitleCase(s, special) },
    snakeCaseToCamelCase: function (s) { return strings.snakeCaseToCamelCase(s) },
    snakeCaseToTitleCase: function (s) { return strings.snakeCaseToTitleCase(s) },
    id: function (ns, path) { return N.ID.mc(path === undefined ? String(ns) : ns + ':' + path) },
    emptyList: function () { return [] },
    emptyMap: function () { return {} },
    newList: function () { return LC.newList() },
    newMap: function () { return LC.newMap() },
    listOf: function (o) { return LC.listOf(o) },
    listOrSelf: function (o) { return LC.listOf(o) },
    mapOf: function (o) { return o },
    copy: function (o) { return o },
    isWrapped: function () { return false },
    getSystemTime: function () { return Date.now() },
    getRegistryIds: function (id) { return LC.ids(withNamespace(id)) },
    getRegistry: function (id) { return N.Registry.of(withNamespace(id)) }
  })
  const text = N.Text
  function component(o) { return text.of(o) }
  api.Text = api.Component = over(text, {
    join: function (a, b) {
      if (arguments.length === 2 && LC.isList(b)) return text.joinSep ? text.joinSep(a, b) : text.join(a, b)
      return arguments.length === 1 ? text.join(a) : LC.call(text.join, text, arr(arguments))
    },
    translate: function (key) {
      let more = []
      for (let i = 1; i < arguments.length; i++) more.push(arguments[i])
      return more.length ? text.translatable(key, more) : text.translatable(key)
    },
    string: function (s) { return text.literal(String(s)) }
  }, component)
  api.global = LC.global()
  // Lower-case names of 1.18.2 and before
  api.text = api.Text; api.item = api.Item; api.ingredient = api.Ingredient; api.fluid = api.Fluid; api.utils = api.Utils
  api.block = N.Block; api.facing = N.Direction; api.uuid = N.UUID; api.json = N.JsonIO; api.nbt = N.NBTIO; api.mod = N.Platform; api.rotation = N.RotationAxis
  api.java = function (name) { return N.Java.loadClass(String(name)) }
  api.Java = over(N.Java, { type: function (name) { return N.Java.loadClass(String(name)) } })
  api.JsonIO = over(N.JsonIO, {
    parse: function (s) { return N.JsonUtils.toObject(N.JsonUtils.fromString(String(s))) },
    toString: function (o) { return N.JsonUtils.toString(LC.toJson(o)) },
    toPrettyString: function (o) { return N.JsonUtils.toPrettyString(LC.toJson(o)) },
    of: function (o) { return LC.toJson(o) }
  })
  api.JSON = over(N.JSON, {
    // JSON.stringify of a stack or a Java map gave its JSON
    stringify: function (o, r, space) {
      if (!LC.isJava(o)) return N.JSON.stringify(o, r, space)
      let j = LC.toJson(o)
      return space ? N.JsonUtils.toPrettyString(j) : N.JsonUtils.toString(j)
    }
  })
  function loaded(name) { return N.Java.loadClass(name) }
  const RL = loaded('net.minecraft.resources.ResourceLocation')
  api.ResourceLocation = LC.answers(function (k) { return RL[k] }, function (a, b) { return b === undefined ? RL.parse(String(a)) : RL.fromNamespaceAndPath(String(a), String(b)) })
  const Slot = loaded('net.minecraft.world.entity.EquipmentSlot')
  api.EquipmentSlot = Slot
  api.SLOT_MAINHAND = Slot.MAINHAND; api.SLOT_OFFHAND = Slot.OFFHAND; api.SLOT_FEET = Slot.FEET; api.SLOT_LEGS = Slot.LEGS; api.SLOT_CHEST = Slot.CHEST; api.SLOT_HEAD = Slot.HEAD
  const Rarity = loaded('net.minecraft.world.item.Rarity')
  api.Rarity = Rarity
  api.RARITY_COMMON = Rarity.COMMON; api.RARITY_UNCOMMON = Rarity.UNCOMMON; api.RARITY_RARE = Rarity.RARE; api.RARITY_EPIC = Rarity.EPIC
  api.AIR_ITEM = N.Items.AIR; api.AIR_BLOCK = N.Blocks.AIR
  const Hand = loaded('net.minecraft.world.InteractionHand')
  api.Hand = api.InteractionHand = Hand; api.MAIN_HAND = Hand.MAIN_HAND; api.OFF_HAND = Hand.OFF_HAND
  api.Vec3 = N.Vec3d
  api.DecorationGenerationStep = loaded('net.minecraft.world.level.levelgen.GenerationStep$Decoration')
  api.CarvingGenerationStep = loaded('net.minecraft.world.level.levelgen.GenerationStep$Carving')
  api.ToolType = { AXE: 'axe', PICKAXE: 'pickaxe', SHOVEL: 'shovel', HOE: 'hoe' }
  api.TOOL_TYPE_AXE = 'axe'; api.TOOL_TYPE_PICKAXE = 'pickaxe'; api.TOOL_TYPE_SHOVEL = 'shovel'; api.TOOL_TYPE_HOE = 'hoe'
  // settings.logAddedRecipes = true and the like: switches of KubeJS's own log
  api.settings = {}
  if (isClient) api.Client = api.client = LC.client()

  // ---- members of the game's objects ----------------------------------------------------------------------------------------------------------------
  const STACK = 'net.minecraft.world.item.ItemStack'
  function sameButNbt(stack, nbt) { return LC.stack(stack, stack.count, nbt) }
  LC.add(STACK, {
    withNBT: function (nbt) { return sameButNbt(this, nbt) },
    withName: function (name) { return this.withCustomName(name) },
    ignoreNBT: function () { return LC.itemOnly(this) },
    chance: function (chance) { return chanced(this, chance) },  // 1.16.5
    weakNBT: function () { return LC.nbtIngredient(this, false) },
    strongNBT: function () { return LC.nbtIngredient(this, true) },
    getNbtString: function () { let n = LC.nbt(this); return n === null ? 'null' : String(n) },
    getTag: function () { return LC.nbt(this) },
    setTag: function (nbt) { LC.setNbt(this, nbt) },
    getOrCreateTag: function () { return LC.liveNbt(this) },
    hasTag: function (tag) { return tag === undefined ? LC.nbt(this) !== null : LC.inTag(this, String(tag)) },
    getTags: function () { return LC.tagsOf(this) },
    hasNBT: function () { return LC.nbt(this) !== null },
    removeTag: function () { LC.setNbt(this, null) },
    enchantCopy: function (a, b) { return b === undefined ? this.enchant(a) : this.enchant(a, b) },
    isBlock: function () { return this.block !== null && this.block !== undefined },
    isNBTEqual: function (other) { return LC.sameNbt(this, other) },
    toJson: function () { return LC.toJson(this) },
    toResultJson: function () { return LC.toJson(this) },
    toNBT: function () { return LC.saved(this) },
    getItemStack: function () { return this },
    getStacks: function () { return [this] },
    getFirst: function () { return this },
    getChance: function () { return NaN },
    hasChance: function () { return false },
    asIngredient: function () { return LC.itemOnly(this) }
  }, { nbt: function () { return LC.liveNbt(this) }, itemStack: function () { return this }, stacks: function () { return [this] }, tags: function () { return LC.tagsOf(this) } },
  { nbt: function (v) { LC.setNbt(this, v) }, tag: function (v) { LC.setNbt(this, v) } })

  LC.replace(STACK, { withChance: function (chance) { return chanced(this, chance) } }, undefined, undefined)
  LC.add('org.kylebeep.legacyconnector.compat.kubejs.old.Chanced', { toJson: function () { return LC.toJson(this) }, toResultJson: function () { return LC.toJson(this) } }, undefined, undefined)

  const INGREDIENT = 'net.minecraft.world.item.crafting.Ingredient'
  LC.add(INGREDIENT, {
    subtract: function (o) { return this.except(o) },
    not: function () { return N.Ingredient.all.except(this) },
    toJson: function () { return LC.toJson(this) },
    or: function (o) { return N.Ingredient.of([this, o]) },
    asIngredientStack: function () { return this },
    withCount: function (n) { return this.asStack().withCount(n) }
  }, undefined, undefined)

  LC.add('net.neoforged.neoforge.fluids.FluidStack', {
    withAmount: function (n) { return this.copyWithAmount(n) },
    toJson: function () { return LC.toJson(this) },
    getNbt: function () { return LC.fluidNbt(this) },
    withNBT: function (nbt) { return LC.fluidWithNbt(this, nbt) }
  }, { fluidStack: function () { return this } }, undefined)

  LC.add('net.minecraft.world.entity.Entity', {
    getDistance: function (x, y, z) { return Math.sqrt(y === undefined ? this.distanceToSqr(x) : this.distanceToSqr(x, y, z)) },
    getDistanceSq: function (x, y, z) { return y === undefined ? this.distanceToSqr(x) : this.distanceToSqr(x, y, z) },
    getFullNBT: function () { return this.nbt },
    setFullNBT: function (nbt) { this.setNbt(nbt) },
    isCreativeMode: function () { return this.isCreative() },
    swingArm: function (hand) { this.swing(hand === undefined ? N.InteractionHand.MAIN_HAND : hand, true) },
    getLevel: function () { return this.level() }
  }, {
    world: function () { return this.level }, minecraftEntity: function () { return this }, minecraftPlayer: function () { return this },
    minecraftLivingEntity: function () { return this }, fullNBT: function () { return this.nbt }
  }, undefined)
  LC.add('net.minecraft.world.level.Level', {
    getMinecraftWorld: function () { return this }, getMinecraftLevel: function () { return this },
    createExplosion: function (x, y, z) { return explosion(this, x, y, z) }
  }, { minecraftWorld: function () { return this }, minecraftLevel: function () { return this } }, undefined)
  LC.add('dev.latvian.mods.kubejs.level.LevelBlock', {
    createExplosion: function () { return explosion(this.level, this.x + 0.5, this.y + 0.5, this.z + 0.5) },
    hasTag: function (tag) { return LC.blockInTag(this.blockState, String(tag)) },
    getTags: function () { return this.blockState.tags.toList() }
  }, { world: function () { return this.level }, minecraftLevel: function () { return this.level }, minecraftWorld: function () { return this.level } }, undefined)
  LC.add(K + 'event.KubeEvent', undefined, { world: function () { return this.level } }, undefined)
  /** Level.createExplosion(x, y, z).strength(n)....explode(): the builder of 1.20.1 */
  function explosion(level, x, y, z) {
    let e = { s: 3, fire: false, mode: 'none', by: null }
    let b = {
      strength: function (n) { e.s = n; return b },
      causesFire: function (v) { e.fire = v === undefined ? true : v; return b },
      explosionMode: function (m) { e.mode = String(m); return b },
      damagesTerrain: function (v) { e.mode = v ? 'block' : 'none'; return b },
      destroysTerrain: function (v) { e.mode = v ? 'block' : 'none'; return b },
      exploder: function (o) { e.by = o; return b },
      explode: function () { LC.explode(level, e.by, x, y, z, e.s, e.fire, e.mode) }
    }
    return b
  }

  // ---- recipes --------------------------------------------------------------------------------------------------------------------------------------
  const RECIPES = K + 'recipe.RecipesKubeEvent'
  /** Stands for a recipe that could not be added, so that .id(...) and the like after it do nothing. */
  const noRecipe = LC.answers(function () { return function () { return noRecipe } })
  function custom(event, json) { return LC.custom(event, json) || noRecipe }
  function recipesOf(event) {
    let native = event.recipes
    return LC.answers(function (ns) {
      let own = native.containsKey(ns) ? native.get(ns) : null
      let camel = LC.recipeType(own)  // event.recipes.createCrushing(...)
      if (camel !== null) {
        return LC.hasSchema(event, camel) ? own : function () { return withoutSchema(event, camel, argsOf(arguments)) }
      }
      return LC.answers(function (type) {
        let id = ns + ':' + type
        if (LC.hasSchema(event, id)) return own[type]
        return function () { return withoutSchema(event, id, argsOf(arguments)) }
      })
    })
  }
  function argsOf(a) { let r = []; for (let i = 0; i < a.length; i++) r.push(a[i]); return r }
  /** A recipe type no installed add-on describes: its JSON as given, or put together as the type's old add-on did (recipe-types.json). */
  function withoutSchema(event, id, args) {
    if (args.length === 1 && LC.isMap(args[0])) {
      let json = { type: id }
      let given = args[0]
      LC.keys(given).forEach(function (k) { json[k] = given[k] })
      return custom(event, json)
    }
    let form = LC.recipeForm(id)
    if (form === null) {
      LC.say('no add-on for KubeJS describes the recipe type ' + id + ' and it is not a plain JSON recipe; the recipe is left out')
      return noRecipe
    }
    return LC.formed(event, form, args) || noRecipe
  }
  LC.replace(RECIPES, {
    custom: function (json) { return custom(this, json) },
    smithing: function (out, a, b, c) {
      return arguments.length > 3 ? this.smithing(out, a, b, c)
        : custom(this, { type: 'minecraft:smithing', base: LC.ingredientJson(a), addition: LC.ingredientJson(b), result: LC.toJson(N.Item.of(out)) })
    }
  }, { recipes: function () { return recipesOf(this) } }, undefined)
  LC.add(RECIPES, {
    campfire_cooking: function () { return LC.call(this.campfireCooking, this, argsOf(arguments)) },
    setItemErrors: function () {},
    customFilter: function (f) { return f },
    addRecipe: function (json) { return custom(this, json) }
  }, { itemErrors: function () { return false } }, { itemErrors: function () {} })
  const RECIPE = K + 'recipe.KubeRecipe'
  LC.replace(RECIPE, {
    modifyResult: function (f) { return isFn(f) ? this.modifyResult(LC.onResult(function (e) { return f(e.grid, e.item) })) : this.modifyResult(f) }
  }, undefined, undefined)
  LC.add(RECIPE, {
    stage: function (s) { LC.say('recipe stages need an add-on that 1.21.1 does not have; the recipe has no stage'); return this },
    getOriginalRecipeResult: function () { return this.originalRecipeResult },
    toJson: function () { return this.json }
  }, undefined, undefined)

  // ---- builders of blocks, items and fluids -----------------------------------------------------------------------------------------------------------
  const BLOCK = K + 'block.BlockBuilder'
  const ITEM = K + 'item.ItemBuilder'
  const soundOf = {
    dirt: 'gravel', water: 'stone', lava: 'stone', leaves: 'grass', plant: 'grass', sponge: 'grass', explosive: 'grass', ice: 'glass', clay: 'gravel', vegetable: 'grass',
    dragon_egg: 'stone', portal: 'stone', cake: 'wool', web: 'wool', slime: 'slime_block', honey: 'honey_block', berry_bush: 'sweet_berry_bush', bone: 'bone_block',
    netherite: 'netherite_block', dripstone: 'dripstone_block', coral: 'coral_block', kelp: 'wet_grass', sea_grass: 'wet_grass', rock: 'stone', iron: 'metal', air: 'stone'
  }
  const colorOf = { wood: 'wood', stone: 'stone', rock: 'stone', metal: 'metal', iron: 'metal', grass: 'grass', dirt: 'dirt', sand: 'sand', plant: 'plant', leaves: 'plant', ice: 'ice', snow: 'snow', clay: 'clay', water: 'water', lava: 'fire', wool: 'wool' }
  function material(builder, name) {
    name = String(name).toLowerCase().replace('minecraft:', '')
    builder.soundType(has(soundOf, name) ? soundOf[name] : name)
    if (has(colorOf, name)) builder.mapColor(colorOf[name])
    return builder
  }
  const mining = ['minecraft:needs_stone_tool', 'minecraft:needs_iron_tool', 'minecraft:needs_diamond_tool', 'neoforge:needs_netherite_tool']
  const sides = { up: 'up', down: 'down', north: 'north', south: 'south', west: 'west', east: 'east' }
  LC.add(BLOCK, {
    material: function (m) { return material(this, m) },
    harvestTool: function (tool, level) {
      this.tagBlock('minecraft:mineable/' + String(tool).toLowerCase())
      if (level > 0) this.tagBlock(mining[Math.min(level, 4) - 1])
      return this
    },
    textureAll: function (t) { return this.texture(t) },
    textureSide: function (side, t) { return this.texture([sides[String(side).toLowerCase()] || String(side)], t) },
    model: function (m) { return this.parentModel(m) },
    noCollission: function () { return this.noCollision() },
    tagBlockAndItem: function (t) { return this.tagBoth(t) },
    shapeCube: function (a, b, c, d, e, f) { return this.box(a, b, c, d, e, f) },
    lootTable: function (f) { LC.later(String(this.id).replace(':', ':loot_table/blocks/') + '.json', table('minecraft:block', null, f).json); return this },
    type: function (t) { LC.say("the type '" + t + "' of a block belongs into event.create(id, type)"); return this }
  }, undefined, {
    blockstateJson: function (j) { LC.asset(withNamespace(this.id).replace(':', ':blockstates/'), j) },
    modelJson: function (j) { LC.asset(withNamespace(this.id).replace(':', ':models/block/'), j) },
    itemModelJson: function (j) { LC.asset(withNamespace(this.id).replace(':', ':models/item/'), j) },
    pickBlock: function () {}
  })
  LC.replace(BLOCK, { texture: function (a, b) { return b === undefined ? this.texture(a) : this.texture(arr(a), b) } }, undefined, undefined)
  LC.add(ITEM, {
    type: function (t) { LC.say("the type '" + t + "' of an item belongs into event.create(id, type)"); return this },
    modifyAttribute: function (attribute, name, amount, operation) { return LC.attribute(this, String(attribute), String(name), amount, String(operation)) },
    textureJson: function (j) { return this.textures(j) },
    modelJson: function (j) { LC.asset(withNamespace(this.id).replace(':', ':models/item/'), j); return this }
  }, undefined, {
    textureJson: function (j) { this.textures(j) },
    modelJson: function (j) { LC.asset(withNamespace(this.id).replace(':', ':models/item/'), j) }
  })
  LC.replace(ITEM, { texture: function (a, b) { return b === undefined ? this.texture(a) : this.texture(arr(a), b) } }, undefined, undefined)
  LC.add(K + 'item.FoodBuilder', {
    hunger: function (n) { return this.nutrition(n) },
    meat: function () { return this },
    alwaysEat: function () { return this.alwaysEdible() }
  }, undefined, undefined)
  LC.replace(K + 'item.FoodBuilder', { fastToEat: function (v) { return v === false ? this : this.fastToEat() } }, undefined, undefined)
  function fluidType(name) { return function (v) { return this.type(function (t) { t[name](v) }) } }
  function drawn(kind) {
    return function (color) {
      this.stillTexture('kubejs:block/' + kind + '_fluid_still'); this.flowingTexture('kubejs:block/' + kind + '_fluid_flow')
      return color === undefined ? this : this.tint(color)
    }
  }
  LC.add(K + 'fluid.FluidBuilder', {
    color: function (c) { return this.tint(c) },
    bucketColor: function (c) { if (this.bucketItem) this.bucketItem.color(1, c); return this },
    thickTexture: drawn('thick'), thinTexture: drawn('thin'),
    builtinTextures: function () { return this },
    textureStill: function (t) { return this.stillTexture(t) }, textureFlowing: function (t) { return this.flowingTexture(t) },
    luminosity: fluidType('lightLevel'), density: fluidType('density'), temperature: fluidType('temperature'), viscosity: fluidType('viscosity'), rarity: fluidType('rarity'),
    gaseous: function () { return this.type(function (t) { t.density(-1000) }) }
  }, undefined, undefined)
  LC.add(K + 'item.creativetab.CreativeTabKubeEvent', {
    removeDisplay: function (f) { this.removeFromParent(f) }, removeSearch: function (f) { this.removeFromSearch(f) }
  }, undefined, undefined)
  LC.add(K + 'item.MutableToolTier', undefined, undefined, {
    level: function (n) { this.incorrectBlocksForDropsTag = 'minecraft:incorrect_for_' + (['wooden', 'stone', 'iron', 'diamond', 'netherite'][Math.max(0, Math.min(n, 4))]) + '_tool' }
  })
  LC.add(K + 'server.tag.TagKubeEvent', {
    getObjectIds: function () { return this.elementIds }, setPriorityList: function () {}, getRegistryType: function () { return this.type }
  }, undefined, undefined)

  // The builders of 1.14 and 1.15 ended with add(); a builder registers itself now
  LC.add(K + 'registry.BuilderBase', { add: function () { return this } }, undefined, undefined)

  const armorSlots = [['helmet', 11], ['chestplate', 16], ['leggings', 15], ['boots', 13]]
  const armorDurability = { leather: 5, chainmail: 15, iron: 15, gold: 7, diamond: 33, turtle: 25, netherite: 37 }
  function armorTiers(handler) {
    let tiers = []
    run(handler, oldEvent({
      add: function (id, f) {
        id = withNamespace(id, 'kubejs')
        let t = { durabilityMultiplier: 15, slotProtections: [2, 5, 6, 2], enchantmentValue: 9, equipSound: 'minecraft:item.armor.equip_iron', repairIngredient: 'minecraft:iron_ingot', toughness: 0, knockbackResistance: 0 }
        f(t)
        armorDurability[id] = t.durabilityMultiplier
        tiers.push([id, t])
      }
    }, {}))
    N.StartupEvents.registry('armor_material', LC.guard(function (e) {
      tiers.forEach(function (tier) {
        let t = tier[1], p = arr(t.slotProtections)
        e.create(tier[0]).defense({ boots: p[0], leggings: p[1], chestplate: p[2], helmet: p[3], body: p[2] }).enchantmentValue(t.enchantmentValue).equipSound(t.equipSound)
          .repairIngredient(function () { return N.Ingredient.of(t.repairIngredient) }).toughness(t.toughness).knockbackResistance(t.knockbackResistance)
      })
    }))
  }
  armorSlots.forEach(function (slot) {
    LC.add(K + 'item.custom.ArmorItemBuilder$' + slot[0].charAt(0).toUpperCase() + slot[0].substring(1), {
      tier: function (t) {
        let name = String(t).replace('minecraft:', '')
        let known = has(armorDurability, name) ? name : withNamespace(name, 'kubejs')
        if (has(armorDurability, known)) this.maxDamage(slot[1] * armorDurability[known])
        return this.material(known.indexOf(':') < 0 ? 'minecraft:' + known : known)
      }
    }, undefined, undefined)
  })

  // ---- tooltips -------------------------------------------------------------------------------------------------------------------------------------
  let tooltips = 0
  function tooltip(handler) {
    let advanced = []
    let first = true
    if (isClient) {
      N.ItemEvents.dynamicTooltips('legacyconnector_old_' + (++tooltips), LC.guard(function (e) {
        for (let i = 0; i < advanced.length; i++) if (advanced[i].filter === null || advanced[i].filter.test(e.item)) LC.lines(e.lines, LC.guard(function (l) { advanced[i].handler(e.item, e.advanced, l) }))
      }))
    }
    let id = 'legacyconnector_old_' + tooltips
    N.ItemEvents.modifyTooltips(LC.guard(function (e) {
      advanced = []
      let shift = function () { return LC.key('shift') }, ctrl = function () { return LC.key('ctrl') }, alt = function () { return LC.key('alt') }
      let more = function (item, f) { advanced.push({ filter: item === '*' ? null : N.Ingredient.of(item), handler: f }) }
      run(handler, oldEvent({
        add: function (item, lines) { if (item === '*') e.modifyAll(function (b) { b.add(texts(lines)) }); else e.add(item, texts(lines)) },
        addToAll: function (lines) { e.modifyAll(function (b) { b.add(texts(lines)) }) },
        addAdvanced: more,
        addAdvancedToAll: function (f) { more('*', f) },
        isShift: shift, isCtrl: ctrl, isAlt: alt
      }, { shift: shift, ctrl: ctrl, alt: alt }))
      e.modifyAll(function (b) { b.dynamic(id) })
    }))
  }
  function texts(o) { return arr(o).map(function (t) { return component(t) }) }

  // ---- recipe viewers: JEI's and REI's events, for whichever viewer is there --------------------------------------------------------------------------
  function viewer(name, target, make) {
    return function (a, b) {
      let handler = b === undefined ? a : b
      let kind = target !== null ? target : b === undefined ? 'item' : entryType(a)
      N.RecipeViewerEvents[name](kind, LC.guard(function (e) { run(handler, make(e, kind)) }))
    }
  }
  function plain(name, make) { return function (handler) { N.RecipeViewerEvents[name](LC.guard(function (e) { run(handler, make(e)) })) } }
  function entryType(id) { return String(id).replace('minecraft:', '') }
  function allOf(kind) { return kind === 'fluid' ? LC.allFluids() : N.Item.list }
  function hide(e, kind) {
    let hidden = function (o) { e.remove(o) }
    return oldEvent({
      hide: function (o, except) {
        if (except === undefined || except === null) return hidden(o)
        let keep = N.Ingredient.of(except)
        allOf(kind).forEach(function (s) { if (N.Ingredient.of(o).test(s) && !keep.test(s)) hidden(s) })
      },
      hideNoFilter: hidden, remove: hidden,
      hideAll: function () { hidden('*') },
      getAllIngredients: function () { return allOf(kind) }
    }, { allIngredients: function () { return allOf(kind) } })
  }
  function add(e) { return oldEvent({ add: function (o) { let l = arr(o); if (l.length) e.add(l) } }, {}) }
  function information(e, kind) {
    let f = function (o, a, b) {
      // REI's had the title between the items and the text
      let lines = b === undefined ? texts(a) : [component(a)].concat(texts(b))
      e.add(o, lines)
    }
    return oldEvent({
      add: f, addItem: f,
      addFluid: function (o, a, b) { LC.say('information on a fluid belongs into the fluid event here; it is left out') },
      addForType: function (type, o, a) { f(o, a) }
    }, {})
  }
  function subtypes(e) {
    return oldEvent({
      registerInterpreter: function (item, f) { e.register(item, function (s) { return f(s) }) },
      useNBT: function (items) { e.useComponents(items) },
      useNBTKey: function (items, key) { e.register(items, function (s) { let n = LC.nbt(s); return n === null ? '' : String(n.get(key)) }) }
    }, {})
  }
  function categories(e) {
    let remove = function () { e.remove(rest(arguments, 0)) }
    let filter = function () { LC.say('removing recipe categories by a filter function does nothing here; name the categories') }
    return oldEvent({ remove: remove, yeet: remove, removeIf: filter, yeetIf: filter }, { categories: function () { return [] }, categoryIds: function () { return [] } })
  }
  function removedRecipes(e) {
    let remove = function (category, ids) { if (ids === undefined) e.remove(arr(category)); else e.removeFromCategory(category, rest(arguments, 1)) }
    return oldEvent({ remove: remove, yeet: remove }, { categories: function () { return [] }, categoryIds: function () { return [] } })
  }
  function groups(e, kind) {
    let g = function (id, title, o) { e.group(o, id, component(title)) }
    let other = function () { LC.say('this way of grouping entries is not carried over') }
    return oldEvent({
      groupItems: g, groupFluids: g, groupSameItem: g, groupSameFluid: g,
      groupItemsByTag: function (id, title, tag) { g(id, title, '#' + LC.tag(String(tag))) },
      groupFluidsByTag: function (id, title, tag) { g(id, title, '#' + LC.tag(String(tag))) },
      groupEntries: function (id, title, type, o) { g(id, title, o) },
      groupItemsIf: other, groupFluidsIf: other, groupEntriesIf: other, groupAnyIf: other
    }, {})
  }
  const jei = {
    hideItems: viewer('removeEntriesCompletely', 'item', hide), hideFluids: viewer('removeEntriesCompletely', 'fluid', hide),
    hideCustom: function () { LC.say('hiding entries of other types in the recipe viewer is not carried over') },
    addItems: viewer('addEntries', 'item', add), addFluids: viewer('addEntries', 'fluid', add),
    information: viewer('addInformation', 'item', information), subtypes: viewer('registerSubtypes', 'item', subtypes),
    removeCategories: plain('removeCategories', categories), removeRecipes: plain('removeRecipes', removedRecipes)
  }
  const rei = {
    hide: viewer('removeEntriesCompletely', null, hide), add: viewer('addEntries', null, add), information: jei.information,
    removeCategories: jei.removeCategories, removeRecipes: jei.removeRecipes, groupEntries: viewer('groupEntries', 'item', groups)
  }

  // ---- data, assets and loot --------------------------------------------------------------------------------------------------------------------------
  function files(side, stage) {
    return function (handler) {
      let register = side === 'data' ? N.ServerEvents.generateData : N.ClientEvents.generateAssets
      register(stage, LC.guard(function (out) {
        run(handler, LC.answers(function (k) {
          if (k === 'add' || k === 'addJson') return function (id, content) { LC.file(out, side, String(id), content) }
          if (k === 'addLang' || k === 'addStencil') return function () { LC.say(k + ' is not carried over') }
          return out[k]
        }))
      }))
    }
  }
  function count(n) {
    if (typeof n === 'number') return n
    let l = arr(n)
    if (l.length === 2) return { type: 'minecraft:uniform', min: l[0], max: l[1] }
    return l.length === 1 && typeof l[0] === 'number' ? l[0] : n.n !== undefined && n.p !== undefined ? { type: 'minecraft:binomial', n: n.n, p: n.p }
      : n.min !== undefined ? { type: 'minecraft:uniform', min: n.min, max: n.max } : n
  }
  /** The conditions and functions every part of a loot table took. */
  function part(self, functions, conditions) {
    let when = function (o) { conditions().push(o); return self }
    let then = function (o) { functions().push(o); return self }
    self.addCondition = when
    self.randomChance = function (c) { return when({ condition: 'minecraft:random_chance', chance: c }) }
    self.randomChanceWithLooting = function (c, m) { return when({ condition: 'minecraft:random_chance_with_looting', chance: c, looting_multiplier: m }) }
    self.survivesExplosion = function () { return when({ condition: 'minecraft:survives_explosion' }) }
    self.killedByPlayer = function () { return when({ condition: 'minecraft:killed_by_player' }) }
    self.entityProperties = function (who, p) { return when({ condition: 'minecraft:entity_properties', entity: String(who), predicate: p }) }
    self.entityScores = function (who, s) {
      let scores = {}
      LC.keys(s).forEach(function (k) { scores[k] = count(s[k]) })
      return when({ condition: 'minecraft:entity_scores', entity: String(who), scores: scores })
    }
    self.addFunction = then
    self.addConditionalFunction = function (f) {
      let made = null, only = []
      let c = part({}, function () { return { push: function (o) { made = o } } }, function () { return only })
      f(c)
      if (made !== null) { made.conditions = only; then(made) }
      return self
    }
    self.count = function (n) { return then({ function: 'minecraft:set_count', count: count(n) }) }
    self.enchantWithLevels = function (n, treasure) { return then({ function: 'minecraft:enchant_with_levels', levels: count(n), treasure: !!treasure }) }
    self.enchantRandomly = function (ids) { return then({ function: 'minecraft:enchant_randomly', enchantments: arr(ids).map(String) }) }
    self.nbt = function (tag) { return then({ function: 'minecraft:set_nbt', tag: LC.nbtText(tag) }) }
    self.furnaceSmelt = function () { return then({ function: 'minecraft:furnace_smelt' }) }
    self.lootingEnchant = function (n, limit) { return then({ function: 'minecraft:looting_enchant', count: count(n), limit: limit === undefined ? 0 : limit }) }
    self.damage = function (n) { return then({ function: 'minecraft:set_damage', damage: count(n) }) }
    self.name = function (t, who) { let o = { function: 'minecraft:set_name', name: LC.textJson(component(t)) }; if (!nothing(who)) o.entity = String(who); return then(o) }
    self.copyName = function (source) { return then({ function: 'minecraft:copy_name', source: String(source) }) }
    self.lootTable = function (id, seed) { let o = { function: 'minecraft:set_loot_table', name: String(id) }; if (seed) o.seed = seed; return then(o) }
    return self
  }
  function entry(json) {
    let e = part({ json: json }, function () { return json.functions || (json.functions = []) }, function () { return json.conditions || (json.conditions = []) })
    e.weight = function (n) { json.weight = n; return e }
    e.quality = function (n) { json.quality = n; return e }
    return e
  }
  function pool() {
    let fs = [], cs = []
    let p = part({ rolls: 1, bonusRolls: null, entries: [] }, function () { return fs }, function () { return cs })
    p.conditions = cs; p.functions = fs
    p.setUniformRolls = function (a, b) { p.rolls = { type: 'minecraft:uniform', min: a, max: b } }
    p.setBinomialRolls = function (n, q) { p.rolls = { type: 'minecraft:binomial', n: n, p: q } }
    p.addEntry = function (json) { p.entries.push(json); return entry(json) }
    p.addEmpty = function (weight) { return p.addEntry({ type: 'minecraft:empty' }).weight(weight) }
    p.addLootTable = function (id) { return p.addEntry({ type: 'minecraft:loot_table', name: String(id) }) }
    p.addTag = function (tag, expand) { return p.addEntry({ type: 'minecraft:tag', name: LC.tag(String(tag).replace('#', '')), expand: !!expand }) }
    p.addItem = function (item, weight, n) {
      let stack = N.Item.of(item)
      if (stack.isEmpty()) return entry({})
      let e = p.addEntry({ type: 'minecraft:item', name: String(stack.id) })
      if (weight !== undefined && weight >= 0) e.weight(weight)
      if (nothing(n) && stack.count > 1) n = stack.count
      if (!nothing(n)) e.count(n)
      let nbt = LC.nbt(stack)
      if (nbt !== null) e.nbt(nbt)
      return e
    }
    p.json = function () {
      let j = { rolls: count(p.rolls), entries: p.entries }
      if (!nothing(p.bonusRolls)) j.bonus_rolls = count(p.bonusRolls)
      if (cs.length) j.conditions = cs
      if (fs.length) j.functions = fs
      return j
    }
    return p
  }
  /** A table: what is there already stays as 1.21.1 has it, what the script adds is brought into that shape. */
  function table(type, before, f) {
    let had = { pools: [], functions: [], conditions: [] }
    if (!nothing(before)) { let o = N.JsonUtils.toObject(before); ['pools', 'functions', 'conditions'].forEach(function (k) { had[k] = arr(o[k]) }) }
    let pools = [], fs = [], cs = []
    let t = part({ type: type, customId: null }, function () { return fs }, function () { return cs })
    t.addPool = function (g) { let p = pool(); g(p); pools.push(p.json()) }
    t.clearPools = function () { had.pools = []; pools = [] }
    t.clearFunctions = function () { had.functions = []; fs = [] }
    t.clearConditions = function () { had.conditions = []; cs = [] }
    getter(t, 'pools', function () { return had.pools.concat(pools) })
    f(t)
    let json = LC.lootJson({ type: t.type, pools: pools, functions: fs, conditions: cs })
    let now = N.JsonUtils.toObject(json)
    let all = { type: t.type }
    let own = { pools: arr(now.pools), functions: arr(now.functions), conditions: arr(now.conditions) }
    LC.keys(own).forEach(function (k) { let l = had[k].concat(own[k]); if (l.length || k === 'pools') all[k] = l })
    return { id: t.customId, json: all }
  }
  function loot(type, folder, own) {
    return function (handler) {
      LC.loot(function (tables) {
        let path = function (id) { id = withNamespace(id); return folder === '' ? id : id.replace(':', ':' + folder + '/') }
        let put = function (id, json) { tables.put(path(id), LC.toJson(json)) }
        let build = function (id, f) { let t = table(type, null, f); put(nothing(t.id) ? id : t.id, t.json) }
        let modify = function (id, f) { put(id, table(type, tables.get(path(id)), f).json) }
        let e = {
          addJson: function (id, json) { tables.put(path(id), LC.lootJson(json)) }, modify: modify, removeAll: function () { tables.removeAll(folder) },
          getType: function () { return type }, getDirectory: function () { return folder }
        }
        own(e, build, modify)
        handler(e)
      })
    }
  }
  const lootEvents = {
    genericLootTables: loot('minecraft:generic', '', function (e, build) { e.addGeneric = build }),
    blockLootTables: loot('minecraft:block', 'blocks', function (e, build, modify) {
      let ids = function (blocks, f) { arr(LC.blockIds(blocks)).forEach(function (id) { if (String(id) !== 'minecraft:air') f(String(id)) }) }
      e.addBlock = function (blocks, f) { ids(blocks, function (id) { build(id, f) }) }
      e.build = e.addBlock
      e.modifyBlock = function (blocks, f) { ids(blocks, function (id) { modify(id, f) }) }
      e.addSimpleBlock = function (blocks, item) {
        ids(blocks, function (id) { build(id, function (t) { t.addPool(function (p) { p.addItem(item === undefined ? id : item); p.survivesExplosion() }) }) })
      }
    }),
    entityLootTables: loot('minecraft:entity', 'entities', function (e, build, modify) { e.addEntity = build; e.modifyEntity = modify }),
    giftLootTables: loot('minecraft:gift', 'gameplay/hero_of_the_village', function (e, build) { e.addGift = build }),
    fishingLootTables: loot('minecraft:fishing', 'gameplay/fishing', function (e, build) { e.addFishing = build }),
    chestLootTables: loot('minecraft:chest', 'chests', function (e, build) { e.addChest = build })
  }

  // ---- world generation: files of a data pack ---------------------------------------------------------------------------------------------------------
  let made = 0
  const biomeCategories = {
    nether: 'minecraft:is_nether', the_end: 'minecraft:is_end', taiga: 'minecraft:is_taiga', extreme_hills: 'minecraft:is_mountain', mountain: 'minecraft:is_mountain', jungle: 'minecraft:is_jungle',
    mesa: 'minecraft:is_badlands', savanna: 'minecraft:is_savanna', forest: 'minecraft:is_forest', ocean: 'minecraft:is_ocean', river: 'minecraft:is_river', beach: 'minecraft:is_beach',
    plains: 'c:is_plains', icy: 'c:is_icy', desert: 'c:is_desert', swamp: 'c:is_swamp', mushroom: 'c:is_mushroom', underground: 'c:is_underground'
  }
  /** A biome filter as the JSON of a biome set, or null for none. */
  function biomes(f) {
    if (nothing(f) || f === '*') return { type: 'neoforge:any' }
    if (f === '-') return null
    if (typeof f === 'string') {
      if (f.charAt(0) === '/') { LC.say('a biome filter by a pattern is not carried over: ' + f); return null }
      if (f.charAt(0) === '#' || f.charAt(0) === '^' || f.charAt(0) === '$') {
        let name = f.substring(1)
        return '#' + (name.indexOf(':') < 0 && has(biomeCategories, name) ? biomeCategories[name] : LC.tag(withNamespace(name)))
      }
      return withNamespace(f)
    }
    if (LC.isList(f)) {
      let l = arr(f).map(biomes).filter(function (b) { return b !== null })
      return l.length === 0 ? null : l.length === 1 ? l[0] : { type: 'neoforge:or', values: l }
    }
    let all = []
    if (!nothing(f.values)) {
      let v = biomes(f.values)
      if (f.blacklist) return v === null ? { type: 'neoforge:any' } : { type: 'neoforge:not', value: v }
      return v
    }
    if (!nothing(f.or)) all.push(biomes(f.or))
    if (!nothing(f.not)) { let n = biomes(f.not); all.push(n === null ? { type: 'neoforge:any' } : { type: 'neoforge:not', value: n }) }
    if (!nothing(f.id)) all.push(biomes(String(f.id)))
    if (!nothing(f.type)) all.push(biomes(String(f.type)))
    if (!nothing(f.tag)) all.push('#' + LC.tag(String(f.tag)))
    if (!nothing(f.category)) all.push(biomes('#' + f.category))
    if (all.indexOf(null) >= 0) return null
    return all.length === 0 ? { type: 'neoforge:any' } : all.length === 1 ? all[0] : { type: 'neoforge:and', values: all }
  }
  function step(s, other) { return nothing(s) ? other : String(s).toLowerCase() }
  function modifier(json) { LC.later('kubejs:neoforge/biome_modifier/old_' + (++made) + '.json', json) }
  function feature(id, where, layer, config, placement) {
    let at = biomes(where)
    if (at === null) return
    id = nothing(id) ? 'kubejs:old_feature_' + (++made) : withNamespace(id, 'kubejs')
    LC.later(id.replace(':', ':worldgen/configured_feature/') + '.json', config)
    LC.later(id.replace(':', ':worldgen/placed_feature/') + '.json', { feature: id, placement: placement })
    modifier({ type: 'neoforge:add_features', biomes: at, features: id, step: layer })
  }
  const anchors = {
    absolute: function (y) { return { absolute: y } }, aboveBottom: function (y) { return { above_bottom: y } }, belowTop: function (y) { return { below_top: y } },
    bottom: function () { return { above_bottom: 0 } }, top: function () { return { below_top: 0 } }
  }
  function rule(o) {
    if (typeof o === 'string') return o.charAt(0) === '#' ? { predicate_type: 'minecraft:tag_match', tag: LC.tag(o.substring(1)) } : { predicate_type: 'minecraft:block_match', block: withNamespace(o) }
    return o
  }
  function between(kind) {
    return function (a, b) {
      let at = function (v) { return typeof v === 'number' ? { absolute: v } : v }
      this.height = { type: 'minecraft:' + kind, min_inclusive: at(a), max_inclusive: at(b) }
      return this
    }
  }
  function ore() {
    let o = {
      id: null, worldgenLayer: null, biomes: null, noSurface: 0, squared$: false, count$: 1, chance$: 0, targets: [], block: null, retrogen: 0,
      height: { type: 'minecraft:uniform', min_inclusive: { absolute: 0 }, max_inclusive: { absolute: 64 } },
      addTarget: function (r, state) { o.targets.push({ target: rule(r), state: LC.stateJson(state) }) },
      uniformHeight: between('uniform'), triangleHeight: between('trapezoid')
    }
    LC.keys(anchors).forEach(function (k) { if (k !== 'absolute') o[k] = anchors[k] })
    // each of these was a method and a property at once
    both(o, 'count', function (a, b) { o.count$ = b === undefined ? a : { type: 'minecraft:uniform', min_inclusive: a, max_inclusive: b }; return o })
    both(o, 'chance', function (n) { o.chance$ = n; return o })
    both(o, 'squared', function (v) { o.squared$ = v === undefined ? true : !!v; return o })
    both(o, 'size', function (n) { o.size$ = n; return o })
    o.size$ = 9
    // 1.16.5's names
    o.biomes = { values: [], blacklist: true }
    o.spawnsIn = { values: [], blacklist: false }
    return o
  }
  function heightOf(o) {
    if (o.minHeight === undefined && o.maxHeight === undefined) return o.height
    return { type: 'minecraft:uniform', min_inclusive: { absolute: o.minHeight || 0 }, max_inclusive: { absolute: o.maxHeight === undefined ? 64 : o.maxHeight } }
  }
  const worldgenAdd = {
    addOre: function (f) {
      let o = ore()
      f(o)
      if (!nothing(o.block) && o.targets.length === 0) {
        let into = arr(o.spawnsIn.values);
        (into.length ? into : ['#minecraft:stone_ore_replaceables', '#minecraft:deepslate_ore_replaceables']).forEach(function (r) {
          o.addTarget(String(r).replace('#minecraft:base_stone_overworld', '#minecraft:base_stone_overworld'), o.block)
        })
      }
      if (o.targets.length === 0) return
      let size = o.clusterMaxSize === undefined ? o.size$ : o.clusterMaxSize
      let n = o.clusterCount === undefined ? o.count$ : o.clusterCount
      let p = []
      if (n !== 1) p.push({ type: 'minecraft:count', count: n })
      if (o.chance$ > 0) p.push({ type: 'minecraft:rarity_filter', chance: o.chance$ })
      if (o.squared$) p.push({ type: 'minecraft:in_square' })
      p.push({ type: 'minecraft:height_range', height: heightOf(o) })
      p.push({ type: 'minecraft:biome' })
      feature(o.id, o.biomes, step(o.worldgenLayer, 'underground_ores'),
        { type: 'minecraft:ore', config: { size: size, discard_chance_on_air_exposure: o.noSurface === true ? 1 : o.noSurface || 0, targets: o.targets } }, p)
    },
    addLake: function (f) {
      let l = { id: null, worldgenLayer: null, biomes: null, fluid: 'minecraft:water', barrier: 'minecraft:stone', chance: 20 }
      setter(l, 'inner', function (v) { l.fluid = v }); setter(l, 'outer', function (v) { l.barrier = v }); setter(l, 'block', function (v) { l.fluid = v })
      f(l)
      let simple = function (b) { return { type: 'minecraft:simple_state_provider', state: LC.stateJson(b) } }
      let p = l.chance > 0 ? [{ type: 'minecraft:rarity_filter', chance: l.chance }] : []
      p.push({ type: 'minecraft:in_square' }, { type: 'minecraft:heightmap', heightmap: 'WORLD_SURFACE_WG' }, { type: 'minecraft:biome' })
      feature(l.id, l.biomes, step(l.worldgenLayer, 'lakes'), { type: 'minecraft:lake', config: { fluid: simple(l.fluid), barrier: simple(l.barrier) } }, p)
    },
    addSpawn: function (a, b, c) {
      let s = { category: 'creature', biomes: null, weight: 10, entity: null, minCount: 4, maxCount: 4 }
      if (isFn(a)) a(s)
      else {
        let given = c === undefined ? { where: null, text: String(b) } : { where: a, text: String(c) }
        let m = /^([\w.:\/-]+)\*\((\d+)-(\d+)\):(\d+)$/.exec(given.text)
        if (m === null) return LC.say('not a spawn: ' + given.text)
        s.biomes = given.where; s.entity = m[1]; s.minCount = Number(m[2]); s.maxCount = Number(m[3]); s.weight = Number(m[4])
      }
      let at = biomes(s.biomes)
      if (at !== null && !nothing(s.entity)) modifier({ type: 'neoforge:add_spawns', biomes: at, spawners: { type: withNamespace(s.entity), weight: s.weight, minCount: s.minCount, maxCount: s.maxCount } })
    },
    addFeatureJson: function (where, id, json) {
      if (json === undefined) { json = id; id = json.id }
      if (nothing(json.feature)) feature(id, where, 'surface_structures', json, [])
      else feature(id, where, 'surface_structures', json.feature, arr(json.placement))
    }
  }
  function removeFeatures(where, layer, ids) {
    let at = biomes(where)
    if (at === null || ids.length === 0) return
    let json = { type: 'neoforge:remove_features', biomes: at, features: ids }
    if (layer !== null) json.steps = layer
    modifier(json)
  }
  const worldgenRemove = {
    removeFeatureById: function (a, b, c) {
      if (c === undefined) removeFeatures(null, step(a, null), arr(b).map(function (id) { return withNamespace(id) }))
      else removeFeatures(a, step(b, null), arr(c).map(function (id) { return withNamespace(id) }))
    },
    removeOres: function (f) {
      let o = { worldgenLayer: null, blocks: [], biomes: null }
      f(o)
      let ids = []
      arr(LC.blockIds(o.blocks)).forEach(function (b) {
        let l = arr(LC.oreFeatures(String(b)))
        if (l.length === 0) LC.say('no ore feature is known to place ' + b + '; use removeFeatureById')
        l.forEach(function (id) { ids.push(id) })
      })
      removeFeatures(o.biomes, null, ids)
    },
    removeAllFeatures: function () { LC.say('removeAllFeatures has no counterpart; name the features in removeFeatureById') },
    removeSpawns: function (f) {
      let o = { biomes: null, mobs: null }
      f(o)
      let ids = []
      arr(o.mobs === null || LC.isList(o.mobs) || typeof o.mobs === 'string' ? o.mobs : nothing(o.mobs.values) ? o.mobs.id || o.mobs.type : o.mobs.values).forEach(function (m) {
        m = String(m)
        if (m.charAt(0) === '#' || m.charAt(0) === '/' || m === '*') LC.say('removing spawns by category or pattern is not carried over: ' + m)
        else ids.push(withNamespace(m))
      })
      let at = biomes(o.biomes)
      if (at !== null && ids.length) modifier({ type: 'neoforge:remove_spawns', biomes: at, entity_types: ids })
    },
    removeAllSpawns: function () { LC.say('removeAllSpawns is not carried over') },
    printFeatures: function () {}, printFiltered: function () {}, printFeaturesForType: function () {}, printSpawns: function () {}
  }
  function worldgen(own) {
    return function (handler) {
      N.StartupEvents.postInit(LC.guard(function () { run(handler, oldEvent(own, { anchors: function () { return anchors } })) }))
    }
  }

  // ---- event groups ---------------------------------------------------------------------------------------------------------------------------------
  function to(group, event) { return function () { let a = argsOf(arguments); a[a.length - 1] = LC.guard(a[a.length - 1]); return LC.call(N[group][event], N[group], a) } }
  function none(what) { return function () { LC.say(what) } }
  function command(id, handler) { N.ServerEvents.basicCommand(id, LC.guard(handler)) }
  const tagsOf = function (registry) { return function (handler) { N.ServerEvents.tags(registry, LC.guard(handler)) } }
  const own = {
    ItemEvents: { tooltip: tooltip, armorTierRegistry: armorTiers },
    BlockEvents: {},
    EntityEvents: { hurt: to('EntityEvents', 'beforeHurt') },
    ServerEvents: {
      highPriorityData: files('data', 'last'), lowPriorityData: files('data', 'before_mods'), customCommand: command,
      specialRecipeSerializers: to('ServerEvents', 'specialRecipeSerializers')
    },
    ClientEvents: {
      highPriorityAssets: files('assets', 'last'), generateAssets: function (a, b) { return b === undefined ? files('assets', 'before_mods')(a) : N.ClientEvents.generateAssets(a, LC.guard(b)) },
      init: function (handler) { run(handler, oldEvent({}, {})) },
      paintScreen: none('painting on the screen from a script is not carried over'), painterUpdated: none('painting on the screen from a script is not carried over')
    },
    StartupEvents: { recipeSchemaRegistry: none('recipe schemas are registered by server scripts in 1.21.1; this handler does nothing') },
    WorldgenEvents: { add: worldgen(worldgenAdd), remove: worldgen(worldgenRemove) },
    JEIEvents: jei, REIEvents: rei,
    LevelEvents: {}, PlayerEvents: {}, NetworkEvents: { fromServer: to('NetworkEvents', 'dataReceived'), fromClient: to('NetworkEvents', 'dataReceived') }
  }
  LC.keys(lootEvents).forEach(function (k) { own.ServerEvents[k] = lootEvents[k] })
  if (isServer) LC.forgetLoot()
  let names = arr(LC.groups())
  LC.keys(own).forEach(function (g) { if (names.indexOf(g) < 0) names.push(g) })
  names.forEach(function (g) { api[g] = LC.group(g, N[g], has(own, g) ? own[g] : null) })

  // ---- onEvent('name', handler) of 1.18.2 and before ----------------------------------------------------------------------------------------------------
  function registry(id) { return function (handler) { N.StartupEvents.registry(id, LC.guard(handler)) } }
  const S = 'ServerEvents', P = 'PlayerEvents', B = 'BlockEvents', I = 'ItemEvents', E = 'EntityEvents', L = 'LevelEvents', C = 'ClientEvents'
  const old = {
    'init': to('StartupEvents', 'init'), 'postinit': to('StartupEvents', 'postInit'),
    'recipes': to(S, 'recipes'), 'server.datapack.recipes': to(S, 'recipes'), 'recipes.after_load': to(S, 'afterRecipes'), 'recipes.compostables': to(S, 'compostableRecipes'),
    'recipes.serializer.special.flag': to(S, 'specialRecipeSerializers'), 'recipes.type_registry': none('recipe types are described by data in 1.21.1; this handler does nothing'),
    'item.tags': tagsOf('item'), 'block.tags': tagsOf('block'), 'fluid.tags': tagsOf('fluid'), 'entity_type.tags': tagsOf('entity_type'),
    'tags.items': tagsOf('item'), 'tags.blocks': tagsOf('block'), 'tags.fluids': tagsOf('fluid'), 'tags.entity_types': tagsOf('entity_type'),
    'item.registry': registry('item'), 'block.registry': registry('block'), 'fluid.registry': registry('fluid'), 'sound.registry': registry('sound_event'),
    'item.registry.tool_tiers': to(I, 'toolTierRegistry'), 'item.registry.armor_tiers': own.ItemEvents.armorTierRegistry,
    'item.tooltip': tooltip, 'client.item_tooltip': tooltip, 'item.modification': to(I, 'modification'), 'block.modification': to(B, 'modification'),
    'item.model_properties': to(I, 'modelProperties'),
    'item.right_click': to(I, 'rightClicked'), 'item.right_click_empty': to(I, 'firstRightClicked'), 'item.left_click': to(I, 'firstLeftClicked'), 'item.entity_interact': to(I, 'entityInteracted'),
    'item.pickup': to(I, 'canPickUp'), 'item.toss': to(I, 'dropped'), 'item.crafted': to(I, 'crafted'), 'item.smelted': to(I, 'smelted'), 'item.destroyed': to(I, 'destroyed'), 'item.food_eaten': to(I, 'foodEaten'),
    'block.right_click': to(B, 'rightClicked'), 'block.left_click': to(B, 'leftClicked'), 'block.place': to(B, 'placed'), 'block.break': to(B, 'broken'), 'block.drops': to(B, 'drops'),
    'entity.spawned': to(E, 'spawned'), 'entity.check_spawn': to(E, 'checkSpawn'), 'entity.death': to(E, 'death'), 'entity.hurt': to(E, 'beforeHurt'), 'entity.attack': to(E, 'beforeHurt'), 'entity.drops': to(E, 'drops'),
    'player.logged_in': to(P, 'loggedIn'), 'player.logged_out': to(P, 'loggedOut'), 'player.tick': to(P, 'tick'), 'player.chat': to(P, 'chat'), 'player.advancement': to(P, 'advancement'),
    'player.inventory.opened': to(P, 'inventoryOpened'), 'player.inventory.closed': to(P, 'inventoryClosed'), 'player.inventory.changed': to(P, 'inventoryChanged'),
    'player.chest.opened': to(P, 'chestOpened'), 'player.chest.closed': to(P, 'chestClosed'),
    'server.load': to(S, 'loaded'), 'server.unload': to(S, 'unloaded'), 'server.tick': to(S, 'tick'), 'command.registry': to(S, 'commandRegistry'), 'command.run': to(S, 'command'),
    'server.datapack.high_priority': own.ServerEvents.highPriorityData, 'server.datapack.low_priority': own.ServerEvents.lowPriorityData,
    'server.datapack.first': own.ServerEvents.highPriorityData, 'server.datapack.last': own.ServerEvents.lowPriorityData,
    'generic.loot_tables': lootEvents.genericLootTables, 'block.loot_tables': lootEvents.blockLootTables, 'entity.loot_tables': lootEvents.entityLootTables,
    'gift.loot_tables': lootEvents.giftLootTables, 'fishing.loot_tables': lootEvents.fishingLootTables, 'chest.loot_tables': lootEvents.chestLootTables,
    'client.init': own.ClientEvents.init, 'client.tick': to(C, 'tick'), 'client.logged_in': to(C, 'loggedIn'), 'client.logged_out': to(C, 'loggedOut'),
    'client.debug_info.left': to(C, 'leftDebugInfo'), 'client.debug_info.right': to(C, 'rightDebugInfo'), 'client.generate_assets': own.ClientEvents.generateAssets,
    'jei.hide.items': jei.hideItems, 'jei.hide.fluids': jei.hideFluids, 'jei.hide.custom': jei.hideCustom, 'jei.add.items': jei.addItems, 'jei.add.fluids': jei.addFluids,
    'jei.information': jei.information, 'jei.subtypes': jei.subtypes, 'jei.remove.categories': jei.removeCategories, 'jei.remove.recipes': jei.removeRecipes,
    'rei.hide.items': jei.hideItems, 'rei.hide.fluids': jei.hideFluids, 'rei.add.items': jei.addItems, 'rei.add.fluids': jei.addFluids, 'rei.information': jei.information,
    'rei.remove.categories': jei.removeCategories, 'rei.remove.recipes': jei.removeRecipes, 'rei.group': rei.groupEntries,
    'worldgen.add': own.WorldgenEvents.add, 'worldgen.remove': own.WorldgenEvents.remove
  };
  ['world', 'level'].forEach(function (w) {
    old[w + '.load'] = to(L, 'loaded'); old[w + '.unload'] = to(L, 'unloaded'); old[w + '.tick'] = to(L, 'tick')
    old[w + '.explosion.pre'] = to(L, 'beforeExplosion'); old[w + '.explosion.post'] = to(L, 'afterExplosion')
  })
  const prefixes = [
    ['server.datapack.tags.', function (rest, h) { onEvent('tags.' + rest, h) }],
    ['tags.', function (rest, h) { tagsOf(rest.replace('.', '/'))(h) }],
    ['server.custom_command.', function (rest, h) { command(rest, h) }],
    ['player.data_from_server.', function (rest, h) { N.NetworkEvents.dataReceived(rest, LC.guard(h)) }],
    ['player.data_from_client.', function (rest, h) { N.NetworkEvents.dataReceived(rest, LC.guard(h)) }]
  ]
  // Events other mods' add-ons posted under a dotted name and post as a group now
  const posted = { 'ponder.tag': ['Ponder', 'tags'], 'ponder.registry': ['Ponder', 'registry'], 'morejs.villager.trades': ['MoreJS', 'villagerTrades'], 'morejs.wanderer.trades': ['MoreJS', 'wandererTrades'], 'lootjs': ['LootJS', 'modifiers'] }
  function onEvent(name, handler) {
    arr(name).forEach(function (n) {
      n = String(n)
      if (has(old, n)) return old[n](handler)
      if (has(posted, n) && !nothing(N[posted[n][0]])) return N[posted[n][0]][posted[n][1]](LC.guard(handler))
      for (let i = 0; i < prefixes.length; i++) if (n.indexOf(prefixes[i][0]) === 0) return prefixes[i][1](n.substring(prefixes[i][0].length), handler)
      let dot = n.lastIndexOf('.')
      if (dot > 0 && n.substring(dot) === '.registry') return registry(n.substring(0, dot).replace('.', '/'))(handler)
      if (dot > 0 && n.substring(dot) === '.tags') return tagsOf(n.substring(0, dot).replace('.', '/'))(handler)
      LC.say("the event '" + n + "' does not exist here (it was removed, or its add-on is not installed)")
    })
  }
  api.onEvent = onEvent
  api.events = { listen: onEvent }
  api.onForgeEvent = function (type, handler) { return N.NativeEvents.onEvent(type, LC.guard(handler)) }
  api.ForgeEvents = over(N.NativeEvents, {
    onEvent: function (a, b, c) { return c === undefined ? N.NativeEvents.onEvent(a, LC.guard(b)) : N.NativeEvents.onEvent(a, b, LC.guard(c)) },
    onGenericEvent: none('generic events do not exist in NeoForge; this handler does nothing')
  })
})
