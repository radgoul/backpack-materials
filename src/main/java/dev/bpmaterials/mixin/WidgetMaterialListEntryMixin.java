package dev.bpmaterials.mixin;

import dev.bpmaterials.BackpackScanner;
import dev.bpmaterials.Config;
import fi.dy.masa.litematica.gui.widgets.WidgetMaterialListEntry;
import fi.dy.masa.litematica.materials.MaterialListEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * After a material list row is drawn, writes how much of its "Available" count is in backpacks,
 * right after that number: e.g. "120 (64 in bp)". "+?" means some carried backpack's contents
 * aren't known yet; "*" means some backpack data may be out of date.
 */
@Mixin(value = WidgetMaterialListEntry.class, remap = false)
public abstract class WidgetMaterialListEntryMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void bpmaterials$drawBackpackPart(int mouseX, int mouseY, boolean selected, GuiGraphics graphics,
                                              CallbackInfo ci) {
        if (!Config.ENABLED.get()) {
            return;
        }
        WidgetMaterialListEntryAccessor self = (WidgetMaterialListEntryAccessor) this;
        MaterialListEntry entry = self.bpmaterials$getEntry();
        if (self.bpmaterials$getHeader1() != null || entry == null) {
            return; // header row
        }
        BackpackScanner.Snapshot s = BackpackScanner.last();
        if (s.backpacks() == 0) {
            return;
        }
        int inBp = s.countFor(entry.getStack());
        StringBuilder sb = new StringBuilder();
        if (inBp > 0) {
            sb.append("§7(§b").append(inBp).append("§7 in bp)");
        }
        if (s.unknown() > 0 || s.linked() > 0) {
            sb.append(sb.isEmpty() ? "" : " ").append("§6+?");
        }
        if (s.outdated() > 0) {
            sb.append(sb.isEmpty() ? "" : " ").append("§6*");
        }
        if (sb.isEmpty()) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        int x = self.bpmaterials$getColumnPosX(3) + font.width(String.valueOf(entry.getCountAvailable())) + 4;
        int y = ((WidgetBaseAccessor) this).bpmaterials$getY() + 7;
        graphics.drawString(font, sb.toString(), x, y, 0xFFFFFFFF, false);
    }
}
