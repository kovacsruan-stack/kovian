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


## Implementação atual

### KOVIAN Fitness
- Navegação mobile com bottom navigation + drawer secundário.
- Safe-area e ações principais acessíveis por toque.
- Componentes de Card/Input/Modal preparados para mobile.
- Tabelas usam scroll horizontal contido quando necessário.
- PWA e identidade KOVIAN aplicadas.

### KOVIAN Finance
- Shell responsivo com sidebar desktop, drawer mobile e bottom navigation.
- Dashboard mobile-first.
- Estados vazios e cartões contextuais para Contas, Transações, Metas e KOVI AI.
- PWA metadata e configuração Vite/TypeScript.

### Regra de evolução
Toda nova tela deve ser revisada primeiro em 360px, depois 390px/430px e somente então em tablet/desktop. Nenhuma funcionalidade nova deve depender exclusivamente de hover, largura desktop ou mouse.
