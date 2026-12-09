/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.mixin;

import net.aoba.Aoba;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractBoat.class)
public abstract class AbstractBoatMixin {
    @Inject(method = "controlBoat", at = @At("HEAD"), cancellable = true)
    private void aoba$boatFly(CallbackInfo ci) {
        var client = Aoba.getInstance();
        if (client != null && client.moduleManager != null && client.moduleManager.boatFly != null
                && client.moduleManager.boatFly.controlBoat((AbstractBoat)(Object)this)) ci.cancel();
    }
}
