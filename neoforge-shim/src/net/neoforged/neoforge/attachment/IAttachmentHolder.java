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
package net.neoforged.neoforge.attachment;

import java.util.Optional;
import java.util.function.Supplier;

/** Marker interface implemented by entities/items/levels that can carry attachment data. */
public interface IAttachmentHolder {

    default <T> T getData(AttachmentType<T> type) {
        return AttachmentStore.get(this, type);
    }

    default <T> T getData(Supplier<AttachmentType<T>> type) {
        return getData(type == null ? null : type.get());
    }

    default <T> boolean hasData(Supplier<AttachmentType<T>> type) {
        return hasData(type == null ? null : type.get());
    }

    default <T> T setData(Supplier<AttachmentType<T>> type, T value) {
        return setData(type == null ? null : type.get(), value);
    }

    default <T> T setData(AttachmentType<T> type, T value) {
        return AttachmentStore.set(this, type, value);
    }

    default <T> boolean hasData(AttachmentType<T> type) {
        return AttachmentStore.has(this, type);
    }

    default <T> Optional<T> getExistingData(AttachmentType<T> type) {
        return AttachmentStore.getIfPresent(this, type);
    }

    default <T> Optional<T> getExistingData(Supplier<AttachmentType<T>> type) {
        return getExistingData(type == null ? null : type.get());
    }

    /** NeoForge 1.21.1 helper used by adapters such as PuzzlesLib. */
    default <T> T getExistingDataOrNull(AttachmentType<T> type) {
        return AttachmentStore.getOrNull(this, type);
    }

    default <T> T getExistingDataOrNull(Supplier<AttachmentType<T>> type) {
        return getExistingDataOrNull(type == null ? null : type.get());
    }

    default <T> T removeData(AttachmentType<T> type) {
        return AttachmentStore.remove(this, type);
    }

    default <T> T removeData(Supplier<AttachmentType<T>> type) {
        return removeData(type == null ? null : type.get());
    }
}
