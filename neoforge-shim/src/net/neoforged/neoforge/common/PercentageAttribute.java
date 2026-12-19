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
