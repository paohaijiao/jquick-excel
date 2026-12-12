package com.github.paohaijiao.biz.accounting;

import com.github.paohaijiao.statement.JQuickRow;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 保序行。
 *
 * <p>框架自带的 {@link JQuickRow} 内部用 {@code HashMap} 存值，列顺序由 hash 决定，
 * 列数较多时导出列序会错位。这里用 {@link LinkedHashMap} 兜住插入顺序，
 * 让「按插入顺序出列」与 XML 模板的 MAPPING / FORMAT 顺序严格一致。
 *
 * <p>注意：{@code JQuickRow} 的 {@code data} 字段是 {@code private final}，
 * 因此必须覆写全部读写入口，不能依赖父类存储。
 */
public class OrderedRow extends JQuickRow {

    private final Map<String, Object> ordered = new LinkedHashMap<String, Object>();

    @Override
    public int size() {
        return ordered.size();
    }

    @Override
    public boolean isEmpty() {
        return ordered.isEmpty();
    }

    @Override
    public boolean containsKey(Object key) {
        return ordered.containsKey(key);
    }

    @Override
    public boolean containsValue(Object value) {
        return ordered.containsValue(value);
    }

    @Override
    public Object get(Object key) {
        return ordered.get(key);
    }

    @Override
    public Object put(String key, Object value) {
        return ordered.put(key, value);
    }

    @Override
    public Object remove(Object key) {
        return ordered.remove(key);
    }

    @Override
    public void putAll(Map<? extends String, ?> m) {
        ordered.putAll(m);
    }

    @Override
    public void clear() {
        ordered.clear();
    }

    @Override
    public Set<String> keySet() {
        return ordered.keySet();
    }

    @Override
    public Collection<Object> values() {
        return ordered.values();
    }

    @Override
    public Set<Entry<String, Object>> entrySet() {
        return ordered.entrySet();
    }

    @Override
    public Map<String, Object> internalMap() {
        return ordered;
    }

    @Override
    public String toString() {
        return ordered.toString();
    }

    @Override
    public boolean equals(Object o) {
        return ordered.equals(o);
    }

    @Override
    public int hashCode() {
        return ordered.hashCode();
    }
}
