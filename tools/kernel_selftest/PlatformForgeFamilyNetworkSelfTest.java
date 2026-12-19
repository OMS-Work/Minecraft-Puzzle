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
 * Self-test for the P4 stage-F family network ChannelService (forge-block refactor plan §3.5 / §4.1):
 *   A. channel fetch-or-create + protocol-version conflict / blank rejection,
 *   B. register + encode/decode/handler round-trip payload consistency and direction/context,
 *   C. sendToClient / sendToServer direction recording,
 *   D. conflict detection: duplicate id, duplicate type, out-of-range id, unregistered send,
 *   E. multiple message types route to their own handlers,
 *   F. thread-safety: concurrent sends deliver every message.
 * Run: java -cp build/classes:libs/* tools/kernel_selftest/PlatformForgeFamilyNetworkSelfTest.java
 */
import dev.puzzle.platform.forge.family.network.ChannelService;
import dev.puzzle.platform.forge.family.network.MessageContext;
import dev.puzzle.platform.forge.family.network.NetworkDirection;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public final class PlatformForgeFamilyNetworkSelfTest {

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

    private record Echo(int value, String text) {
    }

    private record Other(int code) {
    }

    public static void main(String[] args) {
        System.out.println("[platform-forge-family-network] P4-F self-test");

        // --- A. channel fetch-or-create + protocol-version conflict ---
        ChannelService first = ChannelService.channel("selftest:net", "1");
        ChannelService second = ChannelService.channel("selftest:net", "1");
        check("fetch-or-create returns the same channel instance", first == second);
        check("channel id / protocol version exposed",
                "selftest:net".equals(first.channelId()) && "1".equals(first.protocolVersion()));

        boolean versionConflict = false;
        try {
            ChannelService.channel("selftest:net", "2");
        } catch (IllegalStateException expected) {
            versionConflict = true;
        }
        check("different protocol version on the same id conflicts", versionConflict);

        boolean blankRejected = false;
        try {
            ChannelService.channel("   ", "1");
        } catch (IllegalArgumentException expected) {
            blankRejected = true;
        }
        check("blank channel id rejected", blankRejected);

        // --- B. register + encode/decode/handler round-trip ---
        List<Echo> received = new ArrayList<>();
        List<MessageContext> contexts = new ArrayList<>();
        first.registerMessage(0, Echo.class,
                (msg, buf) -> {
                    buf.writeVarInt(msg.value());
                    buf.writeString(msg.text());
                },
                buf -> new Echo(buf.readVarInt(), buf.readString()),
                (msg, ctx) -> {
                    received.add(msg);
                    contexts.add(ctx);
                });

        check("message registered and counted",
                first.isRegistered(Echo.class) && first.messageCount() == 1);
        check("message id recorded", first.messageIds().contains(0));

        first.sendToServer(new Echo(7, "hello"));
        check("handler invoked exactly once", received.size() == 1);
        check("decoded payload matches the sent message",
                received.get(0).value() == 7 && "hello".equals(received.get(0).text()));
        check("direction recorded client -> server",
                contexts.get(0).direction() == NetworkDirection.CLIENT_TO_SERVER);
        check("origin is in-JVM loopback", "loopback".equals(contexts.get(0).origin()));
        check("sent / delivered counters match",
                first.sentCount() == 1 && first.deliveredCount() == 1);

        // --- C. sendToClient direction recording ---
        first.sendToClient(new Echo(8, "back"));
        check("second message delivered", received.size() == 2);
        check("direction recorded server -> client",
                contexts.get(1).direction() == NetworkDirection.SERVER_TO_CLIENT);

        // --- D. conflict detection ---
        boolean duplicateId = false;
        try {
            first.registerMessage(0, Other.class,
                    (msg, buf) -> buf.writeVarInt(msg.code()),
                    buf -> new Other(buf.readVarInt()),
                    (msg, ctx) -> {
                    });
        } catch (IllegalStateException expected) {
            duplicateId = true;
        }
        check("duplicate message id rejected", duplicateId);

        boolean duplicateType = false;
        try {
            first.registerMessage(1, Echo.class,
                    (msg, buf) -> {
                    },
                    buf -> new Echo(0, ""),
                    (msg, ctx) -> {
                    });
        } catch (IllegalStateException expected) {
            duplicateType = true;
        }
        check("duplicate message type rejected", duplicateType);

        boolean outOfRange = false;
        try {
            first.registerMessage(256, Other.class,
                    (msg, buf) -> buf.writeVarInt(msg.code()),
                    buf -> new Other(buf.readVarInt()),
                    (msg, ctx) -> {
                    });
        } catch (IllegalArgumentException expected) {
            outOfRange = true;
        }
        check("out-of-range message id rejected", outOfRange);

        boolean unregisteredSend = false;
        try {
            first.send(new Other(3));
        } catch (IllegalArgumentException expected) {
            unregisteredSend = true;
        }
        check("send of an unregistered message type rejected", unregisteredSend);

        // --- E. multiple message types route to their own handlers ---
        ChannelService grouped = ChannelService.channel("selftest:net2", "1");
        List<String> otherHits = new ArrayList<>();
        grouped.registerMessage(0, Echo.class,
                (msg, buf) -> {
                    buf.writeVarInt(msg.value());
                    buf.writeString(msg.text());
                },
                buf -> new Echo(buf.readVarInt(), buf.readString()),
                (msg, ctx) -> {
                });
        grouped.registerMessage(1, Other.class,
                (msg, buf) -> buf.writeVarInt(msg.code()),
                buf -> new Other(buf.readVarInt()),
                (msg, ctx) -> otherHits.add("other:" + msg.code()));
        grouped.send(new Other(42));
        check("second message type routes to its own handler",
                otherHits.size() == 1 && "other:42".equals(otherHits.get(0)));

        // --- F. thread safety: concurrent sends deliver every message ---
        ChannelService threaded = ChannelService.channel("selftest:net3", "1");
        List<Echo> threadedReceived = new ArrayList<>();
        threaded.registerMessage(0, Echo.class,
                (msg, buf) -> {
                    buf.writeVarInt(msg.value());
                    buf.writeString(msg.text());
                },
                buf -> new Echo(buf.readVarInt(), buf.readString()),
                (msg, ctx) -> {
                    synchronized (threadedReceived) {
                        threadedReceived.add(msg);
                    }
                });

        int threads = 8;
        int perThread = 25;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch done = new CountDownLatch(threads);
        for (int t = 0; t < threads; t++) {
            final int index = t;
            pool.submit(() -> {
                try {
                    for (int i = 0; i < perThread; i++) {
                        threaded.send(new Echo(index * 100 + i, "t" + index));
                    }
                } finally {
                    done.countDown();
                }
            });
        }
        boolean joined = false;
        try {
            joined = done.await(10, TimeUnit.SECONDS);
        } catch (InterruptedException expected) {
            Thread.currentThread().interrupt();
        }
        pool.shutdown();
        check("concurrent send threads joined", joined);
        check("every concurrent message delivered",
                threadedReceived.size() == threads * perThread
                        && threaded.deliveredCount() == threads * perThread);

        System.out.println("[platform-forge-family-network] " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
