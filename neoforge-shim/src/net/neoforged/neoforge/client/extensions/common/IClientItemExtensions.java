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
package net.neoforged.neoforge.client.extensions.common;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Client-side item extension hooks. */
public interface IClientItemExtensions {

    IClientItemExtensions DEFAULT = new IClientItemExtensions() {
    };

    static IClientItemExtensions of(ItemStack stack) {
        return stack == null ? DEFAULT : ClientExtensionsRegistry.item(stack.getItem());
    }

    static IClientItemExtensions of(Item item) {
        return ClientExtensionsRegistry.item(item);
    }

    enum FontContext {
        DEFAULT,
        TOOLTIP
    }

    default BlockEntityWithoutLevelRenderer getCustomRenderer() {
        return null;
    }

    default Font getFont(ItemStack stack, FontContext context) {
        return null;
    }

    default HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack,
                                                   EquipmentSlot slot, HumanoidModel<?> original) {
        return null;
    }

    default Model getGenericArmorModel(LivingEntity entity, ItemStack stack,
                                       EquipmentSlot slot, HumanoidModel<?> original) {
        return null;
    }

    default HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        return null;
    }

    default boolean applyForgeHandTransform(PoseStack poseStack, LocalPlayer player, HumanoidArm arm,
                                            ItemStack stack, float partialTick, float equipProcess,
                                            float swingProcess) {
        return false;
    }

    default int getDefaultDyeColor(ItemStack stack) {
        return -1;
    }

    default void renderHelmetOverlay(ItemStack stack, Player player, int width, int height, float partialTick) {
    }

    default void renderHelmetOverlay(ItemStack stack, Player player, GuiGraphics graphics,
                                     DeltaTracker deltaTracker) {
    }

    default boolean shouldBobAsEntity(ItemStack stack) {
        return false;
    }

    default boolean shouldSpreadAsEntity(ItemStack stack) {
        return false;
    }
}
