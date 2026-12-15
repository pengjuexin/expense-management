/**
 * 单据科目映射匹配：按账套和所选项目名称（部门费用分类、科目名称、费用类型或映射前缀）定位唯一映射。
 */
package com.crown.expense.service.finance;

import com.crown.expense.common.ApiException;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

public final class AccountMappingMatcher {
    private AccountMappingMatcher() { }

    /** 匹配唯一科目映射；未找到或对应多条时抛出业务异常。 */
    public static JsonNode select(JsonNode mappings, String feeType, String accountSetCode, String departmentCategory) {
        List<JsonNode> accountSetCandidates = accountSetCandidates(mappings, accountSetCode);
        String fee = feeType == null ? "" : feeType.trim();
        if (!fee.isBlank()) {
            JsonNode matched = exactMatch(accountSetCandidates, fee, departmentCategory, false);
            if (matched != null) return matched;
        }
        // 未精确命中时按账套和部门费用分类筛选；部门未配置分类时不过滤分类。
        List<JsonNode> candidates = new ArrayList<>();
        for (JsonNode mapping : accountSetCandidates) {
            String mappingCategory = mapping.path("departmentFeeCategory").asText("");
            if (departmentCategory != null && !departmentCategory.isBlank() && !mappingCategory.isBlank()
                    && !mappingCategory.equals(departmentCategory)) continue;
            candidates.add(mapping);
        }
        if (departmentCategory != null && !departmentCategory.isBlank()) {
            List<JsonNode> exactCategory = candidates.stream()
                    .filter(mapping -> departmentCategory.equals(mapping.path("departmentFeeCategory").asText(""))).toList();
            if (!exactCategory.isEmpty()) candidates = new ArrayList<>(exactCategory);
        }
        if (candidates.size() == 1) return candidates.get(0);
        if (candidates.isEmpty()) {
            throw ApiException.badRequest("未找到费用类型“" + fee + "”对应的科目映射");
        }
        throw ApiException.badRequest("费用类型“" + fee + "”对应多个科目映射，无法唯一确定凭证科目");
    }

    /** 严格校验所选项目名称必须精确对应唯一科目映射，不做兜底候选匹配（用于提交审核校验）。 */
    public static JsonNode requireMatch(JsonNode mappings, String feeType, String accountSetCode, String departmentCategory) {
        String fee = feeType == null ? "" : feeType.trim();
        if (fee.isBlank()) throw ApiException.badRequest("请选择发票明细的项目名称");
        List<JsonNode> accountSetCandidates = accountSetCandidates(mappings, accountSetCode);
        JsonNode matched = exactMatch(accountSetCandidates, fee, departmentCategory, true);
        if (matched != null) return matched;
        throw ApiException.badRequest("项目名称“" + fee + "”未对应当前申请单的科目映射");
    }

    private static List<JsonNode> accountSetCandidates(JsonNode mappings, String accountSetCode) {
        List<JsonNode> candidates = new ArrayList<>();
        if (mappings != null && mappings.isArray()) {
            for (JsonNode mapping : mappings) {
                String mappingAccountSet = mapping.path("accountSetCode").asText("");
                if (!mappingAccountSet.isBlank() && !mappingAccountSet.equals(accountSetCode)) continue;
                candidates.add(mapping);
            }
        }
        return candidates;
    }

    private static JsonNode exactMatch(List<JsonNode> candidates, String fee, String departmentCategory, boolean strict) {
        List<JsonNode> exact = candidates.stream().filter(mapping -> matches(mapping, fee)).toList();
        if (exact.size() == 1) return exact.get(0);
        if (exact.size() > 1) {
            if (departmentCategory != null && !departmentCategory.isBlank()) {
                List<JsonNode> narrowed = exact.stream()
                        .filter(mapping -> departmentCategory.equals(mapping.path("departmentFeeCategory").asText(""))).toList();
                if (narrowed.size() == 1) return narrowed.get(0);
            }
            throw ApiException.badRequest((strict ? "项目名称“" : "费用类型“") + fee + "”对应多个科目映射，请检查配置");
        }
        return null;
    }

    /** 判断映射是否与所选项目名称匹配。 */
    public static boolean matches(JsonNode mapping, String feeType) {
        if (feeType.equals(mapping.path("feeType").asText(""))) return true;
        if (feeType.equals(mapping.path("subjectName").asText(""))) return true;
        if (feeType.equals(mapping.path("departmentFeeCategory").asText(""))) return true;
        String id = mapping.path("id").asText("");
        int separator = id.indexOf("-SET-");
        return separator > 0 && feeType.equals(id.substring(0, separator));
    }
}
