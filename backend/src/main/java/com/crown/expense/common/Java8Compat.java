package com.crown.expense.common;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Java 8 兼容工具：补齐 Java 9+ 才提供的字符串判断与集合工厂方法。
 */
public final class Java8Compat {
    private Java8Compat() { }

    /** 等价于 String.isBlank()。 */
    public static boolean isBlank(String value) {
        if (value == null) return true;
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isWhitespace(value.charAt(i))) return false;
        }
        return true;
    }

    /** 等价于 List.of(...)。 */
    @SafeVarargs
    public static <E> List<E> listOf(E... elements) {
        return Collections.unmodifiableList(new ArrayList<E>(Arrays.asList(elements)));
    }

    /** 等价于 Set.of(...)。 */
    @SafeVarargs
    public static <E> Set<E> setOf(E... elements) {
        return Collections.unmodifiableSet(new LinkedHashSet<E>(Arrays.asList(elements)));
    }

    /** 等价于 Map.of()。 */
    public static <K, V> Map<K, V> mapOf() {
        return Collections.emptyMap();
    }

    /** 等价于 Map.of(k1, v1)。 */
    public static <K, V> Map<K, V> mapOf(K k1, V v1) {
        Map<K, V> map = new LinkedHashMap<K, V>();
        map.put(k1, v1);
        return Collections.unmodifiableMap(map);
    }

    /** 等价于 Map.of(k1, v1, k2, v2)。 */
    public static <K, V> Map<K, V> mapOf(K k1, V v1, K k2, V v2) {
        Map<K, V> map = new LinkedHashMap<K, V>(mapOf(k1, v1));
        map.put(k2, v2);
        return Collections.unmodifiableMap(map);
    }

    /** 等价于 Map.of(k1, v1, k2, v2, k3, v3)。 */
    public static <K, V> Map<K, V> mapOf(K k1, V v1, K k2, V v2, K k3, V v3) {
        Map<K, V> map = new LinkedHashMap<K, V>(mapOf(k1, v1, k2, v2));
        map.put(k3, v3);
        return Collections.unmodifiableMap(map);
    }

    /** 等价于 Map.of(k1, v1, k2, v2, k3, v3, k4, v4)。 */
    public static <K, V> Map<K, V> mapOf(K k1, V v1, K k2, V v2, K k3, V v3, K k4, V v4) {
        Map<K, V> map = new LinkedHashMap<K, V>(mapOf(k1, v1, k2, v2, k3, v3));
        map.put(k4, v4);
        return Collections.unmodifiableMap(map);
    }

    /** 等价于 Map.of(k1, v1, k2, v2, k3, v3, k4, v4, k5, v5)。 */
    public static <K, V> Map<K, V> mapOf(K k1, V v1, K k2, V v2, K k3, V v3, K k4, V v4, K k5, V v5) {
        Map<K, V> map = new LinkedHashMap<K, V>(mapOf(k1, v1, k2, v2, k3, v3, k4, v4));
        map.put(k5, v5);
        return Collections.unmodifiableMap(map);
    }

    /** 等价于 Map.of(k1, v1, k2, v2, k3, v3, k4, v4, k5, v5, k6, v6)。 */
    public static <K, V> Map<K, V> mapOf(K k1, V v1, K k2, V v2, K k3, V v3, K k4, V v4, K k5, V v5, K k6, V v6) {
        Map<K, V> map = new LinkedHashMap<K, V>(mapOf(k1, v1, k2, v2, k3, v3, k4, v4, k5, v5));
        map.put(k6, v6);
        return Collections.unmodifiableMap(map);
    }

    /** 等价于 Map.of(k1, v1, k2, v2, k3, v3, k4, v4, k5, v5, k6, v6, k7, v7)。 */
    public static <K, V> Map<K, V> mapOf(K k1, V v1, K k2, V v2, K k3, V v3, K k4, V v4, K k5, V v5, K k6, V v6, K k7, V v7) {
        Map<K, V> map = new LinkedHashMap<K, V>(mapOf(k1, v1, k2, v2, k3, v3, k4, v4, k5, v5, k6, v6));
        map.put(k7, v7);
        return Collections.unmodifiableMap(map);
    }

    /** 等价于 Map.of(k1, v1, k2, v2, k3, v3, k4, v4, k5, v5, k6, v6, k7, v7, k8, v8)。 */
    public static <K, V> Map<K, V> mapOf(K k1, V v1, K k2, V v2, K k3, V v3, K k4, V v4, K k5, V v5, K k6, V v6, K k7, V v7, K k8, V v8) {
        Map<K, V> map = new LinkedHashMap<K, V>(mapOf(k1, v1, k2, v2, k3, v3, k4, v4, k5, v5, k6, v6, k7, v7));
        map.put(k8, v8);
        return Collections.unmodifiableMap(map);
    }

    /** 等价于 Map.of(k1, v1, k2, v2, k3, v3, k4, v4, k5, v5, k6, v6, k7, v7, k8, v8, k9, v9)。 */
    public static <K, V> Map<K, V> mapOf(K k1, V v1, K k2, V v2, K k3, V v3, K k4, V v4, K k5, V v5, K k6, V v6, K k7, V v7, K k8, V v8, K k9, V v9) {
        Map<K, V> map = new LinkedHashMap<K, V>(mapOf(k1, v1, k2, v2, k3, v3, k4, v4, k5, v5, k6, v6, k7, v7, k8, v8));
        map.put(k9, v9);
        return Collections.unmodifiableMap(map);
    }

    /** 等价于 Map.of(k1, v1, k2, v2, k3, v3, k4, v4, k5, v5, k6, v6, k7, v7, k8, v8, k9, v9, k10, v10)。 */
    public static <K, V> Map<K, V> mapOf(K k1, V v1, K k2, V v2, K k3, V v3, K k4, V v4, K k5, V v5, K k6, V v6, K k7, V v7, K k8, V v8, K k9, V v9, K k10, V v10) {
        Map<K, V> map = new LinkedHashMap<K, V>(mapOf(k1, v1, k2, v2, k3, v3, k4, v4, k5, v5, k6, v6, k7, v7, k8, v8, k9, v9));
        map.put(k10, v10);
        return Collections.unmodifiableMap(map);
    }
}
