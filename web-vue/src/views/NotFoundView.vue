<template>
  <div class="not-found">
    <div class="not-found__mark">404</div>
    <h1 class="display">这条理财路线，暂时走不通。</h1>
    <p>页面可能已移动、删除，或者链接输入有误。</p>
    <div class="not-found__actions">
      <router-link to="/" class="btn btn--primary">回到首页</router-link>
      <router-link to="/products" class="btn btn--ghost">看看理财产品</router-link>
    </div>
  </div>
</template>

<style scoped>
.not-found {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 64vh;
  padding: 80px 24px;
  text-align: center;
}

.not-found__mark {
  color: var(--emerald);
  font-family: var(--font-display);
  font-size: clamp(96px, 16vw, 180px);
  line-height: 1;
  letter-spacing: -0.06em;
  opacity: 0.18;
}

.not-found h1 {
  margin-top: -16px;
  font-size: clamp(28px, 4vw, 42px);
  font-weight: 500;
}

.not-found p {
  margin-top: 12px;
  color: var(--ink-soft);
  font-size: 14px;
}

.not-found__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 28px;
}
</style>
