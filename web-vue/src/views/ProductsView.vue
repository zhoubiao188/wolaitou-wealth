<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import ProductCard from '@/components/ProductCard.vue'
import { productApi } from '@/api/products'
import type { Product } from '@/types'

const route = useRoute()
const router = useRouter()

const keyword = ref(typeof route.query.keyword === 'string' ? route.query.keyword : '')
const bank = ref(typeof route.query.bank === 'string' ? route.query.bank : '')
const termRange = ref(typeof route.query.termRange === 'string' ? route.query.termRange : '')
const riskLevel = ref(typeof route.query.riskLevel === 'string' ? route.query.riskLevel : '')
const rateMin = ref<number | undefined>(
  typeof route.query.rateMin === 'string' ? Number(route.query.rateMin) : undefined
)
const sort = ref(typeof route.query.sort === 'string' ? route.query.sort : 'default')
const page = ref(typeof route.query.page === 'string' ? Math.max(1, Number(route.query.page)) : 1)
const size = 9

const products = ref<Product[]>([])
const total = ref(0)
const loading = ref(true)
const banks = ref<string[]>([])
let searchTimer: number | undefined

const termOptions = [
  { label: '全部期限', value: '' },
  { label: '30 天内', value: '0-30' },
  { label: '1–3 个月', value: '31-90' },
  { label: '3–6 个月', value: '91-180' },
  { label: '6–12 个月', value: '181-365' },
  { label: '1 年以上', value: '365+' }
]

const riskOptions = [
  { label: '全部风险', value: '' },
  { label: 'R1 谨慎型', value: 'R1 谨慎型' },
  { label: 'R2 稳健型', value: 'R2 稳健型' },
  { label: 'R3 平衡型', value: 'R3 平衡型' },
  { label: 'R4 成长型', value: 'R4 成长型' }
]

const rateOptions = [
  { label: '不限收益', value: undefined as number | undefined },
  { label: '3% 以上', value: 3 },
  { label: '3.5% 以上', value: 3.5 },
  { label: '4% 以上', value: 4 }
]

const sortOptions = [
  { label: '综合排序', value: 'default' },
  { label: '收益率优先', value: 'rate_desc' },
  { label: '期限从短到长', value: 'term_asc' },
  { label: '人气优先', value: 'popular' }
]

const hasFilters = computed(
  () =>
    Boolean(keyword.value || bank.value || termRange.value || riskLevel.value || rateMin.value || sort.value !== 'default')
)

const resultLabel = computed(() => {
  if (loading.value) return '正在寻找合适的产品…'
  return total.value > 0 ? `为你找到 ${total.value} 款产品` : '暂未找到匹配的产品'
})

function queryParams() {
  return {
    keyword: keyword.value.trim() || undefined,
    bank: bank.value || undefined,
    termRange: termRange.value || undefined,
    riskLevel: riskLevel.value || undefined,
    rateMin: rateMin.value,
    sort: sort.value,
    page: page.value,
    size
  }
}

function syncUrl() {
  const query: Record<string, string> = {}
  if (keyword.value.trim()) query.keyword = keyword.value.trim()
  if (bank.value) query.bank = bank.value
  if (termRange.value) query.termRange = termRange.value
  if (riskLevel.value) query.riskLevel = riskLevel.value
  if (rateMin.value) query.rateMin = String(rateMin.value)
  if (sort.value !== 'default') query.sort = sort.value
  if (page.value > 1) query.page = String(page.value)
  router.replace({ name: 'products', query })
}

async function fetchProducts() {
  loading.value = true
  try {
    const result = await productApi.list(queryParams())
    products.value = result.items
    total.value = result.total
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '产品加载失败')
    products.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  keyword.value = ''
  bank.value = ''
  termRange.value = ''
  riskLevel.value = ''
  rateMin.value = undefined
  sort.value = 'default'
  page.value = 1
  fetchProducts()
  syncUrl()
}

function changePage(next: number) {
  page.value = next
  fetchProducts()
  syncUrl()
  window.scrollTo({ top: 220, behavior: 'smooth' })
}

watch(keyword, () => {
  if (searchTimer !== undefined) window.clearTimeout(searchTimer)
  searchTimer = window.setTimeout(() => {
    page.value = 1
    fetchProducts()
    syncUrl()
  }, 320)
})

watch([bank, termRange, riskLevel, rateMin, sort], () => {
  page.value = 1
  fetchProducts()
  syncUrl()
})

onMounted(async () => {
  fetchProducts()
  try {
    banks.value = await productApi.banks()
  } catch {
    banks.value = []
  }
})
</script>

<template>
  <div class="products-page">
    <section class="catalog-head">
      <div class="container">
        <h1>买入理财</h1>
        <p>精选银行理财产品，按期限、收益与风险自由筛选</p>
      </div>
    </section>

    <section class="container">
      <div class="filter-panel">
        <div class="search-row">
          <div class="search-box">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
              <circle cx="11" cy="11" r="7" />
              <path d="M20 20l-3.5-3.5" stroke-linecap="round" />
            </svg>
            <input v-model="keyword" type="search" placeholder="搜索产品名称、银行或产品编码" aria-label="搜索产品" />
          </div>
          <el-select v-model="bank" clearable placeholder="全部银行" class="bank-select" aria-label="选择银行">
            <el-option v-for="item in banks" :key="item" :label="item" :value="item" />
          </el-select>
          <el-select v-model="sort" class="sort-select" aria-label="排序方式">
            <el-option v-for="item in sortOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </div>

        <div class="filter-row">
          <span class="filter-label">产品期限</span>
          <div class="chips">
            <button
              v-for="item in termOptions"
              :key="item.value"
              type="button"
              class="chip"
              :class="{ 'is-active': termRange === item.value }"
              @click="termRange = item.value"
            >
              {{ item.label }}
            </button>
          </div>
        </div>

        <div class="filter-row">
          <span class="filter-label">风险等级</span>
          <div class="chips">
            <button
              v-for="item in riskOptions"
              :key="item.value"
              type="button"
              class="chip"
              :class="{ 'is-active': riskLevel === item.value }"
              @click="riskLevel = item.value"
            >
              {{ item.label }}
            </button>
          </div>
        </div>

        <div class="filter-row">
          <span class="filter-label">业绩基准</span>
          <div class="chips">
            <button
              v-for="item in rateOptions"
              :key="String(item.value)"
              type="button"
              class="chip"
              :class="{ 'is-active': rateMin === item.value }"
              @click="rateMin = item.value"
            >
              {{ item.label }}
            </button>
          </div>
        </div>
      </div>

      <div class="catalog-results">
        <div class="result-bar">
          <div>
            <span class="result-bar__label">{{ resultLabel }}</span>
            <button v-if="hasFilters" type="button" class="result-bar__reset" @click="resetFilters">
              清空筛选
            </button>
          </div>
          <span class="result-bar__hint">业绩比较基准不代表实际收益</span>
        </div>

        <div v-if="loading" class="product-grid">
          <div v-for="index in 6" :key="index" class="product-skeleton skeleton" />
        </div>

        <div v-else-if="products.length" class="product-grid">
          <ProductCard v-for="product in products" :key="product.id" :product="product" />
        </div>

        <div v-else class="empty-state">
          <div class="empty-state__icon">
            <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6">
              <circle cx="11" cy="11" r="7" />
              <path d="M20 20l-3.5-3.5M8 11h6" stroke-linecap="round" />
            </svg>
          </div>
          <h3>没有找到匹配的产品</h3>
          <p>试试放宽期限或收益条件，或者清空筛选重新看看。</p>
          <button class="btn btn--primary btn--sm" type="button" @click="resetFilters">清空筛选</button>
        </div>

        <div v-if="total > size" class="pagination">
          <el-pagination
            background
            layout="prev, pager, next"
            :total="total"
            :page-size="size"
            :current-page="page"
            @current-change="changePage"
          />
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.products-page {
  padding: 20px 0 0;
}

.catalog-head {
  background: #fff;
  padding: 26px 0 24px;
}

.catalog-head h1 {
  color: var(--ink);
  font-size: 26px;
  font-weight: 600;
}

.catalog-head p {
  margin-top: 6px;
  color: var(--ink-faint);
  font-size: 13px;
}

.filter-panel {
  margin-top: 16px;
  padding: 20px 24px;
  border-radius: 2px;
  background: #fff;
}

.search-row {
  display: grid;
  grid-template-columns: 1fr 160px 160px;
  gap: 12px;
}

.search-box {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 40px;
  padding: 0 14px;
  border: 1px solid #d9e7fa;
  border-radius: 2px;
  background: #f4f8ff;
  color: var(--ink-faint);
  transition: border-color 0.2s ease, background-color 0.2s ease;
}

.search-box:focus-within {
  border-color: var(--brand);
  background: #fff;
}

.search-box input {
  flex: 1;
  min-width: 0;
  border: 0;
  outline: 0;
  background: transparent;
  color: var(--ink);
  font-size: 13px;
}

.search-box input::placeholder {
  color: var(--ink-faint);
}

.filter-row {
  display: flex;
  align-items: flex-start;
  gap: 18px;
  padding-top: 14px;
  margin-top: 14px;
  border-top: 1px solid #f0f2f5;
}

.filter-label {
  flex: none;
  width: 60px;
  padding-top: 4px;
  color: var(--ink-faint);
  font-size: 12px;
}

.chips {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.chip {
  padding: 4px 12px;
  border: 1px solid transparent;
  border-radius: 2px;
  background: transparent;
  color: var(--ink-soft);
  font-size: 12px;
  line-height: 20px;
  cursor: pointer;
  transition: color 0.2s ease, background-color 0.2s ease, border-color 0.2s ease;
}

.chip:hover {
  color: var(--brand);
  background: var(--brand-soft);
}

.chip.is-active {
  border-color: #cfe4ff;
  background: var(--brand-soft);
  color: var(--brand);
}

.catalog-results {
  margin-top: 16px;
  padding: 22px 24px 28px;
  border-radius: 2px;
  background: #fff;
}

.result-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.result-bar__label {
  color: var(--ink);
  font-size: 14px;
  font-weight: 500;
}

.result-bar__reset {
  margin-left: 10px;
  padding: 0;
  border: 0;
  background: none;
  color: var(--brand);
  font-size: 12px;
  cursor: pointer;
}

.result-bar__hint {
  color: var(--ink-faint);
  font-size: 12px;
}

.product-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 24px;
}

.product-skeleton {
  height: 330px;
}

.empty-state {
  padding: 60px 20px;
  text-align: center;
}

.empty-state__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 58px;
  height: 58px;
  border-radius: 50%;
  background: var(--brand-soft);
  color: var(--brand);
}

.empty-state h3 {
  margin-top: 16px;
  font-size: 18px;
  font-weight: 600;
}

.empty-state p {
  margin: 6px 0 18px;
  color: var(--ink-soft);
  font-size: 12px;
}

.pagination {
  display: flex;
  justify-content: center;
  margin-top: 32px;
}

@media (max-width: 1040px) {
  .product-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 760px) {
  .search-row {
    grid-template-columns: 1fr;
  }

  .filter-row {
    flex-direction: column;
    gap: 8px;
  }

  .filter-label {
    width: auto;
    padding-top: 0;
  }

  .result-bar {
    align-items: flex-start;
    flex-direction: column;
    gap: 6px;
  }
}

@media (max-width: 640px) {
  .product-grid {
    grid-template-columns: 1fr;
  }

  .filter-panel,
  .catalog-results {
    padding: 18px 16px;
  }
}
</style>
