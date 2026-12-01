/**
 * 项目源码模块：实现文件名所示的页面、组件或基础功能。
 */
package com.crown.expense.security;

import java.security.Principal;

/** Implement this in the JumpBase/BBIP authentication adapter to pass a verified tenant identity. */
public interface ActorIdentity extends Principal {
    String displayName();
    String organizationId();
}
