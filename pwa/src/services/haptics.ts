export type HapticType =
  | 'tap'
  | 'selection'
  | 'toggle'
  | 'confirm'
  | 'success'
  | 'warning'
  | 'reject';

const PATTERNS: Record<HapticType, number | number[]> = {
  tap: 10,
  selection: 6,
  toggle: 14,
  confirm: 16,
  success: [14, 38, 24],
  warning: [22, 34, 16],
  reject: [26, 34, 26],
};

function canVibrate(): boolean {
  return (
    typeof navigator !== 'undefined' &&
    typeof navigator.vibrate === 'function'
  );
}

/**
 * Hardware haptic feedback engine for PWA using the Web Vibration API.
 * Gracefully no-ops on browsers without vibration hardware (e.g., desktop / iOS Safari).
 */
export function triggerHaptic(type: HapticType): void {
  if (!canVibrate()) return;
  try {
    navigator.vibrate(PATTERNS[type]);
  } catch {
    // Ignore blocked/unsupported vibration calls (e.g., before user gesture)
  }
}

export const haptics = {
  tap: () => triggerHaptic('tap'),
  selection: () => triggerHaptic('selection'),
  toggle: () => triggerHaptic('toggle'),
  confirm: () => triggerHaptic('confirm'),
  success: () => triggerHaptic('success'),
  warning: () => triggerHaptic('warning'),
  reject: () => triggerHaptic('reject'),
};
