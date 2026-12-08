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
import org.apache.poi.ss.usermodel.IndexedColors;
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

public class Sheet0100SalesPerformanceRankingDemo {

    private static final String XML = "jquick/biz/sheet/0100_sheet_sales-performance-ranking.xml";

    @Test
    public void exportRankingReport() throws Exception {
        List<JQuickRow> detailRows = new ArrayList<>();
        detailRows.add(detail("华东", "张三", 300000, 330000));
        detailRows.add(detail("华东", "李四", 250000, 220000));
        detailRows.add(detail("华南", "王五", 280000, 290000));
        detailRows.add(detail("华北", "赵六", 200000, 160000));
        detailRows.add(total("合计"));

        List<JQuickRow> rankingRows = new ArrayList<>();
        rankingRows.add(ranking("华东", 550000, 550000));
        rankingRows.add(ranking("华南", 280000, 290000));
        rankingRows.add(ranking("华北", 200000, 160000));
        rankingRows.add(total("合计"));

        byte[] detailSheet = export("mintFresh", detailRows, "exportPerformanceDetail");
        byte[] rankingSheet = export("oceanBlue", rankingRows, "exportTeamRanking");

        File out = BizKit.outFile("sheet", "0100_sheet_sales-performance-ranking.xlsx");
        try (OutputStream os = new FileOutputStream(out)) {
            BizKit.mergeSheets(Arrays.asList(detailSheet, rankingSheet), os);
        }

        try (XSSFWorkbook wb = new XSSFWorkbook(new FileInputStream(out))) {
            Assert.assertEquals("应生成两个 Sheet", 2, wb.getNumberOfSheets());
            Sheet detail = wb.getSheet("业绩明细");
            Sheet ranking = wb.getSheet("团队排行");
            Assert.assertNotNull(detail);
            Assert.assertNotNull(ranking);

            FormulaEvaluator evaluator = wb.getCreationHelper().createFormulaEvaluator();
            Assert.assertEquals("D2/C2", detail.getRow(1).getCell(4).getCellFormula());
            Assert.assertEquals(1.1, evaluator.evaluate(detail.getRow(1).getCell(4)).getNumberValue(), 0.0001);
            Assert.assertEquals("0.00%", detail.getRow(1).getCell(4).getCellStyle().getDataFormatString());
            Assert.assertEquals("C2/B2", ranking.getRow(1).getCell(3).getCellFormula());
            Assert.assertEquals("完成率最低的华北应标红", (int) IndexedColors.RED.getIndex(),
                    (int) ((XSSFCellStyle) ranking.getRow(3).getCell(3).getCellStyle()).getFont().getColor());
            Assert.assertTrue("合计行应加粗",
                    ((XSSFCellStyle) ranking.getRow(4).getCell(0).getCellStyle()).getFont().getBold());
        }
    }

    @Test
    public void importRankingReport() throws Exception {
        File src = BizKit.outFile("sheet", "0100_sheet_sales-performance-ranking.xlsx");
        if (!src.exists()) {
            exportRankingReport();
        }
        File recalced = BizKit.recalc(src, BizKit.outFile("sheet", "0100_sheet_sales-performance-ranking-recalc.xlsx"));

        try (InputStream in = new FileInputStream(recalced)) {
            JQuickParseHandler parser = new JQuickExcelImportXmlParseFactory(in);
            JQuickFactory factory = new JQuickXmlFactory(parser, XML);
            Sheet0100SalesPerformanceRankingService service = factory.createApi(Sheet0100SalesPerformanceRankingService.class);
            Assert.assertEquals(5, service.importPerformanceDetail("field", "value").size());
        }
        try (InputStream in = new FileInputStream(recalced)) {
            JQuickParseHandler parser = new JQuickExcelImportXmlParseFactory(in);
            JQuickFactory factory = new JQuickXmlFactory(parser, XML);
            Sheet0100SalesPerformanceRankingService service = factory.createApi(Sheet0100SalesPerformanceRankingService.class);
            Assert.assertEquals(4, service.importTeamRanking("field", "value").size());
        }
    }

    private byte[] export(String theme, List<JQuickRow> rows, String method) throws Exception {
        ByteArrayOutputStream os = new ByteArrayOutputStream();
        JQuickParseHandler parser = new JQuickExcelExportXmlParseFactory(theme, rows, os);
        JQuickFactory factory = new JQuickXmlFactory(parser, XML);
        Sheet0100SalesPerformanceRankingService service = factory.createApi(Sheet0100SalesPerformanceRankingService.class);
        if ("exportPerformanceDetail".equals(method)) {
            service.exportPerformanceDetail("field", "value");
        } else {
            service.exportTeamRanking("field", "value");
        }
        return os.toByteArray();
    }

    private static JQuickRow detail(String team, String seller, double target, double actual) {
        JQuickRow row = new JQuickRow();
        row.put("a", team); row.put("b", seller); row.put("c", target);
        row.put("d", actual); row.put("e", null);
        return row;
    }

    private static JQuickRow ranking(String team, double target, double actual) {
        JQuickRow row = new JQuickRow();
        row.put("a", team); row.put("b", target); row.put("c", actual); row.put("d", null);
        return row;
    }

    private static JQuickRow total(String label) {
        JQuickRow row = new JQuickRow();
        row.put("a", label); row.put("b", null); row.put("c", null);
        row.put("d", null); row.put("e", null);
        return row;
    }
}
