<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { contentApi } from '@/api/contents'
import type { HelpArticle } from '@/types'

const categories = ref<string[]>([])
const articles = ref<HelpArticle[]>([])
const activeCategory = ref('')
const keyword = ref('')
const openId = ref<number | null>(null)
const loading = ref(true)

const categoryCounts = computed(() => {
  const counts = new Map<string, number>()
  articles.value.forEach((article) => {
    counts.set(article.category, (counts.get(article.category) || 0) + 1)
  })
  return counts
})

const filtered = computed(() => {
  const text = keyword.value.trim().toLowerCase()
  return articles.value.filter((article) => {
    const matchCategory = !activeCategory.value || article.category === activeCategory.value
    const matchText =
      !text ||
      article.question.toLowerCase().includes(text) ||
      article.answer.toLowerCase().includes(text)
    return matchCategory && matchText
  })
})

function toggle(id: number) {
  openId.value = openId.value === id ? null : id
}

function selectCategory(category: string) {
  activeCategory.value = activeCategory.value === category ? '' : category
  openId.value = null
}

onMounted(async () => {
  try {
    const [categoryResult, articleResult] = await Promise.all([
      contentApi.helpCategories(),
      contentApi.help()
    ])
    categories.value = categoryResult
    articles.value = articleResult
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '帮助内容加载失败')
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="help-page">
    <section class="help-hero">
      <div class="container help-hero__inner">
        <div>
          <p class="eyebrow">HELP CENTER</p>
          <h1 class="help-hero__title display">有问题，<br /><em>在这里找到答案。</em></h1>
          <p class="help-hero__sub">
            从产品购买到账户安全，我们把最常见的问题整理成了清晰的答案。
            如果没有找到你需要的内容，也欢迎随时联系客服。
          </p>
        </div>
        <div class="help-search">
          <label for="help-search">搜索帮助内容</label>
          <div class="help-search__box">
            <svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
              <circle cx="11" cy="11" r="7" />
              <path d="M20 20l-3.5-3.5" stroke-linecap="round" />
            </svg>
            <input
              id="help-search"
              v-model="keyword"
              type="search"
              placeholder="输入关键词，如“起投金额”“密码”"
            />
          </div>
          <p>共 {{ articles.length }} 条帮助内容 · 持续更新</p>
        </div>
      </div>
    </section>

    <section class="container help-layout">
      <aside class="help-side">
        <h2>问题分类</h2>
        <button type="button" :class="{ 'is-active': !activeCategory }" @click="activeCategory = ''">
          <span>全部问题</span>
          <b>{{ articles.length }}</b>
        </button>
        <button
          v-for="category in categories"
          :key="category"
          type="button"
          :class="{ 'is-active': activeCategory === category }"
          @click="selectCategory(category)"
        >
          <span>{{ category }}</span>
          <b>{{ categoryCounts.get(category) || 0 }}</b>
        </button>

        <div class="help-contact">
          <p class="help-contact__title">还需要帮助？</p>
          <p>客服热线<br /><strong>400-800-2026</strong></p>
          <p>服务时间 09:00 – 21:00</p>
          <a href="mailto:hello@wolaitou.cn">hello@wolaitou.cn</a>
        </div>
      </aside>

      <div class="help-content">
        <div class="help-content__head">
          <div>
            <h2>{{ activeCategory || '全部问题' }}</h2>
            <p v-if="keyword">包含“{{ keyword }}”的搜索结果 {{ filtered.length }} 条</p>
            <p v-else>点击问题展开答案</p>
          </div>
          <span class="tag tag--muted">{{ filtered.length }} 条</span>
        </div>

        <div v-if="loading" class="faq-skeletons">
          <div v-for="index in 5" :key="index" class="faq-skeleton skeleton" />
        </div>

        <div v-else-if="filtered.length" class="faq-list">
          <article v-for="article in filtered" :key="article.id" class="faq-item" :class="{ 'is-open': openId === article.id }">
            <button class="faq-item__question" type="button" @click="toggle(article.id)">
              <span class="faq-item__tag">{{ article.category }}</span>
              <span class="faq-item__text">{{ article.question }}</span>
              <span class="faq-item__icon">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <path v-if="openId === article.id" d="M5 12h14" stroke-linecap="round" />
                  <path v-else d="M12 5v14M5 12h14" stroke-linecap="round" />
                </svg>
              </span>
            </button>
            <div class="faq-item__answer">
              <p>{{ article.answer }}</p>
            </div>
          </article>
        </div>

        <div v-else class="help-empty">
          <h3>没有找到相关内容</h3>
          <p>换个关键词试试，或联系客服获取帮助。</p>
          <button class="btn btn--ghost btn--sm" type="button" @click="keyword = ''; activeCategory = ''">清空搜索</button>
        </div>

        <div class="help-footer-card">
          <div>
            <p class="eyebrow">STILL NEED HELP</p>
            <h3>人工客服在线为你解答</h3>
            <p>工作日 09:00 – 21:00，节假日 10:00 – 18:00。</p>
          </div>
          <a href="tel:4008002026" class="btn btn--primary btn--sm">拨打 400-800-2026</a>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.help-page {
  padding-bottom: 24px;
}

.help-hero {
  padding: 40px 0 30px;
}

.help-hero__inner {
  display: grid;
  grid-template-columns: 1.2fr 0.8fr;
  align-items: end;
  gap: 56px;
}

.help-hero__title {
  margin-top: 16px;
  font-size: clamp(32px, 3.6vw, 44px);
  font-weight: 600;
}

.help-hero__title em {
  color: var(--emerald);
  font-style: normal;
}

.help-hero__sub {
  max-width: 520px;
  margin-top: 18px;
  color: var(--ink-soft);
  font-size: 14px;
  line-height: 1.9;
}

.help-search {
  padding: 22px;
  border: 1px solid var(--line);
  border-radius: 2px;
  background: #fff;
}

.help-search > label {
  display: block;
  margin-bottom: 8px;
  color: var(--ink-soft);
  font-size: 12px;
  font-weight: 600;
}

.help-search__box {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 48px;
  padding: 0 16px;
  border: 1px solid var(--line-strong);
  border-radius: 2px;
  background: #f4f8ff;
  color: var(--ink-faint);
}

.help-search__box:focus-within {
  border-color: var(--emerald);
}

.help-search__box input {
  flex: 1;
  min-width: 0;
  border: 0;
  outline: 0;
  background: transparent;
  color: var(--ink);
  font-size: 13px;
}

.help-search > p {
  margin-top: 10px;
  color: var(--ink-faint);
  font-size: 10px;
}

.help-layout {
  display: grid;
  grid-template-columns: 230px minmax(0, 1fr);
  align-items: start;
  gap: 40px;
}

.help-side {
  position: sticky;
  top: 104px;
  display: grid;
  gap: 4px;
  padding: 20px;
  border: 1px solid var(--line);
  border-radius: var(--radius-md);
  background: var(--paper);
}

.help-side h2 {
  margin-bottom: 8px;
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 500;
}

.help-side > button {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 9px 11px;
  border: 0;
  border-radius: 9px;
  background: transparent;
  color: var(--ink-soft);
  font-size: 12px;
  text-align: left;
  cursor: pointer;
  transition: color 0.2s ease, background-color 0.2s ease;
}

.help-side > button:hover {
  color: var(--emerald);
  background: var(--paper-alt);
}

.help-side > button.is-active {
  background: var(--emerald-soft);
  color: var(--emerald-deep);
  font-weight: 600;
}

.help-side b {
  color: var(--ink-faint);
  font-size: 10px;
  font-weight: 500;
}

.help-contact {
  margin-top: 16px;
  padding: 16px;
  border-radius: 12px;
  background: var(--paper-alt);
}

.help-contact p {
  margin-top: 4px;
  color: var(--ink-faint);
  font-size: 10px;
  line-height: 1.7;
}

.help-contact__title {
  margin: 0 0 8px !important;
  color: var(--ink) !important;
  font-size: 10px !important;
  font-weight: 700;
  letter-spacing: 0.08em;
}

.help-contact strong {
  color: var(--emerald);
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 500;
}

.help-contact a {
  display: inline-block;
  margin-top: 8px;
  color: var(--gold);
  font-size: 10px;
}

.help-content__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding-bottom: 18px;
  border-bottom: 1px solid var(--line-strong);
}

.help-content__head h2 {
  font-size: 22px;
  font-weight: 600;
}

.help-content__head p {
  margin-top: 4px;
  color: var(--ink-faint);
  font-size: 11px;
}

.faq-skeletons {
  display: grid;
  gap: 10px;
  margin-top: 18px;
}

.faq-skeleton {
  height: 66px;
}

.faq-list {
  margin-top: 6px;
}

.faq-item {
  border-bottom: 1px solid var(--line);
}

.faq-item__question {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  padding: 20px 0;
  border: 0;
  background: none;
  text-align: left;
  cursor: pointer;
}

.faq-item__tag {
  flex: none;
  padding: 3px 8px;
  border-radius: 6px;
  background: var(--paper-alt);
  color: var(--ink-faint);
  font-size: 10px;
}

.faq-item__text {
  flex: 1;
  font-size: 14px;
  font-weight: 500;
}

.faq-item__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: none;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: rgba(18, 35, 30, 0.05);
  color: var(--ink-soft);
  transition: background-color 0.2s ease, color 0.2s ease;
}

.faq-item.is-open .faq-item__icon {
  background: var(--emerald);
  color: #fff;
}

.faq-item__answer {
  display: grid;
  grid-template-rows: 0fr;
  transition: grid-template-rows 0.3s ease;
}

.faq-item__answer p {
  overflow: hidden;
  max-width: 760px;
  color: var(--ink-soft);
  font-size: 13px;
  line-height: 1.9;
}

.faq-item.is-open .faq-item__answer {
  grid-template-rows: 1fr;
  padding: 0 0 20px 66px;
}

.help-empty {
  padding: 64px 20px;
  text-align: center;
}

.help-empty h3 {
  font-family: var(--font-display);
  font-size: 22px;
  font-weight: 500;
}

.help-empty p {
  margin: 8px 0 18px;
  color: var(--ink-soft);
  font-size: 12px;
}

.help-footer-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  margin-top: 40px;
  padding: 28px;
  border-radius: 2px;
  background: linear-gradient(120deg, #1a6fe0, #2f88ff);
  color: #fdf9ee;
}

.help-footer-card h3 {
  margin-top: 10px;
  font-family: var(--font-display);
  font-size: 24px;
  font-weight: 500;
}

.help-footer-card p:last-child {
  margin-top: 6px;
  color: rgba(253, 249, 238, 0.6);
  font-size: 11px;
}

@media (max-width: 960px) {
  .help-hero__inner {
    grid-template-columns: 1fr;
    gap: 28px;
  }

  .help-layout {
    grid-template-columns: 1fr;
  }

  .help-side {
    position: static;
    grid-template-columns: repeat(2, 1fr);
  }

  .help-side h2,
  .help-contact {
    grid-column: 1 / -1;
  }
}

@media (max-width: 620px) {
  .help-side {
    grid-template-columns: 1fr;
  }

  .faq-item__tag {
    display: none;
  }

  .faq-item.is-open .faq-item__answer {
    padding-left: 0;
  }

  .help-footer-card {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
