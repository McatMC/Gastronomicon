package io.github.schntgaispock.gastronomicon.core.slimefun.items.workstations.manual;

import java.util.Arrays;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import io.github.mooy1.infinitylib.core.AddonConfig;
import io.github.mooy1.infinitylib.machines.MenuBlock;
import io.github.schntgaispock.gastronomicon.Gastronomicon;
import io.github.schntgaispock.gastronomicon.core.slimefun.GastroGroups;
import io.github.schntgaispock.gastronomicon.core.slimefun.GastroStacks;
import io.github.schntgaispock.gastronomicon.core.slimefun.items.food.GastroFood;
import io.github.schntgaispock.gastronomicon.core.slimefun.items.food.SimpleGastroFood;
import io.github.schntgaispock.gastronomicon.util.item.GastroKeys;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.utils.ChatUtils;
import lombok.Getter;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;

@Getter
public class ChefAndroidTrainer extends MenuBlock {

    protected static final int[] BACKGROUND_SLOTS = {
        0, 1, 2, 3, 4, 5, 6, 7, 8,
        9, 17,
        18, 19, 20, 21, 23, 24, 25, 26
    };

    protected static final int[] INPUT_BORDER_SLOTS = { 10, 12 };
    protected static final int[] OUTPUT_BORDER_SLOTS = { 14, 16 };
    protected static final int[] FOOD_BORDER_SLOTS = { 4 };
    protected static final int FOOD_SLOT = 13;
    protected static final int TRAIN_SLOT = 22;

    private final int[] inputSlots = new int[] { 11 };
    private final int[] outputSlots = new int[] { 15 };

    public ChefAndroidTrainer(SlimefunItemStack item, ItemStack[] recipe) {
        super(GastroGroups.BASIC_MACHINES, item, RecipeType.ENHANCED_CRAFTING_TABLE, recipe);
    }

    // 原来写的 onBlockBreak() 在 InfinityLib MenuBlock 里不存在（死代码），中间食物格的物品在破坏时丢失
    @Override
    protected void onBreak(BlockBreakEvent e, BlockMenu menu) {
        super.onBreak(e, menu);
        menu.dropItems(menu.getLocation(), FOOD_SLOT);
    }

    @Override
    protected void setup(BlockMenuPreset preset) {
        preset.drawBackground(BACKGROUND_ITEM, BACKGROUND_SLOTS);
        preset.drawBackground(GastroStacks.MENU_ANDROID_BORDER, INPUT_BORDER_SLOTS);
        preset.drawBackground(OUTPUT_BORDER, OUTPUT_BORDER_SLOTS);
        preset.drawBackground(GastroStacks.MENU_FOOD_BORDER, FOOD_BORDER_SLOTS);
        preset.drawBackground(GastroStacks.MENU_TRAIN_BUTTON, new int[] { TRAIN_SLOT });
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void onNewInstance(BlockMenu menu, Block b) {
        super.onNewInstance(menu, b);

        menu.addMenuClickHandler(TRAIN_SLOT, (player, slot, item, action) -> {
            final ItemStack input = menu.getItemInSlot(getInputSlots()[0]);
            if (input == null || input.getAmount() <= 0 || input.getType() == Material.AIR)
                return false;
            // 只能训练厨师机器人（旧代码对任意物品都会写入食物标记，电力厨房也只看这个标记）
            final SlimefunItem inputItem = SlimefunItem.getByItem(input);
            if (inputItem == null || !GastroStacks.CHEF_ANDROID.getItemId().equals(inputItem.getId())) {
                Gastronomicon.sendMessage(player, "&e需要在左侧栏位放置厨师机器人");
                return false;
            }

            final ItemStack foodItem = menu.getItemInSlot(FOOD_SLOT);
            if (foodItem == null) {
                Gastronomicon.sendMessage(player, "&e需要在中间的栏位放置有效的食物");
                return false;
            }

            if (menu.getItemInSlot(getOutputSlots()[0]) != null) {
                Gastronomicon.sendMessage(player, "输出空间已满!");
                return false;
            }

            final SlimefunItem sfItem = SlimefunItem.getByItem(foodItem);
            if (sfItem == null) {
                Gastronomicon.sendMessage(player, "&e需要在中间的栏位放置有效的食物");
                return false;
            } else if (sfItem instanceof final SimpleGastroFood food) {
                final String name;
                final String id;
                if (food instanceof final GastroFood gFood) {
                    if (gFood.isPerfect()) {
                        id = food.getId().replace("GN_PERFECT_", "GN_");
                        final SlimefunItem regularItem = SlimefunItem.getById(id);
                        if (regularItem == null) {
                            Gastronomicon.sendMessage(player, "&e需要在中间的栏位放置有效的食物");
                            return false;
                        }
                        name = regularItem.getItemName();
                    } else {
                        name = food.getItemName();
                        id = food.getId();
                    }
                    final AddonConfig playerData = Gastronomicon.getInstance().getPlayerData();
                    final String proficiencyPath = player.getUniqueId() + ".proficiencies." + id;
                    final int proficiency = playerData.getInt(proficiencyPath, 0);
                    final int threshold = Gastronomicon.config().getInt("proficiency-threshold");

                    if (proficiency < threshold) {
                        Gastronomicon.sendMessage(player, "&e你对这道食物还不够熟练! 需要: " + proficiency + "/" + threshold);
                        return false;
                    }
                } else {
                    name = food.getItemName();
                    id = food.getId();
                }
                final ItemStack modified = input.asOne();
                input.subtract(1);
                modified.setLore(Arrays.asList("§7" + ChatUtils.removeColorCodes(name)));
                final ItemMeta meta = modified.getItemMeta();
                final PersistentDataContainer pdc = meta.getPersistentDataContainer();
                pdc.set(GastroKeys.CHEF_ANDROID_FOOD, PersistentDataType.STRING, id);
                modified.setItemMeta(meta);
                menu.pushItem(modified, getOutputSlots());
            }

            return false;
        });
    }

}
