package net.guizhanss.gcereborn.items.machines;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import io.github.thebusybiscuit.slimefun5.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun5.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun5.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun5.libraries.dough.inventory.InvUtils;

import me.mrCookieSlime.Slimefun.Objects.SlimefunItem.abstractItems.MachineRecipe;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;

import net.guizhanss.gcereborn.GeneticChickengineering;
import net.guizhanss.gcereborn.core.services.ConfigurationService;
import net.guizhanss.gcereborn.items.GCEItems;
import net.guizhanss.gcereborn.utils.ChickenUtils;

public class RestorationChamber extends AbstractMachine {

    public RestorationChamber(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe);
    }

    @Override
    @Nonnull
    public ItemStack getProgressBar() {
        return GCEItems.POCKET_CHICKEN.clone().item();
    }

    @Override
    @Nullable
    protected MachineRecipe findNextRecipe(@Nonnull BlockMenu menu) {
        ConfigurationService config = GeneticChickengineering.getConfigService();
        ItemStack chicken = null;
        ItemStack seed = null;
        int chickenSlot = -1;
        int seedSlot = -1;
        for (int slot : getInputSlots()) {
            ItemStack item = menu.getItemInSlot(slot);

            if (item == null || item.getType() == Material.AIR) {
                continue;
            }

            if (ChickenUtils.isPocketChicken(item)) {
                chicken = item;
                chickenSlot = slot;
            } else if (ChickenUtils.isFood(item)) {
                seed = item;
                seedSlot = slot;
            }
        }

        if (chicken == null || seed == null) {
            return null;
        }

        double health = ChickenUtils.getHealth(chicken);
        int seedAmount = seed.getAmount();
        int toConsume = 0;
        while (seedAmount > 0 && health < 4d) {
            seedAmount--;
            toConsume++;
            health = health + 0.25;
        }
        if (toConsume == 0) {
            return null;
        }
        ItemStack recipeSeeds = seed.clone();
        recipeSeeds.setAmount(toConsume);
        ItemStack recipeChick = chicken.clone();
        ChickenUtils.heal(recipeChick, toConsume * 0.25);
        MachineRecipe recipe = new MachineRecipe(
            config.isTest() ? 1 : config.getHealRate() * toConsume,
            new ItemStack[] {recipeSeeds, chicken.clone()},
            new ItemStack[] {recipeChick}
        );
        if (!InvUtils.fitAll(menu.toInventory(), recipe.getOutput(), getOutputSlots())) {
            return null;
        }
        menu.consumeItem(chickenSlot);
        menu.consumeItem(seedSlot, toConsume);
        return recipe;
    }
}
