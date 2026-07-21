package com.mall.item.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mall.api.dto.OrderDetailDTO;
import com.mall.common.exception.BizIllegalException;
import com.mall.common.utils.BeanUtils;
import com.mall.common.utils.CollUtils;
import com.mall.item.domain.dto.ItemDTO;

import com.mall.item.domain.po.Item;
import com.mall.item.mapper.ItemMapper;
import com.mall.item.service.IItemService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

/**
 * <p>
 * 商品表 服务实现类
 * </p>
 *
 * @author 虎哥
 */
@Service
public class IItemServiceImpl extends ServiceImpl<ItemMapper, Item> implements IItemService {

    @Override
    public void deductStock(List<OrderDetailDTO> items) {
        String sqlStatement = "com.mall.item.mapper.ItemMapper.updateStock";
        boolean r = false;
        try {
            r = executeBatch(items, (sqlSession, entity) -> sqlSession.update(sqlStatement, entity));
        } catch (Exception e) {
            throw new BizIllegalException("更新库存异常，可能是库存不足!", e);
        }
        if (!r) {
            throw new BizIllegalException("库存不足！");
        }
    }

    @Override
    public List<ItemDTO> queryItemByIds(Collection<Long> ids) {
        return BeanUtils.copyList(listByIds(ids), ItemDTO.class);
    }
//恢复库存
    @Override
    public void recoveryStock(List<OrderDetailDTO> items) {
        String sqlStatement = "com.mall.item.mapper.ItemMapper.recoveryStock";
        boolean r = false;
        try {
            r = executeBatch(items, (sqlSession, entity) -> sqlSession.update(sqlStatement, entity));
        } catch (Exception e) {
            throw new BizIllegalException("恢复库存异常，可能出现业务故障！", e);
        }
        if (!r) {
            throw new BizIllegalException("恢复库存失败！");
        }

    }

    @Override
    public List<ItemDTO> findPage(int page, int size) {//页码 ，每页大小

        Page<Item> result = this.lambdaQuery().eq(Item::getStatus, 1).page(new Page<Item>(page, size));
        // 非空校验
        List<Item> items = result.getRecords();
        if (CollUtils.isEmpty(items)) {
            return null;
        }
        List<ItemDTO> dtos = BeanUtils.copyList(items, ItemDTO.class);//转换为dto
        return dtos;
    }
}
