# EventHive — Design System

## Visual direction

Use a **modern academic college portal** style: clean, familiar, readable and practical. It should look like a well-designed student project, not a luxury brand, AI landing page or enterprise SaaS dashboard.

## Colour palette

| Purpose | Colour |
|---|---|
| Main navy | `#243B64` |
| Dark text | `#263238` |
| Body text | `#4B5563` |
| White surface | `#FFFFFF` |
| Page background | `#F4F6F8` |
| Borders | `#E2E6EA` |
| Blue accent | `#3B82A0` |
| Success | `#23845B` |
| Warning | `#B7791F` |
| Error | `#B42318` |

Use colour consistently. Do not add a new accent colour to every page.

## Typography

Prefer a readable system font stack such as:

```css
font-family: Arial, Helvetica, sans-serif;
```

A locally available system font is preferred. Avoid loading several decorative Google Fonts. Use normal font weights and sensible sizes. Body text should generally be around 14–16px; page headings should be clear but not oversized.

## Layout

- Use a centered content container with a sensible maximum width.
- Keep consistent page padding and spacing.
- Use simple rows, columns, cards and tables.
- Admin and organizer dashboards may use a fixed or collapsible left sidebar on desktop, with a simple responsive menu on mobile.
- Public pages should use a conventional top navigation bar.
- Forms should have visible labels, helpful validation messages and clear submit buttons.

## Components

- Buttons: one primary style, one secondary style and a clear destructive style for delete/cancel.
- Cards: white background, light border, modest radius and subtle or no shadow.
- Tables: clear header row, readable spacing, empty state and responsive overflow handling.
- Status labels: Pending, Approved, Rejected, Open, Full, Paid, Unpaid and Checked In should be visually distinct and consistent.
- Alerts: simple success, warning and error messages; do not rely on colour alone.
- Icons: use a small consistent icon set or simple inline SVG where it improves clarity. No emoji icons.

## Avoid

- Large gradient backgrounds, glassmorphism and glowing borders.
- Floating decorative blobs and unnecessary animated shapes.
- Huge marketing headlines and generic AI copy.
- Excessive rounded pills and oversized cards.
- Random fonts, colours, shadows or spacing on each page.
- Emoji characters used as interface icons.

## CSS approach

Use a small set of CSS variables for colours, spacing, borders and shadows. Reuse existing styles where possible. Do not add Tailwind, Bootstrap or another CSS framework solely for a redesign. If Bootstrap is already used throughout the current app, keep it consistent rather than mixing design systems.
