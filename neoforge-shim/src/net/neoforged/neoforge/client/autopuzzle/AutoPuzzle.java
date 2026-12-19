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
package net.neoforged.neoforge.client.autopuzzle;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** AUTO Puzzle: built-in, fully local automation for the developer kit. */
public final class AutoPuzzle {

    private static boolean active = System.getProperty("puzzle.autopuzzle") != null;
    private static final List<String> TASKS = new ArrayList<>();
    private static int taskIndex = -1;
    private static boolean started;
    private static boolean finished;
    private static boolean failed;

    private static List<BlockPos> path = List.of();
    private static int joinTicks;
    private static Vec3 lastWalkPos;

    /** Snapshot of the route the agent is currently following, for the world-space path renderer. */
    public static List<BlockPos> currentPath() {
        return path;
    }
    private static int pathIndex;
    private static int stuckTicks;
    private static BlockPos mineTarget;
    private static int actionTicks;
    private static int waitTicks;

    private AutoPuzzle() {
    }

    public static boolean enabled() {
        return active;
    }

    /** True when the chat line was a {@code %} instruction and must stay local. */
    public static boolean intercept(String message) {
        if (message == null || !message.startsWith("%")) {
            return false;
        }
        String body = message.substring(1).trim();
        LocalPlayer player = Minecraft.getInstance().player;
        if (body.isEmpty()) {
            say(player, "用法：%<指令或一句话>，例如 %挖最近的铁矿石 / %goto 10 64 10");
            return true;
        }
        if (body.equalsIgnoreCase("stop") || body.equals("停止") || body.equals("停")) {
            TASKS.clear();
            taskIndex = -1;
            path = List.of();
            mineTarget = null;
            releaseKeys(Minecraft.getInstance());
            say(player, "已停止。");
            return true;
        }
        List<String> parsed = LocalNlu.parse(body);
        if (!active) {
            active = true;
            started = true;
        }
        int before = TASKS.size();
        TASKS.addAll(parsed);
        if (finished) {
            finished = false;
            taskIndex = before - 1;
        } else if (taskIndex >= before) {
            taskIndex = before - 1;
        }
        say(player, "理解：" + String.join("；", parsed));
        return true;
    }

    private static void say(LocalPlayer player, String text) {
        System.out.println("[AUTO Puzzle] " + text);
        if (player != null) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal("[AUTO Puzzle] " + text), false);
        }
    }

    public static boolean tick(Minecraft minecraft) {
        if (!active) {
            return false;
        }
        if (!started) {
            started = true;
            if (System.getProperty("puzzle.autopuzzle") == null) {
                return true;
            }
            try {
                Path file = Path.of(System.getProperty("puzzle.autopuzzle"));
                TASKS.addAll(Files.readAllLines(file));
                System.out.println("[AUTO Puzzle] task file " + file + " (" + TASKS.size() + " lines)");
            } catch (Exception failure) {
                fail("cannot read task file: " + failure);
                System.exit(3);
            }
            return true;
        }
        if (finished) {
            return true;
        }
        if (minecraft.player == null || minecraft.level == null) {
            releaseKeys(minecraft);
            return true;
        }
        if (joinTicks < 120) {
            joinTicks++;
            return true;
        }
        try {
            if (waitTicks > 0) {
                waitTicks--;
                return true;
            }
            if (act(minecraft)) {
                return true;
            }
            if (!nextTask(minecraft)) {
                finish();
            }
            return true;
        } catch (Throwable failure) {
            fail("harness: " + failure);
            failure.printStackTrace(System.out);
            finish();
            return true;
        }
    }

    /** Continues the current action; returns true while busy. */
    private static boolean act(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (mineTarget != null) {
            return dig(minecraft, player);
        }
        if (!path.isEmpty()) {
            return walk(minecraft, player);
        }
        return false;
    }

    private static boolean nextTask(Minecraft minecraft) {
        while (taskIndex + 1 < TASKS.size()) {
            taskIndex++;
            String line = TASKS.get(taskIndex).trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String lower = line.toLowerCase(Locale.ROOT);
            String[] parts = line.split("\\s+");
            String command = parts[0].toLowerCase(Locale.ROOT);
            try {
                switch (command) {
                    case "wait_player" -> {
                        return true;
                    }
                    case "wait" -> {
                        waitTicks = Integer.parseInt(parts[1]);
                        report("wait " + waitTicks);
                        return true;
                    }
                    case "goto_rel" -> {
                        int dx = (int) Double.parseDouble(parts[1]);
                        int dy = (int) Double.parseDouble(parts[2]);
                        int dz = (int) Double.parseDouble(parts[3]);
                        BlockPos target = minecraft.player.blockPosition().offset(dx, dy, dz);
                        List<BlockPos> found = Pathfinder.find(minecraft, target);
                        if (found.isEmpty()) {
                            fail("goto_rel " + target.toShortString() + ": no path");
                            return false;
                        }
                        path = found;
                        pathIndex = 0;
                        stuckTicks = 0;
                        report("goto_rel " + target.toShortString() + " (" + found.size() + " steps)");
                        return true;
                    }

                    case "nearest_village" -> {
                        if (minecraft.getSingleplayerServer() == null) {
                            fail("nearest_village: only works in singleplayer");
                            return false;
                        }
                        var level = minecraft.getSingleplayerServer().overworld();
                        var tag = net.minecraft.tags.TagKey.create(
                                net.minecraft.core.registries.Registries.STRUCTURE,
                                net.minecraft.resources.ResourceLocation.withDefaultNamespace("village"));
                        var nearest = level.findNearestMapStructure(tag, minecraft.player.blockPosition(), 200, false);
                        if (nearest == null) {
                            fail("nearest_village: no village within 200 chunks");
                            return false;
                        }
                        BlockPos village = nearest;
                        int distance = (int) Math.sqrt(village.distSqr(minecraft.player.blockPosition()));
                        report("nearest_village " + village.toShortString() + " (~" + distance + " blocks)");
                        BlockPos target = new BlockPos(village.getX(), minecraft.player.blockPosition().getY(), village.getZ());
                        List<BlockPos> found = Pathfinder.find(minecraft, target);
                        if (found.isEmpty()) {
                            report("nearest_village: too far to walk, use %goto with the coordinates above");
                            return false;
                        }
                        path = found;
                        pathIndex = 0;
                        stuckTicks = 0;
                        report("nearest_village: walking (" + found.size() + " steps)");
                        return true;
                    }
                    case "goto" -> {
                        BlockPos target = new BlockPos(Integer.parseInt(parts[1]),
                                Integer.parseInt(parts[2]), Integer.parseInt(parts[3]));
                        List<BlockPos> found = Pathfinder.find(minecraft, target);
                        if (found.isEmpty()) {
                            fail("goto " + target.toShortString() + ": no path");
                            return false;
                        }
                        path = found;
                        pathIndex = 0;
                        stuckTicks = 0;
                        report("goto " + target.toShortString() + " (" + found.size() + " steps)");
                        return true;
                    }
                    case "mine" -> {
                        String id = parts[1];
                        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
                        BlockPos target = findNearest(minecraft, block, 48);
                        if (target == null) {
                            fail("mine " + id + ": block not found nearby");
                            return false;
                        }
                        mineTarget = target;
                        actionTicks = 0;
                        List<BlockPos> found = Pathfinder.find(minecraft, target.above());
                        if (!found.isEmpty()) {
                            path = found;
                            pathIndex = 0;
                        }
                        report("mine " + id + " at " + target.toShortString());
                        return true;
                    }
                    case "place" -> {
                        String id = parts[1];
                        int slot = findSlot(minecraft.player, id);
                        if (slot < 0) {
                            fail("place " + id + ": not in inventory");
                            return false;
                        }
                        minecraft.player.getInventory().selected = slot;
                        BlockPos base = minecraft.player.blockPosition();
                        BlockPos target = base.relative(minecraft.player.getDirection(), 2);
                        if (!minecraft.level.getBlockState(target).isAir()) {
                            target = target.above();
                        }
                        BlockPos support = target.below();
                        Direction side = Direction.UP;
                        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(support), side, support, false);
                        minecraft.gameMode.useItemOn(minecraft.player, InteractionHand.MAIN_HAND, hit);
                        report("place " + id + " at " + target.toShortString());
                        return true;
                    }
                    case "use" -> {
                        String id = parts[1];
                        int slot = findSlot(minecraft.player, id);
                        if (slot < 0) {
                            fail("use " + id + ": not in inventory");
                            return false;
                        }
                        minecraft.player.getInventory().selected = slot;
                        minecraft.gameMode.useItem(minecraft.player, InteractionHand.MAIN_HAND);
                        report("use " + id);
                        return true;
                    }
                    case "creative" -> {
                        if (minecraft.getSingleplayerServer() != null) {
                            minecraft.getSingleplayerServer().getPlayerList().getPlayers().stream()
                                    .filter(p -> p.getUUID().equals(minecraft.player.getUUID()))
                                    .findFirst()
                                    .ifPresent(p -> p.setGameMode(GameType.CREATIVE));
                        }
                        report("creative mode");
                        return true;
                    }
                    case "open_creative" -> {
                        minecraft.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(
                                minecraft.player, minecraft.player.level().enabledFeatures(), true));
                        report("open_creative");
                        return true;
                    }
                    case "close" -> {
                        minecraft.setScreen(null);
                        report("close");
                        return true;
                    }
                    case "pick" -> {
                        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(parts[1]));
                        minecraft.gameMode.handleCreativeModeItemAdd(new ItemStack(item, 64), 36);
                        report("pick " + parts[1]);
                        return true;
                    }
                    case "screenshot" -> {
                        screenshot(minecraft, parts.length > 1 ? parts[1] : "autopuzzle");
                        report("screenshot " + (parts.length > 1 ? parts[1] : "autopuzzle"));
                        return true;
                    }
                    case "log" -> report(line.substring(3).trim());
                    case "quit" -> {
                        report("quit");
                        finish();
                        return true;
                    }
                    default -> report("unknown task " + lower);
                }
            } catch (Throwable failure) {
                fail(command + ": " + failure);
            }
        }
        return false;
    }

    private static boolean walk(Minecraft minecraft, LocalPlayer player) {
        if (pathIndex >= path.size()) {
            // Keep the finished route visible until a new order replaces it (Baritone-style trail).
            releaseKeys(minecraft);
            report("arrived");
            return false;
        }
        BlockPos node = path.get(pathIndex);
        Vec3 center = Vec3.atBottomCenterOf(node);
        Vec3 delta = center.subtract(player.position());
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        if (horizontal < 0.45 && Math.abs(delta.y) < 1.4) {
            pathIndex++;
            stuckTicks = 0;
            return true;
        }
        double moved = lastWalkPos == null ? 1.0 : lastWalkPos.distanceTo(player.position());
        lastWalkPos = player.position();
        if (moved > 0.02) {
            stuckTicks = 0;
        } else if (stuckTicks++ > 160) {
            fail("walk: stuck at " + player.blockPosition().toShortString());
            path = List.of();
            releaseKeys(minecraft);
            return false;
        }
        float desired = (float) (Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0F);
        // Baritone style: fold the yaw error to +-22.5 deg, let WASD combos carry the rest.
        float error = net.minecraft.util.Mth.wrapDegrees(desired - player.getYRot());
        int diagonal = (int) Math.round(error / 45.0);
        diagonal = Math.max(-1, Math.min(1, diagonal));
        float residual = error - diagonal * 45.0F;
        residual = net.minecraft.util.Mth.clamp(residual, -22.5F, 22.5F);
        float yaw = player.getYRot() + residual;
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
        player.setXRot(0.0F);
        minecraft.options.keyUp.setDown(true);
        minecraft.options.keyLeft.setDown(diagonal > 0);
        minecraft.options.keyRight.setDown(diagonal < 0);
        boolean sprint = path.size() <= 2 && horizontal > 6.0 && Math.abs(delta.y) < 0.6
                && player.getFoodData().getFoodLevel() > 6
                && minecraft.level.getBlockState(player.blockPosition().above(2)).getCollisionShape(minecraft.level, player.blockPosition().above(2)).isEmpty();
        minecraft.options.keySprint.setDown(sprint);
        BlockPos ahead = player.blockPosition().relative(player.getDirection());
        boolean obstacle = !minecraft.level.getBlockState(ahead).getCollisionShape(minecraft.level, ahead).isEmpty();
        boolean jump = node.getY() > player.blockPosition().getY() && horizontal < 1.2
                || obstacle && player.onGround();
        minecraft.options.keyJump.setDown(jump);
        return true;
    }

    private static boolean dig(Minecraft minecraft, LocalPlayer player) {
        BlockState state = minecraft.level.getBlockState(mineTarget);
        if (state.isAir()) {
            report("mined " + mineTarget.toShortString());
            mineTarget = null;
            releaseKeys(minecraft);
            return false;
        }
        Vec3 center = Vec3.atCenterOf(mineTarget);
        Vec3 eye = player.getEyePosition();
        Vec3 delta = center.subtract(eye);
        if (delta.length() > 4.2) {
            return walk(minecraft, player);
        }
        releaseKeys(minecraft);
        player.setXRot((float) -Math.toDegrees(Math.atan2(delta.y, Math.sqrt(delta.x * delta.x + delta.z * delta.z))));
        player.setYRot((float) (Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0F));
        if (actionTicks++ % 4 == 0) {
            minecraft.gameMode.startDestroyBlock(mineTarget, Direction.UP);
        } else {
            minecraft.gameMode.continueDestroyBlock(mineTarget, Direction.UP);
        }
        if (actionTicks > 400) {
            fail("mine: took too long at " + mineTarget.toShortString());
            mineTarget = null;
            return false;
        }
        return true;
    }

    private static BlockPos findNearest(Minecraft minecraft, Block block, int radius) {
        BlockPos origin = minecraft.player.blockPosition();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -16; dy <= 16; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (!minecraft.level.getBlockState(cursor).is(block)) {
                        continue;
                    }
                    double distance = cursor.distSqr(origin);
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = cursor.immutable();
                    }
                }
            }
        }
        return best;
    }

    private static int findSlot(LocalPlayer player, String itemId) {
        ResourceLocation id = ResourceLocation.parse(itemId);
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(id)) {
                return slot;
            }
        }
        return -1;
    }

    private static void screenshot(Minecraft minecraft, String name) {
        try {
            Class<?> type = Class.forName("net.minecraft.client.Screenshot");
            java.lang.reflect.Method grab = null;
            for (java.lang.reflect.Method method : type.getDeclaredMethods()) {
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
                    component -> System.out.println("[AUTO Puzzle] shot " + name + " -> " + component.getString());
            grab.invoke(null, minecraft.gameDirectory, minecraft.getMainRenderTarget(), consumer);
        } catch (Throwable failure) {
            report("screenshot failed " + failure);
        }
    }

    private static void releaseKeys(Minecraft minecraft) {
        minecraft.options.keyUp.setDown(false);
        minecraft.options.keyJump.setDown(false);
        minecraft.options.keyLeft.setDown(false);
        minecraft.options.keyRight.setDown(false);
        minecraft.options.keySprint.setDown(false);
    }

    private static void finish() {
        finished = true;
        releaseKeys(Minecraft.getInstance());
        System.out.println("[AUTO Puzzle] " + (failed ? "FAILED" : "done"));
        System.exit(failed ? 2 : 0);
    }

    private static void report(String message) {
        System.out.println("[AUTO Puzzle] " + message);
    }

    private static void fail(String message) {
        failed = true;
        System.out.println("[AUTO Puzzle] FAIL " + message);
    }
}
