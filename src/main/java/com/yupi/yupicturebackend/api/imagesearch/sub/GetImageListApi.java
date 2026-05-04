package com.yupi.yupicturebackend.api.imagesearch.sub;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.yupi.yupicturebackend.api.imagesearch.model.ImageSearchResult;
import com.yupi.yupicturebackend.exception.BusinessException;
import com.yupi.yupicturebackend.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.List;

/**
 * 从 Bing 搜索结果页面提取相似图片列表
 */
@Slf4j
public class GetImageListApi {

    /**
     * 获取图片列表
     *
     * @param url Bing 搜索结果页面 URL
     * @return 相似图片列表
     */
    public static List<ImageSearchResult> getImageList(String url) {
        try {
            // 请求 Bing 搜索结果页面
            Document document = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                    .timeout(15000)
                    .get();

            List<ImageSearchResult> resultList = new ArrayList<>();

            // 方式1: 从 <a class="iusc"> 元素的 m 属性中提取（Bing 标准图片搜索结果）
            Elements anchorElements = document.select("a.iusc");
            for (Element anchor : anchorElements) {
                String mAttr = anchor.attr("m");
                if (mAttr.isEmpty()) {
                    continue;
                }
                try {
                    JSONObject mJson = JSONUtil.parseObj(mAttr);
                    String thumbUrl = mJson.getStr("turl");  // 缩略图
                    String fromUrl = mJson.getStr("purl");    // 来源页面
                    if (thumbUrl == null || thumbUrl.isEmpty()) {
                        continue;
                    }
                    ImageSearchResult result = new ImageSearchResult();
                    result.setThumbUrl(thumbUrl);
                    result.setFromUrl(fromUrl != null ? fromUrl : "");
                    resultList.add(result);
                } catch (Exception ex) {
                    // 单条解析失败，跳过
                    log.debug("解析单个图片结果失败: {}", mAttr, ex);
                }
            }

            // 方式2: 如果方式1没找到，尝试从 img.mimg 标签提取
            if (resultList.isEmpty()) {
                Elements imgElements = document.select("img.mimg");
                for (Element img : imgElements) {
                    String thumbUrl = img.attr("src");
                    if (thumbUrl.isEmpty()) {
                        thumbUrl = img.attr("data-src");
                    }
                    if (thumbUrl.isEmpty()) {
                        continue;
                    }
                    // 获取父元素链接
                    Element parent = img.parent();
                    String fromUrl = "";
                    if (parent != null && "a".equals(parent.tagName())) {
                        fromUrl = parent.attr("href");
                    }
                    ImageSearchResult result = new ImageSearchResult();
                    result.setThumbUrl(thumbUrl);
                    result.setFromUrl(fromUrl);
                    resultList.add(result);
                }
            }

            log.info("Bing以图搜图获取到 {} 个结果", resultList.size());

            if (resultList.isEmpty()) {
                // 记录页面内容便于调试
                log.warn("未从Bing页面中提取到图片结果，页面标题：{}", document.title());
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "未获取到相似图片");
            }

            return resultList;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取图片列表失败，URL：{}", url, e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "获取图片列表失败");
        }
    }

    public static void main(String[] args) {
        String url = "https://www.bing.com/images/search?view=detailv2&iss=sbi&form=SBIVSP&sbisrc=UrlPaste&q=imgurl:https%3A%2F%2Fwww.codefather.cn%2Flogo.png";
        List<ImageSearchResult> imageList = getImageList(url);
        System.out.println("搜索成功，共 " + imageList.size() + " 个结果");
        imageList.forEach(r -> System.out.println("  " + r.getThumbUrl() + " -> " + r.getFromUrl()));
    }
}
