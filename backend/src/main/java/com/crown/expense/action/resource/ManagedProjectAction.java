/**
 * 项目管理 HTTP 请求入口。
 */
package com.crown.expense.action.resource;


import com.crown.expense.common.Java8Compat;
import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.pojo.resource.ManagedProject;
import com.crown.expense.security.Actor;
import com.crown.expense.security.ActorProvider;
import com.crown.expense.service.resource.ManagedProjectService;
import javax.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ManagedProjectAction {
    @Autowired
    private ManagedProjectService projectService;
    @Autowired
    private ActorProvider actors;

    @GetMapping("/settings/projects")
    /** 查询项目列表；支持分页和按各字段过滤。 */
    public ApiEnvelope<?> projects(@RequestParam(required = false) Integer pageNum, @RequestParam(required = false) Integer pageSize,
                                   @RequestParam(required = false) String code, @RequestParam(required = false) String name,
                                   @RequestParam(required = false) String organization, @RequestParam(required = false) String manager,
                                   HttpServletRequest request) {
        Actor actor = actors.current(request);
        return ApiEnvelope.ok(projectService.page(pageNum == null ? 1 : pageNum, pageSize == null ? 10 : pageSize,
                code, name, organization, manager, actor));
    }

    @GetMapping("/directory/application-options/projects")
    public ApiEnvelope<?> options(HttpServletRequest request) {
        return ApiEnvelope.ok(projectService.options(actors.current(request)));
    }

    @PostMapping("/settings/projects")
    /** 新增项目；关键参数：body、request。 */
    public ApiEnvelope<ManagedProject> createProject(@RequestBody ManagedProject body, HttpServletRequest request) {
        return ApiEnvelope.ok(projectService.save(null, body, actors.current(request)));
    }

    @PostMapping("/settings/projects/batch")
    public ApiEnvelope<?> importProjects(@RequestBody List<ManagedProject> projects, HttpServletRequest request) {
        return ApiEnvelope.ok(Java8Compat.mapOf("imported", projectService.importBatch(projects, actors.current(request))));
    }

    @PutMapping("/settings/projects/{id}")
    /** 更新项目；关键参数：id、body、request。 */
    public ApiEnvelope<ManagedProject> updateProject(@PathVariable String id, @RequestBody ManagedProject body, HttpServletRequest request) {
        return ApiEnvelope.ok(projectService.save(id, body, actors.current(request)));
    }

    @DeleteMapping("/settings/projects/{id}")
    /** 删除项目；关键参数：id、request。 */
    public ApiEnvelope<Void> deleteProject(@PathVariable String id, HttpServletRequest request) {
        projectService.delete(id, actors.current(request));
        return ApiEnvelope.ok(null);
    }
}
