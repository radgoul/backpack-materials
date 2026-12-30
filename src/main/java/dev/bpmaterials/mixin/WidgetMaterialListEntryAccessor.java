package dev.bpmaterials.mixin;

import fi.dy.masa.litematica.gui.widgets.WidgetMaterialListEntry;
import fi.dy.masa.litematica.materials.MaterialListEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = WidgetMaterialListEntry.class, remap = false)
public interface WidgetMaterialListEntryAccessor {
    @Accessor("entry")
    MaterialListEntry bpmaterials$getEntry();

    @Accessor("header1")
    String bpmaterials$getHeader1();

    @Invoker("getColumnPosX")
    int bpmaterials$getColumnPosX(int column);
}
