<template>
  <div class="about-page">
    <section class="about-hero">
      <div class="container about-hero__inner">
        <div class="about-hero__copy">
          <p class="eyebrow">ABOUT WLT WEALTH</p>
          <h1 class="display">
            我们不创造收益，<br />
            我们让选择<span>更清晰</span>。
          </h1>
          <p class="about-hero__lede">
            我来投成立于 2019 年，是一个专注于银行理财信息服务的平台。
            我们相信，好的理财体验不是让人冒险，而是让人看懂风险之后，
            依然能做出从容的决定。
          </p>
          <div class="about-hero__actions">
            <router-link to="/products" class="btn btn--primary">看看我们的产品</router-link>
            <router-link to="/help" class="btn btn--ghost">联系我们</router-link>
          </div>
        </div>

        <div class="about-hero__visual">
          <div class="about-card">
            <p class="about-card__label">SINCE 2019</p>
            <p class="about-card__title display">把复杂留给我们，<br />把简单留给你。</p>
            <div class="about-card__rule" />
            <div class="about-card__rows">
              <div><span>合作银行</span><strong>16 家</strong></div>
              <div><span>在售产品</span><strong>16 款</strong></div>
              <div><span>最低起投</span><strong>1,000 元</strong></div>
              <div><span>服务时间</span><strong>7 × 12h</strong></div>
            </div>
          </div>
          <span class="about-orb about-orb--one" />
          <span class="about-orb about-orb--two" />
        </div>
      </div>
    </section>

    <section class="section container">
      <div class="story">
        <div class="story__heading">
          <p class="eyebrow">OUR STORY</p>
          <h2 class="section-title">从一份 Excel，<br />到一套完整的产品体验。</h2>
        </div>
        <div class="story__body">
          <p>
            2019 年，我们开始手工整理各家银行的理财产品信息。期限、收益率、起投金额、
            风险等级……这些散落在不同页面里的数字，被一行行搬进表格，再整理成普通人能看懂的样子。
          </p>
          <p>
            后来我们意识到，信息本身不是终点。用户真正需要的，是从「看懂」到「买到」之间那条顺畅的路：
            清晰的筛选、可信的展示、简单的下单、可追踪的持有体验。
          </p>
          <p>
            2026 年，我们对整个平台进行了彻底重构：微服务架构、双前端体系、实时的订单与资产视图。
            技术在变，但初心没变——让每一份积蓄，都有更好的去处。
          </p>
        </div>
      </div>
    </section>

    <section class="section section--tint">
      <div class="container">
        <div class="section-head">
          <div>
            <p class="eyebrow">OUR VALUES</p>
            <h2 class="section-title">三件我们坚持的事</h2>
          </div>
          <p class="section-sub">不追逐短期热度，不隐藏关键信息，不用复杂掩盖不确定。</p>
        </div>
        <div class="values">
          <article>
            <span class="values__index">01</span>
            <h3>信息透明</h3>
            <p>
              收益率、期限、起投金额、风险等级与赎回规则，尽可能用直白的语言呈现。
              不承诺无法保证的收益，也不回避可能存在的风险。
            </p>
          </article>
          <article>
            <span class="values__index">02</span>
            <h3>选择克制</h3>
            <p>
              产品不在多，而在于是否适合。我们只展示经过基础筛选的银行理财，
              并持续更新状态，避免用户把时间浪费在无效信息上。
            </p>
          </article>
          <article>
            <span class="values__index">03</span>
            <h3>体验简单</h3>
            <p>
              从注册到下单，从支付到查询，每一步都尽量减少跳转与等待。
              好的工具应该安静地站在身后，而不是制造新的焦虑。
            </p>
          </article>
        </div>
      </div>
    </section>

    <section class="section container">
      <div class="section-head">
        <div>
          <p class="eyebrow">MILESTONES</p>
          <h2 class="section-title">一路走来</h2>
        </div>
        <p class="section-sub">每一次迭代，都是为了让「理财」这件事更接近它本来的样子。</p>
      </div>
      <div class="timeline">
        <div class="timeline__item">
          <span class="timeline__year">2019</span>
          <h3>平台起步</h3>
          <p>第一版产品信息库上线，覆盖 5 家银行、300 余款理财产品。</p>
        </div>
        <div class="timeline__item">
          <span class="timeline__year">2021</span>
          <h3>交易闭环</h3>
          <p>接入在线支付与订单系统，用户可以在平台内完成从选购到支付的完整流程。</p>
        </div>
        <div class="timeline__item">
          <span class="timeline__year">2024</span>
          <h3>风控升级</h3>
          <p>建立产品准入与状态巡检机制，对风险等级与发行机构进行持续跟踪。</p>
        </div>
        <div class="timeline__item">
          <span class="timeline__year">2026</span>
          <h3>全新重构</h3>
          <p>Spring Boot 3 + Spring Cloud 微服务架构，Vue 与 React 双前端体系正式上线。</p>
        </div>
      </div>
    </section>

    <section class="container">
      <div class="about-cta">
        <div>
          <p class="eyebrow" style="color: #e2c58f">A BETTER PLACE</p>
          <h2 class="display">让每一份积蓄，<br />都有更好的去处。</h2>
          <p>从一款合适的产品开始，和 12,000+ 位用户一起，把理财变成一件简单的事。</p>
        </div>
        <router-link to="/products" class="btn btn--gold">开始理财</router-link>
      </div>
    </section>
  </div>
</template>

<style scoped>
.about-page {
  padding-bottom: 24px;
}

.section {
  margin-top: 104px;
}

.section--tint {
  padding: 84px 0;
  background: linear-gradient(180deg, rgba(234, 243, 255, 0.72), rgba(242, 243, 245, 0));
}

.about-hero {
  padding: 40px 0 20px;
}

.about-hero__inner {
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  align-items: center;
  gap: 64px;
}

.about-hero__copy h1 {
  margin-top: 18px;
  font-size: clamp(44px, 5.6vw, 72px);
  font-weight: 500;
  line-height: 1.15;
}

.about-hero__copy h1 span {
  color: var(--emerald);
  position: relative;
}

.about-hero__copy h1 span::after {
  position: absolute;
  right: 0;
  bottom: 4px;
  left: 0;
  height: 8px;
  border-radius: 4px;
  background: rgba(255, 91, 95, 0.2);
  content: '';
  z-index: -1;
}

.about-hero__lede {
  max-width: 540px;
  margin-top: 24px;
  color: var(--ink-soft);
  font-size: 15px;
  line-height: 1.95;
}

.about-hero__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 30px;
}

.about-hero__visual {
  position: relative;
  display: flex;
  justify-content: center;
}

.about-card {
  position: relative;
  z-index: 2;
  width: min(400px, 100%);
  padding: 32px;
  border: 1px solid var(--line);
  border-radius: 2px;
  background: #fff;
  box-shadow: var(--shadow-md);
  transform: none;
}

.about-card__label {
  color: var(--gold);
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.24em;
}

.about-card__title {
  margin-top: 14px;
  font-size: 26px;
  font-weight: 600;
  line-height: 1.45;
}

.about-card__rule {
  height: 1px;
  margin: 24px 0;
  background: var(--line);
}

.about-card__rows {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}

.about-card__rows div {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.about-card__rows span {
  color: var(--ink-faint);
  font-size: 10px;
}

.about-card__rows strong {
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 500;
}

.about-orb {
  position: absolute;
  border-radius: 50%;
}

.about-orb--one {
  top: -40px;
  left: 0;
  width: 160px;
  height: 160px;
  background: radial-gradient(circle at 30% 30%, rgba(223, 238, 231, 0.9), transparent 68%);
}

.about-orb--two {
  right: -20px;
  bottom: -30px;
  width: 120px;
  height: 120px;
  border: 1px solid var(--line);
}

.story {
  display: grid;
  grid-template-columns: 0.85fr 1.15fr;
  gap: 72px;
}

.story__body {
  display: grid;
  gap: 16px;
  padding-top: 8px;
}

.story__body p {
  color: var(--ink-soft);
  font-size: 14px;
  line-height: 1.95;
}

.values {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 24px;
}

.values article {
  padding: 32px 28px;
  border: 1px solid var(--line);
  border-radius: 2px;
  background: #fff;
}

.values__index {
  color: var(--gold);
  font-family: var(--font-display);
  font-size: 28px;
}

.values h3 {
  margin-top: 20px;
  font-family: var(--font-display);
  font-size: 22px;
  font-weight: 500;
}

.values p {
  margin-top: 10px;
  color: var(--ink-soft);
  font-size: 13px;
  line-height: 1.9;
}

.timeline {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  border-top: 1px solid var(--line-strong);
}

.timeline__item {
  padding: 26px 24px 0 0;
  border-right: 1px solid var(--line);
}

.timeline__item:last-child {
  border-right: 0;
  padding-right: 0;
}

.timeline__item + .timeline__item {
  padding-left: 24px;
}

.timeline__year {
  color: var(--gold);
  font-family: var(--font-display);
  font-size: 28px;
  font-variant-numeric: tabular-nums;
}

.timeline__item h3 {
  margin-top: 14px;
  font-size: 17px;
  font-weight: 600;
}

.timeline__item p {
  margin-top: 8px;
  color: var(--ink-soft);
  font-size: 12px;
  line-height: 1.8;
}

.about-cta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 32px;
  margin-top: 104px;
  padding: 56px 64px;
  border-radius: 2px;
  background: linear-gradient(120deg, #1a6fe0, #2f88ff 60%, #57aaff);
  box-shadow: var(--shadow-md);
}

.about-cta h2 {
  margin-top: 14px;
  color: #fdf9ee;
  font-size: clamp(32px, 4vw, 46px);
  font-weight: 500;
}

.about-cta p:last-child {
  margin-top: 12px;
  color: rgba(253, 249, 238, 0.64);
  font-size: 13px;
}

@media (max-width: 1040px) {
  .about-hero__inner {
    grid-template-columns: 1fr;
    gap: 32px;
  }

  .about-hero__visual {
    justify-content: flex-start;
  }

  .story {
    grid-template-columns: 1fr;
    gap: 28px;
  }

  .values {
    grid-template-columns: 1fr;
  }

  .timeline {
    grid-template-columns: repeat(2, 1fr);
    gap: 28px 0;
  }

  .timeline__item:nth-child(2) {
    border-right: 0;
  }
}

@media (max-width: 720px) {
  .section {
    margin-top: 72px;
  }

  .timeline {
    grid-template-columns: 1fr;
  }

  .timeline__item,
  .timeline__item + .timeline__item {
    padding: 20px 0;
    border-right: 0;
    border-bottom: 1px solid var(--line);
  }

  .about-cta {
    flex-direction: column;
    align-items: flex-start;
    margin-top: 72px;
    padding: 40px 32px;
  }
}
</style>
