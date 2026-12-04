package com.crown.expense.common;

import java.util.List;

/** 查询分页的统一返回结构。 */
public record PageResult<T>(int pageNum, int pageSize, long total, List<T> records) {
}
