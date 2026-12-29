package dev.doseclick.mixin;

import dev.doseclick.ClickSession;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class HandledScreenMixin {
    @Inject(method = "slotClicked", at = @At("HEAD"))
    private void doseclick$start(SlotWidget widget, int slotId, int button, ContainerInput input, CallbackInfo ci) {
        ClickSession.onUserClick((AbstractContainerScreen<?>) (Object) this,
                widget == null ? null : widget.slot(), button, input);
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void doseclick$frame(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        ClickSession.frame((AbstractContainerScreen<?>) (Object) this);
    }
}
