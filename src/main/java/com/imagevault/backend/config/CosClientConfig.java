package com.imagevault.backend.config;


import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.auth.COSCredentials;
import com.qcloud.cos.http.HttpProtocol;
import com.qcloud.cos.region.Region;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "cos.client")
@Data
public class CosClientConfig {

    /**
     * 腾讯云对象存储的域名
     */
    private String host;


    /**
     * 腾讯云对象存储的密钥
     */
    private String secretId;

    /**
     * 腾讯云对象存储的密钥(不要泄漏)
     */
    private String secretKey;

    /**
     * 腾讯云对象存储的区域
     */
    private String region;

    /**
     * 腾讯云对象存储的桶
     */
    private String bucket;


    @Bean
    public COSClient cosClient() {
        //初始化用户身份信息(secretId, secretKey)
        COSCredentials cred = new BasicCOSCredentials(secretId, secretKey);
        //设置bucket的区域，COS地域的简称请参照 https://qcloud.com/document/product/436/6224
        ClientConfig clientConfig = new ClientConfig(new Region(region));

        //这里建议设置使用https协议
        clientConfig.setHttpProtocol(HttpProtocol.https);
        //生成cos客户端
        return new COSClient(cred, clientConfig);

    }


}
