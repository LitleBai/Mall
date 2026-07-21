package com.mall.api.fallback;

import cn.hutool.core.collection.CollectionUtil;
import com.mall.api.client.ItemClient;
import com.mall.api.dto.ItemDTO;
import com.mall.api.dto.OrderDetailDTO;
import com.mall.common.utils.CollUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;

import java.util.Collection;
import java.util.List;
//FallbackFactory 的 create(Throwable cause) 方法会传入调用失败的异常对象，开发者可以在降级逻辑中根据 cause 判断失败类型（如 TimeoutException、FeignException 等），进而采取不同的处理策略。
public class ItemClientFallbacakFactory implements FallbackFactory<ItemClient> {
    private static final Logger log = LoggerFactory.getLogger(ItemClientFallbacakFactory.class);

    @Override
    public ItemClient create(Throwable cause) {
        return new ItemClient() {

            @Override
            public List<ItemDTO> queryItemByIds(Collection<Long> ids) {
            log.error("查询商品失败",cause);
                return CollUtils.emptyList();
            }

            @Override
            public void deductStock(List<OrderDetailDTO> items) {
                log.error("扣减库存失败",cause);
                throw new RuntimeException();

            }
            //恢复库存
            @Override
            public void recoveryStock(List<OrderDetailDTO> items) {
                log.error("恢复库存失败",cause);
                throw new RuntimeException();


            }

            @Override
            public List<ItemDTO> queryForSync(int page, int size) {
                return List.of();
            }
        };
    }
}
