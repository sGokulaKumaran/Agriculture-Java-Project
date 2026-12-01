import { Sprout } from 'lucide-react'

function App() {
  return (
    <main className="min-h-screen bg-cream flex items-center justify-center p-6">
      <section className="max-w-lg w-full rounded-2xl border border-stone-200 bg-white p-8 shadow-sm text-center">
        <div className="mx-auto mb-4 flex h-14 w-14 items-center justify-center rounded-2xl bg-brand-100 text-brand-800">
          <Sprout className="h-7 w-7" />
        </div>
        <h1 className="text-2xl font-bold text-stone-900">VayalHub</h1>
        <p className="mt-2 text-sm text-stone-600">
          Agriculture Product Selling System — Frontend foundation initialized with Vite, React, TypeScript, and Tailwind CSS.
        </p>
      </section>
    </main>
  )
}

export default App
