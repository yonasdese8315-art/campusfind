<script setup>
import { onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()

onMounted(async () => {
  const token = route.query.token
  const error = route.query.error
  
  if (error) {
    // Handle error from OAuth2
    auth.setError(error)
    await router.push('/login')
    return
  }
  
  if (!token) {
    auth.setError('Authentication failed. No token received.')
    await router.push('/login')
    return
  }
  
  try {
    // Store the JWT token
    auth.setTokenDirectly(token)
    
    // Fetch user info (auth.initialize swallows errors and returns null)
    const user = await auth.initialize()
    if (!user) {
      if (!auth.error.value) {
        auth.setError('Failed to complete authentication. Please try again.')
      }
      await router.push('/login')
      return
    }
    
    // Redirect to admin workspace for officers/admins, otherwise dashboard
    const redirect = auth.isWorkspaceUser.value ? '/admin' : '/dashboard'
    await router.push(redirect)
  } catch (err) {
    auth.setError('Failed to complete authentication. Please try again.')
    await router.push('/login')
  }
})
</script>

<template>
  <div class="oauth2-callback">
    <div class="loading">
      <div class="spinner"></div>
      <p>Completing sign-in...</p>
    </div>
  </div>
</template>

<style scoped>
.oauth2-callback {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  background: #f5f7fa;
}

.loading {
  text-align: center;
}

.spinner {
  width: 48px;
  height: 48px;
  margin: 0 auto 20px;
  border: 4px solid #dbe4f0;
  border-top-color: #0a468c;
  border-radius: 50%;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.loading p {
  color: #5a6e85;
  font-size: 14px;
}
</style>
