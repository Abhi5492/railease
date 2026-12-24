import { motion, type HTMLMotionProps } from 'motion/react'
import { cn } from '../lib/format'

type Variant = 'primary' | 'ghost' | 'outline'

const styles: Record<Variant, string> = {
  primary:
    'relative overflow-hidden bg-gradient-to-b from-signal to-signal-deep text-ink font-semibold shadow-[0_10px_40px_-10px] shadow-signal/70 ' +
    'before:absolute before:inset-0 before:-translate-x-full before:bg-gradient-to-r before:from-transparent before:via-white/40 before:to-transparent ' +
    'hover:before:translate-x-full before:transition-transform before:duration-700',
  ghost: 'text-fg hover:bg-panel-hi',
  outline: 'border border-line-hi text-fg hover:bg-panel',
}

/** Springy button. The primary variant has a light sweep on hover. */
export function Button({ variant = 'primary', className, children, ...rest }: HTMLMotionProps<'button'> & { variant?: Variant }) {
  return (
    <motion.button
      whileHover={{ y: -1 }}
      whileTap={{ scale: 0.96 }}
      transition={{ type: 'spring', stiffness: 500, damping: 30 }}
      className={cn(
        'inline-flex items-center justify-center gap-2 rounded-2xl px-5 py-3 text-sm transition-colors disabled:cursor-not-allowed disabled:opacity-50',
        styles[variant],
        className,
      )}
      {...rest}
    >
      {children}
    </motion.button>
  )
}
