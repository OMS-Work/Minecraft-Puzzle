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
package net.darkhax.bookshelf.common.api.registry.register;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.entity.player.Inventory;

/**
 * Puzzle fallback for the Bookshelf {@code MenuRegister} client-menu registry record.
 */
public record MenuRegister(String owner) {

    public void add(String registryId, ClientMenuFactory<? extends AbstractContainerMenu> factory) {
    }

    public void add(ResourceLocation registryId, ClientMenuFactory<? extends AbstractContainerMenu> factory) {
    }

    /**
     * Factory that builds a client menu for a container screen.
     */
    public interface ClientMenuFactory<T extends AbstractContainerMenu> {
        T create(int slot, Inventory inventory);
    }
}
