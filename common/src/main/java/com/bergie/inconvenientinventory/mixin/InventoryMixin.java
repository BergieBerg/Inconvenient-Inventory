package com.bergie.inconvenientinventory.mixin;

import com.bergie.inconvenientinventory.config.ModConfig;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Inventory.class)
public class InventoryMixin {
    @Shadow
    @Final
    public Player player;

    @Inject(
            method = "placeItemBackInInventory(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/util/Prediction;)V",
            at = @At(value = "HEAD"),
            cancellable = true
    )
    private void dontReturnItems(ItemStack itemStack, Prediction prediction, CallbackInfo ci){
        ModConfig config = ModConfig.get();
        if (config.dropItemsWhenClosingInventory){
            this.player.drop(itemStack, true, prediction);
            ci.cancel();
        }
    }
}
