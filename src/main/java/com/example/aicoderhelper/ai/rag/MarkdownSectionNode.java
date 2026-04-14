package com.example.aicoderhelper.ai.rag;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Markdown 标题节点（树结构）。
 * level: 标题级别（1~6）
 * title: 标题文本
 * contentLines: 当前标题下的“直接正文”，不包含子标题内容
 * children: 子标题节点
 */
class MarkdownSectionNode {

    final int level;
    final String title;
    final List<String> contentLines = new ArrayList<>();
    final List<MarkdownSectionNode> children = new ArrayList<>();

    MarkdownSectionNode(int level, String title) {
        this.level = level;
        this.title = Objects.requireNonNullElse(title, "");
    }
}
