<template>
  <footer class="site-footer">
    <div class="container">
      <div class="footer-grid">
        <div>
          <div class="logo" style="color:#fff; margin-bottom:14px">
            <span>LIKEFIT</span><span class="dot"></span><small style="color:rgba(255,255,255,.45)">力刻健身</small>
          </div>
          <p>{{ siteState.home?.tenantName || '力刻健身' }}</p>
          <p>把每一次训练，变成看得见的改变。</p>
          <p style="margin-top:14px">0571-88880001</p>
          <p>杭州市西湖区文三路 100 号</p>
        </div>
        <div>
          <h4>Explore</h4>
          <router-link to="/stores">门店与场馆</router-link>
          <router-link to="/courses">课程体系</router-link>
          <router-link to="/coaches">教练团队</router-link>
          <router-link to="/pricing">会员价格</router-link>
        </div>
        <div>
          <h4>Clubs</h4>
          <router-link v-for="store in stores" :key="store.id" :to="`/stores/${store.id}`">
            {{ store.name }}
          </router-link>
          <router-link v-if="!stores.length" to="/stores">查看全部门店</router-link>
        </div>
        <div>
          <h4>Visit</h4>
          <router-link to="/articles">训练手记</router-link>
          <router-link to="/about">关于力刻</router-link>
          <router-link to="/contact">预约体验</router-link>
          <a href="#lead">企业团建合作</a>
        </div>
      </div>
      <div class="footer-bottom">
        <span>© {{ new Date().getFullYear() }} LIKEFIT 力刻健身 · 浙ICP备00000000号</span>
        <span>隐私政策 · 用户协议 · 未成年人保护提示</span>
      </div>
    </div>
  </footer>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { siteState } from '../store/site'

const stores = computed(() => (siteState.home?.stores || []).slice(0, 3))
</script>
