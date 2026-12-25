# Changelog

All notable changes to TaskFlow, newest first. Official releases only.

## 1.10 — 2026-12-26

- **First properly signed build.** Every build (previews and official releases) is now signed with the same key, so new versions install over old ones without uninstalling and your tasks stay put.
- One-time note: builds up to 1.9 were debug-signed, so installing 1.10 over them requires one last uninstall (which clears local tasks). After that, updates install in place.

## 1.9 — 2026-12-25

- Settings restructured into sub-pages: Appearance, Notifications and About, with the app's page animation and a top bar that shows the current page.
- New **Task reminders** toggle in Settings > Notifications, independent of Daily briefs. Turning it off cancels scheduled reminders; turning it on reschedules them.
- Dark mode toggle added to Appearance (always on with AMOLED black).
- Backup & restore row hidden until backup/export exists.
