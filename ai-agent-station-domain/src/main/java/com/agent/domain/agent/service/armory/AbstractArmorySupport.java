package com.agent.domain.agent.service.armory;


import cn.bugstack.wrench.design.framework.tree.AbstractMultiThreadStrategyRouter;
import com.agent.domain.agent.adapter.repository.IAgentRepository;
import com.agent.domain.agent.model.entity.ArmoryCommandEntity;
import com.agent.domain.agent.service.armory.factory.DefaultArmoryStrategyFactory;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.GenericApplicationContext;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

/**
 * 装配支撑类
 */
@Slf4j
public abstract class AbstractArmorySupport extends AbstractMultiThreadStrategyRouter<ArmoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext, String> {

    @Resource
    private GenericApplicationContext applicationContext;

    @Resource
    protected ThreadPoolExecutor threadPoolExecutor;

    @Resource
    protected IAgentRepository iAgentRepository;

    @Override
    protected void multiThread(ArmoryCommandEntity armoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws ExecutionException, InterruptedException, TimeoutException {
        //None

    }

    /**
     * 通过Id得到对应beanName,为了放入ioc容器
     * @param beanId
     * @return 新的beanName
     */
    protected String getBeanNameById(String beanId) {

        return null;
    }

    /**
     * 返回数据集合的名称
     * @return
     */
    protected String getDataListName() {

        return null;
    }


    protected synchronized <T> void registerBean(String beanName, Class<T> clazz, T beanInstance) {
        log.info("register bean class:{} beanName:{} ", clazz.getSimpleName(), beanName);
        //默认使用单例,需要多例后面还有额外参数可选
        if (applicationContext.containsBeanDefinition(beanName)) {
            applicationContext.removeBeanDefinition(beanName);
        }
        applicationContext.registerBean(beanName, clazz, () -> beanInstance);
        log.info("register success");
    }

    protected <T> T getBean(String beanName, Class<T> clazz) {
        log.info("get bean class:{} beanName:{} ", clazz.getSimpleName(), beanName);
        T bean = applicationContext.getBean(beanName, clazz);
        log.info("get bean success");
        return bean;
    }


}
