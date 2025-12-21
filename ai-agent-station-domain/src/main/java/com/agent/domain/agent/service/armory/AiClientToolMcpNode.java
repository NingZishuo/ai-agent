package com.agent.domain.agent.service.armory;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.agent.domain.agent.model.entity.ArmoryCommandEntity;
import com.agent.domain.agent.model.valobj.AiAgentEnumVO;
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
import java.util.function.BiConsumer;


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
        String transportType = aiClientToolMcpVO.getTransportType();
        AiClientToolMcpVO.TransportConfigSse configSse = aiClientToolMcpVO.getTransportConfigSse();
        AiClientToolMcpVO.TransportConfigStdio configStdio = aiClientToolMcpVO.getTransportConfigStdio();
        McpSchema.InitializeResult initialize;
        McpSyncClient mcpSyncClient = null;
        switch (transportType) {
            case "sse":
                //1.填入mcp基本数据
                HttpClientSseClientTransport sseClientTransport = HttpClientSseClientTransport
                        .builder(configSse.getBaseUrl())
                        .sseEndpoint(configSse.getSseEndpoint())
                        .build();
                //2.组装mcp
                mcpSyncClient = McpClient.sync(sseClientTransport)
                        .requestTimeout(Duration.ofMinutes(aiClientToolMcpVO.getRequestTimeout()))
                        .build();
                //3.真正实现这个mcp通信
                initialize = mcpSyncClient.initialize();
                log.info("SSE MCP Initialized:{} ", initialize);
                break;
            case "stdio":
                Map<String, AiClientToolMcpVO.TransportConfigStdio.Stdio> stdioMap = configStdio.getStdioMap();
                for (String key : stdioMap.keySet()) {
                    AiClientToolMcpVO.TransportConfigStdio.Stdio stdio = stdioMap.get(key);
                    ServerParameters stdioParams = ServerParameters.builder(stdio.getCommand())
                            .args(stdio.getArgs())
                            .env(stdio.getEnv())
                            .build();
                    mcpSyncClient = McpClient.sync(new StdioClientTransport(stdioParams))
                            .requestTimeout(Duration.ofMinutes(aiClientToolMcpVO.getRequestTimeout())).build();
                    initialize = mcpSyncClient.initialize();
                    log.info("Stdio MCP Initialized:{} ", initialize);
                }
                break;
        }
        return mcpSyncClient;
    }


}
