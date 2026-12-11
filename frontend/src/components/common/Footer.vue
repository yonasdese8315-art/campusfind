<script setup>
import { RouterLink } from 'vue-router'

const currentYear = new Date().getFullYear()
</script>

<template>
  <footer class="site-footer">
    <div class="site-footer__inner">
      <div class="site-footer__top">
        <RouterLink
            class="site-footer__brand"
            to="/"
            aria-label="CampusFind home"
        >
          <span class="site-footer__logo" aria-hidden="true">C</span>
          <span class="site-footer__brand-name">campusfind</span>
        </RouterLink>

        <p class="site-footer__tagline">
          Helping campus belongings find their way home.
        </p>

        <span class="site-footer__note">Lost &amp; found, together.</span>
      </div>

      <div class="site-footer__bottom">
        <p>© {{ currentYear }} CampusFind. All rights reserved.</p>
        <p>Built for a more connected campus.</p>
      </div>
    </div>
  </footer>
</template>

<style scoped>
.site-footer {
  margin-top: auto;
  border-top: 1px solid #e8e7e0;
  background: #faf9f6;
  color: #475467;
}

.site-footer__inner {
  width: calc(100% - 64px);
  max-width: 1180px;
  margin: auto;
}

.site-footer__top {
  display: grid;
  grid-template-columns: 1fr 1fr 1fr;
  align-items: center;
  gap: 1.5rem;
  padding: 1.7rem 0;
}

.site-footer__brand {
  display: flex;
  align-items: center;
  gap: 10px;
  color: #20332d;
  text-decoration: none;
}

.site-footer__logo {
  display: grid;
  width: 32px;
  height: 32px;
  place-items: center;
  border-radius: 8px;
  background: #315f4d;
  color: #fff;
  font-weight: 800;
}

.site-footer__brand-name {
  font-weight: 800;
}

.site-footer__tagline {
  color: #7d8881;
  font-size: 11px;
  text-align: center;
}

.site-footer__note {
  justify-self: end;
  color: #7d8881;
  font-size: 11px;
}

.site-footer__bottom {
  display: flex;
  justify-content: space-between;
  padding: 13px 0;
  border-top: 1px solid #e8e7e0;
  color: #89918b;
  font-size: 10px;
}

.site-footer__bottom p {
  margin: 0;
}

@media (max-width: 600px) {
  .site-footer__inner {
    width: calc(100% - 40px);
  }

  .site-footer__top {
    grid-template-columns: 1fr;
    justify-items: center;
    gap: 14px;
    padding: 25px 0;
  }

  .site-footer__note {
    justify-self: center;
  }

  .site-footer__bottom {
    flex-direction: column;
    align-items: center;
    gap: 7px;
    text-align: center;
  }
}
</style>
