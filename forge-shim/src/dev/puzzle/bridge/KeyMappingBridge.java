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
package dev.puzzle.bridge;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;

import java.lang.reflect.Field;
import java.util.Map;

/**
 * Runtime helper for the Forge {@code KeyMapping} extension API injected by
 * {@code dev.puzzle.compat.KeyMappingCompat} (patch rule {@code keymapping-forge-api}).
 *
 * <p>The patched methods are three-instruction delegates to these static helpers; keeping the logic
 * in Java avoids branching bytecode in a class that is verified with {@code ClassWriter(0)}.
 * The vanilla {@code key}/{@code defaultKey} fields and the static {@code MAP} are private, so they
 * are reached through reflection (the game classes live in the unnamed module).</p>
 */
public final class KeyMappingBridge {

    private static volatile Field keyField;
    private static volatile Field defaultKeyField;
    private static volatile Field contextField;
    private static volatile Field modifierField;
    private static volatile Field mapField;

    private KeyMappingBridge() {
    }

    private static Field field(String name) {
        try {
            Field f = KeyMapping.class.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static Field keyField() {
        Field f = keyField;
        if (f == null) {
            f = field("key");
            keyField = f;
        }
        return f;
    }

    private static Field defaultKeyField() {
        Field f = defaultKeyField;
        if (f == null) {
            f = field("defaultKey");
            defaultKeyField = f;
        }
        return f;
    }

    private static Field contextField() {
        Field f = contextField;
        if (f == null) {
            f = field("forge$keyConflictContext");
            contextField = f;
        }
        return f;
    }

    private static Field modifierField() {
        Field f = modifierField;
        if (f == null) {
            f = field("forge$keyModifier");
            modifierField = f;
        }
        return f;
    }

    @SuppressWarnings("unchecked")
    private static Map<Object, Object> bindingMap() {
        try {
            Field f = mapField;
            if (f == null) {
                f = field("MAP");
                mapField = f;
            }
            if (f == null) {
                return null;
            }
            Object value = f.get(null);
            return value instanceof Map<?, ?> map ? (Map<Object, Object>) map : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static Object get(Field field, Object target) {
        if (field == null) {
            return null;
        }
        try {
            return field.get(target);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static void set(Field field, Object target, Object value) {
        if (field == null) {
            return;
        }
        try {
            field.set(target, value);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // best-effort: keep vanilla state working even if a field is missing
        }
    }

    public static InputConstants.Key getKey(KeyMapping self) {
        Object key = get(keyField(), self);
        return key instanceof InputConstants.Key k ? k : InputConstants.UNKNOWN;
    }

    public static void setKeyConflictContext(KeyMapping self, IKeyConflictContext context) {
        set(contextField(), self, context == null ? KeyConflictContext.UNIVERSAL : context);
    }

    public static IKeyConflictContext getKeyConflictContext(KeyMapping self) {
        Object ctx = get(contextField(), self);
        return ctx instanceof IKeyConflictContext c ? c : KeyConflictContext.UNIVERSAL;
    }

    public static KeyModifier getKeyModifier(KeyMapping self) {
        Object mod = get(modifierField(), self);
        return mod instanceof KeyModifier m ? m : KeyModifier.NONE;
    }

    public static KeyModifier getDefaultKeyModifier(KeyMapping self) {
        return KeyModifier.NONE;
    }

    public static void setKeyModifierAndCode(KeyMapping self, KeyModifier modifier, InputConstants.Key key) {
        InputConstants.Key oldKey = getKey(self);
        set(modifierField(), self, modifier == null ? KeyModifier.NONE : modifier);
        InputConstants.Key newKey = key == null ? InputConstants.UNKNOWN : key;
        set(keyField(), self, newKey);
        Map<Object, Object> map = bindingMap();
        if (map != null) {
            if (oldKey != null) {
                map.remove(oldKey, self);
            }
            if (newKey != null) {
                map.put(newKey, self);
            }
        }
    }

    public static void setToDefault(KeyMapping self) {
        Object def = get(defaultKeyField(), self);
        InputConstants.Key defaultKey = def instanceof InputConstants.Key k ? k : InputConstants.UNKNOWN;
        setKeyModifierAndCode(self, getDefaultKeyModifier(self), defaultKey);
    }

    public static boolean isConflictContextAndModifierActive(KeyMapping self) {
        IKeyConflictContext ctx = getKeyConflictContext(self);
        return ctx.isActive() && getKeyModifier(self).isActive(ctx);
    }

    public static boolean isActiveAndMatches(KeyMapping self, InputConstants.Key keyCode) {
        return keyCode != null && keyCode != InputConstants.UNKNOWN
                && keyCode.equals(getKey(self))
                && isConflictContextAndModifierActive(self);
    }

    public static boolean hasKeyModifierConflict(KeyMapping self, KeyMapping other) {
        if (other == null) {
            return false;
        }
        IKeyConflictContext selfCtx = getKeyConflictContext(self);
        IKeyConflictContext otherCtx = getKeyConflictContext(other);
        if (selfCtx.conflicts(otherCtx) || otherCtx.conflicts(selfCtx)) {
            InputConstants.Key selfKey = getKey(self);
            InputConstants.Key otherKey = getKey(other);
            if ((selfKey != null && getKeyModifier(self).matches(selfKey))
                    || (otherKey != null && getKeyModifier(other).matches(otherKey))) {
                return true;
            }
        }
        return false;
    }
}
