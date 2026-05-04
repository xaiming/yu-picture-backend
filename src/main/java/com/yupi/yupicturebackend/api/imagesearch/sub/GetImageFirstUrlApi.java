package com.yupi.yupicturebackend.api.imagesearch.sub;

import com.yupi.yupicturebackend.exception.BusinessException;
import com.yupi.yupicturebackend.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 从 Bing 搜索结果页面获取相似图片列表页面地址
 */
@Slf4j
public class GetImageFirstUrlApi {

    /**
     * 从 Bing 搜索结果页面中提取相似图片列表的 URL
     *
     * @param url Bing 搜索结果页面 URL
     * @return 相似图片列表的 URL（实际上对于 Bing，直接返回相同 URL 由 GetImageListApi 解析）
     */
    public static String getImageFirstUrl(String url) {
        try {
            // 直接请求 Bing 搜索结果页面获取 HTML
            Document document = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                    .timeout(10000)
                    .get();

            // Bing 的相似图片结果直接在搜索结果页面中，返回该页面 URL 供下一步解析
            // 验证页面是否包含相似图片区域
            Elements imgElements = document.select("img.mimg");
            if (imgElements.isEmpty()) {
                // 尝试另一种选择器
                imgElements = document.select(".imgpt img");
            }
            if (imgElements.isEmpty()) {
                log.warn("Bing搜索结果页面未找到图片元素，可能页面结构变化，URL：{}", url);
            }
            log.info("Bing搜索结果页面找到 {} 张图片", imgElements.size());
            // 对于 Bing，搜索结果和图片列表在同一个页面，直接传递 URL
            return url;
        } catch (Exception e) {
            log.error("获取Bing搜索结果页面失败，URL：{}", url, e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "搜索失败");
        }
    }

    public static void main(String[] args) {
        String url = "https://www.bing.com/images/search?view=detailv2&iss=sbi&form=SBIVSP&sbisrc=UrlPaste&q=imgurl:https%3A%2F%2Fwww.codefather.cn%2Flogo.png";
        String result = getImageFirstUrl(url);
        System.out.println("搜索成功，结果 URL：" + result);
    }
}
