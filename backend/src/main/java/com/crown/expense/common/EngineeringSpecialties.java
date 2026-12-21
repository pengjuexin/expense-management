package com.crown.expense.common;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/** 工程表单中内置分组、模板及历史标题所对应的专项。 */
public final class EngineeringSpecialties {
    public static final String FORM_ID = "engineering-preapproval";
    private static final List<String> NAMES = Java8Compat.listOf("硬装专项", "软装专项", "水电专项", "空调安装专项");

    private EngineeringSpecialties() {}

    public static String title(String id, String name) {
        String value = id == null ? "" : id;
        switch (value) {
            case "renovation-project":
            case "tpl-renovation":
                return NAMES.get(0);
            case "tpl-soft-decoration":
                return NAMES.get(1);
            case "tpl-water-electric":
                return NAMES.get(2);
            case "air-conditioning-project":
            case "tpl-aircon":
                return NAMES.get(3);
            default:
                return "装修专项".equals(name) || "硬修专项".equals(name) || "硬装专项".equals(name) ? NAMES.get(0) : name;
        }
    }

    public static void orderGroups(ArrayNode groups) {
        List<JsonNode> ordered = StreamSupport.stream(groups.spliterator(), false)
                .sorted(Comparator.comparingInt(group -> {
                    int rank = NAMES.indexOf(title(group.path("id").asText(), group.path("name").asText()));
                    return rank < 0 ? NAMES.size() : rank;
                })).collect(Collectors.toList());
        groups.removeAll();
        for (JsonNode group : ordered) {
            if (group instanceof ObjectNode) {
                ObjectNode item = (ObjectNode) group;
                item.put("name", title(item.path("id").asText(), item.path("name").asText()));
            }
            groups.add(group);
        }
    }
}
