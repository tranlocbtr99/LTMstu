/**
 * Clean warm rice-paper / Sumi Night subtle grain canvas (no abstract color blobs).
 */
export function AmbientInkBackdrop() {
  return (
    <div
      aria-hidden="true"
      className="paper-grain pointer-events-none fixed inset-0 -z-10 opacity-45"
    />
  );
}
