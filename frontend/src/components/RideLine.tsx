import { motion } from 'motion/react'

const PATH = 'M 0 120 C 160 120 220 40 400 40 S 640 140 820 110 S 1060 30 1200 60'

/**
 * Decorative hero track: the line draws itself, stations pop in, and a glowing
 * "train" rides along it forever (CSS offset-path).
 */
export function RideLine() {
  return (
    <div aria-hidden className="relative h-40 w-full overflow-hidden">
      <svg viewBox="0 0 1200 160" preserveAspectRatio="none" className="absolute inset-0 h-full w-full">
        <defs>
          <linearGradient id="track" x1="0" x2="1">
            <stop offset="0" stopColor="#ffb547" stopOpacity="0" />
            <stop offset="0.2" stopColor="#ffb547" stopOpacity="0.9" />
            <stop offset="0.8" stopColor="#45e3c8" stopOpacity="0.9" />
            <stop offset="1" stopColor="#45e3c8" stopOpacity="0" />
          </linearGradient>
        </defs>
        <motion.path
          d={PATH}
          fill="none"
          stroke="url(#track)"
          strokeWidth="2"
          strokeDasharray="1 0"
          initial={{ pathLength: 0 }}
          animate={{ pathLength: 1 }}
          transition={{ duration: 2.2, ease: [0.65, 0, 0.35, 1] }}
        />
        <path d={PATH} fill="none" stroke="rgba(255,255,255,0.06)" strokeWidth="10" strokeDasharray="2 14" />
        {[
          [400, 40],
          [820, 110],
        ].map(([cx, cy], i) => (
          <motion.circle
            key={i}
            cx={cx}
            cy={cy}
            r="6"
            fill="#060912"
            stroke="#e9edf5"
            strokeWidth="2.5"
            initial={{ scale: 0 }}
            animate={{ scale: 1 }}
            transition={{ delay: 1 + i * 0.5, type: 'spring', stiffness: 400, damping: 15 }}
          />
        ))}
      </svg>
      <div
        className="absolute left-0 top-0 h-3 w-14 rounded-full bg-gradient-to-r from-transparent via-signal to-white shadow-[0_0_30px_6px] shadow-signal/70 animate-ride"
        style={{ offsetPath: `path('${PATH}')`, offsetRotate: 'auto' }}
      />
    </div>
  )
}
