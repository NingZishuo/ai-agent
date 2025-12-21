package com.agent.domain.agent.service.armory;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.agent.domain.agent.model.entity.ArmoryCommandEntity;
import com.agent.domain.agent.model.valobj.*;
import com.agent.domain.agent.service.armory.factory.DefaultArmoryStrategyFactory;
import com.alibaba.fastjson.JSON;
import io.modelcontextprotocol.client.McpSyncClient;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * AiClientAdvisor节点 组装advisor顾问
 */
@Slf4j
@Service
public class AiClientAdvisorNode extends AbstractArmorySupport {

    @Autowired
    private AiClientNode aiClientNode;

    @Resource
    private VectorStore vectorStore;


    @Override
    protected String doApply(ArmoryCommandEntity armoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {

        List<AiClientAdvisorVO> aiClientAdvisorVOList = dynamicContext.getValue(getDataListName());
        log.info("AiClientAdvisorNode构建 顾问(记忆 RAG增强)的构建:{}", JSON.toJSONString(aiClientAdvisorVOList));

        if (aiClientAdvisorVOList == null || aiClientAdvisorVOList.isEmpty()) {
            log.info("没有需要构建的ai顾问");
            return router(armoryCommandEntity, dynamicContext);
        }

        for (AiClientAdvisorVO aiClientAdvisorVO : aiClientAdvisorVOList) {
            Advisor advisor = createAdvisor(aiClientAdvisorVO,vectorStore);
            registerBean(getBeanNameById(aiClientAdvisorVO.getAdvisorId()), Advisor.class,advisor);
        }

        return router(armoryCommandEntity, dynamicContext);
    }

    @Override
    public StrategyHandler<ArmoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext, String> get(ArmoryCommandEntity armoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        return aiClientNode;
    }


    @Override
    protected String getBeanNameById(String beanId) {
        return AiAgentEnumVO.AI_CLIENT_ADVISOR.getBeanNameTag() + beanId;
    }

    @Override
    protected String getDataListName() {
        return AiAgentEnumVO.AI_CLIENT_ADVISOR.getDataName();
    }

    private Advisor createAdvisor(AiClientAdvisorVO aiClientAdvisorVO,VectorStore vectorStore) {
        AiClientAdvisorTypeEnumVO advisorTypeEnumVO = AiClientAdvisorTypeEnumVO.getEnumByCode(aiClientAdvisorVO.getAdvisorType());
        return advisorTypeEnumVO.createAdvisor(aiClientAdvisorVO,vectorStore);
    }

}
