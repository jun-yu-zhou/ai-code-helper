package com.example.aicoderhelper.ai;

import com.example.aicoderhelper.ai.guardrail.SafeInputGuardrail;
import com.example.aicoderhelper.pojo.Report;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.guardrail.InputGuardrails;
import dev.langchain4j.service.spring.AiService;
import reactor.core.publisher.Flux;


@InputGuardrails({SafeInputGuardrail.class})
public interface AiCodeHelperService {

    /**
     * 流式输出
     * @param memoryId
     * @param userMessage
     * @return
     */
    @SystemMessage(fromResource = "system-prompt.txt")
    Flux<String> chatStream(@MemoryId Long memoryId, @UserMessage String userMessage);

}
