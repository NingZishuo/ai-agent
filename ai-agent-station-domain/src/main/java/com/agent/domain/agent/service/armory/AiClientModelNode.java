package com.agent.domain.agent.service.armory;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.agent.domain.agent.model.entity.ArmoryCommandEntity;
import com.agent.domain.agent.model.valobj.AiAgentEnumVO;
import com.agent.domain.agent.model.valobj.AiClientModelTypeEnumVO;
import com.agent.domain.agent.model.valobj.AiClientModelVO;
import com.agent.domain.agent.service.armory.factory.DefaultArmoryStrategyFactory;
import com.alibaba.fastjson.JSON;
import io.modelcontextprotocol.client.McpSyncClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;


/**
 * AiClientModel节点 组装AiClientModel
 */
@Slf4j
@Service
public class AiClientModelNode extends AbstractArmorySupport{

    @Autowired
    private AiClientAdvisorNode aiClientAdvisorNode;

    @Override
    protected String doApply(ArmoryCommandEntity armoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {

        List<AiClientModelVO> aiClientModelList = dynamicContext.getValue(getDataListName());
        log.info("AiClientModel构建 模型构建:{}", JSON.toJSONString(aiClientModelList));
        if (aiClientModelList == null || aiClientModelList.isEmpty()) {
            log.info("没有需要构建的AiModel");
            return router(armoryCommandEntity,dynamicContext);
        }

        for (AiClientModelVO aiClientModelVO : aiClientModelList) {
            List<String> toolMcpBeanNames = aiClientModelVO.getToolMcpBeanNames();
            List<McpSyncClient> mcpClients = new ArrayList<>();
            for (String toolMcpBeanName : toolMcpBeanNames) {
                McpSyncClient mcpSyncClient = getBean(toolMcpBeanName, McpSyncClient.class);
                mcpClients.add(mcpSyncClient);
            }

            String modelType = aiClientModelVO.getModelType();
            if (modelType.equals(AiClientModelTypeEnumVO.OPEN_AI.getCode())){
                OpenAiChatModel openAiChatModel = OpenAiChatModel.builder()
                        .openAiApi(getBean(aiClientModelVO.getApiBeanName(), OpenAiApi.class))
                        .defaultOptions(OpenAiChatOptions.builder()
                                .model(aiClientModelVO.getModelName())
                                .toolCallbacks(new SyncMcpToolCallbackProvider(mcpClients).getToolCallbacks())
                                .build())
                        .build();
                registerBean(getBeanNameById(aiClientModelVO.getModelId()), ChatModel.class,openAiChatModel);
            }else if (modelType.equals(AiClientModelTypeEnumVO.DEEP_SEEK.getCode())){
                //None
            }
        }

        return router(armoryCommandEntity, dynamicContext);
    }

    @Override
    public StrategyHandler<ArmoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext, String> get(ArmoryCommandEntity armoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        return aiClientAdvisorNode;
    }

    @Override
    protected String getBeanNameById(String beanId) {
        return AiAgentEnumVO.AI_CLIENT_MODEL.getBeanNameTag()+beanId;
    }

    @Override
    protected String getDataListName() {
        return AiAgentEnumVO.AI_CLIENT_MODEL.getDataName();
    }

}
