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
package net.minecraftforge.common.util;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.Tag;

/**
 * Minimal faithful shape of Forge's {@code INBTSerializable<T>} (Forge 1.21.1,
 * {@code common.util}). An object implementing this contract can serialize its state to an NBT
 * {@link Tag} and restore it from one.
 *
 * <p>The family attachment layer stays NBT-neutral; the neutral codec contract lives in
 * {@code dev.puzzle.platform.forge.family.attachment.AttachmentSerializer}. This shim interface
 * aligns the Forge-facing capability serializers with the real 1.21.1 API shape.</p>
 *
 * @param <T> NBT tag type produced by the serializer
 */
public interface INBTSerializable<T extends Tag> {

    /** Serialize the current state into a new NBT tag. */
    T serializeNBT(HolderLookup.Provider registries);

    /** Restore the current state from the given NBT tag. */
    void deserializeNBT(HolderLookup.Provider registries, T tag);
}
