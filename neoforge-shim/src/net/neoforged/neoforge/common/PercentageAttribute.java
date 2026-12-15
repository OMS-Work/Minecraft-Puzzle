/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common;

import net.minecraft.world.entity.ai.attributes.RangedAttribute;

/** Attribute whose displayed value is a percentage of its raw value. */
public class PercentageAttribute extends RangedAttribute {

    protected final double scaleFactor;

    public PercentageAttribute(String descriptionId, double defaultValue, double minValue, double maxValue,
                               double scaleFactor) {
        super(descriptionId, defaultValue, minValue, maxValue);
        this.scaleFactor = scaleFactor;
    }

    public PercentageAttribute(String descriptionId, double defaultValue, double minValue, double maxValue) {
        this(descriptionId, defaultValue, minValue, maxValue, 100.0D);
    }
}
