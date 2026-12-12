package com.github.paohaijiao.biz.accounting;

import com.github.paohaijiao.statement.JQuickRow;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 会计账页测试数据工厂。
 *
 * <p>只负责把业务数据装进 {@link JQuickRow}，不做任何样式、合并、公式计算，
 * 所有版式与格式都交给 {@code jquick/biz/accounting} 下的 XML 模板。
 *
 * <p>每个账页统一结构：第 1 行标题（HEADER 行，由 MAPPING 提供），随后是辅助信息行、
 * 表头行，最后是「上年结转」+ 30 行空白登账行。
 */
public final class AccountingRows {

    /** 账页空白登账行数。 */
    public static final int BLANK_ROWS = 30;

    private static final BigDecimal ZERO = new BigDecimal("0.00");

    private AccountingRows() {
    }

    /**
     * 生成完整账页数据行。
     *
     * @param keys        列 key，顺序即导出列顺序
     * @param title       标题
     * @param infoRows    辅助信息行（可为空），长度需等于列数
     * @param headerRows  表头行，长度需等于列数
     * @param carry       上年结转行，长度需等于列数
     */
    public static List<JQuickRow> ledger(String[] keys, String title, List<String[]> infoRows,
                                         List<String[]> headerRows, Object[] carry) {
        List<JQuickRow> rows = new ArrayList<JQuickRow>();
        rows.add(row(keys, titleRow(title, keys.length)));
        for (String[] info : infoRows) {
            rows.add(row(keys, info));
        }
        for (String[] header : headerRows) {
            rows.add(row(keys, header));
        }
        rows.add(row(keys, carry));
        for (int i = 0; i < BLANK_ROWS; i++) {
            rows.add(row(keys, new Object[keys.length]));
        }
        return rows;
    }

    /**
     * 标题行：只有第一列有值，其余列留空，配合 RANGE A1:xx1 合并。
     */
    public static Object[] titleRow(String title, int columnCount) {
        Object[] values = new Object[columnCount];
        values[0] = title;
        return values;
    }

    /**
     * 按列 key 顺序装配一行，避免 HashMap 打乱列序。
     */
    public static JQuickRow row(String[] keys, Object[] values) {
        JQuickRow row = new OrderedRow();
        for (int i = 0; i < keys.length; i++) {
            row.put(keys[i], i < values.length ? values[i] : null);
        }
        return row;
    }

    /**
     * 快捷构造辅助信息行：按「列号, 文本」成对写入，其余列为 null。
     */
    public static String[] infoAt(int columnCount, Object... indexValuePairs) {
        String[] values = new String[columnCount];
        for (int i = 0; i + 1 < indexValuePairs.length; i += 2) {
            int idx = ((int[]) indexValuePairs[i])[0];
            values[idx] = String.valueOf(indexValuePairs[i + 1]);
        }
        return values;
    }

    /**
     * 空表头行（全部 null）。
     */
    public static String[] emptyHeader(int columnCount) {
        return new String[columnCount];
    }

    /**
     * 金额，统一两位小数。
     */
    public static BigDecimal money(String value) {
        return new BigDecimal(value).setScale(2, BigDecimal.ROUND_HALF_UP);
    }

    /**
     * 两位小数单价。
     */
    public static BigDecimal price(String value) {
        return new BigDecimal(value).setScale(2, BigDecimal.ROUND_HALF_UP);
    }

    public static BigDecimal zero() {
        return ZERO;
    }

    /**
     * 把「列号 → 值」的零散配置装配成定长数组。
     */
    public static Object[] cells(int columnCount, Object... indexValuePairs) {
        Object[] values = new Object[columnCount];
        for (int i = 0; i + 1 < indexValuePairs.length; i += 2) {
            values[(Integer) indexValuePairs[i]] = indexValuePairs[i + 1];
        }
        return values;
    }

    /**
     * 构造有序 Map，便于在测试里断言列顺序。
     */
    public static Map<String, Object> ordered() {
        return new LinkedHashMap<String, Object>();
    }
}
