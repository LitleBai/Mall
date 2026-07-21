package com.mall.api.client;

import com.mall.api.dto.ItemDTO;

import com.mall.api.dto.OrderDetailDTO;
import com.mall.api.fallback.ItemClientFallbacakFactory;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.context.annotation.Bean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collection;
import java.util.List;

@FeignClient(value = "item-service",fallbackFactory = ItemClientFallbacakFactory.class)
public interface ItemClient {
    @GetMapping("/items")
    List<ItemDTO> queryItemByIds(@RequestParam("ids") Collection<Long> ids);
    @PutMapping("/items/stock/deduct")
     void deductStock(@RequestBody List<OrderDetailDTO> items);

    @PutMapping("/items/stock/recover")
     void recoveryStock(@RequestBody List<OrderDetailDTO> items);
    //es批量查询
    @GetMapping("/items/esSync")
    public List<ItemDTO> queryForSync(
            @RequestParam int page,
            @RequestParam int size);



}
