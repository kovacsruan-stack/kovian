# KOVIAN UI/UX System

## Product direction

KOVIAN products use a shared visual language while keeping domain-specific identity.

Principles:
- Mobile-first.
- Touch targets >= 44px.
- Safe-area aware navigation.
- One primary action per screen.
- Dense information becomes cards/lists on small screens.
- Tables scroll horizontally instead of breaking layout.
- Bottom navigation for frequent mobile destinations.
- Drawer navigation for secondary destinations.
- Sticky action areas where forms require frequent saving.
- Consistent loading, empty, error and success states.
- Dark-first visual foundation with high contrast.
- Accessibility and keyboard navigation remain required on desktop.

## Mobile shell

Recommended structure:

Header
↓
Page content
↓
Sticky bottom navigation
↓
Safe-area inset

Secondary navigation:
Header menu → full-height drawer → grouped navigation.

## Shared components

Button, IconButton, Input, Select, Card, StatCard, ListItem, EmptyState, LoadingState, ErrorState, Modal/Sheet, Drawer, Tabs, Toast, Badge, Progress, DataTable, BottomNavigation, PageHeader.

## Domain patterns

Finance:
- balance hero
- income/expense cards
- upcoming bills
- financial alerts
- KOVI insight card

Fitness:
- today's workout
- attendance
- student cards
- quick actions
- workout player
- progress cards

Business:
- KPI cards
- pipeline
- tasks
- activity feed
- customer cards

## Quality gates

Every new screen must be reviewed at:
- 360px
- 390px
- 430px
- 768px
- 1024px
- desktop wide

Verify:
- no horizontal page overflow
- primary action reachable
- readable typography
- tap targets
- keyboard focus
- safe areas
- loading/error/empty states
- accessible labels
