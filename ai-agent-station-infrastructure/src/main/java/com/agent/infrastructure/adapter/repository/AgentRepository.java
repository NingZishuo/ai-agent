package com.agent.infrastructure.adapter.repository;

import com.agent.domain.agent.adapter.repository.IAgentRepository;
import com.agent.domain.agent.model.valobj.*;
import com.agent.infrastructure.dao.*;
import com.agent.infrastructure.dao.po.*;
import com.alibaba.fastjson.JSON;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;


/**
 * AiAgent 仓储服务
 */
@Slf4j
@Repository
public class AgentRepository implements IAgentRepository {

    @Resource
    private IAiAgentDao aiAgentDao;

    @Resource
    private IAiAgentFlowConfigDao aiAgentFlowConfigDao;

    @Resource
    private IAiAgentTaskScheduleDao aiAgentTaskScheduleDao;

    @Resource
    private IAiClientAdvisorDao aiClientAdvisorDao;

    @Resource
    private IAiClientApiDao aiClientApiDao;

    @Resource
    private IAiClientConfigDao aiClientConfigDao;

    @Resource
    private IAiClientDao aiClientDao;

    @Resource
    private IAiClientModelDao aiClientModelDao;

    @Resource
    private IAiClientRagOrderDao aiClientRagOrderDao;

    @Resource
    private IAiClientSystemPromptDao aiClientSystemPromptDao;

    @Resource
    private IAiClientToolMcpDao aiClientToolMcpDao;


    @Override
    public List<AiClientApiVO> queryAiClientApiVOListByClientIds(List<String> clientIdList) {
        if (clientIdList == null || clientIdList.isEmpty()) {
            return List.of();
        }

        List<AiClientApiVO> result = new ArrayList<>();
        //防止出现重复aiClientApi
        Set<String> aiClentModelIdSet = new HashSet<>();

        for (String clientId : clientIdList) {
            //1. 通过clientId查询目标targetId
            List<AiClientConfig> aiClientConfigs = aiClientConfigDao.queryAiClientConfig(AiClientConfig.builder()
                    .sourceType(AiAgentEnumVO.AI_CLIENT.getCode())
                    .sourceId(clientId)
                    .targetType(AiAgentEnumVO.AI_CLIENT_MODEL.getCode())
                    .status(StatusVO.OPEN.getStatus())
                    .build());

            for (AiClientConfig aiClientConfig : aiClientConfigs) {
                String modelId = aiClientConfig.getTargetId();

                if (aiClentModelIdSet.contains(modelId)) {
                    continue;
                }
                aiClentModelIdSet.add(modelId);

                // 2. 通过modelId查询模型配置，获取apiId
                AiClientModel aiClientModel = aiClientModelDao.queryAiClientModel(AiClientModel.builder()
                        .modelId(modelId)
                        .status(StatusVO.OPEN.getStatus())
                        .build());

                if (aiClientModel != null) {
                    String apiId = aiClientModel.getApiId();
                    // 3. 通过apiId查询API配置信息
                    AiClientApi aiClientApi = aiClientApiDao.queryAiClientApi(AiClientApi.builder()
                            .apiId(apiId)
                            .status(StatusVO.OPEN.getStatus())
                            .build());
                    if (aiClientApi != null) {
                        // 4. 转换为VO对象
                        AiClientApiVO aiClientApiVO = AiClientApiVO.builder()
                                .apiId(aiClientApi.getApiId())
                                .baseUrl(aiClientApi.getBaseUrl())
                                .apiKey(aiClientApi.getApiKey())
                                .completionsPath(aiClientApi.getCompletionsPath())
                                .embeddingsPath(aiClientApi.getEmbeddingsPath())
                                .build();
                        result.add(aiClientApiVO);
                    }
                }
            }
        }

        return result;
    }


    @Override
    public List<AiClientModelVO> AiClientModelVOByClientIds(List<String> clientIdList) {
        if (clientIdList == null || clientIdList.isEmpty()) {
            return List.of();
        }

        List<AiClientModelVO> result = new ArrayList<>();
        //防止出现重复aiClientModel
        Set<String> aiClientModelIdSet = new HashSet<>();

        for (String clientId : clientIdList) {
            //1. 通过clientId查询目标targetId
            List<AiClientConfig> aiClientConfigs = aiClientConfigDao.queryAiClientConfig(AiClientConfig.builder()
                    .sourceType(AiAgentEnumVO.AI_CLIENT.getCode())
                    .sourceId(clientId)
                    .targetType(AiAgentEnumVO.AI_CLIENT_MODEL.getCode())
                    .status(StatusVO.OPEN.getStatus())
                    .build());

            for (AiClientConfig aiClientConfig : aiClientConfigs) {
                String modelId = aiClientConfig.getTargetId();

                if (aiClientModelIdSet.contains(modelId)) {
                    continue;
                }
                aiClientModelIdSet.add(modelId);

                // 2. 通过modelId查询模型配置，获取apiId
                AiClientModel aiClientModel = aiClientModelDao.queryAiClientModel(AiClientModel.builder()
                        .modelId(modelId)
                        .status(StatusVO.OPEN.getStatus())
                        .build());

                if (aiClientModel != null) {
                    List<AiClientConfig> configs = aiClientConfigDao.queryAiClientConfig(AiClientConfig.builder()
                            .sourceType(AiAgentEnumVO.AI_CLIENT_MODEL.getCode())
                            .sourceId(modelId)
                            .targetType(AiAgentEnumVO.AI_CLIENT_TOOL_MCP.getCode())
                            .status(StatusVO.OPEN.getStatus())
                            .build());

                    List<String> toolMcpIds = new ArrayList<>();
                    List<String> toolMcpBeanNames = new ArrayList<>();
                    configs.forEach(config -> {
                        toolMcpIds.add(config.getTargetId());
                        toolMcpBeanNames.add(AiAgentEnumVO.AI_CLIENT_TOOL_MCP.getBeanNameTag() + config.getTargetId());
                    });

                    // 转换为VO对象
                    AiClientModelVO aiClientModelVO = AiClientModelVO.builder()
                            .modelId(aiClientModel.getModelId())
                            .apiId(aiClientModel.getApiId())
                            .modelName(aiClientModel.getModelName())
                            .modelType(aiClientModel.getModelType())
                            .toolMcpIds(toolMcpIds)
                            .toolMcpBeanNames(toolMcpBeanNames)
                            .build();
                    result.add(aiClientModelVO);
                }

            }
        }

        return result;
    }

    @Override
    public List<AiClientToolMcpVO> AiClientToolMcpVOByClientIds(List<String> clientIdList) {
        if (clientIdList == null || clientIdList.isEmpty()) {
            return List.of();
        }

        List<AiClientToolMcpVO> result = new ArrayList<>();
        Set<String> processedMcpIds = new HashSet<>();

        for (String clientId : clientIdList) {
            // 1. 通过clientId查询关联的tool_mcp配置
            List<AiClientConfig> aiClientModelConfigs = aiClientConfigDao.queryAiClientConfig(AiClientConfig.builder()
                    .sourceType(AiAgentEnumVO.AI_CLIENT.getCode())
                    .sourceId(clientId)
                    .targetType(AiAgentEnumVO.AI_CLIENT_MODEL.getCode())
                    .status(StatusVO.OPEN.getStatus())
                    .build());

            for (AiClientConfig aiClientModelConfig : aiClientModelConfigs) {
                String modelId = aiClientModelConfig.getTargetId();
                List<AiClientConfig> aiModelToolMCPConfigs = aiClientConfigDao.queryAiClientConfig(AiClientConfig.builder()
                        .sourceType(AiAgentEnumVO.AI_CLIENT_MODEL.getCode())
                        .sourceId(modelId)
                        .targetType(AiAgentEnumVO.AI_CLIENT_TOOL_MCP.getCode())
                        .status(StatusVO.OPEN.getStatus())
                        .build());
                for (AiClientConfig configs : aiModelToolMCPConfigs) {
                    String mcpId = configs.getTargetId();

                    // 避免重复处理相同的mcpId
                    if (processedMcpIds.contains(mcpId)) {
                        continue;
                    }
                    processedMcpIds.add(mcpId);

                    // 2. 通过mcpId查询ai_client_tool_mcp表获取MCP工具配置
                    AiClientToolMcp toolMcp = aiClientToolMcpDao.queryByMcpId(mcpId);
                    if (toolMcp != null && toolMcp.getStatus() == 1) {
                        String transportType = toolMcp.getTransportType();
                        String transportConfig = toolMcp.getTransportConfig();
                        ObjectMapper objectMapper = new ObjectMapper();

                        AiClientToolMcpVO.TransportConfigSse configSse = null;
                        AiClientToolMcpVO.TransportConfigStdio configStdio = null;
                        try {
                            switch (transportType) {
                                case "sse":
                                    configSse = objectMapper.readValue(transportConfig, AiClientToolMcpVO.TransportConfigSse.class);
                                    break;
                                case "stdio":
                                    configStdio = new AiClientToolMcpVO.TransportConfigStdio();
                                    Map<String, AiClientToolMcpVO.TransportConfigStdio.Stdio> stdioMap = objectMapper.readValue(transportConfig, new TypeReference<>() {
                                    });
                                    configStdio.setStdioMap(stdioMap);
                                    break;
                            }
                        } catch (Exception e) {
                            log.error("解析传输配置失败: {}", e.getMessage(), e);
                        }

                        // 3. 转换为VO对象
                        AiClientToolMcpVO mcpVO = AiClientToolMcpVO.builder()
                                .mcpId(toolMcp.getMcpId())
                                .mcpName(toolMcp.getMcpName())
                                .transportType(toolMcp.getTransportType())
                                .transportConfig(toolMcp.getTransportConfig())
                                .requestTimeout(toolMcp.getRequestTimeout())
                                .transportConfigSse(configSse)
                                .transportConfigStdio(configStdio)
                                .build();

                        result.add(mcpVO);
                    }
                }
            }
        }
        return result;
    }

    @Override
    public Map<String,AiClientSystemPromptVO> AiClientSystemPromptVOByClientIds(List<String> clientIdList) {
        if (clientIdList == null || clientIdList.isEmpty()) {
            return new HashMap<>();
        }

        Map<String,AiClientSystemPromptVO> result = new HashMap<>();
        Set<String> processedPromptIds = new HashSet<>();

        for (String clientId : clientIdList) {
            // 1. 通过clientId查询关联的prompt配置
            List<AiClientConfig> configs = aiClientConfigDao.queryAiClientConfig(AiClientConfig.builder()
                    .sourceType(AiAgentEnumVO.AI_CLIENT.getCode())
                    .sourceId(clientId)
                    .targetType(AiAgentEnumVO.AI_CLIENT_SYSTEM_PROMPT.getCode())
                    .status(StatusVO.OPEN.getStatus())
                    .build());

            for (AiClientConfig config : configs) {
                String promptId = config.getTargetId();

                // 避免重复处理相同的promptId
                if (processedPromptIds.contains(promptId)) {
                    continue;
                }
                processedPromptIds.add(promptId);

                // 2. 通过promptId查询ai_client_system_prompt表获取系统提示词配置
                AiClientSystemPrompt systemPrompt = aiClientSystemPromptDao.queryByPromptId(promptId);
                if (systemPrompt != null && systemPrompt.getStatus() == 1) {
                    // 3. 转换为VO对象
                    AiClientSystemPromptVO promptVO = AiClientSystemPromptVO.builder()
                            .promptId(systemPrompt.getPromptId())
                            .promptName(systemPrompt.getPromptName())
                            .promptContent(systemPrompt.getPromptContent())
                            .description(systemPrompt.getDescription())
                            .build();

                    result.put(promptVO.getPromptId(),promptVO);
                }

            }
        }

        return result;
    }

    @Override
    public List<AiClientAdvisorVO> AiClientAdvisorVOByClientIds(List<String> clientIdList) {
        if (clientIdList == null || clientIdList.isEmpty()) {
            return List.of();
        }

        List<AiClientAdvisorVO> result = new ArrayList<>();
        Set<String> processedAdvisorIds = new HashSet<>();

        for (String clientId : clientIdList) {
            // 1. 查询客户端相关的advisor配置
            List<AiClientConfig> configs = aiClientConfigDao.queryAiClientConfig(AiClientConfig.builder()
                    .sourceType(AiAgentEnumVO.AI_CLIENT.getCode())
                    .sourceId(clientId)
                    .targetType(AiAgentEnumVO.AI_CLIENT_ADVISOR.getCode())
                    .status(StatusVO.OPEN.getStatus())
                    .build());

            for (AiClientConfig config : configs) {

                String advisorId = config.getTargetId();
                if (processedAdvisorIds.contains(advisorId)) {
                    continue;
                }
                processedAdvisorIds.add(advisorId);

                // 2. 查询advisor详细信息
                AiClientAdvisor aiClientAdvisor = aiClientAdvisorDao.queryByAdvisorId(advisorId);
                if (aiClientAdvisor == null || aiClientAdvisor.getStatus() != 1) {
                    continue;
                }

                // 3. 解析extParam中的配置
                AiClientAdvisorVO.PromptChatMemory promptChatMemory = null;
                AiClientAdvisorVO.MessageChatMemory messageChatMemory = null;
                AiClientAdvisorVO.RagAnswer ragAnswer = null;

                String extParam = aiClientAdvisor.getExtParam();
                if (extParam != null && !extParam.trim().isEmpty()) {
                    try {
                        switch (aiClientAdvisor.getAdvisorType()) {
                            case "PromptChatMemory":
                                // 解析chatMemory配置
                                promptChatMemory = JSON.parseObject(extParam, AiClientAdvisorVO.PromptChatMemory.class);
                                break;
                            case "MessageChatMemory":
                                // 解析ragAnswer配置
                                messageChatMemory = JSON.parseObject(extParam, AiClientAdvisorVO.MessageChatMemory.class);
                                break;
                            case "RagAnswer":
                                // 解析ragAnswer配置
                                ragAnswer = JSON.parseObject(extParam, AiClientAdvisorVO.RagAnswer.class);
                                break;
                            default:
                                break;
                        }
                    } catch (Exception e) {
                        // 解析失败时忽略，使用默认值null
                    }
                }

                // 4. 构建AiClientAdvisorVO对象
                AiClientAdvisorVO advisorVO = AiClientAdvisorVO.builder()
                        .advisorId(aiClientAdvisor.getAdvisorId())
                        .advisorName(aiClientAdvisor.getAdvisorName())
                        .advisorType(aiClientAdvisor.getAdvisorType())
                        .orderNum(aiClientAdvisor.getOrderNum())
                        .promptChatMemory(promptChatMemory)
                        .messageChatMemory(messageChatMemory)
                        .ragAnswer(ragAnswer)
                        .build();

                result.add(advisorVO);
            }
        }

        return result;
    }

    @Override
    public List<AiClientVO> AiClientVOByClientIds(List<String> clientIdList) {
        if (clientIdList == null || clientIdList.isEmpty()) {
            return List.of();
        }

        List<AiClientVO> result = new ArrayList<>();
        Set<String> processedClientIds = new HashSet<>();

        for (String clientId : clientIdList) {
            if (processedClientIds.contains(clientId)) {
                continue;
            }
            processedClientIds.add(clientId);

            // 1. 查询客户端基本信息
            AiClient aiClient = aiClientDao.queryByClientId(clientId);
            if (aiClient == null || aiClient.getStatus() == 0) {
                continue;
            }

            // 2. 查询客户端相关配置
            List<AiClientConfig> aiClientConfigs = aiClientConfigDao.queryAiClientConfig(AiClientConfig.builder()
                    .sourceType(AiAgentEnumVO.AI_CLIENT.getCode())
                    .sourceId(clientId)
                    .status(StatusVO.OPEN.getStatus())
                    .build());


            String modelId = null;
            List<String> promptIdList = new ArrayList<>();
            List<String> mcpIdList = new ArrayList<>();
            List<String> mcpBeanNameList = new ArrayList<>();
            List<String> advisorIdList = new ArrayList<>();
            List<String> advisorBeanNameList = new ArrayList<>();

            for (AiClientConfig aiClientConfig : aiClientConfigs) {
                String targetId = aiClientConfig.getTargetId();
                String targetType = aiClientConfig.getTargetType();
                if (targetType.equals(AiAgentEnumVO.AI_CLIENT_MODEL.getCode())) {
                    modelId = targetId;
                } else if (targetType.equals(AiAgentEnumVO.AI_CLIENT_SYSTEM_PROMPT.getCode())) {
                    promptIdList.add(targetId);
                } else if (targetType.equals(AiAgentEnumVO.AI_CLIENT_TOOL_MCP.getCode())) {
                    mcpIdList.add(targetId);
                    mcpBeanNameList.add(AiAgentEnumVO.AI_CLIENT_TOOL_MCP.getBeanNameTag() + targetId);
                } else if (targetType.equals(AiAgentEnumVO.AI_CLIENT_ADVISOR.getCode())) {
                    advisorIdList.add(targetId);
                    advisorBeanNameList.add(AiAgentEnumVO.AI_CLIENT_ADVISOR.getBeanNameTag() + targetId);
                }
            }

            // 3. 构建AiClientVO对象
            AiClientVO aiClientVO = AiClientVO.builder()
                    .clientId(aiClient.getClientId())
                    .clientName(aiClient.getClientName())
                    .description(aiClient.getDescription())
                    .modelId(modelId)
                    .promptIdList(promptIdList)
                    .mcpIdList(mcpIdList)
                    .mcpBeanNameList(mcpBeanNameList)
                    .advisorIdList(advisorIdList)
                    .advisorBeanNameList(advisorBeanNameList)
                    .build();
            result.add(aiClientVO);
        }
        return result;
    }

    @Override
    public List<AiClientApiVO> queryAiClientApiVOListByModelIds(List<String> modelIdList) {
        if (modelIdList == null || modelIdList.isEmpty()) {
            return List.of();
        }

        List<AiClientApiVO> result = new ArrayList<>();
        Set<String> processedAiClientApiIds = new HashSet<>();

        for (String modelId : modelIdList) {
            // 1. 通过modelId查询模型配置，获取apiId
            AiClientModel model = aiClientModelDao.queryByModelId(modelId);
            if (model == null || model.getStatus() == 0) {
                continue;
            }

            String apiId = model.getApiId();
            if (processedAiClientApiIds.contains(apiId)) {
                continue;
            }
            processedAiClientApiIds.add(apiId);

            // 2. 通过apiId查询API配置信息
            AiClientApi apiConfig = aiClientApiDao.queryByApiId(apiId);
            if (apiConfig == null || apiConfig.getStatus() == 0) {
                continue;
            }
            // 3. 转换为VO对象
            AiClientApiVO apiVO = AiClientApiVO.builder()
                    .apiId(apiConfig.getApiId())
                    .baseUrl(apiConfig.getBaseUrl())
                    .apiKey(apiConfig.getApiKey())
                    .completionsPath(apiConfig.getCompletionsPath())
                    .embeddingsPath(apiConfig.getEmbeddingsPath())
                    .build();

            result.add(apiVO);
        }

        return result;
    }

    @Override
    public List<AiClientModelVO> AiClientModelVOByModelIds(List<String> modelIdList) {
        if (modelIdList == null || modelIdList.isEmpty()) {
            return List.of();
        }

        List<AiClientModelVO> result = new ArrayList<>();

        Set<String> processedAiClientModelIds = new HashSet<>();

        for (String modelId : modelIdList) {
            // 通过modelId查询模型配置
            AiClientModel model = aiClientModelDao.queryByModelId(modelId);
            if (model == null || model.getStatus() == 0 || processedAiClientModelIds.contains(modelId)) {
                continue;
            }
            processedAiClientModelIds.add(modelId);

            List<AiClientConfig> aiClientConfigs = aiClientConfigDao.queryAiClientConfig(AiClientConfig.builder()
                    .sourceType(AiAgentEnumVO.AI_CLIENT_MODEL.getCode())
                    .sourceId(modelId)
                    .targetType(AiAgentEnumVO.AI_CLIENT_TOOL_MCP.getCode())
                    .status(StatusVO.OPEN.getStatus())
                    .build());

            List<String> toolMcpIds = new ArrayList<>();
            List<String> toolMcpBeanNames = new ArrayList<>();
            aiClientConfigs.forEach(aiClientConfig -> {
                toolMcpIds.add(aiClientConfig.getTargetId());
                toolMcpBeanNames.add(AiAgentEnumVO.AI_CLIENT_TOOL_MCP.getBeanNameTag() + aiClientConfig.getTargetId());
            });


            // 转换为VO对象
            AiClientModelVO modelVO = AiClientModelVO.builder()
                    .modelId(model.getModelId())
                    .apiId(model.getApiId())
                    .modelName(model.getModelName())
                    .modelType(model.getModelType())
                    .toolMcpIds(toolMcpIds)
                    .toolMcpBeanNames(toolMcpBeanNames)
                    .build();
            result.add(modelVO);
        }
        return result;
    }

}
