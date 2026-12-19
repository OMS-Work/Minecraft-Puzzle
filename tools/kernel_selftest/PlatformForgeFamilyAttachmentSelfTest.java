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
 * Self-test for P4 stage E: family AttachmentService abstraction + Forge capability shim contract.
 *   A. AttachmentService: attach/get/has/remove/clear/snapshot/entries, immutability, callbacks,
 *      owner isolation, argument validation, concurrency smoke, global singleton.
 *   B. LazyOptional: of/empty/resolve/isPresent/ifPresent/orElse/map/cast/invalidate/equals.
 *   C. Forge capability shim: CapabilityManager register/byName/byToken/registered/resolve,
 *      Capability token accessors, RegisterCapabilitiesEvent delegation (IModBusEvent),
 *      ICapabilityProvider default empty, AttachCapabilitiesEvent structural surface.
 * Run: java -cp build/classes:libs/* tools/kernel_selftest/PlatformForgeFamilyAttachmentSelfTest.java
 */
import dev.puzzle.platform.forge.family.attachment.AttachmentService;
import dev.puzzle.platform.forge.family.attachment.AttachmentService.Entry;
import net.minecraftforge.impl.CapabilityAttachBridge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.LazyOptional;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

public final class PlatformForgeFamilyAttachmentSelfTest {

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

    /** Probe capability instance type registered against the shim CapabilityManager. */
    public static final class ProbeImpl {
        private final String label;

        ProbeImpl(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return "ProbeImpl[" + label + "]";
        }
    }

    public static void main(String[] args) {
        System.out.println("[platform-forge-family-attachment] P4 stage E self-test");

        verifyAttachmentService();
        verifyLazyOptional();
        verifyCapabilityShim();
        verifyCreationHookBridge();

        System.out.println("[platform-forge-family-attachment] " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ===================== A. AttachmentService =====================

    private static void verifyAttachmentService() {
        AttachmentService svc = new AttachmentService();
        Object owner = new Object();

        check("fresh service size 0", svc.size(owner) == 0);
        svc.attach(owner, "probe:a", "value-a");
        check("get returns attached value", "value-a".equals(svc.get(owner, "probe:a").orElse(null)));
        check("has attached key", svc.has(owner, "probe:a"));
        check("missing key resolves empty", svc.get(owner, "probe:b").isEmpty());
        check("size counts attachment", svc.size(owner) == 1);

        Map<String, Object> snapshot = svc.snapshot(owner);
        check("snapshot carries key/value",
                snapshot.containsKey("probe:a") && "value-a".equals(snapshot.get("probe:a")));
        check("snapshot is immutable", rejectsMutation(() -> snapshot.put("x", 1)));
        List<Entry> entries = svc.entries(owner);
        check("entries carry key/value",
                entries.size() == 1 && "probe:a".equals(entries.get(0).key())
                        && "value-a".equals(entries.get(0).value()));
        check("entries are immutable", rejectsMutation(() -> entries.add(null)));

        // replace fires the previous entry's remove callback (callback belongs to the removed entry)
        List<String> removed = new ArrayList<>();
        svc.attach(owner, "probe:a", "value-a", removed::add);
        svc.attach(owner, "probe:a", "value-a2");
        check("replace fires remove callback with previous value", removed.equals(List.of("value-a")));
        svc.attach(owner, "probe:a", "value-a3");
        check("replace without callback keeps earlier callback list", removed.size() == 1);

        // explicit remove
        Object previous = svc.remove(owner, "probe:a");
        check("remove returns previous value", "value-a3".equals(previous));
        check("remove drops attachment", svc.size(owner) == 0 && !svc.has(owner, "probe:a"));
        check("remove absent owner+key returns null", svc.remove(owner, "nope") == null);

        // clear drops every attachment on an owner and fires callbacks
        Object owner2 = new Object();
        List<String> cleared = new ArrayList<>();
        svc.attach(owner2, "k1", "v1", cleared::add);
        svc.attach(owner2, "k2", "v2");
        svc.attach(owner2, "k1", "v1b");
        check("ownerCount counts live owners", svc.ownerCount() == 1);
        svc.clear(owner2);
        check("clear fires callbacks for replaced entry", cleared.equals(List.of("v1")));
        check("clear drops owner", svc.ownerCount() == 0 && svc.snapshot(owner2).isEmpty());

        // owners are isolated
        Object owner3 = new Object();
        svc.attach(owner3, "k", "v3");
        check("attachments are isolated per owner",
                "v3".equals(svc.get(owner3, "k").orElse(null))
                        && svc.get(owner2, "k1").isEmpty());

        // argument validation
        check("null owner rejected", rejected(() -> svc.attach(null, "k", "v")));
        check("blank key rejected", rejected(() -> svc.attach(owner, "   ", "v")));
        check("null value rejected", rejected(() -> svc.attach(owner, "k", null)));
        check("null key get/remove tolerated", svc.get(owner, null).isEmpty() && svc.remove(owner, null) == null);

        // global singleton
        check("global service is a non-null singleton",
                AttachmentService.global() != null
                        && AttachmentService.global() == AttachmentService.global());

        // concurrency smoke: concurrent attach/get must not corrupt the store
        AttachmentService concurrent = new AttachmentService();
        List<Thread> threads = new ArrayList<>();
        for (int t = 0; t < 4; t++) {
            final int thread = t;
            Thread threadHandle = new Thread(() -> {
                for (int i = 0; i < 500; i++) {
                    concurrent.attach(owner, "t" + thread + "-" + i, "v" + thread + "-" + i);
                    concurrent.get(owner, "t" + thread + "-" + i);
                }
            });
            threads.add(threadHandle);
            threadHandle.start();
        }
        boolean concurrentOk = true;
        for (Thread thread : threads) {
            try {
                thread.join();
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                concurrentOk = false;
            }
        }
        check("concurrent attach/get completes without corruption", concurrentOk && concurrent.size(owner) == 2000);
    }

    // ===================== B. LazyOptional =====================

    private static void verifyLazyOptional() {
        LazyOptional<String> present = LazyOptional.of("hello");
        check("present optional isPresent", present.isPresent());
        check("present optional resolves value", "hello".equals(present.resolve()));
        AtomicReference<String> seen = new AtomicReference<>();
        present.ifPresent(seen::set);
        check("ifPresent invoked on present optional", "hello".equals(seen.get()));
        check("orElse returns held value", "hello".equals(present.orElse("fallback")));
        check("map transforms held value", "HELLO".equals(present.map(String::toUpperCase).resolve()));
        LazyOptional<Object> casted = present.cast();
        check("cast keeps present instance", casted.isPresent() && "hello".equals(casted.resolve()));
        check("equals/hashCode match equal optionals",
                present.equals(LazyOptional.of("hello"))
                        && present.hashCode() == LazyOptional.of("hello").hashCode());

        LazyOptional<String> lazy = LazyOptional.of(() -> "lazy");
        check("lazy supplier resolves on demand", "lazy".equals(lazy.resolve()));
        lazy.invalidate();
        check("invalidate drops cached instance", "lazy".equals(lazy.resolve()));

        LazyOptional<String> empty = LazyOptional.empty();
        check("empty optional is absent", !empty.isPresent());
        check("empty orElse returns fallback", "fallback".equals(empty.orElse("fallback")));
        check("empty map stays empty", !empty.map(String::toUpperCase).isPresent());
        AtomicReference<Object> none = new AtomicReference<>();
        empty.ifPresent(none::set);
        check("empty ifPresent is a no-op", none.get() == null);
        check("empty optional equals another empty", empty.equals(LazyOptional.empty()));
    }

    // ===================== C. Forge capability shim =====================

    private static void verifyCapabilityShim() {
        // Default provider exposes an empty optional.
        ICapabilityProvider emptyProvider = new ICapabilityProvider() {
        };
        LazyOptional<?> emptyCapability = emptyProvider.getCapability(null, null);
        check("default ICapabilityProvider#getCapability is empty",
                emptyCapability != null && !emptyCapability.isPresent());

        // Register through the manager; resolve back by name and token.
        ICapabilityProvider probeProvider = new ICapabilityProvider() {
            @Override
            public <T> LazyOptional<T> getCapability(Capability<T> capability, net.minecraft.core.Direction side) {
                if (capability != null && ProbeImpl.class.equals(capability.token().type())) {
                    return LazyOptional.of(new ProbeImpl("probe")).cast();
                }
                return LazyOptional.empty();
            }
        };

        Capability<ProbeImpl> capability =
                CapabilityManager.register(ProbeImpl.class, "probe-capability:probe", probeProvider);
        check("manager registers capability", capability != null);
        check("capability name kept", "probe-capability:probe".equals(capability.name()));
        check("capability token type matches", ProbeImpl.class.equals(capability.token().type()));
        check("capability provider kept", capability.provider() == probeProvider);
        check("manager byName resolves capability",
                CapabilityManager.byName("probe-capability:probe").orElse(null) == capability);
        check("manager byToken resolves capability",
                CapabilityManager.byToken(capability.token()).orElse(null) == capability);
        check("manager registered snapshot contains capability",
                CapabilityManager.registered().contains(capability));

        // Provider resolution through the manager helper.
        LazyOptional<ProbeImpl> resolved = CapabilityManager.resolve(probeProvider, capability, null);
        check("manager resolve supplies present instance",
                resolved.isPresent() && resolved.resolve() instanceof ProbeImpl);
        LazyOptional<ProbeImpl> missing =
                CapabilityManager.resolve(probeProvider, null, null);
        check("manager resolve null capability stays empty", !missing.isPresent());

        // RegisterCapabilitiesEvent delegates to the manager and marks itself as a mod-bus event.
        RegisterCapabilitiesEvent event = new RegisterCapabilitiesEvent(null);
        event.register(ProbeImpl.class, "probe-capability:other", probeProvider);
        Collection<Capability<?>> registered = event.registered();
        check("event registered snapshot grew", registered.size() >= 2);
        boolean modBusEvent;
        try {
            Class<?> iModBusEvent = Class.forName("net.minecraftforge.fml.event.IModBusEvent");
            modBusEvent = iModBusEvent.isAssignableFrom(event.getClass());
        } catch (ClassNotFoundException notFound) {
            modBusEvent = false;
        }
        check("RegisterCapabilitiesEvent implements IModBusEvent", modBusEvent);

        // AttachCapabilitiesEvent structural surface (behavioral attach/resolve is covered by the
        // probe-capability conformance build and the server smoke test).
        try {
            Class<?> attachEvent = Class.forName("net.minecraftforge.event.AttachCapabilitiesEvent");
            Class<?> genericEvent = Class.forName("net.minecraftforge.eventbus.api.GenericEvent");
            check("AttachCapabilitiesEvent exists", attachEvent != null);
            check("AttachCapabilitiesEvent extends GenericEvent", genericEvent.isAssignableFrom(attachEvent));
            for (String method : List.of("addCapability", "getCapability", "getCapabilities",
                    "addListener", "getListeners", "getObject")) {
                boolean present = Arrays.stream(attachEvent.getMethods())
                        .anyMatch(m -> m.getName().equals(method));
                check("AttachCapabilitiesEvent exposes #" + method, present);
            }
        } catch (ClassNotFoundException notFound) {
            check("AttachCapabilitiesEvent class loadable", false);
        }
    }

    // ===================== D. Creation-hook object-level bridge =====================

    private static void verifyCreationHookBridge() {
        // The bridge exposes the four creation entry points plus the object-level resolver.
        java.util.Set<String> expected = java.util.Set.of(
                "onEntity", "onBlockEntity", "onItemStack", "onLevel", "resolve");
        java.util.Set<String> actual = new java.util.HashSet<>();
        for (Method m : CapabilityAttachBridge.class.getMethods()) {
            actual.add(m.getName());
        }
        check("bridge exposes creation entry points + resolver", actual.containsAll(expected));

        ICapabilityProvider probeProvider = new ICapabilityProvider() {
            @Override
            public <T> LazyOptional<T> getCapability(Capability<T> capability, net.minecraft.core.Direction side) {
                if (capability != null && ProbeImpl.class.equals(capability.token().type())) {
                    return LazyOptional.of(new ProbeImpl("probe")).cast();
                }
                return LazyOptional.empty();
            }
        };
        Capability<ProbeImpl> capability = CapabilityManager.register(
                ProbeImpl.class, "probe-capability:bridge", probeProvider);

        // Attach the provider straight onto the family service under a string key (this mirrors the
        // AttachCapabilitiesEvent#addCapability mirror), then resolve against the owner. The event
        // / ResourceLocation path is covered by the probe-capability conformance build.
        Object owner = new Object();
        AttachmentService.global().attach(owner, "probe-capability:bridge", probeProvider);

        LazyOptional<ProbeImpl> resolved = CapabilityAttachBridge.resolve(owner, capability, null);
        check("object-level resolver resolves attached provider",
                resolved.isPresent() && resolved.resolve() instanceof ProbeImpl);

        // A token with a different instance type resolves empty; the explicit attachment is still
        // recorded on the owner.
        Capability<String> other = CapabilityManager.register(
                String.class, "probe-capability:other-bridge", probeProvider);
        check("object-level resolver empty for unknown token",
                !CapabilityAttachBridge.resolve(owner, other, null).isPresent());
        check("owner records the attached provider", AttachmentService.global().size(owner) == 1);
    }

    private static boolean rejectsMutation(Runnable mutation) {
        try {
            mutation.run();
            return false;
        } catch (UnsupportedOperationException expected) {
            return true;
        }
    }

    private static boolean rejected(Runnable action) {
        try {
            action.run();
            return false;
        } catch (IllegalArgumentException | NullPointerException expected) {
            return true;
        }
    }

    private PlatformForgeFamilyAttachmentSelfTest() {
    }
}
