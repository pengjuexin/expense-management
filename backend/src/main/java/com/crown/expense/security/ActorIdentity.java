/**
 * 从 HTTP 请求解析的操作者身份。
 */
package com.crown.expense.security;

import java.security.Principal;

/** Implement this in the JumpBase/BBIP authentication adapter to pass a verified tenant identity. */
public interface ActorIdentity extends Principal {
    String displayName();
    String organizationId();
}
