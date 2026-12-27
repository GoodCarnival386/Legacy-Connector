package legacyconnector.vb1_7_3.net.minecraft.world.biome;

/** Identity-bearing Beta biome constants for the ModLoader spawn API. Custom biomes need a native biome bridge. */
public class Biome {
    public static final Biome RAINFOREST=new Biome("Rainforest","jungle");
    public static final Biome SWAMPLAND=new Biome("Swampland","swamp");
    public static final Biome SEASONAL_FOREST=new Biome("Seasonal Forest","forest");
    public static final Biome FOREST=new Biome("Forest","forest");
    public static final Biome SAVANNA=new Biome("Savanna","savanna");
    public static final Biome SHRUBLAND=new Biome("Shrubland","plains");
    public static final Biome TAIGA=new Biome("Taiga","taiga");
    public static final Biome DESERT=new Biome("Desert","desert");
    public static final Biome PLAINS=new Biome("Plains","plains");
    public static final Biome ICE_DESERT=new Biome("Ice Desert","snowy_plains");
    public static final Biome TUNDRA=new Biome("Tundra","snowy_plains");
    public static final Biome HELL=new Biome("Hell","nether_wastes");
    /** No biome of today: the End's would bring its obsidian towers, crystals and endermen. A dimension that has it gets a native biome of its own. */
    public static final Biome SKY=new Biome("Sky",null);
    public java.util.List<EntitySpawnGroup> spawnableMonsters=new java.util.ArrayList<>();
    public java.util.List<EntitySpawnGroup> spawnablePassive=new java.util.ArrayList<>();
    public java.util.List<EntitySpawnGroup> spawnableWaterCreatures=new java.util.ArrayList<>();
    public String name;
    /** The colour on a map of the biomes, and one nothing reads: no leaf or grass took these. */
    public int grassColor,foliageColor=5169201;
    public byte topBlockId=2,soilBlockId=3;
    private boolean snow;
    private final String modern;
    /** One of the game's own, not a mod's. */
    private final boolean game;
    protected Biome(){modern=null;game=false;}
    private Biome(String name,String modern){
        this.name=name;this.modern=modern;game=true;
        for(var group:legacyconnector.vb1_7_3.net.minecraft.entity.SpawnGroup.values())getSpawnableEntities(group).addAll(mcc$gameSpawns(group));
        if(name.equals("Desert")||name.equals("Ice Desert"))topBlockId=soilBlockId=12;
        int[] colors=switch(name){
            case "Rainforest"->new int[]{588342,2094168};case "Swampland"->new int[]{522674,9154376};case "Seasonal Forest"->new int[]{10215459};
            case "Forest"->new int[]{353825,5159473};case "Savanna"->new int[]{14278691};case "Shrubland"->new int[]{10595616};case "Taiga"->new int[]{3060051,8107825};
            case "Desert"->new int[]{16421912};case "Plains"->new int[]{16767248};case "Ice Desert"->new int[]{16772499,12899129};case "Tundra"->new int[]{5762041,12899129};
            case "Hell"->new int[]{16711680};default->new int[]{8421631};
        };
        grassColor=colors[0];if(colors.length>1)foliageColor=colors[1];
        snow=name.equals("Taiga")||name.equals("Ice Desert")||name.equals("Tundra");
        hasRain=!name.equals("Desert")&&!name.equals("Ice Desert")&&!name.equals("Hell")&&!name.equals("Sky");
    }
    /**
     * What Beta's own lists of this biome held. The lists show it to mods; the game spawns by its own rules, and only
     * what a mod changes in them becomes a rule ({@code SpawnRulesB173}). A mod's own biome starts empty here, while Beta gave it these too.
     */
    public final java.util.List<EntitySpawnGroup> mcc$gameSpawns(legacyconnector.vb1_7_3.net.minecraft.entity.SpawnGroup group){
        var out=new java.util.ArrayList<EntitySpawnGroup>();
        if(!game)return out;
        boolean hell=name.equals("Hell"),sky=name.equals("Sky");
        switch(group){
            case MONSTER->{
                if(hell){out.add(new EntitySpawnGroup(legacyconnector.vb1_7_3.net.minecraft.entity.mob.GhastEntity.class,10));out.add(new EntitySpawnGroup(legacyconnector.vb1_7_3.net.minecraft.entity.mob.PigZombieEntity.class,10));}
                else if(!sky)for(var type:java.util.List.of(legacyconnector.vb1_7_3.net.minecraft.entity.mob.SpiderEntity.class,legacyconnector.vb1_7_3.net.minecraft.entity.mob.ZombieEntity.class,
                        legacyconnector.vb1_7_3.net.minecraft.entity.mob.SkeletonEntity.class,legacyconnector.vb1_7_3.net.minecraft.entity.mob.CreeperEntity.class,
                        legacyconnector.vb1_7_3.net.minecraft.entity.mob.SlimeEntity.class))out.add(new EntitySpawnGroup(type,10));
            }
            case CREATURE->{
                if(!hell&&!sky){
                    out.add(new EntitySpawnGroup(legacyconnector.vb1_7_3.net.minecraft.entity.passive.SheepEntity.class,12));
                    out.add(new EntitySpawnGroup(legacyconnector.vb1_7_3.net.minecraft.entity.passive.PigEntity.class,10));
                }
                if(!hell)out.add(new EntitySpawnGroup(legacyconnector.vb1_7_3.net.minecraft.entity.passive.ChickenEntity.class,10));
                if(!hell&&!sky)out.add(new EntitySpawnGroup(legacyconnector.vb1_7_3.net.minecraft.entity.passive.CowEntity.class,8));
                if(name.equals("Forest")||name.equals("Taiga"))out.add(new EntitySpawnGroup(legacyconnector.vb1_7_3.net.minecraft.entity.passive.WolfEntity.class,2));
            }
            case WATER_CREATURE->{if(!hell&&!sky)out.add(new EntitySpawnGroup(legacyconnector.vb1_7_3.net.minecraft.entity.passive.SquidEntity.class,10));}
        }
        return out;
    }
    protected Biome setName(String name){this.name=name;return this;}
    protected Biome setGrassColor(int color){grassColor=color;return this;}
    protected Biome setFoliageColor(int color){foliageColor=color;return this;}
    public java.util.List<EntitySpawnGroup> getSpawnableEntities(legacyconnector.vb1_7_3.net.minecraft.entity.SpawnGroup group){return switch(group){case MONSTER->spawnableMonsters;case CREATURE->spawnablePassive;case WATER_CREATURE->spawnableWaterCreatures;};}
    /** MCP {@code getRandomWorldGenForTrees}: rainforest, forest and taiga have trees of their own, every other biome a large oak now and then. */
    public legacyconnector.vb1_7_3.net.minecraft.world.gen.feature.Feature getRandomTreeFeature(java.util.Random random){
        if(modern!=null&&name.equals("Taiga"))return random.nextInt(3)==0?new legacyconnector.vb1_7_3.net.minecraft.world.gen.feature.PineTreeFeature():new legacyconnector.vb1_7_3.net.minecraft.world.gen.feature.SpruceTreeFeature();
        if(modern!=null&&name.equals("Forest")&&random.nextInt(5)==0)return new legacyconnector.vb1_7_3.net.minecraft.world.gen.feature.BirchTreeFeature();
        int large=modern!=null&&(name.equals("Forest")||name.equals("Rainforest"))?3:10;
        return random.nextInt(large)==0?new legacyconnector.vb1_7_3.net.minecraft.world.gen.feature.LargeOakTreeFeature():new legacyconnector.vb1_7_3.net.minecraft.world.gen.feature.OakTreeFeature();
    }
    protected Biome enableSnow(){snow=true;return this;}
    public boolean canSnow(){return snow;}
    /** Beta's {@code enableRain} flag (obf {@code w}): a mod clears it, through reflection, for a biome where it never rains. */
    public boolean hasRain=true;
    public boolean canRain(){return hasRain&&!snow;}
    public int getSkyColor(float temperature){if(game&&name.equals("Sky"))return 12632319;float t=Math.max(-1,Math.min(1,temperature/3));return java.awt.Color.HSBtoRGB(.62222224F-t*.05F,.5F+t*.1F,1F);}
    public static Biome locateBiome(float temperature,float downfall){
        downfall*=temperature;
        if(temperature<.1F)return TUNDRA;
        if(downfall<.2F){if(temperature<.5F)return TUNDRA;if(temperature<.95F)return SAVANNA;return DESERT;}
        if(downfall>.5F&&temperature<.7F)return SWAMPLAND;
        if(temperature<.5F)return TAIGA;
        if(temperature<.97F)return downfall<.35F?SHRUBLAND:FOREST;
        if(downfall<.45F)return PLAINS;
        return downfall<.9F?SEASONAL_FOREST:RAINFOREST;
    }
    /** In steps of a 63rd, as Beta's table had them; what lies outside 0 to 1, which was an error, counts as the nearest. */
    public static Biome getBiome(double temperature,double downfall){return locateBiome(step(temperature),step(downfall));}
    private static float step(double v){return Math.max(0,Math.min(63,(int)(v*63.0)))/63.0F;}
    public final boolean mcc$ofGame(){return game;}
    public final String mcc$modernBiome(){return modern==null?null:"minecraft:"+modern;}
    public static java.util.List<Biome> mcc$standardBiomes(){return java.util.List.of(RAINFOREST,SWAMPLAND,SEASONAL_FOREST,FOREST,SAVANNA,SHRUBLAND,TAIGA,DESERT,PLAINS,ICE_DESERT,TUNDRA);}
}
