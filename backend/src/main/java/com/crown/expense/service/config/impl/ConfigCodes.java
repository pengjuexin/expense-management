/**
 * 配置存储使用的稳定业务编码与页面显示名称之间的转换。
 */
package com.crown.expense.service.config.impl;


import com.crown.expense.common.Java8Compat;
import java.util.Locale;

final class ConfigCodes {
    private ConfigCodes() { }

    /** 把设计器里的条件字段名称转换为稳定字段编码。 */
    static String fieldCode(String field) {
        String value = field == null ? "" : field.trim();
        switch (value) {
            case "金额": return "document_amount";
            case "所属部门": return "document_department";
            case "账套": return "document_account_set";
            case "费用类型": return "form_fee_type";
            default:
                return value.startsWith("document_") || value.startsWith("form.")
                        ? value : "form." + value;
        }
    }

    /** 把稳定字段编码还原为页面显示名称。 */
    static String fieldLabel(String code, String snapshot) {
        if (code == null || Java8Compat.isBlank(code)) return snapshot == null ? "" : snapshot;
        switch (code) {
            case "document_amount": return "金额";
            case "document_department": return "所属部门";
            case "document_account_set": return "账套";
            case "form_fee_type": return "费用类型";
            default:
                return code.startsWith("form.")
                        ? (snapshot == null || Java8Compat.isBlank(snapshot) ? code.substring("form.".length()) : snapshot)
                        : (snapshot == null ? code : snapshot);
        }
    }

    /** 条件运算符名称转编码。 */
    static String operatorCode(String operator) {
        String value = operator == null ? "" : operator.trim();
        switch (value) {
            case "大于": case "GT": return "GT";
            case "大于等于": case "GTE": return "GTE";
            case "小于": case "LT": return "LT";
            case "小于等于": case "LTE": return "LTE";
            case "等于": case "EQ": return "EQ";
            case "不等于": case "NE": return "NE";
            case "包含": case "CONTAINS": return "CONTAINS";
            default: return value;
        }
    }

    /** 条件运算符编码还原为页面名称。 */
    static String operatorLabel(String code) {
        if (code == null) return "";
        switch (code.toUpperCase(Locale.ROOT)) {
            case "GT": return "大于";
            case "GTE": return "大于等于";
            case "LT": return "小于";
            case "LTE": return "小于等于";
            case "EQ": return "等于";
            case "NE": return "不等于";
            case "CONTAINS": return "包含";
            default: return code;
        }
    }

    /** 节点类型编码：设计器只使用小写 type，数据库保存大写枚举。 */
    static String nodeType(String type) {
        return type == null ? "" : type.trim().toUpperCase(Locale.ROOT);
    }

    /** 节点类型还原为设计器使用的小写值。 */
    static String nodeTypeLabel(String type) {
        return type == null ? "" : type.trim().toLowerCase(Locale.ROOT);
    }

    /** 条件值类型推断。 */
    static String valueType(String fieldCode, Object value) {
        if ("document_amount".equals(fieldCode) || "form.amount".equals(fieldCode)
                || "form.totalAmount".equals(fieldCode)) return "NUMBER";
        if (value != null && value.toString().matches("-?\\d+(\\.\\d+)?")) return "NUMBER";
        return "TEXT";
    }
}
