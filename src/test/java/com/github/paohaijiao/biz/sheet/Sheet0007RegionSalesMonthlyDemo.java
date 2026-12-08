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
package com.github.paohaijiao.biz.sheet;

import com.github.paohaijiao.biz.BizKit;
import com.github.paohaijiao.statement.JQuickRow;
import com.github.paohaijiao.xml.ex.JQuickExcelExportXmlParseFactory;
import com.github.paohaijiao.xml.factory.JQuickFactory;
import com.github.paohaijiao.xml.factory.JQuickXmlFactory;
import com.github.paohaijiao.xml.handler.JQuickParseHandler;
import com.github.paohaijiao.xml.im.JQuickExcelImportXmlParseFactory;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.Assert;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Sheet0007RegionSalesMonthlyDemo {

    private static final String XML = "jquick/biz/sheet/0007_sheet_region-sales-monthly.xml";

    @Test
    public void exportRegionReport() throws Exception {
        List<JQuickRow> detailRows = new ArrayList<>();
        detailRows.add(detail("华东", "上海", 320000, 280000));
        detailRows.add(detail("华东", "杭州", 180000, 150000));
        detailRows.add(detail("华南", "深圳", 260000, 200000));
        detailRows.add(detail("华北", "北京", 210000, 190000));
        detailRows.add(total("合计"));

        List<JQuickRow> summaryRows = new ArrayList<>();
        summaryRows.add(summary("华东", 500000, 430000));
        summaryRows.add(summary("华南", 260000, 200000));
        summaryRows.add(summary("华北", 210000, 190000));
        summaryRows.add(total("合计"));

        byte[] detailSheet = export("mintFresh", detailRows, "exportRegionDetail");
        byte[] summarySheet = export("oceanBlue", summaryRows, "exportRegionSummary");

        File out = BizKit.outFile("sheet", "0007_sheet_region-sales-monthly.xlsx");
        try (OutputStream os = new FileOutputStream(out)) {
            BizKit.mergeSheets(Arrays.asList(detailSheet, summarySheet), os);
        }

        try (XSSFWorkbook wb = new XSSFWorkbook(new FileInputStream(out))) {
            Assert.assertEquals("应生成两个 Sheet", 2, wb.getNumberOfSheets());
            Sheet detail = wb.getSheet("区域明细");
            Sheet summary = wb.getSheet("区域汇总");
            Assert.assertNotNull(detail);
            Assert.assertNotNull(summary);

            FormulaEvaluator evaluator = wb.getCreationHelper().createFormulaEvaluator();
            Assert.assertEquals("C2-D2", detail.getRow(1).getCell(4).getCellFormula());
            Assert.assertEquals(40000.0, evaluator.evaluate(detail.getRow(1).getCell(4)).getNumberValue(), 0.0001);
            Assert.assertEquals("C2/B2", summary.getRow(1).getCell(3).getCellFormula());
            Assert.assertEquals(0.86, evaluator.evaluate(summary.getRow(1).getCell(3)).getNumberValue(), 0.0001);
            Assert.assertEquals("0.00%", summary.getRow(1).getCell(3).getCellStyle().getDataFormatString());
            Assert.assertTrue("合计行应加粗",
                    ((XSSFCellStyle) summary.getRow(4).getCell(0).getCellStyle()).getFont().getBold());
        }
    }

    @Test
    public void importRegionReport() throws Exception {
        File src = BizKit.outFile("sheet", "0007_sheet_region-sales-monthly.xlsx");
        if (!src.exists()) {
            exportRegionReport();
        }
        File recalced = BizKit.recalc(src, BizKit.outFile("sheet", "0007_sheet_region-sales-monthly-recalc.xlsx"));

        try (InputStream in = new FileInputStream(recalced)) {
            JQuickParseHandler parser = new JQuickExcelImportXmlParseFactory(in);
            JQuickFactory factory = new JQuickXmlFactory(parser, XML);
            Sheet0007RegionSalesMonthlyService service = factory.createApi(Sheet0007RegionSalesMonthlyService.class);
            List<JQuickRow> rows = service.importRegionDetail("field", "value");
            Assert.assertEquals("4 条区域明细 + 1 行合计", 5, rows.size());
        }

        try (InputStream in = new FileInputStream(recalced)) {
            JQuickParseHandler parser = new JQuickExcelImportXmlParseFactory(in);
            JQuickFactory factory = new JQuickXmlFactory(parser, XML);
            Sheet0007RegionSalesMonthlyService service = factory.createApi(Sheet0007RegionSalesMonthlyService.class);
            List<JQuickRow> rows = service.importRegionSummary("field", "value");
            Assert.assertEquals("3 条区域汇总 + 1 行合计", 4, rows.size());
        }
    }

    private byte[] export(String theme, List<JQuickRow> rows, String method) throws Exception {
        ByteArrayOutputStream os = new ByteArrayOutputStream();
        JQuickParseHandler parser = new JQuickExcelExportXmlParseFactory(theme, rows, os);
        JQuickFactory factory = new JQuickXmlFactory(parser, XML);
        Sheet0007RegionSalesMonthlyService service = factory.createApi(Sheet0007RegionSalesMonthlyService.class);
        if ("exportRegionDetail".equals(method)) {
            service.exportRegionDetail("field", "value");
        } else {
            service.exportRegionSummary("field", "value");
        }
        return os.toByteArray();
    }

    private static JQuickRow detail(String region, String city, double sales, double received) {
        JQuickRow row = new JQuickRow();
        row.put("a", region);
        row.put("b", city);
        row.put("c", sales);
        row.put("d", received);
        row.put("e", null);
        return row;
    }

    private static JQuickRow summary(String region, double sales, double received) {
        JQuickRow row = new JQuickRow();
        row.put("a", region);
        row.put("b", sales);
        row.put("c", received);
        row.put("d", null);
        return row;
    }

    private static JQuickRow total(String label) {
        JQuickRow row = new JQuickRow();
        row.put("a", label);
        row.put("b", null);
        row.put("c", null);
        row.put("d", null);
        row.put("e", null);
        return row;
    }
}
