import { motion } from 'motion/react'
import type { ReactNode } from 'react'
import { cn } from '../lib/format'

/** Every page enters with a soft rise + un-blur, and leaves the same way. */
export function Page({ children, className }: { children: ReactNode; className?: string }) {
  return (
    <motion.main
      initial={{ opacity: 0, y: 16, filter: 'blur(8px)' }}
      animate={{ opacity: 1, y: 0, filter: 'blur(0px)' }}
      exit={{ opacity: 0, y: -10, filter: 'blur(6px)' }}
      transition={{ duration: 0.45, ease: [0.22, 1, 0.36, 1] }}
      className={cn('mx-auto w-full max-w-6xl px-4 pb-32 sm:px-6', className)}
    >
      {children}
    </motion.main>
  )
}
