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
* 银行存款日记账 套打账页。
* 标题跨列合并红色加粗、辅助信息行下划线、分层表头合并、细绿色网格、
* 金额两位小数、上年结转 + 30 行空白登账行、显式行高与列宽。
*/
public class JQuickBankJournal007Test {

    /** XML 模板：版式、样式、合并、数字格式全部由它定义。 */
    private static final String XML = "jquick/biz/accounting/0007_accounting_bank-journal.xml";
    /** 导出文件与 XML 同名。 */
    private static final String OUT = "D:/test/accounting/0007_accounting_bank-journal.xlsx";
    private static final String THEME = "minimalistGrey";

    @Test
    public void exportLedger() throws Exception {
        List<JQuickRow> rows;
        String[] keys = {"c0", "c1", "c2", "c3", "c4", "c5", "c6", "c7", "c8"};
        List<String[]> infoRows = new ArrayList<String[]>();
        infoRows.add(AccountingRows.infoAt(9, new int[]{0}, "开户行", new int[]{1}, "工商银行城西支行", new int[]{4}, "账号", new int[]{5}, "6222 0001 2345"));
        List<String[]> headerRows = new ArrayList<String[]>();
        headerRows.add(new String[]{"月", "日", "凭证号", "摘要", "结算方式", "票号", "借方", "贷方", "余额"});
        rows = AccountingRows.ledger(keys, "银行存款日记账", infoRows, headerRows,
                AccountingRows.cells(9, 0, "12", 1, "31", 2, "记-001", 3, "上年结转", 8, AccountingRows.money("1000.00")));
        File file = new File(OUT);
        File dir = file.getParentFile();
        if (dir != null && !dir.exists()) {
            dir.mkdirs();
        }
        try (OutputStream os = new FileOutputStream(file)) {
            JQuickParseHandler parser =
                    new JQuickExcelExportXmlParseFactory(THEME, rows, os);
            JQuickFactory factory = new JQuickXmlFactory(parser, XML);
            JQuickBankJournal007Service service = factory.createApi(JQuickBankJournal007Service.class);
            service.exportJQuickBankJournal007Service();
        }
        Assert.assertTrue("导出文件应有内容", file.length() > 0);
    }
}
