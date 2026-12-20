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
import java.util.ArrayList;
import java.util.List;
import net.minecraftforge.eventbus.EventBus;
import net.minecraftforge.eventbus.api.BusBuilder;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.IEventListener;
import net.minecraftforge.eventbus.api.IEventExceptionHandler;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Self-test for the Forge eventbus lifecycle / builder / dispatch semantics that the real
 * {@code eventbus-6.2.33.jar} bytecode pins down:
 *
 * <ol>
 *   <li>bus shut-down state: {@code shutdown()} drops future posts (return {@code false}, no
 *       listener runs); {@code start()} re-opens the bus; {@code BusBuilder.startShutdown()} builds
 *       a bus that starts shut down;</li>
 *   <li>{@code checkTypesOnDispatch()} + {@code markerType(interface)} guard: non-marker events are
 *       rejected with {@link IllegalArgumentException}; a class marker type is rejected at build
 *       time;</li>
 *   <li>the {@link IEventExceptionHandler} receives the real bus, event, listener array, failing
 *       listener index and throwable (both the consumer and reflection-annotated listener paths);</li>
 *   <li>dispatch snapshot semantics: listeners added or removed during a post do not change the
 *       listener set that post sees;</li>
 *   <li>{@code @Cancelable} is recognized through the superclass chain.</li>
 * </ol>
 *
 * <p>Run: java -cp build/classes:libs/*:run-test/.puzzle/game/minecraft-1.21.1-mojmap.jar
 * tools/kernel_selftest/PlatformForgeEventBusSemanticsSelfTest.java</p>
 */
public final class PlatformForgeEventBusSemanticsSelfTest {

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

    // ============================== probe events ==============================

    static class ProbeEvent extends Event {
    }

    @Cancelable
    static class CancelableBaseEvent extends Event {
    }

    static class CancelableSubEvent extends CancelableBaseEvent {
    }

    static interface MarkerEvent {
    }

    static class MarkedProbeEvent extends Event implements MarkerEvent {
    }

    static class PlainProbeEvent extends Event {
    }

    // ============================ lifecycle tests ============================

    private static void verifyLifecycle() {
        System.out.println("  -- lifecycle: shutdown/start/startShutdown");
        EventBus bus = new EventBus();
        List<String> calls = new ArrayList<>();
        bus.addListener(EventPriority.NORMAL, false, ProbeEvent.class, e -> calls.add("open"));

        check("open bus dispatches listener", bus.post(new ProbeEvent()) == false
                && calls.equals(List.of("open")));

        bus.shutdown();
        calls.clear();
        check("shut bus post returns false", bus.post(new ProbeEvent()) == false);
        check("shut bus invokes no listener", calls.isEmpty());

        bus.start();
        check("restarted bus dispatches again", bus.post(new ProbeEvent()) == false
                && calls.equals(List.of("open")));

        IEventBus starting = BusBuilder.builder().startShutdown().build();
        List<String> startingCalls = new ArrayList<>();
        starting.addListener(EventPriority.NORMAL, false, ProbeEvent.class,
                e -> startingCalls.add("starting"));
        check("startShutdown bus ignores first post", starting.post(new ProbeEvent()) == false
                && startingCalls.isEmpty());
        starting.start();
        check("startShutdown bus resumes after start", starting.post(new ProbeEvent()) == false
                && startingCalls.equals(List.of("starting")));
    }

    // ========================== type-check builder tests ========================

    private static void verifyTypeCheck() {
        System.out.println("  -- builder: checkTypesOnDispatch / markerType");
        boolean classMarkerRejected = false;
        try {
            BusBuilder.builder().markerType(PlainProbeEvent.class).build();
        } catch (IllegalArgumentException ex) {
            classMarkerRejected = true;
        }
        check("builder rejects a class marker type", classMarkerRejected);

        EventBus typed = (EventBus) BusBuilder.builder()
                .checkTypesOnDispatch()
                .markerType(MarkerEvent.class)
                .build();
        List<String> calls = new ArrayList<>();
        typed.addListener(EventPriority.NORMAL, false, MarkedProbeEvent.class,
                e -> calls.add("marked"));
        check("typed bus dispatches marker instance", typed.post(new MarkedProbeEvent()) == false
                && calls.equals(List.of("marked")));

        boolean wrongTypeRejected = false;
        try {
            typed.post(new PlainProbeEvent());
        } catch (IllegalArgumentException ex) {
            wrongTypeRejected = true;
        }
        check("typed bus rejects non-marker event", wrongTypeRejected);
    }

    // ====================== exception handler callback tests ====================

    /** Reflection-annotated subscriber whose listener throws. */
    static final class ThrowingSubscriber {
        @SubscribeEvent
        public void onProbe(ProbeEvent event) {
            throw new IllegalStateException("mh-boom");
        }
    }

    private static void verifyExceptionHandler() {
        System.out.println("  -- exception handler: bus/event/array/index/throwable args");
        List<Object[]> records = new ArrayList<>();
        IEventExceptionHandler handler = (hBus, hEvent, hListeners, hIndex, hThrowable) ->
                records.add(new Object[]{hBus, hEvent, hListeners, hIndex, hThrowable});

        EventBus bus = (EventBus) BusBuilder.builder().setExceptionHandler(handler).build();
        ProbeEvent badEvent = new ProbeEvent();
        bus.addListener(EventPriority.HIGHEST, false, ProbeEvent.class, e -> {
            throw new IllegalStateException("boom");
        });
        List<String> survivor = new ArrayList<>();
        bus.addListener(EventPriority.NORMAL, false, ProbeEvent.class, e -> survivor.add("survivor"));
        bus.post(badEvent);

        check("consumer listener failure reported to handler once", records.size() == 1);
        if (records.size() == 1) {
            Object[] rec = records.get(0);
            check("handler receives the bus", rec[0] == bus);
            check("handler receives the event", rec[1] == badEvent);
            check("handler receives a one-element listener array",
                    rec[2] instanceof IEventListener[] && ((IEventListener[]) rec[2]).length == 1);
            check("handler receives failing listener index 0", Integer.valueOf(0).equals(rec[3]));
            check("handler receives the throwable",
                    rec[4] instanceof IllegalStateException
                            && "boom".equals(((Throwable) rec[4]).getMessage()));
        }
        check("dispatch continues after listener failure (isolation)",
                survivor.equals(List.of("survivor")));

        List<Object[]> mhRecords = new ArrayList<>();
        IEventExceptionHandler mhHandler = (mBus, mEvent, mListeners, mIndex, mThrowable) ->
                mhRecords.add(new Object[]{mEvent, mListeners, mIndex, mThrowable});
        EventBus mhBus = new EventBus();
        mhBus.setExceptionHandler(mhHandler);
        mhBus.register(new ThrowingSubscriber());
        mhBus.post(new ProbeEvent());
        check("reflection listener failure reported to handler", mhRecords.size() == 1);
        if (mhRecords.size() == 1) {
            Object[] rec = mhRecords.get(0);
            check("reflection handler receives event", rec[0] instanceof ProbeEvent);
            check("reflection handler receives listener array",
                    rec[1] instanceof IEventListener[] && ((IEventListener[]) rec[1]).length == 1);
            check("reflection handler receives index 0", Integer.valueOf(0).equals(rec[2]));
            check("reflection handler receives throwable",
                    rec[3] instanceof IllegalStateException
                            && "mh-boom".equals(((Throwable) rec[3]).getMessage()));
        }
    }

    // ========================== dispatch snapshot tests ========================

    static final class FirstSnapshotSubscriber {
        final EventBus bus;
        final Object other;
        final List<String> calls;

        FirstSnapshotSubscriber(EventBus bus, Object other, List<String> calls) {
            this.bus = bus;
            this.other = other;
            this.calls = calls;
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void onProbe(ProbeEvent event) {
            calls.add("first");
            bus.unregister(other);
        }
    }

    static final class SecondSnapshotSubscriber {
        final List<String> calls;

        SecondSnapshotSubscriber(List<String> calls) {
            this.calls = calls;
        }

        @SubscribeEvent
        public void onProbe(ProbeEvent event) {
            calls.add("second");
        }
    }

    private static void verifySnapshot() {
        System.out.println("  -- dispatch snapshot: add/remove during post");
        EventBus bus = new EventBus();
        List<String> calls = new ArrayList<>();
        bus.addListener(EventPriority.HIGHEST, false, ProbeEvent.class, e -> {
            bus.addListener(EventPriority.NORMAL, false, ProbeEvent.class, x -> calls.add("late"));
            calls.add("first");
        });
        bus.addListener(EventPriority.NORMAL, false, ProbeEvent.class, e -> calls.add("second"));
        bus.post(new ProbeEvent());
        check("listener added mid-dispatch is not called by the current post",
                calls.equals(List.of("first", "second")));
        bus.post(new ProbeEvent());
        check("mid-dispatch added listener runs on the next post",
                calls.size() == 5 && "late".equals(calls.get(calls.size() - 1)));

        EventBus bus2 = new EventBus();
        List<String> ownerCalls = new ArrayList<>();
        SecondSnapshotSubscriber second = new SecondSnapshotSubscriber(ownerCalls);
        FirstSnapshotSubscriber first = new FirstSnapshotSubscriber(bus2, second, ownerCalls);
        bus2.register(first);
        bus2.register(second);
        bus2.post(new ProbeEvent());
        check("listener removed mid-dispatch still runs in the current post",
                ownerCalls.equals(List.of("first", "second")));
        bus2.post(new ProbeEvent());
        check("removed listener does not run on the next post",
                ownerCalls.equals(List.of("first", "second", "first")));
    }

    // ====================== cancelable inheritance tests ========================

    private static void verifyCancelableInheritance() {
        System.out.println("  -- @Cancelable superclass-chain recognition");
        check("cancelable annotation inherited from superclass",
                new CancelableSubEvent().isCancelable());
        check("plain event is not cancelable", !new PlainProbeEvent().isCancelable());
        CancelableSubEvent inherited = new CancelableSubEvent();
        inherited.setCanceled(true);
        check("inherited cancelable event cancels successfully", inherited.isCanceled());
    }

    public static void main(String[] args) {
        System.out.println("[platform-forge-eventbus-semantics] lifecycle/builder/dispatch self-test");
        verifyLifecycle();
        verifyTypeCheck();
        verifyExceptionHandler();
        verifySnapshot();
        verifyCancelableInheritance();

        System.out.println("[platform-forge-eventbus-semantics] " + passed + " passed, "
                + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
