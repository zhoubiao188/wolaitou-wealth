<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import ProductCard from '@/components/ProductCard.vue'
import BankMark from '@/components/BankMark.vue'
import { contentApi } from '@/api/contents'
import { productApi } from '@/api/products'
import type { Banner, Product } from '@/types'

interface HeroSlide {
  tag: string
  title: string
  subtitle: string
  link: string
}

const loading = ref(true)
const banners = ref<Banner[]>([])
const featured = ref<Product[]>([])
const banks = ref<string[]>([])
const slide = ref(0)
const paused = ref(false)
let carouselTimer: number | undefined

const fallbackSlides: HeroSlide[] = [
  {
    tag: '稳健理财 · 银行精选',
    title: '我来投理财',
    subtitle: '最高支持1000万大额买入',
    link: '/products'
  },
  {
    tag: '稳健优选',
    title: '稳健理财，从一笔小目标开始',
    subtitle: '精选银行理财，起投低至1,000元',
    link: '/products'
  },
  {
    tag: '新客礼遇',
    title: '新客专享45天',
    subtitle: '3.28%业绩比较基准，10,000元起投',
    link: '/products?termRange=31-90'
  }
]

const heroSlides = computed<HeroSlide[]>(() => {
  if (!banners.value.length) return fallbackSlides
  const fromBanners = banners.value.slice(0, 2).map((banner, index) => ({
    tag: banner.tag || fallbackSlides[index + 1].tag,
    title: banner.title,
    subtitle: banner.subtitle || fallbackSlides[index + 1].subtitle,
    link: banner.linkUrl || '/products'
  }))
  return [fallbackSlides[0], ...fromBanners]
})

const activeSlide = computed(() => heroSlides.value[slide.value] || fallbackSlides[0])

const partnerBanks = computed(() => {
  const list = banks.value.length
    ? banks.value
    : [
        '工商银行',
        '建设银行',
        '招商银行',
        '交通银行',
        '中国银行',
        '农业银行',
        '中信银行',
        '浦发银行',
        '兴业银行',
        '华夏银行',
        '平安银行',
        '邮储银行'
      ]
  return list.slice(0, 12)
})

const features = [
  {
    title: '银行级风控',
    text: '产品信息逐项披露，风险等级、期限与起投金额清晰可查。'
  },
  {
    title: '收益一目了然',
    text: '统一口径展示业绩比较基准，不被复杂术语绕晕。'
  },
  {
    title: '专业服务在线',
    text: '从选购到支付再到持有，关键节点全程可追踪。'
  }
]

function startCarousel() {
  stopCarousel()
  carouselTimer = window.setInterval(() => {
    if (!paused.value && heroSlides.value.length > 1) {
      slide.value = (slide.value + 1) % heroSlides.value.length
    }
  }, 5600)
}

function stopCarousel() {
  if (carouselTimer !== undefined) {
    window.clearInterval(carouselTimer)
    carouselTimer = undefined
  }
}

function prevSlide() {
  slide.value = (slide.value - 1 + heroSlides.value.length) % heroSlides.value.length
}

function nextSlide() {
  slide.value = (slide.value + 1) % heroSlides.value.length
}

onMounted(async () => {
  const [bannerResult, productResult, bankResult] = await Promise.allSettled([
    contentApi.banners(),
    productApi.featured(3),
    productApi.banks()
  ])
  if (bannerResult.status === 'fulfilled') banners.value = bannerResult.value
  if (productResult.status === 'fulfilled') featured.value = productResult.value
  if (bankResult.status === 'fulfilled') banks.value = bankResult.value
  loading.value = false
  startCarousel()
})

onBeforeUnmount(stopCarousel)
</script>

<template>
  <div class="home">
    <!-- Hero -->
    <section class="hero">
      <div class="container">
        <div
          class="hero__banner"
          @mouseenter="paused = true"
          @mouseleave="paused = false"
        >
          <img class="hero__bg" src="/images/hero-sky.jpg" alt="" />
          <div class="hero__overlay" />

          <transition name="hero-fade" mode="out-in">
            <div :key="activeSlide.title" class="hero__content">
              <span class="hero__tag">{{ activeSlide.tag }}</span>
              <h1 class="hero__title">{{ activeSlide.title }}</h1>
              <p class="hero__subtitle">{{ activeSlide.subtitle }}</p>
              <router-link :to="activeSlide.link" class="hero__cta">
                立即查看
                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <path d="M5 12h14M13 6l6 6-6 6" stroke-linecap="round" stroke-linejoin="round" />
                </svg>
              </router-link>
            </div>
          </transition>

          <button v-if="heroSlides.length > 1" class="hero__arrow hero__arrow--prev" type="button" aria-label="上一张" @click="prevSlide">
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M15 6l-6 6 6 6" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
          </button>
          <button v-if="heroSlides.length > 1" class="hero__arrow hero__arrow--next" type="button" aria-label="下一张" @click="nextSlide">
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M9 6l6 6-6 6" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
          </button>

          <div class="hero__dots">
            <button
              v-for="(item, index) in heroSlides"
              :key="item.title"
              type="button"
              :aria-label="`第 ${index + 1} 张`"
              :class="{ 'is-active': index === slide }"
              @click="slide = index"
            />
          </div>
        </div>
      </div>
    </section>

    <!-- Recommended products -->
    <section class="container home-block">
      <div class="home-block__head">
        <h2 class="section-title">推荐产品</h2>
        <router-link to="/products" class="link-arrow">
          查看更多
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M9 6l6 6-6 6" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
        </router-link>
      </div>

      <div v-if="loading" class="product-grid">
        <div v-for="index in 3" :key="index" class="product-skeleton skeleton" />
      </div>
      <div v-else-if="featured.length" class="product-grid">
        <ProductCard v-for="product in featured.slice(0, 3)" :key="product.id" :product="product" />
      </div>
      <div v-else class="empty-note">产品正在上架中，请稍后再来。</div>
    </section>

    <!-- Partner banks -->
    <section class="container home-block">
      <div class="home-block__head">
        <h2 class="section-title">合作金融机构</h2>
        <span class="home-block__hint">精选银行理财，信息透明可查</span>
      </div>
      <div class="partner-grid">
        <div v-for="bank in partnerBanks" :key="bank" class="partner">
          <BankMark :bank="bank" size="sm" />
          <span>{{ bank }}</span>
        </div>
      </div>
    </section>

    <!-- Service guarantee -->
    <section class="container home-block">
      <div class="home-block__head">
        <h2 class="section-title">服务保障</h2>
      </div>
      <div class="feature-grid">
        <article v-for="(feature, index) in features" :key="feature.title" class="feature">
          <span class="feature__icon">
            <svg v-if="index === 0" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7">
              <path d="M12 3l7 3v5c0 4.5-3 8-7 10-4-2-7-5.5-7-10V6l7-3z" stroke-linejoin="round" />
              <path d="M9 12l2 2 4-4" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
            <svg v-else-if="index === 1" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7">
              <path d="M4 19V9M10 19V4M16 19v-7M22 19H2" stroke-linecap="round" />
            </svg>
            <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7">
              <path d="M4 12a8 8 0 0 1 16 0M7 15a5 5 0 0 1 10 0M10 18a2 2 0 0 1 4 0" stroke-linecap="round" />
            </svg>
          </span>
          <div>
            <h3>{{ feature.title }}</h3>
            <p>{{ feature.text }}</p>
          </div>
        </article>
      </div>
    </section>
  </div>
</template>

<style scoped>
.home {
  padding: 20px 0 0;
}

/* Hero */
.hero__banner {
  position: relative;
  height: 380px;
  overflow: hidden;
  border-radius: 2px;
  background: #174c8e;
}

.hero__bg {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center 58%;
}

.hero__overlay {
  position: absolute;
  inset: 0;
  background:
    linear-gradient(90deg, rgba(10, 49, 105, 0.78) 0%, rgba(17, 82, 171, 0.48) 46%, rgba(17, 82, 171, 0.16) 100%),
    linear-gradient(180deg, rgba(7, 38, 82, 0.1), rgba(7, 38, 82, 0.28));
}

.hero__content {
  position: absolute;
  top: 50%;
  left: 56px;
  z-index: 2;
  max-width: 620px;
  transform: translateY(-50%);
  color: #fff;
}

.hero__tag {
  display: inline-flex;
  padding: 3px 10px;
  border: 1px solid rgba(255, 255, 255, 0.45);
  border-radius: 2px;
  background: rgba(255, 255, 255, 0.12);
  color: rgba(255, 255, 255, 0.92);
  font-size: 12px;
}

.hero__title {
  margin-top: 18px;
  color: #fff;
  font-size: clamp(38px, 4.2vw, 56px);
  font-weight: 600;
  line-height: 1.12;
  letter-spacing: 0.01em;
  text-shadow: 0 2px 12px rgba(0, 27, 64, 0.24);
}

.hero__subtitle {
  margin-top: 14px;
  color: rgba(255, 255, 255, 0.88);
  font-size: 20px;
  font-weight: 300;
  letter-spacing: 0.02em;
}

.hero__cta {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 38px;
  margin-top: 30px;
  padding: 0 20px;
  border: 1px solid rgba(255, 255, 255, 0.8);
  border-radius: 2px;
  color: #fff;
  font-size: 14px;
  transition: background-color 0.2s ease;
}

.hero__cta:hover {
  background: rgba(255, 255, 255, 0.14);
}

.hero__arrow {
  position: absolute;
  top: 50%;
  z-index: 3;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border: 0;
  border-radius: 50%;
  background: rgba(0, 39, 89, 0.22);
  color: #fff;
  cursor: pointer;
  transform: translateY(-50%);
  transition: background-color 0.2s ease;
}

.hero__arrow:hover {
  background: rgba(0, 39, 89, 0.42);
}

.hero__arrow--prev {
  left: 16px;
}

.hero__arrow--next {
  right: 16px;
}

.hero__dots {
  position: absolute;
  bottom: 18px;
  left: 50%;
  z-index: 3;
  display: flex;
  gap: 8px;
  transform: translateX(-50%);
}

.hero__dots button {
  width: 8px;
  height: 8px;
  padding: 0;
  border: 0;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.45);
  cursor: pointer;
  transition: background-color 0.2s ease, width 0.2s ease;
}

.hero__dots button.is-active {
  width: 20px;
  border-radius: 4px;
  background: #fff;
}

.hero-fade-enter-active,
.hero-fade-leave-active {
  transition: opacity 0.3s ease, transform 0.35s ease;
}

.hero-fade-enter-from {
  opacity: 0;
  transform: translateY(calc(-50% + 12px));
}

.hero-fade-leave-to {
  opacity: 0;
  transform: translateY(calc(-50% - 8px));
}

/* White content blocks */
.home-block {
  margin-top: 16px;
  padding: 26px 28px 30px;
  border-radius: 2px;
  background: #fff;
}

.home-block__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 22px;
}

.home-block__hint {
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

.empty-note {
  padding: 40px;
  border: 1px dashed var(--line-strong);
  color: var(--ink-faint);
  font-size: 13px;
  text-align: center;
}

/* Partners */
.partner-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 12px;
}

.partner {
  display: flex;
  align-items: center;
  gap: 9px;
  height: 62px;
  padding: 0 14px;
  border: 1px solid #edf0f3;
  background: #fff;
  color: var(--ink-soft);
  font-size: 13px;
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
}

.partner:hover {
  border-color: #cfe3ff;
  box-shadow: 0 4px 14px rgba(47, 136, 255, 0.07);
}

/* Features */
.feature-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 18px;
}

.feature {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 20px;
  border: 1px solid #edf0f3;
  background: #fbfcfd;
}

.feature__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: none;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: var(--brand-soft);
  color: var(--brand);
}

.feature__icon svg {
  width: 20px;
  height: 20px;
}

.feature h3 {
  font-size: 15px;
  font-weight: 600;
}

.feature p {
  margin-top: 6px;
  color: var(--ink-soft);
  font-size: 12px;
  line-height: 1.7;
}

@media (max-width: 1040px) {
  .partner-grid {
    grid-template-columns: repeat(4, 1fr);
  }

  .product-grid,
  .feature-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 760px) {
  .home {
    padding-top: 12px;
  }

  .hero__banner {
    height: 300px;
  }

  .hero__content {
    right: 24px;
    left: 24px;
  }

  .hero__title {
    font-size: 36px;
  }

  .hero__subtitle {
    font-size: 16px;
  }

  .home-block {
    padding: 20px 16px 24px;
  }

  .product-grid,
  .feature-grid {
    grid-template-columns: 1fr;
  }

  .partner-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .partner {
    height: 56px;
    padding: 0 10px;
    font-size: 12px;
  }
}

@media (max-width: 420px) {
  .hero__banner {
    height: 270px;
  }

  .hero__tag {
    display: none;
  }

  .hero__title {
    font-size: 30px;
  }

  .partner-grid {
    grid-template-columns: 1fr;
  }
}
</style>
