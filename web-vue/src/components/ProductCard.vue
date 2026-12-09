<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import type { Product } from '@/types'

const props = defineProps<{ product: Product }>()
const router = useRouter()

const rateText = computed(() => {
  const min = Number(props.product.annualRateMin)
  const max = props.product.annualRateMax == null ? min : Number(props.product.annualRateMax)
  return min === max ? min.toFixed(4).replace(/0+$/, '').replace(/\.$/, '') : `${min.toFixed(2)}–${max.toFixed(2)}`
})

const amountText = computed(() => {
  const value = Number(props.product.minAmount)
  if (value >= 10000) {
    const wan = value / 10000
    return `${Number.isInteger(wan) ? wan : wan.toFixed(1)}万元起`
  }
  return `${value.toLocaleString('zh-CN')}元起`
})

const statusText = computed(() => {
  switch (props.product.status) {
    case 'PRESALE':
      return '预售中'
    case 'SOLD_OUT':
      return '已售罄'
    case 'OFF_SHELF':
      return '已下架'
    default:
      return ''
  }
})

const buyable = computed(() => props.product.status === 'ON_SALE' || props.product.status === 'PRESALE')

const badgeText = computed(() => {
  if (props.product.featured) return '今日热门'
  if (props.product.status === 'PRESALE') return '预售'
  if (props.product.status === 'SOLD_OUT') return '已售罄'
  return ''
})

function goDetail() {
  router.push({ name: 'product-detail', params: { id: props.product.id } })
}
</script>

<template>
  <article class="product-card" @click="goDetail">
    <span v-if="badgeText" class="product-card__badge">{{ badgeText }}</span>

    <div class="product-card__head">
      <p class="product-card__bank">{{ product.bank }}</p>
      <h3 class="product-card__name">{{ product.name }}</h3>
    </div>

    <div class="product-card__rate">
      <span class="rate product-card__rate-value">{{ rateText }}</span>
      <small>%</small>
      <p>业绩比较基准（年化）</p>
    </div>

    <div class="product-card__tags">
      <span>{{ product.yieldType || '银行理财' }}</span>
      <span>{{ product.riskLevel || '稳健型' }}</span>
      <span>{{ amountText }}</span>
    </div>

    <button class="product-card__cta" type="button" :disabled="!buyable" @click.stop="goDetail">
      {{ buyable ? '查看产品详情' : statusText || '查看产品详情' }}
    </button>

    <p class="product-card__attention">
      {{ product.attentionCount?.toLocaleString('zh-CN') || 0 }} 人关注
    </p>
  </article>
</template>

<style scoped>
.product-card {
  position: relative;
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 30px 22px 18px;
  border: 1px solid #edf0f3;
  border-radius: 2px;
  background: #f8f9fb;
  cursor: pointer;
  transition: box-shadow 0.2s ease, border-color 0.2s ease, transform 0.2s ease;
}

.product-card:hover {
  border-color: #dce6f5;
  box-shadow: 0 8px 24px rgba(47, 136, 255, 0.09);
  transform: translateY(-2px);
}

.product-card__badge {
  position: absolute;
  top: 0;
  left: 0;
  padding: 3px 10px;
  border-radius: 0 0 3px 0;
  background: #fff0f1;
  color: var(--red);
  font-size: 12px;
  line-height: 18px;
}

.product-card__head {
  text-align: center;
}

.product-card__bank {
  color: var(--ink-faint);
  font-size: 12px;
}

.product-card__name {
  margin-top: 6px;
  overflow: hidden;
  color: var(--ink);
  font-size: 16px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.product-card__rate {
  margin-top: 20px;
  text-align: center;
}

.product-card__rate-value {
  color: var(--red);
  font-size: 46px;
  line-height: 1;
}

.product-card__rate small {
  margin-left: 2px;
  color: var(--red);
  font-size: 20px;
  font-weight: 600;
}

.product-card__rate p {
  margin-top: 8px;
  color: var(--ink-faint);
  font-size: 12px;
}

.product-card__tags {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 8px;
  margin-top: 18px;
}

.product-card__tags span {
  padding: 2px 7px;
  border: 1px solid #ffd3d5;
  border-radius: 1px;
  background: #fff;
  color: var(--red);
  font-size: 12px;
  line-height: 18px;
}

.product-card__cta {
  width: 100%;
  height: 36px;
  margin-top: 20px;
  border: 0;
  border-radius: 2px;
  background: var(--brand);
  color: #fff;
  font-size: 14px;
  cursor: pointer;
  transition: background-color 0.2s ease;
}

.product-card__cta:hover {
  background: var(--brand-deep);
}

.product-card__cta:disabled {
  background: #c7d2e0;
  cursor: not-allowed;
}

.product-card__attention {
  margin-top: 12px;
  color: var(--ink-faint);
  font-size: 12px;
  text-align: center;
}

@media (max-width: 520px) {
  .product-card {
    padding: 26px 18px 16px;
  }

  .product-card__rate-value {
    font-size: 40px;
  }
}
</style>
