package com.agent.domain.agent.service.armory.business.data;

import com.agent.domain.agent.model.entity.ArmoryCommandEntity;
import com.agent.domain.agent.service.armory.factory.DefaultArmoryStrategyFactory;

/**
 *数据加载策略
 */
public interface ILoadDataStrategy {

    void loadData(ArmoryCommandEntity armoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext dynamicContext);

}
