/**
 * 当前请求操作者的数据模型。
 */
package com.crown.expense.security;

/** 执行业务处理；关键参数：id、name、organizationId。 */
public final class Actor {
    private final String id;
    private final String name;
    private final String organizationId;

    public Actor(String id, String name, String organizationId) {
        this.id = id;
        this.name = name;
        this.organizationId = organizationId;
    }

    public String id() { return id; }

    public String name() { return name; }

    public String organizationId() { return organizationId; }
}
