package com.imagevault.backend.api.imagesearch;

import com.imagevault.backend.api.imagesearch.model.ImageSearchResult;
import com.imagevault.backend.api.imagesearch.sub.GetImageFirstUrlApi;
import com.imagevault.backend.api.imagesearch.sub.GetImageListApi;
import com.imagevault.backend.api.imagesearch.sub.GetImagePageUrlApi;

import java.util.List;

public class ImageSearchApiFacade {


    /**
     * 搜索图片
     *
     * @param imageUrl
     * @return
     */
    public static List<ImageSearchResult> searchImage(String imageUrl) {
        String imagePageUrl = GetImagePageUrlApi.getImagePageUrl(imageUrl);
        String imageFirstUrl = GetImageFirstUrlApi.getImageFirstUrl(imagePageUrl);
        List<ImageSearchResult> imageList = GetImageListApi.getImageList(imageFirstUrl);
        return imageList;
    }

    public static void main(String[] args) {
        List<ImageSearchResult> imageList = searchImage("https://picsum.photos/200/300");
        System.out.println("结果列表" + imageList);
    }
}
