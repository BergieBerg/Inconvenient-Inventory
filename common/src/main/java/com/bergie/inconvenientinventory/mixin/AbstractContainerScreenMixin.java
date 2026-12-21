package com.bergie.inconvenientinventory.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin<T extends AbstractContainerMenu> implements MenuAccess<T> {

    @Shadow
    protected abstract void slotClicked(Slot slot, int slotId, int mouseButton, ClickType type);

    // Convert QUICK_MOVE (Shift-click) to PICKUP (Standard click) or cancel it
    @Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
    private void handleSlotClickRestrictions(Slot slot, int slotId, int mouseButton, ClickType type, CallbackInfo ci) {
        if (type == ClickType.QUICK_MOVE) {
            ci.cancel();
            // Re-route shift-click to behave as a standard PICKUP (Left/Right click)
            this.slotClicked(slot, slotId, mouseButton, ClickType.PICKUP);
        } else if (type == ClickType.PICKUP_ALL) {
            // Disable double-clicking to gather all items
            ci.cancel();
            this.slotClicked(slot, slotId, mouseButton, ClickType.PICKUP);
        }
    }

    // Disable hotbar swapping (number keys 1-9)
    @Inject(method = "checkHotbarKeyPressed", at = @At("HEAD"), cancellable = true)
    private void disableHotbarKeySwaps(int keyCode, int scanCode, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
    }

    // Disable mouse dragging (item spreading / distributing across slots)
    @Inject(
            method = "mouseDragged",
            at = @At("HEAD"),
            cancellable = true
    )
    private void disableMouseDragging(double mouseX, double mouseY, int button, double dragX, double dragY, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(true);
    }
}
