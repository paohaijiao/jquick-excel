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
package com.github.paohaijiao.biz.transform;

import com.github.paohaijiao.biz.BizKit;
import com.github.paohaijiao.statement.JQuickRow;
import com.github.paohaijiao.xml.ex.JQuickExcelExportXmlParseFactory;
import com.github.paohaijiao.xml.factory.JQuickFactory;
import com.github.paohaijiao.xml.factory.JQuickXmlFactory;
import com.github.paohaijiao.xml.handler.JQuickParseHandler;
import com.github.paohaijiao.xml.im.JQuickExcelImportXmlParseFactory;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.Assert;
import org.junit.Test;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;

public class Transform0103TrainingScoreGradeDemo {

    private static final String XML = "jquick/biz/transform/0103_transform_training-score-grade.xml";

    @Test
    public void exportTrainingScoreGrade() throws Exception {
        List<JQuickRow> rows = new ArrayList<>();
        rows.add(student("S2601", "张三丰", 95, "2005-09-01", "初级班"));
        rows.add(student("S2602", "李四", 82, "2005-09-01", "初级班"));
        rows.add(student("S2603", "王五", 58, "2005-09-02", "中级班"));
        rows.add(student("S2604", "赵六", 90, "2005-09-02", "中级班"));
        rows.add(student("S2605", "孙七", 76, "2005-09-03", "高级班"));

        File out = BizKit.outFile("transform", "0103_transform_training-score-grade.xlsx");
        try (OutputStream os = new FileOutputStream(out)) {
            JQuickParseHandler parser = new JQuickExcelExportXmlParseFactory("amber", rows, os);
            JQuickFactory factory = new JQuickXmlFactory(parser, XML);
            Transform0103TrainingScoreGradeService service = factory.createApi(Transform0103TrainingScoreGradeService.class);
            service.exportTrainingScoreGrade("field", "value");
        }

        try (XSSFWorkbook wb = new XSSFWorkbook(new FileInputStream(out))) {
            Sheet sheet = wb.getSheet("培训考核成绩");
            Row first = sheet.getRow(1);
            // 分数 -> 等级：95 -> A、82 -> B、58 -> D、90 -> A、76 -> C
            Assert.assertEquals("A", first.getCell(2).getStringCellValue());
            Assert.assertEquals("B", sheet.getRow(2).getCell(2).getStringCellValue());
            Assert.assertEquals("D", sheet.getRow(3).getCell(2).getStringCellValue());
            Assert.assertEquals("A", sheet.getRow(4).getCell(2).getStringCellValue());
            Assert.assertEquals("C", sheet.getRow(5).getCell(2).getStringCellValue());
            // 考核日期格式化
            Assert.assertEquals("yyyy-MM-dd", first.getCell(3).getCellStyle().getDataFormatString());

            System.out.println("培训考核成绩等级表导出: " + out.getAbsolutePath()
                    + "，共 " + sheet.getLastRowNum() + " 行数据");
        }
    }

    @Test
    public void importTrainingScoreGrade() throws Exception {
        File src = BizKit.outFile("transform", "0103_transform_training-score-grade.xlsx");
        if (!src.exists()) {
            exportTrainingScoreGrade();
        }
        try (InputStream in = new FileInputStream(src)) {
            JQuickParseHandler parser = new JQuickExcelImportXmlParseFactory(in);
            JQuickFactory factory = new JQuickXmlFactory(parser, XML);
            Transform0103TrainingScoreGradeService service = factory.createApi(Transform0103TrainingScoreGradeService.class);
            List<JQuickRow> rows = service.importTrainingScoreGrade("field", "value");

            System.out.println("培训考核成绩等级表导入解析: " + rows.size() + " 行");
            for (JQuickRow r : rows) {
                System.out.println("    学号=" + r.get("studentNo") + ", 姓名=" + r.get("studentName")
                        + ", 等级=" + r.get("gradeLevel") + ", 考核日期=" + r.get("examDate") + ", 班级=" + r.get("className"));
            }
            Assert.assertEquals(5, rows.size());
            Assert.assertEquals("A", rows.get(0).get("gradeLevel"));
            Assert.assertEquals("初级班", rows.get(0).get("className"));
        }
    }

    private static JQuickRow student(String no, String name, int score, String examDate, String className) throws Exception {
        JQuickRow row = new JQuickRow();
        row.put("a", no);
        row.put("b", name);
        row.put("c", score);
        row.put("d", new SimpleDateFormat("yyyy-MM-dd").parse(examDate));
        row.put("e", className);
        return row;
    }
}
