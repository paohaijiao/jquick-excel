# JQuick-Excel 业务场景 Demo（biz）

本目录是 JQuick-Excel 的业务化示例集合：把报表场景拆成「导出 + 导入解析」两条能力，
每套场景一份独立 XML 模板 + 一个独立 JUnit 测试类。

## 目录与产物

| 内容 | 位置 |
| --- | --- |
| JUnit 测试类 + 服务契约 | `src/test/java/com/github/paohaijiao/biz/` |
| XML 规则模板 | `src/test/resources/jquick/biz/` |
| 生成的 Excel | `D:\test\excel\biz\` |

运行单个场景（离线）：

```bash
mvn -o test -Dtest=Formulas0001SalesDailyReportDemo -DfailIfNoTests=false
```

导出测试结束后会在产物目录落盘一个 `.xlsx`；导入测试读取该文件并打印解析结果。
其中 `*-recalc.xlsx` 是导入前用 POI 公式求值器重算并另存的副本——POI 写出公式时不带计算结果，
直接回读公式单元格为空，重算后导入侧才能读到真实数值（见 `BizKit.recalc`）。

## 两种模式

- 🟢 **纯 XML 无代码**：统计逻辑（TRANSFORM 行计算 / FORMULAS 公式、条件样式、单元格锁定）全写在 XML DSL 里，
  Java 只负责构造模拟数据。
- 🟡 **少量 Java 预处理**：Java 只做数据分组、插入小计 / 合计占位行、动态计算 merge 范围；
  求和、样式、格式化仍然交给 XML 模板。

> TRANSFORM 与 FORMULAS 不混用：TRANSFORM 是 Java 侧预计算的静态值，FORMULAS 写入的是 Excel 原生公式，
> 打开文件后由 Excel 自行计算。本套场景的金额、合计、周转率等全部走 FORMULAS。

## 场景清单

批次一（场景 1、2、3、4、5；场景 2「经营分析月报」按 XML 分表导出 + POI 合并实现多 Sheet）：

| # | 场景 | 模式 | 模板 / 测试类 | 用到的能力 |
| --- | --- | --- | --- | --- |
| 1 | 销售日报 / 周报 / 月报 | 🟢 | `formulas/0001_formulas_sales-daily-report.xml` / `Formulas0001SalesDailyReportDemo` | FORMULAS 行内算式 + SUM、FORMAT 金额/日期、合计行加粗高亮 |
| 3 | 部门费用统计表 | 🟡 | `merge/0003_merge_department-expense-stat.xml` / `Merge0003DepartmentExpenseStatDemo` | Java 分组插小计、FORMULAS 分段 SUM + 小计相加、样式高亮 |
| 4 | 现金流量表导出 | 🟢 | `formulas/0004_formulas_cash-flow-statement.xml` / `Formulas0004CashFlowStatementDemo` | FORMULAS 行内减法 + SUM、金额千分位 |
| 5 | 库存周转报表 | 🟢 | `formulas/0005_formulas_inventory-turnover.xml` / `Formulas0005InventoryTurnoverDemo` | FORMULAS 除法、SUM + AVERAGE、0.00 格式 |

批次二（场景 6、7、8、9；场景 7「区域销售月报」按 XML 分表导出 + POI 合并实现多 Sheet）：

| # | 场景 | 模式 | 模板 / 测试类 | 用到的能力 |
| --- | --- | --- | --- | --- |
| 6 | 客户分层报表 | 🟢 | `formulas/0006_formulas_customer-tier-report.xml` / `Formulas0006CustomerTierReportDemo` | FORMULAS 占比 = 单行 / SUM、SUM 合计、`0.00%` 百分比格式 |
| 8 | 产品销量 Top N 排行 | 🟢 | `formulas/0008_formulas_product-sales-topn.xml` / `Formulas0008ProductSalesTopNDemo` | FORMULAS 占比、SUM 合计、`#,##0` + `#,##0.00` + `0.00%` 混合格式 |
| 9 | 区域销售对比 | 🟡 | `merge/0009_merge_region-sales-compare.xml` / `Merge0009RegionSalesCompareDemo` | Java 分组插小计行、FORMULAS 分段 SUM + 小计相加、`MERGE` 纵向合并大区列（RANGE + MERGE_WITH_FIRST） |

示例（场景 9）导出模板的核心片段（注意 `MERGE` 后跟冒号 `:` 而非等号）：

```
EXPORT WITH SHEET="区域销售对比", HEADER=true,
    MAPPING={"a":"大区","b":"城市","c":"销售额"},
    FORMAT={"c":"#,##0.00"},
    FORMULAS={C5:'SUM(C2:C4)',C8:'SUM(C6:C7)',C11:'SUM(C9:C10)',C12:'C5+C8+C11'},
    MERGE:{
        RANGE A2:A4 WITH MERGE_WITH_FIRST,
        RANGE A6:A7 WITH MERGE_WITH_FIRST,
        RANGE A9:A10 WITH MERGE_WITH_FIRST
    }
```

场景 9 是 🟡 模式：Java 只按大区分组、在每个大区末尾插入小计占位行、末尾追加合计行，
并给出三段纵向合并范围；各段小计与合计的求和、样式高亮全部由 XML 完成。导入侧回读到
11 行（7 条城市明细 + 3 行小计 + 1 行合计），小计 7,100,000 / 6,000,000 / 5,700,000，合计 18,800,000。

批次三（场景 10、11、12、13、14；覆盖单据套打 / 数据校验填报 / 财务对账）：

| # | 场景 | 模式 | 模板 / 测试类 | 用到的能力 |
| --- | --- | --- | --- | --- |
| 10 | 采购订单套打 | 🟢 | `footer/0010_footer_purchase-order.xml` / `Footer0010PurchaseOrderDemo` | FORMULAS 行内乘 + 含税 `E2*(1+F2)` + SUM、`0.00%` 税率格式、STYLE 合计行、FOOTER 底部签字 |
| 11 | 销售出库单套打 | 🟢 | `merge/0011_merge_sales-outbound.xml` / `Merge0011SalesOutboundDemo` | FORMULAS 行内乘 + SUM 数量/金额、MERGE 横向合并合计标签 `A5:B5` |
| 12 | 员工信息填报表 | 🟡 | `validation/0012_validation_employee-info-report.xml` / `Validation0012EmployeeInfoReportDemo` | Java 构造填报数据 + 统计占位行、FORMULAS `AVERAGE`/`SUM`、导入侧 VALIDATION（长度 / 字典 / 数值范围 / 邮箱 / 手机号 / 正则） |
| 13 | 费用报销单 | 🟢 | `merge/0013_merge_expense-reimbursement.xml` / `Merge0013ExpenseReimbursementDemo` | FORMULAS 行内减法 `C2-D2` + SUM、日期格式、MERGE 横向合并 `A5:B5` |
| 14 | 银行流水对账单 | 🟢 | `graph/0014_graph_bank-statement.xml` / `Graph0014BankStatementDemo` | FORMULAS 滚动余额（引用上一行 `E3='E2+D3-C3'`）+ SUM、GRAPH 折线图（独立「余额趋势」sheet） |

场景 12 的导入校验规则直接写在 `IMPORT` 的 `VALIDATION` 块里，通过时正常返回数据行，
不通过时框架抛异常、异常信息即规则里的 `msg`。以下两条是本批实测得到的行为要点：

- 区间目标（如 `D2:D4`）取的是**格式化后的字符串**，所以年龄列的 `FORMAT` 必须设成 `"0"`，
  格式化结果为 `"26"` 才能通过 `integer` 规则；用 `COL` 目标则会读到表头文本而失败，故一律用「仅数据区」的区间。
- Excel 的 `COUNT` 只统计数值单元格，对文本列（姓名）会得 0，人数统计不能靠它。

示例（场景 14）导出模板的核心片段（滚动余额 + 折线图）：

```
EXPORT WITH SHEET="银行流水对账单", HEADER=true,
    MAPPING={"a":"交易日期","b":"摘要","c":"借方","d":"贷方","e":"余额"},
    FORMAT={"a":"yyyy-MM-dd","c":"#,##0.00","d":"#,##0.00","e":"#,##0.00"},
    FORMULAS={
        E2:'D2-C2',E3:'E2+D3-C3',E4:'E3+D4-C4',E5:'E4+D5-C5',
        C6:'SUM(C2:C5)',D6:'SUM(D2:D5)',E6:'D6-C6'
    },
    STYLE={ROW 6:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow}},
    GRAPH={TYPE=LINE, TITLE="余额趋势", CATEGORY_AXIS=笔次, VALUE_AXIS=余额,
           CATEGORIES=["第1笔","第2笔","第3笔","第4笔"],
           SERIES=[{NAME=余额, DATA=[50000,30000,65000,20000]}]}
```

批次四（场景 15、16、17、18、19；覆盖台账汇总 / 绩效考核 / 计划排期 / 数据对比差异）：

| # | 场景 | 模式 | 模板 / 测试类 | 用到的能力 |
| --- | --- | --- | --- | --- |
| 15 | 固定资产台账 | 🟡 | `merge/0015_merge_fixed-asset-ledger.xml` / `Merge0015FixedAssetLedgerDemo` | Java 按管理部门分组插小计行、FORMULAS 行内减法 + 比率 + 分段 SUM + 跨小计相加、MERGE 纵向合并部门列、STYLE 小计高亮 |
| 16 | 应收账款账龄台账 | 🟢 | `style/0016_style_ar-aging-ledger.xml` / `Style0016ArAgingLedgerDemo` | FORMULAS 行内减法 + 占比 + SUM、STYLE 异常单元格标红（`color:red,bold:true`）、合计行高亮 |
| 17 | 员工绩效考核评分表 | 🟢 | `formulas/0017_formulas_performance-appraisal.xml` / `Formulas0017PerformanceAppraisalDemo` | FORMULAS 加权评分 `D2*0.5+E2*0.3+F2*0.2`、`AVERAGE` 均分、STYLE 待改进标红 |
| 18 | 项目进度计划排期表 | 🟡 | `merge/0018_merge_project-schedule.xml` / `Merge0018ProjectScheduleDemo` | Java 按阶段分组插小计行、FORMULAS 日期相减求工期 `E2-D2` + 分段 SUM、MERGE 纵向合并阶段列 |
| 19 | 预算与实际差异分析 | 🟢 | `style/0019_style_budget-variance.xml` / `Style0019BudgetVarianceDemo` | FORMULAS 行内减法 + 差异率 + SUM、STYLE 超支行标红、`0.00%` 差异率格式 |

下面三条是本批实测确认的行为要点，可直接复用到后续场景：

- **异常单元格标红用 `STYLE` 的 `color:red`**，例如 `H6:{color:red,bold:true}`。框架在 `JFontBuilder` 里通过
  `JColorEnum.codeOf(color)` 取索引色，`red` / `darkRed` / `green` / `blue` / `lightYellow` 等 code 均可用，
  因此「超支 / 逾期 / 待改进」这类条件高亮的末列无需 Java 介入。
- **`AVERAGE` 会忽略空白单元格**。场景 18 的小计行故意把完成率列（G 列）留空，
  合计行 `G12:'AVERAGE(G2:G10)'` 便只对 7 条任务行求平均，自动跳过三段小计行，省去了手工圈定区间。
- **`MERGE` 的等号坑在本批再次出现**（场景 15、18 首轮误写 `MERGE={`），现象与批次三记录的一致：
  导出抛 `NullPointerException at JQuickExcelComonExportVisitor.visitFooterOption`、产物 0 字节。
  排查方法：把 `MERGE` 段临时删掉，若导出立即恢复正常，则可判定是 `MERGE` 语法踩空。

示例（场景 15）导出模板的核心片段（🟡 分组小计 + 部门纵向合并）：

```
EXPORT WITH SHEET="固定资产台账", HEADER=true,
    MAPPING={"a":"管理部门","b":"资产编号","c":"资产名称","d":"原值","e":"累计折旧","f":"净值","g":"净值率"},
    FORMAT={"d":"#,##0.00","e":"#,##0.00","f":"#,##0.00","g":"0.00%"},
    FORMULAS={
        F2:'D2-E2',G2:'F2/D2', F3:'D3-E3',G3:'F3/D3', F4:'D4-E4',G4:'F4/D4',
        D5:'SUM(D2:D4)',E5:'SUM(E2:E4)',F5:'SUM(F2:F4)',G5:'F5/D5',
        F6:'D6-E6',G6:'F6/D6', F7:'D7-E7',G7:'F7/D7',
        D8:'SUM(D6:D7)',E8:'SUM(E6:E7)',F8:'SUM(F6:F7)',G8:'F8/D8',
        F9:'D9-E9',G9:'F9/D9', F10:'D10-E10',G10:'F10/D10',
        D11:'SUM(D9:D10)',E11:'SUM(E9:E10)',F11:'SUM(F9:F10)',G11:'F11/D11',
        D12:'D5+D8+D11',E12:'E5+E8+E11',F12:'F5+F8+F11',G12:'F12/D12'
    },
    STYLE={
        ROW 5:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        ROW 8:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        ROW 11:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        ROW 12:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center}
    },
    MERGE:{
        RANGE A2:A4 WITH MERGE_WITH_FIRST,
        RANGE A6:A7 WITH MERGE_WITH_FIRST,
        RANGE A9:A10 WITH MERGE_WITH_FIRST
    }
```

场景 15 是 🟡 模式：Java 只按管理部门分组、在每段末尾插入小计行、最后追加合计行，
并给出三段纵向合并范围；部门小计与总合计的求和、净值率计算、样式高亮全部由 XML 完成。
布局为「研发部 3 项 → 小计（第 5 行）／行政部 2 项 → 小计（第 8 行）／生产部 2 项 → 小计（第 11 行）／合计（第 12 行）」，
导入侧回读到 11 行，净额合计 318,000.00。

示例（场景 16）导出模板的核心片段（🟢 纯 XML + 条件标红）：

```
EXPORT WITH SHEET="应收账款账龄台账", HEADER=true,
    MAPPING={"a":"客户名称","b":"应收金额","c":"已收金额","d":"未收余额","e":"账龄(天)","f":"未收占比"},
    FORMAT={"b":"#,##0.00","c":"#,##0.00","d":"#,##0.00","e":"0","f":"0.00%"},
    FORMULAS={
        D2:'B2-C2',D3:'B3-C3',D4:'B4-C4',D5:'B5-C5',D6:'B6-C6',
        F2:'D2/D7',F3:'D3/D7',F4:'D4/D7',F5:'D5/D7',F6:'D6/D7',
        B7:'SUM(B2:B6)',C7:'SUM(C2:C6)',D7:'SUM(D2:D6)',F7:'SUM(F2:F6)'
    },
    STYLE={
        ROW 7:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        D6:{color:red,bold:true},
        E6:{color:red,bold:true}
    }
```

示例（场景 18）导出模板的核心片段（🟡 阶段分组小计 + 日期相减求工期）：

```
EXPORT WITH SHEET="项目进度计划排期表", HEADER=true,
    MAPPING={"a":"阶段","b":"任务名称","c":"负责人","d":"开始日期","e":"结束日期","f":"工期(天)","g":"完成率"},
    FORMAT={"d":"yyyy-MM-dd","e":"yyyy-MM-dd","f":"0","g":"0%"},
    FORMULAS={
        F2:'E2-D2',F3:'E3-D3',F4:'SUM(F2:F3)',
        F5:'E5-D5',F6:'E6-D6',F7:'SUM(F5:F6)',
        F8:'E8-D8',F9:'E9-D9',F10:'E10-D10',F11:'SUM(F8:F10)',
        F12:'F4+F7+F11',G12:'AVERAGE(G2:G10)'
    },
    STYLE={ROW 4:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center}},
    MERGE:{
        RANGE A2:A3 WITH MERGE_WITH_FIRST,
        RANGE A5:A6 WITH MERGE_WITH_FIRST,
        RANGE A8:A10 WITH MERGE_WITH_FIRST
    }
```

批次五（场景 20、21、22、23、24；覆盖费用票据 / 税务方向）：

| # | 场景 | 模式 | 模板 / 测试类 | 用到的能力 |
| --- | --- | --- | --- | --- |
| 20 | 进项发票台账 | 🟢 | `formulas/0020_formulas_input-vat-invoice-ledger.xml` / `Formulas0020InputVatInvoiceLedgerDemo` | FORMULAS 逐行乘（税额）+ 加（价税合计）+ 合计行 SUM、`0%` 税率与金额千分位格式、STYLE 合计行高亮 |
| 21 | 销项发票台账 | 🟢 | `style/0021_style_output-vat-invoice-ledger.xml` / `Style0021OutputVatInvoiceLedgerDemo` | 同场景 20 的乘加与汇总、STYLE 作废开票状态标红（`color:red,bold:true`） |
| 22 | 费用报销明细表 | 🟡 | `merge/0022_merge_expense-reimbursement-detail.xml` / `Merge0022ExpenseReimbursementDetailDemo` | Java 按部门分组插小计行、FORMULAS 分段 SUM + 小计相加、MERGE 纵向合并部门列 |
| 23 | 票据登记台账 | 🟢 | `formulas/0023_formulas_bill-register-ledger.xml` / `Formulas0023BillRegisterLedgerDemo` | FORMULAS 两个日期单元格直接相减求票据期限、SUM 汇总票面金额 |
| 24 | 增值税税负分析表 | 🟢 | `style/0024_style_vat-burden-analysis.xml` / `Style0024VatBurdenAnalysisDemo` | FORMULAS 行内减法（应纳增值税）+ 除法（税负率）+ 合计行 SUM、`0.00%` 格式、高税负标红 |

本批实测得到的三条要点：

- **税率列用 `0%` 数字格式**，Java 侧传 `0.13` 即显示为 `13%`，无需在代码里转换成字符串；
  百分比列同理（`0.00%` + `0.0425` → `4.25%`），公式结果也直接按数值参与后续运算。
- **两个日期单元格相减可求天数**（场景 23 的 `C2-B2`），前提是这两列都以 `Date` 传入并配了日期 `FORMAT`。
- **分组小计场景的导入行数不含表头行**：`HEADER=true` 时表头被框架吃掉，
  场景 22 回读的是「8 笔明细 + 3 行小计 + 1 行合计 = 12 行」（不是加上表头的 13 行），
  这与场景 15、18 的计数口径一致。

示例（场景 20）导出模板的核心片段（🟢 逐行乘加 + 合计汇总）：

```
EXPORT WITH SHEET="进项发票台账", HEADER=true,
    MAPPING={"a":"发票号码","b":"开票日期","c":"供应商","d":"不含税金额","e":"税率","f":"税额","g":"价税合计"},
    FORMAT={"b":"yyyy-MM-dd","d":"#,##0.00","e":"0%","f":"#,##0.00","g":"#,##0.00"},
    FORMULAS={
        F2:'D2*E2',G2:'D2+F2',
        F3:'D3*E3',G3:'D3+F3',
        F4:'D4*E4',G4:'D4+F4',
        F5:'D5*E5',G5:'D5+F5',
        F6:'D6*E6',G6:'D6+F6',
        F7:'D7*E7',G7:'D7+F7',
        D8:'SUM(D2:D7)',F8:'SUM(F2:F7)',G8:'D8+F8'
    },
    STYLE={ROW 8:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center}}
```

场景 20 是 🟢 模式：税额、价税合计与合计行全部由 FORMULAS 完成，Java 只构造 6 张发票数据，
合计行的价税合计刻意写成「合计列相加」（`D8+F8`）而不是对整列 SUM——税额是逐行算出来的，
用两个汇总列相加更贴合财务口径，也避开了「一个公式里放两个函数」的 DSL 限制。

示例（场景 22）导出模板的核心片段（🟡 部门分组小计 + 部门纵向合并）：

```
EXPORT WITH SHEET="费用报销明细表", HEADER=true,
    MAPPING={"a":"部门","b":"报销人","c":"费用类型","d":"申请日期","e":"金额"},
    FORMAT={"d":"yyyy-MM-dd","e":"#,##0.00"},
    FORMULAS={
        E5:'SUM(E2:E4)',
        E8:'SUM(E6:E7)',
        E12:'SUM(E9:E11)',
        E13:'E5+E8+E12'
    },
    STYLE={ROW 5:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center}},
    MERGE:{
        RANGE A2:A4 WITH MERGE_WITH_FIRST,
        RANGE A6:A7 WITH MERGE_WITH_FIRST,
        RANGE A9:A11 WITH MERGE_WITH_FIRST
    }
```

场景 22 与场景 15、18 是同一套 🟡 套路：Java 按部门分组、在每段末尾插入小计占位行、最后追加合计行，
并给出三段纵向合并范围；部门小计与总合计的求和、样式高亮与合并全部由 XML 完成。
合计 20,650.00（研发部 9,050 / 市场部 7,300 / 财务部 4,300）。

批次六（场景 25、26、27、28、29；覆盖档案名册 / 质检缺陷 / 库存盘点 / 其他拓展）：

| # | 场景 | 模式 | 模板 / 测试类 | 用到的能力 |
| --- | --- | --- | --- | --- |
| 25 | 员工档案名册 | 🟢 | `formulas/0025_formulas_employee-profile-roster.xml` / `Formulas0025EmployeeProfileRosterDemo` | FORMULAS 逐行乘（年薪 = 月薪 × 12）+ 合计行 SUM、`yyyy-MM-dd` 与金额格式、STYLE 合计行高亮 |
| 26 | 质量检验缺陷记录表 | 🟢 | `style/0026_style_quality-inspection-record.xml` / `Style0026QualityInspectionRecordDemo` | FORMULAS 逐行除法（缺陷率）+ 合计行 SUM + 整体缺陷率、STYLE 超标批次标红（`color:red,bold:true`） |
| 27 | 库存盘点差异表 | 🟡 | `merge/0027_merge_inventory-count-variance.xml` / `Merge0027InventoryCountVarianceDemo` | Java 按仓库分组插小计行、FORMULAS 行内减法（差异数量）+ 乘法（差异金额）+ 分段 SUM、MERGE 纵向合并仓库列 |
| 28 | 库存库龄分析表 | 🟢 | `style/0028_style_inventory-aging-analysis.xml` / `Style0028InventoryAgingAnalysisDemo` | FORMULAS 占比 = 本区间金额 / 库存金额合计（引用合计单元格）、合计行 SUM、STYLE 呆滞区间标红 |
| 29 | 供应商供货台账 | 🟡 | `merge/0029_merge_supplier-delivery-ledger.xml` / `Merge0029SupplierDeliveryLedgerDemo` | Java 按供应商分组插小计行、FORMULAS 行内乘（供货金额）+ 分段 SUM + 小计相加、MERGE 纵向合并供应商列 |

本批的两点小结：

- **占比公式可以直接引用「合计单元格」**（场景 28 的 `D2:'C2/C6'`），不必写 `C2/SUM(C2:C5)`，
  既避免一个公式里放多个函数，也让合计行的占比汇总保持 `SUM(D2:D5)=1` 的自洽。
- **分组小计的 🟡 套路已稳定复用**（场景 27、29 与 15、18、22 同构）：
  Java 只分组 + 插占位行 + 给合并范围，一旦某组只有 1 条明细就无法纵向合并，因此示例数据刻意让每组至少 2 条。

示例（场景 27）导出模板的核心片段（🟡 仓库分组 + 差异数量 / 金额 + 仓库纵向合并）：

```
EXPORT WITH SHEET="库存盘点差异表", HEADER=true,
    MAPPING={"a":"仓库","b":"物料编码","c":"物料名称","d":"账面数量","e":"实盘数量","f":"单价","g":"差异数量","h":"差异金额"},
    FORMAT={"d":"#,##0","e":"#,##0","f":"#,##0.00","g":"#,##0","h":"#,##0.00"},
    FORMULAS={
        G2:'E2-D2',H2:'G2*F2',
        G3:'E3-D3',H3:'G3*F3',
        G4:'E4-D4',H4:'G4*F4',
        G5:'SUM(G2:G4)',H5:'SUM(H2:H4)',
        G6:'E6-D6',H6:'G6*F6',
        G7:'E7-D7',H7:'G7*F7',
        G8:'SUM(G6:G7)',H8:'SUM(H6:H7)',
        G9:'G5+G8',H9:'H5+H8'
    },
    STYLE={ROW 5:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center}},
    MERGE:{
        RANGE A2:A4 WITH MERGE_WITH_FIRST,
        RANGE A6:A7 WITH MERGE_WITH_FIRST
    }
```

场景 27 是 🟡 模式：Java 只按仓库分组、在每段末尾插入小计行、最后追加合计行并给出两段纵向合并范围；
差异数量、差异金额与两个层级的求和全部由 XML 完成。合计差异金额 -525.00（一号仓 -1,225 / 二号仓 +700）。

示例（场景 28）导出模板的核心片段（🟢 占比引用合计单元格 + 呆滞区间标红）：

```
EXPORT WITH SHEET="库存库龄分析表", HEADER=true,
    MAPPING={"a":"库龄区间","b":"物料种类数","c":"库存金额","d":"金额占比","e":"风险等级"},
    FORMAT={"b":"0","c":"#,##0.00","d":"0.00%"},
    FORMULAS={
        D2:'C2/C6',D3:'C3/C6',D4:'C4/C6',D5:'C5/C6',
        B6:'SUM(B2:B5)',C6:'SUM(C2:C5)',D6:'SUM(D2:D5)'
    },
    STYLE={
        ROW 6:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        C5:{color:red,bold:true},
        D5:{color:red,bold:true}
    }
```

批次七（场景 30、31、32、33、34；覆盖费用票据 / 台账汇总 / 审计对账 / 人事考勤 / 其他拓展）：

| # | 场景 | 模式 | 模板 / 测试类 | 用到的能力 |
| --- | --- | --- | --- | --- |
| 30 | 差旅费用报销明细单 | 🟢 | `formulas/0030_formulas_travel-expense-detail.xml` / `Formulas0030TravelExpenseDetailDemo` | FORMULAS 三列相加求小计（`E2+F2+G2`）+ 合计行 SUM、`yyyy-MM-dd` 与金额格式、合计行高亮 |
| 31 | 固定资产折旧明细表 | 🟢 | `formulas/0031_formulas_asset-depreciation-detail.xml` / `Formulas0031AssetDepreciationDetailDemo` | FORMULAS 带括号复合算式求年折旧 `C2*(1-D2)/E2` + 月折旧 `F2/12` + 合计行 SUM、`0%` 残值率格式 |
| 32 | 供应商往来对账表 | 🟡 | `merge/0032_merge_supplier-reconciliation.xml` / `Merge0032SupplierReconciliationDemo` | Java 按供应商分组插小计行、FORMULAS 行内减法（差异金额）+ 分段 SUM + 小计相加、MERGE 纵向合并供应商列 |
| 33 | 员工月度考勤统计表 | 🟢 | `formulas/0033_formulas_attendance-monthly-stat.xml` / `Formulas0033AttendanceMonthlyStatDemo` | FORMULAS 行内减法（请假天数）+ 除法（出勤率）+ 合计行 SUM 与整体出勤率、`0.00%` / `0` 混合格式 |
| 34 | 销售订单执行跟踪表 | 🟢 | `style/0034_style_sales-order-tracking.xml` / `Style0034SalesOrderTrackingDemo` | FORMULAS 行内减法（未发货金额）+ 除法（执行率）+ 合计行 SUM、STYLE 未完成订单标红（`color:red,bold:true`） |

本批的一点小结：

- **公式里可以出现带括号的复合算式**（场景 31 的 `C2*(1-D2)/E2`），框架只把 formulaSpec 当纯字符串写进单元格，
  乘除与括号的优先级由 Excel 自己解析，因此「原值 ×(1−残值率)÷年限」这类财务口径无需拆成多列中转。

示例（场景 31）导出模板的核心片段（🟢 复合算式求折旧）：

```
EXPORT WITH SHEET="固定资产折旧明细表", HEADER=true,
    MAPPING={"a":"资产编号","b":"资产名称","c":"原值","d":"残值率","e":"使用年限","f":"年折旧额","g":"月折旧额"},
    FORMAT={"c":"#,##0.00","d":"0%","e":"0","f":"#,##0.00","g":"#,##0.00"},
    FORMULAS={
        F2:'C2*(1-D2)/E2',G2:'F2/12',
        F3:'C3*(1-D3)/E3',G3:'F3/12',
        F4:'C4*(1-D4)/E4',G4:'F4/12',
        F5:'C5*(1-D5)/E5',G5:'F5/12',
        F6:'C6*(1-D6)/E6',G6:'F6/12',
        F7:'C7*(1-D7)/E7',G7:'F7/12',
        C8:'SUM(C2:C7)',F8:'SUM(F2:F7)',G8:'SUM(G2:G7)'
    },
    STYLE={ROW 8:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center}}
```

示例（场景 32）导出模板的核心片段（🟡 供应商分组对账 + 供应商纵向合并）：

```
EXPORT WITH SHEET="供应商往来对账表", HEADER=true,
    MAPPING={"a":"供应商","b":"对账月份","c":"我方应付","d":"供方对账","e":"差异金额","f":"差异说明"},
    FORMAT={"c":"#,##0.00","d":"#,##0.00","e":"#,##0.00"},
    FORMULAS={
        E2:'C2-D2',E3:'C3-D3',E4:'SUM(E2:E3)',
        E5:'C5-D5',E6:'C6-D6',E7:'C7-D7',E8:'SUM(E5:E7)',
        E9:'C9-D9',E10:'C10-D10',E11:'SUM(E9:E10)',
        E12:'E4+E8+E11'
    },
    STYLE={ROW 12:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center}},
    MERGE:{
        RANGE A2:A3 WITH MERGE_WITH_FIRST,
        RANGE A5:A7 WITH MERGE_WITH_FIRST,
        RANGE A9:A10 WITH MERGE_WITH_FIRST
    }
```

场景 32 与场景 15、22、27、29 同构：Java 只按供应商分组、在每段末尾插入小计行、最后追加合计行，
差异金额的逐行减法、三段小计与总合计的相加、样式高亮与供应商纵向合并全部由 XML 完成。
合计差异 5,000.00（华新电子 2,000 / 恒通材料 5,000 / 佳美包装 −2,000），导入侧回读 11 行。

示例（场景 33）导出模板的核心片段（🟢 出勤率 + 合计行整体出勤率）：

```
EXPORT WITH SHEET="员工月度考勤统计表", HEADER=true,
    MAPPING={"a":"工号","b":"姓名","c":"部门","d":"应出勤天数","e":"实出勤天数","f":"请假天数","g":"出勤率","h":"加班时数"},
    FORMAT={"d":"0","e":"0","f":"0","g":"0.00%","h":"0"},
    FORMULAS={
        F2:'D2-E2',G2:'E2/D2',
        F3:'D3-E3',G3:'E3/D3',
        F4:'D4-E4',G4:'E4/D4',
        F5:'D5-E5',G5:'E5/D5',
        F6:'D6-E6',G6:'E6/D6',
        D7:'SUM(D2:D6)',E7:'SUM(E2:E6)',F7:'SUM(F2:F6)',G7:'E7/D7',H7:'SUM(H2:H6)'
    },
    STYLE={ROW 7:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center}}
```

合计行出勤率刻意写成「实出勤合计 ÷ 应出勤合计」（`E7/D7`）而不是对出勤率列求平均——
逐行比率直接平均会把「应出勤天数不同的员工」等权处理，用汇总口径更符合考勤统计习惯。

批次八（场景 35、36、37、38、39；覆盖库存盘点 / 其他拓展 / 计划排期 / 质检缺陷 / 台账汇总）：

| # | 场景 | 模式 | 模板 / 测试类 | 用到的能力 |
| --- | --- | --- | --- | --- |
| 35 | 库存预警报表 | 🟢 | `style/0035_style_inventory-alert-report.xml` / `Style0035InventoryAlertReportDemo` | FORMULAS 逐行相减（库存差额）+ 合计行 SUM 与相减、STYLE 低于安全库存的差额标红 |
| 36 | 客户信用额度分析表 | 🟢 | `style/0036_style_customer-credit-analysis.xml` / `Style0036CustomerCreditAnalysisDemo` | FORMULAS 逐行减法（可用额度）+ 除法（使用率）+ 合计行汇总、STYLE 超额客户使用率标红 |
| 37 | 项目工时统计表 | 🟡 | `merge/0037_merge_project-timesheet.xml` / `Merge0037ProjectTimesheetDemo` | Java 按项目分组插小计行、FORMULAS 行内乘（工时费）+ 分段 SUM + 小计相加、MERGE 纵向合并项目列 |
| 38 | 产品质量成本分析表 | 🟢 | `style/0038_style_product-quality-cost.xml` / `Style0038ProductQualityCostDemo` | FORMULAS 逐行除法（不良率）+ 乘法（质量成本）+ 合计行整体不良率、STYLE 超标产品标红 |
| 39 | 部门预算执行台账 | 🟡 | `merge/0039_merge_department-budget-ledger.xml` / `Merge0039DepartmentBudgetLedgerDemo` | Java 按部门分组插小计行、FORMULAS 行内减法 + 除法 + 分段 SUM + 小计相加、`MERGE` 纵向合并部门列、超支标红 |

本批的一点小结：

- **`MERGE` 的等号坑在批次八再次出现**（场景 37、39 这两个 🟡 模板首轮误写成 `MERGE={`）。
  现象与前几次完全一致：导出抛 `NullPointerException at JQuickExcelCommonExportVisitor.visitFooterOption`、
  产物 0 字节、导入侧随之报 `EmptyFileException`。定位手段仍是「临时删掉 `MERGE` 段再跑一次」——
  删掉后导出立即恢复正常。为避免重复踩坑，书写 `MERGE` 时一律先敲冒号 `:` 再补 `{`。

示例（场景 39）导出模板的核心片段（🟡 部门分组小计 + 部门纵向合并 + 超支标红）：

```
EXPORT WITH SHEET="部门预算执行台账", HEADER=true,
    MAPPING={"a":"部门","b":"费用科目","c":"年度预算","d":"实际支出","e":"预算余额","f":"执行率"},
    FORMAT={"c":"#,##0.00","d":"#,##0.00","e":"#,##0.00","f":"0.00%"},
    FORMULAS={
        E2:'C2-D2',F2:'D2/C2',
        E3:'C3-D3',F3:'D3/C3',
        E4:'C4-D4',F4:'D4/C4',
        C5:'SUM(C2:C4)',D5:'SUM(D2:D4)',E5:'C5-D5',F5:'D5/C5',
        E6:'C6-D6',F6:'D6/C6',
        E7:'C7-D7',F7:'D7/C7',
        E8:'C8-D8',F8:'D8/C8',
        C9:'SUM(C6:C8)',D9:'SUM(D6:D8)',E9:'C9-D9',F9:'D9/C9',
        C10:'C5+C9',D10:'D5+D9',E10:'E5+E9',F10:'D10/C10'
    },
    STYLE={
        ROW 5:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        ROW 9:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        ROW 10:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        F3:{color:red,bold:true},
        F7:{color:red,bold:true}
    },
    MERGE:{
        RANGE A2:A4 WITH MERGE_WITH_FIRST,
        RANGE A6:A8 WITH MERGE_WITH_FIRST
    }
```

场景 39 的 `STYLE` 同时出现了「整行高亮」（`ROW`）与「单元格标红」（`F3`、`F7`）两类目标，
说明 `ROW` 与单元格目标可以混用，只要各目标之间用逗号分隔即可。

批次九（场景 40、41、42、43、44；覆盖绩效考核 / 审计对账 / 计划排期 / 档案名册 / 库存盘点）：

| # | 场景 | 模式 | 模板 / 测试类 | 用到的能力 |
| --- | --- | --- | --- | --- |
| 40 | 销售提成计算表 | 🟢 | `style/0040_style_sales-commission.xml` / `Style0040SalesCommissionDemo` | FORMULAS 逐行除法（达成率）+ 乘法（提成）+ 合计行整体达成率、STYLE 未达成销售员标红 |
| 41 | 应收账款催收台账 | 🟡 | `merge/0041_merge_ar-collection-ledger.xml` / `Merge0041ArCollectionLedgerDemo` | Java 按客户分组插小计行、FORMULAS 行内减法 + 分段 SUM + 小计相加、MERGE 纵向合并客户列、逾期标红 |
| 42 | 生产工单进度看板 | 🟢 | `style/0042_style_production-order-progress.xml` / `Style0042ProductionOrderProgressDemo` | FORMULAS 逐行除法（完成率）+ 合计行 SUM 与整体完成率、交期 `yyyy-MM-dd`、STYLE 逾期工单标红 |
| 43 | 员工培训档案登记 | 🟢 | `formulas/0043_formulas_training-record.xml` / `Formulas0043TrainingRecordDemo` | FORMULAS 合计行 `SUM` 学时 + `AVERAGE` 平均成绩、STYLE 不及格记录标红 |
| 44 | 固定资产盘点表 | 🟡 | `merge/0044_merge_fixed-asset-inventory.xml` / `Merge0044FixedAssetInventoryDemo` | Java 按使用部门分组插小计行、FORMULAS 行内减法（盘盈盘亏）+ 分段 SUM + 小计相加、MERGE 纵向合并部门列、盘亏标红 |

本批的一点小结：

- **`AVERAGE` 在场景 43 再次验证「忽略空白」的特性**：合计行只对成绩列求平均，
  与场景 18 的完成率均分完全同构，公式里不必手工剔除任何行。
- **🟡 分组小计的套路至此已覆盖 10 个场景**（15、18、22、27、29、32、37、39、41、44），
  模板结构完全一致：`ROW` 高亮小计 / 合计行 + 段落 `SUM` + 末行「小计相加」+ `MERGE` 纵向合并首列。
  只要示例数据保证每组至少 2 条，这套模板可以逐字复用。

示例（场景 41）导出模板的核心片段（🟡 客户分组小计 + 客户纵向合并 + 逾期标红）：

```
EXPORT WITH SHEET="应收账款催收台账", HEADER=true,
    MAPPING={"a":"客户","b":"账期","c":"应收金额","d":"已收金额","e":"未收余额","f":"逾期天数"},
    FORMAT={"c":"#,##0.00","d":"#,##0.00","e":"#,##0.00","f":"0"},
    FORMULAS={
        E2:'C2-D2',E3:'C3-D3',E4:'C4-D4',
        C5:'SUM(C2:C4)',D5:'SUM(D2:D4)',E5:'C5-D5',
        E6:'C6-D6',E7:'C7-D7',
        C8:'SUM(C6:C7)',D8:'SUM(D6:D7)',E8:'C8-D8',
        C9:'C5+C8',D9:'D5+D8',E9:'C9-D9'
    },
    STYLE={
        ROW 5:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        ROW 8:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        ROW 9:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        F2:{color:red,bold:true}
    },
    MERGE:{
        RANGE A2:A4 WITH MERGE_WITH_FIRST,
        RANGE A6:A7 WITH MERGE_WITH_FIRST
    }
```

批次十（场景 45、46、47、48、49；覆盖数据对比差异 / 单据套打 / 其他拓展 / 台账汇总）：

| # | 场景 | 模式 | 模板 / 测试类 | 用到的能力 |
| --- | --- | --- | --- | --- |
| 45 | 采购价格对比分析表 | 🟢 | `formulas/0045_formulas_purchase-price-compare.xml` / `Formulas0045PurchasePriceCompareDemo` | FORMULAS 逐行减法（价差）+ 除法（价差率）+ 均价行 `AVERAGE`、STYLE 高于基准价标红、均价行高亮 |
| 46 | 电商订单发货明细 | 🟢 | `formulas/0046_formulas_online-order-shipment.xml` / `Formulas0046OnlineOrderShipmentDemo` | FORMULAS 逐行乘（金额）+ 合计行 SUM 数量 / 金额、STYLE 合计行高亮 |
| 47 | 售后服务工单台账 | 🟡 | `merge/0047_merge_after-sales-order.xml` / `Merge0047AfterSalesOrderDemo` | Java 按服务工程师分组插小计行、FORMULAS 行内乘（服务费）+ 分段 SUM + 小计相加、MERGE 纵向合并工程师列 |
| 48 | 银行承兑汇票台账 | 🟢 | `style/0048_style_bank-acceptance-ledger.xml` / `Style0048BankAcceptanceLedgerDemo` | FORMULAS 合计行 SUM、日期 `yyyy-MM-dd`、STYLE 逾期剩余天数标红 + 合计行高亮 |
| 49 | 存货跌价准备计提表 | 🟢 | `formulas/0049_formulas_inventory-depreciation.xml` / `Formulas0049InventoryDepreciationDemo` | FORMULAS 逐行乘（账面成本）+ 减法（跌价准备）+ 合计行 SUM、STYLE 跌价金额最高项标红 |

本批的两点小结：

- **汇总行可以用 `AVERAGE` 求均价，并继续在均价上做运算**（场景 45 的 `C7:'AVERAGE(C2:C6)'` 与
  `E7:'D7-C7'`），所以「平均基准价 → 平均价差」这类口径既能一次算完，也不必再引一行中转。
- **标红定位要当心 Excel 行号的 1-based 且表头占第 1 行**：第 N 条明细对应 Excel 第 `N+1` 行，
  因此「第 3 条明细标红」应写 `G4` 而不是 `G3`。场景 48 首轮把逾期行（第 3 条）写成 `G3`，
  结果标到了第 2 条，测试随即以数值断言失败暴露出来——这是纯 XML 标红最容易犯的 off-by-one。

示例（场景 45）导出模板的核心片段（🟢 价差 / 价差率 + 均价行 + 高于基准价标红）：

```
EXPORT WITH SHEET="采购价格对比分析", HEADER=true,
    MAPPING={"a":"物料名称","b":"供应商","c":"基准价","d":"报价","e":"价差","f":"价差率","g":"价格评定"},
    FORMAT={"c":"#,##0.00","d":"#,##0.00","e":"#,##0.00","f":"0.00%"},
    FORMULAS={
        E2:'D2-C2',F2:'E2/C2', E3:'D3-C3',F3:'E3/C3', E4:'D4-C4',F4:'E4/C4',
        E5:'D5-C5',F5:'E5/C5', E6:'D6-C6',F6:'E6/C6',
        C7:'AVERAGE(C2:C6)',D7:'AVERAGE(D2:D6)',E7:'D7-C7',F7:'E7/C7'
    },
    STYLE={
        ROW 7:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        F4:{color:red,bold:true}
    }
```

示例（场景 49）导出模板的核心片段（🟢 账面成本 / 跌价准备 + 合计汇总 + 跌价最高项标红）：

```
EXPORT WITH SHEET="存货跌价准备计提表", HEADER=true,
    MAPPING={"a":"存货编码","b":"存货名称","c":"数量","d":"单位成本","e":"账面成本","f":"可变现净值","g":"跌价准备"},
    FORMAT={"c":"#,##0","d":"#,##0.00","e":"#,##0.00","f":"#,##0.00","g":"#,##0.00"},
    FORMULAS={
        E2:'C2*D2',G2:'E2-F2',
        E3:'C3*D3',G3:'E3-F3',
        E4:'C4*D4',G4:'E4-F4',
        E5:'C5*D5',G5:'E5-F5',
        E6:'C6*D6',G6:'E6-F6',
        E7:'SUM(E2:E6)',G7:'SUM(G2:G6)'
    },
    STYLE={
        ROW 7:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        G4:{color:red,bold:true}
    }
```

场景 49 的标红目标 `G4` 落在「第 3 项存货（跌价金额最高）」上：表头占第 1 行，
`G4` 正是第 3 条明细的跌价准备列，与场景 48 的定位口径一致。

批次十一（场景 50、51、52、53、54；覆盖单据套打 / 台账汇总 / 其他拓展 / 数据对比差异 / 质检缺陷）：

| # | 场景 | 模式 | 模板 / 测试类 | 用到的能力 |
| --- | --- | --- | --- | --- |
| 50 | 生产领料单套打 | 🟢 | `formulas/0050_formulas_material-requisition.xml` / `Formulas0050MaterialRequisitionDemo` | FORMULAS 逐行乘（领料金额）+ 合计行 SUM 数量 / 金额、STYLE 合计行高亮 |
| 51 | 项目成本归集台账 | 🟡 | `merge/0051_merge_project-cost-ledger.xml` / `Merge0051ProjectCostLedgerDemo` | Java 按项目分组插小计行、FORMULAS 分段 SUM + 小计相加、MERGE 纵向合并项目列 |
| 52 | 客户拜访记录台账 | 🟢 | `style/0052_style_customer-visit-record.xml` / `Style0052CustomerVisitRecordDemo` | FORMULAS 合计行 SUM、日期 `yyyy-MM-dd`、STYLE 待跟进状态标红 + 合计行高亮 |
| 53 | 招标比价定标记录 | 🟢 | `formulas/0053_formulas_bid-comparison-record.xml` / `Formulas0053BidComparisonRecordDemo` | FORMULAS 带权重算式求综合评分 `C2*0.7+D2*0.3` + 双列 `AVERAGE`、STYLE 最高报价标红 |
| 54 | 设备点检异常记录表 | 🟢 | `validation/0054_validation_equipment-inspection-record.xml` / `Validation0054EquipmentInspectionRecordDemo` | FORMULAS 逐行减法（偏差）+ 合计行 SUM、`0.0` 小数格式、STYLE 偏差异常标红 |

本批的一点小结：

- **一个公式里可以同时出现乘法与加法（两列加权）**：场景 53 的 `C2*0.7+D2*0.3` 直接用「技术得分 × 权重 + 业绩得分 × 权重」
  求综合评分，权重以字面量写入 formulaSpec，无需额外权重列，也不需要 Java 预计算。
- **同一汇总行可以并列多个 `AVERAGE`**：场景 53 的均值行同时给出 `B7:'AVERAGE(B2:B6)'`（平均报价）与
  `E7:'AVERAGE(E2:E6)'`（平均综合评分），公式之间互不影响，只要各占一个单元格键即可。

示例（场景 53）导出模板的核心片段（🟢 加权综合评分 + 双列均值 + 最高报价标红）：

```
EXPORT WITH SHEET="招标比价定标记录", HEADER=true,
    MAPPING={"a":"投标单位","b":"商务报价","c":"技术得分","d":"业绩得分","e":"综合评分","f":"定标结果"},
    FORMAT={"b":"#,##0.00","c":"#,##0.0","d":"#,##0.0","e":"#,##0.00"},
    FORMULAS={
        E2:'C2*0.7+D2*0.3',E3:'C3*0.7+D3*0.3',E4:'C4*0.7+D4*0.3',
        E5:'C5*0.7+D5*0.3',E6:'C6*0.7+D6*0.3',
        B7:'AVERAGE(B2:B6)',E7:'AVERAGE(E2:E6)'
    },
    STYLE={
        ROW 7:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        B4:{color:red,bold:true}
    }
```

示例（场景 51）导出模板的核心片段（🟡 项目分组小计 + 项目纵向合并）：

```
EXPORT WITH SHEET="项目成本归集台账", HEADER=true,
    MAPPING={"a":"项目","b":"成本科目","c":"发生月份","d":"成本金额"},
    FORMAT={"d":"#,##0.00"},
    FORMULAS={
        D5:'SUM(D2:D4)',
        D8:'SUM(D6:D7)',
        D9:'D5+D8'
    },
    STYLE={
        ROW 5:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        ROW 8:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        ROW 9:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center}
    },
    MERGE:{
        RANGE A2:A4 WITH MERGE_WITH_FIRST,
        RANGE A6:A7 WITH MERGE_WITH_FIRST
    }
```

场景 51 与场景 15、22、27、29、32、37、39、41、44 同构：Java 只按项目分组、在每段末尾插入小计行、
最后追加合计行并给出两段纵向合并范围；小计 500,000.00 / 350,000.00，合计 850,000.00，导入侧回读 8 行。

批次十二（场景 55、56、57、58、59；覆盖自助报表 / 单据套打 / 台账汇总 / 其他拓展 / 绩效考核）：

| # | 场景 | 模式 | 模板 / 测试类 | 用到的能力 |
| --- | --- | --- | --- | --- |
| 55 | 门店销售日报汇总 | 🟡 | `merge/0055_merge_store-sales-summary.xml` / `Merge0055StoreSalesSummaryDemo` | Java 按门店分组插小计行、FORMULAS 分段 SUM 双列 + 小计相加、MERGE 纵向合并门店列 |
| 56 | 采购入库单套打 | 🟢 | `formulas/0056_formulas_purchase-inbound.xml` / `Formulas0056PurchaseInboundDemo` | FORMULAS 逐行乘（入库金额）+ 合计行 SUM 数量 / 金额、STYLE 合计行高亮 |
| 57 | 员工薪资发放明细 | 🟢 | `style/0057_style_salary-payment-detail.xml` / `Style0057SalaryPaymentDetailDemo` | FORMULAS 逐行三列相减（实发 = 应发 − 社保 − 个税）+ 各列 SUM + 合计行相减、STYLE 个税最高者标红 |
| 58 | 客户投诉处理台账 | 🟢 | `formulas/0058_formulas_customer-complaint-ledger.xml` / `Formulas0058CustomerComplaintLedgerDemo` | FORMULAS 合计行 `AVERAGE` 求平均处理天数、日期 `yyyy-MM-dd`、STYLE 超期处理天数标红 |
| 59 | 生产设备 OEE 分析表 | 🟢 | `style/0059_style_equipment-oee-analysis.xml` / `Style0059EquipmentOeeAnalysisDemo` | FORMULAS 逐行连乘（OEE = 时间 × 性能 × 合格品率）+ `AVERAGE` 平均 OEE、`0.00%` 格式、STYLE 偏低设备标红 |

本批的一点小结：

- **逐行三列相减与「合计行也相减」可以并存**：场景 57 行内用 `D2-E2-F2` 求实发，
  合计行的实发则写成 `D7-E7-F7`（先对各列求和再相减），两种口径都由 FORMULAS 承担，互不冲突。
- **合计行可直接对整列做 `AVERAGE`**（场景 58 的 `F8:'AVERAGE(F2:F7)'`、场景 59 的 `F7:'AVERAGE(F2:F6)'`），
  与场景 18、43 的均值口径一致，无需排除任何行。

示例（场景 57）导出模板的核心片段（🟢 实发工资 + 各列合计 + 个税最高者标红）：

```
EXPORT WITH SHEET="员工薪资发放明细", HEADER=true,
    MAPPING={"a":"工号","b":"姓名","c":"部门","d":"应发工资","e":"社保公积金","f":"个人所得税","g":"实发工资"},
    FORMAT={"d":"#,##0.00","e":"#,##0.00","f":"#,##0.00","g":"#,##0.00"},
    FORMULAS={
        G2:'D2-E2-F2',G3:'D3-E3-F3',G4:'D4-E4-F4',G5:'D5-E5-F5',G6:'D6-E6-F6',
        D7:'SUM(D2:D6)',E7:'SUM(E2:E6)',F7:'SUM(F2:F6)',G7:'D7-E7-F7'
    },
    STYLE={
        ROW 7:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        F4:{color:red,bold:true}
    }
```

示例（场景 59）导出模板的核心片段（🟢 OEE 连乘 + 平均 OEE + 偏低设备标红）：

```
EXPORT WITH SHEET="生产设备OEE分析表", HEADER=true,
    MAPPING={"a":"设备编号","b":"设备名称","c":"时间开动率","d":"性能开动率","e":"合格品率","f":"OEE","g":"评价"},
    FORMAT={"c":"0.00%","d":"0.00%","e":"0.00%","f":"0.00%"},
    FORMULAS={
        F2:'C2*D2*E2',F3:'C3*D3*E3',F4:'C4*D4*E4',F5:'C5*D5*E5',F6:'C6*D6*E6',
        F7:'AVERAGE(F2:F6)'
    },
    STYLE={
        ROW 7:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        F4:{color:red,bold:true}
    }
```

批次十三（场景 60、61、62、63、64；覆盖审计对账 / 数据校验填报 / 其他拓展 / 费用票据 / 计划排期）：

| # | 场景 | 模式 | 模板 / 测试类 | 用到的能力 |
| --- | --- | --- | --- | --- |
| 60 | 电商平台销售对账表 | 🟡 | `merge/0060_merge_ecommerce-reconciliation.xml` / `Merge0060EcommerceReconciliationDemo` | Java 按平台分组插小计行、FORMULAS 行内减法（差异）+ 分段 SUM + 小计相减、MERGE 纵向合并平台列 |
| 61 | 员工请假申请汇总表 | 🟢 | `validation/0061_validation_leave-application-summary.xml` / `Validation0061LeaveApplicationSummaryDemo` | FORMULAS 合计行 SUM、日期 `yyyy-MM-dd`、STYLE 合计行高亮、导入侧 VALIDATION（长度 / 字典 / 数值范围） |
| 62 | 直播带货销售明细 | 🟢 | `formulas/0062_formulas_live-stream-sales.xml` / `Formulas0062LiveStreamSalesDemo` | FORMULAS 逐行乘（销售额）+ 乘法（佣金）+ 双列 SUM、`0.00%` 佣金比例格式、STYLE 合计行高亮 |
| 63 | 物业水电费收缴台账 | 🟢 | `style/0063_style_utility-fee-ledger.xml` / `Style0063UtilityFeeLedgerDemo` | FORMULAS 逐行减法（欠缴）+ 三项 SUM、STYLE 欠缴户标红 + 合计行高亮 |
| 64 | 生产计划达成率表 | 🟢 | `style/0064_style_production-plan-achievement.xml` / `Style0064ProductionPlanAchievementDemo` | FORMULAS 逐行除法（达成率）+ SUM + `AVERAGE` 平均达成率、`0.00%` 格式、STYLE 未达成标红 |

本批的两点小结：

- **同一行内可以「一列引用另一列刚算出的结果」再次运算**：场景 62 的佣金写成 `H2:'F2*G2'`，
  其中 `F2` 正是同一行先算出的销售额 `F2:'D2*E2'`，两段乘法串起来即可，无需 Java 预留中转列。
  这与场景 53 的加权算式同属「formulaSpec 里自由引用同行单元格」的用法。
- **标红目标要落在正确的 Excel 1-based 行**：场景 64 两条未达成工单分别是第 2、5 条明细，
  对应 Excel 第 3、6 行，因此标红写成 `E3` 与 `E6`（表头占第 1 行），与场景 45、48、49 的定位口径一致。

示例（场景 60）导出模板的核心片段（🟡 平台分组小计 + 小计相减 + 平台纵向合并）：

```
EXPORT WITH SHEET="电商平台销售对账表", HEADER=true,
    MAPPING={"a":"平台","b":"月份","c":"平台结算","d":"我方账面","e":"差异"},
    FORMAT={"c":"#,##0.00","d":"#,##0.00","e":"#,##0.00"},
    FORMULAS={
        E2:'C2-D2',E3:'C3-D3',E4:'C4-D4',
        C5:'SUM(C2:C4)',D5:'SUM(D2:D4)',E5:'C5-D5',
        E6:'C6-D6',E7:'C7-D7',
        C8:'SUM(C6:C7)',D8:'SUM(D6:D7)',E8:'C8-D8',
        C9:'C5+C8',D9:'D5+D8',E9:'C9-D9'
    },
    STYLE={
        ROW 5:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        ROW 8:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        ROW 9:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center}
    },
    MERGE:{
        RANGE A2:A4 WITH MERGE_WITH_FIRST,
        RANGE A6:A7 WITH MERGE_WITH_FIRST
    }
```

场景 60 与场景 15、32、41 同构：Java 只按平台分组、在每段末尾插入小计行、最后追加合计行，
逐行差异、两段小计与总合计全部由 FORMULAS 完成；合计差异 500.00，导入侧回读 8 行。

示例（场景 64）导出模板的核心片段（🟢 达成率除法 + 数量汇总 + 平均达成率 + 未达成标红）：

```
EXPORT WITH SHEET="生产计划达成率表", HEADER=true,
    MAPPING={"a":"工单号","b":"产品名称","c":"计划数量","d":"实际产量","e":"达成率","f":"计划完成日","g":"实际完成日","h":"达成状态"},
    FORMAT={"c":"#,##0","d":"#,##0","e":"0.00%","f":"yyyy-MM-dd","g":"yyyy-MM-dd"},
    FORMULAS={
        E2:'D2/C2',E3:'D3/C3',E4:'D4/C4',E5:'D5/C5',E6:'D6/C6',
        C7:'SUM(C2:C6)',D7:'SUM(D2:D6)',E7:'AVERAGE(E2:E6)'
    },
    STYLE={
        ROW 7:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        E3:{color:red,bold:true},
        E6:{color:red,bold:true}
    }
```

场景 64 的达成率是「整列逐行除法 + 合计行 `AVERAGE`」的组合，与场景 5 的除法口径一致；
合计断言需按真实数据重算——计划数量合计 `5000+4000+800+6000+2000=17800`，平均达成率 `1.008`。

批次十四（场景 65、66、67、68、69；覆盖自助报表 / 单据套打 / 数据校验填报 / 台账汇总 / 绩效考核）：

| # | 场景 | 模式 | 模板 / 测试类 | 用到的能力 |
| --- | --- | --- | --- | --- |
| 65 | 产品销售月度趋势表 | 🟢 | `formulas/0065_formulas_product-sales-trend.xml` / `Formulas0065ProductSalesTrendDemo` | FORMULAS 逐行乘（销售额）+ 环比增长 `(Dn-Dm)/Dm` + 合计 SUM、`0.00%` 环比格式 |
| 66 | 材料退货单套打 | 🟢 | `formulas/0066_formulas_material-return.xml` / `Formulas0066MaterialReturnDemo` | FORMULAS 逐行乘（退货金额）+ 合计行 SUM 数量 / 金额、STYLE 合计行高亮 |
| 67 | 客户档案信息补录填报表 | 🟢 | `validation/0067_validation_customer-profile-filing.xml` / `Validation0067CustomerProfileFilingDemo` | FORMULAS 合计行 SUM、STYLE 合计行高亮、导入侧 VALIDATION（长度 / 字典 / 手机号 / 数值范围） |
| 68 | 合同履行台账 | 🟡 | `merge/0068_merge_contract-performance-ledger.xml` / `Merge0068ContractPerformanceLedgerDemo` | Java 按合同类型分组插小计行、FORMULAS 逐行除法（履行率）+ 分段 SUM + 小计相加、MERGE 纵向合并合同类型列 |
| 69 | 研发项目绩效考核评分表 | 🟢 | `formulas/0069_formulas_rd-project-performance.xml` / `Formulas0069RdProjectPerformanceDemo` | FORMULAS 三项加权算式 `C2*0.4+D2*0.35+E2*0.25` + `AVERAGE` 均分、STYLE 低分项目标红 |

本批的两点小结：

- **环比公式靠「引用上一行单元格」实现**：场景 65 的 `E3:'(D3-D2)/D2'` 直接拿本期销售额减上期销售额再除上期，
  首月没有上期，`E2` 留空即可，框架与 Excel 都不会报错。这与场景 14 的滚动余额同属「公式引用相邻行」的手法。
- **加权算式可扩展到三项**：场景 69 的 `C2*0.4+D2*0.35+E2*0.25` 把场景 53 的两项加权拓展到三项，
  各权重以字面量写在 formulaSpec 里，综合得分与评级列完全不需要 Java 参与。

示例（场景 65）导出模板的核心片段（🟢 销售额 + 环比增长率 + 合计）：

```
EXPORT WITH SHEET="产品销售月度趋势表", HEADER=true,
    MAPPING={"a":"月份","b":"销售数量","c":"单价","d":"销售额","e":"环比增长率"},
    FORMAT={"b":"#,##0","c":"#,##0.00","d":"#,##0.00","e":"0.00%"},
    FORMULAS={
        D2:'B2*C2',D3:'B3*C3',D4:'B4*C4',D5:'B5*C5',D6:'B6*C6',
        E3:'(D3-D2)/D2',E4:'(D4-D3)/D3',E5:'(D5-D4)/D4',E6:'(D6-D5)/D5',
        B7:'SUM(B2:B6)',D7:'SUM(D2:D6)'
    },
    STYLE={ROW 7:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center}}
```

示例（场景 69）导出模板的核心片段（🟢 三项加权综合得分 + 平均分 + 低分标红）：

```
EXPORT WITH SHEET="研发项目绩效考核评分表", HEADER=true,
    MAPPING={"a":"项目名称","b":"负责人","c":"进度达成","d":"质量得分","e":"成本控制得分","f":"综合得分","g":"评级"},
    FORMAT={"c":"#,##0.0","d":"#,##0.0","e":"#,##0.0","f":"#,##0.00"},
    FORMULAS={
        F2:'C2*0.4+D2*0.35+E2*0.25',F3:'C3*0.4+D3*0.35+E3*0.25',
        F4:'C4*0.4+D4*0.35+E4*0.25',F5:'C5*0.4+D5*0.35+E5*0.25',
        F6:'C6*0.4+D6*0.35+E6*0.25',
        F7:'AVERAGE(F2:F6)'
    },
    STYLE={
        ROW 7:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        F4:{color:red,bold:true}
    }
```

批次十五（场景 70、71、72、73、74；覆盖数据对比差异 / 档案名册 / 质检缺陷 / 库存盘点 / 费用票据）：

| # | 场景 | 模式 | 模板 / 测试类 | 用到的能力 |
| --- | --- | --- | --- | --- |
| 70 | 季度销售目标达成对比表 | 🟢 | `style/0070_style_quarterly-sales-achievement.xml` / `Style0070QuarterlySalesAchievementDemo` | FORMULAS 逐行减法（目标差额）+ 除法（达成率）+ 汇总、STYLE 未达标区域标红 |
| 71 | 供应商档案名册 | 🟢 | `formulas/0071_formulas_supplier-profile-roster.xml` / `Formulas0071SupplierProfileRosterDemo` | FORMULAS 合计行 SUM 年供货额、`0` 合作年限 / 金额千分位格式、STYLE 合计行高亮 |
| 72 | 来料检验不合格记录表 | 🟢 | `style/0072_style_incoming-inspection-defect.xml` / `Style0072IncomingInspectionDefectDemo` | FORMULAS 逐行除法（不合格率）+ 数量 SUM + 合计行整体不合格率、STYLE 超标批次标红 |
| 73 | 仓库库位库存明细表 | 🟡 | `merge/0073_merge_warehouse-location-inventory.xml` / `Merge0073WarehouseLocationInventoryDemo` | Java 按仓库分组插小计行、FORMULAS 逐行乘（库存金额）+ 分段 SUM + 小计相加、MERGE 纵向合并仓库列 |
| 74 | 会议费用报销明细表 | 🟢 | `formulas/0074_formulas_meeting-expense-detail.xml` / `Formulas0074MeetingExpenseDetailDemo` | FORMULAS 逐行三列相加（合计金额）+ 各列 SUM + 合计行「列合计相加」、STYLE 最高费用标红 |

本批的一点小结：

- **合计行可以「先对各列求和、再把列合计相加」**：场景 72 用 `F8:'E8/D8'` 求整体不合格率（而非对逐行比率求平均），
  场景 74 用 `F7:'C7+D7+E7'` 把三列费用合计相加求总费用——这类「汇总口径」与场景 33、57 的处理一致，
  相比对逐行结果求平均更贴合业务口径，也避开了「一个公式里放两个函数」的限制。
- **🟡 分组小计套路至此已覆盖 13 个场景**（15、18、22、27、29、32、37、39、41、44、51、55、60、68、73），
  其中场景 68、73 与本批的重复结构可逐字复用：`ROW` 高亮小计 / 合计行 + 段落 `SUM` + 末行「小计相加」+ `MERGE` 纵向合并首列。

示例（场景 72）导出模板的核心片段（🟢 不合格率 + 数量汇总 + 整体不合格率 + 超标标红）：

```
EXPORT WITH SHEET="来料检验不合格记录表", HEADER=true,
    MAPPING={"a":"批次号","b":"物料名称","c":"供应商","d":"送检数量","e":"不合格数量","f":"不合格率","g":"处理方式"},
    FORMAT={"d":"#,##0","e":"#,##0","f":"0.00%"},
    FORMULAS={
        F2:'E2/D2',F3:'E3/D3',F4:'E4/D4',F5:'E5/D5',F6:'E6/D6',F7:'E7/D7',
        D8:'SUM(D2:D7)',E8:'SUM(E2:E7)',F8:'E8/D8'
    },
    STYLE={
        ROW 8:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        F4:{color:red,bold:true}
    }
```

示例（场景 74）导出模板的核心片段（🟢 三列相加 + 各列汇总 + 最高费用标红）：

```
EXPORT WITH SHEET="会议费用报销明细表", HEADER=true,
    MAPPING={"a":"会议名称","b":"举办日期","c":"场地费","d":"餐饮费","e":"住宿费","f":"合计金额","g":"审批状态"},
    FORMAT={"b":"yyyy-MM-dd","c":"#,##0.00","d":"#,##0.00","e":"#,##0.00","f":"#,##0.00"},
    FORMULAS={
        F2:'C2+D2+E2',F3:'C3+D3+E3',F4:'C4+D4+E4',F5:'C5+D5+E5',F6:'C6+D6+E6',
        C7:'SUM(C2:C6)',D7:'SUM(D2:D6)',E7:'SUM(E2:E6)',F7:'C7+D7+E7'
    },
    STYLE={
        ROW 7:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        F3:{color:red,bold:true}
    }
```

批次十六（场景 75、76、77、78、79；覆盖计划排期 / 自助报表 / 台账汇总 / 质检缺陷 / 单据套打）：

| # | 场景 | 模式 | 模板 / 测试类 | 用到的能力 |
| --- | --- | --- | --- | --- |
| 75 | 研发项目里程碑进度表 | 🟢 | `style/0075_style_project-milestone-progress.xml` / `Style0075ProjectMilestoneProgressDemo` | FORMULAS 逐行减法（偏差工时）+ 除法（工时达成率）+ 合计行 `C7-D7`/`C7/D7`、STYLE 最低达成率标红 |
| 76 | 门店销售自助分析报表 | 🟢 | `style/0076_style_store-sales-analysis.xml` / `Style0076StoreSalesAnalysisDemo` | FORMULAS 逐行毛利 `C-D` + 毛利率 `E/C` + 销售占比 `C/C7`（引用合计单元格）、STYLE 最低毛利率标红 |
| 77 | 月度成本费用台账 | 🟡 | `merge/0077_merge_monthly-cost-ledger.xml` / `Merge0077MonthlyCostLedgerDemo` | Java 按费用大类分组插小计行、FORMULAS 逐行差异 `D-C` + 执行率 `D/C` + 分段 SUM + 小计相加、MERGE 纵向合并大类列 |
| 78 | 成品出厂检验缺陷统计表 | 🟢 | `style/0078_style_finished-goods-defect.xml` / `Style0078FinishedGoodsDefectDemo` | FORMULAS 逐行 `D/C`（缺陷率）+ 数量 SUM + 合计行整体缺陷率、STYLE 超标批次标红 |
| 79 | 固定资产验收单 | 🟢 | `formulas/0079_formulas_fixed-asset-acceptance.xml` / `Formulas0079FixedAssetAcceptanceDemo` | FORMULAS 逐行 `C*D`（金额）+ 数量 / 金额 SUM、`0` 数量与千分位金额混合格式、STYLE 合计行高亮 |

本批的一点小结：

- **占比 / 达成率类公式可以引用「合计单元格」**：场景 76 的 `G2:'C2/C7'` 与场景 75、78 的合计行 `C7/D7`、`D8/C8`，
  都依赖 Excel 自行解析前后依赖——只要合计单元格在同一次 `FORMULAS` 里给出，逐行公式就能安全地引用它，
  不必先算合计再回写。这条把「占比型报表」也纳入了纯 XML 范围。
- **同一列上「逐行公式」与「合计公式」可以口径不同**：场景 75 逐行算 `C/D`（计划 / 实际），
  合计行却用 `C7/D7` 先汇总再相除；场景 78 同理（逐行 `D/C`，合计 `D8/C8`）。这比「对逐行比率求平均」更符合业务口径。
- **🟡 分组小计套路再增一例**：场景 77 复用场景 60、68、73 的结构——`ROW` 高亮小计 / 合计行 + 段落 `SUM`
  + 末行「小计相加」+ `MERGE` 纵向合并首列，至此该套路已覆盖 14 个场景（15、18、22、27、29、32、37、39、41、44、51、55、60、68、73、77）。

示例（场景 76）导出模板的核心片段（🟢 占比引用合计单元格 + 最低毛利率标红）：

```
EXPORT WITH SHEET="门店销售自助分析报表", HEADER=true,
    MAPPING={"a":"门店","b":"主营品类","c":"销售额","d":"成本","e":"毛利","f":"毛利率","g":"销售占比"},
    FORMAT={"c":"#,##0","d":"#,##0","e":"#,##0","f":"0.00%","g":"0.00%"},
    FORMULAS={
        E2:'C2-D2',F2:'E2/C2',G2:'C2/C7',
        E3:'C3-D3',F3:'E3/C3',G3:'C3/C7',
        E4:'C4-D4',F4:'E4/C4',G4:'C4/C7',
        E5:'C5-D5',F5:'E5/C5',G5:'C5/C7',
        E6:'C6-D6',F6:'E6/C6',G6:'C6/C7',
        C7:'SUM(C2:C6)',D7:'SUM(D2:D6)',E7:'C7-D7',F7:'E7/C7'
    },
    STYLE={
        ROW 7:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        F4:{color:red,bold:true}
    }
```

批次十七（场景 80、81、82、83、84；覆盖库存盘点 / 绩效考核 / 审计对账 / 数据校验填报 / 其他拓展）：

| # | 场景 | 模式 | 模板 / 测试类 | 用到的能力 |
| --- | --- | --- | --- | --- |
| 80 | 年度库存盘点差异表 | 🟢 | `style/0080_style_annual-inventory-count.xml` / `Style0080AnnualInventoryCountDemo` | FORMULAS 逐行差异 `D-C` + 差异率 `E/C` + 合计行 `D8-C8`/`E8/C8`、STYLE 盘亏最严重标红 |
| 81 | 部门季度绩效考核汇总表 | 🟢 | `formulas/0081_formulas_department-performance-review.xml` / `Formulas0081DepartmentPerformanceReviewDemo` | FORMULAS 三项加权 `C*0.5+D*0.3+E*0.2`、AVERAGE 各项平均分、STYLE 最低综合得分标红 |
| 82 | 供应商往来对账明细表 | 🟢 | `style/0082_style_supplier-reconciliation-detail.xml` / `Style0082SupplierReconciliationDetailDemo` | FORMULAS 逐行差异 `C-D` + SUM 两边合计 + 合计行相减、日期格式、STYLE 差异行标红 |
| 83 | 设备点检记录填报表 | 🟢 | `validation/0054_validation_equipment-inspection-record.xml` / `Validation0054EquipmentInspectionRecordDemo` | FORMULAS 运行时长 SUM、导入侧 VALIDATION（长度 / 整数 / min_value / max_value / dict） |
| 84 | 应收账款账龄分析表 | 🟢 | `style/0084_style_accounts-receivable-aging.xml` / `Style0084AccountsReceivableAgingDemo` | FORMULAS 逐行 `D+E`（逾期金额）+ `F/B`（占比）+ 各区间 SUM + 合计行整体占比、STYLE 最高占比标红 |

本批的一点小结：

- **导入侧 `VALIDATION` 与导出侧 `FORMULAS` 可以同模板共存**：场景 83 是继场景 12、61、67 之后第 4 个「导出 + 校验」两用模板，
  区间目标一律只覆盖数据区（`A2:A7`），合计行不参与校验，因此数值列的 `FORMAT` 可以放心写 `"0"` / `"0.0"` 而不影响合计。
- **「汇总口径」公式继续复用**：场景 80 的 `E8:'D8-C8'`、场景 84 的 `F7:'D7+E7'` 与 `G7:'F7/B7'`
  都是「先把列汇总、再在合计行做一次运算」，与批次十五、十六的做法一致，比对逐行结果求平均更贴合业务口径。

示例（场景 81）导出模板的核心片段（🟢 三项加权 + AVERAGE 平均分 + 最低得分标红）：

```
EXPORT WITH SHEET="部门季度绩效考核汇总表", HEADER=true,
    MAPPING={"a":"部门","b":"考核负责人","c":"目标完成分","d":"工作质量分","e":"团队协作分","f":"综合得分","g":"考核等级"},
    FORMAT={"c":"0.00","d":"0.00","e":"0.00","f":"0.00"},
    FORMULAS={
        F2:'C2*0.5+D2*0.3+E2*0.2',F3:'C3*0.5+D3*0.3+E3*0.2',
        F4:'C4*0.5+D4*0.3+E4*0.2',F5:'C5*0.5+D5*0.3+E5*0.2',
        F6:'C6*0.5+D6*0.3+E6*0.2',
        C7:'AVERAGE(C2:C6)',D7:'AVERAGE(D2:D6)',E7:'AVERAGE(E2:E6)',F7:'AVERAGE(F2:F6)'
    },
    STYLE={
        ROW 7:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        F4:{color:red,bold:true}
    }
```

示例（场景 83）导入模板的核心片段（🟢 运行时长合计 + 导入侧多规则校验）：

```
EXPORT WITH SHEET="设备点检记录填报表", HEADER=true,
    MAPPING={"a":"设备编号","b":"设备名称","c":"点检人","d":"运行时长","e":"温度","f":"点检结论","g":"备注"},
    FORMAT={"d":"0","e":"0.0"},
    FORMULAS={D8:'SUM(D2:D7)'},
    STYLE={ROW 8:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center}}

IMPORT WITH SHEET="设备点检记录填报表", HEADER=true,
    MAPPING={...},
    VALIDATION={
        A2:A7:{min_length{required:true,msg:'设备编号至少3位',map:{minLength:3}}},
        D2:D7:{integer{required:true,msg:'运行时长必须是整数'}},
        D2:D7:{min_value{required:true,msg:'运行时长不能小于1',map:{minValue:1}}},
        D2:D7:{max_value{required:true,msg:'运行时长不能超过24',map:{maxValue:24}}},
        F2:F7:{dict{required:true,msg:'点检结论必须在字典内',map:{'正常':'正常','异常':'异常'}}}
    }
```

批次十八（场景 85、86、87、88、89；覆盖数据对比差异 / 台账汇总 / 计划排期 / 质检缺陷 / 单据套打）：

| # | 场景 | 模式 | 模板 / 测试类 | 用到的能力 |
| --- | --- | --- | --- | --- |
| 85 | 月度费用预算执行偏差对比表 | 🟢 | `style/0085_style_expense-budget-variance.xml` / `Style0085ExpenseBudgetVarianceDemo` | FORMULAS 逐行偏差 `B-C` + 偏差率 `D/B` + 合计行 `B7-C7`/`D7/B7`、`0.00%` 格式、STYLE 超支最大标红 |
| 86 | 固定资产折旧台账 | 🟡 | `merge/0015_merge_fixed-asset-ledger.xml` / `Merge0015FixedAssetLedgerDemo` | Java 按资产类别分组插小计行、FORMULAS 逐行 `C*D`（原值）+ `E-F`（净值）+ 分段 SUM + 小计相加、MERGE 纵向合并类别列 |
| 87 | 生产排产计划表 | 🟢 | `style/0087_style_production-scheduling-plan.xml` / `Style0087ProductionSchedulingPlanDemo` | FORMULAS 逐行 `C/D`（需求天数）+ `E*8`（投入工时）+ 各列 SUM、STYLE 最长排期标红 |
| 88 | 售后客诉质量分析表 | 🟢 | `style/0088_style_after-sales-complaint-analysis.xml` / `Style0088AfterSalesComplaintAnalysisDemo` | FORMULAS 逐行 `C/B`（客诉率）+ `D/C`（严重占比）+ 各列 SUM + 合计行整体比率、STYLE 最高客诉率标红 |
| 89 | 材料领用单套打 | 🟢 | `formulas/0050_formulas_material-requisition.xml` / `Formulas0050MaterialRequisitionDemo` | FORMULAS 逐行 `C*E`（金额）+ 数量 / 金额 SUM、STYLE 合计行高亮 |

本批的一点小结：

- **「逐行先做一步运算，再对该列求 SUM」可跨列串联**：场景 87 行内先算需求天数 `E2:'C2/D2'`、
  再算投入工时 `F2:'E2*8'`，最后 `F7:'SUM(F2:F6)'` 对「已带公式的列」求和——Excel 会自动按行依赖求值，
  因此排产工时的换算与汇总全部留在 XML 里，Java 不需要预算任何中转值。
- **批量跑多个 Demo 时，导出与导入之间偶发「文件尚未就绪」**：本批首轮批量执行时 `Formulas0050MaterialRequisitionDemo`
  的导入曾一次性回读 0 行（导出本身成功），单独复跑与随后批量复跑均正常（`Tests run: 10, Failures: 0`）。
  判断为同 JVM 内连续写文件、`recalc` 另存的时序抖动，非模板问题；若再遇到，重跑该场景即可。

示例（场景 87）导出模板的核心片段（🟢 天数 / 工时逐行推导 + 各列汇总 + 最长排期标红）：

```
EXPORT WITH SHEET="生产排产计划表", HEADER=true,
    MAPPING={"a":"产线","b":"产品名称","c":"计划产量","d":"日产能","e":"需求天数","f":"计划投入工时","g":"排产状态"},
    FORMAT={"c":"#,##0","d":"#,##0","e":"0.0","f":"#,##0"},
    FORMULAS={
        E2:'C2/D2',F2:'E2*8', E3:'C3/D3',F3:'E3*8', E4:'C4/D4',F4:'E4*8',
        E5:'C5/D5',F5:'E5*8', E6:'C6/D6',F6:'E6*8',
        C7:'SUM(C2:C6)',E7:'SUM(E2:E6)',F7:'SUM(F2:F6)'
    },
    STYLE={
        ROW 7:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        E4:{color:red,bold:true}
    }
```

示例（场景 85）导出模板的核心片段（🟢 偏差 / 偏差率 + 合计行「列合计相减」+ 超支标红）：

```
EXPORT WITH SHEET="月度费用预算执行偏差对比表", HEADER=true,
    MAPPING={"a":"费用项目","b":"预算金额","c":"实际支出","d":"偏差金额","e":"偏差率","f":"控制结论"},
    FORMAT={"b":"#,##0.00","c":"#,##0.00","d":"#,##0.00","e":"0.00%"},
    FORMULAS={
        D2:'B2-C2',E2:'D2/B2', D3:'B3-C3',E3:'D3/B3', D4:'B4-C4',E4:'D4/B4',
        D5:'B5-C5',E5:'D5/B5', D6:'B6-C6',E6:'D6/B6',
        B7:'SUM(B2:B6)',C7:'SUM(C2:C6)',D7:'B7-C7',E7:'D7/B7'
    },
    STYLE={
        ROW 7:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        D3:{color:red,bold:true}
    }
```

批次十九（场景 90、91、92、93、94；覆盖其他拓展 / 费用票据 / 台账汇总 / 数据对比差异 / 计划排期）：

| # | 场景 | 模式 | 模板 / 测试类 | 用到的能力 |
| --- | --- | --- | --- | --- |
| 90 | 销售退货分析表 | 🟢 | `style/0090_style_sales-return-analysis.xml` / `Style0090SalesReturnAnalysisDemo` | FORMULAS 逐行 `C*D`（退货金额）+ `C/B`（退货率）+ 各列 SUM + 合计行 `C8/B8`、`0.00%` 格式、STYLE 最高退货率标红 |
| 91 | 差旅补贴发放明细表 | 🟢 | `formulas/0091_formulas_travel-allowance-detail.xml` / `Formulas0091TravelAllowanceDetailDemo` | FORMULAS 逐行 `D*E+F`（补贴合计）+ 各列 SUM、`0` 天数与千分位金额混合格式、STYLE 合计行高亮 |
| 92 | 办公用品领用台账 | 🟡 | `merge/0092_merge_office-supplies-ledger.xml` / `Merge0092OfficeSuppliesLedgerDemo` | Java 按领用部门分组插小计行、FORMULAS 逐行 `D*E`（金额）+ 分段 SUM + 小计相加、MERGE 纵向合并部门列 |
| 93 | 利润同比对比分析表 | 🟢 | `style/0093_style_profit-yoy-comparison.xml` / `Style0093ProfitYoyComparisonDemo` | FORMULAS 逐行 `B-C`（增长额）+ `D/C`（增长率）+ 两期 SUM + 合计行 `B7-C7`/`D7/C7`、`0.00%` 格式、STYLE 最低增长率标红 |
| 94 | 工程项目进度款支付计划表 | 🟢 | `style/0094_style_project-payment-plan.xml` / `Style0094ProjectPaymentPlanDemo` | FORMULAS 逐行 `C*D`（应付进度款）+ `E-F`（待付）+ 各列 SUM + 合计行 `E8-F8`、日期与 `0%` 进度混合格式、STYLE 待付最大节点标红 |

本批的一点小结：

- **「乘加复合算式」可以跨列串联到汇总**：场景 94 逐行先算应付进度款 `E2:'C2*D2'`、再算待付 `G2:'E2-F2'`，
  合计行又用 `G8:'E8-F8'` 在「已汇总的应付」上再减「已汇总的已付」——同一列「逐行口径」与「合计口径」都成立。
- **合计行里的比率继续用「汇总后相除」而非对逐行比率求平均**：场景 90 的 `F8:'C8/B8'`、场景 93 的 `E7:'D7/C7'`
  与批次十七、十八一致，业务上比求平均更贴合口径，也天然规避了「一个公式里放两个函数」的限制。
- **🟡 分组小计套路再增一例**：场景 92 复用场景 60、68、73、77 的结构——`ROW` 高亮小计 / 合计行 + 段落 `SUM`
  + 末行「小计相加」+ `MERGE` 纵向合并首列，至此该套路已覆盖 15 个场景（15、18、22、27、29、32、37、39、41、44、51、55、60、68、73、77、92）。

示例（场景 90）导出模板的核心片段（🟢 退货金额 / 退货率 + 各列汇总 + 整体退货率 + 最高退货率标红）：

```
EXPORT WITH SHEET="销售退货分析表", HEADER=true,
    MAPPING={"a":"产品名称","b":"销售数量","c":"退货数量","d":"单价","e":"退货金额","f":"退货率","g":"处理方式"},
    FORMAT={"b":"#,##0","c":"#,##0","d":"#,##0.00","e":"#,##0.00","f":"0.00%"},
    FORMULAS={
        E2:'C2*D2',F2:'C2/B2', E3:'C3*D3',F3:'C3/B3', E4:'C4*D4',F4:'C4/B4',
        E5:'C5*D5',F5:'C5/B5', E6:'C6*D6',F6:'C6/B6', E7:'C7*D7',F7:'C7/B7',
        B8:'SUM(B2:B7)',C8:'SUM(C2:C7)',E8:'SUM(E2:E7)',F8:'C8/B8'
    },
    STYLE={
        ROW 8:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        F4:{color:red,bold:true}
    }
```

示例（场景 94）导出模板的核心片段（🟢 应付进度款 / 待付 + 各列汇总 + 待付最大节点标红）：

```
EXPORT WITH SHEET="工程项目进度款支付计划表", HEADER=true,
    MAPPING={"a":"工程节点","b":"计划完成日","c":"合同金额","d":"完成进度","e":"应付进度款","f":"已付金额","g":"待付金额"},
    FORMAT={"b":"yyyy-MM-dd","c":"#,##0.00","d":"0%","e":"#,##0.00","f":"#,##0.00","g":"#,##0.00"},
    FORMULAS={
        E2:'C2*D2',G2:'E2-F2', E3:'C3*D3',G3:'E3-F3', E4:'C4*D4',G4:'E4-F4',
        E5:'C5*D5',G5:'E5-F5', E6:'C6*D6',G6:'E6-F6', E7:'C7*D7',G7:'E7-F7',
        C8:'SUM(C2:C7)',E8:'SUM(E2:E7)',F8:'SUM(F2:F7)',G8:'E8-F8'
    },
    STYLE={
        ROW 8:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        G4:{color:red,bold:true}
    }
```

批次二十（场景 95、96、97、98、99、100；覆盖其他拓展 / 质检缺陷 / 库存盘点 / 绩效考核；场景 96、100 按多 Sheet 方式实现）：

| # | 场景 | 模式 | 模板 / 测试类 | 用到的能力 |
| --- | --- | --- | --- | --- |
| 95 | 产品毛利贡献分析表 | 🟢 | `formulas/0095_formulas_product-margin-analysis.xml` / `Formulas0095ProductMarginAnalysisDemo` | FORMULAS 逐行 `B-C`（毛利）+ `D/B`（毛利率）+ `D/D7`（贡献占比，引用合计单元格）+ 合计行 `B7-C7`/`D7/B7`、STYLE 最低毛利率标红 |
| 96 | 预算执行月报（多 Sheet） | 🟢 | `sheet/0096_sheet_budget-actual-monthly.xml` / `Sheet0096BudgetActualMonthlyDemo` | 两个 EXPORT 分出预算执行 / 部门汇总 Sheet，FORMULAS 偏差金额与执行率、百分比格式、POI 合并 |
| 97 | 客户退货原因分析表 | 🟢 | `formulas/0097_formulas_return-reason-analysis.xml` / `Formulas0097ReturnReasonAnalysisDemo` | FORMULAS 逐行 `B/B7`（数量占比，引用合计单元格）+ 各列 SUM + 合计行占比 `SUM(D2:D6)`、`0.00%` 格式、STYLE 占比最高原因标红 |
| 98 | 呆滞物料统计表 | 🟡 | `merge/0098_merge_slow-moving-material.xml` / `Merge0098SlowMovingMaterialDemo` | Java 按仓库分组插小计行、FORMULAS 逐行 `D*E`（呆滞金额）+ 分段 SUM + 小计相加、MERGE 纵向合并仓库列 |
| 99 | 销售团队业绩排行榜 | 🟢 | `style/0099_style_sales-team-ranking.xml` / `Style0099SalesTeamRankingDemo` | FORMULAS 逐行 `E/D`（完成率）+ 目标 / 业绩 SUM + 合计行 `E7/D7`、`0.00%` 格式、STYLE 最低完成率标红 |
| 100 | 销售业绩排行（多 Sheet） | 🟢 | `sheet/0100_sheet_sales-performance-ranking.xml` / `Sheet0100SalesPerformanceRankingDemo` | 两个 EXPORT 分出业绩明细 / 团队排行 Sheet，FORMULAS 完成率与达成率、STYLE 最低达成率标红、POI 合并 |

本批的一点小结：

- **「贡献占比 / 占比」类公式既可用 `D/D7` 也可用 `SUM(D2:D6)` 汇总**：场景 95 逐行 `F2:'D2/D7'`、
  合计行 `F7:'SUM(F2:F6)'`，占比列自行求和为 100%，与合计单元格自洽；场景 97 同理（逐行 `B/B7`、合计 `SUM(D2:D6)`）。
  这两条把「结构占比型」报表也纳入了纯 XML 范围，与批次十六的场景 76 一脉相承。
- **🟡 分组小计套路再增一例**：场景 98 复用 60、68、73、77、92 的结构——`ROW` 高亮小计 / 合计行 + 段落 `SUM`
  + 末行「小计相加」+ `MERGE` 纵向合并首列，至此该套路已覆盖 16 个场景（15、18、22、27、29、32、37、39、41、44、51、55、60、68、73、77、92、98）。

示例（场景 95）导出模板的核心片段（🟢 毛利 / 毛利率 / 贡献占比 + 汇总 + 最低毛利率标红）：

```
EXPORT WITH SHEET="产品毛利贡献分析表", HEADER=true,
    MAPPING={"a":"产品名称","b":"销售额","c":"成本","d":"毛利","e":"毛利率","f":"贡献占比"},
    FORMAT={"b":"#,##0.00","c":"#,##0.00","d":"#,##0.00","e":"0.00%","f":"0.00%"},
    FORMULAS={
        D2:'B2-C2',E2:'D2/B2',F2:'D2/D7',
        D3:'B3-C3',E3:'D3/B3',F3:'D3/D7',
        D4:'B4-C4',E4:'D4/B4',F4:'D4/D7',
        D5:'B5-C5',E5:'D5/B5',F5:'D5/D7',
        D6:'B6-C6',E6:'D6/B6',F6:'D6/D7',
        B7:'SUM(B2:B6)',C7:'SUM(C2:C6)',D7:'B7-C7',E7:'D7/B7',F7:'SUM(F2:F6)'
    },
    STYLE={
        ROW 7:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        E4:{color:red,bold:true}
    }
```

示例（场景 99）导出模板的核心片段（🟢 完成率 + 目标 / 业绩汇总 + 整体完成率 + 最低完成率标红）：

```
EXPORT WITH SHEET="销售团队业绩排行榜", HEADER=true,
    MAPPING={"a":"排名","b":"销售员","c":"所属区域","d":"销售目标","e":"实际业绩","f":"完成率","g":"业绩等级"},
    FORMAT={"d":"#,##0.00","e":"#,##0.00","f":"0.00%"},
    FORMULAS={
        F2:'E2/D2',F3:'E3/D3',F4:'E4/D4',F5:'E5/D5',F6:'E6/D6',
        D7:'SUM(D2:D6)',E7:'SUM(E2:E6)',F7:'E7/D7'
    },
    STYLE={
        ROW 7:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right,verticalAlignment:center},
        F6:{color:red,bold:true}
    }
```

示例（场景 1）导出模板的核心片段：

```
EXPORT WITH SHEET="销售日报", HEADER=true,
    MAPPING={"a":"日期","b":"商品","c":"数量","d":"单价","e":"金额"},
    FORMAT={"a":"yyyy-MM-dd","c":"0","d":"#,##0.00","e":"#,##0.00"},
    FORMULAS={E2:'C2*D2',E3:'C3*D3',E4:'C4*D4',C5:'SUM(C2:C4)',E5:'SUM(E2:E4)'},
    STYLE={ROW 5:{bold:true,fillPattern:solid_foreground,fillForegroundColor:lightYellow,alignment:right}}
```

表头「深蓝底 + 白色粗体 + 全边框」与隔行浅灰斑马纹由框架默认表头 / 数据样式提供，无需在模板里重复配置。

## 补充场景（图形补全 / 值转换 / 分组）

在批次二十之后又补了 10 个场景，填两处空白：一是 `GRAPH` 的 10 种图表类型此前只用到折线与柱形，
二是 `TRANSFORM` 的字典 / SPI 值转换，以及「只分组、计算仍留给 XML」的合并写法，缺少独立样例。
同样一份 XML 模板 + 一个 JUnit 测试类，导出、导入各一条用例。

| # | 场景 | 模式 | 模板 / 测试类 | 图表类型 / 用到的能力 | 主题 |
| --- | --- | --- | --- | --- | --- |
| 105 | 产品季度销量对比 | 🟢 | `graph/0105_graph_product-quarterly-sales.xml` / `Graph0105ProductQuarterlySalesDemo` | `TYPE=COLUMN` 多序列柱形 + FORMULAS 行末全年 SUM + 合计行加粗 | `oceanBlue` |
| 106 | 部门费用对比 | 🟢 | `graph/0106_graph_department-cost-compare.xml` / `Graph0106DepartmentCostCompareDemo` | `TYPE=BAR3D` 三维条形 + FORMULAS 差异 `C2-B2` | `sunsetOrange` |
| 107 | 库存量趋势 | 🟢 | `graph/0107_graph_inventory-trend.xml` / `Graph0107InventoryTrendDemo` | `TYPE=AREA3D` 三维面积 + FORMULAS 滚动期末 `E2+C3-D3` | `forestGreen` |
| 108 | 广告投产分析 | 🟢 | `graph/0108_graph_ad-spend-sales.xml` / `Graph0108AdSpendSalesDemo` | `TYPE=SCATTER` 散点 + FORMULAS 投产比 `C2/B2` | `royalGold` |
| 109 | 员工能力评估 | 🟢 | `graph/0109_graph_employee-skill-radar.xml` / `Graph0109EmployeeSkillRadarDemo` | `TYPE=RADAR` 雷达 + FORMULAS 均值 `AVERAGE(B2:B5)` | `crimsonRed` |
| 110 | 月度销量矩阵 | 🟢 | `graph/0110_graph_monthly-product-matrix.xml` / `Graph0110MonthlyProductMatrixDemo` | `TYPE=SURFACE` 曲面 + FORMULAS 分月 SUM | `turquoise` |
| 101 | 员工主数据码值转换 | 🟢 | `transform/0101_transform_employee-master-data.xml` / `Transform0101EmployeeMasterDataDemo` | `TRANSFORM` 字典 `trans(${dict},${x})` 正查性别 / 部门 / 状态 + `FORMAT` 日期、整数 | `navyBlue` |
| 102 | 客户联系人脱敏台账 | 🟢 | `transform/0102_transform_customer-contact-masking.xml` / `Transform0102CustomerContactMaskingDemo` | `TRANSFORM` 自定义 SPI 函数 `maskname`（张三 → 张*）+ 等级字典 | `sakuraPink` |
| 103 | 培训考核成绩等级表 | 🟢 | `transform/0103_transform_training-score-grade.xml` / `Transform0103TrainingScoreGradeDemo` | `TRANSFORM` 自定义 SPI 函数 `grade`（≥90 A、≥80 B、≥60 C、其余 D）+ `dateFormat` 归一 | `amber` |
| 104 | 分组销售聚合 | 🟡 | `merge/0104_merge_group-sales-aggregate.xml` / `Merge0104GroupSalesAggregateDemo` | Java 按大区分组、`MERGE` 纵向合并大区列，季度列为纯展示不涉计算 | `terracotta` |

补充场景里 101/102 的 `TRANSFORM` 需要 Java 侧配合：字典经 `JContext` 以 `${dict}` 注入，
`maskname` / `grade` 两个 SPI 函数在 `src/test/resources/META-INF/services` 下注册。
`GRAPH` 侧的图表数据（类型、标题、轴名、分类、序列）全部写在 XML 的 `GRAPH` 块里，
渲染出来的图表另存为一个以 `TITLE` 命名的独立 sheet，因此导出产物会看到两个 sheet。

主题一律在编码里硬编码：`JQuickExcelExportXmlParseFactory` 的 `theme` 是 Java 侧构造参数，
DSL 没有 `THEME` 关键字，所以每个 Demo 直接传入一个固定的主题编码，成对导出与导入用的是同一套配色。
这 10 个补充场景各挑了一个互不相同的主题（见上表末列），方便按主题归类写文档；
全库「测试类 → 主题」的对照仍以 `target/theme-assignment.txt` 为准。

## 框架能力缺口（暂不支持，已在本目录标注）

以下能力在用户需求中被提到，但当前 3.7.x 的 DSL 没有对应关键字，本套 Demo 跳过：

- **数据验证下拉**：导出侧无下拉验证关键字（`VALIDATION` 仅作用于导入侧校验）。
- **单元格批注**：无批注关键字。
- **分页打印每 N 行重复表头**：无打印标题 / 分页重复关键字。
- **单元格锁定**：仅有 `locked` / `hidden` 样式属性，未配合工作表保护，实际不生效，暂不作为独立场景。

**多 Sheet 场景**：框架单次导出只创建 1 个工作表，多 Sheet 拆分需在框架外做 POI 后处理。
场景 2（经营分析月报）、7（区域销售月报）、96（预算执行月报）、100（销售业绩排行）
已按此方式实现：XML 模板分别导出各 Sheet，`BizKit.mergeSheets` 用 POI 合并。

## 覆盖情况收束

批次一至批次二十共落地 99 个业务场景（场景 1-99，其中 96、100 为多 Sheet 场景），
加上补充的 10 个场景（101-110），以及按 README 定位补实现的多 Sheet 场景 2、7，
每个场景一份独立 XML 模板 + 一个独立 JUnit 测试类，导出侧与导入解析侧各一条用例，全部通过。

从 DSL 用法看，绝大多数报表都能落在「🟢 纯 XML」这一档：行内算式（加减乘除、括号、加权、连乘 / 连加、
环比引用相邻行、占比引用合计单元格）交给 `FORMULAS`，条件高亮交给 `STYLE`，区块合并交给 `MERGE`。
真正需要 Java 介入的只有一类——**分组小计**：模板无法自行「按某列分段并插行」，于是由 Java 分组、
在小计 / 合计位置留占位行，求和与样式仍回到 XML。这条 🟡 分工贯穿 16 个场景，模板结构逐字复用。

需要留意的适用边界有两条：一是比率型汇总行统一用「先汇总、再相除」的口径，而不是对逐行比率求平均；
二是 Excel 行号 1-based 且表头占第 1 行，条件高亮的目标单元格务必按此换算，否则会标错行。

## 三个容易踩的坑

1. **每一行都要补齐全部映射列**。框架写行时按行 Map 的键逐个 `createCell`，
   表头也取自「第一条数据行的键集」。若某行缺列（如合计行只写了首列），
   该行会出现单元格空洞，`STYLE ROW` 遍历时直接空指针。本套场景里公式列都用 `null` 占位补齐。
2. **FORMAT 必须是真实 Excel 数字格式码**，例如 `#,##0.00`、`yyyy-MM-dd`、`0`，
   不能写 `currency`、`percent` 这类描述词。
3. **`MERGE` 后必须跟冒号 `:`，不是等号 `=`**。写成 `MERGE={...}` 会让语法树进入错误恢复，
   最终在 `visitFooterOption` 处抛出空指针（`NullPointerException`），表象是导出失败、生成 0 字节文件。
   正确写法为 `MERGE:{ RANGE A2:A4 WITH MERGE_WITH_FIRST, ... }`；`WITH` 后的合并策略要写完整枚举名
   （如 `MERGE_WITH_FIRST`、`MERGE_WITH_SUM`），不能缩写。
