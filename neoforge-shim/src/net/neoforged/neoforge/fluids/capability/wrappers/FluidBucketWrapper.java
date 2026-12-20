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
package net.neoforged.neoforge.fluids.capability.wrappers;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

/** Fluid handler view over a bucket item stack. */
public class FluidBucketWrapper {

    protected final ItemStack container;

    public FluidBucketWrapper(ItemStack container) {
        this.container = container;
    }

    public FluidStack getFluid() {
        return FluidStack.EMPTY;
    }

    public boolean canFillFluidType(FluidStack fluid) {
        return false;
    }

    protected void setFluid(FluidStack fluid) {
    }
}
