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
 *
 * Self-test for P4 phase D (registry delegation, forge-block refactor plan §3.3 / §4.1):
 *   A. legacy RegistryService contract (direct staging, snapshot, freeze, post-freeze reject),
 *   B. STAGED window model (open -> close -> frozen, outside-window writes throw),
 *   C. deferred factory staging + batched landing through the landing handler (first-wins),
 *   D. failure recording and retry on resolve / landing failures,
 *   E. per-registry views, registryKeys, counts and immutability,
 *   F. landing-handler accepted value (platform first-wins) and freeze listener,
 *   G. concurrency smoke test.
 * Run: java -cp build/classes:libs/* tools/kernel_selftest/PlatformForgeFamilyRegistrySelfTest.java
 */
import dev.puzzle.kernel.spi.RegistryMode;
import dev.puzzle.platform.forge.family.registry.RegistryService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

public final class PlatformForgeFamilyRegistrySelfTest {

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

    public static void main(String[] args) throws Exception {
        System.out.println("[platform-forge-family-registry] P4 phase D self-test");
        verifyLegacyContract();
        verifyWindowModel();
        verifyDeferredLanding();
        verifyFailuresAndRetry();
        verifyViewsAndCounts();
        verifyHandlerAcceptedValueAndListener();
        verifyNullArguments();
        verifyConcurrency();
        verifySwitchSemantics();
        System.out.println("[platform-forge-family-registry] " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ===================== H. bridge switch semantics (default-on) =====================

    private static void verifySwitchSemantics() {
        String property = net.minecraftforge.registries.ForgeRegistryBridge.ENABLED_PROPERTY;
        String previous = System.getProperty(property);
        try {
            System.clearProperty(property);
            check("delegation enabled by default (property unset)",
                    net.minecraftforge.registries.ForgeRegistryBridge.enabled());
            System.setProperty(property, "false");
            check("delegation disabled on explicit =false",
                    !net.minecraftforge.registries.ForgeRegistryBridge.enabled());
            System.setProperty(property, "true");
            check("delegation enabled on explicit =true",
                    net.minecraftforge.registries.ForgeRegistryBridge.enabled());
            System.setProperty(property, "0");
            check("unrecognised value treated as enabled",
                    net.minecraftforge.registries.ForgeRegistryBridge.enabled());
            System.setProperty(property, "");
            check("empty value treated as enabled",
                    net.minecraftforge.registries.ForgeRegistryBridge.enabled());
        } finally {
            if (previous == null) {
                System.clearProperty(property);
            } else {
                System.setProperty(property, previous);
            }
        }
    }

    // ===================== A. legacy contract (must not regress existing self-test) =====================

    private static void verifyLegacyContract() {
        RegistryService<String> registry = new RegistryService<>(RegistryMode.STAGED);
        check("registry mode = STAGED", registry.mode() == RegistryMode.STAGED);
        check("window initially open", registry.isWindowOpen() && !registry.isWindowClosed());
        check("not frozen initially", !registry.isFrozen());
        check("empty snapshot before any staging", registry.snapshot().isEmpty());

        registry.register("items", "probe_item", "value-a");
        registry.register("items", "probe_block", "value-b");
        registry.register("blocks", "probe_block", "value-c");
        check("staged registrations counted", registry.size() == 3);
        check("lookup finds staged entry",
                registry.lookup("items", "probe_item").isPresent()
                        && "value-a".equals(registry.lookup("items", "probe_item").get().value()));
        check("lookup returns empty for unknown id", registry.lookup("items", "missing").isEmpty());
        check("lookup returns empty for unknown registry", registry.lookup("nope", "probe_item").isEmpty());
        check("value() exposes direct staged value",
                registry.value("blocks", "probe_block").orElse(null) == "value-c");
        check("isPresent true for staged direct value", registry.isPresent("items", "probe_item"));
        check("isLanded false before landing/freeze", !registry.isLanded("items", "probe_item"));
        check("snapshot still empty before freeze", registry.snapshot().isEmpty());

        registry.freeze();
        check("registry frozen", registry.isFrozen());
        check("window closed after freeze", !registry.isWindowOpen() && registry.isWindowClosed());
        List<RegistryService.Entry> snapshot = registry.snapshot();
        check("snapshot holds all staged entries", snapshot.size() == 3);
        check("snapshot preserves declaration order",
                "probe_item".equals(snapshot.get(0).id())
                        && "probe_block".equals(snapshot.get(1).id())
                        && "probe_block".equals(snapshot.get(2).id())
                        && "items".equals(snapshot.get(0).registryKey())
                        && "blocks".equals(snapshot.get(2).registryKey()));
        check("snapshot is immutable", immutable(snapshot));
        check("freeze lands direct entries without a handler", registry.landedCount() == 3
                && registry.isLanded("items", "probe_item"));
        boolean frozenReject = false;
        try {
            registry.register("items", "late_item", "value-d");
        } catch (IllegalStateException e) {
            frozenReject = true;
        }
        check("post-freeze registration rejected", frozenReject);
        check("lookup still works after freeze",
                registry.lookup("blocks", "probe_block").isPresent());
        registry.freeze();
        check("second freeze idempotent", registry.snapshot().size() == 3 && registry.landedCount() == 3);
    }

    // ===================== B. STAGED window model =====================

    private static void verifyWindowModel() {
        RegistryService<String> registry = new RegistryService<>(RegistryMode.STAGED);
        registry.stage("minecraft:item", "probe:a", () -> "A");
        check("window open accepts staging", registry.isWindowOpen());
        registry.closeWindow();
        check("closeWindow closes window", !registry.isWindowOpen() && registry.isWindowClosed());
        check("closeWindow does not freeze", !registry.isFrozen());
        check("outside-window register throws ISE", throwsIse(() -> registry.register("minecraft:item", "probe:b", "B")));
        check("outside-window stage throws ISE", throwsIse(() -> registry.stage("minecraft:item", "probe:b", () -> "B")));
        check("rejected writes do not change staged size", registry.size() == 1);
        registry.closeWindow();
        check("closeWindow is idempotent", registry.isWindowClosed() && !registry.isFrozen());

        AtomicInteger freezeCalls = new AtomicInteger();
        registry.setFreezeListener(freezeCalls::incrementAndGet);
        registry.freeze();
        check("freeze after closeWindow publishes staged entries",
                registry.isFrozen() && registry.snapshot().size() == 1
                        && "A".equals(registry.snapshot().get(0).value()));
        check("freeze listener invoked once", freezeCalls.get() == 1);
        registry.freeze();
        check("second freeze does not re-fire listener", freezeCalls.get() == 1);

        boolean landRejected = false;
        try {
            registry.land("minecraft:item");
        } catch (IllegalStateException e) {
            landRejected = true;
        }
        check("land after freeze rejected", landRejected);
        boolean landAllRejected = false;
        try {
            registry.landAll();
        } catch (IllegalStateException e) {
            landAllRejected = true;
        }
        check("landAll after freeze rejected", landAllRejected);
        check("stage after freeze rejected", throwsIse(() -> registry.stage("minecraft:item", "probe:late", () -> "late")));
        check("register after freeze rejected", throwsIse(() -> registry.register("minecraft:item", "probe:late", "late")));
        check("freeze does not land rejected entries", registry.size() == 1);
    }

    // ===================== C. deferred staging + batched landing =====================

    private static void verifyDeferredLanding() {
        RegistryService<String> registry = new RegistryService<>(RegistryMode.STAGED);
        AtomicInteger factoryCalls = new AtomicInteger();
        List<String> landedOrder = new ArrayList<>();
        List<String> handlerIds = new ArrayList<>();
        registry.setLandingHandler((registryKey, id, value) -> {
            handlerIds.add(id);
            landedOrder.add(registryKey + "#" + id + "=" + value);
            return value;
        });

        boolean staged = registry.stage("minecraft:item", "probe:item", () -> {
            factoryCalls.incrementAndGet();
            return "item-value";
        });
        check("deferred stage accepted", staged);
        check("deferred supplier not invoked at staging", factoryCalls.get() == 0);
        check("deferred entry isStaged", registry.isStaged("minecraft:item", "probe:item"));
        check("deferred entry not visible before landing",
                !registry.isPresent("minecraft:item", "probe:item")
                        && registry.value("minecraft:item", "probe:item").isEmpty()
                        && registry.lookup("minecraft:item", "probe:item").isEmpty());
        check("deferred entry not landed before landing", !registry.isLanded("minecraft:item", "probe:item"));

        registry.register("minecraft:item", "probe:direct", "direct-value");
        registry.stage("minecraft:block", "probe:block", () -> {
            factoryCalls.incrementAndGet();
            return "block-value";
        });
        check("all three entries staged", registry.size() == 3);
        check("land(item) lands item batch only", registry.land("minecraft:item") == 2);
        check("item factory invoked exactly once at landing", factoryCalls.get() == 1);
        check("handler saw item entries in declaration order",
                List.of("probe:item", "probe:direct").equals(handlerIds));
        check("item deferred entry visible after landing",
                registry.isPresent("minecraft:item", "probe:item")
                        && "item-value".equals(registry.value("minecraft:item", "probe:item").orElse(null)));
        check("item entry marked landed", registry.isLanded("minecraft:item", "probe:item"));
        check("block entry untouched by item landing",
                !registry.isLanded("minecraft:block", "probe:block")
                        && registry.value("minecraft:block", "probe:block").isEmpty());
        check("land(item) again is a no-op",
                registry.land("minecraft:item") == 0 && factoryCalls.get() == 1);
        check("landAll lands remaining block", registry.landAll() == 1);
        check("block factory invoked once", factoryCalls.get() == 2);
        check("handler saw each entry once", handlerIds.size() == 3);
        check("handler values in declaration order",
                List.of("minecraft:item#probe:item=item-value",
                        "minecraft:item#probe:direct=direct-value",
                        "minecraft:block#probe:block=block-value").equals(landedOrder));
        check("landed count = 3", registry.landedCount() == 3);
        check("landAll again is a no-op", registry.landAll() == 0);

        registry.freeze();
        check("frozen snapshot holds all landed entries", registry.snapshot().size() == 3);
        check("freeze does not re-invoke handler or factories",
                handlerIds.size() == 3 && factoryCalls.get() == 2);

        // first-wins on duplicate keys (direct and deferred mixed)
        RegistryService<String> dup = new RegistryService<>(RegistryMode.STAGED);
        dup.register("minecraft:item", "probe:dup", "first");
        dup.register("minecraft:item", "probe:dup", "second");
        check("duplicate direct register keeps first", dup.size() == 1
                && "first".equals(dup.value("minecraft:item", "probe:dup").orElse(null)));
        check("duplicate stage returns false", !dup.stage("minecraft:item", "probe:dup", () -> "third"));
        check("duplicate stage keeps first", dup.size() == 1
                && "first".equals(dup.value("minecraft:item", "probe:dup").orElse(null)));
        RegistryService<String> dup2 = new RegistryService<>(RegistryMode.STAGED);
        AtomicInteger secondFactory = new AtomicInteger();
        dup2.stage("minecraft:item", "probe:dup", () -> "first");
        check("second deferred duplicate rejected", !dup2.stage("minecraft:item", "probe:dup", () -> {
            secondFactory.incrementAndGet();
            return "second";
        }));
        dup2.landAll();
        check("first deferred value wins and second factory never runs",
                "first".equals(dup2.value("minecraft:item", "probe:dup").orElse(null))
                        && secondFactory.get() == 0);
    }

    // ===================== D. failures and retry =====================

    private static void verifyFailuresAndRetry() {
        RegistryService<String> registry = new RegistryService<>(RegistryMode.STAGED);
        AtomicInteger supplierCalls = new AtomicInteger();
        AtomicInteger handlerCalls = new AtomicInteger();
        AtomicBoolean handlerReady = new AtomicBoolean(false);
        registry.setLandingHandler((registryKey, id, value) -> {
            handlerCalls.incrementAndGet();
            if (!handlerReady.get()) {
                throw new IllegalStateException("platform not ready");
            }
            return value;
        });

        registry.stage("minecraft:item", "probe:flaky", () -> {
            if (supplierCalls.incrementAndGet() == 1) {
                throw new RuntimeException("supplier boom");
            }
            return "flaky-value";
        });
        registry.stage("minecraft:item", "probe:blocked", () -> "blocked-value");

        int firstPass = registry.land("minecraft:item");
        check("failed resolve and failed landing land nothing", firstPass == 0);
        check("failures recorded for both entries", registry.failures().size() == 2);
        RegistryService.Failure flakyFailure = findFailure(registry.failures(), "probe:flaky");
        RegistryService.Failure blockedFailure = findFailure(registry.failures(), "probe:blocked");
        check("resolve failure recorded with stage=resolve",
                flakyFailure != null && "resolve".equals(flakyFailure.stage())
                        && flakyFailure.cause().getMessage().contains("supplier boom"));
        check("landing failure recorded with stage=land",
                blockedFailure != null && "land".equals(blockedFailure.stage()));
        check("failed entries stay hidden",
                !registry.isPresent("minecraft:item", "probe:flaky")
                        && !registry.isPresent("minecraft:item", "probe:blocked"));
        check("failed entries not marked landed", registry.landedCount() == 0);

        handlerReady.set(true);
        int retryPass = registry.land("minecraft:item");
        check("retry lands both entries", retryPass == 2);
        check("supplier retried once more and cached",
                supplierCalls.get() == 2
                        && "flaky-value".equals(registry.value("minecraft:item", "probe:flaky").orElse(null)));
        check("landing handler retried for blocked entry", handlerCalls.get() == 3);
        check("retry clears recorded failures", registry.failures().isEmpty());
        check("retry marks entries landed", registry.isLanded("minecraft:item", "probe:flaky")
                && registry.isLanded("minecraft:item", "probe:blocked"));

        // supplier returning null is a failure, excluded from snapshot
        RegistryService<String> nulling = new RegistryService<>(RegistryMode.STAGED);
        nulling.stage("minecraft:item", "probe:null", () -> null);
        nulling.stage("minecraft:item", "probe:ok", () -> "ok");
        nulling.freeze();
        check("null supplier value recorded as failure",
                nulling.failures().size() == 1
                        && "resolve".equals(nulling.failures().get(0).stage())
                        && nulling.failures().get(0).cause() instanceof NullPointerException);
        check("failed entry excluded from frozen snapshot",
                nulling.snapshot().size() == 1 && "probe:ok".equals(nulling.snapshot().get(0).id()));
        check("successful sibling still landed and visible",
                nulling.isPresent("minecraft:item", "probe:ok")
                        && !nulling.isPresent("minecraft:item", "probe:null"));

        // freeze listener exception never aborts freeze
        RegistryService<String> listenerBoom = new RegistryService<>(RegistryMode.STAGED);
        listenerBoom.register("minecraft:item", "probe:a", "A");
        listenerBoom.setFreezeListener(() -> {
            throw new RuntimeException("listener boom");
        });
        listenerBoom.freeze();
        check("freeze listener exception does not abort freeze",
                listenerBoom.isFrozen() && listenerBoom.snapshot().size() == 1
                        && listenerBoom.failures().size() == 1);
    }

    // ===================== E. views and counts =====================

    private static void verifyViewsAndCounts() {
        RegistryService<String> registry = new RegistryService<>(RegistryMode.STAGED);
        registry.register("minecraft:item", "mod:item_a", "a");
        registry.register("minecraft:block", "mod:block_a", "b");
        registry.stage("minecraft:item", "mod:item_b", () -> "c");
        check("size() counts staged entries", registry.size() == 3);
        check("size(registryKey) filters", registry.size("minecraft:item") == 2
                && registry.size("minecraft:block") == 1 && registry.size("minecraft:fluid") == 0);
        check("registryKeys preserves declaration order",
                List.of("minecraft:item", "minecraft:block").equals(new ArrayList<>(registry.registryKeys())));
        check("registryKeys view is immutable", throwsUnsupported(() -> registry.registryKeys().add("x")));
        check("view before landing only shows visible entries",
                registry.view("minecraft:item").size() == 1
                        && "mod:item_a".equals(registry.view("minecraft:item").get(0).id()));
        check("view is immutable", immutable(registry.view("minecraft:item")));
        check("view of unknown registry empty", registry.view("unknown:registry").isEmpty());

        registry.land("minecraft:item");
        List<RegistryService.Entry> itemView = registry.view("minecraft:item");
        check("view after landing holds registry entries in order",
                itemView.size() == 2 && "mod:item_a".equals(itemView.get(0).id())
                        && "mod:item_b".equals(itemView.get(1).id())
                        && "c".equals(itemView.get(1).value()));
        check("view excludes other registries",
                itemView.stream().allMatch(e -> "minecraft:item".equals(e.registryKey())));
        check("resolvedCount counts resolved values", registry.resolvedCount() == 3);
        check("landedCount counts landed entries", registry.landedCount() == 2);
    }

    // ===================== F. handler accepted value + listener =====================

    private static void verifyHandlerAcceptedValueAndListener() {
        RegistryService<String> registry = new RegistryService<>(RegistryMode.STAGED);
        List<String> seen = new ArrayList<>();
        registry.setLandingHandler((registryKey, id, value) -> {
            seen.add(value);
            return "existing-in-platform"; // platform keeps first registration
        });
        registry.stage("minecraft:item", "mod:item", () -> "new-value");
        check("landing handler receives resolved value", registry.land("minecraft:item") == 1
                && List.of("new-value").equals(seen));
        check("entry resolves to the value accepted by the platform",
                "existing-in-platform".equals(registry.value("minecraft:item", "mod:item").orElse(null)));
        registry.freeze();
        check("frozen snapshot carries accepted value",
                registry.snapshot().size() == 1
                        && "existing-in-platform".equals(registry.snapshot().get(0).value()));

        RegistryService<String> noHandler = new RegistryService<>(RegistryMode.STAGED);
        noHandler.stage("minecraft:item", "mod:item", () -> "value");
        check("land without handler resolves and marks landed",
                noHandler.land("minecraft:item") == 1
                        && noHandler.isLanded("minecraft:item", "mod:item")
                        && "value".equals(noHandler.value("minecraft:item", "mod:item").orElse(null)));

        check("landingHandler() getter returns installed handler",
                registry.landingHandler() != null && noHandler.landingHandler() == null);
    }

    // ===================== G. null args + concurrency =====================

    private static void verifyNullArguments() {
        RegistryService<String> registry = new RegistryService<>(RegistryMode.STAGED);
        check("register null registryKey rejected", throwsNpe(() -> registry.register(null, "id", "v")));
        check("register null id rejected", throwsNpe(() -> registry.register("reg", null, "v")));
        check("register null value rejected", throwsNpe(() -> registry.register("reg", "id", null)));
        check("stage null factory rejected", throwsNpe(() -> registry.stage("reg", "id", null)));
        check("land null registryKey rejected", throwsNpe(() -> registry.land(null)));
        check("view null registryKey rejected", throwsNpe(() -> registry.view(null)));
        check("constructor null mode rejected", throwsNpe(() -> new RegistryService<String>(null)));
    }

    private static void verifyConcurrency() throws Exception {
        RegistryService<String> registry = new RegistryService<>(RegistryMode.STAGED);
        AtomicInteger handlerCalls = new AtomicInteger();
        registry.setLandingHandler((registryKey, id, value) -> {
            handlerCalls.incrementAndGet();
            return value;
        });
        int threads = 4;
        int perThread = 25;
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        for (int t = 0; t < threads; t++) {
            final int thread = t;
            Thread worker = new Thread(() -> {
                try {
                    start.await();
                    for (int i = 0; i < perThread; i++) {
                        final int index = i;
                        Supplier<String> factory = () -> "v" + thread + "_" + index;
                        registry.stage("minecraft:item", "mod:t" + thread + "_" + index, factory);
                    }
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            }, "registry-selftest-" + t);
            worker.start();
        }
        start.countDown();
        boolean finished = done.await(10, TimeUnit.SECONDS);
        check("concurrent staging completes", finished);
        check("concurrent staging keeps every unique key", registry.size() == threads * perThread);
        int landed = registry.landAll();
        check("concurrent entries land exactly once", landed == threads * perThread
                && handlerCalls.get() == threads * perThread);
        registry.freeze();
        check("frozen snapshot holds all concurrent entries",
                registry.snapshot().size() == threads * perThread);
        check("snapshot order stable across threads (unmodifiable)",
                immutable(registry.snapshot()));

        // concurrent duplicate key: exactly one stage wins
        RegistryService<String> race = new RegistryService<>(RegistryMode.STAGED);
        CountDownLatch raceStart = new CountDownLatch(1);
        CountDownLatch raceDone = new CountDownLatch(8);
        AtomicInteger winners = new AtomicInteger();
        for (int t = 0; t < 8; t++) {
            final int thread = t;
            new Thread(() -> {
                try {
                    raceStart.await();
                    if (race.stage("minecraft:item", "mod:same", () -> "v" + thread)) {
                        winners.incrementAndGet();
                    }
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                } finally {
                    raceDone.countDown();
                }
            }).start();
        }
        raceStart.countDown();
        raceDone.await(10, TimeUnit.SECONDS);
        check("concurrent duplicate key has exactly one winner",
                winners.get() == 1 && race.size() == 1);
    }

    // ===================== helpers =====================

    private static RegistryService.Failure findFailure(List<RegistryService.Failure> failures, String id) {
        for (RegistryService.Failure failure : failures) {
            if (failure.id().equals(id)) {
                return failure;
            }
        }
        return null;
    }

    private static boolean throwsIse(Runnable action) {
        try {
            action.run();
            return false;
        } catch (IllegalStateException expected) {
            return true;
        }
    }

    private static boolean throwsNpe(Runnable action) {
        try {
            action.run();
            return false;
        } catch (NullPointerException expected) {
            return true;
        }
    }

    private static boolean throwsUnsupported(Runnable action) {
        try {
            action.run();
            return false;
        } catch (UnsupportedOperationException expected) {
            return true;
        }
    }

    private static boolean immutable(List<?> list) {
        try {
            list.add(null);
            return false;
        } catch (UnsupportedOperationException e) {
            return true;
        }
    }

    private PlatformForgeFamilyRegistrySelfTest() {
    }
}