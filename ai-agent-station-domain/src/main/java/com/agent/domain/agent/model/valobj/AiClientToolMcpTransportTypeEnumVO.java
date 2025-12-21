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
public enum AiClientToolMcpTransportTypeEnumVO {

    SSE("sse传输", "sse") {
        @Override
        public McpSyncClient createAdvisorByTransportType(AiClientToolMcpVO aiClientToolMcpVO) {
            AiClientToolMcpVO.TransportConfigSse configSse = aiClientToolMcpVO.getTransportConfigSse();
            //1.填入mcp基本数据
            HttpClientSseClientTransport sseClientTransport = HttpClientSseClientTransport
                    .builder(configSse.getBaseUrl())
                    .sseEndpoint(configSse.getSseEndpoint())
                    .build();
            //2.组装mcp
            McpSyncClient mcpSyncClient = McpClient.sync(sseClientTransport)
                    .requestTimeout(Duration.ofMinutes(aiClientToolMcpVO.getRequestTimeout()))
                    .build();
            //3.真正实现这个mcp通信
            McpSchema.InitializeResult initialize = mcpSyncClient.initialize();
            log.info("SSE MCP Initialized:{} ", initialize);
            return mcpSyncClient;
        }
    },
    STDIO("stdio传输", "stdio") {
        @Override
        public McpSyncClient createAdvisorByTransportType(AiClientToolMcpVO aiClientToolMcpVO) {
            McpSyncClient mcpSyncClient = null;
            AiClientToolMcpVO.TransportConfigStdio configStdio = aiClientToolMcpVO.getTransportConfigStdio();
            Map<String, AiClientToolMcpVO.TransportConfigStdio.Stdio> stdioMap = configStdio.getStdioMap();
            for (String key : stdioMap.keySet()) {
                AiClientToolMcpVO.TransportConfigStdio.Stdio stdio = stdioMap.get(key);
                ServerParameters stdioParams = ServerParameters.builder(stdio.getCommand())
                        .args(stdio.getArgs())
                        .env(stdio.getEnv())
                        .build();
                mcpSyncClient = McpClient.sync(new StdioClientTransport(stdioParams))
                        .requestTimeout(Duration.ofMinutes(aiClientToolMcpVO.getRequestTimeout())).build();
                McpSchema.InitializeResult initialize = mcpSyncClient.initialize();
                log.info("Stdio MCP Initialized:{} ", initialize);
            }
            return mcpSyncClient;
        }
    };

    private static final Map<String, AiClientToolMcpTransportTypeEnumVO> codeMap = new HashMap<String, AiClientToolMcpTransportTypeEnumVO>();

    static {
        for (AiClientToolMcpTransportTypeEnumVO transportTypeVO : AiClientToolMcpTransportTypeEnumVO.values()) {
            codeMap.put(transportTypeVO.getCode(), transportTypeVO);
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


    public static AiClientToolMcpTransportTypeEnumVO getEnumByCode(String code) {
        if (code == null || code.isEmpty()) {
            return null;
        }

        if (!codeMap.containsKey(code)) {
            throw new RuntimeException("code:" + code + " is not exist");
        }
        return codeMap.get(code);
    }

    public abstract McpSyncClient createAdvisorByTransportType(AiClientToolMcpVO aiClientToolMcpVO);


}
