/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.attachment;

import java.util.function.Supplier;

/**
 * NeoForge data-attachment holder interface (legacy alias). Vanilla {@code Entity}/{@code BlockEntity}/
 * {@code Level} gain data attachments through NeoForge's mixins; Puzzle grafts {@link IAttachmentHolder}
 * onto them and backs both interfaces with {@link AttachmentStore}.
 */
public interface AttachmentHolder {

    default <T> boolean hasData(Supplier<AttachmentType<T>> type) {
        return hasData(type == null ? null : type.get());
    }

    default <T> T getData(Supplier<AttachmentType<T>> type) {
        return getData(type == null ? null : type.get());
    }

    default <T> T getExistingData(Supplier<AttachmentType<T>> type) {
        return getExistingData(type == null ? null : type.get());
    }

    default <T> T setData(Supplier<AttachmentType<T>> type, T value) {
        return setData(type == null ? null : type.get(), value);
    }

    default <T> T removeData(Supplier<AttachmentType<T>> type) {
        return removeData(type == null ? null : type.get());
    }

    default <T> boolean hasData(AttachmentType<T> type) {
        return AttachmentStore.has(this, type);
    }

    default <T> T getData(AttachmentType<T> type) {
        return AttachmentStore.get(this, type);
    }

    default <T> T getExistingData(AttachmentType<T> type) {
        return AttachmentStore.getOrNull(this, type);
    }

    default <T> T setData(AttachmentType<T> type, T value) {
        return AttachmentStore.set(this, type, value);
    }

    default <T> T removeData(AttachmentType<T> type) {
        return AttachmentStore.remove(this, type);
    }

    default <T> boolean hasData(net.minecraft.resources.ResourceLocation id) {
        return false;
    }

    default <T> T getData(net.minecraft.resources.ResourceLocation id) {
        return null;
    }
}
