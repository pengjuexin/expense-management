/**
 * 单据列表查询条件；筛选在 SQL 层完成，避免前端只过滤当前页。
 */
package com.crown.expense.service.document;

import com.crown.expense.common.Java8Compat;

public final class DocumentQuery {
    private final String type;
    private final String documentNo;
    private final String businessType;
    private final String summary;
    private final String status;

    public DocumentQuery(String type, String documentNo, String businessType, String summary, String status) {
        this.type = type;
        this.documentNo = documentNo;
        this.businessType = businessType;
        this.summary = summary;
        this.status = status;
    }

    public static DocumentQuery of(String type) {
        return new DocumentQuery(type, null, null, null, null);
    }

    public String type() { return type; }

    public String documentNo() { return documentNo; }

    public String businessType() { return businessType; }

    public String summary() { return summary; }

    public String status() { return status; }

    public DocumentQuery normalizedType() {
        return new DocumentQuery(upper(type), blankToNull(documentNo), blankToNull(businessType),
                blankToNull(summary), blankToNull(status));
    }

    private static String upper(String value) {
        return value == null || Java8Compat.isBlank(value) ? null : value.trim().toUpperCase();
    }

    private static String blankToNull(String value) {
        return value == null || Java8Compat.isBlank(value) ? null : value.trim();
    }
}
