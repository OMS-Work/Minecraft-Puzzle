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
package dev.puzzle.conformance.at;

import java.lang.reflect.Field;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.fml.common.Mod;

/**
 * Tier A probe: Access Transformer relaxed private members.
 *
 * <p>Real Forge/NeoForge AT widens selected private fields/methods to public at load time so mod
 * code can touch them directly. In this lane the AT table is {@code neoforge.accesstransformer.cfg}
 * under {@code src/main/resources}. Until the AT bridge rewrites access flags on the loaded
 * classes, this skeleton reads the widened member reflectively; the direct-access form the loader
 * must ultimately support is recorded in probe.json.</p>
 */
@Mod("probe-at")
public final class ProbeAt {

    public ProbeAt() {
        System.out.println("[probe-at] constructed");
    }

    /**
     * Reflectively read a private field that an AT entry is expected to widen.
     *
     * @param target    vanilla object instance
     * @param fieldName AT-widened field name
     */
    public static Object readWidenedField(Object target, String fieldName) throws ReflectiveOperationException {
        Class<?> clazz = target.getClass();
        Field field = clazz.getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.get(target);
    }

    /** Example probe: read the private factory field of an entity type's Holder reference. */
    public static Object probeEntityTypeFactory(EntityType<?> type) throws ReflectiveOperationException {
        return readWidenedField(type, "factory");
    }
}
