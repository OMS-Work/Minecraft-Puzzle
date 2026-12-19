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
