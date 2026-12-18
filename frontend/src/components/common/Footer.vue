<script setup>
import { RouterLink } from 'vue-router'
import BduIcon from './BduIcon.vue'

const currentYear = new Date().getFullYear()
</script>

<template>
  <footer class="bdu-footer">
    <div class="bdu-footer__main">
      <div class="bdu-footer__inner bdu-footer__grid">
        <!-- Brand -->
        <div class="bdu-footer__brand-col">
          <RouterLink class="bdu-footer__brand" to="/" aria-label="Bahir Dar University Lost and Found Home">
            <img src="/images/bdu-seal.jpg" alt="Bahir Dar University Seal" class="bdu-footer__seal" />
            <div>
              <strong>Bahir Dar University</strong>
              <p class="bdu-footer__motto">Wisdom at the Source of the Blue Nile</p>
            </div>
          </RouterLink>
        </div>

        <!-- Quick Links -->
        <div class="bdu-footer__col">
          <h3>Quick Links</h3>
          <nav aria-label="Quick links">
            <RouterLink to="/">Home</RouterLink>
            <RouterLink to="/#about">About</RouterLink>
            <RouterLink to="/found-items">Browse Items</RouterLink>
            <RouterLink to="/contact">Contact</RouterLink>
          </nav>
        </div>

        <!-- Support -->
        <div class="bdu-footer__col">
          <h3>Support</h3>
          <nav aria-label="Support links">
            <RouterLink to="/#faq">FAQ</RouterLink>
            <RouterLink to="/#how-it-works">How It Works</RouterLink>
            <RouterLink to="/report-item">Report an Issue</RouterLink>
            <RouterLink to="/contact">Help Center</RouterLink>
          </nav>
        </div>

        <!-- Follow & Motto -->
        <div class="bdu-footer__col bdu-footer__follow">
          <h3>Follow Us</h3>
          <div class="bdu-footer__socials">
            <a href="https://www.bdu.edu.et" target="_blank" rel="noopener" aria-label="Facebook" class="f-social f-social--fb">
              <BduIcon name="facebook" :size="14" />
            </a>
            <a href="https://t.me/wwwteam3" target="_blank" rel="noopener" aria-label="Telegram" class="f-social f-social--tg">
              <BduIcon name="telegram" :size="14" />
            </a>
            <a href="https://youtube.com/ethiomantube" target="_blank" rel="noopener" aria-label="YouTube" class="f-social f-social--yt">
              <BduIcon name="youtube" :size="14" />
            </a>
            <a href="https://www.bdu.edu.et" target="_blank" rel="noopener" aria-label="LinkedIn" class="f-social f-social--in">
              <BduIcon name="linkedin" :size="14" />
            </a>
          </div>
          <div class="bdu-footer__swoosh">
            <span>Wisdom at the Source of the Blue Nile</span>
            <svg viewBox="0 0 220 14" fill="none" aria-hidden="true">
              <path d="M2 11C65 2 145 1 218 7" stroke="#F5BC1C" stroke-width="2.5" stroke-linecap="round" />
            </svg>
          </div>
        </div>
      </div>

      <!-- Subtle skyline silhouette on bottom right -->
      <svg class="bdu-footer__skyline" viewBox="0 0 320 70" fill="none" aria-hidden="true">
        <path
          d="M0 70V42h24v-14h16v14h18V22h34v20h14V14h46v28h18V26h32v16h20V18h44v24h16V30h38v40H0Z"
          fill="rgba(255,255,255,0.06)"
        />
      </svg>
    </div>

    <div class="bdu-footer__bottom">
      <div class="bdu-footer__inner bdu-footer__bottom-row">
        <p>© {{ currentYear }} Bahir Dar University. All rights reserved.</p>
        <p class="bdu-footer__designed">Designed with <BduIcon name="heart" :size="12" style="color: #ef4444;" /> for BDU Community</p>
      </div>
    </div>
  </footer>
</template>

<style scoped>
.bdu-footer {
  margin-top: auto;
  background: linear-gradient(135deg, #062b58 0%, #093b77 100%);
  color: #e6effa;
  position: relative;
  overflow: hidden;
}

.bdu-footer__inner {
  max-width: 1240px;
  width: calc(100% - 40px);
  margin: auto;
}

.bdu-footer__main {
  position: relative;
  padding: 28px 0;
}

.bdu-footer__grid {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: 1.4fr 1fr 1fr 1.2fr;
  gap: 28px;
  align-items: center;
}

.bdu-footer__brand {
  display: flex;
  align-items: center;
  gap: 13px;
  text-decoration: none;
  color: #fff;
}

.bdu-footer__seal {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  object-fit: cover;
  border: 2px solid rgba(255, 255, 255, 0.35);
  flex-shrink: 0;
}

.bdu-footer__brand strong {
  display: block;
  font: 800 16px Manrope, sans-serif;
  letter-spacing: -0.02em;
}

.bdu-footer__motto {
  margin: 4px 0 0;
  color: #f5bc1c;
  font-size: 12px;
  font-style: italic;
}

.bdu-footer__col {
  border-left: 1px solid rgba(255, 255, 255, 0.16);
  padding-left: 22px;
}

.bdu-footer__col h3 {
  margin: 0 0 10px;
  color: #fff;
  font: 700 13px Manrope, sans-serif;
}

.bdu-footer__col nav {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 14px;
}

.bdu-footer__col nav a {
  color: #cfe0f5;
  text-decoration: none;
  font-size: 12px;
  transition: color 0.15s;
}

.bdu-footer__col nav a:hover {
  color: #f5bc1c;
}

.bdu-footer__socials {
  display: flex;
  gap: 8px;
  margin-bottom: 10px;
}

.f-social {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 12px;
  font-weight: 800;
  text-decoration: none;
  transition: transform 0.15s;
}

.f-social:hover {
  transform: translateY(-2px);
}

.f-social--fb { background: #1877f2; }
.f-social--tg { background: #229ed9; }
.f-social--yt { background: #e62117; font-size: 10px; }
.f-social--in { background: #0a66c2; }

.bdu-footer__swoosh span {
  display: block;
  color: #f3d778;
  font-size: 11px;
  font-style: italic;
}

.bdu-footer__swoosh svg {
  width: 150px;
  height: 10px;
  margin-top: 2px;
}

.bdu-footer__skyline {
  position: absolute;
  right: 0;
  bottom: 0;
  width: 300px;
  height: 68px;
  pointer-events: none;
}

.bdu-footer__bottom {
  background: #042044;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
  padding: 12px 0;
  font-size: 11px;
  color: #b7cbe4;
}

.bdu-footer__bottom-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.bdu-footer__bottom p {
  margin: 0;
}

@media (max-width: 900px) {
  .bdu-footer__grid {
    grid-template-columns: 1fr 1fr;
  }

  .bdu-footer__col {
    border-left: 0;
    padding-left: 0;
  }
}

@media (max-width: 560px) {
  .bdu-footer__grid {
    grid-template-columns: 1fr;
    gap: 20px;
  }

  .bdu-footer__bottom-row {
    flex-direction: column;
    text-align: center;
  }
}
</style>
