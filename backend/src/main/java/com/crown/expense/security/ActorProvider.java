/**
 * 从请求上下文读取当前操作者。
 */
package com.crown.expense.security;


import com.crown.expense.common.Java8Compat;
import com.crown.expense.common.ApiException;
import javax.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.Principal;

@Component
public class ActorProvider {
    private final boolean allowDevelopmentHeaders;
    private final String defaultOrganizationId;

    public ActorProvider(@Value("${app.auth.allow-development-headers:false}") boolean allowDevelopmentHeaders,
                         @Value("${app.auth.default-organization-id:1}") String defaultOrganizationId) {
        this.allowDevelopmentHeaders = allowDevelopmentHeaders;
        this.defaultOrganizationId = defaultOrganizationId;
    }

    /** 执行业务处理；关键参数：request。 */
    public Actor current(HttpServletRequest request) {
        Principal principal = request.getUserPrincipal();
        if (principal != null) {
            if (principal instanceof ActorIdentity) {
                ActorIdentity identity = (ActorIdentity) principal;
                return new Actor(identity.getName(), identity.displayName(), identity.organizationId());
            }
            String id = principal.getName();
            return new Actor(id, id, defaultOrganizationId);
        }
        if (allowDevelopmentHeaders) {
            String id = request.getHeader("X-User-Id");
            if (id == null || Java8Compat.isBlank(id)) id = "demo.applicant";
            String name = request.getHeader("X-User-Name");
            if (name != null && !Java8Compat.isBlank(name)) {
                // 浏览器请求头不能直接携带中文，前端以 URL 编码传递姓名。
                try { name = URLDecoder.decode(name, StandardCharsets.UTF_8.name()); }
                catch (IllegalArgumentException | java.io.UnsupportedEncodingException ignored) { /* 非法转义时按原值使用 */ }
            }
            if (name == null || Java8Compat.isBlank(name)) name = id;
            String organization = request.getHeader("X-Org-Id");
            return new Actor(id, name, organization == null || Java8Compat.isBlank(organization) ? defaultOrganizationId : organization);
        }
        throw new ApiException(HttpStatus.UNAUTHORIZED, "登录已过期，请重新登录");
    }
}
