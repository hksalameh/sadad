---
name: "سداد (Sadad) — Design System"
description: "Material 3 Arabic RTL design system for Sadad, a personal debt and installment management Android app in Jordanian Dinar (د.أ) with emerald accents and warm neutral surfaces."
---

## Overview

**سداد (Sadad)** is a native Android personal debt and installment management experience built for Jetpack Compose and Material 3. The interface conveys financial clarity, calm control, and trust through warm neutral paper surfaces, deep emerald green accents, and disciplined Arabic RTL typography.

- **Audience:** Individuals in Jordan managing personal loans, vehicle or home installments, and family/peer commitments in Jordanian Dinar (`د.أ`).
- **Style:** Material 3 tonal surface layering with flat, shadowless matte cards, capsule pill status chips, and clear visual hierarchy.
- **Directionality:** Strict right-to-left (`dir="rtl"`) layout with `lang="ar"`.

## Colors

The palette pairs an **Emerald Green** primary (`#006144` light / `#7BD9AF` dark) with **Warm Neutral** paper surfaces (`#FCF9F4` light / `#131411` dark). Surface-container tiers establish depth without drop shadows. Functional status colors (`success`, `warning`, `error`) are reserved strictly for payment states (paid, due soon, overdue).

```yaml
colors:
  emerald-brand: "#0D7C59"
  success: "#0D7C59"
  warning: "#B45309"
  light:
    primary: "#006144"
    on-primary: "#FFFFFF"
    primary-container: "#0D7C59"
    on-primary-container: "#FFFFFF"
    secondary: "#446555"
    on-secondary: "#FFFFFF"
    secondary-container: "#D4FAE4"
    on-secondary-container: "#153628"
    tertiary: "#8B3C37"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#FFDAD6"
    on-tertiary-container: "#5C1816"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#FCF9F4"
    on-background: "#1C1C19"
    surface: "#FCF9F4"
    surface-dim: "#DCDAD5"
    surface-bright: "#FCF9F4"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F6F3EE"
    surface-container: "#F0EDE9"
    surface-container-high: "#EBE8E3"
    surface-container-highest: "#E5E2DD"
    on-surface: "#1C1C19"
    surface-variant: "#D9E5DD"
    on-surface-variant: "#3E4943"
    outline: "#6E7A73"
    outline-variant: "#BDC9C1"
    inverse-surface: "#31302D"
    inverse-on-surface: "#F3F0EB"
    inverse-primary: "#7BD9AF"
  dark:
    primary: "#7BD9AF"
    on-primary: "#003826"
    primary-container: "#0D7C59"
    on-primary-container: "#E2FFF0"
    secondary: "#AACFBB"
    on-secondary: "#153628"
    secondary-container: "#2C4D3E"
    on-secondary-container: "#D4FAE4"
    tertiary: "#FFB3AD"
    on-tertiary: "#5C1816"
    tertiary-container: "#792E2A"
    on-tertiary-container: "#FFDAD6"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#131411"
    on-background: "#E5E2DD"
    surface: "#131411"
    surface-dim: "#131411"
    surface-bright: "#3A3936"
    surface-container-lowest: "#0E0E0C"
    surface-container-low: "#1C1C19"
    surface-container: "#20201D"
    surface-container-high: "#2A2A27"
    surface-container-highest: "#353532"
    on-surface: "#E5E2DD"
    surface-variant: "#3E4943"
    on-surface-variant: "#BDC9C1"
    outline: "#88938C"
    outline-variant: "#3E4943"
    inverse-surface: "#E5E2DD"
    inverse-on-surface: "#31302D"
    inverse-primary: "#006C4C"
```

## Typography

**IBM Plex Sans Arabic** anchors all Arabic headings, financial figures, and body copy with crisp geometric proportions and clean diacritic spacing. All currency amounts in Jordanian Dinar (`د.أ`) and percentages use `tabular-nums` so columns and metric cards align cleanly.

```yaml
typography:
  display-lg:
    fontFamily: "IBM Plex Sans Arabic"
    fontSize: 40px
    fontWeight: 700
    lineHeight: 48px
    letterSpacing: 0px
  display-lg-mobile:
    fontFamily: "IBM Plex Sans Arabic"
    fontSize: 30px
    fontWeight: 700
    lineHeight: 38px
    letterSpacing: 0px
  headline-lg:
    fontFamily: "IBM Plex Sans Arabic"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 36px
    letterSpacing: 0px
  headline-md:
    fontFamily: "IBM Plex Sans Arabic"
    fontSize: 22px
    fontWeight: 700
    lineHeight: 30px
    letterSpacing: 0px
  headline-sm:
    fontFamily: "IBM Plex Sans Arabic"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 26px
    letterSpacing: 0px
  title-lg:
    fontFamily: "IBM Plex Sans Arabic"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 26px
    letterSpacing: 0px
  title-md:
    fontFamily: "IBM Plex Sans Arabic"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: 0px
  title-sm:
    fontFamily: "IBM Plex Sans Arabic"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0px
  body-lg:
    fontFamily: "IBM Plex Sans Arabic"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "IBM Plex Sans Arabic"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 22px
    letterSpacing: 0px
  body-sm:
    fontFamily: "IBM Plex Sans Arabic"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 18px
    letterSpacing: 0px
  label-lg:
    fontFamily: "IBM Plex Sans Arabic"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0px
  label-md:
    fontFamily: "IBM Plex Sans Arabic"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0px
  label-sm:
    fontFamily: "IBM Plex Sans Arabic"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

The mobile layout (`390px` Android viewport) uses a fluid single-column grid with `16px` horizontal page margins and a strict `4px` / `8px` spacing rhythm. Cards are separated by `12px`–`16px` gaps, and bottom content clears the docked Material 3 navigation bar and floating action button.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 28px
  page-margin: 16px
```

## Elevation & Depth

Hierarchy is expressed through **Material 3 tonal surface layering** rather than heavy drop shadows:
- Base canvas sits on `surface`.
- Standard dashboard cards and installment rows sit on `surface-container-lowest` (light) or `surface-container-low` (dark) with a subtle `1px` `outline-variant` border at low opacity where separation helps.
- Hero summary card uses `primary-container` (`#0D7C59`) with crisp white text in light mode and rich emerald tonal contrast in dark mode.
- No backdrop blur (`backdrop-blur`) or glassmorphism is used.

## Shapes

Material 3 rounded geometry balances approachable warmth with structured precision. Cards use `20px`–`24px` corners, interactive buttons and extended FABs use `16px`–`full` pill radii, and progress bars use `full` capsule tracks.

```yaml
rounded:
  sm: 8px
  DEFAULT: 12px
  md: 16px
  lg: 20px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Motion follows Material 3 emphasized easing for surface transitions and brisk state feedback on interactive controls, respecting `prefers-reduced-motion`.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 250ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 150ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Tone:** Calm, respectful, and clear Modern Standard Arabic suitable for personal finance (`إجمالي الالتزامات`, `المبلغ المسدد`, `الرصيد المتبقي`, `الأقساط القادمة`).
- **Action Labels:** Direct verb-noun phrases (`إضافة دفعة`, `عرض الكل`, `تسديد الآن`).
- **Currency & Numbers:** Always format Jordanian Dinar with `د.أ` after the number (`12,450.00 د.أ`) using Western Arabic numerals (`0-9`) with `tabular-nums` for instant financial scanning.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Badge** → `@components/badge.html` — `badge-numeric`, `badge-dot`
- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
