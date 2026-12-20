/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
package net.darkhax.bookshelf.common.api.registry;

import java.util.function.BiConsumer;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.serialization.MapCodec;

import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.advancements.critereon.ItemSubPredicate;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.effect.MobEffect;

import net.darkhax.bookshelf.common.api.data.conditions.ILoadCondition;
import net.darkhax.bookshelf.common.api.registry.register.ArgumentRegister;
import net.darkhax.bookshelf.common.api.registry.register.ItemComponentRegister;
import net.darkhax.bookshelf.common.api.registry.register.MenuRegister;
import net.darkhax.bookshelf.common.api.registry.register.Register;
import net.darkhax.bookshelf.common.api.registry.register.RegisterBlockEntityRenderer;
import net.darkhax.bookshelf.common.api.registry.register.RegisterCatVariant;
import net.darkhax.bookshelf.common.api.registry.register.RegisterIngredient;
import net.darkhax.bookshelf.common.api.registry.register.RegisterItem;
import net.darkhax.bookshelf.common.api.registry.register.RegisterItemTab;
import net.darkhax.bookshelf.common.api.registry.register.RegisterLootDescription;
import net.darkhax.bookshelf.common.api.registry.register.RegisterLootPoolAdditions;
import net.darkhax.bookshelf.common.api.registry.register.RegisterMenuScreen;
import net.darkhax.bookshelf.common.api.registry.register.RegisterPacket;
import net.darkhax.bookshelf.common.api.registry.register.RegisterParticleProviders;
import net.darkhax.bookshelf.common.api.registry.register.RegisterParticleTypes;
import net.darkhax.bookshelf.common.api.registry.register.RegisterPotPatterns;
import net.darkhax.bookshelf.common.api.registry.register.RegisterRecipeType;
import net.darkhax.bookshelf.common.api.registry.register.RegisterVillagerTrades;

/**
 * Puzzle fallback for the Bookshelf {@code IContentProvider} surface. Methods are
 * no-op defaults; the real mod content provider ships inside the mod jar and is
 * loaded by the child loader.
 */
public interface IContentProvider {

    String contentNamespace();

    default void registerMobEffects(Register<MobEffect> register) {
    }

    default void registerBlocks(Register<Block> register) {
    }

    default void registerEntities(Register<EntityType.Builder<?>> register) {
    }

    default void registerItems(Register<Item> register) {
    }

    default void registerItems(RegisterItem register) {
    }

    default void registerBlockEntities(Register<BlockEntityType.Builder<?>> register) {
    }

    default void registerRecipeTypes(RegisterRecipeType register) {
    }

    default void registerRecipeSerializers(Register<RecipeSerializer<?>> register) {
    }

    default void registerAttributes(Register<Attribute> register) {
    }

    default void registerItemSubPredicates(Register<ItemSubPredicate.Type<?>> register) {
    }

    default void registerCriteriaTriggers(Register<CriterionTrigger<?>> register) {
    }

    default void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher,
            CommandBuildContext context, Commands.CommandSelection selection) {
    }

    default void registerCommandArguments(ArgumentRegister register) {
    }

    default void registerItemComponents(ItemComponentRegister register) {
    }

    default void registerLoadConditions(Register<MapCodec<? extends ILoadCondition>> register) {
    }

    default void registerLootEntryType(Register<MapCodec<? extends LootPoolEntryContainer>> register) {
    }

    default void registerPotPatterns(RegisterPotPatterns register) {
    }

    default void registerMenus(MenuRegister register) {
    }

    default void registerLootConditions(Register<MapCodec<? extends LootItemCondition>> register) {
    }

    default void registerLootFunctions(Register<MapCodec<? extends LootItemFunction>> register) {
    }

    default void registerPackets(RegisterPacket register) {
    }

    default void registerTrades(RegisterVillagerTrades register) {
    }

    default void registerParticleTypes(RegisterParticleTypes register) {
    }

    default void registerLootPoolAdditions(RegisterLootPoolAdditions register) {
    }

    default void registerCatVariants(RegisterCatVariant register) {
    }

    default void registerItemTabs(RegisterItemTab register) {
    }

    default void registerIngredientTypes(RegisterIngredient register) {
    }

    default void registerPotions(Register<Potion> register) {
    }

    default void registerBrewing(PotionBrewing.Builder builder) {
    }

    default void registerLootDescriptions(RegisterLootDescription register) {
    }

    default void registerMenuScreens(RegisterMenuScreen register) {
    }

    default void registerParticleFactories(RegisterParticleProviders register) {
    }

    default void bindRenderLayers(BiConsumer<Block, RenderType> binder) {
    }

    default void bindBlockEntityRenderer(RegisterBlockEntityRenderer register) {
    }
}
