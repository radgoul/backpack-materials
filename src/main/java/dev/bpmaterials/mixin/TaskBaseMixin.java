package dev.bpmaterials.mixin;

import dev.bpmaterials.Config;
import fi.dy.masa.litematica.render.infohud.RenderPhase;
import fi.dy.masa.litematica.scheduler.tasks.TaskBase;
import fi.dy.masa.litematica.scheduler.tasks.TaskCountBlocksBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hides the "Material List, remaining chunks (N)" lines on the info HUD. Only the material list's
 * block-counting tasks are affected; the counting itself carries on, and other tasks (verifier etc.) still show.
 */
@Mixin(value = TaskBase.class, remap = false)
public abstract class TaskBaseMixin {
    @Inject(method = "getShouldRenderText", at = @At("HEAD"), cancellable = true)
    private void bpmaterials$hideMaterialListChunks(RenderPhase phase, CallbackInfoReturnable<Boolean> cir) {
        if (Config.HIDE_MATERIAL_LIST_CHUNK_LINES.get() && (Object) this instanceof TaskCountBlocksBase) {
            cir.setReturnValue(false);
        }
    }
}
