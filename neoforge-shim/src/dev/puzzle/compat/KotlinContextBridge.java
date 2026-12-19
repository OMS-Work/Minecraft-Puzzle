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

import java.lang.ModuleLayer;
import java.util.List;

/** Supplies a Klee/Kotlin mod loading context for FML containers (KotlinForForge). */
public final class KotlinContextBridge {

    private KotlinContextBridge() {
    }

    private static Object infoProxy(Class<?> infoType, Object realInfo) {
        return java.lang.reflect.Proxy.newProxyInstance(infoType.getClassLoader(),
                new Class<?>[]{infoType}, (proxy, method, args) -> {
                    if (method.getName().equals("toString")) {
                        return "0.0.0";
                    }
                    if (method.getName().equals("hashCode")) {
                        return System.identityHashCode(proxy);
                    }
                    if (method.getName().equals("equals")) {
                        return proxy == args[0];
                    }
                    try {
                        Class<?> iface = Class.forName("net.neoforged.neoforgespi.language.IModInfo",
                                true, realInfo.getClass().getClassLoader());
                        java.lang.reflect.Method real = iface.getMethod(method.getName(),
                                method.getParameterTypes());
                        real.setAccessible(true);
                        Object value = real.invoke(realInfo, args);
                        if (value != null && method.getReturnType().isInstance(value)) {
                            return value;
                        }
                        if (method.getReturnType().isInterface()) {
                            return stubProxy(method.getReturnType());
                        }
                        return value;
                    } catch (NoSuchMethodException missing) {
                        Class<?> returnType = method.getReturnType();
                        if (returnType == String.class) {
                            return method.getName().toLowerCase().contains("id") ? "puzzle" : "";
                        }
                        if (returnType == boolean.class) return false;
                        if (returnType == int.class) return 0;
                        return null;
                    }
                });
    }

    private static Object stubProxy(Class<?> iface) {
        return java.lang.reflect.Proxy.newProxyInstance(iface.getClassLoader(), new Class<?>[]{iface},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if (name.equals("toString")) {
                        return "0.0.0";
                    }
                    if (name.equals("moduleName")) {
                        return "java.base";
                    }
                    if (method.getReturnType() == String.class) {
                        return "";
                    }
                    if (method.getReturnType() == boolean.class) {
                        return false;
                    }
                    if (method.getReturnType() == int.class) {
                        return 0;
                    }
                    return null;
                });
    }

    public static Object get() {
        try {
            Object active = net.neoforged.fml.ModLoadingContext.get().getActiveContainer();
            ClassLoader loader = Thread.currentThread().getContextClassLoader();
            Class<?> containerType = Class.forName(
                    "thedarkcolour.kotlinforforge.neoforge.KotlinModContainer", true, loader);
            Class<?> contextType = Class.forName(
                    "thedarkcolour.kotlinforforge.neoforge.KotlinModLoadingContext", true, loader);
            if (containerType.isInstance(active)) {
                return containerType.getMethod("getContext$thedarkcolour_kotlinforforge_langNeoForge")
                        .invoke(active);
            }
            Object realInfo = active.getClass().getMethod("getModInfo").invoke(active);
            Class<?> scanType = Class.forName("net.neoforged.neoforgespi.language.ModFileScanData",
                    true, loader);
            Object scanData = scanType.getConstructor().newInstance();
            var constructor = java.util.Arrays.stream(containerType.getConstructors())
                    .filter(c -> c.getParameterCount() == 4
                            && c.getParameterTypes()[1] == List.class
                            && c.getParameterTypes()[3] == ModuleLayer.class)
                    .findFirst().orElseThrow();
            Class<?> infoType = constructor.getParameterTypes()[0];
            Object info = infoProxy(infoType, realInfo);
            Object container = constructor.newInstance(info, List.of(), scanData, ModuleLayer.boot());
            return contextType.getConstructor(containerType).newInstance(container);
        } catch (Throwable failure) {
            failure.printStackTrace(System.out);
            throw new IllegalStateException("Kotlin mod loading context unavailable", failure);
        }
    }
}
