/**
 * 单据列表查询条件；筛选在 SQL 层完成，避免前端只过滤当前页。
 */
package com.crown.expense.service.document;

public record DocumentQuery(String type, String documentNo, String businessType, String summary, String status) {
    public static DocumentQuery of(String type) {
        return new DocumentQuery(type, null, null, null, null);
    }

    public DocumentQuery normalizedType() {
        return new DocumentQuery(upper(type), blankToNull(documentNo), blankToNull(businessType),
                blankToNull(summary), blankToNull(status));
    }

    private static String upper(String value) {
        return value == null || value.isBlank() ? null : value.trim().toUpperCase();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
