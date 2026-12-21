/**
 * 供应商管理 HTTP 请求入口。
 */
package com.crown.expense.action.resource;


import com.crown.expense.common.Java8Compat;
import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.pojo.resource.Supplier;
import com.crown.expense.security.Actor;
import com.crown.expense.security.ActorProvider;
import com.crown.expense.service.resource.SupplierService;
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
public class SuppliersAction {
    @Autowired
    private SupplierService supplierService;
    @Autowired
    private ActorProvider actors;

    @GetMapping("/settings/suppliers")
    /** 查询供应商列表；支持分页和按各字段过滤。 */
    public ApiEnvelope<?> suppliers(@RequestParam(required = false) Integer pageNum, @RequestParam(required = false) Integer pageSize,
                                    @RequestParam(required = false) String code, @RequestParam(required = false) String name,
                                    @RequestParam(required = false) String shortName, @RequestParam(required = false) String category,
                                    @RequestParam(required = false) String region, @RequestParam(required = false) String industry,
                                    @RequestParam(required = false) String address, @RequestParam(required = false) String language,
                                    HttpServletRequest request) {
        Actor actor = actors.current(request);
        return ApiEnvelope.ok(supplierService.page(pageNum == null ? 1 : pageNum, pageSize == null ? 10 : pageSize,
                code, name, shortName, category, region, industry, address, language, actor));
    }

    @GetMapping("/directory/application-options/suppliers")
    public ApiEnvelope<?> options(HttpServletRequest request) {
        return ApiEnvelope.ok(supplierService.options(actors.current(request)));
    }

    @PostMapping("/settings/suppliers")
    /** 新增供应商；关键参数：body、request。 */
    public ApiEnvelope<Supplier> createSupplier(@RequestBody Supplier body, HttpServletRequest request) {
        return ApiEnvelope.ok(supplierService.save(null, body, actors.current(request)));
    }

    @PostMapping("/settings/suppliers/batch")
    public ApiEnvelope<?> importSuppliers(@RequestBody List<Supplier> suppliers, HttpServletRequest request) {
        return ApiEnvelope.ok(Java8Compat.mapOf("imported", supplierService.importBatch(suppliers, actors.current(request))));
    }

    @PutMapping("/settings/suppliers/{id}")
    /** 更新供应商；关键参数：id、body、request。 */
    public ApiEnvelope<Supplier> updateSupplier(@PathVariable String id, @RequestBody Supplier body, HttpServletRequest request) {
        return ApiEnvelope.ok(supplierService.save(id, body, actors.current(request)));
    }

    @DeleteMapping("/settings/suppliers/{id}")
    /** 删除供应商；关键参数：id、request。 */
    public ApiEnvelope<Void> deleteSupplier(@PathVariable String id, HttpServletRequest request) {
        supplierService.delete(id, actors.current(request));
        return ApiEnvelope.ok(null);
    }
}
