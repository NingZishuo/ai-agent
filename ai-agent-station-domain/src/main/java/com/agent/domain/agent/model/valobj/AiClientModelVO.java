package com.agent.domain.agent.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 聊天模型配置，值对象
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AiClientModelVO {

    /**
     * 全局唯一模型ID
     */
    private String modelId;

    /**
     * 关联的API配置ID
     */
    private String apiId;

    /**
     * 模型名称
     */
    private String modelName;

    /**
     * 模型类型：openai、deepseek、claude
     */
    private String modelType;

    /**
     * 工具 mcp ids
     */
    private List<String> toolMcpIds;

    /**
     * 工具 mcp beanNameList
     */
    private List<String> toolMcpBeanNames;

    public String getApiBeanName(){
        return AiAgentEnumVO.AI_CLIENT_API.getBeanNameTag()+apiId;
    }


}
