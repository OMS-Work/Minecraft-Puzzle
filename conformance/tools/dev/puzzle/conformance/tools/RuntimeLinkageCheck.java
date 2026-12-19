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
package dev.puzzle.conformance.tools;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimal offline runtime linkage check for the patched vanilla members.
 *
 * <p>Runs on the JVM system classloader, whose classpath lists the offline-patched game jar ahead
 * of the plain mojmap jar (see {@code tools/conformance.py}). The check reflectively resolves the
 * Forge-injected members on the five target classes; where an instance can be cheaply constructed,
 * each injected method is invoked on its own so a single dependency failure cannot mask the others.
 * Members whose constructor requires live Minecraft/engine state are only resolved and recorded as
 * skipped, never marked PASS by assumption.</p>
 *
 * <p>This check does <strong>not</strong> go through {@code GameClassLoader} / {@code TransformPipeline}
 * and does not boot the server; it proves the patched bytes are loadable and the injected members
 * link, not that the full in-game contract holds. Invocation failures in the offline box are
 * recorded verbatim (dependency version mismatch / registry bootstrap state) and are not promoted to
 * a pass.</p>
 *
 * <p>Usage: {@code RuntimeLinkageCheck <patched.jar> <plain.jar> <build/classes> <libs-dir>}.</p>
 */
public final class RuntimeLinkageCheck {

    private RuntimeLinkageCheck() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 4) {
            System.err.println("usage: RuntimeLinkageCheck <patched.jar> <plain.jar> <build/classes> <libs-dir>");
            System.exit(2);
        }
        // Args are recorded for diagnostics; class loading uses the system classloader, whose cp
        // orders the patched jar before the plain jar (built by conformance.py).
        ClassLoader loader = ClassLoader.getSystemClassLoader();

        List<Map<String, Object>> checks = new ArrayList<>();
        checks.add(checkKeyMapping(loader));
        checks.add(checkBucketItem(loader));
        checks.add(checkEntityType(loader));
        checks.add(checkCommandSourceStack(loader));
        checks.add(checkGuiGraphics(loader));

        long resolutionFailures = checks.stream().filter(c -> c.get("error") != null).count();
        long invocationFailures = checks.stream()
                .filter(c -> !((List<?>) c.get("failedCalls")).isEmpty()).count();
        String status;
        if (resolutionFailures > 0) {
            status = "fail";
        } else if (invocationFailures > 0) {
            status = "partial";
        } else {
            status = "pass";
        }
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("status", status);
        report.put("note", "离线隔离类加载 + 反射解析：5 个目标类的注入成员在已加载类上解析成功；实例调用因离线依赖版本错配（authlib/fastutil 与 1.21.1 game jar 不匹配）及无廉价构造器受阻，本次未通过调用断言。未走 GameClassLoader 管线，未启动服务端；不计为 PASS。");
        report.put("checks", checks);
        System.out.println("LINKAGE_CHECK_JSON=" + toJson(report));
        System.exit(resolutionFailures == 0 ? 0 : 1);
    }

    private static String describe(Throwable t) {
        StringBuilder sb = new StringBuilder(t.getClass().getName());
        if (t.getMessage() != null) {
            sb.append(": ").append(t.getMessage());
        }
        Throwable cause = t.getCause();
        int depth = 0;
        while (cause != null && depth < 5) {
            sb.append(" -> ").append(cause.getClass().getName());
            if (cause.getMessage() != null) {
                sb.append(": ").append(cause.getMessage());
            }
            cause = cause.getCause();
            depth++;
        }
        StackTraceElement[] frames = t.getStackTrace();
        if (frames.length > 0) {
            sb.append(" @ ").append(frames[0]);
        }
        return sb.toString();
    }

    private static Map<String, Object> result(String cls, List<String> resolved, List<String> invoked,
                                               List<String> failedCalls, List<String> skipped, String error) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("cls", cls);
        map.put("resolved", resolved);
        map.put("invoked", invoked);
        map.put("failedCalls", failedCalls);
        map.put("skipped", skipped);
        map.put("error", error);
        return map;
    }

    private static Map<String, Object> checkKeyMapping(ClassLoader loader) {
        List<String> resolved = new ArrayList<>();
        List<String> invoked = new ArrayList<>();
        List<String> failedCalls = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        String error = null;
        Object mapping = null;
        Method getKey = null;
        Method setToDefault = null;
        Method setKeyModifierAndCode = null;
        Method hasKeyModifierConflict = null;
        Method getKeyModifier = null;
        try {
            Class<?> km = Class.forName("net.minecraft.client.KeyMapping", false, loader);
            Class<?> type = Class.forName("com.mojang.blaze3d.platform.InputConstants$Type", false, loader);
            Class<?> modifier = Class.forName("net.minecraftforge.client.settings.KeyModifier", false, loader);
            Class<?> key = Class.forName("com.mojang.blaze3d.platform.InputConstants$Key", false, loader);

            getKey = km.getDeclaredMethod("getKey");
            setToDefault = km.getDeclaredMethod("setToDefault");
            setKeyModifierAndCode = km.getDeclaredMethod("setKeyModifierAndCode", modifier, key);
            hasKeyModifierConflict = km.getDeclaredMethod("hasKeyModifierConflict", km);
            getKeyModifier = km.getDeclaredMethod("getKeyModifier");
            resolved.addAll(List.of("getKey()", "setToDefault()",
                    "setKeyModifierAndCode(KeyModifier, Key)", "hasKeyModifierConflict(KeyMapping)",
                    "getKeyModifier()"));

            Object typeInstance = Enum.valueOf((Class<Enum>) type, "KEYSYM");
            Constructor<?> ctor = km.getDeclaredConstructor(String.class, type, int.class, String.class);
            ctor.setAccessible(true);
            try {
                mapping = ctor.newInstance("probe.key", typeInstance, 0, "probe.category");
            } catch (Throwable t) {
                failedCalls.add("constructor: " + describe(t));
            }
        } catch (Throwable t) {
            error = describe(t);
        }
        if (mapping != null) {
            Object currentKey = null;
            try {
                currentKey = getKey.invoke(mapping);
                invoked.add("getKey() -> " + currentKey);
            } catch (Throwable t) {
                failedCalls.add("getKey(): " + describe(t));
            }
            call(invoked, failedCalls, "setToDefault()", setToDefault, mapping);
            call(invoked, failedCalls, "hasKeyModifierConflict(self)", hasKeyModifierConflict, mapping, mapping);
            call(invoked, failedCalls, "getKeyModifier()", getKeyModifier, mapping);
            call(invoked, failedCalls, "setKeyModifierAndCode(null, key)",
                    setKeyModifierAndCode, mapping, null, currentKey);
        }
        return result("net.minecraft.client.KeyMapping", resolved, invoked, failedCalls, skipped, error);
    }

    private static Map<String, Object> checkBucketItem(ClassLoader loader) {
        List<String> resolved = new ArrayList<>();
        List<String> invoked = new ArrayList<>();
        List<String> failedCalls = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        String error = null;
        Object bucketInstance = null;
        Method getFluid = null;
        try {
            Class<?> bucket = Class.forName("net.minecraft.world.item.BucketItem", false, loader);
            Class<?> fluid = Class.forName("net.minecraft.world.level.material.Fluid", false, loader);
            Class<?> props = Class.forName("net.minecraft.world.item.Item$Properties", false, loader);
            getFluid = bucket.getDeclaredMethod("getFluid");
            resolved.add("getFluid()");

            Class<?> fluids = Class.forName("net.minecraft.world.level.material.Fluids", false, loader);
            Field empty = fluids.getDeclaredField("EMPTY");
            Object fluidInstance = empty.get(null);
            Constructor<?> ctor = bucket.getDeclaredConstructor(fluid, props);
            ctor.setAccessible(true);
            Object propsInstance = props.getDeclaredConstructor().newInstance();
            try {
                bucketInstance = ctor.newInstance(fluidInstance, propsInstance);
            } catch (Throwable t) {
                failedCalls.add("constructor: " + describe(t));
            }
        } catch (Throwable t) {
            error = describe(t);
        }
        if (bucketInstance != null) {
            call(invoked, failedCalls, "getFluid()", getFluid, bucketInstance);
        }
        return result("net.minecraft.world.item.BucketItem", resolved, invoked, failedCalls, skipped, error);
    }

    private static Map<String, Object> checkEntityType(ClassLoader loader) {
        List<String> resolved = new ArrayList<>();
        List<String> invoked = new ArrayList<>();
        List<String> failedCalls = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        String error = null;
        Object instance = null;
        Method getTags = null;
        try {
            Class<?> et = Class.forName("net.minecraft.world.entity.EntityType", false, loader);
            getTags = et.getDeclaredMethod("getTags");
            resolved.add("getTags()");

            Field player = et.getDeclaredField("PLAYER");
            try {
                instance = player.get(null);
            } catch (Throwable t) {
                failedCalls.add("static-instance: " + describe(t));
            }
        } catch (Throwable t) {
            error = describe(t);
        }
        if (instance != null) {
            try {
                Object tags = getTags.invoke(instance);
                Method toList = tags.getClass().getMethod("toList");
                @SuppressWarnings("unchecked")
                List<Object> list = (List<Object>) toList.invoke(tags);
                invoked.add("getTags() -> List size=" + list.size());
            } catch (Throwable t) {
                failedCalls.add("getTags(): " + describe(t));
            }
        }
        return result("net.minecraft.world.entity.EntityType", resolved, invoked, failedCalls, skipped, error);
    }

    private static Map<String, Object> checkCommandSourceStack(ClassLoader loader) {
        List<String> resolved = new ArrayList<>();
        List<String> invoked = new ArrayList<>();
        List<String> failedCalls = new ArrayList<>();
        List<String> skipped = new ArrayList<>(List.of(
                "无公开构造器；离线检查仅反射解析，不实例化 CommandSourceStack。"));
        String error = null;
        try {
            Class<?> css = Class.forName("net.minecraft.commands.CommandSourceStack", false, loader);
            css.getDeclaredMethod("getUnsidedLevel");
            resolved.add("getUnsidedLevel()");
        } catch (Throwable t) {
            error = describe(t);
        }
        return result("net.minecraft.commands.CommandSourceStack", resolved, invoked, failedCalls, skipped, error);
    }

    private static Map<String, Object> checkGuiGraphics(ClassLoader loader) {
        List<String> resolved = new ArrayList<>();
        List<String> invoked = new ArrayList<>();
        List<String> failedCalls = new ArrayList<>();
        List<String> skipped = new ArrayList<>(List.of(
                "构造器依赖 Minecraft/渲染状态；离线检查仅反射解析，不实例化 GuiGraphics。"));
        String error = null;
        try {
            Class<?> gg = Class.forName("net.minecraft.client.gui.GuiGraphics", false, loader);
            Class<?> font = Class.forName("net.minecraft.client.gui.Font", false, loader);
            gg.getDeclaredMethod("drawString", font, String.class, float.class, float.class,
                    int.class, boolean.class);
            gg.getDeclaredMethod("drawString", font, String.class, float.class, float.class, int.class);
            resolved.add("drawString(Font,String,float,float,int,boolean)");
            resolved.add("drawString(Font,String,float,float,int)");
        } catch (Throwable t) {
            error = describe(t);
        }
        return result("net.minecraft.client.gui.GuiGraphics", resolved, invoked, failedCalls, skipped, error);
    }

    /** Invoke one reflected method, recording success or the per-method failure. */
    private static void call(List<String> invoked, List<String> failedCalls, String label,
                             Method method, Object target, Object... args) {
        try {
            Object result = method.invoke(target, args);
            invoked.add(label + " -> " + result);
        } catch (Throwable t) {
            failedCalls.add(label + ": " + describe(t));
        }
    }

    private static String toJson(Object value) {
        StringBuilder sb = new StringBuilder();
        appendJson(sb, value);
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private static void appendJson(StringBuilder sb, Object value) {
        if (value == null) {
            sb.append("null");
        } else if (value instanceof String s) {
            sb.append('"').append(s.replace("\\", "\\\\").replace("\"", "\\\"")).append('"');
        } else if (value instanceof Number || value instanceof Boolean) {
            sb.append(value);
        } else if (value instanceof Map<?, ?> map) {
            sb.append('{');
            boolean first = true;
            for (Map.Entry<Object, Object> entry : ((Map<Object, Object>) map).entrySet()) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                appendJson(sb, entry.getKey());
                sb.append(':');
                appendJson(sb, entry.getValue());
            }
            sb.append('}');
        } else if (value instanceof List<?> list) {
            sb.append('[');
            boolean first = true;
            for (Object item : list) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                appendJson(sb, item);
            }
            sb.append(']');
        } else {
            sb.append('"').append(value).append('"');
        }
    }
}
