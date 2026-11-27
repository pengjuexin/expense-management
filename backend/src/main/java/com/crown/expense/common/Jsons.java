package com.crown.expense.common;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Iterator;
import java.util.Map;

@Component
public class Jsons {
    private final ObjectMapper mapper;

    public Jsons(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public ObjectMapper mapper() { return mapper; }

    public JsonNode parse(String value) {
        try { return mapper.readTree(value); }
        catch (JsonProcessingException exception) { throw new IllegalStateException("数据库中的 JSON 无法解析", exception); }
    }

    public String write(Object value) {
        try { return mapper.writeValueAsString(value); }
        catch (JsonProcessingException exception) { throw new IllegalArgumentException("请求数据无法序列化为 JSON", exception); }
    }

    public ObjectNode object(JsonNode node) {
        return node != null && node.isObject() ? ((ObjectNode) node).deepCopy() : mapper.createObjectNode();
    }

    public ArrayNode array(JsonNode node) {
        return node != null && node.isArray() ? ((ArrayNode) node).deepCopy() : mapper.createArrayNode();
    }

    public String text(JsonNode node, String field, String fallback) {
        JsonNode value = node == null ? null : node.get(field);
        return value == null || value.isNull() || value.asText().isBlank() ? fallback : value.asText();
    }

    public long number(JsonNode node, String field, long fallback) {
        JsonNode value = node == null ? null : node.get(field);
        return value == null || value.isNull() ? fallback : value.asLong(fallback);
    }

    public BigDecimal decimal(JsonNode node, String field, BigDecimal fallback) {
        JsonNode value = node == null ? null : node.get(field);
        if (value == null || value.isNull() || value.asText().isBlank()) return fallback;
        try { return new BigDecimal(value.asText().replace(",", "")); }
        catch (NumberFormatException ignored) { return fallback; }
    }

    public ObjectNode fromMap(Map<String, ?> map) { return mapper.valueToTree(map); }

    public Map<String, Object> toMap(JsonNode node) {
        return mapper.convertValue(node, mapper.getTypeFactory().constructMapType(Map.class, String.class, Object.class));
    }

    public Iterator<Map.Entry<String, JsonNode>> fields(JsonNode node) { return node.fields(); }
}
