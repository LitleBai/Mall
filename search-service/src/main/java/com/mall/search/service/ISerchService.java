package com.mall.search.service;

import com.mall.api.dto.ItemDTO;
import com.mall.common.domain.PageDTO;
import com.mall.search.domain.po.ItemDoc;
import com.mall.search.domain.query.ItemPageQuery;

import java.io.IOException;

public interface ISerchService {

    void esBulkSync() throws IOException;
    void CreateIndexwithIK() throws IOException ;

    PageDTO<ItemDoc> search(ItemPageQuery query);
}
