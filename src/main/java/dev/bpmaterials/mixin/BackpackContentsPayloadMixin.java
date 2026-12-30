package dev.bpmaterials.mixin;

import dev.bpmaterials.BackpackScanner;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.p3pp3rf1y.sophisticatedbackpacks.network.BackpackContentsPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sees each backpack contents reply from the server (read only), before Sophisticated Backpacks stores it. */
@Mixin(value = BackpackContentsPayload.class, remap = false)
public abstract class BackpackContentsPayloadMixin {
    @Inject(method = "handlePayload", at = @At("HEAD"))
    private static void bpmaterials$onContents(BackpackContentsPayload payload, IPayloadContext context, CallbackInfo ci) {
        BackpackScanner.onContentsPayload(payload.backpackUuid(), payload.backpackContents());
    }
}
