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
* 租入固定资产备查簿 套打账页。
* 标题跨列合并红色加粗、辅助信息行下划线、分层表头合并、细绿色网格、
* 金额两位小数、上年结转 + 30 行空白登账行、显式行高与列宽。
*/
public class JQuickReference009Test {

    /** XML 模板：版式、样式、合并、数字格式全部由它定义。 */
    private static final String XML = "jquick/biz/accounting/0009_accounting_reference.xml";
    /** 导出文件与 XML 同名。 */
    private static final String OUT = "D:/test/accounting/0009_accounting_reference.xlsx";
    private static final String THEME = "pearl";

    @Test
    public void exportLedger() throws Exception {
        List<JQuickRow> rows;
        String[] keys = {"c0", "c1", "c2", "c3", "c4", "c5", "c6", "c7", "c8"};
        List<String[]> infoRows = new ArrayList<String[]>();
        List<String[]> headerRows = new ArrayList<String[]>();
        headerRows.add(new String[]{"日期", "合同号", "资产名称", "规格", "出租方", "租期", "租金", "归还日期", "备注"});
        rows = AccountingRows.ledger(keys, "租入固定资产备查簿", infoRows, headerRows,
                AccountingRows.cells(9, 0, "2025-01-01", 1, "HT-2025-001", 2, "叉车", 3, "上年结转", 4, "华越物流", 5, "36 个月", 6, AccountingRows.money("1000.00")));
        File file = new File(OUT);
        File dir = file.getParentFile();
        if (dir != null && !dir.exists()) {
            dir.mkdirs();
        }
        try (OutputStream os = new FileOutputStream(file)) {
            JQuickParseHandler parser =
                    new JQuickExcelExportXmlParseFactory(THEME, rows, os);
            JQuickFactory factory = new JQuickXmlFactory(parser, XML);
            JQuickReference009Service service = factory.createApi(JQuickReference009Service.class);
            service.exportJQuickReference009Service();
        }
        Assert.assertTrue("导出文件应有内容", file.length() > 0);
    }
}
