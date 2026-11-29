package io.github.schntgaispock.gastronomicon.api.trees;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.guizhanss.guizhanlib.slimefuncn.utils.NewBlockStorageUtil;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import io.github.schntgaispock.gastronomicon.Gastronomicon;
import io.github.schntgaispock.gastronomicon.util.NumberUtil;
import io.github.schntgaispock.gastronomicon.util.item.HeadTextures;
import io.github.thebusybiscuit.slimefun4.libraries.dough.skins.PlayerHead;
import io.github.thebusybiscuit.slimefun4.libraries.dough.skins.PlayerSkin;
import io.github.thebusybiscuit.slimefun4.utils.tags.SlimefunTag;
import lombok.Getter;
import lombok.ToString;

@Getter
@ToString
public final class TreeStructure {

    private static final ObjectMapper JSONObjectMapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    private static final String TREE_SCHEMATIC_PATH = "plugins/Gastronomicon/schematics/";

    private static final @Getter Map<String, TreeStructure> loadedTrees = new HashMap<>();

    public static void loadTrees() {
        final File treePath = new File(TREE_SCHEMATIC_PATH);
        for (File treeFile : treePath.listFiles()) {
            try {
                final TreeStructure tree = JSONObjectMapper.readValue(treeFile, TreeStructure.class);
                loadedTrees.put(tree.getSapling(), tree);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        Gastronomicon.info("已加载所有树木结构");
    }

    private final int[][][] blocks;
    private final String sapling;
    private final String fruit;
    private final String[] palette;
    private final int[] root; // [x, z]
    private final String fruitTexture;

    public TreeStructure(
        @JsonProperty("blocks") int[][][] blocks,
        @JsonProperty("sapling") String sapling,
        @JsonProperty("fruit") String fruit,
        @JsonProperty("palette") String[] palette,
        @JsonProperty("root") int[] root
    ) {
        this.blocks = blocks;
        this.sapling = sapling;
        this.fruit = fruit;
        this.palette = palette;
        this.root = root;

        this.fruitTexture = switch (fruit) { // how tf do you get texture from an item
            case "GN_BANANA" -> HeadTextures.BANANA;
            case "GN_LYCHEE" -> HeadTextures.LYCHEE;
            case "GN_VANILLA_BEANS" -> HeadTextures.VANILLA;
            default -> null;
        };
    }

    public void build(Location l, String sapling) {
        build(l, sapling, null);
    }

    /**
     * 计算这棵树在 l 处生长时会改动的方块（只包含可替换的位置，与 {@link #build} 的判定一致），用于生长前交给保护插件检查。
     */
    public List<BlockState> plan(Location l) {
        final List<BlockState> states = new ArrayList<>();
        forEachTarget(l, (b, id) -> {
            if (!canReplace(b, l)) return;
            final BlockState state = b.getState();
            state.setType(id == 1 ? Material.PLAYER_HEAD : Material.valueOf(getPalette()[id - 2]));
            states.add(state);
        });
        return states;
    }

    /**
     * @param filter 不为 null 时只放置 filter 返回 true 的方块（保护插件拒绝的位置跳过）
     */
    public void build(Location l, String sapling, @Nullable Predicate<Block> filter) {
        forEachTarget(l, (b, id) -> {
            // 只替换空气/可替换方块，不覆盖箱子、机器等已有方块
            if (!canReplace(b, l)) return;
            if (filter != null && !filter.test(b)) return;
            if (id == 1) {
                b.setType(Material.PLAYER_HEAD);
                if (fruitTexture != null) PlayerHead.setSkin(b, PlayerSkin.fromBase64(fruitTexture), false);
                NewBlockStorageUtil.createBlock(b, getFruit());
            } else {
                final String palette = getPalette()[id - 2];
                if (palette.endsWith("LEAVES") && NumberUtil.flip(0.1))
                    NewBlockStorageUtil.createBlock(b, sapling);
                b.setType(Material.valueOf(palette));
            }
        });
    }

    private void forEachTarget(Location l, BiConsumer<Block, Integer> action) {
        final int[][][] structure = getBlocks();
        final int root[] = getRoot();

        for (int y = 0; y < structure.length; y++) {
            for (int z = 0; z < structure[0].length; z++) {
                for (int x = 0; x < structure[0][0].length; x++) {
                    int id = structure[y][z][x];
                    if (id == 0) continue;
                    int newX = l.getBlockX() + x - root[0];
                    int newY = l.getBlockY() + y;
                    int newZ = l.getBlockZ() + z - root[1];
                    action.accept(l.getWorld().getBlockAt(newX, newY, newZ), id);
                }
            }
        }
    }

    /**
     * 空气、树苗、非实心且不可交互的方块（草、花、水等）可以被树替换；
     * 带 Slimefun 数据的方块（树苗自身位置除外）一律不替换，避免覆盖其他作物/机器。
     */
    private static boolean canReplace(Block b, Location saplingLocation) {
        final Material type = b.getType();
        final boolean replaceable = type.isAir() || Tag.SAPLINGS.isTagged(type)
            || (!type.isSolid() && !type.isInteractable() && !SlimefunTag.UNBREAKABLE_MATERIALS.isTagged(type));
        if (!replaceable) return false;
        final Location loc = b.getLocation();
        return loc.equals(saplingLocation.getBlock().getLocation()) || !NewBlockStorageUtil.hasBlock(loc);
    }
}
