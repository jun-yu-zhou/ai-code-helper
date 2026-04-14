package com.example.aicoderhelper.ai.guardrail;

import java.util.HashMap;
import java.util.Map;

/**
 * DFA 树节点类
 * 用于存储敏感词的字符路径状态
 */
public class DfaNode {

    /**
     * 子节点映射表
     * Key: 字符
     * Value: 对应的下一个节点
     */
    public Map<Character, DfaNode> children = new HashMap<>();

    /**
     * 是否为敏感词的结束标记
     */
    public boolean isEnd = false;
}
