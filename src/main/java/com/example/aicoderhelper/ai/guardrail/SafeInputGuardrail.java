package com.example.aicoderhelper.ai.guardrail;

import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.InputGuardrailResult;
import lombok.extern.slf4j.Slf4j;

import java.util.Set;

/**
 * 安全检测输入护轨 (基于 DFA/Trie 算法)
 */
@Slf4j
public class SafeInputGuardrail implements InputGuardrail {

    // 定义中文敏感词词典 (20个)
    private static final Set<String> SENSITIVE_WORDS = Set.of(
            "杀人", "暴力", "色情", "赌博", "毒品", "违法", "恐怖", "自杀", "炸弹", "抢劫",
            "杀生", "洗钱", "卖淫", "吸毒", "枪支", "砍人", "造谣", "绑架", "纵火", "邪教"
    );

    // DFA 树的根节点
    private final DfaNode rootNode;

    /**
     * 构造函数，初始化 DFA 树
     */
    public SafeInputGuardrail() {
        this.rootNode = new DfaNode();
        initDFA();
    }

    /**
     * 初始化 DFA 树结构
     */
    private void initDFA() {
        for (String word : SENSITIVE_WORDS) {
            DfaNode currentNode = rootNode;

            for (int i = 0; i < word.length(); i++) {
                char c = word.charAt(i);
                // 转换为小写以兼容中英文混合
                char key = Character.toLowerCase(c);

                // 1. 先尝试从当前节点的子节点中获取
                DfaNode childNode = currentNode.children.get(key);

                // 2. 如果子节点不存在，说明这是一个新的路径分支，创建新节点
                if (childNode == null) {
                    childNode = new DfaNode();
                    currentNode.children.put(key, childNode);
                }

                // 3. 将当前指针移动到子节点，准备处理下一个字符
                currentNode = childNode;
            }

            // 4. 循环结束后，标记当前节点为某个敏感词的结束位置
            currentNode.isEnd = true;
        }
    }

    /**
     * 检测用户输入是否安全
     */
    @Override
    public InputGuardrailResult validate(UserMessage userMessage) {
        String inputText = userMessage.singleText();

        if (inputText == null || inputText.isEmpty()) {
            return success();
        }

        DfaNode current = rootNode;

        // 遍历输入文本的每一个字符（包括中文）
        for (int i = 0; i < inputText.length(); i++) {
            char c = inputText.charAt(i);
            char key = Character.toLowerCase(c);

            // 1. 尝试从当前节点获取子节点
            DfaNode next = current.children.get(key);

            if (next == null) {
                // 2. 当前路径不匹配，检查该字符是否能开启新的敏感词
                next = rootNode.children.get(key);

                if (next == null) {
                    // 3. 该字符既不是当前路径的延续，也不是新词的开头，跳过
                    current = rootNode;
                    continue;
                }
            }

            // 4. 检查是否匹配到了完整的敏感词
            if (next.isEnd) {
                return fatal("Sensitive word detected");
            }

            // 5. 指针下移
            current = next;
        }

        log.info("输入安全");
        return success();
    }
}
