package com.agent.domain.agent.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Agent 通用枚举
 */
@Getter
@AllArgsConstructor
@NoArgsConstructor
public enum StatusVO {

    OPEN("客户端模型开启", 1),
    CLOSE("客户端模型关闭", 0),

    ;

    /**
     * 名称
     */
    private String name;

    /**
     * 状态
     */
    private Integer status;



}
