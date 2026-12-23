<script setup>
import { computed } from 'vue'

const props = defineProps({
  label: {
    type: String,
    required: true
  },
  value: {
    type: [String, Number],
    required: true
  },
  icon: {
    type: String,
    default: ''
  },
  color: {
    type: String,
    default: 'blue', // 'blue', 'green', 'red', 'gold'
    validator: (value) => ['blue', 'green', 'red', 'gold'].includes(value)
  },
  trend: {
    type: String,
    default: null // 'up', 'down', null
  },
  trendValue: {
    type: String,
    default: ''
  }
})

const colorClasses = computed(() => `stat-card--${props.color}`)
const trendIcon = computed(() => props.trend === 'up' ? '↑' : props.trend === 'down' ? '↓' : '')
const trendClass = computed(() => props.trend === 'up' ? 'trend--up' : props.trend === 'down' ? 'trend--down' : '')
</script>

<template>
  <div class="stat-card" :class="colorClasses">
    <div class="stat-card__header">
      <span v-if="icon" class="stat-card__icon" v-html="icon"></span>
      <span v-if="trend" class="stat-card__trend" :class="trendClass">
        {{ trendIcon }} {{ trendValue }}
      </span>
    </div>
    <div class="stat-card__value">{{ value }}</div>
    <div class="stat-card__label">{{ label }}</div>
  </div>
</template>

<style scoped>
.stat-card {
  border-radius: 12px;
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  position: relative;
  overflow: hidden;
  transition: transform 0.2s, box-shadow 0.2s;
  border: none;
}

.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15);
}

/* Color variants with solid backgrounds */
.stat-card--blue {
  background: linear-gradient(135deg, #2563eb 0%, #1d4ed8 100%);
}

.stat-card--green {
  background: linear-gradient(135deg, #059669 0%, #047857 100%);
}

.stat-card--red {
  background: linear-gradient(135deg, #dc2626 0%, #b91c1c 100%);
}

.stat-card--gold {
  background: linear-gradient(135deg, #d97706 0%, #b45309 100%);
}

.stat-card__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  min-height: 24px;
}

.stat-card__icon {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  font-size: 18px;
  background: rgba(255, 255, 255, 0.2);
  color: #fff;
}

.stat-card__icon :deep(svg) {
  width: 18px;
  height: 18px;
}

.stat-card__trend {
  font-size: 12px;
  font-weight: 600;
  padding: 4px 8px;
  border-radius: 6px;
  font-family: 'DM Mono', monospace;
  background: rgba(255, 255, 255, 0.2);
  color: #fff;
}

.stat-card__value {
  font: 700 32px 'Manrope', sans-serif;
  letter-spacing: -1px;
  line-height: 1;
  margin: 4px 0;
  color: #fff;
}

.stat-card__label {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.9);
  font-weight: 500;
  line-height: 1.4;
}

@media (max-width: 600px) {
  .stat-card {
    padding: 16px;
  }
  
  .stat-card__value {
    font-size: 28px;
  }
}
</style>
