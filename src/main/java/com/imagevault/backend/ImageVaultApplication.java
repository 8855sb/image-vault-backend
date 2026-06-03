package com.imagevault.backend;

import org.apache.shardingsphere.spring.boot.ShardingSphereAutoConfiguration;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication(exclude = {ShardingSphereAutoConfiguration.class})
@EnableAsync
@MapperScan("com.imagevault.backend.mapper")
@EnableAspectJAutoProxy(exposeProxy = true)
public class ImageVaultApplication {

    public static void main(String[] args) {
        SpringApplication.run(ImageVaultApplication.class, args);
    }

}
