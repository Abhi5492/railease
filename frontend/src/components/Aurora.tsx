import { motion } from 'motion/react'

/**
 * Slow-moving blurred colour fields behind every page: the "night sky over the
 * tracks". Pure decoration, so it's aria-hidden and pointer-events: none.
 */
export function Aurora() {
  return (
    <div aria-hidden className="pointer-events-none fixed inset-0 -z-10 overflow-hidden">
      <div className="absolute inset-0 bg-ink" />
      <motion.div
        className="absolute -top-40 left-[-10%] h-[38rem] w-[38rem] rounded-full bg-signal/20 blur-[120px]"
        animate={{ x: [0, 120, -40, 0], y: [0, 60, 120, 0] }}
        transition={{ duration: 28, repeat: Infinity, ease: 'easeInOut' }}
      />
      <motion.div
        className="absolute top-20 right-[-15%] h-[34rem] w-[34rem] rounded-full bg-violet/25 blur-[130px]"
        animate={{ x: [0, -100, 30, 0], y: [0, 100, -30, 0] }}
        transition={{ duration: 32, repeat: Infinity, ease: 'easeInOut' }}
      />
      <motion.div
        className="absolute bottom-[-20%] left-1/3 h-[30rem] w-[30rem] rounded-full bg-rail/15 blur-[120px]"
        animate={{ x: [0, 80, -80, 0], y: [0, -60, 0, 0] }}
        transition={{ duration: 36, repeat: Infinity, ease: 'easeInOut' }}
      />
      <div className="grid-bg absolute inset-0" />
    </div>
  )
}
