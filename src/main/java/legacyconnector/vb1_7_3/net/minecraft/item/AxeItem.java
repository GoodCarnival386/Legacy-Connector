package legacyconnector.vb1_7_3.net.minecraft.item;

import legacyconnector.vb1_7_3.net.minecraft.block.Block;

/** Original axe type and effective-block list. */
public class AxeItem extends ToolItem {
    /** The game's own list, which the tools share: mods put a longer one here and into the tools by reflection. */
    private static Block[] axeEffectiveBlocks=effectiveBlocks(5,47,17,54);
    protected AxeItem(int id,ToolMaterial material){this(id,material,false);}
    private AxeItem(int id,ToolMaterial material,boolean vanillaView){super(id,3,material,axeEffectiveBlocks,vanillaView);}
    public static AxeItem mcc$vanilla(int id,ToolMaterial material){return new AxeItem(id,material,true);}
}
