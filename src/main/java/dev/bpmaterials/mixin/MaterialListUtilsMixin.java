package dev.bpmaterials.mixin;

import dev.bpmaterials.BackpackScanner;
import fi.dy.masa.litematica.materials.MaterialListUtils;
import fi.dy.masa.malilib.util.ItemType;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forgematica counts what you have with getInventoryItemCounts(player.getInventory()), both when the
 * list is built and in updateAvailableCounts (screen open, HUD every 2 s). Add carried backpacks' contents.
 */
@Mixin(value = MaterialListUtils.class, remap = false)
public abstract class MaterialListUtilsMixin {
    @Inject(method = "getInventoryItemCounts", at = @At("RETURN"))
    private static void bpmaterials$addBackpacks(Container container,
                                                 CallbackInfoReturnable<Object2IntOpenHashMap<ItemType>> cir) {
        Minecraft mc = Minecraft.getInstance();
        if (container instanceof Inventory inv && mc.player != null && inv.player == mc.player) {
            BackpackScanner.addBackpackCounts(cir.getReturnValue(), mc.player);
        }
    }
}
