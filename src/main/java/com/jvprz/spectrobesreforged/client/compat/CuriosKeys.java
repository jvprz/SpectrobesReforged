package com.jvprz.spectrobesreforged.client.compat;

import net.minecraft.client.KeyMapping;
import top.theillusivec4.curios.client.KeyRegistry;

/** Referenced only after the optional-mod check on the physical client. */
public final class CuriosKeys {
    private CuriosKeys() {}
    public static void consumeSharedShortcut(KeyMapping prizmodKey) {
        var equipmentKey = KeyRegistry.openCurios;
        if (!equipmentKey.getKey().equals(prizmodKey.getKey())) return;
        while (equipmentKey.consumeClick()) {
            // Curios listens later in the same client tick.
        }
    }
}
