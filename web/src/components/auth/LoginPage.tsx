import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Sparkles, Wallet, Smartphone, Mail, User, Lock, Eye, EyeOff, ArrowRight, ShieldCheck } from 'lucide-react'
import { useAuthStore } from '../../stores/useAuthStore'

type AuthMode = 'login' | 'register'

export default function LoginPage() {
  const navigate = useNavigate()
  const { login, register } = useAuthStore()

  const [mode, setMode] = useState<AuthMode>('login')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [nickname, setNickname] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [isLoading, setIsLoading] = useState(false)
  const [error, setError] = useState('')

  const handleSubmit = async () => {
    setError('')
    if (!email.trim()) { setError('请输入邮箱'); return }
    if (!password.trim()) { setError('请输入密码'); return }
    if (mode === 'register' && !nickname.trim()) { setError('请输入昵称'); return }

    setIsLoading(true)
    try {
      if (mode === 'login') {
        await login(email, password)
      } else {
        await register(email, password, nickname)
      }
      setIsLoading(false)
      navigate('/', { replace: true })
    } catch (e: any) {
      setError(e?.message || '请求失败，请检查网络')
      setIsLoading(false)
    }
  }

  const switchMode = () => {
    setMode(mode === 'login' ? 'register' : 'login')
    setError('')
  }

  return (
    <div className="min-h-screen bg-gradient-to-br from-pink-50 via-white to-pink-50 dark:from-gray-950 dark:via-gray-900 dark:to-gray-950 flex flex-col">
      {/* Top Branding */}
      <div className="flex-1 flex flex-col justify-center px-6 max-w-sm mx-auto w-full">
        {/* Logo */}
        <div className="text-center mb-8 animate-fade-in">
          <div className="inline-flex items-center justify-center w-20 h-20 rounded-2xl bg-gradient-to-br from-primary to-primary-dark shadow-lg shadow-primary/30 mb-4">
            <Wallet className="w-10 h-10 text-white" />
          </div>
          <h1 className="text-2xl font-bold text-gray-800 dark:text-white">又一笔记账</h1>
          <p className="text-sm text-gray-400 mt-1">记录每一笔，心中有数</p>
        </div>

        {/* Auth Card */}
        <div className="bg-white dark:bg-gray-800 rounded-2xl shadow-xl shadow-gray-200/50 dark:shadow-black/20 p-6 animate-slide-up border border-gray-50 dark:border-gray-700">
          {/* Mode Tabs */}
          <div className="flex bg-gray-100 dark:bg-gray-700 rounded-xl p-1 mb-6">
            <button
              onClick={() => setMode('login')}
              className={`flex-1 py-2 text-sm font-semibold rounded-lg transition-all ${
                mode === 'login'
                  ? 'bg-white dark:bg-gray-600 text-gray-800 dark:text-white shadow-sm'
                  : 'text-gray-400 dark:text-gray-500'
              }`}
            >
              登录
            </button>
            <button
              onClick={() => setMode('register')}
              className={`flex-1 py-2 text-sm font-semibold rounded-lg transition-all ${
                mode === 'register'
                  ? 'bg-white dark:bg-gray-600 text-gray-800 dark:text-white shadow-sm'
                  : 'text-gray-400 dark:text-gray-500'
              }`}
            >
              注册
            </button>
          </div>

          {/* Form */}
          <div className="space-y-4">
            {mode === 'register' && (
              <div className="relative">
                <User className="absolute left-3 top-1/2 -translate-y-1/2 w-5 h-5 text-gray-300 dark:text-gray-500" />
                <input
                  type="text"
                  value={nickname}
                  onChange={(e) => setNickname(e.target.value)}
                  placeholder="昵称"
                  className="w-full h-12 pl-10 pr-4 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary/50 placeholder-gray-400 transition-all"
                />
              </div>
            )}

            <div className="relative">
              <Mail className="absolute left-3 top-1/2 -translate-y-1/2 w-5 h-5 text-gray-300 dark:text-gray-500" />
              <input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="邮箱"
                className="w-full h-12 pl-10 pr-4 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary/50 placeholder-gray-400 transition-all"
              />
            </div>

            <div className="relative">
              <Lock className="absolute left-3 top-1/2 -translate-y-1/2 w-5 h-5 text-gray-300 dark:text-gray-500" />
              <input
                type={showPassword ? 'text' : 'password'}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="密码"
                className="w-full h-12 pl-10 pr-10 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary/50 placeholder-gray-400 transition-all"
              />
              <button
                onClick={() => setShowPassword(!showPassword)}
                className="absolute right-3 top-1/2 -translate-y-1/2 text-gray-300 hover:text-gray-500 dark:hover:text-gray-300"
              >
                {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
              </button>
            </div>

            {/* Error Message */}
            {error && (
              <p className="text-xs text-expense bg-expense/5 rounded-lg px-3 py-2 animate-fade-in">{error}</p>
            )}

            {/* Submit Button */}
            <button
              onClick={handleSubmit}
              disabled={isLoading}
              className="w-full h-12 rounded-xl bg-gradient-to-r from-primary to-primary-dark text-white text-sm font-semibold shadow-lg shadow-primary/30 hover:shadow-xl active:scale-[0.98] transition-all flex items-center justify-center gap-2 disabled:opacity-60 disabled:active:scale-100"
            >
              {isLoading ? (
                <div className="w-5 h-5 border-2 border-white/30 border-t-white rounded-full animate-spin" />
              ) : (
                <>
                  {mode === 'login' ? '登录' : '注册并登录'}
                  <ArrowRight className="w-4 h-4" />
                </>
              )}
            </button>

            {/* Quick Login Hint */}
            <p className="text-center text-xs text-gray-400">
              注册后自动登录，使用邮箱作为账号
            </p>
          </div>
        </div>

        {/* Features */}
        <div className="grid grid-cols-3 gap-3 mt-6 animate-fade-in">
          {[
            { icon: Sparkles, text: 'AI 智能记账', color: 'text-primary' },
            { icon: Wallet, text: '多账户管理', color: 'text-income' },
            { icon: ShieldCheck, text: '本地加密', color: 'text-purple-500' },
          ].map((item) => (
            <div key={item.text} className="bg-white/60 dark:bg-gray-800/40 rounded-xl p-3 text-center backdrop-blur-sm">
              <item.icon className={`w-5 h-5 ${item.color} mx-auto mb-1`} />
              <p className="text-[10px] text-gray-400">{item.text}</p>
            </div>
          ))}
        </div>
      </div>

      {/* Footer */}
      <div className="pb-6 text-center">
        <p className="text-[10px] text-gray-300 dark:text-gray-600">
          使用即表示同意《用户协议》和《隐私政策》
        </p>
      </div>
    </div>
  )
}
