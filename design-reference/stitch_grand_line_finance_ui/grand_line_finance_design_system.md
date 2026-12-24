---
name: "Grand Line Finance — Cozy Nature Journal"
description: "Warm, hand-painted Ghibli-inspired countryside journal design system in light mode with milk cream paper surfaces, sage greens, and pastel watercolor accents."
---

## Overview

Grand Line Finance (PaisaTrack) is a calm, comforting personal finance Android app styled like a cozy illustrated countryside journal. Warm milk-cream and ivory paper surfaces (`#F5F0DF`, `#FFF9ED`) replace dark tech themes, paired with sage and leaf greens, soft sky blue, sunshine yellow, and muted terracotta for natural, stress-free financial clarity.

## Colors

The palette is strictly light-mode and nature-inspired:

- **Paper Surfaces:** Milk Cream (`#F5F0DF`) canvas, Warm Ivory (`#FFF9ED`) cards, and Old Paper (`#E2D1A8`) borders and recessed panels.
- **Ink & Botanicals:** Warm Brown (`#594A3A`) for readable primary text, Deep Woodland (`#455B49`) for primary actions and active states, Forest Moss (`#6E9778`) and Leaf Green (`#7FA383`) for income and growth, and Sage Green (`#A8BFA0`) for soft botanical accents.
- **Natural Financial & Category Hues:** Soft Leaf Green (`#7FA383` / `#3E6B48` text) for income, Muted Terracotta (`#D77C66` / `#8C3B2B` text) for expenses, Sunshine Yellow (`#F2CF78`) for savings, Sky Blue (`#B9DCE5`) for travel/neutral items, Soft Peach (`#DDA58D`) for food, Dusty Pink (`#E5A9B4`) for shopping, and Soft Lavender (`#C5B8DC`) for entertainment.

```yaml
colors:
  milk-cream: "#F5F0DF"
  warm-ivory: "#FFF9ED"
  old-paper: "#E2D1A8"
  warm-brown: "#594A3A"
  warm-brown-muted: "#7A6A58"
  sage-green: "#A8BFA0"
  leaf-green: "#7FA383"
  forest-moss: "#6E9778"
  deep-woodland: "#455B49"
  sky-blue: "#B9DCE5"
  sunshine-yellow: "#F2CF78"
  soft-peach: "#DDA58D"
  terracotta: "#D77C66"
  terracotta-ink: "#8C3B2B"
  leaf-ink: "#375E3F"
  surface: "#F5F0DF"
  surface-container-low: "#EFE7D1"
  surface-container: "#FFF9ED"
  surface-container-high: "#E2D1A8"
  on-surface: "#594A3A"
  on-surface-variant: "#6F5F4E"
  primary: "#455B49"
  on-primary: "#FFF9ED"
  primary-container: "#DCE6D5"
  on-primary-container: "#2F4132"
  secondary: "#6E9778"
  on-secondary: "#282726"
  secondary-container: "#E3EDE0"
  on-secondary-container: "#375E3F"
  error: "#8C3B2B"
  on-error: "#FFF9ED"
  error-container: "#F7DFD8"
  on-error-container: "#6B291C"
  warning: "#8A6216"
  on-warning: "#FFF9ED"
  warning-container: "#FBF0CF"
  on-warning-container: "#594A3A"
  cat-food: "#DDA58D"
  cat-food-bg: "#F8EAE3"
  cat-shopping: "#E5A9B4"
  cat-shopping-bg: "#F9ECEF"
  cat-travel: "#B9DCE5"
  cat-travel-bg: "#E9F4F7"
  cat-bills: "#A8BFA0"
  cat-bills-bg: "#EAF1E7"
  cat-entertainment: "#C5B8DC"
  cat-entertainment-bg: "#F1EEF7"
  cat-others: "#F2CF78"
  cat-others-bg: "#FCF4DC"
  outline: "#CBB88D"
  outline-variant: "#E2D1A8"
```

## Typography

Rounded, friendly, and unhurried: **Quicksand** gives headings a soft, hand-lettered warmth, **Nunito** provides effortless legibility for daily journal entries and navigation, and **DM Mono** keeps currency figures cleanly aligned with `tabular-nums`.

```yaml
typography:
  display-lg:
    fontFamily: "Quicksand"
    fontSize: 36px
    fontWeight: 700
    lineHeight: 42px
    letterSpacing: -0.3px
  display-lg-mobile:
    fontFamily: "Quicksand"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.2px
  headline-lg:
    fontFamily: "Quicksand"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.2px
  headline-lg-mobile:
    fontFamily: "Quicksand"
    fontSize: 24px
    fontWeight: 700
    lineHeight: 30px
    letterSpacing: -0.1px
  headline-md:
    fontFamily: "Quicksand"
    fontSize: 20px
    fontWeight: 700
    lineHeight: 26px
    letterSpacing: 0px
  title-lg:
    fontFamily: "Nunito"
    fontSize: 18px
    fontWeight: 700
    lineHeight: 24px
    letterSpacing: 0px
  title-md:
    fontFamily: "Nunito"
    fontSize: 16px
    fontWeight: 700
    lineHeight: 22px
    letterSpacing: 0px
  title-sm:
    fontFamily: "Nunito"
    fontSize: 14px
    fontWeight: 700
    lineHeight: 20px
    letterSpacing: 0.1px
  body-lg:
    fontFamily: "Nunito"
    fontSize: 16px
    fontWeight: 500
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Nunito"
    fontSize: 14px
    fontWeight: 500
    lineHeight: 20px
    letterSpacing: 0.1px
  body-sm:
    fontFamily: "Nunito"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.1px
  label-lg:
    fontFamily: "Nunito"
    fontSize: 14px
    fontWeight: 700
    lineHeight: 20px
    letterSpacing: 0.2px
  label-md:
    fontFamily: "Nunito"
    fontSize: 12px
    fontWeight: 700
    lineHeight: 16px
    letterSpacing: 0.25px
  label-sm:
    fontFamily: "Nunito"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 14px
    letterSpacing: 0.2px
  mono-lg:
    fontFamily: "DM Mono"
    fontSize: 28px
    fontWeight: 500
    lineHeight: 34px
    letterSpacing: -0.5px
  mono-md:
    fontFamily: "DM Mono"
    fontSize: 15px
    fontWeight: 500
    lineHeight: 20px
    letterSpacing: 0px
  mono-sm:
    fontFamily: "DM Mono"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

Mobile-first single-column fluid grid (`390px` Android viewport) built on an 8px base rhythm with 16px horizontal page margins and generous 16px–20px vertical breathing room. All interactive touch targets maintain a minimum 48px height, and fixed bottom navigation (`68px` height) is cleared with matching bottom content padding.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 24px
  page-margin: 16px
```

## Elevation & Depth

Cards feel like warm ivory notebook pages resting on milk-cream paper (`#FFF9ED` on `#F5F0DF`), separated by soft `1px` Old Paper (`#E2D1A8`) borders and gentle warm shadows. Avoid dark backgrounds, sharp contrast, glassmorphism, and glossy or neon effects.

## Shapes

Soft, welcoming Material 3 geometry with `16px` (`lg`) and `20px` (`xl`) rounded cards, `12px` (`md`) inputs and buttons, and `full` pill chips and avatars.

```yaml
rounded:
  sm: 8px
  DEFAULT: 12px
  md: 14px
  lg: 18px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Gentle, unhurried transitions: tap feedback settles in `140ms`, while cards and sheets ease smoothly over `240ms`.

```yaml
motion:
  state-change:
    duration: 140ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 240ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 160ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Tone of voice:** Warm, gentle, reassuring, and personal—like writing in a peaceful countryside journal.
- **Capitalisation:** Sentence case for greetings, insights, and descriptions; title case for screen titles ("My Little Money Garden", "Daily Journal", "My Journey", "My Little Garden") and navigation tabs.
- **Currency & Numbers:** Indian Rupee (`₹`) with Indian comma grouping (`₹24,850.00`) and `tabular-nums` alignment.
- **Do's and Don'ts:**
  - Do use warm cream/ivory paper surfaces, sage greens, and soft watercolor countryside illustrations.
  - Do keep financial figures highly legible in warm brown (`#594A3A`), leaf green ink (`#375E3F`), and muted terracotta ink (`#8C3B2B`).
  - Don't use dark navy/black backgrounds, neon colors, cyberpunk glows, or harsh gradients.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Input Field** → `@components/input-field.html` — `input-field-text`, `input-field-icon`
- **List** → `@components/list.html` — `list-single`, `list-two-line`, `list-leading-icon`, `list-trailing-action`, `list-interactive`, `list-interactive-2`
