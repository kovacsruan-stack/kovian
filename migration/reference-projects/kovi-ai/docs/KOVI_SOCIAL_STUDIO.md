# KOVI Social Studio

## Permanent product requirement

KOVI must include an optional Social Studio / Social Media Manager capable of planning, creating, scheduling, publishing, monitoring and analyzing social content for KOVIAN, client companies and client projects.

## Core modules

### Social Accounts
- connect social networks through the Integration Center
- account/workspace/project ownership
- permission and role management
- connection health
- token/secret references
- revoke and reconnect

### Content Planner
- content calendar
- campaigns
- themes
- objectives
- target audience
- channels
- publication windows
- recurring content
- approval workflow

### AI Content Studio
Generate and adapt:
- captions
- posts
- carousels
- short-video scripts
- reels scripts
- stories
- hooks
- CTAs
- hashtags/keywords
- titles
- descriptions
- content series
- campaign concepts
- content briefs

The system should preserve brand voice, audience, terminology and approved claims per workspace/project.

### Creative Studio
Connect approved creative integrations for:
- image generation/editing
- video generation/editing
- thumbnails
- social templates
- resize/crop
- subtitles
- visual variations
- brand assets

### Publishing
- draft
- internal review
- client approval
- scheduled
- published
- failed
- retry
- cancelled

Publishing must use explicit account grants and platform APIs. No credential values enter model context.

### Inbox / Community
Where supported by platform APIs:
- comments
- mentions
- direct messages
- moderation queues
- sentiment/priority signals
- response suggestions
- escalation
- team assignment

AI-generated responses must remain reviewable and configurable; high-impact or sensitive replies may require human approval.

### Analytics
Track where APIs permit:
- reach
- impressions
- engagement
- views
- clicks
- follower growth
- saves/shares
- response time
- campaign performance
- content performance
- conversion events when an approved analytics integration exists

### Social Intelligence
KOVI should identify:
- recurring high-performing topics
- content gaps
- audience questions
- campaign patterns
- posting consistency
- creative fatigue
- opportunities for new content

It should produce recommendations with evidence rather than opaque rankings.

### Multi-brand / multi-client
One KOVI installation must support multiple organizations, brands and client projects without mixing:
- accounts
- audiences
- assets
- brand guidelines
- analytics
- credentials
- content
- approvals

### Brand Kit
Per brand:
- logo
- colors
- typography
- tone
- vocabulary
- forbidden terms
- preferred CTAs
- visual rules
- audience
- positioning
- approved claims
- content pillars

### Campaign Engine
Campaign -> brief -> strategy -> content batch -> creative -> approval -> schedule -> publish -> measure -> optimize.

### Automation
Examples:
- generate weekly content plan
- prepare monthly calendar
- repurpose a long-form asset
- transform a video into multiple posts
- notify team about failed publishing
- create a performance report
- suggest next content based on measured results

Automation must remain project/account scoped and auditable.

## Commercial model

Social Studio should be usable:
- by KOVIAN itself
- by KOVIAN Fitness
- by future KOVIAN products
- by agencies
- by individual businesses
- as a feature inside client software built by KOVI

## Integration targets

Provider selection remains configurable through the KOVI Integration Center. The architecture must support multiple social networks without hard-coding one provider into the core.

## Governance

Publishing, account changes, paid promotion and other consequential actions must respect capability grants, platform permissions, project isolation, approval policies and audit evidence.

## Strategic relationship

Social Studio is a first-class KOVI capability and should share:
- Integration Center
- Project Engine
- Creative Studio
- Voice
- Memory governance
- Analytics
- Cost intelligence
- Agent orchestration
- Evidence/audit
- Client Portal

This document is a permanent product requirement and must not be lost when implementation work moves between chats.
