import { motion } from "framer-motion";

/**
 * Subtle animated ink-wash watercolor backdrop layered over warm rice paper.
 * Uses GPU-composited transforms only and honors prefers-reduced-motion via MotionConfig.
 */
export function AmbientInkBackdrop() {
  return (
    <div
      aria-hidden="true"
      className="pointer-events-none fixed inset-0 -z-10 overflow-hidden"
    >
      {/* Subtle rice-paper dot grain */}
      <div className="paper-grain absolute inset-0 opacity-60" />

      {/* Cinnabar seal wash — top left */}
      <motion.div
        className="absolute -left-24 -top-28 h-[28rem] w-[28rem] rounded-full blur-3xl"
        style={{
          background:
            "radial-gradient(circle, rgba(194, 65, 45, 0.13) 0%, rgba(194, 65, 45, 0.04) 48%, transparent 72%)",
        }}
        animate={{
          x: [0, 28, -12, 0],
          y: [0, 18, 32, 0],
          scale: [1, 1.07, 0.97, 1],
        }}
        transition={{
          duration: 24,
          repeat: Infinity,
          ease: "easeInOut",
        }}
      />

      {/* Imperial jade wash — top right */}
      <motion.div
        className="absolute -right-20 top-12 h-[26rem] w-[26rem] rounded-full blur-3xl"
        style={{
          background:
            "radial-gradient(circle, rgba(31, 110, 92, 0.12) 0%, rgba(31, 110, 92, 0.035) 52%, transparent 74%)",
        }}
        animate={{
          x: [0, -32, 16, 0],
          y: [0, 26, -14, 0],
          scale: [1, 0.95, 1.06, 1],
        }}
        transition={{
          duration: 28,
          repeat: Infinity,
          ease: "easeInOut",
        }}
      />

      {/* Deep slate ink mist — bottom center */}
      <motion.div
        className="absolute -bottom-32 left-1/3 h-[30rem] w-[34rem] rounded-full blur-3xl"
        style={{
          background:
            "radial-gradient(circle, rgba(54, 75, 99, 0.09) 0%, rgba(27, 33, 39, 0.03) 50%, transparent 74%)",
        }}
        animate={{
          x: [0, 36, -24, 0],
          y: [0, -20, 10, 0],
        }}
        transition={{
          duration: 32,
          repeat: Infinity,
          ease: "easeInOut",
        }}
      />
    </div>
  );
}
