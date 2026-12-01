import { Sprout } from 'lucide-react'
import { useState } from 'react'

interface ProductImageProps {
  src?: string | null
  alt: string
  className?: string
}

function ProductImageContent({ src, alt, className }: { src?: string | null; alt: string; className: string }) {
  const [errored, setErrored] = useState(false)

  if (!src || errored) {
    return (
      <div className={`flex flex-col items-center justify-center bg-brand-50 text-brand-700 ${className}`}>
        <Sprout className="h-10 w-10 opacity-60" />
        <span className="mt-1.5 text-xs font-medium opacity-75">VayalHub Fresh</span>
      </div>
    )
  }

  return <img src={src} alt={alt} onError={() => setErrored(true)} className={`object-cover ${className}`} />
}

export function ProductImage({ src, alt, className = 'h-48 w-full' }: ProductImageProps) {
  return <ProductImageContent key={src ?? 'empty'} src={src} alt={alt} className={className} />
}
