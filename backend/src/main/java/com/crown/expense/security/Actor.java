/**
 * 当前请求操作者的数据模型。
 */
package com.crown.expense.security;

    /** 执行业务处理；关键参数：id、name、organizationId。 */
public record Actor(String id, String name, String organizationId) { }
