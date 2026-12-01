import { Sprout } from 'lucide-react'

export function Footer() {
  return (
    <footer className="mt-auto border-t border-stone-200 bg-white">
      <div className="mx-auto flex max-w-7xl flex-col items-center justify-between gap-3 px-4 py-6 text-xs text-stone-500 sm:flex-row sm:px-6 lg:px-8">
        <div className="flex items-center gap-2 text-stone-700">
          <Sprout className="h-4 w-4 text-brand-700" />
          <span className="font-semibold">VayalHub</span>
          <span>— Direct Farm-to-Consumer Agriculture Marketplace</span>
        </div>
        <p>Spring Boot 3.4 + PostgreSQL + React (Vite) Academic Full-Stack Project</p>
      </div>
    </footer>
  )
}
