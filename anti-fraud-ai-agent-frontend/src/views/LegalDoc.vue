<template>
  <div class="legal-page">
    <header class="legal-header">
      <button class="back-button" @click="router.push('/')">← 返回首页</button>
      <span class="header-title">反诈 AI 超级智能体平台</span>
    </header>

    <main class="legal-main">
      <article class="legal-card">
        <h1 class="doc-title">{{ doc.title }}</h1>
        <p class="doc-meta">更新日期：{{ doc.updatedAt }}　生效日期：{{ doc.updatedAt }}</p>
        <p v-for="(p, i) in doc.intro" :key="`intro-${i}`" class="doc-paragraph">{{ p }}</p>

        <section v-for="section in doc.sections" :key="section.heading" class="doc-section">
          <h2>{{ section.heading }}</h2>
          <p v-for="(p, i) in section.paragraphs" :key="`p-${i}`" class="doc-paragraph">{{ p }}</p>
          <ol v-if="section.items" class="doc-list">
            <li v-for="(item, i) in section.items" :key="`item-${i}`">{{ item }}</li>
          </ol>
          <p v-for="(p, i) in section.after || []" :key="`after-${i}`" class="doc-paragraph">{{ p }}</p>
        </section>
      </article>
    </main>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useHead } from '@vueuse/head'

const route = useRoute()
const router = useRouter()

const UPDATED_AT = '2026 年 12 月 26 日'

const docs = {
  terms: {
    title: '用户协议',
    updatedAt: UPDATED_AT,
    intro: [
      '欢迎使用反诈 AI 超级智能体平台（以下简称“本平台”）。本协议是您与本平台之间就使用本平台服务所订立的协议。请您在注册、登录或使用本平台前仔细阅读并充分理解本协议全部内容，特别是免除或者限制责任的条款。您点击同意、完成注册或实际使用本平台服务，即视为您已阅读并同意受本协议约束。'
    ],
    sections: [
      {
        heading: '一、协议的范围',
        paragraphs: [
          '1.1 本协议适用于本平台提供的反诈 AI 知识顾问、反诈 AI 超级智能体、历史会话管理、后台统计及相关功能与服务。',
          '1.2 本平台可能同时提供第三方网站链接（如国家反诈中心、公安部等官方反诈资源）。第三方网站由相应主体独立运营，其服务适用该第三方的协议与规则，本平台不承担第三方网站的内容与服务责任。'
        ]
      },
      {
        heading: '二、服务内容',
        paragraphs: [
          '2.1 反诈 AI 知识顾问：基于反诈知识库（RAG）对常见电信网络诈骗类型进行识别，并提供防骗建议与处置指引。',
          '2.2 反诈 AI 超级智能体：基于自主规划与工具调用能力，结合联网搜索为您生成反诈分析内容。',
          '2.3 历史会话：登录后本平台会保存您的对话记录，便于您随时查看、继续或删除历史会话。',
          '2.4 本平台所提供的内容仅供反诈宣传、风险提示与参考之用，不构成任何法律意见、投资建议或官方处置决定。'
        ]
      },
      {
        heading: '三、账号注册与安全',
        paragraphs: [
          '3.1 您可使用用户名、手机号等信息注册账号。您应保证所提交的信息真实、准确、合法、有效，并及时更新。',
          '3.2 您应妥善保管账号及密码，不得将账号出借、转让或与他人共用。因您主动泄露或保管不当导致的损失由您自行承担。',
          '3.3 如发现他人未经授权使用您的账号，请立即停止使用并通知本平台，以便采取相应措施。',
          '3.4 您知悉注册及登录状态会保存在本地浏览器存储中，在公共设备上使用后请及时退出登录并清除本地数据。'
        ]
      },
      {
        heading: '四、用户行为规范',
        paragraphs: ['您在使用本平台服务时应遵守法律法规及公序良俗，不得从事以下行为：'],
        items: [
          '发布、传播或利用本平台从事任何诈骗、赌博、洗钱、传销等违法犯罪活动；',
          '以任何方式攻击、侵入、干扰、破坏本平台或其服务器，或绕过相关安全限制；',
          '批量抓取、复制、爬取本平台内容或使用自动化工具恶意请求服务；',
          '冒充他人或官方机构名义发布信息，或故意输入虚假、误导性内容以获取不当结论；',
          '在对话中输入银行卡密码、短信验证码等高度敏感信息，或未经授权提交他人隐私信息；',
          '其他违反法律法规、损害本平台或第三方合法权益的行为。'
        ]
      },
      {
        heading: '五、AI 生成内容说明',
        paragraphs: [
          '5.1 本平台输出内容由人工智能模型基于知识库检索和历史对话生成，可能存在不准确、不完整或滞后的情况，请您结合实际情况理性判断并核实重要信息。',
          '5.2 如您正在遭遇疑似诈骗，请立即停止转账，保留聊天记录、转账凭证、通话记录等证据，并拨打 110 报警或拨打 96110 反诈专线咨询；如已受骗，请第一时间联系银行止付并报警。',
          '5.3 对于涉及具体交易、法律判断或人身财产安全的事项，请以公安机关、金融机构等官方渠道的意见为准。'
        ]
      },
      {
        heading: '六、知识产权',
        paragraphs: [
          '6.1 本平台所使用的软件、页面设计、文字、图标、标识、知识库编排等知识产权归本平台或相关权利人所有，未经许可不得擅自使用。',
          '6.2 您输入的内容及对话记录的相关权利归您或原权利人所有。您授予本平台在提供、优化服务所必需的范围内处理上述内容的权利。'
        ]
      },
      {
        heading: '七、服务变更、中断与终止',
        paragraphs: [
          '7.1 本平台可能根据运营需要调整、暂停或终止部分或全部服务，并会尽可能提前告知。',
          '7.2 因系统维护、升级、不可抗力、网络故障或第三方服务异常导致服务中断的，本平台将尽快恢复，并在法律允许范围内不承担相应责任。',
          '7.3 如您违反本协议或法律法规，本平台有权视情况采取警示、限制功能、暂停或终止服务等措施。'
        ]
      },
      {
        heading: '八、免责与责任限制',
        paragraphs: [
          '8.1 本平台已采取合理措施保障服务安全稳定运行，但不对服务不中断、无错误或完全满足您的特定需求作出保证。',
          '8.2 在法律允许的最大范围内，本平台不对因您轻信 AI 生成内容、未核实信息、主动泄露敏感信息或第三方原因造成的损失承担责任。',
          '8.3 本条不排除或限制依据法律规定不得排除或限制的责任。'
        ]
      },
      {
        heading: '九、协议修改',
        paragraphs: [
          '9.1 本平台有权根据法律法规变化或运营需要适时修改本协议，并在页面公布更新版本及更新日期。',
          '9.2 修改后的协议自公布之日起生效。如您继续使用本平台服务，即视为接受修改后的协议；如您不同意，应停止使用并注销账号。'
        ]
      },
      {
        heading: '十、法律适用与争议解决',
        paragraphs: [
          '10.1 本协议的订立、履行、解释及争议解决均适用中华人民共和国法律。',
          '10.2 因本协议产生的争议，双方应友好协商解决；协商不成的，可依法向有管辖权的人民法院提起诉讼。'
        ]
      },
      {
        heading: '十一、联系我们',
        paragraphs: [
          '如您对本协议有任何疑问、意见或投诉，可通过本平台提供的反馈渠道或联系平台管理员与我们沟通，我们会在合理期限内予以处理。'
        ]
      }
    ]
  },
  privacy: {
    title: '隐私政策',
    updatedAt: UPDATED_AT,
    intro: [
      '本平台深知个人信息对您的重要性，并会尽力保护您的个人信息安全。本隐私政策说明我们在您使用反诈 AI 超级智能体平台（以下简称“本平台”）时如何收集、使用、存储、共享和保护您的个人信息，以及您享有的相关权利。请您在使用本平台前仔细阅读本政策。'
    ],
    sections: [
      {
        heading: '一、我们收集的信息',
        paragraphs: ['为向您提供服务，我们可能收集以下信息：'],
        items: [
          '账号信息：注册时您填写的用户名、手机号、昵称；登录密码仅以加密形式存储；',
          '对话信息：您在使用知识顾问或超级智能体时输入的问题、上传的内容及 AI 生成的回答；',
          '历史会话信息：与您账号关联的会话标题、会话类型、消息内容及创建时间；',
          '本地存储信息：保存在您浏览器中的登录令牌、用户基础信息及主题偏好设置；',
          '日志与设备信息：为保障服务安全与稳定运行，服务器可能记录访问时间、IP 地址、请求方式、设备类型及浏览器信息等日志。'
        ]
      },
      {
        heading: '二、我们如何使用信息',
        paragraphs: ['我们仅在以下目的范围内使用收集的信息：'],
        items: [
          '提供账号注册、登录、身份验证及会话管理功能；',
          '调用反诈知识库与 AI 模型生成回答，并结合联网搜索工具补充相关信息；',
          '保存历史会话，方便您跨会话继续咨询和查看；',
          '进行必要的安全防护、异常排查、服务优化与统计分析；',
          '履行法律法规规定的义务或配合有权机关的合法要求。'
        ]
      },
      {
        heading: '三、本地存储与同类技术',
        paragraphs: [
          '3.1 本平台使用浏览器 localStorage 保存登录状态、用户基础信息与主题偏好，以便您刷新页面或重新打开浏览器后保持登录及使用习惯。上述信息存储在您的本地设备中，您可通过清除浏览器数据或退出登录进行清理。',
          '3.2 本平台目前不基于本地存储进行广告追踪。如未来引入 Cookie 或类似技术用于分析统计，我们会另行说明。'
        ]
      },
      {
        heading: '四、信息的共享、转让与公开披露',
        paragraphs: [
          '4.1 我们不会向任何第三方出售您的个人信息。',
          '4.2 为实现对话与联网搜索功能，您输入的问题可能被发送至所接入的 AI 模型服务或搜索服务进行处理；我们仅传输提供服务所必需的内容，并要求相关服务提供方履行保密义务。',
          '4.3 除以下情形外，我们不会向第三方共享、转让或公开披露您的个人信息：取得您的明确同意；根据法律法规或有权机关的要求；为维护公共利益或您及其他主体的合法权益所必需；在合并、分立、收购等情形下，按照法律要求继续履行保护义务。',
          '4.4 本平台页面包含指向国家反诈中心、公安部等第三方网站的链接。访问该等链接后，您的信息处理将适用第三方网站的隐私政策，建议您查阅其相关条款。'
        ]
      },
      {
        heading: '五、信息的存储与保护',
        paragraphs: [
          '5.1 您的信息将存储在中华人民共和国境内，保存期限为实现本政策所述目的所必需的最短期限，法律法规另有规定的除外。',
          '5.2 我们采取密码加密、访问控制、权限校验等合理的技术与管理措施保护您的信息，防止信息泄露、损毁或丢失。',
          '5.3 请您理解，互联网环境并非百分之百安全，请勿在对话中输入银行卡密码、短信验证码、身份证照片等高度敏感信息。'
        ]
      },
      {
        heading: '六、您的权利',
        paragraphs: ['您对个人信息享有以下权利：'],
        items: [
          '查询与访问：查看您的账号信息及历史会话记录；',
          '更正与补充：更正不准确或不完整的账号信息；',
          '删除：删除历史会话或清除浏览器本地存储数据；',
          '撤回同意：退出登录或停止使用本平台服务；',
          '注销账号：如需注销账号并删除相关数据，可通过平台反馈渠道联系管理员处理。'
        ],
        after: ['我们会在核实您的身份后，在合理期限内响应您的请求。']
      },
      {
        heading: '七、未成年人保护',
        paragraphs: [
          '本平台主要面向成年人提供反诈服务。如您为未成年人，请在法定监护人陪同并同意下阅读本政策并使用本平台；我们不会主动收集未成年人的个人信息，如发现误收集将及时删除。'
        ]
      },
      {
        heading: '八、政策更新',
        paragraphs: [
          '我们可能根据法律法规变化或业务调整适时更新本政策，并在页面公布更新版本及更新日期。重大变更时我们会以显著方式提示。继续使用本平台即表示您接受更新后的政策。'
        ]
      },
      {
        heading: '九、联系我们',
        paragraphs: [
          '如您对本政策或个人信息保护有任何疑问、意见或投诉，可通过本平台提供的反馈渠道或联系平台管理员与我们沟通，我们会在合理期限内予以答复。'
        ]
      }
    ]
  }
}

const doc = computed(() => docs[route.name === 'Privacy' ? 'privacy' : 'terms'])

useHead({
  title: computed(() => `${doc.value.title} - 反诈 AI 超级智能体平台`),
  meta: [
    {
      name: 'description',
      content: computed(() => `反诈 AI 超级智能体平台${doc.value.title}`)
    }
  ]
})
</script>

<style scoped>
.legal-page {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  background-color: var(--bg-page);
}

.legal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 16px 24px;
  background: linear-gradient(135deg, var(--brand-primary), var(--brand-secondary));
  color: #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.12);
}

.back-button {
  background: rgba(255, 255, 255, 0.16);
  border: none;
  color: #fff;
  padding: 7px 14px;
  border-radius: 20px;
  font-size: 14px;
  transition: background-color 0.2s;
}

.back-button:hover {
  background: rgba(255, 255, 255, 0.28);
}

.header-title {
  font-size: 18px;
  font-weight: 600;
}

.legal-main {
  flex: 1;
  width: 100%;
  max-width: 900px;
  margin: 0 auto;
  padding: 32px 20px 48px;
}

.legal-card {
  background: var(--bg-surface);
  border: 1px solid var(--border-color);
  border-radius: 16px;
  box-shadow: var(--shadow-card);
  padding: 36px 40px;
}

.doc-title {
  text-align: center;
  font-size: 1.75rem;
  color: var(--brand-primary);
  margin-bottom: 12px;
}

.doc-meta {
  text-align: center;
  font-size: 0.85rem;
  color: var(--text-faint);
  margin-bottom: 24px;
}

.doc-paragraph {
  font-size: 0.95rem;
  line-height: 1.9;
  color: var(--text-main);
  margin-bottom: 12px;
}

.doc-section {
  margin-top: 26px;
}

.doc-section h2 {
  font-size: 1.1rem;
  color: var(--brand-primary);
  margin-bottom: 12px;
}

.doc-section:first-of-type {
  margin-top: 20px;
}

.doc-list {
  padding-left: 22px;
  margin-bottom: 12px;
}

.doc-list li {
  font-size: 0.95rem;
  line-height: 1.9;
  color: var(--text-main);
  margin-bottom: 6px;
}

@media (max-width: 768px) {
  .legal-header {
    padding: 12px 16px;
  }

  .header-title {
    font-size: 15px;
  }

  .legal-main {
    padding: 20px 12px 32px;
  }

  .legal-card {
    padding: 24px 18px;
  }

  .doc-title {
    font-size: 1.4rem;
  }
}
</style>
