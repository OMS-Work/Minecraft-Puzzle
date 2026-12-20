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
import java.lang.reflect.Proxy;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.impl.ForgeReloadListeners;

/**
 * Self-test for the Forge server-side reload listener collector across a manager replacement
 * (the {@code /reload} lifecycle): listeners registered before a reload must be re-installed onto
 * the replacement manager, not dropped by a one-shot install cursor.
 *
 * <p>The collector bookkeeping is exercised against {@link ResourceManager} proxies; the real
 * {@code registerReloadListener} call onto a vanilla {@link ReloadableResourceManager} is covered
 * by the conformance server run.</p>
 *
 * <p>Run: java -cp build/classes:libs/*:run-test/.puzzle/game/minecraft-1.21.1-mojmap.jar
 * tools/kernel_selftest/PlatformForgeReloadListenersSelfTest.java</p>
 */
public final class PlatformForgeReloadListenersSelfTest {

    private static int passed;
    private static int failed;

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("  ok   " + name);
        } else {
            failed++;
            System.out.println("  FAIL " + name);
        }
    }

    /** A no-op {@link ResourceManager} proxy; the collector only inspects manager identity/type. */
    private static ResourceManager proxyManager() {
        return (ResourceManager) Proxy.newProxyInstance(
                ResourceManager.class.getClassLoader(),
                new Class<?>[]{ResourceManager.class},
                (proxy, method, args) -> {
                    if (method.getReturnType() == boolean.class) {
                        return false;
                    }
                    if (method.getReturnType() == int.class) {
                        return 0;
                    }
                    return null;
                });
    }

    public static void main(String[] args) {
        System.out.println("[platform-forge-reload-listeners] reload lifecycle self-test");

        ResourceManager first = proxyManager();
        ResourceManager replacement = proxyManager();

        PreparableReloadListener listenerOne = (barrier, manager, profilerFiller, profilerFiller2,
                executor, executor2) -> null;

        ForgeReloadListeners.add(null, listenerOne);
        ForgeReloadListeners.attach(first);
        check("listener installed on the first manager", ForgeReloadListeners.installedOn(first) == 1);

        // Simulate a datapack reload replacing the resource manager: the previously registered
        // listener must be re-installed onto the replacement manager.
        ForgeReloadListeners.attach(replacement);
        check("listener re-installed on the replacement manager",
                ForgeReloadListeners.installedOn(replacement) == 1);
        check("first manager still holds its listener", ForgeReloadListeners.installedOn(first) == 1);

        PreparableReloadListener listenerTwo = (barrier, manager, profilerFiller, profilerFiller2,
                executor, executor2) -> null;
        ForgeReloadListeners.add(null, listenerTwo);
        check("second listener installed on the current manager",
                ForgeReloadListeners.installedOn(replacement) == 2);

        System.out.println("[platform-forge-reload-listeners] " + passed + " passed, "
                + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
