package com.example.aicoderhelper.ai.rag;

/**
 * 代码围栏状态（``` / ~~~），用于在解析与切分时保持一致。
 */
class CodeFenceState {

    private boolean inFence; // 表示当前是否处于代码块围栏内部
    private String marker; // 表示当前代码块使用的围栏标记符号
    private String openLine; // 表示开启代码块的那一行的原始内容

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
