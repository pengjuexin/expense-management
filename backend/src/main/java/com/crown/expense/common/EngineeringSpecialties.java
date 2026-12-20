package com.crown.expense.common;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.Comparator;
import java.util.List;
import java.util.stream.StreamSupport;

/** 工程表单中内置分组、模板及历史标题所对应的专项。 */
public final class EngineeringSpecialties {
    public static final String FORM_ID = "engineering-preapproval";
    private static final List<String> NAMES = List.of("硬装专项", "软装专项", "水电专项", "空调安装专项");

    private EngineeringSpecialties() {}

    public static String title(String id, String name) {
        return switch (id == null ? "" : id) {
            case "renovation-project", "tpl-renovation" -> NAMES.get(0);
            case "tpl-soft-decoration" -> NAMES.get(1);
            case "tpl-water-electric" -> NAMES.get(2);
            case "air-conditioning-project", "tpl-aircon" -> NAMES.get(3);
            default -> "装修专项".equals(name) || "硬修专项".equals(name) || "硬装专项".equals(name) ? NAMES.get(0) : name;
        };
    }

    public static void orderGroups(ArrayNode groups) {
        List<JsonNode> ordered = StreamSupport.stream(groups.spliterator(), false)
                .sorted(Comparator.comparingInt(group -> {
                    int rank = NAMES.indexOf(title(group.path("id").asText(), group.path("name").asText()));
                    return rank < 0 ? NAMES.size() : rank;
                })).toList();
        groups.removeAll();
        for (JsonNode group : ordered) {
            if (group instanceof ObjectNode item) {
                item.put("name", title(item.path("id").asText(), item.path("name").asText()));
            }
            groups.add(group);
        }
    }
}
