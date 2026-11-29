package net.guizhanss.gcereborn.items.machines;

import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import io.github.thebusybiscuit.slimefun5.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun5.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun5.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun5.core.machines.MachineProcessor;
import io.github.thebusybiscuit.slimefun5.implementation.operations.CraftingOperation;
import io.github.thebusybiscuit.slimefun5.libraries.dough.inventory.InvUtils;

import me.mrCookieSlime.Slimefun.Objects.SlimefunItem.abstractItems.MachineRecipe;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;

import net.guizhanss.gcereborn.GeneticChickengineering;
import net.guizhanss.gcereborn.core.services.ConfigurationService;
import net.guizhanss.gcereborn.items.GCEItems;
import net.guizhanss.gcereborn.utils.ChickenUtils;
import net.guizhanss.gcereborn.utils.CompatUtils;
import net.guizhanss.gcereborn.utils.GuiItems;

public class PrivateCoop extends AbstractMachine {

    public PrivateCoop(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe);
    }

    @Override
    @Nonnull
    public ItemStack getProgressBar() {
        return GCEItems.POCKET_CHICKEN.clone().item();
    }

    @Override
    protected void tick(@Nonnull Block b) {
        super.tick(b);

        MachineProcessor<CraftingOperation> processor = getMachineProcessor();
        if (processor.getOperation(b) != null) {
            if (ThreadLocalRandom.current().nextDouble() < 0.25) {
                Location l = CompatUtils.centerLocation(b.getLocation());
                CompatUtils.spawnParticle(l.add(0, 0.5, 0), "HEART", 2, 0.2, 0, 0.2);
            }
            BlockMenu inv = BlockStorage.getInventory(b);
            // Check if parent chickens have been removed
            if (this.getParentSlots(inv).size() != 2) {
                processor.endOperation(b);
                inv.replaceExistingItem(INFO_SLOT, GuiItems.BLACK_PANE);
            }
        }
    }

    @Nonnull
    private List<Integer> getParentSlots(@Nonnull BlockMenu inv) {
        List<Integer> parentSlots = new LinkedList<>();
        for (int slot : getInputSlots()) {
            ItemStack parent = inv.getItemInSlot(slot);
            if (parent == null) {
                // A missing slot can never yield two parents - bail early.
                return parentSlots;
            }
            if (ChickenUtils.isPocketChicken(parent) && ChickenUtils.isAdult(parent)) {
                parentSlots.add(slot);
            }
        }
        return parentSlots;
    }

    @Override
    @Nullable
    protected MachineRecipe findNextRecipe(@Nonnull BlockMenu menu) {
        ConfigurationService config = GeneticChickengineering.getConfigService();
        List<Integer> parentSlots = getParentSlots(menu);
        if (parentSlots.size() != 2) {
            return null;
        }
        List<ItemStack> parents = new LinkedList<>();
        for (int parentSlot : parentSlots) {
            parents.add(menu.getItemInSlot(parentSlot));
        }

        ItemStack baby = ChickenUtils.breed(parents.get(0), parents.get(1));
        if (baby == null) {
            // Shouldn't ever be here, just in case
            return null;
        }
        MachineRecipe recipe = new MachineRecipe(
            config.isTest() ? 1 : 60,
            new ItemStack[] {parents.get(0), parents.get(1)},
            new ItemStack[] {baby}
        );
        Inventory inv = menu.toInventory();

        inv.setMaxStackSize(1);
        if (!InvUtils.fitAll(inv, recipe.getOutput(), getOutputSlots())) {
            return null;
        }

        if (GeneticChickengineering.getConfigService().isPainEnabled()) {
            for (int parentSlot : parentSlots) {
                ItemStack parent = menu.getItemInSlot(parentSlot);
                if (!ChickenUtils.survivesPain(parent) && !GeneticChickengineering.getConfigService().isPainDeathEnabled()) {
                    return null;
                }
                ChickenUtils.possiblyHarm(parent);
                if (ChickenUtils.getHealth(parent) <= 0d) {
                    menu.consumeItem(parentSlot);
                    CompatUtils.playSound(menu.getLocation(), "ENTITY_CHICKEN_DEATH", 1f, 1f);
                    return null;
                }
            }
        }

        return recipe;
    }
}
