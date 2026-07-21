package com.mall.trade.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mall.api.client.CartClient;
import com.mall.api.client.ItemClient;
import com.mall.api.dto.ItemDTO;
import com.mall.api.dto.OrderDetailDTO;
import com.mall.common.exception.BadRequestException;
import com.mall.common.utils.BeanUtils;
import com.mall.common.utils.UserContext;

import com.mall.trade.Constants.MqConstants;
import com.mall.trade.domain.dto.OrderFormDTO;
import com.mall.trade.domain.po.Order;

import com.mall.trade.domain.po.OrderDetail;
import com.mall.trade.mapper.OrderMapper;

import com.mall.trade.service.IOrderDetailService;
import com.mall.trade.service.IOrderService;
import io.seata.spring.annotation.GlobalTransactional;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2023-05-05
 */
@Service
@RequiredArgsConstructor
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements IOrderService {

    //private final IItemService itemService;
    private final IOrderDetailService detailService;
   // private final ICartService cartService;
  private final  ItemClient itemClient;
  private final CartClient cartClient;

  private final RabbitTemplate rabbitTemplate;

    @Override
    @GlobalTransactional //全局事务
    public Long createOrder(OrderFormDTO orderFormDTO) {
        // 1.订单数据
        Order order = new Order();
        // 1.1.查询商品
        List<OrderDetailDTO> detailDTOS=orderFormDTO.getDetails();

        // 1.2.获取商品id和数量的Map
        Map<Long, Integer> itemNumMap = detailDTOS.stream()
                .collect(Collectors.toMap(OrderDetailDTO::getItemId, OrderDetailDTO::getNum));
        Set<Long> itemIds = itemNumMap.keySet();
        // 1.3.查询商品
        List<ItemDTO> items = itemClient.queryItemByIds(itemIds);
        if (items == null || items.size() < itemIds.size()) {
            throw new BadRequestException("商品不存在");
        }
        // 1.4.基于商品价格、购买数量计算商品总价：totalFee
        int total = 0;
        for (ItemDTO item : items) {
            total += item.getPrice() * itemNumMap.get(item.getId());
        }
        order.setTotalFee(total);
        // 1.5.其它属性
        order.setPaymentType(orderFormDTO.getPaymentType());
        order.setUserId(UserContext.getUser());
        order.setStatus(1);
        // 1.6.将Order写入数据库order表中
        save(order);

        // 2.保存订单详情
        List<OrderDetail> details = buildDetails(order.getId(), items, itemNumMap);
        detailService.saveBatch(details);

        // 3.清理购物车商品
        cartClient.deleteCartItemByIds(itemIds);

        // 4.扣减库存
        try {
            itemClient.deductStock(detailDTOS);
        } catch (Exception e) {
            throw new RuntimeException("库存不足！");
        }


        //5.发送延迟消息，检测订单支付状态
        rabbitTemplate.convertAndSend(MqConstants.DELAY_EXCHANGE_NAME, MqConstants.DELAY_ORDER_KEY, order.getId(),message->{message.getMessageProperties().setDelay(10000);//毫秒
            return message;});


        return order.getId();
    }

    @Override
    public void cancelOrder(Long orderId) {
       // 1.将订单状态修改为已关闭
    Order order = this.getById(orderId);
    if (order == null) return;
    order.setStatus(5);
    this.updateById(order);

        // 2.恢复订单中已经扣除的库存

        QueryWrapper<OrderDetail> wrapper = new QueryWrapper<>();
        wrapper.eq("order_id", orderId);
        List<OrderDetail> details = detailService.list(wrapper);
        List<OrderDetailDTO> dtos = new ArrayList<>();

        for (OrderDetail detail : details) {
            OrderDetailDTO dto = new OrderDetailDTO();
            BeanUtils.copyProperties(detail, dto);
            dtos.add(dto);

        }

        itemClient.recoveryStock(dtos);

    }

    @Override
    public void markOrderPaySuccess(Long orderId) {
        Order order = new Order();
        order.setId(orderId);
        order.setStatus(2);
        order.setPayTime(LocalDateTime.now());
        updateById(order);
    }

    private List<OrderDetail> buildDetails(Long orderId, List<ItemDTO> items, Map<Long, Integer> numMap) {
        List<OrderDetail> details = new ArrayList<>(items.size());
        for (ItemDTO item : items) {
            OrderDetail detail = new OrderDetail();
            detail.setName(item.getName());
            detail.setSpec(item.getSpec());
            detail.setPrice(item.getPrice());
            detail.setNum(numMap.get(item.getId()));
            detail.setItemId(item.getId());
            detail.setImage(item.getImage());
            detail.setOrderId(orderId);
            details.add(detail);
        }
        return details;
    }
}
