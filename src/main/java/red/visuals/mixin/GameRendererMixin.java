package red.visuals.mixin;

import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import red.visuals.Extras;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getProjectionMatrix", at = @At("RETURN"))
    private void redStretch(float fov, CallbackInfoReturnable<Matrix4f> cir) {
        cir.getReturnValue().m00(cir.getReturnValue().m00() / Extras.aspect());
    }
}
