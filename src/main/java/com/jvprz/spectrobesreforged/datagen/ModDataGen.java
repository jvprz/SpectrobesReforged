package com.jvprz.spectrobesreforged.datagen;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import java.util.List;
import java.util.Set;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/** {@code ./gradlew runData} writes block states, models and block loot tables to src/generated/resources. */
@EventBusSubscriber(modid = SpectrobesReforged.MODID)
public final class ModDataGen {

    private ModDataGen() {}

    @SubscribeEvent
    public static void gather(GatherDataEvent event) {
        var generator = event.getGenerator();
        var output = generator.getPackOutput();
        var files = event.getExistingFileHelper();
        generator.addProvider(event.includeClient(), new ModBlockStates(output, files));
        generator.addProvider(event.includeClient(), new ModItemModels(output, files));
        generator.addProvider(
            event.includeServer(),
            new LootTableProvider(
                output,
                Set.of(),
                List.of(new LootTableProvider.SubProviderEntry(ModBlockLoot::new, LootContextParamSets.BLOCK)),
                event.getLookupProvider()
            )
        );
    }
}
