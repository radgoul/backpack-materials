package dev.bpmaterials;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.List;

/** Only loaded when Curios is installed. Reads the local player's equipped curios (Curios syncs them to the client). */
final class CuriosCompat {
    private CuriosCompat() {
    }

    static void addEquipped(Player player, List<ItemStack> out) {
        CuriosApi.getCuriosInventory(player).ifPresent(handler -> {
            var equipped = handler.getEquippedCurios();
            for (int i = 0; i < equipped.getSlots(); i++) {
                out.add(equipped.getStackInSlot(i));
            }
        });
    }
}
