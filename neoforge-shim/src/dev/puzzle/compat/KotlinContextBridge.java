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
