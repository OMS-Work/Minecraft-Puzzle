/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
package net.fabricmc.fabric.impl.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.impl.ForgeClientEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Fires Forge's {@code RenderTooltipEvent.GatherComponents} at the vanilla tooltip-lines entry
 * point {@link ItemStack#getTooltipLines}. The vanilla {@code List<Component>} is converted to the
 * Forge {@code Either<FormattedText, TooltipComponent>} shape, posted on the shared event bus, and
 * the mod-adjusted elements are converted back to {@link Component}.
 *
 * <p>With no listener registered the original list reference is returned untouched, so line order,
 * empty-list semantics and {@code maxWidth} are unchanged.</p>
 */
@Mixin(ItemStack.class)
public abstract class ForgeItemStackTooltipMixin {

    @Inject(
            method = "getTooltipLines(Lnet/minecraft/world/item/Item$TooltipContext;"
                    + "Lnet/minecraft/world/entity/player/Player;"
                    + "Lnet/minecraft/world/item/TooltipFlag;)Ljava/util/List;",
            at = @At("RETURN"),
            cancellable = true)
    private void puzzle$gatherComponents(net.minecraft.world.item.Item.TooltipContext context,
            Player player, TooltipFlag flag, CallbackInfoReturnable<List<Component>> cir) {
        List<Component> lines = cir.getReturnValue();
        List<Component> result = ForgeClientEvents.gatherComponents(
                (ItemStack) (Object) this, lines, context, player, flag);
        if (result != lines) {
            cir.setReturnValue(result);
        }
    }
}
