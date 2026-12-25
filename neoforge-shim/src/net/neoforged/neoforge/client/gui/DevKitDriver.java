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
package net.neoforged.neoforge.client.gui;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Developer kit: drives the real client through a small script so the loader can be exercised end to end (open screens, switch creative tabs, place blocks, capture screenshots) without a human in the… */
public final class DevKitDriver {

    private static final boolean ENABLED = System.getProperty("puzzle.debug.devkit") != null;
    private static final List<String> COMMANDS = new ArrayList<>();
    private static int index = -1;
    private static int wait;
    private static boolean failed;
    private static boolean finished;
    private static boolean started;
    private static int waitPlayerTicks;
    private static int waitScreenTicks;

    private DevKitDriver() {
    }

    public static boolean enabled() {
        return ENABLED;
    }

    /** Returns true when this tick was consumed by the script driver. */
    public static boolean tick(Minecraft minecraft) {
        if (!ENABLED) {
            return false;
        }
        try {
            if (!started) {
                started = true;
                Path path = Path.of(System.getProperty("puzzle.debug.devkit"));
                COMMANDS.addAll(Files.readAllLines(path));
                System.out.println("[Puzzle] devkit: script " + path + " (" + COMMANDS.size() + " lines)");
            }
            if (finished) {
                return true;
            }
            if (wait > 0) {
                wait--;
                return true;
            }
            while (index + 1 < COMMANDS.size()) {
                index++;
                String line = COMMANDS.get(index).trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                if (run(minecraft, line)) {
                    return true;
                }
            }
            finished = true;
            System.out.println("[Puzzle] devkit: " + (failed ? "FAILED" : "done"));
            System.exit(failed ? 2 : 0);
            return true;
        } catch (Throwable failure) {
            System.out.println("[Puzzle] devkit: harness failure " + failure);
            failure.printStackTrace(System.out);
            failed = true;
            finished = true;
            System.exit(3);
            return true;
        }
    }

    /** Executes one command; returns true when the command consumed this tick. */
    private static boolean run(Minecraft minecraft, String line) {
        String[] parts = line.split("\\s+", 2);
        String command = parts[0].toLowerCase(java.util.Locale.ROOT);
        String argument = parts.length > 1 ? parts[1].trim() : "";
        try {
            if ("wait_player".equals(command)) {
                int max = argument.isEmpty() ? 600 : Integer.parseInt(argument);
                if (minecraft.player == null || minecraft.level == null) {
                    if (++waitPlayerTicks > max) {
                        fail("wait_player: timed out");
                        return false;
                    }
                    index--;
                    wait = 10;
                    return true;
                }
                waitPlayerTicks = 0;
                System.out.println("[Puzzle] devkit: wait_player ok");
                wait = 2;
                return true;
            }
            if ("wait_screen".equals(command)) {
                String[] screenArgs = argument.split("\\s+", 2);
                String screenName = screenArgs[0];
                int max = screenArgs.length > 1 ? Integer.parseInt(screenArgs[1]) : 600;
                Screen screen = minecraft.screen;
                if (screen == null || !screen.getClass().getSimpleName().toLowerCase(java.util.Locale.ROOT)
                        .contains(screenName.toLowerCase(java.util.Locale.ROOT))) {
                    if (++waitScreenTicks > max) {
                        fail("wait_screen: timed out");
                        return false;
                    }
                    index--;
                    wait = 10;
                    return true;
                }
                waitScreenTicks = 0;
                System.out.println("[Puzzle] devkit: wait_screen ok " + screenName);
                wait = 2;
                return true;
            }
            switch (command) {
                case "wait" -> {
                    wait = Integer.parseInt(argument);
                    System.out.println("[Puzzle] devkit: wait " + wait);
                    return true;
                }
                case "log" -> System.out.println("[Puzzle] devkit: " + argument);
                case "open_creative" -> {
                    if (minecraft.player == null) {
                        fail("open_creative: no player");
                        wait = 20;
                        return true;
                    }
                    minecraft.setScreen(new CreativeModeInventoryScreen(
                            minecraft.player, minecraft.player.level().enabledFeatures(), true));
                    System.out.println("[Puzzle] devkit: open_creative");
                    wait = 5;
                    return true;
                }
                case "close" -> {
                    minecraft.setScreen(null);
                    System.out.println("[Puzzle] devkit: close");
                    wait = 2;
                    return true;
                }
                case "page" -> {
                    if (!(minecraft.screen instanceof CreativeModeInventoryScreen screen)) {
                        fail("page: not in creative screen");
                    } else if ("prev".equalsIgnoreCase(argument)) {
                        CreativeTabsPaging.previousPage(screen);
                        System.out.println("[Puzzle] devkit: page " + CreativeTabsPaging.currentPage(screen));
                    } else {
                        CreativeTabsPaging.nextPage(screen);
                        System.out.println("[Puzzle] devkit: page " + CreativeTabsPaging.currentPage(screen));
                    }
                    wait = 3;
                    return true;
                }
                case "tab" -> {
                    selectTab(minecraft, argument);
                    wait = 3;
                    return true;
                }
                case "pick" -> {
                    pick(minecraft, argument);
                    wait = 2;
                    return true;
                }
                case "creative" -> {
                    if (minecraft.player == null || minecraft.getSingleplayerServer() == null) {
                        fail("creative: no integrated server");
                    } else {
                        minecraft.getSingleplayerServer().getPlayerList().getPlayers().stream()
                                .filter(p -> p.getUUID().equals(minecraft.player.getUUID()))
                                .findFirst()
                                .ifPresent(p -> p.setGameMode(GameType.CREATIVE));
                        System.out.println("[Puzzle] devkit: creative");
                    }
                    wait = 10;
                    return true;
                }
                case "place" -> {
                    place(minecraft, argument);
                    wait = 10;
                    return true;
                }
                case "use" -> {
                    use(minecraft, argument);
                    wait = 10;
                    return true;
                }
                case "attack" -> {
                    attack(minecraft, argument);
                    wait = 5;
                    return true;
                }
                case "open_container" -> {
                    openContainer(minecraft, argument);
                    wait = 5;
                    return true;
                }
                case "key" -> {
                    keybind(minecraft, argument);
                    wait = 5;
                    return true;
                }
                case "setblock" -> {
                    setBlock(minecraft, argument);
                    wait = 5;
                    return true;
                }
                case "click" -> {
                    clickButton(minecraft, argument);
                    wait = 10;
                    return true;
                }
                case "chat" -> {
                    if (minecraft.player == null) {
                        fail("chat: no player");
                        return true;
                    }
                    minecraft.player.connection.sendChat(argument);
                    System.out.println("[Puzzle] devkit: chat " + argument);
                    wait = 30;
                    return true;
                }
                case "screenshot" -> {
                    shot(minecraft, argument.isEmpty() ? "devkit" : argument);
                    wait = 2;
                    return true;
                }
                case "quit" -> {
                    System.out.println("[Puzzle] devkit: quit");
                    finished = true;
                    System.exit(failed ? 2 : 0);
                }
                default -> System.out.println("[Puzzle] devkit: unknown command " + command);
            }
        } catch (Throwable failure) {
            fail(command + ": " + failure);
        }
        return false;
    }

    private static void selectTab(Minecraft minecraft, String filter) {
        if (!(minecraft.screen instanceof CreativeModeInventoryScreen screen)) {
            fail("tab: not in creative screen");
            return;
        }
        String needle = filter.toLowerCase(java.util.Locale.ROOT);
        for (CreativeModeTab tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
            String id = String.valueOf(BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab));
            String name = tab.getDisplayName().getString();
            if (!id.toLowerCase(java.util.Locale.ROOT).contains(needle)
                    && !name.toLowerCase(java.util.Locale.ROOT).contains(needle)) {
                continue;
            }
            try {
                Method select = findMethod(screen.getClass(), "selectTab", CreativeModeTab.class);
                select.setAccessible(true);
                Field selected = findField(screen.getClass(), "selectedTab");
                selected.setAccessible(true);
                select.invoke(screen, tab);
                int guard = 0;
                while (selected.get(screen) != tab && guard++ < CreativeTabsPaging.pageCount() + 2) {
                    CreativeTabsPaging.nextPage(screen);
                    select.invoke(screen, tab);
                }
                boolean ok = selected.get(screen) == tab;
                if (!ok) {
                    fail("tab " + id + " not selected");
                }
                System.out.println("[Puzzle] devkit: tab " + id + " selected=" + ok
                        + " items=" + tab.getDisplayItems().size());
            } catch (Throwable failure) {
                fail("tab " + id + ": " + failure);
            }
            return;
        }
        fail("tab: no match for " + filter);
    }

    private static void pick(Minecraft minecraft, String itemId) {
        try {
            var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(itemId));
            ItemStack stack = new ItemStack(item, 1);
            // Place the stack into the first free hotbar slot (0-8); the main hand is bound to the
            // selected hotbar slot, so an offhand slot (36) would not be picked up by place/use.
            int slot = 0;
            for (int hotbar = 0; hotbar < 9; hotbar++) {
                if (minecraft.player.getInventory().getItem(hotbar).isEmpty()) {
                    slot = hotbar;
                    break;
                }
            }
            minecraft.gameMode.handleCreativeModeItemAdd(stack, slot);
            // On a non-creative / spectator local player the creative add packet is rejected early;
            // fall back to placing the stack directly in the local inventory so place/use still
            // exercise the client interaction path in this offscreen loader.
            if (minecraft.player.getInventory().getItem(slot).isEmpty()) {
                minecraft.player.getInventory().setItem(slot, stack.copy());
            }
            System.out.println("[Puzzle] devkit: pick " + stack + " slot=" + slot);
        } catch (Throwable failure) {
            fail("pick " + itemId + ": " + failure);
        }
    }

    private static int findInventorySlot(Minecraft minecraft, String itemId) {
        ResourceLocation id = ResourceLocation.parse(itemId);
        if (minecraft.player == null) {
            return -1;
        }
        // Scan the full main inventory (hotbar + main) and then the offhand slot (40).
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = minecraft.player.getInventory().getItem(slot);
            if (!stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(id)) {
                return slot;
            }
        }
        ItemStack offhand = minecraft.player.getInventory().getItem(40);
        if (!offhand.isEmpty() && BuiltInRegistries.ITEM.getKey(offhand.getItem()).equals(id)) {
            return 40;
        }
        return -1;
    }

    /** Places the given inventory item in front of the player through the normal use-item path. */
    private static void place(Minecraft minecraft, String itemId) {
        try {
            if (minecraft.player == null || minecraft.level == null || minecraft.gameMode == null) {
                fail("place: no player");
                return;
            }
            int slot = findInventorySlot(minecraft, itemId);
            if (slot < 0) {
                fail("place " + itemId + ": not in inventory");
                return;
            }
            minecraft.player.getInventory().selected = slot;
            BlockPos base = minecraft.player.blockPosition();
            Direction direction = minecraft.player.getDirection();
            BlockPos target = null;
            for (int distance = 2; distance <= 6 && target == null; distance++) {
                BlockPos candidate = base.relative(direction, distance);
                if (minecraft.level.getBlockState(candidate).isAir()
                        && minecraft.level.getBlockState(candidate.below()).isSolidRender(minecraft.level, candidate.below())) {
                    target = candidate;
                }
            }
            if (target == null) {
                target = base.relative(direction, 2);
                if (!minecraft.level.getBlockState(target).isAir()) {
                    target = target.above();
                }
            }
            BlockPos support = target.below();
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(support), Direction.UP, support, false);
            InteractionResult result = minecraft.gameMode.useItemOn(minecraft.player, InteractionHand.MAIN_HAND, hit);
            System.out.println("[Puzzle] devkit: place " + itemId + " at " + target.toShortString()
                    + " result=" + result + " state=" + minecraft.level.getBlockState(target));
        } catch (Throwable failure) {
            fail("place " + itemId + ": " + failure);
        }
    }

    /** Uses the given inventory item in the air (food, tools, spawn eggs that do not need a target). */
    private static void use(Minecraft minecraft, String itemId) {
        try {
            if (minecraft.player == null || minecraft.gameMode == null) {
                fail("use: no player");
                return;
            }
            int slot = findInventorySlot(minecraft, itemId);
            if (slot < 0) {
                fail("use " + itemId + ": not in inventory");
                return;
            }
            minecraft.player.getInventory().selected = slot;
            minecraft.gameMode.useItem(minecraft.player, InteractionHand.MAIN_HAND);
            System.out.println("[Puzzle] devkit: use " + itemId);
        } catch (Throwable failure) {
            fail("use " + itemId + ": " + failure);
        }
    }

    /** Attacks the nearest matching living entity in front of the player through the real game mode path. */
    private static void attack(Minecraft minecraft, String entityName) {
        try {
            if (minecraft.player == null || minecraft.level == null || minecraft.gameMode == null) {
                fail("attack: no player");
                return;
            }
            Entity target = null;
            double bestSq = 6.0 * 6.0;
            String needle = entityName == null ? "" : entityName.toLowerCase(java.util.Locale.ROOT);
            for (Entity entity : minecraft.level.entitiesForRendering()) {
                if (entity == minecraft.player || !(entity instanceof LivingEntity living)) {
                    continue;
                }
                if (!needle.isEmpty() && !entity.getName().getString().toLowerCase(java.util.Locale.ROOT).contains(needle)) {
                    continue;
                }
                double distSq = entity.distanceToSqr(minecraft.player);
                if (distSq < bestSq) {
                    bestSq = distSq;
                    target = entity;
                }
            }
            if (target == null) {
                fail("attack: no matching entity within 6 blocks");
                return;
            }
            minecraft.gameMode.attack(minecraft.player, target);
            minecraft.player.swing(InteractionHand.MAIN_HAND);
            System.out.println("[Puzzle] devkit: attack " + target.getName().getString()
                    + " type=" + target.getType().getDescriptionId()
                    + " health=" + ((LivingEntity) target).getHealth());
        } catch (Throwable failure) {
            fail("attack: " + failure);
        }
    }

    /** Opens the nearest container block in front of the player and asserts the resulting screen is a container screen. */
    private static void openContainer(Minecraft minecraft, String blockId) {
        try {
            if (minecraft.player == null || minecraft.level == null || minecraft.gameMode == null) {
                fail("open_container: no player");
                return;
            }
            BlockPos base = minecraft.player.blockPosition();
            Direction direction = minecraft.player.getDirection();
            BlockPos target = null;
            // Check the block at the player's feet first, then the blocks in front.
            if (!minecraft.level.getBlockState(base).isAir()) {
                target = base;
            } else {
                for (int distance = 1; distance <= 4; distance++) {
                    BlockPos candidate = base.relative(direction, distance);
                    if (!minecraft.level.getBlockState(candidate).isAir()) {
                        target = candidate;
                        break;
                    }
                }
            }
            if (target == null) {
                fail("open_container: no container block in front");
                return;
            }
            if (blockId != null && !blockId.isBlank()) {
                Block expected = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(blockId));
                if (minecraft.level.getBlockState(target).getBlock() != expected) {
                    fail("open_container: block " + target.toShortString()
                            + " is not " + blockId);
                    return;
                }
            }
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(target), direction, target, false);
            InteractionResult result = minecraft.gameMode.useItemOn(minecraft.player, InteractionHand.MAIN_HAND, hit);
            Screen screen = minecraft.screen;
            String screenName = screen == null ? "null" : screen.getClass().getSimpleName();
            boolean isContainer = screen instanceof AbstractContainerScreen;
            System.out.println("[Puzzle] devkit: open_container " + target.toShortString()
                    + " result=" + result + " screen=" + screenName + " container=" + isContainer);
            if (!isContainer) {
                fail("open_container: screen " + screenName + " is not a container screen");
            }
        } catch (Throwable failure) {
            fail("open_container: " + failure);
        }
    }

    /** Triggers a registered key mapping (e.g. {@code key.inventory}) through the real options key bindings. */
    private static void keybind(Minecraft minecraft, String mappingName) {
        try {
            if (minecraft.player == null || minecraft.options == null) {
                fail("key: no player or options");
                return;
            }
            if (mappingName == null || mappingName.isBlank()) {
                fail("key: missing mapping name");
                return;
            }
            String needle = mappingName.toLowerCase(java.util.Locale.ROOT);
            KeyMapping mapping = null;
            for (KeyMapping candidate : minecraft.options.keyMappings) {
                String name = candidate.getName();
                if (name.equals(mappingName) || name.toLowerCase(java.util.Locale.ROOT).endsWith(needle)) {
                    mapping = candidate;
                    break;
                }
            }
            if (mapping == null) {
                fail("key: no mapping " + mappingName);
                return;
            }
            KeyMapping.click(mapping.getDefaultKey());
            mapping.setDown(false);
            System.out.println("[Puzzle] devkit: key " + mapping.getName()
                    + " clicked screen=" + (minecraft.screen == null
                            ? "null" : minecraft.screen.getClass().getSimpleName()));
        } catch (Throwable failure) {
            fail("key: " + failure);
        }
    }

    private static void setBlock(Minecraft minecraft, String blockId) {
        try {
            if (minecraft.player == null) {
                fail("setblock: no player");
                return;
            }
            Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(blockId));
            BlockPos pos = minecraft.player.blockPosition();
            var state = block.defaultBlockState();
            boolean placed = minecraft.player.level().setBlock(pos, state, 3);
            System.out.println("[Puzzle] devkit: setblock " + blockId + " at " + pos.toShortString()
                    + " placed=" + placed + " state=" + state);
        } catch (Throwable failure) {
            fail("setblock " + blockId + ": " + failure);
        }
    }

    private static void clickButton(Minecraft minecraft, String label) {
        Screen screen = minecraft.screen;
        if (screen == null) {
            fail("click: no screen");
            return;
        }
        String needle = label.toLowerCase(java.util.Locale.ROOT);
        try {
            for (var child : screen.children()) {
                if (child instanceof AbstractButton button
                        && button.getMessage().getString().toLowerCase(java.util.Locale.ROOT).contains(needle)) {
                    button.onPress();
                    System.out.println("[Puzzle] devkit: click \"" + button.getMessage().getString() + "\"");
                    return;
                }
            }
        } catch (Throwable failure) {
            fail("click " + label + ": " + failure);
            return;
        }
        fail("click: no button containing " + label);
    }

    private static Method findMethod(Class<?> type, String name, Class<?> parameter) throws NoSuchMethodException {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                return current.getDeclaredMethod(name, parameter);
            } catch (NoSuchMethodException ignored) {
            }
        }
        throw new NoSuchMethodException(name);
    }

    private static Field findField(Class<?> type, String name) throws NoSuchFieldException {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(name);
    }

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
                fail("screenshot: no grab method");
                return;
            }
            grab.setAccessible(true);
            java.util.function.Consumer<net.minecraft.network.chat.Component> consumer =
                    component -> System.out.println("[Puzzle] devkit: screenshot " + name + " -> "
                            + component.getString());
            grab.invoke(null, minecraft.gameDirectory, minecraft.getMainRenderTarget(), consumer);
        } catch (Throwable failure) {
            fail("screenshot " + name + ": " + failure);
        }
    }

    private static void fail(String message) {
        failed = true;
        System.out.println("[Puzzle] devkit: FAIL " + message);
    }
}
