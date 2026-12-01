<template>
  <div>
    <section class="page-hero">
      <div class="container">
        <span class="eyebrow">About LIKEFIT</span>
        <h1 class="display">长期主义，<br />练出来的。</h1>
        <p>从 2018 年的一家社区工作室，到今天的城市精品连锁。我们相信，训练是普通人最公平的长期投资。</p>
      </div>
    </section>

    <section class="section">
      <div class="container about-grid">
        <div class="about-image">
          <img :src="storyImage" alt="力刻健身体验" />
        </div>
        <div class="about-copy">
          <span class="eyebrow">Our story</span>
          <h2 class="display" style="font-size:clamp(34px,4vw,58px); margin:14px 0 22px">不卖焦虑，<br />只交付训练。</h2>
          <p>2018 年，第一家力刻在文三路开业，只有 300 平米和 4 位教练。我们没有销售话术，只有体测、计划和复测。</p>
          <p>今天，力刻有 3 家门店、18 位教练、2000 多位在练会员。变化的是面积和设备，不变的是：每一节课都被记录，每一张卡都能追溯。</p>
          <div class="about-numbers">
            <div><b>2018</b><span>Founded</span></div>
            <div><b>3</b><span>Clubs</span></div>
            <div><b>2,000+</b><span>Members</span></div>
          </div>
        </div>
      </div>
    </section>

    <section class="section" style="background:#fff">
      <div class="container">
        <div class="section-head">
          <div>
            <span class="eyebrow">Values</span>
            <h2 class="display section-title" style="font-size:clamp(34px,4vw,58px)">我们在意的三件事。</h2>
          </div>
        </div>
        <div class="store-grid">
          <div class="store-card"><div class="body" style="padding:28px">
            <span class="tag orange">01</span>
            <h3 style="margin-top:16px">专业</h3>
            <p>教练持证上岗，训练计划有依据，体测数据可追踪。</p>
          </div></div>
          <div class="store-card"><div class="body" style="padding:28px">
            <span class="tag orange">02</span>
            <h3 style="margin-top:16px">透明</h3>
            <p>卡账、课时、退款规则全部线上可查，没有隐形消费。</p>
          </div></div>
          <div class="store-card"><div class="body" style="padding:28px">
            <span class="tag orange">03</span>
            <h3 style="margin-top:16px">长期</h3>
            <p>不追求一周暴瘦，帮你建立能坚持三年的训练习惯。</p>
          </div></div>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <div class="section-head">
          <div>
            <span class="eyebrow">Timeline</span>
            <h2 class="display section-title" style="font-size:clamp(34px,4vw,58px)">一路走来。</h2>
          </div>
        </div>
        <div style="border-top:1px solid var(--line)">
          <div v-for="item in timeline" :key="item.year"
            style="display:grid; grid-template-columns:140px 1fr; gap:24px; padding:22px 0; border-bottom:1px solid var(--line)">
            <b style="font-size:24px; letter-spacing:-.03em">{{ item.year }}</b>
            <p style="margin:0; color:var(--muted); line-height:1.8">{{ item.text }}</p>
          </div>
        </div>
      </div>
    </section>

    <section class="cta-band" :style="{ backgroundImage: `url(${ctaImage})` }">
      <div class="container">
        <div>
          <span class="eyebrow" style="color:rgba(255,255,255,.5)">Join us</span>
          <h2 class="display" style="font-size:clamp(36px,5vw,64px)">下一段故事，<br />一起练。</h2>
          <p>无论你是第一次进健身房，还是想重回训练，力刻都有一节适合你的课。</p>
        </div>
        <LeadForm source="ABOUT" />
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import LeadForm from '../components/LeadForm.vue'

const storyImage = 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=large%20industrial%20gym%20space%20with%20black%20steel%20beams%2C%20athletes%20training%20in%20the%20distance%2C%20warm%20sunlight%2C%20editorial%20architectural%20photography&image_size=portrait_4_3'
const ctaImage = 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=group%20fitness%20class%20in%20a%20dark%20studio%20with%20orange%20lighting%2C%20people%20training%20with%20kettlebells%2C%20energetic%20cinematic%20photography&image_size=landscape_16_9'
const timeline = [
  { year: '2018', text: '文三路第一家店开业，300 平米，4 位教练。' },
  { year: '2020', text: '上线会员系统，卡账、约课与签到全部线上化。' },
  { year: '2022', text: '城西店开业，引入恒温泳池与私教区。' },
  { year: '2024', text: '多店通练与教练绩效体系上线，会员突破 2000。' },
  { year: '2026', text: '品牌数字化升级，会员中心 H5 与多端小程序上线。' }
]
</script>
