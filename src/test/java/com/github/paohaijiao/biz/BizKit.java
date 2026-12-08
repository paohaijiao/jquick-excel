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
package com.github.paohaijiao.biz;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.List;

public final class BizKit {

    /** Excel 产物目录。 */
    public static final File OUT_DIR = new File("D:" + File.separator + "test" + File.separator + "excel" + File.separator + "biz");

    static {
        if (!OUT_DIR.exists()) {
            OUT_DIR.mkdirs();
        }
    }

    private BizKit() {
    }

    /**
     * 按技术分类返回产物文件，并自动创建技术子目录。
     *
     * <p>产物按技术分类落入对应子目录，
     * 例如 {@code outFile("transform", "0001_transform_demo.xlsx")}
     * 对应 {@code D:\test\excel\biz\transform\0001_transform_demo.xlsx}。
     *
     * @param tech 技术分类（同时作为子目录名，如 transform/formulas/merge/style/graph/footer/validation）
     * @param name 文件名（含扩展名）
     * @return 产物文件
     */
    public static File outFile(String tech, String name) {
        File dir = new File(OUT_DIR, tech);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return new File(dir, name);
    }

    /**
     * 用 POI 公式求值器重算工作簿内的全部公式并另存。
     *
     * <p>POI 写出公式时不会附带计算结果，直接回读公式单元格缓存值为空；
     * 导入前先重算并另存，可让导入侧读到公式的真实计算结果。
     *
     * @param src 源 Excel（含公式）
     * @param dst 重算后的目标 Excel
     * @return 目标 Excel（即 {@code dst}）
     */
    public static File recalc(File src, File dst) throws Exception {
        try (XSSFWorkbook wb = new XSSFWorkbook(new FileInputStream(src))) {
            wb.getCreationHelper().createFormulaEvaluator().evaluateAll();
            try (OutputStream os = new FileOutputStream(dst)) {
                wb.write(os);
            }
        }
        return dst;
    }

    /**
     * 把多份 xlsx 中的 Sheet 合并到一个工作簿。
     *
     * <p>框架单次导出只创建一个 Sheet。多 Sheet 报表先由各 XML 模板分别导出，
     * 再通过本方法在框架外做 POI 后处理，保留各 Sheet 的公式、样式与合并区域。
     *
     * @param sources 各 Sheet 单独导出的 xlsx 字节
     * @param os      合并后的输出流
     */
    public static void mergeSheets(List<byte[]> sources, OutputStream os) throws Exception {
        try (XSSFWorkbook target = new XSSFWorkbook()) {
            for (byte[] bytes : sources) {
                try (XSSFWorkbook src = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
                    for (int i = 0; i < src.getNumberOfSheets(); i++) {
                        XSSFSheet srcSheet = src.getSheetAt(i);
                        XSSFSheet dstSheet = target.createSheet(src.getSheetName(i));
                        for (Row row : srcSheet) {
                            XSSFRow dstRow = dstSheet.createRow(row.getRowNum());
                            for (Cell cell : row) {
                                XSSFCell dstCell = dstRow.createCell(cell.getColumnIndex());
                                switch (cell.getCellType()) {
                                    case FORMULA:
                                        dstCell.setCellFormula(cell.getCellFormula());
                                        break;
                                    case NUMERIC:
                                        dstCell.setCellValue(cell.getNumericCellValue());
                                        break;
                                    case STRING:
                                        dstCell.setCellValue(cell.getStringCellValue());
                                        break;
                                    case BOOLEAN:
                                        dstCell.setCellValue(cell.getBooleanCellValue());
                                        break;
                                    default:
                                        break;
                                }
                                XSSFCellStyle style = target.createCellStyle();
                                style.cloneStyleFrom(cell.getCellStyle());
                                dstCell.setCellStyle(style);
                            }
                        }
                        for (CellRangeAddress region : srcSheet.getMergedRegions()) {
                            dstSheet.addMergedRegion(region);
                        }
                        for (int c = 0; c < srcSheet.getRow(0).getPhysicalNumberOfCells(); c++) {
                            dstSheet.setColumnWidth(c, srcSheet.getColumnWidth(c));
                        }
                    }
                }
            }
            target.write(os);
        }
    }
}
