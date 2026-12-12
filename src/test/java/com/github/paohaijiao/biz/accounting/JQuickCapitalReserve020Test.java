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
* 资本公积明细账 套打账页。
* 标题跨列合并红色加粗、辅助信息行下划线、分层表头合并、细绿色网格、
* 金额两位小数、上年结转 + 30 行空白登账行、显式行高与列宽。
*/
public class JQuickCapitalReserve020Test {

    /** XML 模板：版式、样式、合并、数字格式全部由它定义。 */
    private static final String XML = "jquick/biz/accounting/0020_accounting_capital-reserve.xml";
    /** 导出文件与 XML 同名。 */
    private static final String OUT = "D:/test/accounting/0020_accounting_capital-reserve.xlsx";
    private static final String THEME = "indigo";

    @Test
    public void exportLedger() throws Exception {
        List<JQuickRow> rows;
        String[] keys = {"c0", "c1", "c2", "c3", "c4", "c5", "c6", "c7"};
        List<String[]> infoRows = new ArrayList<String[]>();
        List<String[]> headerRows = new ArrayList<String[]>();
        headerRows.add(new String[]{"月", "日", "凭证号", "摘要", "来源", "增加", "减少", "余额"});
        rows = AccountingRows.ledger(keys, "资本公积明细账", infoRows, headerRows,
                AccountingRows.cells(8, 0, "12", 1, "31", 2, "记-001", 3, "上年结转", 5, AccountingRows.money("1000.00"), 6, AccountingRows.money("1000.00"), 7, AccountingRows.money("1000.00")));
        File file = new File(OUT);
        File dir = file.getParentFile();
        if (dir != null && !dir.exists()) {
            dir.mkdirs();
        }
        try (OutputStream os = new FileOutputStream(file)) {
            JQuickParseHandler parser =
                    new JQuickExcelExportXmlParseFactory(THEME, rows, os);
            JQuickFactory factory = new JQuickXmlFactory(parser, XML);
            JQuickCapitalReserve020Service service = factory.createApi(JQuickCapitalReserve020Service.class);
            service.exportJQuickCapitalReserve020Service();
        }
        Assert.assertTrue("导出文件应有内容", file.length() > 0);
    }
}
