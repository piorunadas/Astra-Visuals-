package com.astravisuals.mixin;

import com.astravisuals.AstraVisualsClient;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @Inject(method = "hasGlint()Z", at = @At("HEAD"), cancellable = true)
    private void astra$disableEnchantmentGlint(CallbackInfoReturnable<Boolean> cir) {
        if (AstraVisualsClient.config.hideEnchantmentGlint) cir.setReturnValue(false);
    }
}
