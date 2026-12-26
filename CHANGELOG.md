# Changelog

All notable changes to TaskFlow, newest first. Official releases only.

## 1.12 — 2026-12-26

- **Search, reworked.** The always-visible search bar is gone; tap the search icon in the top bar (now left of the theme and settings icons) to open a dedicated blank search page with the keyboard ready.
- Results are grouped under **Projects** and **Tasks** headings with a divider between them. Projects — including empty ones — appear as tappable cards that open the project page.
- Search covers every task, not just the current tab, matching title, description and project name. Active tasks come before completed ones.
- Back exits search, clears the query and returns to where you were; nothing stays filtered afterwards.

## 1.11 — 2026-12-26

- **Brief times are yours to set.** Morning and afternoon daily briefs can be scheduled for any time in Settings > Notifications (defaults stay 7:00 am and 4:00 pm).
- **Reminder lead time.** Choose when task reminders fire: at due time, 30 minutes, 1 hour or 1 day before, plus the existing two-days-before heads-up.
- **Haptics toggle** in Settings > Appearance, on by default.
- Notifications settings rebuilt as grouped cards with section separators, and every Settings page now uses the same top spacing.
- Full-width toolbar preview icon redrawn as a mini nav bar; AMOLED no longer shrinks the Dark mode card or shifts the page, and the Dark mode switch greys out on AMOLED.
- Task-completed undo toast shortened from 10 seconds to 4.

## 1.10 — 2026-12-26

- **First properly signed build.** Every build (previews and official releases) is now signed with the same key, so new versions install over old ones without uninstalling and your tasks stay put.
- One-time note: builds up to 1.9 were debug-signed, so installing 1.10 over them requires one last uninstall (which clears local tasks). After that, updates install in place.

## 1.9 — 2026-12-25

- Settings restructured into sub-pages: Appearance, Notifications and About, with the app's page animation and a top bar that shows the current page.
- New **Task reminders** toggle in Settings > Notifications, independent of Daily briefs. Turning it off cancels scheduled reminders; turning it on reschedules them.
- Dark mode toggle added to Appearance (always on with AMOLED black).
- Backup & restore row hidden until backup/export exists.
