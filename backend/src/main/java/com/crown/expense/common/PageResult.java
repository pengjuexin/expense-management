package com.crown.expense.common;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/** 查询分页的统一返回结构。 */
@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY)
public final class PageResult<T> {
    @JsonProperty("pageNum")
    private final int pageNum;
    @JsonProperty("pageSize")
    private final int pageSize;
    @JsonProperty("total")
    private final long total;
    @JsonProperty("records")
    private final List<T> records;

    public PageResult(int pageNum, int pageSize, long total, List<T> records) {
        this.pageNum = pageNum;
        this.pageSize = pageSize;
        this.total = total;
        this.records = records;
    }

    public int pageNum() { return pageNum; }

    public int pageSize() { return pageSize; }

    public long total() { return total; }

    public List<T> records() { return records; }
}
