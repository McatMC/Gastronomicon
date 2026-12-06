package top.miaomc.lab;

import io.github.schntgaispock.gastronomicon.core.slimefun.items.seeds.CropSeed;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.java.JavaPlugin;

/** Isolated-server fixture for actual crop data, flow events and item drops. */
public final class CropHarvestCheck extends JavaPlugin implements Listener {
    private final List<Item> spawned = new ArrayList<>();
    private Block target;
    private boolean deny;

    @Override public void onEnable() { Bukkit.getPluginManager().registerEvents(this, this); }

    @EventHandler(priority = EventPriority.HIGH)
    public void protect(BlockFromToEvent event) {
        if (deny && event.getToBlock().equals(target)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void dropped(ItemSpawnEvent event) {
        if (target != null && event.getLocation().getWorld().equals(target.getWorld())) spawned.add(event.getEntity());
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        try {
            World world = Bukkit.createWorld(new WorldCreator("tg_crop_checks").generator(new ChunkGenerator() {}).generateStructures(false));
            CropSeed seed = Slimefun.getRegistry().getAllSlimefunItems().stream().filter(CropSeed.class::isInstance)
                    .map(CropSeed.class::cast).filter(s -> s.getDisplayBlock() == Material.WHEAT).findFirst().orElseThrow();
            for (int scenario = 0; scenario < 3; scenario++) {
                deny = scenario == 2;
                boolean mature = scenario != 1;
                Block source = world.getBlockAt(0, 80, 0);
                target = source.getRelative(BlockFace.EAST);
                target.getRelative(BlockFace.DOWN).setType(Material.FARMLAND, false);
                source.setType(Material.WATER, false);
                target.setType(Material.WHEAT, false);
                Ageable age = (Ageable) target.getBlockData();
                age.setAge(mature ? age.getMaximumAge() : 0);
                target.setBlockData(age, false);
                Slimefun.getDatabaseManager().getBlockDataController().createBlock(target.getLocation(), seed.getId());
                Bukkit.getPluginManager().callEvent(new BlockFromToEvent(source, BlockFace.EAST));
                if (deny) {
                    require(target.getType() == Material.WHEAT && spawned.isEmpty(), "Protected crop was changed");
                } else {
                    require(target.getType() == Material.AIR, "Crop was not harvested");
                    int seeds = 0, produce = 0;
                    for (Item entity : spawned) {
                        SlimefunItem item = SlimefunItem.getByItem(entity.getItemStack());
                        require(item != null, "Unexpected vanilla crop drop");
                        if (item.getId().equals(seed.getId())) seeds += entity.getItemStack().getAmount();
                        else produce += entity.getItemStack().getAmount();
                        // CraftWorld.dropItemNaturally offsets each horizontal axis by [-0.25, 0.25].
                        require(Math.abs(entity.getLocation().getX() - target.getX()) <= 0.250001,
                                "Drop not centered on crop: " + entity.getLocation());
                    }
                    require(seeds == (mature ? 2 : 1), "Seed count=" + seeds);
                    require(produce == (mature ? 1 : 0), "Produce count=" + produce);
                }
                getLogger().info("PASS crop mature=" + mature + " protected=" + deny + " drops=" + spawned.size());
                spawned.forEach(Item::remove);
                spawned.clear();
                Slimefun.getDatabaseManager().getBlockDataController().removeBlock(target.getLocation());
                target.setType(Material.AIR, false);
                source.setType(Material.AIR, false);
            }
            sender.sendMessage("PASS: mature harvest, immature seeds only, protected crop unchanged");
        } catch (Exception error) {
            getLogger().log(java.util.logging.Level.SEVERE, "Crop harvest regression failed", error);
            sender.sendMessage("FAIL: " + error);
        } finally {
            spawned.forEach(Item::remove);
            spawned.clear();
            target = null;
        }
        return true;
    }

    private void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}
