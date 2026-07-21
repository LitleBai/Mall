package com.mall.search.service.Impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;

import com.mall.api.client.ItemClient;
import com.mall.api.dto.ItemDTO;
import com.mall.common.domain.PageDTO;
import com.mall.search.domain.po.ItemDoc;
import com.mall.search.domain.query.ItemPageQuery;
import com.mall.search.service.ISerchService;
import lombok.RequiredArgsConstructor;
import org.elasticsearch.action.bulk.BulkRequest;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.client.indices.CreateIndexRequest;
import org.elasticsearch.common.xcontent.XContentType;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.SearchHits;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SearchService implements ISerchService {
private final ItemClient itemClient;

private final RestHighLevelClient client;
    //索引
    static final String MAPPING_TEMPLATE = "{\n" +
            "  \"mappings\": {\n" +
            "    \"properties\": {\n" +
            "      \"id\": {\n" +
            "        \"type\": \"keyword\"\n" +
            "      },\n" +
            "      \"name\":{\n" +
            "        \"type\": \"text\",\n" +
            "        \"analyzer\": \"ik_max_word\"\n" +
            "      },\n" +
            "      \"price\":{\n" +
            "        \"type\": \"integer\"\n" +
            "      },\n" +
            "      \"stock\":{\n" +
            "        \"type\": \"integer\"\n" +
            "      },\n" +
            "      \"image\":{\n" +
            "        \"type\": \"keyword\",\n" +
            "        \"index\": false\n" +
            "      },\n" +
            "      \"category\":{\n" +
            "        \"type\": \"keyword\"\n" +
            "      },\n" +
            "      \"brand\":{\n" +
            "        \"type\": \"keyword\"\n" +
            "      },\n" +
            "      \"sold\":{\n" +
            "        \"type\": \"integer\"\n" +
            "      },\n" +
            "      \"commentCount\":{\n" +
            "        \"type\": \"integer\"\n" +
            "      },\n" +
            "      \"isAD\":{\n" +
            "        \"type\": \"boolean\"\n" +
            "      },\n" +
            "      \"updateTime\":{\n" +
            "        \"type\": \"date\"\n" +
            "      }\n" +
            "    }\n" +
            "  }\n" +
            "}";

    @Override
    public void esBulkSync() throws IOException {
        int page=1,size=500;

        while(true){
            List<ItemDTO> dtos=itemClient.queryForSync(page,size);
            if(dtos==null||dtos.size()==0){//为空则返回
                return;

            }
            BulkRequest request = new BulkRequest("items");//创建es请求
            for(ItemDTO dto:dtos){  //转换实体为doc
                ItemDoc doc= BeanUtil.copyProperties(dto,ItemDoc.class);

                request.add(new IndexRequest()
                        .id(doc.getId())
                        .source(JSONUtil.toJsonStr(doc), XContentType.JSON));


            }

            // 3.发送请求
            client.bulk(request,RequestOptions.DEFAULT);

            // 翻页
            page++;
        }

    }

    @Override
    public void CreateIndexwithIK() throws IOException {
       // 1.创建Request对象
        CreateIndexRequest request = new CreateIndexRequest("items");
        // 2.准备请求参数
        request.source(MAPPING_TEMPLATE, XContentType.JSON);
        // 3.发送请求
        client.indices().create(request, RequestOptions.DEFAULT);

    }

    @Override
    public PageDTO<ItemDoc> search(ItemPageQuery query) {
        SearchRequest searchRequest = new SearchRequest("items");
        BoolQueryBuilder queryBuilder = QueryBuilders.boolQuery();
        if (StrUtil.isNotBlank(query.getKey())) {
            queryBuilder.must(QueryBuilders.matchQuery("name", query.getKey()));
        }
        if (StrUtil.isNotBlank(query.getBrand())) {
            queryBuilder.filter(QueryBuilders.termQuery("brand", query.getBrand()));
        }

        if (StrUtil.isNotBlank(query.getCategory())) {
            queryBuilder.filter(QueryBuilders.matchQuery("category", query.getCategory()));
        }
        if (query.getMaxPrice() != null) {
            queryBuilder.filter(QueryBuilders.rangeQuery("price").gte(query.getMinPrice()).lte(query.getMaxPrice()));
        }
        searchRequest.source().query(queryBuilder)
                .size(query.getPageSize())
                .from(query.from());

        // 3.发送请求
        SearchResponse response;
        try {
            response = client.search(searchRequest, RequestOptions.DEFAULT);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        // 4.解析响应
        SearchHits searchHits = response.getHits();
        // 1.获取总条数
        long total = searchHits.getTotalHits().value;

        long pages = query.getPageNo();

        // 2.遍历结果数组
        SearchHit[] hits = searchHits.getHits();
        ArrayList<ItemDoc> itemDocs = new ArrayList<>();
        if (searchHits != null) {
            for (SearchHit hitsHit : searchHits) {
                itemDocs.add(JSONUtil.toBean(hitsHit.getSourceAsString(), ItemDoc.class));
            }
        }
        // 封装并返回
        return PageDTO.of(total, pages, itemDocs);

        }
    }
