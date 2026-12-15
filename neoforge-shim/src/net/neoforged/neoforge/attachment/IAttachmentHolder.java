/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.attachment;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Marker interface implemented by entities/items/levels that can carry attachment data.
 *
 * <p>NeoForge implements the storage with per-class mixins; Puzzle grafts this interface onto vanilla
 * classes (see {@code AttachmentInterfaceCompat}) and backs the default methods with
 * {@link AttachmentStore}.
 */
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
