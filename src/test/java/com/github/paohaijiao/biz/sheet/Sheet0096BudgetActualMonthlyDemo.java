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

public class Sheet0096BudgetActualMonthlyDemo {

    private static final String XML = "jquick/biz/sheet/0096_sheet_budget-actual-monthly.xml";

    @Test
    public void exportBudgetReport() throws Exception {
        List<JQuickRow> budgetRows = new ArrayList<>();
        budgetRows.add(budget("差旅费", 120000, 98000));
        budgetRows.add(budget("办公费", 80000, 92000));
        budgetRows.add(budget("市场推广", 200000, 180000));
        budgetRows.add(budget("培训费", 50000, 45000));
        budgetRows.add(total("合计"));

        List<JQuickRow> deptRows = new ArrayList<>();
        deptRows.add(dept("研发部", 180000, 160000));
        deptRows.add(dept("市场部", 150000, 165000));
        deptRows.add(dept("销售部", 120000, 108000));
        deptRows.add(total("合计"));

        byte[] budgetSheet = export("mintFresh", budgetRows, "exportBudget");
        byte[] deptSheet = export("oceanBlue", deptRows, "exportDeptSummary");

        File out = BizKit.outFile("sheet", "0096_sheet_budget-actual-monthly.xlsx");
        try (OutputStream os = new FileOutputStream(out)) {
            BizKit.mergeSheets(Arrays.asList(budgetSheet, deptSheet), os);
        }

        try (XSSFWorkbook wb = new XSSFWorkbook(new FileInputStream(out))) {
            Assert.assertEquals("应生成两个 Sheet", 2, wb.getNumberOfSheets());
            Sheet budget = wb.getSheet("预算执行");
            Sheet dept = wb.getSheet("部门汇总");
            Assert.assertNotNull(budget);
            Assert.assertNotNull(dept);

            FormulaEvaluator evaluator = wb.getCreationHelper().createFormulaEvaluator();
            Assert.assertEquals("B2-C2", budget.getRow(1).getCell(3).getCellFormula());
            Assert.assertEquals(22000.0, evaluator.evaluate(budget.getRow(1).getCell(3)).getNumberValue(), 0.0001);
            Assert.assertEquals("D2/B2", budget.getRow(1).getCell(4).getCellFormula());
            Assert.assertEquals("0.00%", budget.getRow(1).getCell(4).getCellStyle().getDataFormatString());
            Assert.assertEquals("C2/B2", dept.getRow(1).getCell(3).getCellFormula());
            Assert.assertTrue("合计行应加粗",
                    ((XSSFCellStyle) budget.getRow(5).getCell(0).getCellStyle()).getFont().getBold());
        }
    }

    @Test
    public void importBudgetReport() throws Exception {
        File src = BizKit.outFile("sheet", "0096_sheet_budget-actual-monthly.xlsx");
        if (!src.exists()) {
            exportBudgetReport();
        }
        File recalced = BizKit.recalc(src, BizKit.outFile("sheet", "0096_sheet_budget-actual-monthly-recalc.xlsx"));

        try (InputStream in = new FileInputStream(recalced)) {
            JQuickParseHandler parser = new JQuickExcelImportXmlParseFactory(in);
            JQuickFactory factory = new JQuickXmlFactory(parser, XML);
            Sheet0096BudgetActualMonthlyService service = factory.createApi(Sheet0096BudgetActualMonthlyService.class);
            Assert.assertEquals(5, service.importBudget("field", "value").size());
        }
        try (InputStream in = new FileInputStream(recalced)) {
            JQuickParseHandler parser = new JQuickExcelImportXmlParseFactory(in);
            JQuickFactory factory = new JQuickXmlFactory(parser, XML);
            Sheet0096BudgetActualMonthlyService service = factory.createApi(Sheet0096BudgetActualMonthlyService.class);
            Assert.assertEquals(4, service.importDeptSummary("field", "value").size());
        }
    }

    private byte[] export(String theme, List<JQuickRow> rows, String method) throws Exception {
        ByteArrayOutputStream os = new ByteArrayOutputStream();
        JQuickParseHandler parser = new JQuickExcelExportXmlParseFactory(theme, rows, os);
        JQuickFactory factory = new JQuickXmlFactory(parser, XML);
        Sheet0096BudgetActualMonthlyService service = factory.createApi(Sheet0096BudgetActualMonthlyService.class);
        if ("exportBudget".equals(method)) {
            service.exportBudget("field", "value");
        } else {
            service.exportDeptSummary("field", "value");
        }
        return os.toByteArray();
    }

    private static JQuickRow budget(String item, double budget, double actual) {
        JQuickRow row = new JQuickRow();
        row.put("a", item); row.put("b", budget); row.put("c", actual);
        row.put("d", null); row.put("e", null);
        return row;
    }

    private static JQuickRow dept(String dept, double budget, double actual) {
        JQuickRow row = new JQuickRow();
        row.put("a", dept); row.put("b", budget); row.put("c", actual); row.put("d", null);
        return row;
    }

    private static JQuickRow total(String label) {
        JQuickRow row = new JQuickRow();
        row.put("a", label); row.put("b", null); row.put("c", null);
        row.put("d", null); row.put("e", null);
        return row;
    }
}
