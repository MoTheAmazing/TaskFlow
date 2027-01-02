# Changelog

All notable changes to TaskFlow, newest first. Official releases only.

## 2.4 — 2027-01-02

- **Recurring tasks:** set a task to repeat daily, weekly, monthly or yearly, every 1–365 of them, from the schedule menu — or just type it, like "Gym every monday" or "Pay rent every 2 months". Completing a recurring task creates the next occurrence; undoing the completion (or unchecking it later) removes that next occurrence again, so there's only ever one live copy. Recurring tasks show a repeat chip on their card.
- **Month-end done right:** a monthly task due Jan 31 repeats Feb 28, then back to Mar 31, Apr 30, May 31; a Feb 29 yearly task returns to Feb 29 in leap years. Completing late skips ahead to the next future occurrence, keeping the same anchor day.
- **Fixes:** turning Repeat off in the composer now keeps the shown due date as a one-off instead of dropping it. Backups and auto-backup include repeat settings; older backups still import.

## 2.3 — 2027-01-02

- **Auto-backup:** pick a folder in Settings > Backup & restore and TaskFlow keeps `taskflow-backup.json` updated there automatically after task/project changes, with a Back up now button, last-backup time, and an error card if folder access is lost.
- **Project pages:** tapping a project card morphs it into the project page (and back); tasks inside a project are grouped Overdue / Coming up / Done with counts, sorted by due date, and Done can be collapsed, remembered per project.
- **Smoother motion:** gesture animations keep their velocity when you re-grab or reverse them, and the composer sheet settles based on where your flick is heading.
- **Fixes:** undoing a completion now unchecks the checkbox too, and completed tasks always open with the round checkbox.

## 2.2 — 2026-12-29

- **Local calendar:** read-only device calendar events mixed into Today and an endless Todoist-style Upcoming feed with week strip; per-calendar show/hide filters grouped by account in Settings > Calendar; long-press a day or tap + to add a task for that date; add-event opens your calendar app.
- **Backup & restore:** export all tasks/projects to a versioned JSON file, import with Merge or Replace, validated and atomic, reminders/widgets refreshed after import.
- **Widget & projects:** widget tasks tap through to edit, + to add, resizable down to 2×2; project cards get progress rings with active/done counts.
- **Corners:** back to OG normal corners (no squircle), and nested corners audited so inner radii sit concentrically inside their containers.
- **Developer options:** hidden behind a long-press on the app icon in About.
- **Fixes:** "Coming up" heading no longer squeezed by the week-range year; top margins unified across pages.

## 2.1.1 — 2026-12-28

- **Deep-link and share add:** share text from any app into TaskFlow, or open a `taskflow://add?title=…&date=tomorrow%205pm` link — the composer opens prefilled (title, date, project, priority) for you to confirm, never creating a task silently.
- **Update hardening:** downloads can be cancelled, old update APKs are cleaned out of the cache instead of piling up, automatic update checks can be turned off in About, and update checks are cached more efficiently.

## 2.1 — 2026-12-27

- **Squircle corners:** cards, dialogs, the composer sheet and segmented groups now use continuous-curvature corners, with nested radii retuned so inner elements sit concentrically inside their containers.
- **Expressive motion:** animations follow Material 3 Expressive's split — spatial springs for movement that may overshoot, critically damped effects springs for colour and opacity so they never bounce.
- **Checkbox morph:** the task checkbox morphs from a rounded square into a circle as you complete a task, playing fully before the card leaves the list.
- **Leave and return:** completing or deleting a task collapses its card out smoothly while siblings glide into place; Undo expands it back with a spring.
- **Under the hood:** 44 unit tests now run in CI on every change (notifications, date parsing, updates, momentum), and the build toolchain was updated via Dependabot (AGP, Kotlin, Compose BOM, Gradle).

## 2.0.1 — 2026-12-27

- **Floating toolbar is now the default** bottom navigation for new installs. If you explicitly picked full-width, your choice is kept exactly as it was; both styles remain one tap away in Settings > Appearance.

## 2.0 — 2026-12-27

The UI overhaul: everything since 1.12, in one release. New default colour, blur and spring motion throughout, a composer that morphs out of the + button, and a long list of polish and fixes underneath.

### A new look, blue by default

- **Tide blue is the new default theme** for new installs. If you explicitly picked Forest (green) or AMOLED, your choice is kept exactly as it was; Forest is still one tap away in Settings > Appearance.
- **Brand aligned to Tide:** launcher and shortcut icons, splash screen and first frame now share the Ocean blue (`#335C78`) family in light and dark, so there's no colour flash on startup. The app's name reads **TaskFlow** everywhere — launcher, top bar, About and widget.
- **Design tokens:** every theme (Tide, Forest, AMOLED; light and dark) now has a complete tonal colour ladder, so cards, segments and containers sit on solid, deliberate colours instead of translucent tints over grey.
- **Pastel project identity:** each project gets a stable pastel colour hashed from its name, shown on its icon in Projects and Search and on task-card category chips — the same project wears the same colour everywhere, across launches.
- **Google Sans Flex** (rounded) is the app font, with a System font option in Appearance; rounded icons, unified empty states and direction-aware screen transitions complete the identity pass.
- **Segmented Settings:** settings pages are rebuilt as segmented groups with a retuned shape scale (12/16/20/24/32dp corners), matching the rest of the app.
- Search field is now a filled, borderless pill with a primary-coloured focus ring.

### Blur and motion

- **Native progressive blur:** content melts under the floating bottom nav and the composer scrim, softens under the top bar and status strip, and blurs behind dialogs, composer dropdowns and the search strip. An Appearance toggle and your system's reduced-motion setting gate all of it, with a plain scrim fallback on older Android versions.
- **The + button morphs into the composer** — tap it and the sheet grows out of the button, flush with the keyboard; closing reverses it, keyboard leaving with the sheet.
- **Sliding nav pill:** one spring-sliding pill behind the selected tab (both nav styles), with a gentle icon pop. The grey pressed ripple is gone; presses are motion-only, a soft dip.
- **Motion tokens:** animations across the app share one spring vocabulary, so everything moves with the same feel.
- **Dialogs all match:** every dialog — date and time pickers included — uses the same segmented style with blur behind it. The date picker was the last stock dialog; it now sits on the same segment as the rest.

### Composer and tasks

- **Composer, rebuilt around an icon toolbar** beside Add task, replacing the old pill row: segmented menus, quick-pick dates, and your draft is kept if you dismiss and reopen. The schedule/project/priority controls no longer jump around when toggled.
- **Momentum card expands in place** on Today, breaking down what's left, and recolours to match your theme.
- **"On the horizon"** can show all upcoming tasks, not just the first few, with Show all / Show less.
- **Delete is undoable:** deleting a task shows an undo toast (themed to match, sitting just above the + button), same as completing one.
- **Bigger touch targets:** task checkbox, edit button, project add/delete and reminder lead pills are all proper 48dp targets.
- **Launcher shortcuts:** long-press the app icon for New task, Search and Today.
- **Widget picker preview:** the Today home-screen widget now shows a real preview (Tide blue, light and dark) in the widget picker instead of a blank tile.

### Notifications, fixed and branded

- **Reminders actually arrive:** date-only tasks no longer have their morning reminders silently cancelled when the app updates, reminders use exact alarms when permitted (with a warning when they can't), notification channels are created eagerly and health-checked, and everything re-arms on launch and time changes.
- **Permission warning:** if notifications are switched off for TaskFlow, Settings > Notifications now says so at the top, with a button to fix it.
- **Brand icon and colour:** reminders and daily briefs carry the TaskFlow check in Ocean blue instead of the generic grey bell.
- **Daily briefs are capped:** the expanded brief lists at most five task titles (one line each) plus a "+N more" line, instead of a wall of text.
- **Brief time picker respects your 24-hour setting**, dial and label alike.

### Updates and About

- **In-app updates:** Settings > About can check for updates, with a once-daily automatic check. Official releases only by default; What's New notes, download progress and SHA-256 verification before install. A default-off Preview builds toggle for testers also offers the newest preview build.
- The update screen is calmer: notes sit behind a What's new button, and reinstall/test options only appear with Developer options on.
- **About page scrolls**, and settings subtitles wrap instead of truncating at large font sizes.
- **Accessibility:** bottom-nav items announce as tabs with selected state (labels read once, not twice), reminder lead pills announce as radio options, and the composer's "Add a note" row is a full-height target.
- **Licence:** TaskFlow is now GPL-3.0 (copies received under the earlier MIT licence stay MIT for their recipients).

### Under the hood

- Toolchain jump: Compose BOM 2026.11.01 / Material 3 1.5, Kotlin 2.2.10, AGP 9.3.1, compileSdk 37.1, Room 2.8.5. Your tasks carry over as before; builds remain signed with the same key and install over 1.12.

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
