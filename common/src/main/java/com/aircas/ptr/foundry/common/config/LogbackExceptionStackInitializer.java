package com.aircas.ptr.foundry.common.config;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.LoggingEvent;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.stereotype.Component;

/**
 * 启动时先创建一次带异常的日志事件，让 ThrowableProxy 在类加载器正常时完成加载。
 * 否则 Tomcat 事后记录套接字异常时，嵌套 jar 打不开就会报 NoClassDefFoundError，把原始错误盖住。
 */
@Component
public class LogbackExceptionStackInitializer implements InitializingBean {

    @Override
    public void afterPropertiesSet() {
        if (!(LoggerFactory.getLogger(LogbackExceptionStackInitializer.class) instanceof ch.qos.logback.classic.Logger logger)) {
            return;
        }
        new LoggingEvent(LogbackExceptionStackInitializer.class.getName(), logger, Level.INFO,
                "日志异常栈初始化", new IllegalStateException("init"), null);
    }
}
