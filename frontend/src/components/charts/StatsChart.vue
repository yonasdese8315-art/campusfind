<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { Bar, Doughnut, Line } from 'vue-chartjs'
import {
  Chart as ChartJS,
  Title,
  Tooltip,
  Legend,
  BarElement,
  CategoryScale,
  LinearScale,
  ArcElement,
  LineElement,
  PointElement,
  Filler
} from 'chart.js'

ChartJS.register(
  Title,
  Tooltip,
  Legend,
  BarElement,
  CategoryScale,
  LinearScale,
  ArcElement,
  LineElement,
  PointElement,
  Filler
)

const props = defineProps({
  type: {
    type: String,
    default: 'bar', // 'bar', 'doughnut', 'line'
    validator: (value) => ['bar', 'doughnut', 'line'].includes(value)
  },
  title: {
    type: String,
    default: ''
  },
  labels: {
    type: Array,
    required: true
  },
  data: {
    type: Array,
    required: true
  },
  colors: {
    type: Array,
    default: () => ['#2563eb', '#059669', '#dc2626', '#d97706'] // blue, green, red, gold
  },
  height: {
    type: Number,
    default: 300
  }
})

// Natural color palette
const naturalColors = {
  blue: '#2563eb',      // Natural blue
  green: '#059669',     // Natural green
  red: '#dc2626',       // Natural red
  gold: '#d97706',      // Natural gold
  blueLight: '#dbeafe',
  greenLight: '#d1fae5',
  redLight: '#fee2e2',
  goldLight: '#fef3c7'
}

const chartComponent = computed(() => {
  switch (props.type) {
    case 'doughnut': return Doughnut
    case 'line': return Line
    default: return Bar
  }
})

const chartData = computed(() => ({
  labels: props.labels,
  datasets: [{
    label: props.title,
    data: props.data,
    backgroundColor: props.type === 'line' 
      ? 'rgba(37, 99, 235, 0.1)'
      : props.colors.map((color, idx) => {
          if (color === 'auto') {
            const colorKeys = ['blue', 'green', 'red', 'gold']
            const lightKeys = ['blueLight', 'greenLight', 'redLight', 'goldLight']
            return naturalColors[lightKeys[idx % lightKeys.length]]
          }
          return color
        }),
    borderColor: props.type === 'line'
      ? naturalColors.blue
      : props.colors.map((color, idx) => {
          if (color === 'auto') {
            const colorKeys = ['blue', 'green', 'red', 'gold']
            return naturalColors[colorKeys[idx % colorKeys.length]]
          }
          return color
        }),
    borderWidth: props.type === 'doughnut' ? 2 : props.type === 'line' ? 3 : 1,
    tension: props.type === 'line' ? 0.4 : 0,
    fill: props.type === 'line',
    pointBackgroundColor: props.type === 'line' ? naturalColors.blue : undefined,
    pointBorderColor: props.type === 'line' ? '#fff' : undefined,
    pointRadius: props.type === 'line' ? 4 : undefined,
    pointHoverRadius: props.type === 'line' ? 6 : undefined
  }]
}))

const chartOptions = computed(() => ({
  responsive: true,
  maintainAspectRatio: false,
  plugins: {
    legend: {
      display: props.type === 'doughnut',
      position: 'bottom',
      labels: {
        padding: 15,
        usePointStyle: true,
        font: {
          family: "'DM Sans', sans-serif",
          size: 12
        }
      }
    },
    tooltip: {
      backgroundColor: 'rgba(15, 39, 68, 0.95)',
      padding: 12,
      titleFont: {
        family: "'Manrope', sans-serif",
        size: 13,
        weight: 700
      },
      bodyFont: {
        family: "'DM Sans', sans-serif",
        size: 12
      },
      borderColor: 'rgba(219, 228, 240, 0.3)',
      borderWidth: 1,
      displayColors: true,
      boxPadding: 6
    }
  },
  scales: props.type !== 'doughnut' ? {
    y: {
      beginAtZero: true,
      ticks: {
        font: {
          family: "'DM Sans', sans-serif",
          size: 11
        },
        color: '#5a6e85'
      },
      grid: {
        color: 'rgba(219, 228, 240, 0.4)',
        drawBorder: false
      }
    },
    x: {
      ticks: {
        font: {
          family: "'DM Sans', sans-serif",
          size: 11
        },
        color: '#5a6e85'
      },
      grid: {
        display: false,
        drawBorder: false
      }
    }
  } : undefined
}))
</script>

<template>
  <div class="stats-chart">
    <h3 v-if="title" class="chart-title">{{ title }}</h3>
    <div class="chart-container" :style="{ height: `${height}px` }">
      <component :is="chartComponent" :data="chartData" :options="chartOptions" />
    </div>
  </div>
</template>

<style scoped>
.stats-chart {
  background: #fff;
  border: 1px solid #dbe4f0;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 1px 3px rgba(15, 39, 68, 0.05);
}

.chart-title {
  margin: 0 0 16px;
  font: 700 15px 'Manrope', sans-serif;
  color: #0f2744;
  letter-spacing: -0.3px;
}

.chart-container {
  position: relative;
  width: 100%;
}
</style>
