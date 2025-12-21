package com.agent.domain.agent.model.entity;

import com.agent.domain.agent.model.valobj.AiAgentEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 装配命令
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ArmoryCommandEntity {

    /**
     * 命令类型
     */
    private String commandType;

    /**
     * 命令索引（clientId、modelId、apiId...）
     */
    private List<String> commandIdList;

    /**
     * 直接获取对应加载策略
     */
    public String getLoadDataStrategy(){
       return AiAgentEnumVO.getEnumByCode(commandType).getLoadDataStrategy();
    }
}
