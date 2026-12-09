package com.wolaitou.order.service;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.common.api.PageResponse;
import com.wolaitou.common.exception.BusinessException;
import com.wolaitou.order.client.ProductClient;
import com.wolaitou.order.domain.Order;
import com.wolaitou.order.domain.OrderStatus;
import com.wolaitou.order.domain.Payment;
import com.wolaitou.order.domain.PaymentStatus;
import com.wolaitou.order.dto.CreateOrderRequest;
import com.wolaitou.order.dto.OrderStats;
import com.wolaitou.order.dto.OrderSummary;
import com.wolaitou.order.dto.OrderView;
import com.wolaitou.order.dto.ProductSummary;
import com.wolaitou.order.repository.OrderRepository;
import com.wolaitou.order.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
@Transactional(readOnly = true)
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private static final Set<OrderStatus> PAID_STATUSES =
            EnumSet.of(OrderStatus.PAID, OrderStatus.EARNING, OrderStatus.COMPLETED);
    private static final Set<OrderStatus> ACTIVE_STATUSES =
            EnumSet.of(OrderStatus.PAID, OrderStatus.EARNING);

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final ProductClient productClient;
    private final OrderMapper orderMapper;

    public OrderService(OrderRepository orderRepository,
                        PaymentRepository paymentRepository,
                        ProductClient productClient,
                        OrderMapper orderMapper) {
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.productClient = productClient;
        this.orderMapper = orderMapper;
    }

    @Transactional
    public OrderView create(Long userId, String username, CreateOrderRequest request) {
        ProductSummary product = loadProduct(request.productId());
        if (!"ON_SALE".equals(product.status()) && !"PRESALE".equals(product.status())) {
            throw BusinessException.badRequest("该产品当前不可购买");
        }

        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);
        validateAmount(product, amount);

        BigDecimal rate = product.annualRateMin();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime interestStart = product.interestStart() != null
                ? product.interestStart().atStartOfDay()
                : now.plusDays(1).toLocalDate().atStartOfDay();
        LocalDateTime maturity = product.maturityDate() != null
                ? product.maturityDate().atTime(23, 59, 59)
                : interestStart.plusDays(product.termDays());

        Order order = new Order();
        order.setOrderNo(nextOrderNo());
        order.setUserId(userId);
        order.setUsername(username);
        order.setProductId(product.id());
        order.setProductName(product.name());
        order.setProductImage(product.imageUrl());
        order.setBank(product.bank());
        order.setAmount(amount);
        order.setAnnualRate(rate);
        order.setTermDays(product.termDays());
        order.setExpectedInterest(calculateInterest(amount, rate, product.termDays()));
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        order.setInterestStartAt(interestStart);
        order.setMaturityAt(maturity);
        return orderMapper.toView(orderRepository.save(order));
    }

    public PageResponse<OrderView> listForUser(Long userId, String status, int page, int size) {
        Specification<Order> specification = (root, query, cb) -> cb.equal(root.get("userId"), userId);
        if (StringUtils.hasText(status)) {
            OrderStatus orderStatus = parseStatus(status);
            specification = specification.and((root, query, cb) -> cb.equal(root.get("status"), orderStatus));
        }
        PageRequest pageRequest = PageRequest.of(clampPage(page) - 1, clampSize(size),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(orderRepository.findAll(specification, pageRequest), orderMapper::toView);
    }

    public OrderView detailForUser(Long userId, String orderNo) {
        return orderMapper.toView(orderRepository.findByOrderNoAndUserId(orderNo, userId)
                .orElseThrow(() -> BusinessException.notFound("订单不存在")));
    }

    @Transactional
    public OrderView cancel(Long userId, String orderNo) {
        Order order = orderRepository.findByOrderNoAndUserId(orderNo, userId)
                .orElseThrow(() -> BusinessException.notFound("订单不存在"));
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw BusinessException.conflict("当前订单状态不可取消");
        }
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(LocalDateTime.now());
        paymentRepository.findFirstByOrderNoAndStatusOrderByCreatedAtDesc(orderNo, PaymentStatus.PENDING)
                .ifPresent(payment -> {
                    payment.setStatus(PaymentStatus.EXPIRED);
                    paymentRepository.save(payment);
                });
        return orderMapper.toView(orderRepository.save(order));
    }

    public OrderSummary summary(Long userId) {
        return new OrderSummary(
                nvl(orderRepository.sumAmountByUserAndStatusIn(userId, PAID_STATUSES)),
                nvl(orderRepository.sumInterestByUserAndStatusIn(userId, PAID_STATUSES)),
                orderRepository.countByUserId(userId),
                orderRepository.countByUserIdAndStatus(userId, OrderStatus.PENDING_PAYMENT),
                orderRepository.countByUserIdAndStatusIn(userId, ACTIVE_STATUSES),
                orderRepository.countByUserIdAndStatus(userId, OrderStatus.COMPLETED)
        );
    }

    public PageResponse<OrderView> adminSearch(String keyword, String status, int page, int size) {
        Specification<Order> specification = (root, query, cb) -> cb.conjunction();
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            String like = "%" + value.toLowerCase(Locale.ROOT) + "%";
            specification = specification.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("orderNo")), like),
                    cb.like(cb.lower(root.get("productName")), like),
                    cb.like(cb.lower(root.get("username")), like)
            ));
        }
        if (StringUtils.hasText(status)) {
            OrderStatus orderStatus = parseStatus(status);
            specification = specification.and((root, query, cb) -> cb.equal(root.get("status"), orderStatus));
        }
        PageRequest pageRequest = PageRequest.of(clampPage(page) - 1, clampSize(size),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(orderRepository.findAll(specification, pageRequest), orderMapper::toView);
    }

    public OrderView adminDetail(String orderNo) {
        return orderMapper.toView(orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> BusinessException.notFound("订单不存在")));
    }

    @Transactional
    public void adminDelete(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("订单不存在"));
        paymentRepository.deleteByOrderNo(order.getOrderNo());
        orderRepository.delete(order);
    }

    public OrderStats stats() {
        LocalDate today = LocalDate.now();
        LocalDateTime startOfToday = today.atStartOfDay();
        LocalDateTime endOfToday = startOfToday.plusDays(1);

        long totalOrders = orderRepository.count();
        long paidOrders = orderRepository.countByStatusIn(PAID_STATUSES);
        BigDecimal totalInvestment = nvl(orderRepository.sumAmountByStatusIn(PAID_STATUSES));
        long todayOrders = orderRepository.countByCreatedAtBetween(startOfToday, endOfToday);
        BigDecimal todayInvestment = nvl(orderRepository.sumAmountCreatedBetween(startOfToday, endOfToday));

        List<OrderStats.StatusCount> statusCounts = Arrays.stream(OrderStatus.values())
                .map(status -> new OrderStats.StatusCount(status.name(), orderRepository.countByStatus(status)))
                .toList();

        Map<LocalDate, List<Order>> grouped = orderRepository
                .findByCreatedAtGreaterThanEqualOrderByCreatedAtAsc(today.minusDays(6).atStartOfDay())
                .stream()
                .filter(order -> order.getCreatedAt() != null)
                .collect(Collectors.groupingBy(order -> order.getCreatedAt().toLocalDate()));

        List<OrderStats.DailyTrend> trend = IntStream.rangeClosed(0, 6)
                .mapToObj(offset -> {
                    LocalDate date = today.minusDays(6L - offset);
                    List<Order> orders = grouped.getOrDefault(date, List.of());
                    BigDecimal investment = orders.stream()
                            .map(Order::getAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new OrderStats.DailyTrend(date.toString(), orders.size(), investment);
                })
                .toList();

        return new OrderStats(totalOrders, paidOrders, totalInvestment, todayOrders, todayInvestment,
                statusCounts, trend);
    }

    public List<OrderView> recent(int limit) {
        int size = Math.min(Math.max(limit, 1), 20);
        List<Order> orders = orderRepository.findTop20ByOrderByCreatedAtDesc();
        return orders.stream().limit(size).map(orderMapper::toView).toList();
    }

    @Scheduled(fixedDelayString = "${wlt.order.status-scan-ms:60000}", initialDelayString = "15000")
    @Transactional
    public void advanceStatuses() {
        LocalDateTime now = LocalDateTime.now();

        List<Order> toEarning = orderRepository
                .findByStatusAndInterestStartAtLessThanEqual(OrderStatus.PAID, now);
        toEarning.forEach(order -> order.setStatus(OrderStatus.EARNING));

        List<Order> toCompleted = orderRepository
                .findByStatusAndMaturityAtLessThanEqual(OrderStatus.EARNING, now);
        toCompleted.forEach(order -> order.setStatus(OrderStatus.COMPLETED));

        List<Order> stale = orderRepository
                .findByStatusAndCreatedAtBefore(OrderStatus.PENDING_PAYMENT, now.minusMinutes(30));
        stale.forEach(order -> {
            order.setStatus(OrderStatus.CANCELLED);
            order.setCancelledAt(now);
            paymentRepository.findFirstByOrderNoAndStatusOrderByCreatedAtDesc(
                            order.getOrderNo(), PaymentStatus.PENDING)
                    .ifPresent(payment -> {
                        payment.setStatus(PaymentStatus.EXPIRED);
                        paymentRepository.save(payment);
                    });
        });

        if (!toEarning.isEmpty() || !toCompleted.isEmpty() || !stale.isEmpty()) {
            orderRepository.saveAll(toEarning);
            orderRepository.saveAll(toCompleted);
            orderRepository.saveAll(stale);
            log.info("订单状态流转: 起息 {} 笔, 到期 {} 笔, 超时取消 {} 笔",
                    toEarning.size(), toCompleted.size(), stale.size());
        }
    }

    private ProductSummary loadProduct(Long productId) {
        ApiResponse<ProductSummary> response = productClient.summary(productId);
        if (response == null || response.data() == null) {
            throw BusinessException.notFound("产品不存在");
        }
        return response.data();
    }

    private void validateAmount(ProductSummary product, BigDecimal amount) {
        if (product.minAmount() != null && amount.compareTo(product.minAmount()) < 0) {
            throw BusinessException.badRequest("购买金额不能低于起投金额 "
                    + product.minAmount().stripTrailingZeros().toPlainString() + " 元");
        }
        if (product.maxAmount() != null && amount.compareTo(product.maxAmount()) > 0) {
            throw BusinessException.badRequest("购买金额不能高于 "
                    + product.maxAmount().stripTrailingZeros().toPlainString() + " 元");
        }
        if (product.stepAmount() != null && product.stepAmount().signum() > 0 && product.minAmount() != null) {
            BigDecimal remainder = amount.subtract(product.minAmount()).remainder(product.stepAmount());
            if (remainder.compareTo(BigDecimal.ZERO) != 0) {
                throw BusinessException.badRequest("购买金额需以 "
                        + product.stepAmount().stripTrailingZeros().toPlainString() + " 元递增");
            }
        }
    }

    private BigDecimal calculateInterest(BigDecimal amount, BigDecimal annualRate, int termDays) {
        return amount.multiply(annualRate)
                .divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(termDays))
                .divide(BigDecimal.valueOf(365), 2, RoundingMode.HALF_UP);
    }

    private String nextOrderNo() {
        String prefix = "WLT" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        for (int attempt = 0; attempt < 20; attempt++) {
            String orderNo = prefix + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
            if (!orderRepository.existsByOrderNo(orderNo)) {
                return orderNo;
            }
        }
        throw new BusinessException(500, "生成订单号失败，请重试");
    }

    private OrderStatus parseStatus(String status) {
        try {
            return OrderStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            throw BusinessException.badRequest("订单状态不正确");
        }
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private int clampPage(int page) {
        return Math.max(page, 1);
    }

    private int clampSize(int size) {
        return Math.min(Math.max(size, 1), 100);
    }
}
