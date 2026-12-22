package com.bergie.inconvenientinventory.mixin;

import com.bergie.inconvenientinventory.config.ModConfig;
import net.minecraft.client.Minecraft;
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

import static com.bergie.inconvenientinventory.InputState.dropKeyHeld;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin<T extends AbstractContainerMenu> implements MenuAccess<T> {

    @Shadow
    protected abstract void slotClicked(Slot slot, int slotId, int mouseButton, ClickType type);

    @Shadow private boolean doubleclick;
    @Shadow private long lastClickTime;
    @Shadow private Slot lastClickSlot;
    @Shadow protected Slot hoveredSlot;

    // Defuse holding the drop key and force single drop on Ctrl+Q
    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void handleDropKeyPressed(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        ModConfig config = ModConfig.get();
        Minecraft mc = Minecraft.getInstance();

        if (mc.options.keyDrop.matches(keyCode, scanCode)) {
            if (config.dropMode == ModConfig.DropMode.DISABLED) {
                cir.setReturnValue(true); // Swallow key event
                cir.cancel();
            } else if (config.dropMode == ModConfig.DropMode.DROP_SINGLE_ONLY) {
                if (dropKeyHeld) {
                    cir.setReturnValue(true); // Suppress repeat events when holding key
                    cir.cancel();
                    return;
                }
                dropKeyHeld = true;

                // Force button 0 (single item drop) even if Ctrl is held down (button 1 in vanilla)
                if (this.hoveredSlot != null && this.hoveredSlot.hasItem()) {
                    this.slotClicked(this.hoveredSlot, this.hoveredSlot.index, 0, ClickType.THROW);
                    cir.setReturnValue(true);
                    cir.cancel();
                }
            }
        }
    }

    // This defuses double-click detection so double-clicking while holding Shift
    // never triggers the bulk quick-move loop.
    @Inject(method = "mouseClicked", at = @At("HEAD"))
    private void preventDoubleClickLoop(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (ModConfig.get().disableDoubleClick) {
            this.doubleclick = false;
            this.lastClickSlot = null;
            this.lastClickTime = -100000L; // Prevents "now - lastTime < 250ms" check from being true
        }
    }

    // Convert QUICK_MOVE (Shift-click) to PICKUP (Standard click) or cancel it
    @Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
    private void handleSlotClickRestrictions(Slot slot, int slotId, int mouseButton, ClickType type, CallbackInfo ci) {
        ModConfig config = ModConfig.get();

        // Handle Drop Restrictions
        if (type == ClickType.THROW) {
            if (config.dropMode == ModConfig.DropMode.DISABLED) {
                ci.cancel();
                return;
            } else if (config.dropMode == ModConfig.DropMode.DROP_SINGLE_ONLY && mouseButton != 0) {
                // Reroute Ctrl+Q (button 1) to single item drop (button 0)
                ci.cancel();
                this.slotClicked(slot, slotId, 0, ClickType.THROW);
                return;
            }
        }

        if (config.disableShiftClick && type == ClickType.QUICK_MOVE) {
            ci.cancel();
            // Re-route shift-click to behave as a standard PICKUP (Left/Right click)
            this.slotClicked(slot, slotId, mouseButton, ClickType.PICKUP);
        } else if (config.disableDoubleClick && type == ClickType.PICKUP_ALL) {
            // Disable double-clicking to gather all items
            ci.cancel();
            this.slotClicked(slot, slotId, mouseButton, ClickType.PICKUP);
        }
    }

    // Disable hotbar swapping (number keys 1-9)
    @Inject(method = "checkHotbarKeyPressed", at = @At("HEAD"), cancellable = true)
    private void disableHotbarKeySwaps(int keyCode, int scanCode, CallbackInfoReturnable<Boolean> cir) {
        if (ModConfig.get().disableHotbarSwapping) {
            cir.setReturnValue(false);
        }
    }

    // Disable mouse dragging (item spreading / distributing across slots)
    @Inject(
            method = "mouseDragged",
            at = @At("HEAD"),
            cancellable = true
    )
    private void disableMouseDragging(double mouseX, double mouseY, int button, double dragX, double dragY, CallbackInfoReturnable<Boolean> cir) {
        if (ModConfig.get().disableMouseDragging) {
            cir.setReturnValue(true);
        }
    }
}
