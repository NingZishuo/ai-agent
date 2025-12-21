package com.agent.domain.agent.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

/**
 * AiClientModelType类型枚举
 */
@Getter
@AllArgsConstructor
@NoArgsConstructor
public enum AiClientModelTypeEnumVO {

    DEEP_SEEK("deepseek", "deepseek"),
    OPEN_AI("openai", "openai" )
    ;

    /**
     * 名称
     */
    private String name;

    /**
     * code
     */
    private String code;


}
