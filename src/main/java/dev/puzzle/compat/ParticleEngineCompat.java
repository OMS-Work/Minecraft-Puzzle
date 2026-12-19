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
package dev.puzzle.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.AbstractMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** NeoForge exposes particle providers as {@code Map<ResourceLocation, ParticleProvider<?>> providers} (Ponder and Physics read it through accessor mixins compiled against that layout), while vanilla… */
public final class ParticleEngineCompat {

    private static final String TARGET = "net.minecraft.client.particle.ParticleEngine";
    private static final String INTERNAL = "net/minecraft/client/particle/ParticleEngine";
    private static final String OLD_DESC = "Lit/unimi/dsi/fastutil/ints/Int2ObjectMap;";
    private static final String MAP_DESC = "Ljava/util/Map;";
    private static final String RENAMED = "puzzle$providers";

    private ParticleEngineCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean renamed = false;
        for (FieldNode field : node.fields) {
            if ("providers".equals(field.name) && OLD_DESC.equals(field.desc)) {
                field.name = RENAMED;
                renamed = true;
            }
        }
        if (!renamed) {
            return bytes;
        }
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof FieldInsnNode field && INTERNAL.equals(field.owner)
                        && "providers".equals(field.name) && OLD_DESC.equals(field.desc)) {
                    field.name = RENAMED;
                }
            }
        }
        node.visitField(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL, "providers", MAP_DESC, null, null).visitEnd();
        for (MethodNode method : node.methods) {
            if (!"<init>".equals(method.name)) {
                continue;
            }
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; ) {
                AbstractInsnNode next = insn.getNext();
                if (insn.getOpcode() == Opcodes.RETURN) {
                    InsnList init = new InsnList();
                    init.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    init.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    init.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/puzzle/compat/ParticleEngineCompat",
                            "view", "(Ljava/lang/Object;)Ljava/util/Map;", false));
                    init.add(new FieldInsnNode(Opcodes.PUTFIELD, INTERNAL, "providers", MAP_DESC));
                    method.instructions.insertBefore(insn, init);
                }
                insn = next;
            }
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: ParticleEngine providers map view added");
        return writer.toByteArray();
    }

    /** Read-only {@code Map<ResourceLocation, ParticleProvider<?>>} view over the vanilla id map. */
    public static Map<Object, Object> view(Object engine) {
        return new ProviderView(engine);
    }

    private static final class ProviderView extends AbstractMap<Object, Object> {
        private final Object engine;
        private final Field field;
        private final Object registry;
        private final Method registryGet;
        private final Method registryGetId;
        private final Method registryById;
        private final Method registryGetKey;
        private final Method mapGet;
        private final Method mapSize;
        private final Method mapIntEntrySet;
        private final Method entryValue;

        ProviderView(Object engine) {
            this.engine = engine;
            Field resolvedField = null;
            Object resolvedRegistry = null;
            Method resolvedGet = null;
            Method resolvedGetId = null;
            Method resolvedById = null;
            Method resolvedGetKey = null;
            Method resolvedMapGet = null;
            Method resolvedMapSize = null;
            Method resolvedMapIntEntrySet = null;
            Method resolvedEntryValue = null;
            try {
                resolvedField = engine.getClass().getDeclaredField(RENAMED);
                resolvedField.setAccessible(true);
                ClassLoader loader = engine.getClass().getClassLoader();
                Class<?> builtIn = Class.forName("net.minecraft.core.registries.BuiltInRegistries", false, loader);
                resolvedRegistry = builtIn.getField("PARTICLE_TYPE").get(null);
                Class<?> rlClass = Class.forName("net.minecraft.resources.ResourceLocation", false, loader);
                Class<?> registryClass = resolvedRegistry.getClass();
                resolvedGet = find1(registryClass, "get", rlClass);
                resolvedGetId = find1(registryClass, "getId", Object.class);
                resolvedById = find1(registryClass, "byId", int.class);
                resolvedGetKey = find1(registryClass, "getKey", Object.class);
                Object map = resolvedField.get(engine);
                if (map != null) {
                    Class<?> mapClass = map.getClass();
                    resolvedMapGet = find1(mapClass, "get", int.class);
                    resolvedMapSize = find0(mapClass, "size");
                    resolvedMapIntEntrySet = find0(mapClass, "int2ObjectEntrySet");
                    resolvedEntryValue = find0(Map.Entry.class, "getValue");
                }
            } catch (Throwable ignored) {
                // Degrade to an empty view if anything fails to resolve.
            }
            this.field = resolvedField;
            this.registry = resolvedRegistry;
            this.registryGet = resolvedGet;
            this.registryGetId = resolvedGetId;
            this.registryById = resolvedById;
            this.registryGetKey = resolvedGetKey;
            this.mapGet = resolvedMapGet;
            this.mapSize = resolvedMapSize;
            this.mapIntEntrySet = resolvedMapIntEntrySet;
            this.entryValue = resolvedEntryValue;
        }

        @Override
        public Object get(Object key) {
            try {
                if (field == null || registryGet == null || registryGetId == null || mapGet == null || key == null) {
                    return null;
                }
                Object map = field.get(engine);
                if (map == null) {
                    return null;
                }
                Object type = registryGet.invoke(registry, key);
                if (type == null) {
                    return null;
                }
                Object id = registryGetId.invoke(registry, type);
                if (!(id instanceof Integer)) {
                    return null;
                }
                return mapGet.invoke(map, id);
            } catch (Throwable ignored) {
                return null;
            }
        }

        @Override
        public boolean containsKey(Object key) {
            return get(key) != null;
        }

        @Override
        public int size() {
            try {
                if (field == null || mapSize == null) {
                    return 0;
                }
                Object map = field.get(engine);
                if (map == null) {
                    return 0;
                }
                Object size = mapSize.invoke(map);
                return size instanceof Integer value ? value : 0;
            } catch (Throwable ignored) {
                return 0;
            }
        }

        @Override
        public Set<Map.Entry<Object, Object>> entrySet() {
            Map<Object, Object> snapshot = new LinkedHashMap<>();
            try {
                if (field == null || mapIntEntrySet == null || registryById == null
                        || registryGetKey == null || entryValue == null) {
                    return snapshot.entrySet();
                }
                Object map = field.get(engine);
                if (map == null) {
                    return snapshot.entrySet();
                }
                Object intEntries = mapIntEntrySet.invoke(map);
                for (Object entry : (Iterable<?>) intEntries) {
                    Method idGetter = find0(entry.getClass(), "getIntKey");
                    if (idGetter == null) {
                        idGetter = find0(entry.getClass(), "getKey");
                    }
                    if (idGetter == null) {
                        continue;
                    }
                    Object id = idGetter.invoke(entry);
                    Object value = entryValue.invoke(entry);
                    if (!(id instanceof Integer intId)) {
                        continue;
                    }
                    Object key = keyFor(intId);
                    if (key != null) {
                        snapshot.put(key, value);
                    }
                }
            } catch (Throwable ignored) {
                // Return whatever snapshot we managed to build.
            }
            return snapshot.entrySet();
        }

        private Object keyFor(int id) {
            try {
                Object type = registryById.invoke(registry, id);
                return type == null ? null : registryGetKey.invoke(registry, type);
            } catch (Throwable ignored) {
                return null;
            }
        }

        private static Method find1(Class<?> type, String name, Class<?> argType) {
            for (Method method : type.getMethods()) {
                if (!method.getName().equals(name) || method.getParameterCount() != 1) {
                    continue;
                }
                if (argType == null || method.getParameterTypes()[0].isAssignableFrom(argType)) {
                    return method;
                }
            }
            return null;
        }

        private static Method find0(Class<?> type, String name) {
            for (Method method : type.getMethods()) {
                if (method.getName().equals(name) && method.getParameterCount() == 0) {
                    return method;
                }
            }
            return null;
        }
    }
}
