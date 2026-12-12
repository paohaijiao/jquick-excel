/*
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
 * Copyright (c) [2025-2099] Martin (goudingcheng@gmail.com)
 */
package com.github.paohaijiao.util;

import com.github.paohaijiao.enums.JMergeValueType;
import com.github.paohaijiao.exception.JAssert;
import com.github.paohaijiao.param.JContext;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.stream.Collectors;

/**
 * packageName com.github.paohaijiao.util
 *
 * @author Martin
 * @version 1.0.0
 * @className JMergeUtil
 * @date 2025/7/4
 * @description
 */
public class JMergeUtil {
    private JContext context;

    private Sheet sheet;
    private Workbook workbook;

    public JMergeUtil(Workbook workbook, Sheet sheet, JContext context) {
        this.workbook = workbook;
        this.sheet = sheet;
        this.context = context;
    }

    public List<Object> flapTheList(List<List<Object>> data) {
        if (null == data || data.isEmpty()) {
            return new ArrayList<>();
        }
        List<Object> result = new ArrayList<>();
        data.forEach(e -> {
            result.addAll(e);
        });
        return result;
    }

    public boolean filterDouble(Object obj) {
        if (null == obj || !(obj instanceof Number)) {
            return false;
        } else {
            return true;
        }

    }

    public Object buildResult(JMergeValueType type, List<List<Object>> data) {
        List<Object> list = flapTheList(data);
        if (null == list || list.isEmpty()) {
            return null;
        }
        if (JMergeValueType.MERGE_WITH_FIRST.getCode().equals(type.getCode())) {
            return list.get(0);
        }
        if (JMergeValueType.MERGE_WITH_LAST.getCode().equals(type.getCode())) {
            return list.get(list.size() - 1);
        }
        if (JMergeValueType.MERGE_WITH_CONCAT.getCode().equals(type.getCode())) {
            return list.stream().filter(e -> filterDouble(e)).map(String::valueOf).collect(Collectors.joining(","));
        }

        if (JMergeValueType.MERGE_WITH_MAX.getCode().equals(type.getCode())) {
            OptionalDouble d = list.stream().filter(e -> filterDouble(e)).mapToDouble(e -> Double.valueOf(e.toString())).max();
            return d.isPresent() ? d.getAsDouble() : 0d;
        }
        if (JMergeValueType.MERGE_WITH_MIN.getCode().equals(type.getCode())) {
            OptionalDouble d = list.stream().filter(e -> filterDouble(e)).mapToDouble(e -> Double.valueOf(e.toString())).min();
            return d.isPresent() ? d.getAsDouble() : 0d;
        }
        if (JMergeValueType.MERGE_WITH_AVG.getCode().equals(type.getCode())) {
            OptionalDouble d = list.stream().filter(e -> filterDouble(e)).mapToDouble(e -> Double.valueOf(e.toString())).average();
            return d.isPresent() ? d.getAsDouble() : 0d;
        }
        if (JMergeValueType.MERGE_WITH_COUNT.getCode().equals(type.getCode())) {
            Long d = list.stream().filter(e -> filterDouble(e)).mapToDouble(e -> Double.valueOf(e.toString())).count();
            return d;
        }
        if (JMergeValueType.MERGE_WITH_SUM.getCode().equals(type.getCode())) {
            double d = list.stream().filter(e -> filterDouble(e)).mapToDouble(e -> Double.valueOf(e.toString())).sum();
            return d;
        }
        if (JMergeValueType.MERGE_WITH_VALUE.getCode().equals(type.getCode())) {
            if (context != null && context.get("value") != null) {
                return context.get("value");
            } else {
                return "";
            }
        }
        return null;
    }


    public void setMergedRegionValue(int firstRow, int lastRow, int firstCol, int lastCol, JMergeValueType mergeType) {
        JAssert.notNull(mergeType, "invalid mergeType ");
        CellRangeAddress mergedRegion = new CellRangeAddress(firstRow, lastRow, firstCol, lastCol);
        // 必须先取值再合并：addMergedRegion 会把区域内除左上角以外的单元格统一置为 BLANK，
        // 合并后再读会丢掉数据（文本变成空串，数字变成 ""），导致数字被写成字符串而丢失 0.00 格式。
        List<List<Object>> list = getRangeValues(sheet, mergedRegion);
        sheet.addMergedRegion(mergedRegion);
        Row row = sheet.getRow(firstRow);
        if (row == null) {
            row = sheet.createRow(firstRow);
        }
        Object object = buildResult(mergeType, list);
        Cell cell = row.getCell(firstCol, Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);
        // 只对「有值」的结果写回：null 保持单元格原样（BLANK），避免把空单元格写成空字符串，
        // 进而污染数值列的单元格类型（空串会让 0.00 之类的数字格式失去意义）。
        if (object instanceof Number) {
            cell.setCellValue(((Number) object).doubleValue());
        } else if (object instanceof Boolean) {
            cell.setCellValue((Boolean) object);
        } else if (object != null && !(object instanceof String && ((String) object).isEmpty())) {
            cell.setCellValue(object.toString());
        }
        // 保留单元格原有样式（加粗/填充/边框等），仅叠加合并区首格所需的居中，避免合并冲掉模板里已声明的样式
        CellStyle mergedStyle = JCellStyleCache.cloneStyle(workbook, cell.getCellStyle());
        mergedStyle.setAlignment(HorizontalAlignment.CENTER);
        mergedStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        cell.setCellStyle(mergedStyle);
    }

    public List<List<Object>> getRangeValues(Sheet sheet, CellRangeAddress range) {
        List<List<Object>> data = new ArrayList<>();
        for (int rowNum = range.getFirstRow(); rowNum <= range.getLastRow(); rowNum++) {
            Row row = sheet.getRow(rowNum);
            List<Object> rowData = new ArrayList<>();
            for (int colNum = range.getFirstColumn(); colNum <= range.getLastColumn(); colNum++) {
                Object value = row == null ? null : getCellValue(row.getCell(colNum));
                rowData.add(value);
            }
            data.add(rowData);
        }
        return data;
    }

    /**
     * only support the( number or string)
     *
     * @param cell
     * @return
     */
    public Object getCellValue(Cell cell) {
        if (cell == null) {
            return null;
        }
        switch (cell.getCellType()) {
            case NUMERIC:
                return cell.getNumericCellValue();
            case STRING:
                return cell.getStringCellValue();
            case FORMULA:
                return cell.getCellFormula();
            case BOOLEAN:
                return cell.getBooleanCellValue();
            case BLANK:
                return "";
            default:
                return null;
        }
    }
}
