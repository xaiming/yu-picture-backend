package com.yupi.yupicturebackend.api.imagesearch.sub;

import com.yupi.yupicturebackend.exception.BusinessException;
import com.yupi.yupicturebackend.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 获取以图搜图的搜索结果页面 URL（Bing）
 */
@Slf4j
public class GetImagePageUrlApi {

    /**
     * 根据图片 URL 获取 Bing 以图搜图的结果页面地址
     *
     * @param imageUrl 图片地址
     * @return Bing 搜索结果页面 URL
     */
    public static String getImagePageUrl(String imageUrl) {
        try {
            // 对图片 URL 进行编码
            String encodedImageUrl = URLEncoder.encode(imageUrl, StandardCharsets.UTF_8.name());
            // 构造 Bing 以图搜图地址
            String searchUrl = String.format(
                    "https://www.bing.com/images/search?view=detailv2&iss=sbi&form=SBIVSP&sbisrc=UrlPaste&q=imgurl:%s",
                    encodedImageUrl
            );
            log.info("以图搜图请求，图片URL：{}，搜索URL：{}", imageUrl, searchUrl);
            return searchUrl;
        } catch (Exception e) {
            log.error("构造搜索URL失败，图片URL：{}", imageUrl, e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "搜索失败");
        }
    }

    public static void main(String[] args) {
        String imageUrl = "https://www.codefather.cn/logo.png";
        String result = getImagePageUrl(imageUrl);
        System.out.println("搜索URL：" + result);
    }
}
