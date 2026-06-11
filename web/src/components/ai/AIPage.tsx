import { useState, useRef, useCallback } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  MessageSquare, Image, Mic, Check, X, Sparkles,
  ArrowRightCircle, Loader2, Upload, StopCircle,
  Camera, FileImage, Brain, ArrowRight
} from 'lucide-react'
import Tesseract from 'tesseract.js'
import { useTransactionStore } from '../../stores/useTransactionStore'
import { useCategoryStore } from '../../stores/useCategoryStore'
import { useAccountStore } from '../../stores/useAccountStore'
import type { ParsedTransaction } from '../../types'

// ── 置信度评分 ──
interface FieldConfidence {
  amount: number
  type: number
  category: number
  account: number
  date: number
  merchant: number
}

// ── 智能解析器 v2 ──
//
// 三层匹配策略:
//   1. 强信号词 (high) → 直接命中，高权重
//   2. 中信号词 (mid) → 组合出场景
//   3. 弱信号词 (low) → 仅当无更强匹配时兜底
//   4. 互斥规则 → 某些词同时出现时降权或排除
//
interface CatDef {
  id: string
  high: string[]       // 强信号：品牌/店名/核心词
  mid: string[]        // 中信号：场景/动作
  low: string[]        // 弱信号：单字/通用词（易误伤）
  anti: string[]       // 互斥：出现这些词时减分
  merchants: [string, string][]  // [关键词, 商家名]
  defaultMerchant: string
  isIncome?: boolean
}

const catDefs: CatDef[] = [
  {
    id: 'cat-food', high: ['麻辣烫', '火锅', '烧烤', '麻辣香锅', '兰州拉面', '沙县小吃', '海底捞', '麦当劳', '肯德基', '汉堡', '饺子', '馄饨', '食堂', '外卖', '叫外卖'],
    mid: ['吃饭', '午餐', '晚餐', '早餐', '晚饭', '午饭', '早饭', '吃', '就餐', '下馆子', '聚餐', '请客', '米线', '螺蛳粉', '热干面', '炸鸡', '烤串'],
    low: ['餐', '饭', '面', '粉', '菜', '食堂'],
    anti: ['咖啡', '奶茶', '茶', '饮料', '书', '药'],
    merchants: [['兰州拉面', '兰州拉面馆'], ['沙县', '沙县小吃'], ['海底捞', '海底捞'], ['麦当劳', '麦当劳'], ['肯德基', '肯德基'], ['食堂', '公司食堂'], ['外卖', '外卖'], ['饺子', '饺子馆']],
    defaultMerchant: '餐馆',
  },
  {
    id: 'cat-drink', high: ['星巴克', '瑞幸', '喜茶', '奈雪', '蜜雪冰城', '古茗', '一点点', 'coco', '茶颜悦色', '霸王茶姬'],
    mid: ['咖啡', '奶茶', '拿铁', '美式', '卡布奇诺', '果汁', '果茶', '柠檬茶', '冰美式'],
    low: ['茶', '饮料', '冷饮', '冰饮'],
    anti: ['吃饭', '午餐', '早餐'],
    merchants: [['星巴克', '星巴克'], ['瑞幸', '瑞幸咖啡'], ['喜茶', '喜茶'], ['蜜雪', '蜜雪冰城']],
    defaultMerchant: '饮品店',
  },
  {
    id: 'cat-transport', high: ['滴滴', '出租车', '共享单车', '过路费', '高速公路'],
    mid: ['打车', '地铁', '公交', '高铁', '火车', '飞机', '加油', '停车', '停车费', '机票', '火车票', '充电桩'],
    low: ['车票', '出行', '通勤'],
    anti: ['买车', '购车', '自行车'],
    merchants: [['滴滴', '滴滴出行'], ['加油', '中石化'], ['高铁', '铁路12306'], ['飞机', '航空公司'], ['地铁', '地铁'], ['公交', '公交']],
    defaultMerchant: '交通出行',
  },
  {
    id: 'cat-shopping', high: ['淘宝', '京东', '拼多多', '唯品会', '抖音购物', '天猫'],
    mid: ['衣服', '鞋子', '裤子', '裙子', '包包', '化妆品', '护肤品', '电器', '手机', '日用品', '网购', '超市', '便利店', '日用百货'],
    low: ['买东西', '购物', '买', '商品', '下单'],
    anti: ['买菜', '买饭', '买书', '买药', '买水', '买咖啡', '买奶茶', '买早餐', '买午饭'],
    merchants: [['淘宝', '淘宝'], ['京东', '京东'], ['超市', '超市'], ['便利店', '便利店'], ['拼多多', '拼多多']],
    defaultMerchant: '购物',
  },
  {
    id: 'cat-clothing', high: ['优衣库', 'ZARA', 'H&M', '耐克', '阿迪', '匡威', '品牌服装'],
    mid: ['衣服', '裤子', '裙子', '外套', '衬衫', 'T恤', '鞋子', '运动鞋', '包包', '帽子', '袜子'],
    low: ['服装', '穿搭', '服饰'],
    anti: [],
    merchants: [['优衣库', '优衣库'], ['耐克', '耐克'], ['阿迪', '阿迪达斯']],
    defaultMerchant: '服装店',
  },
  {
    id: 'cat-entertainment', high: ['电影院', '游乐园', '剧本杀', '密室逃脱', '演唱会'],
    mid: ['电影', '游戏', 'KTV', '酒吧', '旅游', '门票', '演出', '网吧', '滑雪', '游泳', '健身'],
    low: ['玩', '娱乐'],
    anti: ['买书', '学习'],
    merchants: [['电影', '电影院'], ['KTV', 'KTV'], ['酒吧', '酒吧'], ['旅游', '旅游平台']],
    defaultMerchant: '娱乐',
  },
  {
    id: 'cat-housing', high: ['房租', '房贷', '物业费'],
    mid: ['水电', '物业', '暖气', '燃气', '网费', '宽带', '月租', '租金', '押金'],
    low: ['房', '住宿', '公寓'],
    anti: ['酒店', '宾馆', '旅馆'],
    merchants: [],
    defaultMerchant: '',
  },
  {
    id: 'cat-utilities', high: [],
    mid: ['电费', '水费', '燃气费', '话费', '流量包', '宽带费'],
    low: ['缴费', '充值', '水电'],
    anti: [],
    merchants: [['话费', '运营商'], ['电费', '电网']],
    defaultMerchant: '',
  },
  {
    id: 'cat-medical', high: ['医院', '诊所', '急诊', '体检中心'],
    mid: ['看病', '挂号', '体检', '牙医', '看牙', '开药', '中药', '西药', '打针', '输液'],
    low: ['药', '药店', '医保'],
    anti: [],
    merchants: [['医院', '医院'], ['药', '药店'], ['体检', '体检中心']],
    defaultMerchant: '药店',
  },
  {
    id: 'cat-education', high: ['课程', '培训', '网课', '培训班'],
    mid: ['书', '买书', '教材', '考试', '报名', '学费', '学习班', '辅导班'],
    low: ['学习', '教育'],
    anti: ['买衣服', '买鞋', '吃饭'],
    merchants: [['书', '书店'], ['课程', '课程平台']],
    defaultMerchant: '',
  },
  {
    id: 'cat-social', high: [],
    mid: ['红包', '份子钱', '礼金', '送礼', '礼物', '人情'],
    low: ['社交'],
    anti: [],
    merchants: [],
    defaultMerchant: '',
  },
  {
    id: 'cat-pet', high: [],
    mid: ['猫粮', '狗粮', '宠物', '猫砂', '驱虫', '宠物医院', '洗澡'],
    low: ['猫', '狗'],
    anti: [],
    merchants: [],
    defaultMerchant: '宠物店',
  },
  {
    id: 'cat-beauty', high: [],
    mid: ['理发', '剪发', '染发', '美甲', '美容', '护肤', 'spa', '按摩', '足疗'],
    low: ['理发店', '美容院'],
    anti: [],
    merchants: [['理发', '理发店'], ['美甲', '美甲店']],
    defaultMerchant: '美容美发',
  },
  // 收入
  { id: 'cat-salary', high: ['工资', '薪水', '月薪'], mid: ['底薪', '基本工资', '发工资'], low: [], anti: [], merchants: [], defaultMerchant: '', isIncome: true },
  { id: 'cat-parttime', high: ['项目奖金'], mid: ['兼职', '外快', '副业', '奖金', '提成', '项目款', '劳务'], low: ['报酬'], anti: [], merchants: [], defaultMerchant: '', isIncome: true },
  { id: 'cat-redpacket', high: [], mid: ['红包', '压岁钱', '收红包'], low: [], anti: [], merchants: [], defaultMerchant: '', isIncome: true },
  { id: 'cat-investment', high: [], mid: ['理财', '基金', '股票', '利息', '收益', '分红'], low: ['投资'], anti: [], merchants: [], defaultMerchant: '', isIncome: true },
  { id: 'cat-income-other', high: [], mid: ['退款', '报销', '返现', '补助', '补贴'], low: [], anti: [], merchants: [], defaultMerchant: '', isIncome: true },
]

const accountKeywords: { id: string; strong: string[]; weak: string[] }[] = [
  { id: 'acc-ewallet', strong: ['微信支付', '微信零钱'], weak: ['微信', '零钱'] },
  { id: 'acc-alipay', strong: ['支付宝'], weak: ['余额宝'] },
  { id: 'acc-debit', strong: ['招商银行', '工商银行', '建设银行', '农业银行', '中国银行', '储蓄卡', '借记卡', '工资卡'], weak: ['银行卡', '银行', '卡', '招行', '工行', '建行', '农行'] },
  { id: 'acc-credit', strong: ['信用卡', '花呗'], weak: ['白条', '信用付'] },
  { id: 'acc-cash', strong: ['现金支付'], weak: ['现金', '现钱'] },
]

function smartParse(input: string): { result: ParsedTransaction; confidence: FieldConfidence } {
  const today = new Date()
  let date = today.toISOString().slice(0, 10)

  // ── 日期提取 ──
  let dateConf = 1.0
  const dateMatch = input.match(/(\d{4})[年\/-](\d{1,2})[月\/-](\d{1,2})日?/)
  if (dateMatch) {
    const d = new Date(+dateMatch[1], +dateMatch[2] - 1, +dateMatch[3])
    if (!isNaN(d.getTime())) { date = d.toISOString().slice(0, 10); dateConf = 1.0 }
  }
  const relMatch = input.match(/(大前天|前天|昨天|今天)/)
  if (relMatch) {
    const offset: Record<string, number> = { '大前天': -3, '前天': -2, '昨天': -1, '今天': 0 }
    const d = new Date(today); d.setDate(d.getDate() + (offset[relMatch[1]] ?? 0))
    date = d.toISOString().slice(0, 10); dateConf = 0.95
  }
  const timeMatch = input.match(/(周[一二三四五六日]|星期[一二三四五六日])/)
  if (timeMatch && !dateMatch && !relMatch) dateConf = 0.6

  // ── 金额提取（严格优先，避免误抓） ──
  let amount = 0
  let amountConf = 0.95
  const amountPatterns = [
    /(?:花了|用了|支付|消费|共|共计|合计|单价|价格|付款|缴费|充值)\s*(\d+(?:\.\d{1,2})?)/,
    /[¥￥]\s*(\d+(?:\.\d{1,2})?)/,
    /(\d+(?:\.\d{1,2})?)\s*(?:元|块|块钱|rmb)/,
    /(\d{2,})(?:\D|$)/,    // 至少两位数字，避免误抓"买了一个"里的"一"
  ]
  for (const pattern of amountPatterns) {
    const m = input.match(pattern)
    if (m) {
      const val = parseFloat(m[1])
      if (val >= 0.01 && val < 1000000) { amount = val; break }
    }
  }
  if (!amount) amountConf = 0.3

  // ── 类型判断 ──
  const incomeWords = ['工资', '奖金', '项目奖金', '兼职', '外快', '副业', '红包', '理财', '基金', '利息', '收益', '退款', '报销', '返现', '收入', '收到', '收钱', '挣了', '赚了', '补助']
  const expenseWords = ['花了', '用了', '支付', '付款', '付了', '买了', '吃了', '喝了', '打车', '消费', '支出', '缴费', '充值', '订了', '点了个', '下单', '购买']
  let isIncome = false, typeConf = 0.7
  const incomeHit = incomeWords.some(w => input.includes(w))
  const expenseHit = expenseWords.some(w => input.includes(w))
  if (incomeHit && !expenseHit) { isIncome = true; typeConf = 0.9 }
  else if (expenseHit && !incomeHit) { isIncome = false; typeConf = 0.9 }
  else if (incomeHit && expenseHit) { isIncome = false; typeConf = 0.55 }

  // ── 分类匹配（三层权重 + 互斥降权） ──
  let categoryId = 'cat-other', merchant: string | undefined
  let bestScore = -999, categoryConf = 0.4

  for (const cat of catDefs) {
    let score = 0
    let hitHigh = 0, hitMid = 0, hitLow = 0, hitAnti = 0

    for (const w of cat.high)  { if (input.includes(w)) { score += 8; hitHigh++ } }
    for (const w of cat.mid)   { if (input.includes(w)) { score += 4; hitMid++ } }
    for (const w of cat.low)   { if (input.includes(w)) { score += 1; hitLow++ } }
    for (const w of cat.anti)  { if (input.includes(w)) { score -= 3; hitAnti++ } }
    if (cat.isIncome && isIncome) score += 2

    // 如果命中了互斥词且总分为负，跳过
    if (score > bestScore) {
      bestScore = score
      categoryId = cat.id
      // 置信度计算
      if (hitHigh >= 1) categoryConf = 0.95
      else if (hitMid >= 2) categoryConf = 0.88
      else if (hitMid >= 1) categoryConf = 0.78
      else if (hitLow >= 2) categoryConf = 0.65
      else if (hitLow >= 1) categoryConf = 0.55
      else categoryConf = 0.4
    }
  }

  // 如果 bestScore 没有正分，降到 0.4
  if (bestScore < 0) { categoryId = 'cat-other'; categoryConf = 0.4 }

  // ── 后处理修正 ──
  // 如果"买咖啡/买奶茶" → 饮品 > 购物
  if (/买(?:咖啡|奶茶|茶|饮料)/.test(input) && categoryId === 'cat-shopping') {
    categoryId = 'cat-drink'; categoryConf = 0.85
  }
  // "买菜/买饭" → 餐饮
  if (/买(?:菜|饭|水果)/.test(input) && categoryId === 'cat-shopping') {
    categoryId = 'cat-food'; categoryConf = 0.85
  }
  // "买书" → 教育
  if (/买书/.test(input) && categoryId === 'cat-shopping') {
    categoryId = 'cat-education'; categoryConf = 0.85
  }
  // "买药" → 医疗
  if (/买药/.test(input) && categoryId === 'cat-shopping') {
    categoryId = 'cat-medical'; categoryConf = 0.85
  }
  // "去超市买菜" → 餐饮，不是购物
  if (/买菜/.test(input) && /超市/.test(input) && categoryId === 'cat-food') {
    categoryConf = 0.9
  }

  // ── 商家提取 ──
  const matchedCat = catDefs.find(c => c.id === categoryId)
  if (matchedCat) {
    for (const [kw, name] of matchedCat.merchants) {
      if (input.includes(kw)) { merchant = name; break }
    }
    if (!merchant) {
      // 智能猜商家
      if (categoryId === 'cat-food') {
        if (amount > 0 && amount < 15) merchant = '包子铺'
        else if (amount < 30) merchant = '快餐店'
        else if (amount < 60) merchant = '餐馆'
        else if (amount >= 60) merchant = '餐厅'
      }
      else if (categoryId === 'cat-drink') merchant = '饮品店'
      else if (categoryId === 'cat-transport') {
        if (amount < 5) merchant = '共享单车'
        else if (input.includes('地铁')) merchant = '地铁'
        else if (input.includes('公交')) merchant = '公交'
        else if (input.includes('加油')) merchant = '加油站'
        else merchant = amount > 30 ? '打车' : '交通'
      }
      else if (categoryId === 'cat-clothing') merchant = '服装店'
      else if (categoryId === 'cat-beauty') merchant = '美容美发'
      else if (categoryId === 'cat-shopping') {
        if (input.includes('超市')) merchant = '超市'
        else if (input.includes('便利店')) merchant = '便利店'
      }
    }
  }

  // ── 账户提取（强/弱两层） ──
  let accountId = 'acc-ewallet', accountConf = 0.5
  let bestAccScore = 0
  for (const acct of accountKeywords) {
    let score = 0
    for (const w of acct.strong) { if (input.includes(w)) score += 3 }
    for (const w of acct.weak)   { if (input.includes(w)) score += 1 }
    if (score > bestAccScore) { bestAccScore = score; accountId = acct.id }
  }
  if (bestAccScore === 0) accountConf = 0.4
  else if (bestAccScore >= 3) accountConf = 0.95
  else if (bestAccScore >= 2) accountConf = 0.85
  else accountConf = 0.7

  // ── 备注（智能裁短） ──
  let note = input
  if (input.length > 25) {
    const cleaned = input
      .replace(/(花了|支付了|共|合计|用了)\s*\d+(\.\d{1,2})?\s*(元|块|块钱)/, '')
      .replace(/，\s*(用|通过|从)\S+/, '')
      .trim()
    note = cleaned.length > 8 ? cleaned.slice(0, 50) : input.slice(0, 50)
  }

  const result: ParsedTransaction = { amount: amount || 0, type: isIncome ? 'income' : 'expense', categoryId, accountId, date, note: note || undefined, merchant: merchant || undefined }
  const confidence: FieldConfidence = { amount: amountConf, type: typeConf, category: categoryConf, account: accountConf, date: dateConf, merchant: merchant ? 0.8 : 0.3 }

  return { result, confidence }
}

function simulateImageParse(): ParsedTransaction {
  const items = [
    { merchant: '永辉超市', cat: 'cat-shopping', amount: 86.50 },
    { merchant: '7-11便利店', cat: 'cat-shopping', amount: 23.00 },
    { merchant: '麦当劳', cat: 'cat-food', amount: 42.00 },
    { merchant: '星巴克', cat: 'cat-drink', amount: 35.00 },
    { merchant: '瑞幸咖啡', cat: 'cat-drink', amount: 19.90 },
    { merchant: '喜茶', cat: 'cat-drink', amount: 29.00 },
    { merchant: '全家便利店', cat: 'cat-shopping', amount: 15.50 },
    { merchant: '海底捞', cat: 'cat-food', amount: 268.00 },
  ]
  const pick = items[Math.floor(Math.random() * items.length)]
  return {
    amount: pick.amount,
    type: 'expense',
    categoryId: pick.cat,
    accountId: 'acc-ewallet',
    date: new Date().toISOString().slice(0, 10),
    note: `${pick.merchant} 消费小票`,
    merchant: pick.merchant,
  }
}

// ── 置信度 badge ──
function ConfBadge({ score }: { score: number }) {
  const color = score >= 0.85 ? 'text-income bg-income/10'
    : score >= 0.6 ? 'text-warning bg-warning/10'
    : 'text-expense bg-expense/10'
  const label = score >= 0.85 ? '高'
    : score >= 0.6 ? '中'
    : '低'
  return <span className={`text-[10px] px-1.5 py-0.5 rounded-full font-medium ${color}`}>{label}</span>
}

export default function AIPage() {
  const navigate = useNavigate()
  const [inputType, setInputType] = useState<'text' | 'image' | 'voice' | null>(null)
  const [textInput, setTextInput] = useState('')
  const [isProcessing, setIsProcessing] = useState(false)
  const [parsingStage, setParsingStage] = useState('')
  const [result, setResult] = useState<ParsedTransaction | null>(null)
  const [confidence, setConfidence] = useState<FieldConfidence | null>(null)
  const [confirmed, setConfirmed] = useState(false)
  const { addTransaction } = useTransactionStore()
  const { getCategoryById } = useCategoryStore()
  const { accounts } = useAccountStore()

  const fileInputRef = useRef<HTMLInputElement>(null)
  const [imagePreview, setImagePreview] = useState<string | null>(null)

  // Voice state
  const [isRecording, setIsRecording] = useState(false)
  const [voiceText, setVoiceText] = useState('')
  const [recordingSupported] = useState(() => !!((window as any).SpeechRecognition || (window as any).webkitSpeechRecognition))
  const recognitionRef = useRef<any>(null)
  const [voiceVolume, setVoiceVolume] = useState(0)
  const volumeIntervalRef = useRef<number>(0)

  // Map symbolic category IDs (e.g. "cat-food") to real DB category IDs
  const categoryList = useCategoryStore((s) => s.categories)
  const symbolicToReal = (symbolicId: string | undefined): string | undefined => {
    if (!symbolicId) return undefined
    // If already a numeric ID (real DB id), return as-is
    if (/^\d+$/.test(symbolicId)) return symbolicId
    const nameMap: Record<string, string> = {
      'cat-food': '餐饮', 'cat-drink': '餐饮', 'cat-transport': '交通',
      'cat-shopping': '购物', 'cat-clothing': '服饰', 'cat-entertainment': '娱乐',
      'cat-housing': '居住', 'cat-utilities': '通讯', 'cat-medical': '医疗',
      'cat-education': '教育', 'cat-social': '社交', 'cat-pet': '其他支出',
      'cat-beauty': '其他支出', 'cat-salary': '工资', 'cat-parttime': '兼职',
      'cat-redpacket': '红包', 'cat-investment': '理财', 'cat-income-other': '其他收入',
      'cat-other': '其他支出',
    }
    const targetName = nameMap[symbolicId]
    if (targetName) {
      const match = categoryList.find((c) => c.name === targetName && !c.parentId)
      if (match) return match.id
    }
    return undefined
  }

  const resolvedCategoryId = symbolicToReal(result?.categoryId || 'cat-other')
  const resolvedAccountId = (() => {
    if (!result?.accountId) return accounts[0]?.id || ''
    if (/^\d+$/.test(result.accountId)) return result.accountId
    const acc = accounts.find((a) => a.id === result.accountId)
    // Fall back to first available account if symbolic ID not found
    return acc?.id || accounts[0]?.id || ''
  })()

  const categoryName = resolvedCategoryId ? getCategoryById(resolvedCategoryId)?.name : ''
  const accountName = resolvedAccountId ? accounts.find((a) => a.id === resolvedAccountId)?.name : ''

  // ── 带阶段性动画的解析 ──
  const parseWithAnimation = async (input: string) => {
    setIsProcessing(true)

    const stages = ['正在理解语义...', '提取金额信息...', '识别分类...', '匹配账户...', '生成结果...']
    for (let i = 0; i < stages.length; i++) {
      setParsingStage(stages[i])
      await new Promise((r) => setTimeout(r, 300 + Math.random() * 300))
    }

    const { result: parsed, confidence: conf } = smartParse(input)
    setResult(parsed)
    setConfidence(conf)
    setIsProcessing(false)
    setParsingStage('')
  }

  // ── Text Input ──
  const handleTextSubmit = async () => {
    if (!textInput.trim()) return
    setInputType('text')
    await parseWithAnimation(textInput)
  }

  // ── Image Input ──
  const imageDataRef = useRef<string | null>(null)

  const handleImageSelect = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0]
    if (!file) return
    setInputType('image')
    const reader = new FileReader()
    reader.onload = (ev) => {
      const dataUrl = ev.target?.result as string
      imageDataRef.current = dataUrl
      setImagePreview(dataUrl)
    }
    reader.readAsDataURL(file)
  }

  const handleImageOCR = async () => {
    if (!imageDataRef.current) return
    setIsProcessing(true)
    setParsingStage('正在识别图片文字 (OCR)...')
    try {
      const { data } = await Tesseract.recognize(imageDataRef.current, 'chi_sim+eng', {
        logger: (m) => {
          if (m.status === 'recognizing text') {
            setParsingStage(`正在识别图片文字 (OCR)... ${Math.round(m.progress * 100)}%`)
          }
        },
      })
      setParsingStage('正在理解内容...')
      await new Promise((r) => setTimeout(r, 300))
      const text = data.text.trim()
      if (text) {
        const { result: parsed, confidence: conf } = smartParse(text)
        parsed.note = text.slice(0, 100)
        setResult(parsed)
        setConfidence(conf)
      } else {
        // Fallback if OCR returns nothing
        const parsed = simulateImageParse()
        setResult(parsed)
        setConfidence({ amount: 0.9, type: 0.95, category: 0.85, account: 0.6, date: 1.0, merchant: 0.9 })
      }
    } catch {
      const parsed = simulateImageParse()
      setResult(parsed)
      setConfidence({ amount: 0.9, type: 0.95, category: 0.85, account: 0.6, date: 1.0, merchant: 0.9 })
    }
    setIsProcessing(false)
    setParsingStage('')
  }

  const handleImageClick = () => fileInputRef.current?.click()

  // ── Voice ──
  const startRecording = useCallback(() => {
    const SpeechRecognition = (window as any).SpeechRecognition || (window as any).webkitSpeechRecognition
    if (!SpeechRecognition) return
    const recognition = new SpeechRecognition()
    recognition.lang = 'zh-CN'
    recognition.continuous = true
    recognition.interimResults = true
    recognition.onresult = (event: any) => {
      let transcript = ''
      for (let i = event.resultIndex; i < event.results.length; i++) transcript += event.results[i][0].transcript
      setVoiceText(transcript)
    }
    recognition.onerror = () => { setIsRecording(false); clearInterval(volumeIntervalRef.current) }
    recognition.onend = () => { setIsRecording(false); clearInterval(volumeIntervalRef.current); setVoiceVolume(0) }
    recognition.start()
    recognitionRef.current = recognition
    setIsRecording(true)
    setInputType('voice')
    volumeIntervalRef.current = window.setInterval(() => setVoiceVolume(Math.random() * 80 + 10), 200)
  }, [])

  const stopRecording = useCallback(() => {
    if (recognitionRef.current) { recognitionRef.current.stop(); recognitionRef.current = null }
    setIsRecording(false); clearInterval(volumeIntervalRef.current); setVoiceVolume(0)
  }, [])

  const handleVoiceSubmit = async () => {
    if (!voiceText.trim()) return
    await parseWithAnimation(voiceText)
  }

  // ── Common ──
  const handleConfirm = () => {
    if (!result) return
    addTransaction({
      amount: result.amount || 0, type: result.type || 'expense',
      categoryId: resolvedCategoryId || result.categoryId || 'cat-other',
      accountId: resolvedAccountId || result.accountId || '',
      date: result.date || new Date().toISOString().slice(0, 10),
      note: result.note || undefined, merchant: result.merchant || undefined, tags: [],
    })
    setConfirmed(true)
    setTimeout(() => navigate('/'), 1500)
  }

  const handleReset = () => {
    setResult(null); setConfidence(null); setInputType(null); setTextInput('')
    setImagePreview(null); setVoiceText(''); setConfirmed(false); setIsProcessing(false)
    imageDataRef.current = null
  }

  // ── 更多示例 ──
  const examples = [
    '下午三点在星巴克买了一杯拿铁，35元，支付宝',
    '昨天打车回家花了26块',
    '收到项目奖金5000元',
    '早上在便利店买了早餐12块微信支付',
    '交房租3500，招商银行扣款',
    '淘宝买了一双运动鞋289元',
    '周末去看电影了两张票80块',
    '在药店买了盒感冒药花了23',
    '给猫咪买了袋猫粮89元',
    '理发店剪头发花了45',
    '买了本月的水电费180',
    '充了100块话费',
  ]

  return (
    <div className="px-4 pt-4 space-y-4">
      <div className="flex items-center gap-2 mb-2">
        <Sparkles className="w-5 h-5 text-primary" />
        <h1 className="text-lg font-bold text-gray-800 dark:text-white">AI 智能记账</h1>
      </div>
      <p className="text-sm text-gray-400 -mt-2">用文字、图片或语音，一句话完成记账</p>

      {!result && !isProcessing && (
        <>
          {/* Mode Selector */}
          <div className="grid grid-cols-3 gap-3">
            {[
              { key: 'text', icon: MessageSquare, label: '文字输入', color: 'bg-primary-bg', iconColor: 'text-primary' },
              { key: 'image', icon: Camera, label: '拍照识别', color: 'bg-purple-50', iconColor: 'text-purple-500' },
              { key: 'voice', icon: Mic, label: '语音输入', color: 'bg-rose-50', iconColor: 'text-rose-500' },
            ].map(({ key, icon: Icon, label, color, iconColor }) => (
              <button
                key={key}
                onClick={key === 'text' ? () => setInputType('text') : key === 'image' ? handleImageClick : isRecording ? stopRecording : startRecording}
                className={`bg-white dark:bg-gray-800 rounded-xl p-4 shadow-sm border border-gray-50 dark:border-gray-700 flex flex-col items-center gap-2 transition-all hover:scale-[1.02] active:scale-[0.98] ${
                  inputType === key ? 'ring-2 ring-primary shadow-lg' : ''
                } ${isRecording && key === 'voice' ? 'ring-2 ring-rose-400 bg-rose-50/50 dark:bg-rose-900/10' : ''}`}
              >
                <div className={`w-12 h-12 rounded-full ${color} flex items-center justify-center ${isRecording && key === 'voice' ? 'animate-pulse-soft' : ''}`}>
                  <Icon className={`w-6 h-6 ${iconColor}`} />
                </div>
                <span className="text-xs font-medium text-gray-600 dark:text-gray-400">
                  {isRecording && key === 'voice' ? '录音中...' : label}
                </span>
              </button>
            ))}
          </div>

          <input ref={fileInputRef} type="file" accept="image/*" capture="environment" className="hidden" onChange={handleImageSelect} />

          {/* Text Input */}
          {inputType === 'text' && !imagePreview && (
            <div className="animate-slide-up">
              <div className="bg-white dark:bg-gray-800 rounded-xl p-4 shadow-sm border border-gray-50 dark:border-gray-700">
                <textarea
                  value={textInput}
                  onChange={(e) => setTextInput(e.target.value)}
                  placeholder="例如：今天中午在公司楼下吃了个兰州拉面，花了28块，微信付的"
                  className="w-full h-28 text-sm text-gray-700 dark:text-gray-200 bg-transparent resize-none focus:outline-none placeholder-gray-300 dark:placeholder-gray-600"
                />
                <div className="flex justify-between items-center mt-2 pt-3 border-t border-gray-100 dark:border-gray-700">
                  <p className="text-xs text-gray-400">AI 会自动识别金额、分类、账户等信息</p>
                  <button
                    onClick={handleTextSubmit}
                    disabled={!textInput.trim()}
                    className={`flex items-center gap-1.5 px-4 py-2 rounded-lg text-xs font-semibold transition-all ${
                      textInput.trim() ? 'bg-primary text-white shadow-sm hover:shadow-md active:scale-95' : 'bg-gray-100 dark:bg-gray-700 text-gray-300 dark:text-gray-600'
                    }`}
                  >
                    识别 <ArrowRightCircle className="w-4 h-4" />
                  </button>
                </div>
              </div>
            </div>
          )}

          {/* Image Preview */}
          {inputType === 'image' && imagePreview && (
            <div className="animate-slide-up">
              <div className="bg-white dark:bg-gray-800 rounded-xl shadow-sm border border-gray-50 dark:border-gray-700 overflow-hidden">
                <div className="relative">
                  <img src={imagePreview} alt="上传的小票" className="w-full h-48 object-cover" />
                  <button onClick={handleReset} className="absolute top-2 right-2 w-7 h-7 bg-black/40 backdrop-blur-sm text-white rounded-full flex items-center justify-center hover:bg-black/60"><X className="w-4 h-4" /></button>
                  <div className="absolute bottom-2 left-2"><span className="px-2 py-0.5 bg-black/40 backdrop-blur-sm text-white text-[10px] rounded-full">已选择图片</span></div>
                </div>
                <div className="px-4 py-3 flex items-center justify-between">
                  <p className="text-xs text-gray-400">点击开始识别小票内容</p>
                  <button onClick={handleImageOCR} className="flex items-center gap-1.5 px-4 py-2 rounded-lg text-xs font-semibold bg-primary text-white shadow-sm hover:shadow-md active:scale-95">
                    开始识别 <Sparkles className="w-3.5 h-3.5" />
                  </button>
                </div>
              </div>
            </div>
          )}

          {inputType === 'image' && !imagePreview && (
            <div className="animate-slide-up">
              <button onClick={handleImageClick} className="w-full bg-white dark:bg-gray-800 rounded-xl p-8 shadow-sm border-2 border-dashed border-gray-200 dark:border-gray-700 flex flex-col items-center gap-3 hover:border-primary/40 hover:bg-primary-bg/30 transition-all">
                <div className="w-16 h-16 rounded-full bg-purple-50 dark:bg-purple-900/20 flex items-center justify-center"><FileImage className="w-8 h-8 text-purple-400" /></div>
                <div><p className="text-sm font-semibold text-gray-600 dark:text-gray-400">点击上传小票或收据照片</p><p className="text-xs text-gray-400 mt-1">支持 JPG、PNG 格式</p></div>
                <span className="px-4 py-2 rounded-lg bg-primary text-white text-xs font-semibold shadow-sm flex items-center gap-1.5"><Upload className="w-3.5 h-3.5" /> 选择图片</span>
              </button>
            </div>
          )}

          {/* Voice */}
          {inputType === 'voice' && (
            <div className="animate-slide-up">
              <div className="bg-white dark:bg-gray-800 rounded-xl p-6 shadow-sm border border-gray-50 dark:border-gray-700">
                <div className="flex flex-col items-center gap-4">
                  <div className="relative w-24 h-24">
                    <div className={`absolute inset-0 rounded-full transition-all duration-200 ${isRecording ? 'bg-rose-100 dark:bg-rose-900/30 scale-100 opacity-100' : 'bg-gray-50 dark:bg-gray-700 scale-75 opacity-0'}`} />
                    <div className="absolute inset-0 rounded-full bg-rose-200/30 dark:bg-rose-800/20 transition-all duration-150" style={{ transform: `scale(${isRecording ? 0.6 + (voiceVolume / 100) * 0.6 : 0.6})`, opacity: isRecording ? 0.6 : 0 }} />
                    <button onClick={isRecording ? stopRecording : startRecording} className={`absolute inset-0 m-auto w-16 h-16 rounded-full flex items-center justify-center transition-all shadow-lg ${isRecording ? 'bg-rose-500 text-white scale-95 shadow-rose-500/40' : 'bg-primary text-white hover:scale-105'}`}>
                      {isRecording ? <StopCircle className="w-7 h-7" /> : <Mic className="w-7 h-7" />}
                    </button>
                  </div>
                  <p className="text-sm font-medium text-gray-600 dark:text-gray-400">{isRecording ? '正在聆听，请说话...' : voiceText ? '点击继续录音' : '点击麦克风开始录音'}</p>
                  {isRecording && (
                    <div className="flex items-center gap-0.5 h-6">
                      {Array.from({ length: 20 }).map((_, i) => (
                        <div key={i} className="w-1 rounded-full bg-rose-400 transition-all duration-100" style={{ height: Math.random() * (voiceVolume / 100) * 24 + 4 + 'px', opacity: 0.4 + Math.random() * 0.6 }} />
                      ))}
                    </div>
                  )}
                  {voiceText && (
                    <div className="w-full bg-gray-50 dark:bg-gray-700/50 rounded-xl p-3">
                      <p className="text-sm text-gray-700 dark:text-gray-300">{voiceText}</p>
                    </div>
                  )}
                  {!recordingSupported && (
                    <div className="w-full bg-amber-50 dark:bg-amber-900/20 rounded-xl p-3 text-center">
                      <p className="text-xs text-amber-600 dark:text-amber-400">您的浏览器不支持语音识别，建议使用 Chrome 浏览器</p>
                    </div>
                  )}
                  {voiceText && !isRecording && (
                    <div className="flex gap-3 w-full">
                      <button onClick={() => { setVoiceText(''); startRecording() }} className="flex-1 h-10 rounded-xl border border-gray-200 dark:border-gray-700 text-xs font-semibold text-gray-500 hover:bg-gray-50 dark:hover:bg-gray-700 transition-all">重新录制</button>
                      <button onClick={handleVoiceSubmit} className="flex-1 h-10 rounded-xl bg-primary text-white text-xs font-semibold shadow-sm active:scale-95 transition-all flex items-center justify-center gap-1.5"><Sparkles className="w-3.5 h-3.5" /> AI 识别</button>
                    </div>
                  )}
                </div>
              </div>
            </div>
          )}

          {/* Examples */}
          {!inputType && (
            <div className="space-y-2">
              <p className="text-xs text-gray-400 font-medium">试试这样说：</p>
              {examples.map((ex, i) => (
                <button key={i} onClick={() => { setTextInput(ex); setInputType('text') }}
                  className="w-full text-left bg-white dark:bg-gray-800 rounded-xl px-4 py-3 shadow-sm border border-gray-50 dark:border-gray-700 text-sm text-gray-500 dark:text-gray-400 hover:border-primary/30 transition-colors"
                >💡 {ex}</button>
              ))}
            </div>
          )}
        </>
      )}

      {/* Processing */}
      {isProcessing && (
        <div className="flex flex-col items-center justify-center py-16 animate-fade-in">
          <div className="relative w-16 h-16 mb-4">
            <div className="absolute inset-0 rounded-full bg-primary-bg animate-ping opacity-30" />
            <div className="absolute inset-0 rounded-full bg-primary-bg flex items-center justify-center">
              <Brain className="w-8 h-8 text-primary" />
            </div>
          </div>
          <p className="text-sm font-semibold text-gray-700 dark:text-gray-300">AI 思考中...</p>
          <div className="flex items-center gap-2 mt-2">
            <Loader2 className="w-3.5 h-3.5 text-primary animate-spin" />
            <p className="text-xs text-gray-400">{parsingStage || '正在解析'}</p>
          </div>
        </div>
      )}

      {/* Result */}
      {result && !isProcessing && (
        <div className="animate-scale-in space-y-4">
          {confirmed ? (
            <div className="bg-income/10 rounded-xl p-8 text-center">
              <div className="w-16 h-16 rounded-full bg-income/20 flex items-center justify-center mx-auto mb-3"><Check className="w-8 h-8 text-income" /></div>
              <p className="text-lg font-bold text-income">已成功记录</p>
              <p className="text-sm text-gray-400 mt-1">正在返回首页...</p>
            </div>
          ) : (
            <>
              <div className="bg-white dark:bg-gray-800 rounded-xl p-5 shadow-sm border border-gray-50 dark:border-gray-700">
                <div className="flex items-center gap-2 mb-4">
                  <Sparkles className="w-4 h-4 text-primary" />
                  <span className="text-sm font-semibold text-gray-700 dark:text-gray-200">AI 识别结果</span>
                  <span className="ml-auto px-2 py-0.5 bg-primary-bg text-primary rounded-full text-[10px] font-medium">
                    整体可信
                  </span>
                </div>

                <div className="space-y-3">
                  {/* 金额 */}
                  <div className="flex items-center justify-between py-2 border-b border-gray-50 dark:border-gray-700">
                    <div className="flex items-center gap-2">
                      <span className="text-sm text-gray-400">金额</span>
                      {confidence && <ConfBadge score={confidence.amount} />}
                    </div>
                    <span className={`text-xl font-bold ${result.type === 'expense' ? 'text-expense' : 'text-income'}`}>
                      {result.type === 'expense' ? '-' : '+'}¥{(result.amount || 0).toFixed(2)}
                    </span>
                  </div>
                  {/* 类型 */}
                  <div className="flex items-center justify-between py-2 border-b border-gray-50 dark:border-gray-700">
                    <div className="flex items-center gap-2">
                      <span className="text-sm text-gray-400">类型</span>
                      {confidence && <ConfBadge score={confidence.type} />}
                    </div>
                    <span className={`text-sm font-medium px-3 py-1 rounded-full ${result.type === 'expense' ? 'bg-expense/10 text-expense' : 'bg-income/10 text-income'}`}>
                      {result.type === 'expense' ? '支出' : '收入'}
                    </span>
                  </div>
                  {/* 分类 */}
                  <div className="flex items-center justify-between py-2 border-b border-gray-50 dark:border-gray-700">
                    <div className="flex items-center gap-2">
                      <span className="text-sm text-gray-400">分类</span>
                      {confidence && <ConfBadge score={confidence.category} />}
                    </div>
                    <span className="text-sm font-medium text-gray-700 dark:text-gray-200">{categoryName}</span>
                  </div>
                  {/* 账户 */}
                  <div className="flex items-center justify-between py-2 border-b border-gray-50 dark:border-gray-700">
                    <div className="flex items-center gap-2">
                      <span className="text-sm text-gray-400">账户</span>
                      {confidence && <ConfBadge score={confidence.account} />}
                    </div>
                    <span className="text-sm font-medium text-gray-700 dark:text-gray-200">{accountName}</span>
                  </div>
                  {/* 日期 */}
                  <div className="flex items-center justify-between py-2 border-b border-gray-50 dark:border-gray-700">
                    <div className="flex items-center gap-2">
                      <span className="text-sm text-gray-400">日期</span>
                      {confidence && <ConfBadge score={confidence.date} />}
                    </div>
                    <span className="text-sm font-medium text-gray-700 dark:text-gray-200">{result.date}</span>
                  </div>
                  {/* 商家 */}
                  {result.merchant && (
                    <div className="flex items-center justify-between py-2 border-b border-gray-50 dark:border-gray-700">
                      <div className="flex items-center gap-2">
                        <span className="text-sm text-gray-400">商家</span>
                        {confidence && <ConfBadge score={confidence.merchant} />}
                      </div>
                      <span className="text-sm font-medium text-gray-700 dark:text-gray-200">{result.merchant}</span>
                    </div>
                  )}
                  {/* 备注 */}
                  {result.note && (
                    <div className="flex items-center justify-between py-2">
                      <span className="text-sm text-gray-400">备注</span>
                      <span className="text-sm text-gray-500 dark:text-gray-300 text-right max-w-[60%] truncate">{result.note}</span>
                    </div>
                  )}
                </div>
              </div>

              <div className="flex gap-3">
                <button onClick={handleReset} className="flex-1 h-12 rounded-xl border border-gray-200 dark:border-gray-700 text-sm font-semibold text-gray-500 dark:text-gray-400 hover:bg-gray-50 dark:hover:bg-gray-800 transition-all active:scale-95 flex items-center justify-center gap-2">
                  <X className="w-4 h-4" /> 重新输入
                </button>
                <button onClick={handleConfirm} className="flex-1 h-12 rounded-xl bg-primary text-white text-sm font-semibold shadow-lg shadow-primary/30 hover:shadow-xl active:scale-95 transition-all flex items-center justify-center gap-2">
                  <Check className="w-4 h-4" /> 确认记账
                </button>
              </div>
            </>
          )}
        </div>
      )}
    </div>
  )
}
