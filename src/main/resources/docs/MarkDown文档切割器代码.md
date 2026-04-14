## 代码展示

```Java
package com.example.aicoderhelper.ai.rag;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.data.document.DocumentSplitter;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MarkdownDocumentSplitter implements DocumentSplitter {

    /*
     * Markdown 文档切分器，用于将 Markdown 文档按语义层级和长度限制切分为多个文本片段。
     *
     * 切分流程说明：
     * 1 解析 Markdown 文档为标题树结构（支持 H1~H6 层级），代码块内的内容不参与标题解析。
     * 2 处理根节点的直接正文（即首个一级标题之前的内容）作为一个独立段落。
     * 3 从一级标题（H1）开始递归处理：
     *    - 如果当前标题及其子树内容总长度未超过最大限制，则将其作为一个完整段落输出。
     *    - 如果超过限制且存在子标题，则先输出当前标题的直接正文，再递归处理每个子标题。
     *    - 如果超过限制且无子标题，则对当前标题的正文按长度进行兜底切分。
     * 4 每个输出段落均前置“标题路径”信息（如：H1 > H2 > H3），便于后续检索和溯源。
     *
     * 特殊处理逻辑：
     * - 超长行或超长块会按最大长度限制进行兜底切分。
     * - 代码块内容不会被误识别为标题，确保结构正确性。
     * - 代码块跨片段时会补闭合围栏并在下一片段重开，保证 Markdown 合法。
     */

    // Markdown 标题匹配：# 到 ###### 后跟标题内容
    private static final Pattern HEADING_PATTERN = Pattern.compile("^(#{1,6})\\s+(.*)$");
    
    // 标题路径前缀，写入正文用于关键词检索
    private static final String PATH_PREFIX = "标题路径：";

    // 允许的单段最大长度（包含标题路径）
    private final int maxLength;

    /**
     * 构造一个 Markdown 文档切分器。
     * @param maxLength
     */
    public MarkdownDocumentSplitter(int maxLength) {
        if (maxLength <= 0) {
            throw new IllegalArgumentException("maxLength must be positive");
        }
        this.maxLength = maxLength;
    }

    @Override
    /**
     * 将 Markdown 文档切分为多个文本片段。
     *
     * @param document 输入文档（含正文与可选元数据）
     * @return 切分后的文本片段列表（顺序与原文结构一致）
     */
    public List<TextSegment> split(Document document) {
        // 入口：把文档切成多个 TextSegment
        // 空文档直接返回
        if (document == null || document.text() == null || document.text().trim().isEmpty()) {
            return List.of();
        }

        // 基础元数据（复制一份，避免外部引用被修改）
        Metadata baseMetadata = document.metadata() == null ? new Metadata() : document.metadata().copy();
        // 用于“无标题正文”的标题路径兜底
        String fallbackTitle = fallbackTitle(baseMetadata);

        // 先把 Markdown 解析为标题树
        MarkdownSectionNode root = parse(document.text());
        List<TextSegment> segments = new ArrayList<>();

        // 根节点的直接内容（即：首个一级标题之前的正文）极端情况，一个一级标题都没有
        String rootDirectText = joinLines(root.contentLines);
        if (!rootDirectText.trim().isEmpty()) {
            splitLeafContent(rootDirectText, List.of(fallbackTitle), baseMetadata, segments);
        }

        // 按一级标题（H1）切分
        if (root.children.isEmpty()) {
            return segments;
        }
        for (MarkdownSectionNode child : root.children) {
            splitNode(child, List.of(child.title), baseMetadata, segments);
        }

        return segments;
    }



    /**
     * 递归处理 Markdown 标题节点，根据内容长度和结构决定是否拆分。
     *
     * 处理逻辑如下：
     * 1. 如果当前节点为空，直接返回。
     * 2. 尝试将当前节点及其子树内容作为一个整体段落处理：
     *    - 如果内容长度未超过限制，则直接添加为一个段落。
     * 3. 如果内容超限且存在子节点：
     *    - 先处理当前节点的直接正文内容（非子标题部分）。
     *    - 再递归处理每个子节点。
     * 4. 如果内容超限且无子节点（即叶子节点）：
     *    - 按长度限制对正文内容进行兜底切分。
     *
     * @param node          当前处理的标题节点
     * @param path          当前节点的标题路径（用于构建段落前缀）
     * @param baseMetadata  文档元数据（会复制后写入每个片段）
     * @param segments      输出的文本片段集合
     */
    private void splitNode(MarkdownSectionNode node,
                           List<String> path,
                           Metadata baseMetadata,
                           List<TextSegment> segments) {
        // 递归拆分：先判断是否能整体放入，再决定是否拆子标题
        if (node == null) {
            return;
        }

        // 先尝试“整棵子树”是否能放进一个段落
        String subtreeText = joinLines(renderLines(node));
        if (withinLimit(path, subtreeText)) {
            addSegment(path, subtreeText, baseMetadata, segments);
            return;
        }

        if (!node.children.isEmpty()) {
            // 当前节点过长：先输出直接正文，再逐个子标题递归拆分
            String directText = joinLines(node.contentLines);
            if (!directText.trim().isEmpty()) {
                splitLeafContent(directText, path, baseMetadata, segments);
            }
            for (MarkdownSectionNode child : node.children) {
                List<String> childPath = new ArrayList<>(path);
                childPath.add(child.title);
                splitNode(child, childPath, baseMetadata, segments);
            }
            return;
        }

        // 叶子节点：没有子标题时，按长度兜底切分
        splitLeafContent(subtreeText, path, baseMetadata, segments);
    }

    /**
     * 从去除首尾空白的行中识别代码块围栏（``` 或 ~~~）。
     *
     * @param trimmed 去除首尾空白的行
     * @return 围栏标记或 null
     */
    private String codeFenceMarker(String trimmed) {
        // 支持 ``` 和 ~~~ 两种围栏。
        return CodeFenceState.markerOf(trimmed);
    }

    /**
     * 使用与开头相同的缩进生成闭合围栏行。
     *
     * @param fenceOpenLine 开头围栏行
     * @param marker 围栏标记
     * @return 闭合围栏行
     */
    private String codeFenceCloseLine(String fenceOpenLine, String marker) {
        // 尽量保留缩进；没有缩进就只返回围栏标记。
        return CodeFenceState.closeLine(fenceOpenLine, marker);
    }

    /**
     * 叶子内容按长度兜底切分。
     *
     * @param text         需要切分的正文
     * @param path         当前标题路径
     * @param baseMetadata 文档元数据（会复制后写入片段）
     * @param segments     输出片段集合
     */
    private void splitLeafContent(String text, List<String> path, Metadata baseMetadata, List<TextSegment> segments) {
        // 叶子正文切分：只按长度兜底，不再考虑标题层级
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        // 预留标题路径长度，剩余空间才给正文
        String pathLine = pathLine(path);
        int maxBodyLen = Math.max(1, maxLength - pathLine.length() - 2);
        // 按长度拆正文，保证每段不超过 maxLength
        List<String> bodies = splitByLength(text, maxBodyLen);
        for (String body : bodies) {
            if (!body.trim().isEmpty()) {
                addSegment(path, body, baseMetadata, segments);
            }
        }
    }

    /**
     * 构造并追加一个 TextSegment。
     *
     * @param path         标题路径
     * @param body         正文内容
     * @param baseMetadata 文档元数据（会复制）
     * @param segments     输出片段集合
     */
    private void addSegment(List<String> path, String body, Metadata baseMetadata, List<TextSegment> segments) {
        // 生成单个 TextSegment（文本 + metadata）
        // 文本格式：标题路径 + 正文
        String text = buildSegmentText(path, body);
        // 每段用独立 metadata，避免互相污染
        segments.add(TextSegment.from(text, baseMetadata.copy()));
    }

    /**
     * 判断“标题路径 + 正文”是否超出最大长度限制。
     *
     * @param path 标题路径
     * @param body 正文内容
     * @return 是否在长度限制内
     */
    private boolean withinLimit(List<String> path, String body) {
        // 判断“标题路径 + 正文”是否超限
        // 标题路径 + 空行 + 正文长度
        String pathLine = pathLine(path);
        int totalLength = pathLine.length() + (body.isEmpty() ? 0 : 2 + body.length());
        return totalLength <= maxLength;
    }

    /**
     * 拼接最终段落文本（标题路径 + 正文）。
     *
     * @param path 标题路径
     * @param body 正文内容
     * @return 拼接后的段落文本
     */
    private String buildSegmentText(List<String> path, String body) {
        // 拼接最终段落文本（包含标题路径）
        String pathLine = pathLine(path);
        if (body == null || body.isEmpty()) {
            return pathLine;
        }
        return pathLine + "\n\n" + body;
    }

    /**
     * 构造标题路径行。
     *
     * @param path 标题路径
     * @return 标题路径行文本
     */
    private String pathLine(List<String> path) {
        // 标题链格式：H1 > H2 > H3
        String safePath = String.join(" > ", path);
        return PATH_PREFIX + safePath;
    }

    /**
     * 获取无标题正文的兜底标题。
     *
     * @param metadata 文档元数据
     * @return 兜底标题
     */
    private String fallbackTitle(Metadata metadata) {
        // 没有标题时，用文件名作为标题路径兜底
        if (metadata == null) {
            return "Document";
        }
        // 优先使用原始文件名做兜底标题
        String fileName = metadata.getString(Document.FILE_NAME);
        if (fileName == null || fileName.trim().isEmpty()) {
            return "Document";
        }
        return fileName;
    }

    /**
     * 解析 Markdown 为标题树结构。
     *
     * @param markdown Markdown 原文
     * @return 标题树根节点（虚拟根）
     */
    private MarkdownSectionNode parse(String markdown) {
        // 把 Markdown 解析为标题树结构（不做语义理解，只按标题层级组织）
        // 统一换行符，避免不同平台的 \r\n 影响解析
        String normalized = markdown.replace("\r\n", "\n").replace("\r", "\n");
        String[] lines = normalized.split("\n", -1);

        // 根节点是虚拟节点，不对应实际标题
        MarkdownSectionNode root = new MarkdownSectionNode(0, "");
        Deque<MarkdownSectionNode> stack = new ArrayDeque<>();
        stack.push(root);

        // 代码块内不解析标题（避免把 ### 当成标题）
        // 支持 ``` 和 ~~~ 围栏。
        CodeFenceState fence = new CodeFenceState();
        for (String line : lines) {
            // 去除首尾空格
            String trimmed = line.trim();
            // 代码块处理
            String lineFenceMarker = codeFenceMarker(trimmed);
            if (lineFenceMarker != null) {
                // 记录围栏标记（``` 或 ~~~），用于正确匹配闭合。
                if (!fence.inFence()) {
                    fence.open(lineFenceMarker, line);
                } else if (trimmed.startsWith(fence.marker())) {
                    fence.close();
                }
                stack.peek().contentLines.add(line);
                continue;
            }

            if (!fence.inFence()) {
                // 使用正则表达式匹配器 Matcher 来检查当前行 line 是否符合 Markdown 标题的格式
                Matcher matcher = HEADING_PATTERN.matcher(line);
                // 遇到新标题
                if (matcher.matches()) {
                    // 匹配成功，说明当前行是标题行，确定标题层级
                    int level = matcher.group(1).length();
                    // 获取标题文本
                    String title = matcher.group(2).trim();
                    if (!title.isEmpty()) {
                        MarkdownSectionNode node = new MarkdownSectionNode(level, title);
                        // 栈顶是最近的父标题，保证层级关系正确
                        // 只要栈顶节点的层级 >= 当前标题层级，就弹出（说明那个章节结束了）
                        while (!stack.isEmpty() && stack.peek().level >= level) {
                            stack.pop();
                        }
                        MarkdownSectionNode parent = stack.isEmpty() ? root : stack.peek();
                        parent.children.add(node);
                        // 把新节点压入栈顶（它成了新的“当前父标题”）
                        stack.push(node);
                        continue;
                    }
                }
            }


            stack.peek().contentLines.add(line);
        }

        return root;
    }

    /**
     * 将标题节点子树还原为文本行列表。
     *
     * @param node 标题节点
     * @return 还原后的行列表
     */
    private List<String> renderLines(MarkdownSectionNode node) {
        // 还原标题子树为“可比较长度”的文本（用于判断是否需要继续拆分）
        // 还原子树文本：直接正文 + 子标题 + 子树正文
        List<String> lines = new ArrayList<>(node.contentLines);
        for (MarkdownSectionNode child : node.children) {
            lines.add(headingLine(child));
            lines.addAll(renderLines(child));
        }
        return lines;
    }

    /**
     * 生成指定级别的标题行。
     *
     * @param node 标题节点
     * @return Markdown 标题行
     */
    private String headingLine(MarkdownSectionNode node) {
        // 按标题级别生成 # 前缀
        int level = Math.max(1, Math.min(6, node.level));
        return "#".repeat(level) + " " + node.title;
    }

    /**
     * 把行列表拼接为完整文本。
     *
     * @param lines 行列表
     * @return 拼接后的文本
     */
    private String joinLines(List<String> lines) {
        // 把行列表拼回文本，保留换行
        if (lines == null || lines.isEmpty()) {
            return "";
        }
        // 逐行拼接，保留原始换行结构
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                builder.append('\n');
            }
            builder.append(lines.get(i));
        }
        return builder.toString();
    }

    /**
     * 按长度切分正文，优先保留行结构。
     * 代码块切分时会自动补闭合围栏并在后续片段重开。
     *
     * @param text       正文内容
     * @param maxBodyLen 单段正文最大长度
     * @return 切分后的正文片段
     */
    private List<String> splitByLength(String text, int maxBodyLen) {
        // 鎸夐暱搴︽媶鍒嗘鏂囷細灏介噺鎸夎锛屽繀瑕佹椂鎵嶇‖鍒?
        List<String> chunks = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return chunks;
        }

        // 浼樺厛鎸夎鎷兼帴锛屽敖閲忎繚鐣欑粨鏋勶紱琛ㄦ牸浣滀负鏁翠綋鍧楀鐞?
        String[] lines = text.split("\n", -1);
        StringBuilder current = new StringBuilder();
        CodeFenceState fence = new CodeFenceState();
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];

            List<String> pieces = line.length() > maxBodyLen ? splitLongLineToList(line, maxBodyLen) : List.of(line);
            for (String piece : pieces) {
                String trimmed = piece.trim();
                String lineFenceMarker = codeFenceMarker(trimmed);
                boolean openingFence = lineFenceMarker != null && !fence.inFence();
                boolean closingFence = lineFenceMarker != null && fence.inFence() && trimmed.startsWith(fence.marker());

                int projected = current.length() == 0 ? piece.length() : current.length() + 1 + piece.length();
                if (current.length() > 0 && projected > maxBodyLen) {
                    if (fence.inFence()) {
                        // 确保每个片段都有闭合围栏，保证 Markdown 合法。
                        String closeLine = codeFenceCloseLine(fence.openLine(), fence.marker());
                        if (!closeLine.isEmpty()) {
                            current.append('\n').append(closeLine);
                        }
                    }
                    chunks.add(current.toString());
                    current.setLength(0);
                    if (fence.inFence() && !closingFence && fence.openLine() != null) {
                        // 在下一个片段重新打开围栏，保持代码块连续。
                        current.append(fence.openLine());
                    }
                }

                if (current.length() > 0) {
                    current.append('\n');
                }
                current.append(piece);

                if (openingFence) {
                    fence.open(lineFenceMarker, piece);
                } else if (closingFence) {
                    fence.close();
                }
            }
        }

        // 鏀跺熬锛氭妸鏈€鍚庝竴娈靛姞鍏?
        if (current.length() > 0) {
            if (fence.inFence()) {
                String closeLine = codeFenceCloseLine(fence.openLine(), fence.marker());
                if (!closeLine.isEmpty()) {
                    current.append('\n').append(closeLine);
                }
            }
            chunks.add(current.toString());
        }
        return chunks;
    }

    /**
     * 超长行的兜底切分。
     *
     * @param line       单行文本
     * @param maxBodyLen 单段正文最大长度
     * @return 切分后的行片段
     */
    private List<String> splitLongLineToList(String line, int maxBodyLen) {
        // 超长行的兜底切分（不做语义处理）
        List<String> pieces = new ArrayList<>();
        if (line == null || line.isEmpty()) {
            return pieces;
        }
        // 简单按长度切分，保证块不超限
        int start = 0;
        while (start < line.length()) {
            int end = Math.min(start + maxBodyLen, line.length());
            pieces.add(line.substring(start, end));
            start = end;
        }
        return pieces;
    }

}

```

## 章节节点

```Java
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

```

## 代码围栏辅助类

```Java
package com.example.aicoderhelper.ai.rag;

/**
 * 代码围栏状态（``` / ~~~），用于在解析与切分时保持一致。
 */
class CodeFenceState {

    private boolean inFence;
    private String marker;
    private String openLine;

    boolean inFence() {
        return inFence;
    }

    String marker() {
        return marker;
    }

    String openLine() {
        return openLine;
    }

    void open(String marker, String openLine) {
        this.inFence = true;
        this.marker = marker;
        this.openLine = openLine;
    }

    void close() {
        this.inFence = false;
        this.marker = null;
        this.openLine = null;
    }

    /**
     * 从去除首尾空白的行中识别代码块围栏（``` 或 ~~~）。
     *
     * @param trimmed 去除首尾空白的行
     * @return 围栏标记或 null
     */
    static String markerOf(String trimmed) {
        if (trimmed == null) {
            return null;
        }
        if (trimmed.startsWith("```")) {
            return "```";
        }
        if (trimmed.startsWith("~~~")) {
            return "~~~";
        }
        return null;
    }

    /**
     * 使用与开头相同的缩进生成闭合围栏行。
     *
     * @param fenceOpenLine 开头围栏行
     * @param marker 围栏标记
     * @return 闭合围栏行
     */
    static String closeLine(String fenceOpenLine, String marker) {
        if (marker == null || marker.isEmpty()) {
            return "";
        }
        if (fenceOpenLine == null || fenceOpenLine.isEmpty()) {
            return marker;
        }
        int idx = fenceOpenLine.indexOf(marker);
        if (idx <= 0) {
            return marker;
        }
        return fenceOpenLine.substring(0, idx) + marker;
    }
}

```

