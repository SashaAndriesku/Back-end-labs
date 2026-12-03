package org.example.orderservice.config;

import lombok.extern.slf4j.Slf4j;
import org.h2.tools.Server;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.sql.SQLException;

@Slf4j
@Configuration
@ConditionalOnProperty(prefix = "h2.tcp.server", name = "enabled", havingValue = "true")
public class H2TcpServerConfig {

    @Bean(initMethod = "start", destroyMethod = "stop")
    public Server h2TcpServer() throws SQLException {
        log.info("Starting embedded H2 TCP server on port 9092 for multi-instance ShedLock sharing");
        return Server.createTcpServer("-tcp", "-tcpAllowOthers", "-tcpPort", "9092", "-ifNotExists");
    }

    @Bean
    public static BeanFactoryPostProcessor dataSourceDependsOnH2TcpServer() {
        return beanFactory -> {
            if (beanFactory.containsBeanDefinition("dataSource") && beanFactory.containsBeanDefinition("h2TcpServer")) {
                beanFactory.getBeanDefinition("dataSource").setDependsOn("h2TcpServer");
            }
        };
    }
}