package com.imagevault.backend.api.imagesearch.sub;

import com.imagevault.backend.exception.BusinessException;
import com.imagevault.backend.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import org.jsoup.select.Elements;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


@Slf4j
public class GetImageFirstUrlApi {

    /**
     * 获取图片列表页面地址
     *
     * @param url
     * @return
     */
    public static String getImageFirstUrl(String url) {

        //使用Jsoup 获取HTML内容
        try {
            Document document = Jsoup.connect(url)
                    .timeout(5000)
                    .get();
            //获取所有<script> 标签
            Elements scripElements = (Elements) document.getElementsByTag("script");

            //遍历找到包含‘firstUrl'的脚本内容
            for (Element script : scripElements) {
                String scriptContent = script.html();
                if (scriptContent.contains("\"firstUrl\"")) {
                    //正则表达式提取firstUrl的值
                    Pattern pattern = Pattern.compile("\"firstUrl\"\\s*:\\s*\"(.*?)\"");
                    Matcher matcher = pattern.matcher(scriptContent);
                    if (matcher.find()) {
                        String firstUrl = matcher.group(1);
                        //处理转义字符
                        firstUrl = firstUrl.replace("\\/", "/");
                        return firstUrl;
                    }
                }
            }
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "未找到Url");
        } catch (Exception e) {
            log.error("搜索失败", e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "搜索失败");
        }
    }


    public static void main(String[] args) {
        //请求目标url
        String url = "https://www.bing.com/images/search?q=cat&form=HDRSC2&first=1&tsc=ImageHoverTitle";
        String firstUrl = getImageFirstUrl(url);
        System.out.println("搜索成功，结果URL：" + firstUrl);
    }

}
