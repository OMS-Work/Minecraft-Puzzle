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
package net.neoforged.neoforge.event.entity;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

/** Entity teleport event family (NeoForge 1.21.1 shape). The target position is stored as three doubles like upstream; entity teleports also accept a {@link Vec3}. */
public class EntityTeleportEvent extends Event implements ICancellableEvent {

    private final Entity entity;
    private double targetX;
    private double targetY;
    private double targetZ;
    private boolean canceled;

    public EntityTeleportEvent(Entity entity, double targetX, double targetY, double targetZ) {
        this.entity = entity;
        this.targetX = targetX;
        this.targetY = targetY;
        this.targetZ = targetZ;
    }

    public EntityTeleportEvent(Entity entity, Vec3 target) {
        this(entity, target.x, target.y, target.z);
    }

    public Entity getEntity() {
        return entity;
    }

    public double getTargetX() {
        return targetX;
    }

    public double getTargetY() {
        return targetY;
    }

    public double getTargetZ() {
        return targetZ;
    }

    public Vec3 getTarget() {
        return new Vec3(targetX, targetY, targetZ);
    }

    public void setTargetX(double targetX) {
        this.targetX = targetX;
    }

    public void setTargetY(double targetY) {
        this.targetY = targetY;
    }

    public void setTargetZ(double targetZ) {
        this.targetZ = targetZ;
    }

    public void setTarget(Vec3 target) {
        this.targetX = target.x;
        this.targetY = target.y;
        this.targetZ = target.z;
    }

    @Override
    public boolean isCanceled() {
        return canceled;
    }

    @Override
    public void setCanceled(boolean canceled) {
        this.canceled = canceled;
    }

    /** Fired when a chorus fruit teleports its consumer. */
    public static class ChorusFruit extends EntityTeleportEvent {
        public ChorusFruit(Entity entity, double targetX, double targetY, double targetZ) {
            super(entity, targetX, targetY, targetZ);
        }

        public LivingEntity getEntityLiving() {
            return getEntity() instanceof LivingEntity living ? living : null;
        }
    }

    /** Fired when an ender pearl lands and teleports its owner. */
    public static class EnderPearl extends EntityTeleportEvent {
        private final ThrownEnderpearl pearl;
        private final HitResult hitResult;
        private float attackDamage;

        public EnderPearl(ThrownEnderpearl pearl, HitResult hitResult) {
            super(pearl, hitResult.getLocation());
            this.pearl = pearl;
            this.hitResult = hitResult;
        }

        public ThrownEnderpearl getPearlEntity() {
            return pearl;
        }

        public HitResult getHitResult() {
            return hitResult;
        }

        public ServerPlayer getPlayer() {
            return pearl.getOwner() instanceof ServerPlayer player ? player : null;
        }

        public float getAttackDamage() {
            return attackDamage;
        }

        public void setAttackDamage(float attackDamage) {
            this.attackDamage = attackDamage;
        }
    }

    /** Fired for {@code /teleport} commands. */
    public static class TeleportCommand extends EntityTeleportEvent {
        public TeleportCommand(Entity entity, double targetX, double targetY, double targetZ) {
            super(entity, targetX, targetY, targetZ);
        }
    }

    /** Legacy shim names kept so older listeners keep resolving. */
    public static class Teleport extends EntityTeleportEvent {
        public Teleport(Entity entity, Vec3 target) {
            super(entity, target);
        }
    }

    public static class EnderTeleport extends EntityTeleportEvent {
        public EnderTeleport(Entity entity, Vec3 target) {
            super(entity, target);
        }
    }

    public static class EnderEntity extends EntityTeleportEvent {
        public EnderEntity(Entity entity, Vec3 target) {
            super(entity, target);
        }
    }
}
