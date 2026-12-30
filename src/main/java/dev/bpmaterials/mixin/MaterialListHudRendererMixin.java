package dev.bpmaterials.mixin;

import dev.bpmaterials.Config;
import fi.dy.masa.litematica.config.Configs;
import fi.dy.masa.litematica.materials.MaterialListBase;
import fi.dy.masa.litematica.materials.MaterialListEntry;
import fi.dy.masa.litematica.materials.MaterialListHudRenderer;
import fi.dy.masa.malilib.config.HudAlignment;
import fi.dy.masa.malilib.config.options.ConfigDouble;
import fi.dy.masa.malilib.config.options.ConfigInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/**
 * Material list HUD: show every missing item instead of materialListHudMaxLines, shrinking the text
 * (never above materialListHudScale, never below hudMinScale) so the whole list fits the screen height.
 * If it still doesn't fit at hudMinScale, as many lines as fit are shown.
 *
 * In render(), Forgematica reads the list, then MATERIAL_LIST_HUD_SCALE, then MATERIAL_LIST_HUD_MAX_LINES,
 * and lays out min(size, maxLines) lines of 16 px plus 12 px of padding and title, all times the scale.
 */
@Mixin(value = MaterialListHudRenderer.class, remap = false)
public abstract class MaterialListHudRendererMixin {
    @Unique
    private static final int LINE_HEIGHT = 16;
    @Unique
    private static final int PADDING = 12;
    @Unique
    private static final int SCREEN_MARGIN = 6;

    @Unique
    private int bpmaterials$size;

    @Redirect(method = "render", at = @At(value = "INVOKE",
            target = "Lfi/dy/masa/litematica/materials/MaterialListBase;getMaterialsMissingOnly(Z)Ljava/util/List;"))
    private List<MaterialListEntry> bpmaterials$captureList(MaterialListBase list, boolean refresh) {
        List<MaterialListEntry> result = list.getMaterialsMissingOnly(refresh);
        bpmaterials$size = result.size();
        return result;
    }

    @Redirect(method = "render", at = @At(value = "INVOKE",
            target = "Lfi/dy/masa/malilib/config/options/ConfigDouble;getDoubleValue()D"))
    private double bpmaterials$fitScale(ConfigDouble config, int xOffset, int yOffset, HudAlignment alignment,
                                        GuiGraphics graphics) {
        double configured = config.getDoubleValue();
        if (!Config.HUD_SHOW_ALL.get()) {
            return configured;
        }
        double min = Math.min(Config.HUD_MIN_SCALE.get(), configured);
        double fit = bpmaterials$availableHeight(yOffset) / (bpmaterials$size * LINE_HEIGHT + PADDING);
        return Math.max(min, Math.min(configured, fit));
    }

    @Redirect(method = "render", at = @At(value = "INVOKE",
            target = "Lfi/dy/masa/malilib/config/options/ConfigInteger;getIntegerValue()I"))
    private int bpmaterials$allLines(ConfigInteger config, int xOffset, int yOffset, HudAlignment alignment,
                                     GuiGraphics graphics) {
        int configured = config.getIntegerValue();
        if (!Config.HUD_SHOW_ALL.get()) {
            return configured;
        }
        double min = Math.min(Config.HUD_MIN_SCALE.get(), Configs.InfoOverlays.MATERIAL_LIST_HUD_SCALE.getDoubleValue());
        int fitAtMin = (int) ((bpmaterials$availableHeight(yOffset) / min - PADDING) / LINE_HEIGHT);
        return Math.max(1, Math.min(bpmaterials$size, fitAtMin));
    }

    @Unique
    private static double bpmaterials$availableHeight(int yOffset) {
        int screen = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        return Math.max(LINE_HEIGHT, screen - Math.abs(yOffset) - 2 * SCREEN_MARGIN);
    }
}
