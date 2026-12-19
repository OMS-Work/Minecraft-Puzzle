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

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Small A* walker over standable block positions; enough for the developer kit's reach needs. */
final class Pathfinder {

    private static final int[][] HORIZONTAL = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int MAX_NODES = 20000;
    private static final int MAX_DROP = 3;

    private Pathfinder() {
    }

    static List<BlockPos> find(Minecraft minecraft, BlockPos goal) {
        BlockPos start = minecraft.player.blockPosition();
        if (!standable(minecraft, start)) {
            return List.of();
        }
        PriorityQueue<Node> open = new PriorityQueue<>();
        Map<BlockPos, BlockPos> parent = new HashMap<>();
        Set<BlockPos> closed = new HashSet<>();
        Map<BlockPos, Double> cost = new HashMap<>();
        open.add(new Node(start, 0.0, start.distSqr(goal)));
        cost.put(start, 0.0);
        int expanded = 0;
        while (!open.isEmpty() && expanded++ < MAX_NODES) {
            Node current = open.poll();
            if (closed.contains(current.pos)) {
                continue;
            }
            if (current.pos.equals(goal) || current.pos.distSqr(goal) <= 1.0) {
                return simplify(minecraft, rebuild(parent, start, current.pos));
            }
            closed.add(current.pos);
            for (BlockPos next : neighbors(minecraft, current.pos)) {
                if (closed.contains(next)) {
                    continue;
                }
                double step = 1.0 + (next.getY() < current.pos.getY() ? 0.2 : 0.0);
                double nextCost = cost.getOrDefault(current.pos, Double.MAX_VALUE) + step;
                if (nextCost >= cost.getOrDefault(next, Double.MAX_VALUE)) {
                    continue;
                }
                cost.put(next, nextCost);
                parent.put(next, current.pos);
                open.add(new Node(next, nextCost, next.distSqr(goal)));
            }
        }
        return List.of();
    }

    /** String-pulls the grid path so the walker moves in long straight (diagonal) segments. */
    static List<BlockPos> simplify(Minecraft minecraft, List<BlockPos> raw) {
        if (raw.size() < 3) {
            return raw;
        }
        List<BlockPos> out = new ArrayList<>();
        out.add(raw.get(0));
        int index = 0;
        while (index < raw.size() - 1) {
            int best = index + 1;
            for (int candidate = raw.size() - 1; candidate > index + 1; candidate--) {
                if (clearLine(minecraft, raw.get(index), raw.get(candidate))) {
                    best = candidate;
                    break;
                }
            }
            out.add(raw.get(best));
            index = best;
        }
        return out;
    }

    private static boolean clearLine(Minecraft minecraft, BlockPos from, BlockPos to) {
        double dx = to.getX() - from.getX();
        double dz = to.getZ() - from.getZ();
        double dy = to.getY() - from.getY();
        int steps = (int) Math.ceil(Math.hypot(dx, dz) * 4.0);
        for (int step = 1; step <= steps; step++) {
            double t = (double) step / (double) steps;
            BlockPos pos = new BlockPos(
                    (int) Math.floor(from.getX() + dx * t),
                    (int) Math.round(from.getY() + dy * t),
                    (int) Math.floor(from.getZ() + dz * t));
            if (!standable(minecraft, pos) || pos.getY() == to.getY() + 1 && false) {
                return false;
            }
            if (!passable(minecraft, pos.above())) {
                return false;
            }
        }
        return true;
    }

    private static List<BlockPos> rebuild(Map<BlockPos, BlockPos> parent, BlockPos start, BlockPos end) {
        List<BlockPos> path = new ArrayList<>();
        BlockPos cursor = end;
        while (cursor != null && !cursor.equals(start)) {
            path.add(cursor);
            cursor = parent.get(cursor);
        }
        if (cursor == null) {
            return List.of();
        }
        Collections.reverse(path);
        return path;
    }

    private static List<BlockPos> neighbors(Minecraft minecraft, BlockPos pos) {
        List<BlockPos> result = new ArrayList<>(8);
        for (int[] offset : HORIZONTAL) {
            BlockPos flat = pos.offset(offset[0], 0, offset[1]);
            if (standable(minecraft, flat)) {
                result.add(flat);
                continue;
            }
            BlockPos up = flat.above();
            if (standable(minecraft, up) && standable(minecraft, pos.above())) {
                result.add(up);
                continue;
            }
            for (int drop = 1; drop <= MAX_DROP; drop++) {
                BlockPos down = flat.below(drop);
                if (standable(minecraft, down)) {
                    result.add(down);
                    break;
                }
                if (!passable(minecraft, down)) {
                    break;
                }
            }
        }
        return result;
    }

    private static boolean standable(Minecraft minecraft, BlockPos pos) {
        if (!passable(minecraft, pos) || !passable(minecraft, pos.above())) {
            return false;
        }
        return solid(minecraft, pos.below());
    }

    private static boolean passable(Minecraft minecraft, BlockPos pos) {
        BlockState state = minecraft.level.getBlockState(pos);
        return state.getCollisionShape(minecraft.level, pos).isEmpty();
    }

    private static boolean solid(Minecraft minecraft, BlockPos pos) {
        return !minecraft.level.getBlockState(pos).getCollisionShape(minecraft.level, pos).isEmpty();
    }

    private record Node(BlockPos pos, double cost, double estimate) implements Comparable<Node> {
        @Override
        public int compareTo(Node other) {
            return Double.compare(cost + estimate, other.cost + other.estimate);
        }
    }
}
