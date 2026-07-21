package com.mall.search.runner;

import com.mall.search.service.Impl.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

 //@Component
@RequiredArgsConstructor
public class StartUpRunner implements ApplicationRunner {

    private final SearchService searchService;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        //创建索引
        searchService.CreateIndexwithIK();
        //同步数据
    searchService.esBulkSync();
    }
}
