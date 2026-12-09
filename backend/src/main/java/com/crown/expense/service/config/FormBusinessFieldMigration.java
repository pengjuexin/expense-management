/**
 * 存量表单字段业务映射回填。
 *
 * 旧表单没有 business_field_key，启动时按内置别名表为“同一表单内唯一”的字段
 * 写入业务字段 key。映射不改变单据读写结果，只是把原本隐式的字段语义显式化，
 * 便于配置中心查看和发布校验。回填幂等，重复启动不会覆盖已有映射。
 */
package com.crown.expense.service.config;

import com.crown.expense.dao.config.BusinessFieldMapper;
import com.crown.expense.service.document.typed.BusinessFieldAliases;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
@Order(0)
public class FormBusinessFieldMigration implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(FormBusinessFieldMigration.class);
    private static final Set<String> NON_SCALAR_COMPONENTS = Set.of("table", "file", "upload", "attachment");

    private final BusinessFieldMapper mapper;
    private final BusinessFieldService businessFields;

    public FormBusinessFieldMigration(BusinessFieldMapper mapper, BusinessFieldService businessFields) {
        this.mapper = mapper;
        this.businessFields = businessFields;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<Map<String, Object>> rows;
        try {
            rows = mapper.selectFormFieldAssignments();
        } catch (RuntimeException exception) {
            log.warn("表单业务字段回填跳过：{}", exception.getMessage());
            return;
        }
        Map<Long, List<Map<String, Object>>> byVersion = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            byVersion.computeIfAbsent(longValue(row.get("formVersionId")), ignored -> new ArrayList<>()).add(row);
        }

        int assigned = 0;
        for (List<Map<String, Object>> versionFields : byVersion.values()) {
            Map<Long, String> targets = new HashMap<>();
            Map<String, Integer> counts = new HashMap<>();
            for (Map<String, Object> field : versionFields) {
                String target = target(field);
                targets.put(longValue(field.get("formFieldId")), target);
                if (target != null) counts.merge(target, 1, Integer::sum);
            }
            for (Map<String, Object> field : versionFields) {
                if (string(field.get("businessFieldKey")) != null) continue;
                Long fieldId = longValue(field.get("formFieldId"));
                String target = targets.get(fieldId);
                if (target == null || counts.getOrDefault(target, 0) != 1) continue;
                assigned += mapper.updateFormFieldBusinessField(fieldId, target);
            }
        }
        if (assigned > 0) {
            log.info("表单业务字段映射回填完成：{} 个字段", assigned);
        }
    }

    private String target(Map<String, Object> field) {
        String componentType = string(field.get("componentType"));
        if (componentType != null && NON_SCALAR_COMPONENTS.contains(componentType)) return null;
        String existing = string(field.get("businessFieldKey"));
        if (businessFields.existsEnabled(existing)) return existing;
        String canonical = BusinessFieldAliases.canonical(string(field.get("fieldKey")));
        return businessFields.existsEnabled(canonical) ? canonical : null;
    }

    private static Long longValue(Object value) {
        if (value instanceof Number number) return number.longValue();
        try {
            return value == null ? null : Long.parseLong(value.toString());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static String string(Object value) {
        if (value == null) return null;
        String text = value.toString().trim();
        return text.isEmpty() ? null : text;
    }
}
