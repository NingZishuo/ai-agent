package com.agent.domain.agent.service.armory;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.agent.domain.agent.model.entity.ArmoryCommandEntity;
import com.agent.domain.agent.model.valobj.AiAgentEnumVO;
import com.agent.domain.agent.model.valobj.AiClientToolMcpTransportTypeEnumVO;
import com.agent.domain.agent.model.valobj.AiClientToolMcpVO;
import com.agent.domain.agent.service.armory.factory.DefaultArmoryStrategyFactory;
import com.alibaba.fastjson.JSON;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientSseClientTransport;
import io.modelcontextprotocol.client.transport.ServerParameters;
import io.modelcontextprotocol.client.transport.StdioClientTransport;
import io.modelcontextprotocol.spec.McpSchema;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Map;


/**
 * AiClientToolMcp节点 组装mcp工具
 */
@Slf4j
@Service
public class AiClientToolMcpNode extends AbstractArmorySupport {


    @Autowired
    private AiClientModelNode aiClientModelNode;

    @Override
    protected String doApply(ArmoryCommandEntity armoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        List<AiClientToolMcpVO> aiClientToolMcpList = dynamicContext.getValue(getDataListName());
        log.info("AiClientToolMcp构建 MCP工具构建:{}", JSON.toJSONString(aiClientToolMcpList));
        if (aiClientToolMcpList == null || aiClientToolMcpList.isEmpty()) {
            log.info("没有需要构建的MCP工具");
            return router(armoryCommandEntity,dynamicContext);
        }

        for (AiClientToolMcpVO aiClientToolMcpVO : aiClientToolMcpList) {
            McpSyncClient mcpSyncClient = createMcpSyncClient(aiClientToolMcpVO);
            registerBean(getBeanNameById(aiClientToolMcpVO.getMcpId()),McpSyncClient.class,mcpSyncClient);
        }


        return router(armoryCommandEntity, dynamicContext);
    }

    @Override
    public StrategyHandler<ArmoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext, String> get(ArmoryCommandEntity armoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        return aiClientModelNode;
    }

    @Override
    protected String getBeanNameById(String beanId) {

        return AiAgentEnumVO.AI_CLIENT_TOOL_MCP.getBeanNameTag() + beanId;
    }

    @Override
    protected String getDataListName() {
        return AiAgentEnumVO.AI_CLIENT_TOOL_MCP.getDataName();
    }

    private McpSyncClient createMcpSyncClient(AiClientToolMcpVO aiClientToolMcpVO) {
        AiClientToolMcpTransportTypeEnumVO transportTypeEnumVO = AiClientToolMcpTransportTypeEnumVO.getEnumByCode(aiClientToolMcpVO.getTransportType());
        return transportTypeEnumVO.createAdvisorByTransportType(aiClientToolMcpVO);
    }


}
