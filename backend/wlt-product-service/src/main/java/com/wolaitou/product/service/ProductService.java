package com.wolaitou.product.service;

import com.wolaitou.common.api.PageResponse;
import com.wolaitou.common.exception.BusinessException;
import com.wolaitou.product.domain.Product;
import com.wolaitou.product.domain.ProductStatus;
import com.wolaitou.product.dto.ProductQuery;
import com.wolaitou.product.dto.ProductRequest;
import com.wolaitou.product.dto.ProductStats;
import com.wolaitou.product.dto.ProductSummary;
import com.wolaitou.product.dto.ProductView;
import com.wolaitou.product.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private static final Set<ProductStatus> VISIBLE_STATUSES =
            EnumSet.of(ProductStatus.ON_SALE, ProductStatus.PRESALE, ProductStatus.SOLD_OUT);

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public PageResponse<ProductView> search(ProductQuery query) {
        Specification<Product> specification = (root, criteriaQuery, cb) -> cb.conjunction();

        if (query.admin()) {
            if (StringUtils.hasText(query.status())) {
                ProductStatus status = parseStatus(query.status());
                specification = specification.and((root, cq, cb) -> cb.equal(root.get("status"), status));
            }
        } else {
            specification = specification.and((root, cq, cb) -> root.get("status").in(VISIBLE_STATUSES));
        }

        if (StringUtils.hasText(query.keyword())) {
            String keyword = query.keyword().trim();
            String like = "%" + keyword.toLowerCase(Locale.ROOT) + "%";
            specification = specification.and((root, cq, cb) -> cb.or(
                    cb.like(cb.lower(root.get("name")), like),
                    cb.like(cb.lower(root.get("bank")), like),
                    cb.like(cb.lower(root.get("code")), like)
            ));
        }
        if (StringUtils.hasText(query.bank())) {
            specification = specification.and((root, cq, cb) -> cb.equal(root.get("bank"), query.bank().trim()));
        }
        if (StringUtils.hasText(query.riskLevel())) {
            specification = specification.and((root, cq, cb) -> cb.equal(root.get("riskLevel"), query.riskLevel().trim()));
        }
        if (StringUtils.hasText(query.termRange())) {
            switch (query.termRange().trim()) {
                case "0-30" -> specification = specification.and((root, cq, cb) -> cb.lessThanOrEqualTo(root.<Integer>get("termDays"), 30));
                case "31-90" -> specification = specification.and((root, cq, cb) -> cb.between(root.<Integer>get("termDays"), 31, 90));
                case "91-180" -> specification = specification.and((root, cq, cb) -> cb.between(root.<Integer>get("termDays"), 91, 180));
                case "181-365" -> specification = specification.and((root, cq, cb) -> cb.between(root.<Integer>get("termDays"), 181, 365));
                case "365+" -> specification = specification.and((root, cq, cb) -> cb.greaterThan(root.<Integer>get("termDays"), 365));
                default -> throw BusinessException.badRequest("期限筛选条件不正确");
            }
        }
        if (query.rateMin() != null) {
            specification = specification.and((root, cq, cb) ->
                    cb.greaterThanOrEqualTo(root.<BigDecimal>get("annualRateMin"), query.rateMin()));
        }

        PageRequest pageRequest = PageRequest.of(Math.max(query.page(), 1) - 1, clampSize(query.size()),
                resolveSort(query.sort()));
        Page<Product> page = productRepository.findAll(specification, pageRequest);
        return PageResponse.from(page, this::toView);
    }

    public ProductView getPublic(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("产品不存在"));
        if (product.getStatus() == ProductStatus.OFF_SHELF) {
            throw BusinessException.notFound("产品已下架");
        }
        return toView(product);
    }

    public ProductView getAny(Long id) {
        return toView(productRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("产品不存在")));
    }

    public List<ProductView> featured(int limit) {
        int size = Math.min(Math.max(limit, 1), 12);
        return productRepository.findByFeaturedTrueAndStatusInOrderByAttentionCountDesc(
                        VISIBLE_STATUSES, PageRequest.of(0, size))
                .stream()
                .map(this::toView)
                .toList();
    }

    public List<String> banks() {
        return productRepository.findDistinctBanks(VISIBLE_STATUSES);
    }

    public List<ProductView> related(Long id, int limit) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("产品不存在"));
        int size = Math.min(Math.max(limit, 1), 12);
        Specification<Product> specification = (root, cq, cb) -> cb.and(
                cb.notEqual(root.get("id"), id),
                cb.equal(root.get("bank"), product.getBank()),
                root.get("status").in(VISIBLE_STATUSES)
        );
        return productRepository.findAll(specification,
                        PageRequest.of(0, size, Sort.by(Sort.Direction.DESC, "attentionCount")))
                .stream()
                .map(this::toView)
                .toList();
    }

    public ProductSummary summary(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("产品不存在"));
        return new ProductSummary(
                product.getId(),
                product.getCode(),
                product.getName(),
                product.getImageUrl(),
                product.getBank(),
                product.getAnnualRateMin(),
                product.getAnnualRateMax(),
                product.getTermDays(),
                product.getMinAmount(),
                product.getStepAmount(),
                product.getMaxAmount(),
                product.getStatus().name(),
                product.getInterestStart(),
                product.getMaturityDate()
        );
    }

    public List<ProductView> top(int limit) {
        int size = Math.min(Math.max(limit, 1), 20);
        return productRepository.findAll(PageRequest.of(0, size, Sort.by(Sort.Direction.DESC, "attentionCount")))
                .stream()
                .map(this::toView)
                .toList();
    }

    public ProductStats stats() {
        return new ProductStats(
                productRepository.count(),
                productRepository.countByStatus(ProductStatus.ON_SALE),
                productRepository.countByStatus(ProductStatus.PRESALE),
                productRepository.countByStatus(ProductStatus.SOLD_OUT)
        );
    }

    @Transactional
    public ProductView create(ProductRequest request) {
        validateBusinessRules(request);
        Product product = new Product();
        product.setCode(StringUtils.hasText(request.code()) ? uniqueCode(request.code().trim()) : generateCode());
        apply(product, request);
        if (product.getStatus() == null) {
            product.setStatus(ProductStatus.ON_SALE);
        }
        product.setAttentionCount(ThreadLocalRandom.current().nextInt(120, 9800));
        return toView(productRepository.save(product));
    }

    @Transactional
    public ProductView update(Long id, ProductRequest request) {
        validateBusinessRules(request);
        Product product = productRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("产品不存在"));
        if (StringUtils.hasText(request.code()) && !request.code().trim().equals(product.getCode())) {
            product.setCode(uniqueCode(request.code().trim()));
        }
        apply(product, request);
        return toView(productRepository.save(product));
    }

    @Transactional
    public ProductView updateStatus(Long id, String status) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("产品不存在"));
        product.setStatus(parseStatus(status));
        return toView(productRepository.save(product));
    }

    @Transactional
    public void delete(Long id) {
        if (!productRepository.existsById(id)) {
            throw BusinessException.notFound("产品不存在");
        }
        productRepository.deleteById(id);
    }

    @Transactional
    public void incrementSales(Long id) {
        productRepository.findById(id).ifPresent(product -> {
            product.setSalesCount(product.getSalesCount() + 1);
            productRepository.save(product);
        });
    }

    private void apply(Product product, ProductRequest request) {
        product.setName(request.name().trim());
        product.setImageUrl(request.imageUrl());
        product.setBank(request.bank().trim());
        product.setAnnualRateMin(request.annualRateMin());
        product.setAnnualRateMax(request.annualRateMax());
        product.setYieldType(request.yieldType());
        product.setTermDays(request.termDays());
        product.setTermLabel(StringUtils.hasText(request.termLabel())
                ? request.termLabel().trim()
                : request.termDays() + "天");
        product.setMinAmount(request.minAmount());
        product.setStepAmount(request.stepAmount());
        product.setMaxAmount(request.maxAmount());
        product.setRiskLevel(request.riskLevel());
        product.setCurrency(StringUtils.hasText(request.currency()) ? request.currency() : "人民币");
        product.setRegion(request.region());
        product.setRedeemable(request.redeemable());
        product.setEarlyTermination(request.earlyTermination());
        product.setPurchaseObject(request.purchaseObject());
        product.setSubscriptionStart(request.subscriptionStart());
        product.setSubscriptionEnd(request.subscriptionEnd());
        product.setInterestStart(request.interestStart());
        product.setMaturityDate(request.maturityDate());
        product.setFeatured(Boolean.TRUE.equals(request.featured()));
        if (StringUtils.hasText(request.status())) {
            product.setStatus(parseStatus(request.status()));
        }
        product.setDescription(request.description());
    }

    private void validateBusinessRules(ProductRequest request) {
        if (request.annualRateMax() != null
                && request.annualRateMax().compareTo(request.annualRateMin()) < 0) {
            throw BusinessException.badRequest("最高年化收益率不能低于最低年化收益率");
        }
        if (request.maxAmount() != null
                && request.maxAmount().compareTo(request.minAmount()) < 0) {
            throw BusinessException.badRequest("最高购买金额不能低于起投金额");
        }
        BigDecimal step = request.stepAmount();
        if (step != null && request.minAmount() != null && step.compareTo(BigDecimal.ZERO) <= 0) {
            throw BusinessException.badRequest("递增金额必须大于 0");
        }
    }

    private String uniqueCode(String code) {
        if (productRepository.existsByCode(code)) {
            throw BusinessException.conflict("产品编码已存在");
        }
        return code;
    }

    private String generateCode() {
        String date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        for (int attempt = 0; attempt < 20; attempt++) {
            String code = "WLT" + date + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
            if (!productRepository.existsByCode(code)) {
                return code;
            }
        }
        throw new BusinessException(500, "生成产品编码失败，请重试");
    }

    private ProductStatus parseStatus(String status) {
        try {
            return ProductStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            throw BusinessException.badRequest("产品状态不正确");
        }
    }

    private Sort resolveSort(String sort) {
        if (sort == null) {
            return Sort.by(Sort.Direction.DESC, "featured").and(Sort.by(Sort.Direction.DESC, "attentionCount"));
        }
        return switch (sort) {
            case "rate_desc" -> Sort.by(Sort.Direction.DESC, "annualRateMin");
            case "term_asc" -> Sort.by(Sort.Direction.ASC, "termDays");
            case "popular" -> Sort.by(Sort.Direction.DESC, "attentionCount");
            case "recent" -> Sort.by(Sort.Direction.DESC, "createdAt");
            default -> Sort.by(Sort.Direction.DESC, "featured").and(Sort.by(Sort.Direction.DESC, "attentionCount"));
        };
    }

    private int clampSize(int size) {
        return Math.min(Math.max(size, 1), 100);
    }

    private ProductView toView(Product p) {
        return new ProductView(
                p.getId(),
                p.getCode(),
                p.getName(),
                p.getImageUrl(),
                p.getBank(),
                p.getAnnualRateMin(),
                p.getAnnualRateMax(),
                p.getYieldType(),
                p.getTermDays(),
                p.getTermLabel(),
                p.getMinAmount(),
                p.getStepAmount(),
                p.getMaxAmount(),
                p.getRiskLevel(),
                p.getCurrency(),
                p.getRegion(),
                p.getRedeemable(),
                p.getEarlyTermination(),
                p.getPurchaseObject(),
                p.getSubscriptionStart(),
                p.getSubscriptionEnd(),
                p.getInterestStart(),
                p.getMaturityDate(),
                p.getAttentionCount(),
                p.getSalesCount(),
                p.getFeatured(),
                p.getStatus().name(),
                p.getDescription(),
                p.getCreatedAt()
        );
    }
}
