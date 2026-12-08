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

public class Sheet0002BusinessAnalysisMonthlyDemo {

    private static final String XML = "jquick/biz/sheet/0002_sheet_business-analysis-monthly.xml";

    @Test
    public void exportMonthlyReport() throws Exception {
        List<JQuickRow> revenueRows = new ArrayList<>();
        revenueRows.add(revenue("1月", "无线鼠标", 250000, 150000));
        revenueRows.add(revenue("2月", "机械键盘", 280000, 160000));
        revenueRows.add(revenue("3月", "显示器", 320000, 210000));
        revenueRows.add(revenue("4月", "笔记本支架", 180000, 110000));
        revenueRows.add(total("合计"));

        List<JQuickRow> costRows = new ArrayList<>();
        costRows.add(cost("研发部", 12000, 8000, 180000));
        costRows.add(cost("市场部", 25000, 15000, 120000));
        costRows.add(cost("销售部", 30000, 12000, 150000));
        costRows.add(cost("财务部", 5000, 6000, 90000));
        costRows.add(total("合计"));

        byte[] revenueSheet = export("mintFresh", revenueRows, "exportRevenue");
        byte[] costSheet = export("oceanBlue", costRows, "exportCost");

        File out = BizKit.outFile("sheet", "0002_sheet_business-analysis-monthly.xlsx");
        try (OutputStream os = new FileOutputStream(out)) {
            BizKit.mergeSheets(Arrays.asList(revenueSheet, costSheet), os);
        }

        try (XSSFWorkbook wb = new XSSFWorkbook(new FileInputStream(out))) {
            Assert.assertEquals("应生成两个 Sheet", 2, wb.getNumberOfSheets());
            Sheet revenue = wb.getSheet("销售收入");
            Sheet cost = wb.getSheet("费用明细");
            Assert.assertNotNull(revenue);
            Assert.assertNotNull(cost);

            FormulaEvaluator evaluator = wb.getCreationHelper().createFormulaEvaluator();
            Assert.assertEquals("C2-D2", revenue.getRow(1).getCell(4).getCellFormula());
            Assert.assertEquals(100000.0, evaluator.evaluate(revenue.getRow(1).getCell(4)).getNumberValue(), 0.0001);
            Assert.assertEquals("SUM(C2:C5)", revenue.getRow(5).getCell(2).getCellFormula());
            Assert.assertEquals("B2+C2+D2", cost.getRow(1).getCell(4).getCellFormula());
            Assert.assertEquals("SUM(B2:B5)", cost.getRow(5).getCell(1).getCellFormula());
            Assert.assertTrue("合计行应加粗",
                    ((XSSFCellStyle) revenue.getRow(5).getCell(0).getCellStyle()).getFont().getBold());
        }
    }

    @Test
    public void importMonthlyReport() throws Exception {
        File src = BizKit.outFile("sheet", "0002_sheet_business-analysis-monthly.xlsx");
        if (!src.exists()) {
            exportMonthlyReport();
        }
        File recalced = BizKit.recalc(src, BizKit.outFile("sheet", "0002_sheet_business-analysis-monthly-recalc.xlsx"));

        try (InputStream in = new FileInputStream(recalced)) {
            JQuickParseHandler parser = new JQuickExcelImportXmlParseFactory(in);
            JQuickFactory factory = new JQuickXmlFactory(parser, XML);
            Sheet0002BusinessAnalysisMonthlyService service = factory.createApi(Sheet0002BusinessAnalysisMonthlyService.class);
            List<JQuickRow> rows = service.importRevenue("field", "value");
            Assert.assertEquals("4 条销售明细 + 1 行合计", 5, rows.size());
        }

        try (InputStream in = new FileInputStream(recalced)) {
            JQuickParseHandler parser = new JQuickExcelImportXmlParseFactory(in);
            JQuickFactory factory = new JQuickXmlFactory(parser, XML);
            Sheet0002BusinessAnalysisMonthlyService service = factory.createApi(Sheet0002BusinessAnalysisMonthlyService.class);
            List<JQuickRow> rows = service.importCost("field", "value");
            Assert.assertEquals("4 条费用明细 + 1 行合计", 5, rows.size());
        }
    }

    private byte[] export(String theme, List<JQuickRow> rows, String method) throws Exception {
        ByteArrayOutputStream os = new ByteArrayOutputStream();
        JQuickParseHandler parser = new JQuickExcelExportXmlParseFactory(theme, rows, os);
        JQuickFactory factory = new JQuickXmlFactory(parser, XML);
        Sheet0002BusinessAnalysisMonthlyService service = factory.createApi(Sheet0002BusinessAnalysisMonthlyService.class);
        if ("exportRevenue".equals(method)) {
            service.exportRevenue("field", "value");
        } else {
            service.exportCost("field", "value");
        }
        return os.toByteArray();
    }

    private static JQuickRow revenue(String month, String product, double amount, double cost) {
        JQuickRow row = new JQuickRow();
        row.put("a", month);
        row.put("b", product);
        row.put("c", amount);
        row.put("d", cost);
        row.put("e", null);
        return row;
    }

    private static JQuickRow cost(String dept, double travel, double office, double labor) {
        JQuickRow row = new JQuickRow();
        row.put("a", dept);
        row.put("b", travel);
        row.put("c", office);
        row.put("d", labor);
        row.put("e", null);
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
