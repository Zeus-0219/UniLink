package com.unilink.common;

import java.util.Arrays;
import java.util.List;

/**
 * 逗号分隔标签字符串的解析工具（技能、兴趣、可参与时间等）
 */
public final class Tags {

    private Tags() {
    }

    /** "React, Vue " -> ["React", "Vue"]；null/空白返回空列表 */
    public static List<String> split(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return Arrays.stream(raw.split("[,，;；]"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
