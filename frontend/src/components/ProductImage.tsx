import { Sprout } from 'lucide-react'
import { useState } from 'react'
import { BACKEND_ORIGIN } from '../api/client'

interface ProductImageProps {
  src?: string | null
  alt: string
  className?: string
}

function resolveImageSrc(src?: string | null): string | undefined {
  if (!src) return undefined
  if (src.startsWith('/uploads/')) {
    return `${BACKEND_ORIGIN}${src}`
  }
  return src
}

function ProductImageContent({ src, alt, className }: { src?: string | null; alt: string; className: string }) {
  const [errored, setErrored] = useState(false)
  const resolvedSrc = resolveImageSrc(src)

  if (!resolvedSrc || errored) {
    return (
      <div className={`flex flex-col items-center justify-center bg-brand-50 text-brand-700 ${className}`}>
        <Sprout className="h-10 w-10 opacity-60" />
        <span className="mt-1.5 text-xs font-medium opacity-75">VayalHub Fresh</span>
      </div>
    )
  }

  return <img src={resolvedSrc} alt={alt} onError={() => setErrored(true)} className={`object-cover ${className}`} />
}

export function ProductImage({ src, alt, className = 'h-48 w-full' }: ProductImageProps) {
  return <ProductImageContent key={src ?? 'empty'} src={src} alt={alt} className={className} />
}
