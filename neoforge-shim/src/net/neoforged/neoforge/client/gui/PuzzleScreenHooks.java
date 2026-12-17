/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.components.Renderable;

import java.lang.reflect.Method;

/**
 * Adds Puzzle's own entry points to vanilla screens. Screens are ordinary widgets here: no mixin
 * and no vanilla screen rewrite, so a screen that replaces the vanilla one simply keeps working.
 */
public final class PuzzleScreenHooks {
    private static String lastScreenName = "";
    private static Screen decorated;
    private static Screen paged;
    private static Method addRenderableWidget;
    private static boolean titleLogged;
    private static boolean worldLogged;
    private static long tickCount;

    private PuzzleScreenHooks() {
    }

    private static int probeTicks = -1;
    private static int shotTicks = -1;
    private static boolean probeDone;
    private static boolean autoWorldOpened;

    /** Called once per client tick from {@code Minecraft.tick()}. */
    private static boolean clientEntrypointsDispatched;

    private static boolean contentsRefreshed;

    /** Runs mod bootstrap and client entrypoints if the EntityRenderers hook never fired. */
    public static void earlyInit() {
        dispatchClientInit();
    }

    private static void dispatchClientInit() {
        if (clientEntrypointsDispatched) {
            return;
        }
        clientEntrypointsDispatched = true;
        try {
            // Mod initialisers normally run from BuiltInRegistries.bootStrap; if a mixin fails
            // there the trigger can be skipped, and client code would run against uninitialised
            // mod state. Force the pending initialisation before dispatching client entrypoints.
            Class.forName("dev.puzzle.boot.ModBootstrap").getMethod("runIfPending").invoke(null);
        } catch (Throwable failure) {
            System.out.println("[Puzzle] mod init fallback failed: " + failure);
        }
        try {
            Object active = Class.forName("dev.puzzle.api.Puzzle")
                    .getMethod("getLoader").invoke(null);
            if (active != null) {
                active.getClass().getMethod("initializeClient").invoke(active);
            }
        } catch (Throwable failure) {
            System.out.println("[Puzzle] client entrypoint dispatch failed: " + failure);
        }
        try {
            // The EntityRenderers class-init hook normally runs postClientSetup inside Minecraft's
            // constructor; when that hook was skipped, client setup (and every registration event
            // hanging off it) would otherwise never run.
            net.neoforged.fml.event.lifecycle.LifecycleEventDriver.postClientSetup();
        } catch (Throwable failure) {
            System.out.println("[Puzzle] client setup fallback failed: " + failure);
        }
        try {
            net.neoforged.neoforge.client.event.ClientRegistrationDriver.ensureLayersAttached();
        } catch (Throwable ignored) {
        }
    }

    private static boolean auditDone;

    public static void tick() {
        net.neoforged.neoforge.client.PuzzleCreateRecipeProbe.runOnce();
        net.minecraft.client.Minecraft client = net.minecraft.client.Minecraft.getInstance();
        if (!contentsRefreshed && client != null && client.level != null) {
            contentsRefreshed = true;
            net.neoforged.neoforge.client.CreativeTabRefresher.clearCachedContents();
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return;
        }
        if (net.neoforged.neoforge.client.autopuzzle.AutoPuzzle.tick(minecraft)) {
            return;
        }
        net.neoforged.neoforge.core.BlockItemRepair.repairAll();
        String auditTarget = System.getProperty("puzzle.debug.audit", "");
        if (!auditTarget.isBlank() && !auditDone && minecraft.screen instanceof TitleScreen) {
            auditDone = true;
            try {
                net.neoforged.neoforge.client.audit.ModAudit.run(auditTarget);
            } catch (Throwable failure) {
                System.out.println("[Puzzle] audit failed: " + failure);
                failure.printStackTrace();
            }
        }
        if (DevKitDriver.tick(minecraft)) {
            return;
        }
        String autoWorld = System.getProperty("puzzle.debug.autoworld", "");
        if (!autoWorld.isBlank() && !autoWorldOpened && minecraft.screen instanceof TitleScreen) {
            autoWorldOpened = true;
            try {
                minecraft.createWorldOpenFlows().openWorld(autoWorld, () -> {
                });
                System.out.println("[Puzzle] autoworld: opening " + autoWorld);
            } catch (Throwable t) {
                System.out.println("[Puzzle] autoworld failed: " + t);
            }
        }
        if (Boolean.getBoolean("puzzle.debug.screen")) {
            net.minecraft.client.gui.screens.Screen screen = minecraft.screen;
            String name = screen == null ? "null" : screen.getClass().getName();
            if (!name.equals(lastScreenName)) {
                lastScreenName = name;
                StringBuilder trace = new StringBuilder();
                StackTraceElement[] stack = new Throwable().getStackTrace();
                for (int i = 1; i < Math.min(stack.length, 12); i++) {
                    trace.append(" <- ").append(stack[i].getClassName()).append('.')
                            .append(stack[i].getMethodName()).append(':').append(stack[i].getLineNumber());
                }
                System.out.println("[Puzzle] screen -> " + name + trace);
                try {
                    java.lang.reflect.Field quickPlayField = minecraft.getClass().getDeclaredField("quickPlay");
                    quickPlayField.setAccessible(true);
                    Object quickPlay = quickPlayField.get(minecraft);
                    System.out.println("[Puzzle] screen probe: quickPlay=" + quickPlay);
                } catch (Throwable ignored) {
                }
            }
        }

        tickCount++;
        if (tickCount == 1 && Boolean.getBoolean("puzzle.debug.hooks")) {
            System.out.println("[Puzzle] client tick hook active");
        }
        if (Boolean.getBoolean("puzzle.debug.connect") && minecraft.screen != null
                && (minecraft.screen.getClass().getName().contains("ConnectScreen")
                    || minecraft.screen.getClass().getName().contains("GenericMessageScreen"))
                && tickCount % 40 == 0) {
            try {
                java.util.concurrent.ExecutorService io = net.minecraft.Util.ioPool();
                StringBuilder fields = new StringBuilder();
                for (java.lang.reflect.Field field : minecraft.screen.getClass().getDeclaredFields()) {
                    try {
                        field.setAccessible(true);
                        Object value = field.get(minecraft.screen);
                        if (value == null || value instanceof Number || value instanceof CharSequence
                                || value instanceof net.minecraft.network.chat.Component
                                || value instanceof net.minecraft.client.multiplayer.ServerData) {
                            fields.append(' ').append(field.getName()).append('=').append(value);
                        }
                    } catch (Throwable ignored) {
                    }
                }
                StringBuilder minecraftFields = new StringBuilder();
                for (java.lang.reflect.Field field : minecraft.getClass().getDeclaredFields()) {
                    String fieldName = field.getName();
                    if (fieldName.toLowerCase(java.util.Locale.ROOT).contains("pending")
                            || fieldName.toLowerCase(java.util.Locale.ROOT).contains("level")) {
                        try {
                            field.setAccessible(true);
                            Object value = field.get(minecraft);
                            minecraftFields.append(' ').append(fieldName).append('=')
                                    .append(value == null ? "null" : value.getClass().getSimpleName());
                        } catch (Throwable ignored) {
                        }
                    }
                }
                System.out.println("[Puzzle] connect probe: screen=" + minecraft.screen.getClass().getSimpleName()
                        + " ioShutdown=" + io.isShutdown() + " fields:" + fields
                        + " mc:" + minecraftFields + " tick=" + tickCount);
            } catch (Throwable t) {
                System.out.println("[Puzzle] connect probe failed: " + t);
            }
        }
        if (Boolean.getBoolean("puzzle.debug.screen") && tickCount % 40 == 0) {
            System.out.println("[Puzzle] screen probe tick=" + tickCount + " level="
                    + (minecraft.level != null) + " screen="
                    + (minecraft.screen == null ? "null" : minecraft.screen.getClass().getName()));
        }
        if (!geckoReloaded && minecraft.getResourceManager() != null
                && net.neoforged.neoforge.client.event.ClientReloadListeners.hasGeckoListener()) {
            geckoReloaded = true;
            System.out.println("[Puzzle] late client reload listeners installed; reloading resources once");
            minecraft.reloadResourcePacks();
        }
        if (dev.puzzle.kernel.Diag.enabled("entityprobe")) {
            entityProbe(minecraft);
            return;
        }
        dispatchClientInit();
        if (false) {
            clientEntrypointsDispatched = true;
            try {
                // Mod initialisers normally run from BuiltInRegistries.bootStrap; if a mixin fails
                // there the trigger can be skipped, and client code would run against uninitialised
                // mod state. Force the pending initialisation before dispatching client entrypoints.
                Class.forName("dev.puzzle.boot.ModBootstrap").getMethod("runIfPending").invoke(null);
            } catch (Throwable failure) {
                System.out.println("[Puzzle] mod init fallback failed: " + failure);
            }
            try {
                Object active = Class.forName("dev.puzzle.api.Puzzle")
                        .getMethod("getLoader").invoke(null);
                if (active != null) {
                    active.getClass().getMethod("initializeClient").invoke(active);
                }
            } catch (Throwable failure) {
                System.out.println("[Puzzle] client entrypoint dispatch failed: " + failure);
            }
        }
        if (dev.puzzle.kernel.Diag.enabled("timing") && minecraft.level != null && !worldLogged) {
            worldLogged = true;
            System.out.println("[Puzzle] client world entered at tick " + tickCount);
        }
        if (dev.puzzle.kernel.Diag.enabled("inv")) {
            inventoryProbe(minecraft);
        }
        if (dev.puzzle.kernel.Diag.enabled("creative.open")) {
            probe(minecraft);
        }
        if (dev.puzzle.kernel.Diag.enabled("shot") && minecraft.level != null) {
            if (shotTicks < 0) {
                shotTicks = 60;
            }
            if (--shotTicks == 0) {
                try {
                    net.minecraft.client.Screenshot.grab(minecraft.gameDirectory, "puzzle-world",
                            minecraft.getMainRenderTarget(), component -> {
                            });
                } catch (Throwable failure) {
                    System.out.println("[Puzzle] screenshot probe failed: " + failure);
                }
            }
        }
        Screen screen = minecraft.screen;
        if (screen == null) {
            return;
        }
        if (screen instanceof TitleScreen && dev.puzzle.kernel.Diag.enabled("timing") && !titleLogged) {
            titleLogged = true;
            System.out.println("[Puzzle] title screen reached at tick " + tickCount);
        }
        if (screen instanceof TitleScreen || screen instanceof PauseScreen) {
            if (decorated != screen) {
                decorated = screen;
                addWidget(screen, Button.builder(
                                Component.literal("\u6a21\u7ec4"),
                                button -> minecraft.setScreen(new PuzzleModsScreen(screen)))
                        .bounds(screen.width - 108, 8, 100, 20)
                        .build());
            }
        }
        if (screen instanceof CreativeModeInventoryScreen creative) {
            if (paged != screen) {
                paged = screen;
                int left = CreativeTabsPaging.panelLeft(creative);
                int top = CreativeTabsPaging.panelTop(creative);
                // Same placement and size as Fabric API's page buttons: two 10x12 widgets in the
                // panel header, directly right of the tab strip.
                addWidget(screen, Button.builder(
                                Component.literal("<"),
                                button -> CreativeTabsPaging.previousPage(creative))
                        .bounds(left + 171, top + 4, 10, 12)
                        .build());
                addWidget(screen, Button.builder(
                                Component.literal(">"),
                                button -> CreativeTabsPaging.nextPage(creative))
                        .bounds(left + 181, top + 4, 10, 12)
                        .build());
            }
        }
    }

    private static int invTicks = -1;

    /**
     * Debug-only smoke test for the survival inventory: put a few stacks into the player inventory,
     * open the inventory screen, then close. Any NPE in ItemStack/component handling shows up here.
     */
    private static void inventoryProbe(Minecraft minecraft) {
        if (minecraft.player == null) {
            return;
        }
        if (invTicks == -2) {
            return;
        }
        invTicks++;
        try {
            if (invTicks == 6) {
                net.minecraft.world.entity.player.Player player = minecraft.player;
                net.minecraft.world.item.Item[] picks = new net.minecraft.world.item.Item[]{
                        net.minecraft.world.item.Items.DIAMOND,
                        net.minecraft.world.item.Items.IRON_PICKAXE,
                        net.minecraft.world.item.Items.OAK_LOG,
                        net.minecraft.world.item.Items.CRAFTING_TABLE,
                        net.minecraft.world.item.Items.WHITE_WOOL};
                for (net.minecraft.world.item.Item item : picks) {
                    net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(item, 3);
                    System.out.println("[Puzzle] inventory probe: stack=" + stack + " empty=" + stack.isEmpty());
                    player.getInventory().add(stack);
                }
                System.out.println("[Puzzle] inventory probe: filled inventory, size="
                        + player.getInventory().getContainerSize());
            }
            if (invTicks == 12) {
                minecraft.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(minecraft.player));
                System.out.println("[Puzzle] inventory probe: opened InventoryScreen");
            }
            if (invTicks == 18) {
                System.out.println("[Puzzle] inventory probe: screen=" + minecraft.screen);
            }
            if (invTicks == 24) {
                minecraft.setScreen(null);
                System.out.println("[Puzzle] inventory probe: done");
                invTicks = -2;
                System.exit(0);
            }
        } catch (Throwable failure) {
            System.out.println("[Puzzle] inventory probe failed: " + failure);
            failure.printStackTrace(System.out);
            System.exit(2);
        }
    }

    /**
     * Debug-only smoke test: open the creative inventory once a world is loaded, flip through two
     * pages, then close it. Used by {@code -Dpuzzle.debug.creative.open=true} to verify paging in a
     * real client without a human clicking.
     */
    private static void roundtripProbe(Minecraft minecraft, String itemId) {
        try {
            net.minecraft.world.item.Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                    net.minecraft.resources.ResourceLocation.parse(itemId));
            net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(item, 1);
            System.out.println("[Puzzle] roundtrip probe: stack=" + stack + " itemId="
                    + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item));
            net.minecraft.core.RegistryAccess clientAccess = minecraft.level.registryAccess();
            net.minecraft.core.RegistryAccess serverAccess =
                    minecraft.getSingleplayerServer().registryAccess();
            for (String tag : new String[]{"client", "server"}) {
                net.minecraft.core.RegistryAccess access = "client".equals(tag) ? clientAccess : serverAccess;
                io.netty.buffer.ByteBuf buffer = io.netty.buffer.Unpooled.buffer();
                net.minecraft.network.RegistryFriendlyByteBuf friendly =
                        new net.minecraft.network.RegistryFriendlyByteBuf(buffer, access);
                try {
                    net.minecraft.world.item.ItemStack.OPTIONAL_STREAM_CODEC.encode(friendly, stack);
                    int written = buffer.writerIndex();
                    net.minecraft.world.item.ItemStack decoded =
                            net.minecraft.world.item.ItemStack.OPTIONAL_STREAM_CODEC.decode(friendly);
                    System.out.println("[Puzzle] roundtrip " + tag + ": bytes=" + written
                            + " decoded=" + decoded + " itemId=" + net.minecraft.core.registries
                            .BuiltInRegistries.ITEM.getKey(decoded.getItem()));
                } catch (Throwable failure) {
                    System.out.println("[Puzzle] roundtrip " + tag + " failed: " + failure);
                    failure.printStackTrace(System.out);
                }
            }
            for (String tag : new String[]{"client", "server"}) {
                net.minecraft.core.RegistryAccess access = "client".equals(tag) ? clientAccess : serverAccess;
                io.netty.buffer.ByteBuf buffer = io.netty.buffer.Unpooled.buffer();
                net.minecraft.network.RegistryFriendlyByteBuf friendly =
                        new net.minecraft.network.RegistryFriendlyByteBuf(buffer, access);
                try {
                    net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket packet =
                            new net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket(36, stack);
                    net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket.STREAM_CODEC
                            .encode(friendly, packet);
                    int written = buffer.writerIndex();
                    net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket decoded =
                            net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket.STREAM_CODEC
                                    .decode(friendly);
                    System.out.println("[Puzzle] packet roundtrip " + tag + ": bytes=" + written
                            + " decoded=" + decoded.itemStack());
                } catch (Throwable failure) {
                    System.out.println("[Puzzle] packet roundtrip " + tag + " failed: " + failure);
                    failure.printStackTrace(System.out);
                }
            }
        } catch (Throwable failure) {
            System.out.println("[Puzzle] roundtrip probe failed: " + failure);
            failure.printStackTrace(System.out);
        }
    }

    private static void probe(Minecraft minecraft) {
        if (probeDone || minecraft.player == null) {
            return;
        }
        String countFilter = System.getProperty("puzzle.debug.creative.count");
        if (countFilter != null && minecraft.player != null && !probeDone) {
            probeDone = true;
            try {
                java.util.List<String> filters = new java.util.ArrayList<>();
                for (String part : countFilter.toLowerCase(java.util.Locale.ROOT).split(",")) {
                    if (!part.isBlank()) {
                        filters.add(part.trim());
                    }
                }
                for (net.minecraft.world.item.CreativeModeTab tab :
                        net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB) {
                    String id = String.valueOf(
                            net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab));
                    String name = tab.getDisplayName().getString();
                    boolean matched = false;
                    for (String filter : filters) {
                        if (id.toLowerCase(java.util.Locale.ROOT).contains(filter)
                                || name.toLowerCase(java.util.Locale.ROOT).contains(filter)) {
                            matched = true;
                            break;
                        }
                    }
                    if (!matched) {
                        continue;
                    }
                    System.out.println("[Puzzle] creative count: " + id + " (" + name + ") items="
                            + tab.getDisplayItems().size() + " icon=" + tab.getIconItem());
                    try {
                        Class<?> blocks = Class.forName("net.furrymodder.changed.init.ChangedBlocks", false,
                                tab.getClass().getClassLoader());
                        int shownBlocks = 0;
                        for (java.lang.reflect.Field field : blocks.getDeclaredFields()) {
                            if (!java.lang.reflect.Modifier.isStatic(field.getModifiers())
                                    || !net.neoforged.neoforge.registries.DeferredHolder.class.isAssignableFrom(field.getType())) {
                                continue;
                            }
                            field.setAccessible(true);
                            Object holder = field.get(null);
                            Object value = holder == null ? null
                                    : holder.getClass().getMethod("get").invoke(holder);
                            Object stack = value == null ? "null" : new net.minecraft.world.item.ItemStack((net.minecraft.world.level.ItemLike) value);
                            System.out.println("[Puzzle] creative count block " + field.getName() + " -> " + value + " stack=" + stack
                                    + (stack instanceof net.minecraft.world.item.ItemStack st ? " air=" + st.isEmpty() : ""));
                            if (++shownBlocks >= 4) {
                                break;
                            }
                        }
                    } catch (Throwable failure) {
                        System.out.println("[Puzzle] creative count blocks failed: " + failure);
                    }
                    int shown = 0;
                    for (net.minecraft.world.item.ItemStack stack : tab.getDisplayItems()) {
                        System.out.println("[Puzzle] creative count item: " + stack);
                        if (++shown >= 5) {
                            break;
                        }
                    }
                }
            } catch (Throwable failure) {
                System.out.println("[Puzzle] creative count failed: " + failure);
            }
            System.out.println("[Puzzle] creative count: done");
            System.exit(0);
            return;
        }
        if (probeTicks < 0) {
            if (minecraft.screen != null || !(minecraft.player instanceof net.minecraft.client.player.LocalPlayer player)) {
                return;
            }
            probeTicks = 0;
            minecraft.setScreen(new CreativeModeInventoryScreen(
                    player, player.level().enabledFeatures(), true));
            System.out.println("[Puzzle] creative probe: opened");
            return;
        }
        probeTicks++;
        String roundtrip = System.getProperty("puzzle.debug.creative.roundtrip");
        if (probeTicks == 8 && roundtrip != null) {
            roundtripProbe(minecraft, roundtrip);
        }
        String pickSpec = System.getProperty("puzzle.debug.creative.pick");
        if (probeTicks == 12 && pickSpec != null) {
            try {
                net.minecraft.world.item.ItemStack stack = minecraft.player.getInventory().getItem(0);
                if (stack.isEmpty()) {
                    stack = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 1);
                }
                if (!"true".equals(pickSpec)) {
                    net.minecraft.world.item.Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                            net.minecraft.resources.ResourceLocation.parse(pickSpec));
                    stack = new net.minecraft.world.item.ItemStack(item, 1);
                }
                minecraft.gameMode.handleCreativeModeItemAdd(stack, 36);
                System.out.println("[Puzzle] creative probe: picked " + stack);
            } catch (Throwable failure) {
                System.out.println("[Puzzle] creative probe: pick failed: " + failure);
            }
        }
        if ((probeTicks == 3 || probeTicks == 10 || probeTicks == 24)
                && System.getProperty("puzzle.debug.creative.tab") != null) {
            String filter = System.getProperty("puzzle.debug.creative.tab").toLowerCase(java.util.Locale.ROOT);
            try {
                net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen screen =
                        (net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen) minecraft.screen;
                for (net.minecraft.world.item.CreativeModeTab tab :
                        net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB) {
                    String id = String.valueOf(
                            net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab));
                    String name = tab.getDisplayName().getString();
                    if (id.toLowerCase(java.util.Locale.ROOT).contains(filter)
                            || name.toLowerCase(java.util.Locale.ROOT).contains(filter)) {
                        java.lang.reflect.Method select = screen.getClass()
                                .getDeclaredMethod("selectTab", net.minecraft.world.item.CreativeModeTab.class);
                        select.setAccessible(true);
                        java.lang.reflect.Field selected = screen.getClass().getDeclaredField("selectedTab");
                        selected.setAccessible(true);
                        select.invoke(screen, tab);
                        for (int attempt = 0; attempt < 6 && selected.get(screen) != tab; attempt++) {
                            CreativeTabsPaging.nextPage(screen);
                            select.invoke(screen, tab);
                        }
                        System.out.println("[Puzzle] creative probe: tab " + id + " (" + name + ")"
                                + " selected=" + (selected.get(screen) == tab));
                        if (Boolean.getBoolean("puzzle.debug.creative")) {
                            System.out.println("[Puzzle] creative probe: display items " + tab.getDisplayItems().size());
                            try {
                                Class<?> renderTypes = net.minecraft.client.renderer.ItemBlockRenderTypes.class;
                                java.lang.reflect.Method direct = null;
                                try {
                                    direct = renderTypes.getDeclaredMethod("setRenderLayer",
                                            net.minecraft.world.level.block.Block.class,
                                            net.minecraft.client.renderer.RenderType.class);
                                } catch (NoSuchMethodException ignored) {
                                }
                                System.out.println("[Puzzle] probe: renderTypes loader="
                                        + renderTypes.getClassLoader() + " methods="
                                        + renderTypes.getDeclaredMethods().length
                                        + " setRenderLayer=" + (direct != null));
                            } catch (Throwable ignored) {
                            }
                            for (String holderClass : new String[]{"com.simibubi.create.AllItems",
                                    "com.simibubi.create.AllBlocks"}) {
                                try {
                                    Class<?> type = Class.forName(holderClass, false, tab.getClass().getClassLoader());
                                    int nulls = 0;
                                    for (java.lang.reflect.Field declared : type.getDeclaredFields()) {
                                        if (!java.lang.reflect.Modifier.isStatic(declared.getModifiers())
                                                || !net.neoforged.neoforge.registries.DeferredHolder.class.isAssignableFrom(declared.getType())) {
                                            continue;
                                        }
                                        declared.setAccessible(true);
                                        Object holder = declared.get(null);
                                        Object value = holder == null ? null
                                                : holder.getClass().getMethod("get").invoke(holder);
                                        if (value == null && nulls++ < 12) {
                                            System.out.println("[Puzzle] creative probe: NULL " + holderClass + "." + declared.getName());
                                        }
                                    }
                                    System.out.println("[Puzzle] creative probe: " + holderClass + " nulls=" + nulls);
                                } catch (Throwable ignored) {
                                }
                            }
                            try {
                                Class<?> items = Class.forName("net.furrymodder.changed.init.ChangedItems", false,
                                        tab.getClass().getClassLoader());
                                int shown = 0;
                                for (java.lang.reflect.Field field : items.getDeclaredFields()) {
                                    if (!java.lang.reflect.Modifier.isStatic(field.getModifiers())
                                            || !net.neoforged.neoforge.registries.DeferredHolder.class.isAssignableFrom(field.getType())) {
                                        continue;
                                    }
                                    field.setAccessible(true);
                                    Object holder = field.get(null);
                                    Object value = holder == null ? null
                                            : holder.getClass().getMethod("get").invoke(holder);
                                    System.out.println("[Puzzle] creative probe: holder " + field.getName() + " -> " + value);
                                    if (++shown >= 6) {
                                        break;
                                    }
                                }
                            } catch (Throwable ignored) {
                            }
                        }
                        break;
                    }
                }
            } catch (Throwable failure) {
                System.out.println("[Puzzle] creative probe: tab select failed: " + failure);
            }
        }
        try {
            Class.forName("dev.puzzle.compat.CreativeTabGuard")
                    .getMethod("refreshIfNeeded").invoke(null);
        } catch (Throwable ignored) {
        }
        if (probeTicks == 10) {
            try {
                Object screen = minecraft.screen;
                java.lang.reflect.Field field = screen.getClass().getDeclaredField("selectedTab");
                field.setAccessible(true);
                Object tab = field.get(screen);
                Object title = tab.getClass().getMethod("getDisplayName").invoke(tab);
                System.out.println("[Puzzle] creative probe: page1 tab = "
                        + title.getClass().getMethod("getString").invoke(title));
            } catch (Throwable failure) {
                System.out.println("[Puzzle] creative probe: page1 tab read failed: " + failure);
            }
            shot(minecraft, "probe-page1");
        }
        if (probeTicks == 15) {
            CreativeModeInventoryScreen screen = minecraft.screen instanceof CreativeModeInventoryScreen s ? s : null;
            if (screen != null) {
                CreativeTabsPaging.nextPage(screen);
                System.out.println("[Puzzle] creative probe: page " + CreativeTabsPaging.currentPage(screen)
                        + "/" + CreativeTabsPaging.pageCount());
            }
        }
        if (probeTicks == 25) {
            shot(minecraft, "probe-page2");
        }
        if (probeTicks == 30) {
            minecraft.setScreen(new PuzzleModsScreen(minecraft.screen));
            System.out.println("[Puzzle] creative probe: mods screen opened");
        }
        if (probeTicks == 42) {
            shot(minecraft, "probe-mods");
        }
        if (probeTicks > 52) {
            probeDone = true;
            minecraft.setScreen(null);
            System.out.println("[Puzzle] creative probe: closed");
            if (dev.puzzle.kernel.Diag.enabled("creative.open")) {
                System.out.println("[Puzzle] creative probe: quitting");
                System.exit(0);
            }
        }
    }


    private static int entityTicks = -1;
    private static boolean spawnStackPrinted;

    private static void dumpSerializers() {
        try {
            Class<?> holders = Class.forName("net.minecraft.network.syncher.EntityDataSerializers");
            for (java.lang.reflect.Field field : holders.getDeclaredFields()) {
                if (field.getType().getName().endsWith("IdMap")) {
                    field.setAccessible(true);
                    Object map = field.get(null);
                    System.out.println("[Puzzle] entity probe: " + field.getName() + " = " + map);
                }
            }
            try {
                Object registry = net.minecraft.core.registries.BuiltInRegistries.class
                        .getField("ENTITY_DATA_SERIALIZER").get(null);
                System.out.println("[Puzzle] entity probe: serializer registry = " + registry
                        + " size=" + registry.getClass().getMethod("size").invoke(registry));
            } catch (NoSuchFieldException absent) {
                System.out.println("[Puzzle] entity probe: no entity_data_serializer registry field");
            }
        } catch (Throwable failure) {
            System.out.println("[Puzzle] entity probe: serializer dump failed: " + failure);
        }
    }

    /**
     * Spawns the requested entities server-side next to the player and screenshots them, so entity
     * model/texture/renderer compatibility can be verified without a human at the keyboard.
     * Enabled by {@code -Dpuzzle.debug.entityprobe=true}; ids via {@code -Dpuzzle.debug.entities=},
     * where {@code auto} picks a few ids from the named mods' namespaces.
     */
    private static boolean geckoReloaded;
    private static boolean formApplied;

    /** Reads Shape Shifter Curse's current form id without a compile-time dependency. */
    private static String readForm(net.minecraft.world.entity.player.Player player) {
        try {
            Class<?> utils = Class.forName(
                    "net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils");
            Object form = utils.getMethod("getPlayerForm", net.minecraft.world.entity.player.Player.class)
                    .invoke(null, player);
            if (form == null) {
                return "<none>";
            }
            Object id = form.getClass().getMethod("getFormID").invoke(form);
            return String.valueOf(id);
        } catch (Throwable failure) {
            Throwable cause = failure.getCause() == null ? failure : failure.getCause();
            StringBuilder trace = new StringBuilder();
            StackTraceElement[] frames = cause.getStackTrace();
            for (int i = 0; i < Math.min(4, frames.length); i++) {
                trace.append(" | ").append(frames[i]);
            }
            return "<unreadable: " + cause + trace + ">";
        }
    }

    /** Applies a Shape Shifter Curse form (or lists them) and screenshots the third-person view. */
    private static void formProbe(net.minecraft.client.Minecraft minecraft) {
        var server = minecraft.getSingleplayerServer();
        if (server == null || server.getPlayerList().getPlayers().isEmpty()) {
            return;
        }
        var player = server.getPlayerList().getPlayers().get(0);
        try {
            if (entityTicks == 40 && !formApplied) {
                String wanted = System.getProperty("puzzle.debug.form", "").trim();
                server.getPlayerList().op(player.getGameProfile());
                player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                var commands = server.getCommands();
                if (wanted.isEmpty()) {
                    var root = commands.getDispatcher().getRoot();
                    for (var child : root.getChildren()) {
                        String nodeName = child.getName();
                        if (nodeName.contains("shape") || nodeName.contains("ssc")) {
                            System.out.println("[Puzzle] form probe: command /" + nodeName
                                    + " usage=" + child.getUsageText());
                            for (var sub : child.getChildren()) {
                                System.out.println("[Puzzle] form probe:   sub " + sub.getName()
                                        + " usage=" + sub.getUsageText());
                            }
                        }
                    }
                } else {
                    System.out.println("[Puzzle] form probe: before " + readForm(player));
                    if ("api".equals(System.getProperty("puzzle.debug.formmode"))) {
                        applyFormApi(player, wanted);
                        System.out.println("[Puzzle] form probe: after api " + readForm(player));
                    }
                    commands.performPrefixedCommand(
                            player.createCommandSourceStack().withCallback((success, value) ->
                                    System.out.println("[Puzzle] form probe: callback success=" + success
                                            + " value=" + value)),
                            "shape_shifter_curse "
                                    + System.getProperty("puzzle.debug.formcmd", "set_form") + " "
                                    + player.getGameProfile().getName() + " " + wanted);
                    System.out.println("[Puzzle] form probe: after " + readForm(player));
                    minecraft.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
                    formApplied = true;
                    try {
                        server.overworld().setDayTime(6000L);
                        server.overworld().setWeatherParameters(6000, 0, false, false);
                        minecraft.options.gamma().set(1.0D);
                    } catch (Throwable ignored) {
                    }
                    System.out.println("[Puzzle] form probe: applied " + wanted);
                }
            }
            if (formApplied && entityTicks == 260) {
                System.out.println("[Puzzle] form probe: tick150 " + readForm(player));
                shot(minecraft, "ssc-form-1");
            }
            if (formApplied && entityTicks == 300) {
                if (minecraft.player != null) {
                    minecraft.player.setYRot(minecraft.player.getYRot() + 25.0F);
                }
                System.out.println("[Puzzle] form probe: tick190 " + readForm(player));
                shot(minecraft, "ssc-form-2");
            }
            if (formApplied && entityTicks > 320) {
                System.out.println("[Puzzle] form probe: done");
                System.exit(0);
            }
        } catch (Throwable failure) {
            System.out.println("[Puzzle] form probe failed: " + failure);
        }
    }

    /** Applies a form through Shape Shifter Curse's own API (bypasses the enable progression). */
    private static void applyFormApi(net.minecraft.world.entity.player.Player player, String id) {
        try {
            Class<?> utils = Class.forName(
                    "net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils");
            Class<?> location = net.minecraft.resources.ResourceLocation.class;
            Object key = location.getMethod("parse", String.class).invoke(null, id);
            Object form = utils.getMethod("getForm", location).invoke(null, key);
            if (form != null) {
                utils.getMethod("setForm", net.minecraft.world.entity.player.Player.class,
                        Class.forName("net.onixary.shapeShifterCurseFabric.player_form.IForm"))
                        .invoke(null, player, form);
            }
        } catch (Throwable failure) {
            System.out.println("[Puzzle] form probe: api failed " + failure);
        }
    }

    private static boolean entitySpawned;

    private static int geckoModelCount() {
        try {
            Class<?> cache = Class.forName("software.bernie.geckolib.cache.GeckoLibCache");
            return ((java.util.Map<?, ?>) cache.getMethod("getBakedModels").invoke(null)).size();
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static void entityProbe(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null
                || minecraft.getSingleplayerServer() == null) {
            return;
        }
        if (entityTicks < 0) {
            entityTicks = 0;
        }
        entityTicks++;
        if (Boolean.getBoolean("puzzle.debug.formprobe")) {
            formProbe(minecraft);
            return;
        }

        if (!entitySpawned && entityTicks >= 40 && entityTicks < 200 && geckoModelCount() == 0) {
            entityTicks = 39;
            return;
        }
        if (entityTicks == 20 && Boolean.getBoolean("puzzle.debug.geckodiag")) {
            try {
                Class<?> cache = Class.forName("software.bernie.geckolib.cache.GeckoLibCache");
                Object models = cache.getMethod("getBakedModels").invoke(null);
                Object manager = minecraft.getResourceManager();
                Object resource = manager.getClass()
                        .getMethod("getResource", net.minecraft.resources.ResourceLocation.class)
                        .invoke(manager, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                                "dragonsurvival", "geo/hunter_hound.geo.json"));
                System.out.println("[Puzzle] geckodiag: models=" + ((java.util.Map<?, ?>) models).size()
                        + " resource=" + (((java.util.Optional<?>) resource).isPresent())
                        + " namespaces=" + manager.getClass().getMethod("getNamespaces").invoke(manager));
            } catch (Throwable failure) {
                System.out.println("[Puzzle] geckodiag failed: " + failure);
            }
        }
        if (entityTicks == 40) {
            entitySpawned = true;
            String spec = System.getProperty("puzzle.debug.entities", "auto");
            java.util.List<String> ids = new java.util.ArrayList<>();
            if ("auto".equals(spec)) {
                for (net.minecraft.world.entity.EntityType<?> type :
                        net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE) {
                    net.minecraft.resources.ResourceLocation key =
                            net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type);
                    if (key == null) {
                        continue;
                    }
                    String path = key.getPath();
                    boolean named = ("dragonsurvival".equals(key.getNamespace()) && path.contains("dragon"))
                            || ("changed".equals(key.getNamespace())
                                && (path.contains("latex") || path.contains("wolf") || path.contains("cat")));
                    if (named && !path.contains("spawn")) {
                        ids.add(key.toString());
                    }
                }
            } else {
                for (String part : spec.split(",")) {
                    if (!part.isBlank()) {
                        ids.add(part.trim());
                    }
                }
            }
            System.out.println("[Puzzle] entity probe: candidates " + ids);
            var server = minecraft.getSingleplayerServer();
            var level = server.overworld();
            var player = server.getPlayerList().getPlayers().get(0);
            int index = 0;
            for (String id : ids) {
                if (index >= 6) {
                    break;
                }
                try {
                    var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                            .getOptional(net.minecraft.resources.ResourceLocation.parse(id)).orElse(null);
                    if (type == null) {
                        System.out.println("[Puzzle] entity probe: unknown " + id);
                        continue;
                    }
                    var entity = type.create(level);
                    if (entity == null) {
                        System.out.println("[Puzzle] entity probe: create refused " + id);
                        continue;
                    }
                    double angle = index * (Math.PI / 3);
                    entity.moveTo(player.getX() + Math.cos(angle) * 3.0, player.getY(),
                            player.getZ() + Math.sin(angle) * 3.0, index * 45.0F, 0.0F);
                    level.addFreshEntity(entity);
                    String renderer = "?";
                    try {
                        Object dispatcher = net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher();
                        Object resolved = dispatcher.getClass().getMethod("getRenderer",
                                net.minecraft.world.entity.Entity.class).invoke(dispatcher, entity);
                        renderer = resolved == null ? "null" : resolved.getClass().getName();
                    } catch (Throwable ignored) {
                    }
                    System.out.println("[Puzzle] entity probe: spawned " + id + " renderer=" + renderer);
                    try {
                        Class<?> cache = Class.forName("software.bernie.geckolib.cache.GeckoLibCache");
                        Object models = cache.getMethod("getBakedModels").invoke(null);
                        Object manager = net.minecraft.client.Minecraft.getInstance().getResourceManager();
                        Object resource = manager.getClass()
                                .getMethod("getResource", net.minecraft.resources.ResourceLocation.class)
                                .invoke(manager, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                                        id.substring(0, Math.max(0, id.indexOf(':'))), "geo/"
                                                + id.substring(id.indexOf(':') + 1) + ".geo.json"));
                        System.out.println("[Puzzle] geckolib diag: models=" + ((java.util.Map<?, ?>) models).size()
                                + " resource=" + (((java.util.Optional<?>) resource).isPresent()));
                    } catch (Throwable failure) {
                        System.out.println("[Puzzle] geckolib diag failed: " + failure);
                    }
                    if (renderer == null || renderer.equals("null")) {
                        try {
                            Class<?> cache = Class.forName("software.bernie.geckolib.cache.GeckoLibCache");
                            Object models = cache.getMethod("getBakedModels").invoke(null);
                            int size = (int) models.getClass().getMethod("size").invoke(models);
                            System.out.println("[Puzzle] geckolib cache: baked=" + size);
                            var loc = net.minecraft.resources.ResourceLocation.tryParse("dragonsurvival:geo/hunter_hound.geo.json");
                            var found = net.minecraft.client.Minecraft.getInstance().getResourceManager()
                                    .getResource(loc);
                            System.out.println("[Puzzle] geckolib probe asset present=" + found.isPresent());
                        } catch (Throwable failure) {
                            System.out.println("[Puzzle] geckolib probe failed: " + failure);
                        }
                    }
                    index++;
                } catch (Throwable failure) {
                    System.out.println("[Puzzle] entity probe: spawn failed " + id + ": " + failure);
                    if (!spawnStackPrinted) {
                        spawnStackPrinted = true;
                        failure.printStackTrace(System.out);
                        dumpSerializers();
                    }
                }
            }
        }
        if (entityTicks == 90) {
            shot(minecraft, "entity-probe-1");
        }
        if (entityTicks == 110) {
            if (minecraft.player != null) {
                minecraft.player.setYRot(minecraft.player.getYRot() + 35.0F);
            }
            shot(minecraft, "entity-probe-2");
        }
        if (entityTicks > 125) {
            System.out.println("[Puzzle] entity probe: done");
            System.exit(0);
        }
    }

    /** Saves a PNG through vanilla's screenshot helper so the probe can be inspected off-screen. */
    private static void shot(Minecraft minecraft, String name) {
        try {
            Class<?> screenshot = Class.forName("net.minecraft.client.Screenshot");
            Method grab = null;
            for (Method method : screenshot.getDeclaredMethods()) {
                if ("grab".equals(method.getName()) && method.getParameterCount() == 3
                        && method.getParameterTypes()[1].getSimpleName().equals("RenderTarget")) {
                    grab = method;
                    break;
                }
            }
            if (grab == null) {
                return;
            }
            grab.setAccessible(true);
            java.util.function.Consumer<net.minecraft.network.chat.Component> consumer =
                    component -> System.out.println("[Puzzle] creative probe: screenshot " + component.getString());
            grab.invoke(null, minecraft.gameDirectory, minecraft.getMainRenderTarget(),
                    consumer);
            System.out.println("[Puzzle] creative probe: shot " + name);
        } catch (ReflectiveOperationException | RuntimeException failure) {
            System.out.println("[Puzzle] creative probe: shot failed " + failure);
        }
    }

    /** {@code Screen.addRenderableWidget} is protected; screens are decorated from the outside. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addWidget(Screen screen, GuiEventListener widget) {
        try {
            if (addRenderableWidget == null) {
                for (Method method : Screen.class.getDeclaredMethods()) {
                    if ("addRenderableWidget".equals(method.getName()) && method.getParameterCount() == 1) {
                        method.setAccessible(true);
                        addRenderableWidget = method;
                        break;
                    }
                }
            }
            if (addRenderableWidget != null) {
                addRenderableWidget.invoke(screen, widget);
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // A screen that refuses widgets simply has no Puzzle button.
        }
    }
}
