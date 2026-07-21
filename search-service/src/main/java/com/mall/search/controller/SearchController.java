package com.mall.search.controller;

import cn.hutool.core.util.StrUtil;
import com.mall.api.dto.ItemDTO;
import com.mall.common.domain.PageDTO;
import com.mall.search.domain.po.ItemDoc;
import com.mall.search.domain.query.ItemPageQuery;
import com.mall.search.service.Impl.SearchService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Api(tags = "搜索管理接口")
@RestController
@RequestMapping("/search")
@RequiredArgsConstructor
public class SearchController {

 private final     SearchService searchService;

@ApiOperation("搜索商品")
@GetMapping("/list")
public PageDTO<ItemDoc> search(ItemPageQuery query){
    PageDTO<ItemDoc>  result  =   searchService.search(query);
    return result;
}

}
