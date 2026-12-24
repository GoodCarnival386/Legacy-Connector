package legacyconnector.v1_7_10.net.minecraft.entity.passive;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityAgeable;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.village.MerchantRecipeList;
import net.minecraft.world.entity.LivingEntity;
import org.kylebeep.legacyconnector.v1_7_10.bridge.VillagerBridge;

/** A modern villager as the 1.7.10 class: numeric professions (vanilla 0-4, mods' registered ids) and its trades. */
public class EntityVillager extends EntityAgeable implements legacyconnector.v1_7_10.net.minecraft.entity.INpc,
        legacyconnector.v1_7_10.net.minecraft.entity.IMerchant {
    /** The trade chance curve vanilla uses when it builds trade offers (mods reflect it: FiskHeroes). */
    public static float adjustProbability(float probability) {
        float f = probability + 0.3F;
        return f > 0.9F ? 0.9F - (f - 0.9F) : f;
    }

    /** Item -> {@code Tuple(min, max)} count of the item a villager buys for one emerald. */
    public static final java.util.Map villagersSellingList = new java.util.HashMap();
    /** Item -> {@code Tuple(min, max)} emerald price (negative: items per emerald) of an item a villager sells. */
    public static final java.util.Map blacksmithSellingList = new java.util.HashMap();

    /** Adds, with {@code chance}, a trade where the villager buys {@code item} (count from {@link #villagersSellingList}) for an emerald. */
    public static void func_146091_a(MerchantRecipeList list, legacyconnector.v1_7_10.net.minecraft.item.Item item, java.util.Random random,
            float chance) {
        if (random.nextFloat() < chance) {
            list.add(new legacyconnector.v1_7_10.net.minecraft.village.MerchantRecipe(
                    new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(item, mcc$roll(villagersSellingList, item, random), 0),
                    legacyconnector.v1_7_10.net.minecraft.init.Items.emerald));
        }
    }

    /** Adds, with {@code chance}, a trade where the villager sells {@code item} for emeralds (price from {@link #blacksmithSellingList}). */
    public static void func_146089_b(MerchantRecipeList list, legacyconnector.v1_7_10.net.minecraft.item.Item item, java.util.Random random,
            float chance) {
        if (random.nextFloat() < chance) {
            int price = mcc$roll(blacksmithSellingList, item, random);
            var emerald = legacyconnector.v1_7_10.net.minecraft.init.Items.emerald;
            var buy = new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(emerald, price < 0 ? 1 : price, 0);
            var sell = new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(item, price < 0 ? -price : 1, 0);
            list.add(new legacyconnector.v1_7_10.net.minecraft.village.MerchantRecipe(buy, sell));
        }
    }

    /** A count in the item's {@code Tuple(min, max)} range of {@code table} (1 if the item has none), as vanilla rolls it. */
    private static int mcc$roll(java.util.Map table, Object item, java.util.Random random) {
        if (!(table.get(item) instanceof legacyconnector.v1_7_10.net.minecraft.util.Tuple t)
                || !(t.getFirst() instanceof Integer min) || !(t.getSecond() instanceof Integer max)) {
            return 1;
        }
        return min >= max ? min : min + random.nextInt(max - min);
    }

    public EntityVillager(legacyconnector.v1_7_10.net.minecraft.world.World world) {
        this(world, 0);
    }

    public EntityVillager(legacyconnector.v1_7_10.net.minecraft.world.World world, int profession) {
        super(world);
        // a view of a villager that is there already keeps what that one is
        if (!mcc$existingNativeView()) setProfession(profession);
    }

    protected EntityVillager(LivingEntity modern) {
        super(modern);
    }

    /**
     * Phantom: the trades the villager offers. Trade handlers of mods add to it directly (instead of to the list they are given, from which the
     * villager picks): while they run it is a list of its own, whose entries the villager then offers.
     */
    @Deprecated
    public MerchantRecipeList buyingList;
    private MerchantRecipeList mcc$added;
    private boolean mcc$collecting;

    public static MerchantRecipeList mcc$get$buyingList(EntityVillager e) {
        var v = e.villager();
        return v == null || e.mcc$collecting ? e.mcc$added : VillagerBridge.recipesOf(v);
    }

    public static void mcc$set$buyingList(EntityVillager e, MerchantRecipeList list) {
        var v = e.villager();
        if (v == null || e.mcc$collecting) e.mcc$added = list;
        else VillagerBridge.replaceOffers(v, list);
    }

    /** Runs trade handlers and returns what they added to {@code buyingList} (null: nothing). */
    public MerchantRecipeList mcc$collectTrades(Runnable handlers) {
        if (mcc$collecting) return null;
        mcc$collecting = true;
        mcc$added = null;
        try {
            handlers.run();
            return mcc$added;
        } finally {
            mcc$collecting = false;
            mcc$added = null;
        }
    }

    private net.minecraft.world.entity.npc.Villager villager() {
        return mcc$entity instanceof net.minecraft.world.entity.npc.Villager v ? v : null;
    }

    /**
     * 1.7.10's private {@code addDefaultEquipmentAndRecipies(int)} (mods call it by reflection to give a villager its trades): the villager
     * makes the trades of its profession and level as it does when it levels up, with the legacy trade handlers run on them.
     */
    private void addDefaultEquipmentAndRecipies(int count) {
        var v = villager();
        if (v != null && !v.level().isClientSide()) v.updateTrades();
    }

    /** A mod's villager, no view of one of the game's: its profession is in watcher slot 16, as in 1.7.10. */
    private boolean mcc$own() {
        return dataWatcher != null && (mcc$entity == null || mcc$hosted());
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(16, Integer.valueOf(0));
    }

    /** The emeralds it has taken. */
    private int wealth;

    public int getProfession() {
        var v = villager();
        return v == null ? mcc$own() ? dataWatcher.getWatchableObjectInt(16) : 0 : VillagerBridge.idOf(v.getVillagerData().getProfession());
    }

    public void setProfession(int id) {
        var v = villager();
        if (v == null) {
            if (mcc$own()) dataWatcher.updateObject(16, Integer.valueOf(id));
            return;
        }
        var profession = VillagerBridge.professionOf(id);
        if (profession == null) return;
        v.setVillagerData(v.getVillagerData().setProfession(profession));
        org.kylebeep.legacyconnector.core.entity.LegacyProfessions.keep(v);
    }

    public MerchantRecipeList getRecipes(EntityPlayer player) {
        var v = villager();
        MerchantRecipeList list = v == null ? mcc$added == null ? new MerchantRecipeList() : mcc$added : VillagerBridge.recipesOf(v);
        return org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSitesWorld.tradeList(list, player); // 1.7.10 coremods filtered the list per player
    }

    public EntityPlayer getCustomer() {
        var v = villager();
        var p = v == null ? null : v.getTradingPlayer();
        return p == null ? null : (EntityPlayer) org.kylebeep.legacyconnector.v1_7_10.bridge.EntityBridge.wrap(p);
    }

    public boolean isTrading() {
        var v = villager();
        return v != null && v.isTrading();
    }

    public boolean isPlayerStatusEnabled() {
        return true;
    }

    public void setCustomer(EntityPlayer player) {
        var v = villager();
        if (v != null) v.setTradingPlayer(player == null ? null : player.mcc$player());
    }

    /** Client: the offers the server sent (a vanilla villager receives them itself). */
    public void setRecipes(MerchantRecipeList recipes) {
    }

    /** A trade was made: counts the use of the matching offer (the modern villager rewards it as usual). */
    public void useRecipe(legacyconnector.v1_7_10.net.minecraft.village.MerchantRecipe recipe) {
        var v = villager();
        if (v == null || recipe == null) return;
        recipe.incrementToolUses();
        var sell = legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$toModern(recipe.getItemToSell());
        for (var offer : v.getOffers()) {
            if (sell != null && net.minecraft.world.item.ItemStack.isSameItemSameComponents(offer.getResult(), sell)) {
                v.notifyTrade(offer);
                return;
            }
        }
    }

    public void verifySellingItem(legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack) {
        var v = villager();
        if (v != null) v.notifyTradeUpdated(stack == null ? net.minecraft.world.item.ItemStack.EMPTY : stack.mcc$modern());
    }

    /**
     * A spawned villager gets a random profession, vanilla's five and the registered ones all equally likely (FML). Up to 1.5.2 it was done here, since 1.6.4 in
     * {@code onSpawnWithEgg}, which calls this: a 1.5.2 villager that overrides this method keeps the profession it chooses.
     */
    @Override
    public void initCreature() {
        super.initCreature();
        legacyconnector.v1_7_10.cpw.mods.fml.common.registry.VillagerRegistry.applyRandomTrade(this, mcc$world().rand);
        // without a job site and without experience the modern villager would lose it again (as VillagerBridge.spawn)
        var v = villager();
        if (v != null && v.getVillagerXp() < 1) v.setVillagerXp(1);
    }

    /** A child of the same (vanilla) kind. */
    @Override
    public EntityVillager createChild(EntityAgeable mate) {
        EntityVillager child = new EntityVillager(mcc$world());
        child.onSpawnWithEgg(null);
        return child;
    }

    public boolean isMating;
    public boolean isLookingForHome;

    private boolean mcc$playing;
    private boolean mcc$willingToMate;

    /** Whether the villager (a child) is playing with other children (set by {@code EntityAIPlay}; modern villagers have no such state). */
    public boolean isPlaying() {
        return mcc$playing;
    }

    public void setPlaying(boolean playing) {
        this.mcc$playing = playing;
    }

    /**
     * Whether the villager has the food to breed (3 bread, or 12 potatoes or carrots, in its inventory). With {@code refresh} the
     * inventory is looked at again when the villager was not willing before.
     */
    public boolean getIsWillingToMate(boolean refresh) {
        if (!mcc$willingToMate && refresh && villager() != null) {
            boolean food = false;
            var inventory = villager().getInventory();
            for (int i = 0; i < inventory.getContainerSize() && !food; i++) {
                var stack = inventory.getItem(i);
                if (stack.isEmpty()) continue;
                if (stack.is(net.minecraft.world.item.Items.BREAD) && stack.getCount() >= 3) food = true;
                else if ((stack.is(net.minecraft.world.item.Items.POTATO) || stack.is(net.minecraft.world.item.Items.CARROT)) && stack.getCount() >= 12) food = true;
            }
            mcc$willingToMate = food;
        }
        return mcc$willingToMate;
    }

    public void setIsWillingToMate(boolean willing) {
        this.mcc$willingToMate = willing;
    }

    public boolean isMating() {
        return isMating;
    }

    public void setMating(boolean mating) {
        this.isMating = mating;
    }

    /** The villager goes looking for a village house (the modern villager finds its own home). */
    public void setLookingForHome() {
        this.isLookingForHome = true;
    }

    /** 1.7.10: the task AI (mods' subclasses inherit it: their walking speed follows the move helper). */
    @Override
    public boolean isAIEnabled() {
        return true;
    }

    /** 1.7.10: a villager never despawns. */
    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public void writeEntityToNBT(legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        if (mcc$keepsOwn(tag)) return;
        tag.setInteger("Profession", getProfession());
        tag.setInteger("Riches", wealth);
        var offers = mcc$get$buyingList(this);
        if (offers != null) tag.setTag("Offers", offers.getRecipiesAsTags());
    }

    @Override
    public void readEntityFromNBT(legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (mcc$keepsOwn(tag, "Profession")) return;
        setProfession(tag.getInteger("Profession"));
        wealth = tag.getInteger("Riches");
        if (tag.hasKey("Offers", 10)) mcc$set$buyingList(this, new MerchantRecipeList(tag.getCompoundTag("Offers")));
    }
}
