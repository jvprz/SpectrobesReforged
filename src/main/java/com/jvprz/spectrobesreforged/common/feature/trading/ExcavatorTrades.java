package com.jvprz.spectrobesreforged.common.feature.trading;

import com.jvprz.spectrobesreforged.common.registry.ModMineralLoot;
import com.jvprz.spectrobesreforged.common.registry.ModVillagers;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;

/** Two distinct mineral costs: no emerald conversion loop or sale of special minerals. */
public final class ExcavatorTrades {

    private static final List<String> FAMILIES = List.of("coronium", "aurorium", "flashium");

    public record Recipe(
        String material,
        String gradeA,
        int minA,
        int maxA,
        String gradeB,
        int minB,
        int maxB,
        int uses,
        int xp
    ) {}

    public static List<Recipe> recipes(int level) {
        return switch (level) {
            case 1 -> List.of(
                new Recipe("metalium", "c", 28, 36, "b", 12, 16, 2, 5),
                new Recipe("metalium", "b", 20, 26, "c", 24, 32, 2, 5)
            );
            case 2 -> List.of(
                new Recipe("marble", "b", 24, 32, "b", 16, 20, 2, 10),
                new Recipe("marble", "c", 40, 48, "a", 8, 12, 2, 10)
            );
            case 3 -> List.of(
                new Recipe("titanium", "a", 20, 26, "b", 24, 32, 1, 15),
                new Recipe("metalium", "b", 16, 20, "c", 20, 26, 3, 15)
            );
            case 4 -> List.of(
                new Recipe("marble", "a", 10, 14, "b", 16, 20, 2, 20),
                new Recipe("titanium", "a", 18, 24, "b", 20, 28, 1, 20)
            );
            case 5 -> List.of(
                new Recipe("titanium", "a_plus", 8, 12, "a", 12, 16, 1, 30),
                new Recipe("marble", "a_plus", 6, 8, "b", 16, 20, 2, 30)
            );
            default -> List.of();
        };
    }

    public static VillagerTrades.ItemListing listing(Recipe recipe, int variant) {
        return (merchant, random) -> {
            // Each villager consistently prefers a family; the second variant swaps the pair.
            int specialty = Math.floorMod(merchant.getUUID().hashCode(), FAMILIES.size());
            String familyA = FAMILIES.get((specialty + variant) % 3);
            String familyB = FAMILIES.get((specialty + variant + 1) % 3);
            int countA = recipe.minA() + random.nextInt(recipe.maxA() - recipe.minA() + 1);
            int countB = recipe.minB() + random.nextInt(recipe.maxB() - recipe.minB() + 1);
            var first = new ItemCost(ModMineralLoot.ELEMENTALS.get(familyA + "_" + recipe.gradeA()).get(), countA);
            // Vanilla discounts affect only cost A; B preserves a substantial mineral floor.
            var second = new ItemCost(ModMineralLoot.ELEMENTALS.get(familyB + "_" + recipe.gradeB()).get(), countB);
            return new MerchantOffer(
                first,
                Optional.of(second),
                new ItemStack(ModMineralLoot.MATERIALS.get(recipe.material()).get()),
                recipe.uses(),
                recipe.xp(),
                .05F
            );
        };
    }

    public static void register(VillagerTradesEvent event) {
        if (event.getType() != ModVillagers.EXCAVATOR.get()) return;
        for (int level = 1; level <= 5; level++) {
            var offers = recipes(level);
            for (int i = 0; i < offers.size(); i++) event
                .getTrades()
                .get(level)
                .add(listing(offers.get(i), i));
        }
    }

    private ExcavatorTrades() {}
}
