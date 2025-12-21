package com.agent.domain.agent.service.armory;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.agent.domain.agent.model.entity.ArmoryCommandEntity;
import com.agent.domain.agent.model.valobj.AiAgentEnumVO;
import com.agent.domain.agent.model.valobj.AiClientApiVO;
import com.agent.domain.agent.service.armory.factory.DefaultArmoryStrategyFactory;
import com.alibaba.fastjson.JSON;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * AiClient节点 组装AiClient的api节点
 */
@Slf4j
@Service
public class AiClientApiNode extends AbstractArmorySupport {


    @Autowired
    private AiClientToolMcpNode aiClientToolMcpNode;

    @Override
    protected String doApply(ArmoryCommandEntity armoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        log.info("AiClientApi构建 Api的构建:{}",JSON.toJSONString(armoryCommandEntity));

        List<AiClientApiVO> aiClientApiList = dynamicContext.getValue(getDataListName());

        if (aiClientApiList == null || aiClientApiList.isEmpty()) {
            log.info("没有需要构建的Ai Api");
            return router(armoryCommandEntity,dynamicContext);
        }

        for (AiClientApiVO aiClientApi : aiClientApiList) {
            OpenAiApi openAiApi = OpenAiApi.builder()
                    .baseUrl(aiClientApi.getBaseUrl())
                    .apiKey(aiClientApi.getApiKey())
                    .completionsPath(aiClientApi.getCompletionsPath())
                    .embeddingsPath(aiClientApi.getEmbeddingsPath())
                    .build();
            registerBean(getBeanNameById(aiClientApi.getApiId()),OpenAiApi.class,openAiApi);
        }
        return router(armoryCommandEntity,dynamicContext);
    }

    @Override
    public StrategyHandler<ArmoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext, String> get(ArmoryCommandEntity armoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        return aiClientToolMcpNode;
    }


    @Override
    protected String getBeanNameById(String beanId) {
        return AiAgentEnumVO.AI_CLIENT_API.getBeanNameTag()+beanId;
    }

    @Override
    protected String getDataListName() {
        return AiAgentEnumVO.AI_CLIENT_API.getDataName();
    }
}
