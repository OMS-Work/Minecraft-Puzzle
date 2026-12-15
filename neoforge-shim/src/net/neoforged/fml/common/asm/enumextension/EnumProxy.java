/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.fml.common.asm.enumextension;

import java.util.Arrays;
import java.util.List;

/**
 * Holds the parameters used to create one extended enum constant. NeoForge resolves these through
 * its {@code RuntimeEnumExtender}; Puzzle reads {@code META-INF/enumextensions.json} at bootstrap and
 * calls {@link #setValue(Object)} once the constant has been materialised.
 */
public final class EnumProxy<T extends Enum<T> & IExtensibleEnum> {
    private final Class<T> enumClass;
    private final List<Object> parameters;
    private volatile T enumValue;

    public EnumProxy(Class<T> enumClass, Object... parameters) {
        this(enumClass, Arrays.asList(parameters));
    }

    public EnumProxy(Class<T> enumClass, List<Object> parameters) {
        this.enumClass = enumClass;
        this.parameters = parameters;
    }

    public Object getParameter(int index) {
        return parameters.get(index);
    }

    public T getValue() {
        return enumValue;
    }

    public void setValue(T value) {
        this.enumValue = value;
    }
}
