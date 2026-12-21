/**
 * JSON 节点转换和默认值工具。
 */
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

    /** 执行业务处理；无输入参数。 */
    public ObjectMapper mapper() { return mapper; }

    /** 执行业务处理；关键参数：value。 */
    public JsonNode parse(String value) {
        try { return mapper.readTree(value); }
        catch (JsonProcessingException exception) { throw new IllegalStateException("数据库中的 JSON 无法解析", exception); }
    }

    /** 执行业务处理；关键参数：value。 */
    public String write(Object value) {
        try { return mapper.writeValueAsString(value); }
        catch (JsonProcessingException exception) { throw new IllegalArgumentException("请求数据无法序列化为 JSON", exception); }
    }

    /** 执行业务处理；关键参数：node。 */
    public ObjectNode object(JsonNode node) {
        return node != null && node.isObject() ? ((ObjectNode) node).deepCopy() : mapper.createObjectNode();
    }

    /** 执行业务处理；关键参数：node。 */
    public ArrayNode array(JsonNode node) {
        return node != null && node.isArray() ? ((ArrayNode) node).deepCopy() : mapper.createArrayNode();
    }

    /** 执行业务处理；关键参数：node、field、fallback。 */
    public String text(JsonNode node, String field, String fallback) {
        JsonNode value = node == null ? null : node.get(field);
        return value == null || value.isNull() || Java8Compat.isBlank(value.asText()) ? fallback : value.asText();
    }

    /** 执行业务处理；关键参数：node、field、fallback。 */
    public long number(JsonNode node, String field, long fallback) {
        JsonNode value = node == null ? null : node.get(field);
        return value == null || value.isNull() ? fallback : value.asLong(fallback);
    }

    /** 执行业务处理；关键参数：node、field、fallback。 */
    public BigDecimal decimal(JsonNode node, String field, BigDecimal fallback) {
        JsonNode value = node == null ? null : node.get(field);
        if (value == null || value.isNull() || Java8Compat.isBlank(value.asText())) return fallback;
        try { return new BigDecimal(value.asText().replace(",", "")); }
        catch (NumberFormatException ignored) { return fallback; }
    }

    /** 执行业务处理；关键参数：String、map。 */
    public ObjectNode fromMap(Map<String, ?> map) { return mapper.valueToTree(map); }

    /** 执行业务处理；关键参数：node。 */
    public Map<String, Object> toMap(JsonNode node) {
        return mapper.convertValue(node, mapper.getTypeFactory().constructMapType(Map.class, String.class, Object.class));
    }

    /** 执行业务处理；关键参数：node。 */
    public Iterator<Map.Entry<String, JsonNode>> fields(JsonNode node) { return node.fields(); }
}
