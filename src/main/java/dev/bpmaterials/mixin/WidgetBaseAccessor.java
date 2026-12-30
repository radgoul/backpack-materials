package dev.bpmaterials.mixin;

import fi.dy.masa.malilib.gui.widgets.WidgetBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = WidgetBase.class, remap = false)
public interface WidgetBaseAccessor {
    @Accessor("y")
    int bpmaterials$getY();
}
