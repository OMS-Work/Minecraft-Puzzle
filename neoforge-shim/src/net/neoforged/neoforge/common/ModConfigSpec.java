/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common;

import net.neoforged.fml.config.IConfigSpec;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Minimal ModConfigSpec: values keep their defaults in memory so mods can read them during
 * initialisation. File persistence will be added together with the config loader.
 */
public class ModConfigSpec implements IConfigSpec {

    private final List<ConfigValue<?>> values;

    private ModConfigSpec(List<ConfigValue<?>> values) {
        this.values = values;
    }

    public boolean isLoaded() {
        return true;
    }

    public com.electronwill.nightconfig.core.UnmodifiableConfig getValues() {
        return com.electronwill.nightconfig.core.Config.inMemory();
    }

    public List<ConfigValue<?>> values() {
        return values;
    }

    /** Numeric range used by config screens. */
    public static class Range<V extends Comparable<? super V>> {
        private final V min;
        private final V max;

        private Range(V min, V max) {
            this.min = min;
            this.max = max;
        }

        public V getMin() {
            return min;
        }

        public V getMax() {
            return max;
        }

        public static Range<Integer> of(int min, int max) {
            return new Range<>(min, max);
        }

        public static Range<Long> of(long min, long max) {
            return new Range<>(min, max);
        }

        public static Range<Double> of(double min, double max) {
            return new Range<>(min, max);
        }
    }

    public static class Builder {

        private final List<String> path = new ArrayList<>();
        private final List<ConfigValue<?>> values = new ArrayList<>();

        public Builder comment(String comment) {
            return this;
        }

        public Builder comment(String... comment) {
            return this;
        }

        public Builder translation(String translation) {
            return this;
        }

        public Builder push(String node) {
            path.add(node);
            return this;
        }

        public Builder pop() {
            if (!path.isEmpty()) {
                path.remove(path.size() - 1);
            }
            return this;
        }

        public Builder pop(int count) {
            for (int i = 0; i < count; i++) {
                pop();
            }
            return this;
        }

        public BooleanValue define(String key, boolean defaultValue) {
            return new BooleanValue(List.of(key), defaultValue);
        }

        public Builder push(List<String> path) {
            this.path.addAll(path);
            return this;
        }

        public Builder worldRestart() {
            return this;
        }

        public Builder gameRestart() {
            return this;
        }

        public <T extends Enum<T>> EnumValue<T> defineEnum(String path, T defaultValue) {
            return new EnumValue<>(List.of(path), defaultValue);
        }

        public <T extends Enum<T>> EnumValue<T> defineEnum(String key, T defaultValue,
                                                          java.util.function.Predicate<Object> validator) {
            return new EnumValue<>(List.of(key), defaultValue);
        }

        @SafeVarargs
        public final <T extends Enum<T>> EnumValue<T> defineEnum(String key, T defaultValue,
                                                                T... allowed) {
            return new EnumValue<>(List.of(key), defaultValue);
        }

        public <T> ConfigValue<T> define(String key, T defaultValue) {
            return add(key, defaultValue);
        }

        public <T> ConfigValue<T> define(List<String> key, T defaultValue) {
            List<String> full = new ArrayList<>(path);
            full.addAll(key);
            ConfigValue<T> value = new ConfigValue<>(full, defaultValue);
            values.add(value);
            return value;
        }

        public <T> ConfigValue<T> define(List<String> key, java.util.function.Supplier<T> defaultSupplier,
                                         java.util.function.Predicate<Object> validator, Class<? extends T> clazz) {
            List<String> full = new ArrayList<>(path);
            full.addAll(key);
            ConfigValue<T> value = new ConfigValue<>(full, defaultSupplier.get());
            values.add(value);
            return value;
        }

        public IntValue defineInRange(String path, int defaultValue, int min, int max) {
            return new IntValue(List.of(path), defaultValue);
        }

        public LongValue defineInRange(String path, long defaultValue, long min, long max) {
            return new LongValue(List.of(path), defaultValue);
        }

        public DoubleValue defineInRange(String path, double defaultValue, double min, double max) {
            return new DoubleValue(List.of(path), defaultValue);
        }

        public <V extends Comparable<? super V>> ConfigValue<V> defineInRange(
                String key, V defaultValue, V min, V max, Class<V> type) {
            return add(key, defaultValue);
        }

        public <T> ConfigValue<T> defineInList(String key, T defaultValue, Collection<? extends T> allowed) {
            return add(key, defaultValue);
        }

        public <T> ConfigValue<T> define(String path, T defaultValue,
                                         java.util.function.Predicate<Object> validator) {
            return new ConfigValue<>(List.of(path), defaultValue);
        }

        public <T> ConfigValue<List<? extends T>> defineList(String path, List<? extends T> defaultValue,
                                                             java.util.function.Supplier<T> elementSupplier,
                                                             java.util.function.Predicate<Object> validator) {
            return new ConfigValue<>(List.of(path), defaultValue);
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(
                String key, java.util.function.Supplier<List<? extends T>> defaultValue,
                java.util.function.Supplier<T> elementSupplier,
                java.util.function.Predicate<Object> validator) {
            return new ConfigValue<>(pathOf(key), defaultValue.get());
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(
                String key, List<? extends T> defaultValue,
                java.util.function.Predicate<Object> elementValidator) {
            return new ConfigValue<>(pathOf(key), defaultValue);
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(
                String key, List<? extends T> defaultValue,
                java.util.function.Supplier<T> elementSupplier,
                java.util.function.Predicate<Object> elementValidator) {
            return new ConfigValue<>(pathOf(key), defaultValue);
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(
                List<String> key, java.util.function.Supplier<List<? extends T>> defaultValue,
                java.util.function.Predicate<Object> elementValidator) {
            List<String> full = new ArrayList<>(path);
            full.addAll(key);
            return new ConfigValue<>(full, defaultValue.get());
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(
                String key, java.util.function.Supplier<List<? extends T>> defaultValue,
                java.util.function.Predicate<Object> elementValidator) {
            return new ConfigValue<>(pathOf(key), defaultValue.get());
        }

        public <T> ConfigValue<List<? extends T>> defineList(
                String key, java.util.function.Supplier<List<? extends T>> defaultValue,
                java.util.function.Supplier<T> elementSupplier,
                java.util.function.Predicate<Object> validator) {
            return new ConfigValue<>(pathOf(key), defaultValue.get());
        }

        public <T> ConfigValue<List<? extends T>> defineList(
                String key, java.util.function.Supplier<List<? extends T>> defaultValue,
                java.util.function.Predicate<Object> elementValidator) {
            ConfigValue<List<? extends T>> value = new ConfigValue<>(pathOf(key), defaultValue.get());
            values.add(value);
            return value;
        }

        public <T> ConfigValue<List<? extends T>> defineList(
                String key, List<? extends T> defaultValue, Predicate<Object> elementValidator) {
            ConfigValue<List<? extends T>> value = new ConfigValue<>(pathOf(key), defaultValue);
            values.add(value);
            return value;
        }

        public <T> ConfigValue<List<? extends T>> defineList(
                List<String> key, java.util.function.Supplier<List<? extends T>> defaultValue,
                java.util.function.Supplier<T> elementSupplier,
                java.util.function.Predicate<Object> validator, Range<?> range) {
            List<String> full = new ArrayList<>(path);
            full.addAll(key);
            ConfigValue<List<? extends T>> value = new ConfigValue<>(full, defaultValue.get());
            values.add(value);
            return value;
        }

        private List<String> pathOf(String key) {
            List<String> full = new ArrayList<>(path);
            full.add(key);
            return full;
        }

        private <T> ConfigValue<T> add(String key, T defaultValue) {
            ConfigValue<T> value = new ConfigValue<>(pathOf(key), defaultValue);
            values.add(value);
            return value;
        }

        public <T> org.apache.commons.lang3.tuple.Pair<T, ModConfigSpec> configure(
                java.util.function.Function<Builder, T> consumer) {
            T value = consumer.apply(this);
            return org.apache.commons.lang3.tuple.Pair.of(value, new ModConfigSpec(new java.util.ArrayList<>()));
        }

        public ModConfigSpec build() {
            return new ModConfigSpec(values);
        }
    }

    public static class ConfigValue<T> implements Supplier<T> {

        private final List<String> path;
        private final T defaultValue;
        private volatile T value;

        ConfigValue(List<String> path, T defaultValue) {
            this.path = path;
            this.defaultValue = defaultValue;
        }

        public List<String> getPath() {
            return path;
        }

        @Override
        public T get() {
            T current = value;
            return current != null ? current : defaultValue;
        }

        public T getRaw() {
            return get();
        }

        public T getDefault() {
            return defaultValue;
        }

        public void set(T newValue) {
            this.value = newValue;
        }

        public void save() {
        }

        public Builder next() {
            return new Builder();
        }

        public ValueSpec getSpec() {
            return new ValueSpec(path);
        }
    }

    public static class ValueSpec {
        private final List<String> path;

        public ValueSpec(List<String> path) {
            this.path = path;
        }

        public List<String> getPath() {
            return path;
        }
    }

    public static class BooleanValue extends ConfigValue<Boolean> {
        BooleanValue(List<String> path, Boolean defaultValue) {
            super(path, defaultValue);
        }
    }

    public static class IntValue extends ConfigValue<Integer> {
        IntValue(List<String> path, Integer defaultValue) {
            super(path, defaultValue);
        }
    }

    public static class LongValue extends ConfigValue<Long> {
        LongValue(List<String> path, Long defaultValue) {
            super(path, defaultValue);
        }
    }

    public static class DoubleValue extends ConfigValue<Double> {
        DoubleValue(List<String> path, Double defaultValue) {
            super(path, defaultValue);
        }
    }

    public static class EnumValue<T extends Enum<T>> extends ConfigValue<T> {
        EnumValue(List<String> path, T defaultValue) {
            super(path, defaultValue);
        }
    }
}
