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
package net.minecraftforge.registries;

import dev.puzzle.kernel.spi.RegistryMode;
import dev.puzzle.platform.forge.family.registry.RegistryService;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/**
 * P4 阶段 D / round7 切默认：Forge 注册表到 {@code platform-forge-family} {@link RegistryService}
 * 的桥。
 *
 * <p>默认启用：属性未设置或取值无法识别时，{@link DeferredRegister}/{@link RegistryObject}/
 * {@link RegisterEvent} 走 family STAGED→land→freeze 委托路径。唯一显式退回旧路径的口子是
 * {@code -Dpuzzle.platform.family.registry=false}（旧 NeoForge Pending 队列 + 直写原版注册表），
 * 供回归/应急使用。委托路径下：</p>
 * <ul>
 *   <li>{@link DeferredRegister#register(String, java.util.function.Supplier)} 把条目暂存进
 *       共享 {@link RegistryService}（first-wins，窗口关闭/冻结后写入抛
 *       {@link IllegalStateException}）；</li>
 *   <li>{@code ForgeRegisterEventDriver} 在每个注册表的 RegisterEvent 派发完毕后调用
 *       {@link #landRegistry}，由本桥的 {@link RegistryService.LandingHandler} 把暂存条目批量
 *       写入原版注册表（保留 first-wins，并通知 {@code RegistryCallbackCompat}）；</li>
 *   <li>全部注册表事件结束后调用 {@link #freeze()} 关闭窗口并发布不可变快照；此后
 *       {@link RegistryObject#get()}/{@link RegistryObject#isPresent()} 直接经 service 解析。</li>
 * </ul>
 */
public final class ForgeRegistryBridge {

    /** System property selecting the RegistryService delegation path for the Forge registry. */
    public static final String ENABLED_PROPERTY = "puzzle.platform.family.registry";

    private static volatile RegistryService<Object> service = newService();

    private ForgeRegistryBridge() {
    }

    private static RegistryService<Object> newService() {
        RegistryService<Object> created = new RegistryService<>(RegistryMode.STAGED);
        created.setLandingHandler(ForgeRegistryBridge::landIntoVanilla);
        created.setFreezeListener(() -> {
            System.out.println("[Puzzle] platform-forge-family registry frozen: "
                    + "staged=" + created.size()
                    + " resolved=" + created.resolvedCount()
                    + " landed=" + created.landedCount()
                    + " snapshot=" + created.snapshot().size()
                    + " failures=" + created.failures().size());
        });
        return created;
    }

    /**
     * Whether the family RegistryService delegation path is active for this JVM.
     *
     * <p>Default-on: the property is unset (or any value other than the literal {@code false})
     * delegates through the family service; only the explicit {@code -Dpuzzle.platform.family.registry=false}
     * selects the legacy NeoForge Pending queue + direct vanilla registration fallback.</p>
     */
    public static boolean enabled() {
        String value = System.getProperty(ENABLED_PROPERTY);
        return value == null || !value.trim().equalsIgnoreCase("false");
    }

    /** The shared STAGED registry service backing the Forge registry path (family delegation). */
    public static RegistryService<Object> service() {
        return service;
    }

    /** Family service registry key string for a Forge registry key (e.g. {@code minecraft:item}). */
    public static String registryKey(ResourceKey<?> key) {
        return key.location().toString();
    }

    /**
     * Batch-land every staged entry of one registry after its RegisterEvent has been delivered to
     * all mod buses. No-op once frozen (late pass): late staging itself already throws in the
     * service, so nothing new can be queued after freeze.
     */
    public static int landRegistry(ResourceKey<? extends Registry<?>> key) {
        RegistryService<Object> current = service;
        String registryKey = key.location().toString();
        if (current.isFrozen()) {
            if (current.size(registryKey) > 0) {
                System.out.println("[Puzzle] family registry frozen; skipping late landing for "
                        + registryKey);
            }
            return 0;
        }
        return current.land(registryKey);
    }

    /** Freeze the shared service (closes the window, lands leftovers, publishes the snapshot). */
    public static void freeze() {
        service.freeze();
    }

    /** Introspection for probes/logs: frozen state of the shared service. */
    public static boolean frozen() {
        return service.isFrozen();
    }

    /** Introspection for probes/logs: number of staged entries in the shared service. */
    public static int stagedCount() {
        return service.size();
    }

    /** Introspection for probes/logs: number of landed entries in the shared service. */
    public static int landedCount() {
        return service.landedCount();
    }

    /** Introspection for probes/logs: number of entries in the frozen snapshot. */
    public static int snapshotSize() {
        return service.snapshot().size();
    }

    /** Test-only: swap in a fresh service instance. */
    public static synchronized void resetForTests() {
        service = newService();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object landIntoVanilla(String registryKey, String id, Object value) {
        ResourceLocation registryId = ResourceLocation.parse(registryKey);
        Registry<?> registry = (Registry<?>) BuiltInRegistries.REGISTRY.get(registryId);
        if (registry == null) {
            registry = net.neoforged.neoforge.registries.NeoForgeRegistries.byId(registryId);
        }
        if (registry == null) {
            throw new IllegalStateException("unknown registry " + registryKey);
        }
        Registry<Object> target = (Registry<Object>) writableRegistry(registry);
        ResourceLocation entryId = ResourceLocation.parse(id);
        if (target.containsKey(entryId)) {
            return target.get(entryId); // first-wins: keep the value already in the registry
        }
        if (Boolean.getBoolean("puzzle.debug.registry")) {
            System.out.println("[Puzzle] family reg " + registryKey + " <- " + id);
        }
        Registry.register((Registry) target, entryId, value);
        dev.puzzle.compat.RegistryCallbackCompat.notifyAdd((Registry) target, value);
        return value;
    }

    /** Some mods hand us a registry proxy; unwrap to the writable registry (parity with the NeoForge flush path). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Registry<?> writableRegistry(Registry<?> registry) {
        if (registry instanceof WritableRegistry<?>) {
            return registry;
        }
        for (Class<?> type = registry.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (java.lang.reflect.Field field : type.getDeclaredFields()) {
                if (!Registry.class.isAssignableFrom(field.getType())) {
                    continue;
                }
                try {
                    field.setAccessible(true);
                    Object inner = field.get(registry);
                    if (inner instanceof Registry<?> candidate) {
                        return candidate;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return registry;
    }
}