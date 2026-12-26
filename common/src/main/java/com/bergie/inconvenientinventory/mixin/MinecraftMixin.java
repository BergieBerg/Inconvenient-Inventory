package com.bergie.inconvenientinventory.mixin;

import com.bergie.inconvenientinventory.Constants;
import com.bergie.inconvenientinventory.config.ModConfig;
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Minecraft.class)
public class MinecraftMixin {

    @Shadow
    @Final
    public Options options;

    @Unique private static boolean dropKeyTriggeredThisPress = false;

    @Definition(id = "keyDrop", field = "Lnet/minecraft/client/Options;keyDrop:Lnet/minecraft/client/KeyMapping;")
    @Definition(id = "consumeClick", method = "Lnet/minecraft/client/KeyMapping;consumeClick()Z")
    @Definition(id = "options", field = "Lnet/minecraft/client/Minecraft;options:Lnet/minecraft/client/Options;")
    @Expression("this.options.keyDrop.consumeClick()")
    @ModifyExpressionValue(
            method = "handleKeybinds",
            at = @At(
                    value = "MIXINEXTRAS:EXPRESSION"
            )
    )
    private boolean debounceDropKey(boolean original){
        ModConfig config = ModConfig.get();
        if (config.dropMode == ModConfig.DropMode.DROP_SINGLE_ONLY || config.dropMode == ModConfig.DropMode.DISABLED) {
            if (!this.options.keyDrop.isDown()){
                dropKeyTriggeredThisPress = false;
                if (original) {
                    while (this.options.keyDrop.consumeClick()) {}
                }
                return false;
            }
            if(original){
                if (!dropKeyTriggeredThisPress) {
                    dropKeyTriggeredThisPress = true;
                    return true;
                }
                while (this.options.keyDrop.consumeClick()) {}
                return false;
            }
            return false;
        }
        return original;
    }

    @ModifyArg(
            method = "handleKeybinds",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/player/LocalPlayer;drop(Z)Z"
            )
    )
    private boolean cancelControl(boolean p_108701_) {
        ModConfig config = ModConfig.get();
        if (config.dropMode == ModConfig.DropMode.DROP_SINGLE_ONLY || config.dropMode == ModConfig.DropMode.DISABLED) {
            return false;
        }
        return p_108701_;
    }


}
