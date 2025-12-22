package com.agent.domain.agent.model.valobj;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientSseClientTransport;
import io.modelcontextprotocol.client.transport.ServerParameters;
import io.modelcontextprotocol.client.transport.StdioClientTransport;
import io.modelcontextprotocol.spec.McpSchema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.PromptChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * ToolMcpTransportType 通用枚举
 */
@Slf4j
@Getter
@AllArgsConstructor
@NoArgsConstructor
public enum AiClientAdvisorTypeEnumVO {


    PromptChatMemory("PromptChatMemory", "PromptChatMemory", "Prompt记忆,替换SystemMessage中的{memory}") {
        @Override
        public Advisor createAdvisor(AiClientAdvisorVO aiClientAdvisorVO, VectorStore vectorStore) {
            AiClientAdvisorVO.PromptChatMemory promptChatMemory = aiClientAdvisorVO.getPromptChatMemory();
            return PromptChatMemoryAdvisor.builder(
                    MessageWindowChatMemory.builder()
                            .maxMessages(promptChatMemory.getMaxMessages())
                            .build()
            ).build();
        }
    },
    RagAnswer("RagAnswer", "RagAnswer", "Rag增强,提取向量库中数据") {
        @Override
        public Advisor createAdvisor(AiClientAdvisorVO aiClientAdvisorVO, VectorStore vectorStore) {
            AiClientAdvisorVO.RagAnswer ragAnswer = aiClientAdvisorVO.getRagAnswer();
            return QuestionAnswerAdvisor.builder(vectorStore)
                    .searchRequest(SearchRequest.builder()
                            .topK(ragAnswer.getTopK())
                            .filterExpression(ragAnswer.getFilterExpression())
                            .build())
                    .build();
        }
    },
    MessageChatMemory("MessageChatMemory", "MessageChatMemory", "Message记忆,生成List<Message>(由UserMessage和AssistantMessage组成)插入到UserMessage之前") {
        @Override
        public Advisor createAdvisor(AiClientAdvisorVO aiClientAdvisorVO, VectorStore vectorStore) {
            AiClientAdvisorVO.MessageChatMemory messageChatMemory = aiClientAdvisorVO.getMessageChatMemory();
            return MessageChatMemoryAdvisor.builder(
                            MessageWindowChatMemory.builder()
                                    .maxMessages(messageChatMemory.getMaxMessages())
                                    .build())
                    .build();
        }
    };

    private static final Map<String, AiClientAdvisorTypeEnumVO> codeMap = new HashMap<String, AiClientAdvisorTypeEnumVO>();

    static {
        for (AiClientAdvisorTypeEnumVO advisorTypeEnumVO : AiClientAdvisorTypeEnumVO.values()) {
            codeMap.put(advisorTypeEnumVO.getCode(), advisorTypeEnumVO);
        }
    }


    /**
     * 名称
     */
    private String name;

    /**
     * code
     */
    private String code;

    /**
     * 描述
     */
    private String description;


    public static AiClientAdvisorTypeEnumVO getEnumByCode(String code) {
        if (code == null || code.isEmpty()) {
            return null;
        }

        if (!codeMap.containsKey(code)) {
            throw new RuntimeException("code:" + code + " is not exist");
        }
        return codeMap.get(code);
    }

    public abstract Advisor createAdvisor(AiClientAdvisorVO aiClientAdvisorVO, VectorStore vectorStore);
}
