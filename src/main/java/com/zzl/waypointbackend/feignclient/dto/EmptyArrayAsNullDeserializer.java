package com.zzl.waypointbackend.feignclient.dto;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ValueDeserializer;

/**
 * 高德 v3 接口坑：字段缺失时返回空数组 {@code []}（不是 "" 或 null），
 * Jackson 直接把 String 反序列化成 {@code []} 会失败。
 *
 * <p>用法：在 DTO 的 String 字段上加
 * {@code @JsonDeserialize(using = EmptyArrayAsNullDeserializer.class)}。
 *
 * <p>把"空数组 []"和空串统一转成 null；正常字符串照旧。
 */
public class EmptyArrayAsNullDeserializer extends ValueDeserializer<String> {

    @Override
    public String deserialize(JsonParser p, DeserializationContext ctxt) {
        JsonNode node = p.readValueAsTree();
        // 空数组 → null
        if (node.isArray() && node.isEmpty()) {
            return null;
        }
        // 文本节点 → 取文本（空串也归为 null）
        String text = node.asString();
        return text == null || text.isBlank() ? null : text;
    }
}