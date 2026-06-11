import { useLocation, useNavigate } from 'react-router-dom'
import { LayoutDashboard, PlusCircle, BarChart3, Bot, User } from 'lucide-react'

const tabs = [
  { id: 'home', label: '首页', icon: LayoutDashboard, path: '/' },
  { id: 'record', label: '记账', icon: PlusCircle, path: '/record' },
  { id: 'reports', label: '报表', icon: BarChart3, path: '/reports' },
  { id: 'ai', label: 'AI', icon: Bot, path: '/ai' },
  { id: 'profile', label: '我的', icon: User, path: '/profile' },
]

export default function TabBar() {
  const location = useLocation()
  const navigate = useNavigate()

  return (
    <nav className="fixed bottom-0 left-0 right-0 z-50 bg-white/90 dark:bg-gray-900/90 backdrop-blur-lg border-t border-gray-100 dark:border-gray-800 safe-area-bottom">
      <div className="max-w-lg mx-auto flex items-center justify-around h-16">
        {tabs.map((tab) => {
          const isActive = location.pathname === tab.path
          const Icon = tab.icon
          return (
            <button
              key={tab.id}
              onClick={() => navigate(tab.path)}
              className={`flex flex-col items-center justify-center gap-0.5 w-16 h-full transition-all relative
                ${isActive ? 'text-primary' : 'text-gray-400 dark:text-gray-500'}`}
            >
              <div className={`p-1 rounded-xl transition-all ${isActive ? 'bg-primary-bg -translate-y-0.5' : ''}`}>
                <Icon className={`w-6 h-6 transition-all ${isActive ? 'stroke-[2.5]' : 'stroke-[1.5]'}`} />
              </div>
              <span className={`text-[10px] font-medium transition-all ${isActive ? 'opacity-100' : 'opacity-70'}`}>
                {tab.label}
              </span>
            </button>
          )
        })}
      </div>
    </nav>
  )
}
