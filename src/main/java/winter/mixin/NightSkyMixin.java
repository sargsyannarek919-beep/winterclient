package winter.mixin;

import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import winter.NewYear;

/** Ночное небо только на твоём экране. */
@Mixin(ClientWorld.Properties.class)
public class NightSkyMixin {
    @Inject(method = "getTimeOfDay", at = @At("HEAD"), cancellable = true, require = 0)
    private void winter$night(CallbackInfoReturnable<Long> cir) {
        if (NewYear.nightSky) cir.setReturnValue(18000L);
    }
}
