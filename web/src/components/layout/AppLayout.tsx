import { Outlet } from 'react-router-dom'
import TabBar from './TabBar'

export default function AppLayout() {
  return (
    <div className="max-w-lg mx-auto min-h-screen bg-gray-50 dark:bg-gray-950 relative">
      <main className="pb-20">
        <Outlet />
      </main>
      <TabBar />
    </div>
  )
}
