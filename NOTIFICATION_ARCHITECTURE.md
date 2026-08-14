# Notification Architecture

StudentOS-AI notifications are stored in `app_notifications` and served through `/api/notifications`. The implementation uses efficient polling rather than fake WebSockets, so alerts survive reloads, server restarts, and missed browser sessions.

## Core Components

- `Notification`: durable row with user, type, title, message, priority, entity reference, read state, action URL, and optional expiry.
- `NotificationService`: central writer and reader. It checks preferences, deduplicates recent duplicate events, enforces ownership on read/delete, and handles admin broadcasts.
- `NotificationPreferenceService`: per-user notification preferences.
- `NotificationController`: student API for listing, unread counts, read state, deletion, and preferences.
- `AdminNotificationController`: admin broadcast API.
- `EventNotificationService`: domain bridge that turns real backend events into central notifications.
- `PlacementNotificationService`: compatibility layer for old placement screens; it now mirrors placement alerts into the central notification feed.

## Polling Contract

The dashboard uses:

- `GET /api/notifications/unread-count`
- `GET /api/notifications?unreadOnly=false&page=0&size=5`

The notification center uses:

- `GET /api/notifications?unreadOnly={true|false}&page=0&size=50`
- `PATCH /api/notifications/{id}/read`
- `PATCH /api/notifications/read-all`
- `DELETE /api/notifications/{id}`

Dashboard polling runs every 60 seconds and updates the unread badge plus recent alert list. This avoids long-lived socket state while keeping alerts fresh enough for the current app.

## Deduplication

`NotificationService.send` suppresses duplicates inside a 5-minute window for the same:

- user
- notification type
- entity type
- entity id

Including `entityType` prevents distinct events on the same entity from being collapsed. For example, `APPLICATION_STATUS_SHORTLISTED` and `APPLICATION_STATUS_INTERVIEW` can both notify for the same application id.

## User-Facing Event Sources

Central notifications are emitted for:

- classroom topic completion
- roadmap milestone completion
- coding attempts and solves
- resume analysis completion
- achievement unlocks
- mock interview completion
- placement and opportunity application events
- admin broadcasts

## Reliability Notes

Notifications are created inside the same transactional service path as the domain state change. If a duplicate call repeats the same state transition, domain idempotency prevents repeated alerts, and notification dedupe catches rapid retries.
