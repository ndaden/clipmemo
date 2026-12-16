# Design System Master File — ClipMemo (Jetpack Compose Material 3)

> **LOGIC:** Global Source of Truth for ClipMemo's Adaptive Light + Dark Editorial Productivity UI.
> Generated & verified with `ui-ux-pro-max` (`--stack jetpack-compose`, Minimalism & Swiss Editorial Productivity, Variance 3/10).

---

**Project:** ClipMemo
**Platform:** Android (Kotlin + Jetpack Compose + Material 3)
**Style:** Clean Editorial & Modern Productivity (`Light supported | Dark supported`)

---

## 1. Semantic Color Tokens (`ClipMemoTheme.colors` + `MaterialTheme.colorScheme`)

All UI surfaces, borders, text, and accents MUST consume semantic theme tokens rather than hardcoded per-screen dark hex constants. Every text token maintains `>= 4.5:1` WCAG AA contrast against its paired surface in both Light and Dark mode.

### Light Mode (Editorial Paper & Indigo/Teal)
| Semantic Token | Hex | Contrast / Role |
|----------------|-----|-----------------|
| `background` | `#F8FAFC` | Alabaster paper app canvas |
| `surface` | `#FFFFFF` | Primary card, sheet, and dialog surface |
| `surfaceElevated` | `#F1F5F9` | Subtle input, chip, and pill container |
| `border` | `#E2E8F0` | Crisp 1dp hairline card/divider border |
| `borderStrong` | `#CBD5E1` | Emphasized control & outline border |
| `textPrimary` | `#0F172A` | Editorial ink primary text (`17.8:1` on surface) |
| `textSecondary` | `#475569` | Body & summary text (`7.58:1` on surface) |
| `textTertiary` | `#64748B` | Captions & metadata (`4.76:1` on surface) |
| `primary` | `#4F46E5` | Filled primary CTA background (`6.83:1` with `#FFFFFF`) |
| `primaryText` | `#4338CA` | Primary accent text & active icon tint (`8.57:1`) |
| `primarySoft` | `#EEF2FF` | Soft indigo active selection fill |
| `accent` | `#0F766E` | Editorial teal secondary accent (`5.36:1`) |
| `accentSoft` | `#F0FDFA` | Soft teal badge & quantity fill |
| `success` / `successText` | `#059669` / `#047857` | Progress & checked state (`5.42:1`) |
| `warningText` | `#B45309` | Prep/cook & tips accent (`5.02:1`) |
| `danger` / `dangerText` | `#DC2626` / `#B91C1C` | Destructive actions (`4.83:1+`) |

### Dark Mode (Deep Slate Obsidian & Luminous Accents)
| Semantic Token | Hex | Contrast / Role |
|----------------|-----|-----------------|
| `background` | `#0A0B0E` | Deep obsidian OLED-friendly canvas |
| `surface` | `#14161D` | Primary card, sheet, and dialog surface |
| `surfaceElevated` | `#1C1F2B` | Elevated input, chip, and pill container |
| `border` | `#252A3A` | Visible dark hairline border |
| `borderStrong` | `#384057` | Interactive control border |
| `textPrimary` | `#F8FAFC` | Crisp primary text (`16.6:1` on surface) |
| `textSecondary` | `#CBD5E1` | Body & summary text (`12.1:1` on surface) |
| `textTertiary` | `#94A3B8` | Captions & metadata (`6.2:1` on surface) |
| `primary` | `#4F46E5` | Filled primary CTA background (`6.83:1` with `#FFFFFF`) |
| `primaryText` | `#A5B4FC` | Luminous indigo text & active icon tint (`9.8:1`) |
| `primarySoft` | `#1E2243` | Soft indigo active selection fill |
| `accent` | `#2DD4BF` | Luminous teal accent (`10.4:1`) |
| `accentSoft` | `#112E2E` | Soft teal badge & quantity fill |
| `success` / `successText` | `#10B981` / `#34D399` | Progress & checked state (`9.9:1`) |
| `warningText` | `#FBBF24` | Prep/cook & tips accent (`11.2:1`) |
| `danger` / `dangerText` | `#EF4444` / `#FCA5A5` | Destructive actions (`8.9:1`) |

---

## 2. Typography & Spacing Rhythm

- **Font Family:** Clean geometric/humanist `FontFamily.SansSerif` via `MaterialTheme.typography`.
- **Editorial Hierarchy:**
  - `headlineLarge`: `28.sp` Bold (`-0.5.sp` tracking) — Screen / Hands-Free hero text
  - `headlineMedium`: `23.sp` Bold (`-0.35.sp` tracking, `30.sp` line height) — Note detail title
  - `titleLarge`: `18.sp` Bold (`-0.2.sp` tracking, `24.sp` line height) — Section headers & top bars
  - `titleMedium`: `16.sp` SemiBold (`22.sp` line height) — Card titles & dialog titles
  - `bodyLarge`: `15.sp` Normal (`23.sp` line height) — Primary reading copy & steps
  - `bodyMedium`: `14.sp` Normal (`21.sp` line height) — Card summaries & checklists
  - `labelLarge`: `13.sp` SemiBold (`18.sp` line height) — Buttons & filter chips
  - `labelMedium`: `12.sp` SemiBold (`16.sp` line height) — Metadata badges & tags
- **Spacing System:** Strict `4dp / 8dp` rhythm (`4.dp`, `8.dp`, `12.dp`, `16.dp`, `20.dp`, `24.dp`, `32.dp`).
- **Readable Measure:** Constrain content columns to `widthIn(max = 680.dp)` so tablets and landscape phones never stretch text edge-to-edge.

---

## 3. Jetpack Compose UX & Accessibility Rules (`ui-ux-pro-max`)

1. **No Emojis as Structural Icons:** Use Material vector icons (`Icons.Outlined.*` / `Icons.Filled.*`) for category badges, location counts, personal-note indicators, folder/collection actions, and navigation. Pair color with icon + label so color is never the sole indicator.
2. **Android Touch Targets >= 48dp:** Every interactive icon button, favorite toggle, portion stepper, delete action, and filter chip must expose at least `48.dp` interactive target area with `>= 8.dp` spacing between adjacent controls.
3. **Clear Press Feedback:** All clickable cards, checklist items, steps, and buttons must show crisp Material 3 ripple feedback without layout-shifting transforms.
4. **Safe-Area Compliance:** Respect `statusBarsPadding()`, `navigationBarsPadding()`, and `imePadding()`, with bottom list insets clearing floating navigation and sticky timer/ad bars.
