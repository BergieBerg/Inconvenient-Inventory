package com.bergie.inconvenientinventory.mixin;

import com.bergie.inconvenientinventory.config.ModConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static com.bergie.inconvenientinventory.InputState.dropKeyHeld;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin<T extends AbstractContainerMenu> implements MenuAccess<T> {

    @Shadow
    protected abstract void slotClicked(Slot slot, int slotId, int buttonNum, ContainerInput containerInput);

    @Shadow private boolean doubleclick;
    @Shadow private Slot lastClickSlot;
    @Shadow protected Slot hoveredSlot;

    // Defuse holding the drop key and force single drop on Ctrl+Q
    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void handleDropKeyPressed(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        ModConfig config = ModConfig.get();
        Minecraft mc = Minecraft.getInstance();

        if (mc.options.keyDrop.matches(event)) {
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
                    this.slotClicked(this.hoveredSlot, this.hoveredSlot.index, 0, ContainerInput.THROW);
                    cir.setReturnValue(true);
                    cir.cancel();
                }
            }
        }
    }

    // This defuses double-click detection so double-clicking while holding Shift
    // never triggers the bulk quick-move loop.
    @ModifyVariable(method = "mouseClicked", at = @At("HEAD"), argsOnly = true, name = "doubleClick")
    private boolean preventDoubleClickLoop(boolean doubleClick) {
        if (ModConfig.get().disableDoubleClick) {
            this.doubleclick = false;
            this.lastClickSlot = null;
            return false;
        }
        return doubleClick;
    }

    @ModifyVariable(
            method = "slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ContainerInput;)V",
            at = @At("HEAD"),
            argsOnly = true,
            name = "containerInput")
    private ContainerInput sanitizeContainerInput(ContainerInput containerInput, Slot slot, int slotId, int buttonNum) {
        ModConfig config = ModConfig.get();

        if (containerInput == ContainerInput.THROW) {
            if (config.dropMode == ModConfig.DropMode.DISABLED) {
                // Return an empty/no-op action, or null if handled by screen
                return ContainerInput.PICKUP; // fallback or neutral action, though cancel or empty is safer
            }
            if (config.dropMode == ModConfig.DropMode.DROP_SINGLE_ONLY && buttonNum != 0) {
                // Demote Ctrl+Q throw to single item throw
                return ContainerInput.THROW; // Note: THROW with button 0 is single item drop
            }
        }

        if (config.disableShiftClick && containerInput == ContainerInput.QUICK_MOVE) {
            // Transform QUICK_MOVE (shift-click) into a normal PICKUP click!
            return ContainerInput.PICKUP;
        }

        if (config.disableDoubleClick && containerInput == ContainerInput.PICKUP_ALL) {
            // Transform double-click gather-all into a single standard PICKUP click!
            return ContainerInput.PICKUP;
        }

        return containerInput;
    }
    // Disable hotbar swapping (number keys 1-9)
    @Inject(method = "checkHotbarKeyPressed", at = @At("HEAD"), cancellable = true)
    private void disableHotbarKeySwaps(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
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
    private void disableMouseDragging(MouseButtonEvent event, double dx, double dy, CallbackInfoReturnable<Boolean> cir) {
        if (ModConfig.get().disableMouseDragging) {
            cir.setReturnValue(true);
        }
    }
}
