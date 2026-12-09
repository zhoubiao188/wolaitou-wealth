<template>
  <footer class="site-footer">
    <div class="container site-footer__main">
      <div class="site-footer__brand">
        <router-link to="/" class="site-footer__logo">
          <svg viewBox="0 0 40 40" aria-hidden="true">
            <defs>
              <linearGradient id="footerBrandGradient" x1="0" y1="0" x2="1" y2="1">
                <stop stop-color="#66b8ff" />
                <stop offset="1" stop-color="#2f88ff" />
              </linearGradient>
            </defs>
            <circle cx="20" cy="20" r="19" fill="url(#footerBrandGradient)" />
            <path d="M20 8c4.4 5.9 8 10.2 8 14.4A8 8 0 1 1 12 22.4C12 18.2 15.6 13.9 20 8z" fill="#fff" />
          </svg>
          <span>我来投理财</span>
        </router-link>
        <router-link to="/about" class="site-footer__about">关于理财通</router-link>
      </div>

      <div class="site-footer__contact">
        <span class="site-footer__phone-icon">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
            <path d="M5 4h4l2 5-2.5 1.5a12 12 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1-2 2A15 15 0 0 1 3 6a2 2 0 0 1 2-2z" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
        </span>
        <div>
          <strong>联系客服</strong>
          <p>400-800-2026（服务时间 09:00-21:00）</p>
        </div>
      </div>
    </div>

    <div class="container site-footer__bottom">
      <p>Copyright © 2026 我来投理财 WolaiTou. All Rights Reserved.</p>
      <p>理财产品非存款，产品有风险，投资须谨慎。</p>
    </div>
  </footer>
</template>

<style scoped>
.site-footer {
  margin-top: 40px;
  background: #fff;
  border-top: 1px solid var(--line);
}

.site-footer__main {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding-top: 30px;
  padding-bottom: 26px;
}

.site-footer__brand {
  display: flex;
  align-items: center;
  gap: 28px;
}

.site-footer__logo {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: var(--ink);
  font-size: 17px;
  font-weight: 600;
}

.site-footer__logo svg {
  width: 30px;
  height: 30px;
}

.site-footer__about {
  color: var(--ink-soft);
  font-size: 13px;
}

.site-footer__about:hover {
  color: var(--brand);
}

.site-footer__contact {
  display: flex;
  align-items: center;
  gap: 10px;
}

.site-footer__phone-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: var(--green);
  color: #fff;
}

.site-footer__contact strong {
  display: block;
  font-size: 13px;
  font-weight: 600;
}

.site-footer__contact p {
  margin-top: 2px;
  color: var(--ink-faint);
  font-size: 12px;
}

.site-footer__bottom {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  gap: 8px 20px;
  padding-top: 16px;
  padding-bottom: 22px;
  border-top: 1px solid var(--line);
  color: var(--ink-faint);
  font-size: 12px;
}

@media (max-width: 720px) {
  .site-footer__main {
    align-items: flex-start;
    flex-direction: column;
    gap: 18px;
  }

  .site-footer__brand {
    gap: 18px;
  }

  .site-footer__bottom {
    flex-direction: column;
  }
}
</style>
