package com.jvprz.spectrobesreforged.datagen;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.block.IncubatorBlock;
import com.jvprz.spectrobesreforged.common.content.block.PrismCubeBlock;
import com.jvprz.spectrobesreforged.common.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/**
 * Item models. A flat item uses the one texture named after it in textures/item or one of its folders;
 * the folder name may also prefix the id ({@code excavation_drill} is {@code excavation/drill}).
 */
final class ModItemModels extends ItemModelProvider {

    private static final List<String> FOLDERS = List.of(
        "", "minerals", "fossil", "prizmod", "serum", "spawn_egg", "parts", "excavation", "mystery_stone"
    );

    /** Placeholders that borrow a vanilla texture until they get their own. */
    private static final Map<String, String> VANILLA = Map.of(
        "neo", "nether_star",
        "relic_crystal", "amethyst_shard"
    );

    /** Hand-made in src/main/resources: the pouch switches model when it holds minerals. */
    private static final Set<String> HAND_MADE = Set.of("mineral_pouch");

    ModItemModels(PackOutput output, ExistingFileHelper files) {
        super(output, SpectrobesReforged.MODID, files);
    }

    @Override
    protected void registerModels() {
        for (var entry : ModItems.ITEMS.getEntries()) {
            String id = entry.getId().getPath();
            if (HAND_MADE.contains(id)) continue;
            Item item = entry.get();
            if (item instanceof BlockItem block && !(block.getBlock() instanceof IncubatorBlock)) {
                String model = block.getBlock() instanceof PrismCubeBlock ? "cubo_prisma" : id;
                withExistingParent(id, modLoc("block/" + model));
            } else {
                getBuilder(id)
                    .parent(new ModelFile.UncheckedModelFile("item/generated"))
                    .texture("layer0", texture(id));
            }
        }
    }

    private ResourceLocation texture(String id) {
        if (VANILLA.containsKey(id)) return mcLoc("item/" + VANILLA.get(id));
        var found = new ArrayList<ResourceLocation>();
        for (String folder : FOLDERS) {
            String dir = folder.isEmpty() ? "item/" : "item/" + folder + "/";
            var names = folder.isEmpty() || !id.startsWith(folder + "_")
                ? List.of(id)
                : List.of(id, id.substring(folder.length() + 1));
            for (String name : names) {
                var texture = modLoc(dir + name);
                if (existingFileHelper.exists(texture, PackType.CLIENT_RESOURCES, ".png", "textures")) found.add(texture);
            }
        }
        if (found.size() != 1) throw new IllegalStateException("Item " + id + " needs exactly one texture, found " + found);
        return found.get(0);
    }
}
