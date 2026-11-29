package io.github.schntgaispock.gastronomicon.core.listeners;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.github.schntgaispock.gastronomicon.Gastronomicon;
import io.github.schntgaispock.gastronomicon.api.trees.TreeStructure;
import net.guizhanss.guizhanlib.slimefuncn.utils.NewBlockStorageUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.BlockState;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.StructureGrowEvent;

public class TreeGrowthListener implements Listener {

    private static boolean firingProtectionCheck = false;

    public static void setup() {
        Bukkit.getPluginManager().registerEvents(new TreeGrowthListener(), Gastronomicon.getInstance());
    }

    @EventHandler(ignoreCancelled = true)
    public void onTreeGrow(StructureGrowEvent e) {
        if (firingProtectionCheck) {
            // 我们自己发出的保护检查事件，不处理
            return;
        }
        Location l = e.getLocation();
        if (!NewBlockStorageUtil.hasBlock(l)) {
            return;
        }
        var blockData = NewBlockStorageUtil.getBlock(l);
        final String sapling = blockData.getSfId();
        final TreeStructure tree = TreeStructure.getLoadedTrees().get(sapling);
        if (tree == null) {
            return;
        }

        e.setCancelled(true);

        final Set<Location> allowed = checkProtection(e, tree);
        if (allowed == null || !allowed.contains(l.getBlock().getLocation())) {
            // 保护插件整体拒绝（例如不在任何岛上），或者连树干根部都不允许：树苗保持原样
            return;
        }

        NewBlockStorageUtil.removeBlock(l);

        Gastronomicon.getInstance().getScheduler().run(() -> {
            try {
                tree.build(l, sapling, block -> allowed.contains(block.getLocation()));
            } catch (NullPointerException | IllegalArgumentException err) {
                err.printStackTrace();
            }
        });
    }

    /**
     * 树木是自己放方块的（原事件已取消），保护插件（BentoBox 的 TREES_GROWING_OUTSIDE_RANGE、WorldGuard 等）
     * 看不到实际生成的方块，树会越过岛屿保护范围。这里把要改动的方块放进一个新的 StructureGrowEvent 交给它们检查，
     * 只放置检查后仍留在列表里的方块。
     *
     * @return 允许改动的位置；事件被取消时返回 null
     */
    private static Set<Location> checkProtection(StructureGrowEvent e, TreeStructure tree) {
        final Location l = e.getLocation();
        final List<BlockState> planned = tree.plan(l);
        final StructureGrowEvent check = new StructureGrowEvent(l, e.getSpecies(), e.isFromBonemeal(), e.getPlayer(), planned);
        firingProtectionCheck = true;
        try {
            Bukkit.getPluginManager().callEvent(check);
        } finally {
            firingProtectionCheck = false;
        }
        if (check.isCancelled()) {
            return null;
        }
        final Set<Location> allowed = new HashSet<>();
        for (BlockState state : check.getBlocks()) {
            allowed.add(state.getLocation());
        }
        return allowed;
    }
}
