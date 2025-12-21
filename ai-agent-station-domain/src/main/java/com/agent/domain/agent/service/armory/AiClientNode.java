package com.agent.domain.agent.service.armory;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.agent.domain.agent.model.entity.ArmoryCommandEntity;
import com.agent.domain.agent.model.valobj.AiAgentEnumVO;
import com.agent.domain.agent.model.valobj.AiClientSystemPromptVO;
import com.agent.domain.agent.model.valobj.AiClientVO;
import com.agent.domain.agent.service.armory.factory.DefaultArmoryStrategyFactory;
import com.alibaba.fastjson.JSON;
import io.modelcontextprotocol.client.McpSyncClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * AiClientModel节点 组装AiClient节点
 */
@Slf4j
@Service
public class AiClientNode extends AbstractArmorySupport {

    @Override
    protected String doApply(ArmoryCommandEntity armoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        List<AiClientVO> aiClientVOList = dynamicContext.getValue(getDataListName());
        log.info("AiClientNode的构建 AiClient:{}", JSON.toJSONString(aiClientVOList));

        if (aiClientVOList == null || aiClientVOList.isEmpty()) {
            log.info("没有需要构建的Ai Api");
            return router(armoryCommandEntity, dynamicContext);
        }

        Map<String, AiClientSystemPromptVO> systemPromptMap = dynamicContext.getValue(AiAgentEnumVO.AI_CLIENT_SYSTEM_PROMPT.getDataName());

        for (AiClientVO aiClientVO : aiClientVOList) {
            // 1. 预设话术
            StringBuilder defaultSystem = new StringBuilder();
            List<String> promptIdList = aiClientVO.getPromptIdList();
            for (String promptId : promptIdList) {
                AiClientSystemPromptVO aiClientSystemPromptVO = systemPromptMap.get(promptId);
                if (aiClientSystemPromptVO != null) {
                    defaultSystem.append("\n").append(aiClientSystemPromptVO.getPromptContent());
                }
            }


            // 2. 对话模型
            ChatModel chatModel = getBean(aiClientVO.getModelBeanName(), ChatModel.class);

            // 3. MCP 服务
            List<String> toolMcpBeanNames = aiClientVO.getMcpBeanNameList();
            List<McpSyncClient> mcpClients = new ArrayList<>();
            for (String toolMcpBeanName : toolMcpBeanNames) {
                mcpClients.add(getBean(toolMcpBeanName, McpSyncClient.class));
            }

            // 4. advisor 顾问角色
            List<String> advisorBeanNames = aiClientVO.getAdvisorBeanNameList();
            List<Advisor> advisors = new ArrayList<>();
            for (String advisorBeanName : advisorBeanNames) {
                advisors.add(getBean(advisorBeanName, Advisor.class));
            }

            // 5. 构建对话客户端
            ChatClient chatClient = ChatClient.builder(chatModel)
                    .defaultSystem(defaultSystem.toString())
                    .defaultToolCallbacks(new SyncMcpToolCallbackProvider(mcpClients).getToolCallbacks())
                    .defaultAdvisors(advisors)
                    .build();

            registerBean(getBeanNameById(aiClientVO.getClientId()), ChatClient.class, chatClient);
        }
        return router(armoryCommandEntity, dynamicContext);
    }

    @Override
    public StrategyHandler<ArmoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext, String> get(ArmoryCommandEntity armoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        return null;
    }


    @Override
    protected String getBeanNameById(String beanId) {
        return AiAgentEnumVO.AI_CLIENT.getBeanNameTag() + beanId;
    }

    @Override
    protected String getDataListName() {
        return AiAgentEnumVO.AI_CLIENT.getDataName();
    }

}
