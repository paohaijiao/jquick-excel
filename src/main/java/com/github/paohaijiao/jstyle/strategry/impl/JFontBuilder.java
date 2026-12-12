package com.github.paohaijiao.jstyle.strategry.impl;

import com.github.paohaijiao.color.JColorEnum;
import com.github.paohaijiao.font.JFont;
import com.github.paohaijiao.jstyle.model.JRowStyle;
import com.github.paohaijiao.util.JCellStyleCache;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.DefaultIndexedColorMap;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;

import java.math.BigDecimal;
import java.util.HashMap;

public class JFontBuilder {


    protected void buildFont(CellStyle cellStyle, Font font, HashMap<String, Object> map) {
        buildFont(null, cellStyle, font, map);
    }

    protected void buildFont(Workbook workbook, CellStyle cellStyle, Font font, HashMap<String, Object> map) {
        if (null == font || null == map || map.size() == 0) {
            return;
        }
        if (workbook != null && font instanceof XSSFFont && hasFontOverride(map)) {
            final Font source = font;
            String fontKey = "FONT_" + font.getIndex() + "_" + fontOverrideKey(map);
            font = JCellStyleCache.getOrCreateFont(workbook, fontKey, wb -> {
                XSSFFont created = (XSSFFont) wb.createFont();
                XSSFFont origin = (XSSFFont) source;
                created.setFontName(origin.getFontName());
                created.setFontHeightInPoints(origin.getFontHeightInPoints());
                created.setBold(origin.getBold());
                created.setItalic(origin.getItalic());
                created.setUnderline(origin.getUnderline());
                created.setStrikeout(origin.getStrikeout());
                created.setTypeOffset(origin.getTypeOffset());
                // 只有在本次没有显式指定 color 时才继承原色：
                // 否则 XSSF 会同时写出 rgb + indexed，而 rgb 优先级更高，
                // 把 XML 里声明的 red / green / darkGreen 覆盖成主题色。
                if (map.get(JRowStyle.color) == null && map.get("colorRgb") == null) {
                    XSSFColor color = origin.getXSSFColor();
                    if (color != null) {
                        created.setColor(color);
                    } else {
                        created.setColor(origin.getColor());
                    }
                }
                return created;
            });
        } else if (hasFontOverride(map)) {
            // 没有 workbook 可用于克隆字体时，直接改 font 会污染被主题缓存共享的字体对象，
            // 使同一主题下所有单元格一起变色。此时不写字体，交由 RANGE/CELL 样式另行走克隆路径。
            cellStyle.setFont(font);
            return;
        }
        if (map.get(JRowStyle.bold) != null) {
            Boolean bold = (Boolean) map.get(JRowStyle.bold);
            font.setBold(bold);
        }
        if (map.get(JRowStyle.fontName) != null) {
            String fontName = (String) map.get(JRowStyle.fontName);
            font.setFontName(fontName);
        }
        if (null != map.get(JRowStyle.fontHeightInPoints)) {
            BigDecimal fontHeightInPoints = (BigDecimal) map.get(JRowStyle.fontHeightInPoints);
            font.setFontHeightInPoints(fontHeightInPoints.shortValue());
        }
        if (null != map.get(JRowStyle.fontHeight)) {
            BigDecimal fontHeight = (BigDecimal) map.get(JRowStyle.fontHeight);
            font.setFontHeight(fontHeight.shortValue());
        }
        if (null != map.get(JRowStyle.bold)) {
            Boolean bold = (Boolean) map.get(JRowStyle.bold);
            font.setBold(bold);
        }
        if (null != map.get(JRowStyle.italic)) {
            Boolean italic = (Boolean) map.get(JRowStyle.italic);
            font.setItalic(italic);
        }
        if (null != map.get(JRowStyle.underLine)) {
            String type = (String) map.get(JRowStyle.underLine);
            JFont jFont = JFont.nameOf(type);
            font.setUnderline(jFont.getCode().byteValue());
        }
        if (null != map.get(JRowStyle.color)) {
            String color = (String) map.get(JRowStyle.color);
            JColorEnum colorEnum = JColorEnum.codeOf(color);
            font.setColor(colorEnum.getIndexedColor().getIndex());
        }
        if (map.get("colorRgb") != null && font instanceof XSSFFont) {
            String rgb = (String) map.get("colorRgb");
            ((XSSFFont) font).setColor(new XSSFColor(parseRgb(rgb), new DefaultIndexedColorMap()));
        }
        if (null != map.get(JRowStyle.strikeout)) {
            Boolean strikeout = (Boolean) map.get(JRowStyle.strikeout);
            font.setStrikeout(strikeout);
        }
        cellStyle.setFont(font);

    }

    private boolean hasFontOverride(HashMap<String, Object> map) {
        String[] fontKeys = {JRowStyle.bold, JRowStyle.fontName, JRowStyle.fontHeightInPoints,
                JRowStyle.fontHeight, JRowStyle.italic, JRowStyle.underLine,
                JRowStyle.color, "colorRgb", JRowStyle.strikeout};
        for (String key : fontKeys) {
            if (map.get(key) != null) {
                return true;
            }
        }
        return false;
    }

    private String fontOverrideKey(HashMap<String, Object> map) {
        String[] fontKeys = {JRowStyle.bold, JRowStyle.fontName, JRowStyle.fontHeightInPoints,
                JRowStyle.fontHeight, JRowStyle.italic, JRowStyle.underLine,
                JRowStyle.color, "colorRgb", JRowStyle.strikeout};
        StringBuilder builder = new StringBuilder();
        for (String key : fontKeys) {
            builder.append(key).append('=').append(map.get(key)).append('|');
        }
        return builder.toString();
    }

    private byte[] parseRgb(String value) {
        String rgb = value.trim();
        if (rgb.startsWith("#")) {
            rgb = rgb.substring(1);
        }
        if (rgb.length() == 6) {
            rgb = "FF" + rgb;
        }
        if (rgb.length() != 8) {
            throw new IllegalArgumentException("colorRgb should be 6 or 8 hex characters: " + value);
        }
        byte[] bytes = new byte[4];
        for (int i = 0; i < 4; i++) {
            bytes[i] = (byte) Integer.parseInt(rgb.substring(i * 2, i * 2 + 2), 16);
        }
        return bytes;
    }

}
