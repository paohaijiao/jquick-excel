package com.github.paohaijiao.biz.accounting;

import com.github.paohaijiao.statement.JQuickRow;
import com.github.paohaijiao.xml.ex.JQuickExcelExportXmlParseFactory;
import com.github.paohaijiao.xml.factory.JQuickFactory;
import com.github.paohaijiao.xml.factory.JQuickXmlFactory;
import com.github.paohaijiao.xml.handler.JQuickParseHandler;
import org.junit.Assert;
import org.junit.Test;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/**
* 原材料明细账 套打账页。
* 标题跨列合并红色加粗、辅助信息行下划线、分层表头合并、细绿色网格、
* 金额两位小数、上年结转 + 30 行空白登账行、显式行高与列宽。
*/
public class JQuickQuantityAmount003Test {

    /** XML 模板：版式、样式、合并、数字格式全部由它定义。 */
    private static final String XML = "jquick/biz/accounting/0003_accounting_quantity-amount.xml";
    /** 导出文件与 XML 同名。 */
    private static final String OUT = "D:/test/accounting/0003_accounting_quantity-amount.xlsx";
    private static final String THEME = "tropicalTeal";

    @Test
    public void exportLedger() throws Exception {
        List<JQuickRow> rows;
        String[] keys = {"c0", "c1", "c2", "c3", "c4", "c5", "c6", "c7", "c8", "c9", "c10", "c11", "c12"};
        List<String[]> infoRows = new ArrayList<String[]>();
        infoRows.add(AccountingRows.infoAt(13, new int[]{0}, "最高存量", new int[]{1}, "500", new int[]{2}, "最低存量", new int[]{3}, "50", new int[]{8}, "编号", new int[]{9}, "CL-001", new int[]{10}, "规格", new int[]{11}, "Φ10", new int[]{12}, "单位"));
        infoRows.add(AccountingRows.infoAt(13, new int[]{0}, "名称", new int[]{1}, "螺纹钢"));
        List<String[]> headerRows = new ArrayList<String[]>();
        headerRows.add(new String[]{"月", "日", "凭证号", "摘要", "数量", "单价", "金额", "数量", "单价", "金额", "数量", "单价", "金额"});
        rows = AccountingRows.ledger(keys, "原材料明细账", infoRows, headerRows,
                AccountingRows.cells(13, 0, "12", 1, "31", 2, "记-001", 3, "上年结转", 4, 100, 5, AccountingRows.price("12.50"), 6, AccountingRows.money("1000.00"), 7, 100, 8, AccountingRows.price("12.50"), 9, AccountingRows.money("1000.00"), 10, 100, 11, AccountingRows.price("12.50"), 12, AccountingRows.money("1000.00")));
        File file = new File(OUT);
        File dir = file.getParentFile();
        if (dir != null && !dir.exists()) {
            dir.mkdirs();
        }
        try (OutputStream os = new FileOutputStream(file)) {
            JQuickParseHandler parser =
                    new JQuickExcelExportXmlParseFactory(THEME, rows, os);
            JQuickFactory factory = new JQuickXmlFactory(parser, XML);
            JQuickQuantityAmount003Service service = factory.createApi(JQuickQuantityAmount003Service.class);
            service.exportJQuickQuantityAmount003Service();
        }
        Assert.assertTrue("导出文件应有内容", file.length() > 0);
    }
}
