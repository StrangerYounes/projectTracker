# Project Tracker — Development Plan

## 1. Project Overview

Project Tracker is a lightweight Android application for tracking expenses
associated with multiple independent projects.

The primary use case is personal project expense tracking.

Examples of projects could include:

- House renovation
- Car repair
- Travel
- Wedding
- Office setup
- Client project
- Any other personal project where expenses need to be tracked

The application must not be designed around a single project.

Users must be able to create and manage multiple independent projects.

The application is local-first.

All project and expense data is stored locally on the Android device.

There is no backend, account system, authentication, or cloud dependency
for the core application.

The application should feel like a polished, simple consumer Android app,
not an accounting system, ERP, or administrative dashboard.

---

# 2. Product Principles

The following principles should guide all implementation decisions.

## Simple

The user should be able to understand the application without a tutorial.

## Fast

Adding an expense should require as few steps as reasonably possible.

## Fluid

The UI should feel responsive and natural on a phone.

Avoid unnecessary loading states, navigation, dialogs, and confirmation
steps.

## Lightweight

The application should have a small footprint and minimal dependencies.

Do not introduce infrastructure that is not necessary.

## Local-first

The application must work without an internet connection.

Core functionality must never depend on a network connection.

## Flexible

Although the first use case may involve one particular project, the
architecture must support multiple projects from the beginning.

## Editable

Users should be able to correct their data.

Expenses, dates, amounts, categories, subcategories, icons, icon colors,
and notes should not become permanently fixed after creation.

## Extensible

Future features such as statistics should be possible without redesigning
the database or rewriting the application.

---

# 3. Technology

Use modern Android development technologies.

Required:

- Kotlin
- Jetpack Compose
- Material 3
- AndroidX
- Room for local persistence
- Navigation Compose
- ViewModels
- Unidirectional/state-driven UI architecture

The application should use a sensible MVVM-style architecture.

Do not over-engineer the application.

Avoid introducing large architectural frameworks or dependencies unless
there is a clear reason.

---

# 4. Architecture

Use a simple separation between:

- UI
- ViewModels/state
- Domain/application logic
- Repository/data access
- Local database

A conceptual structure:

    UI
      ↓
    ViewModel
      ↓
    Repository
      ↓
    Room / SQLite

The architecture should support future features without requiring major
rewrites.

Do not create abstractions purely for the sake of abstraction.

Prefer readable, maintainable Kotlin code.

---

# 5. Data Model

The application will eventually contain at least these concepts:

- Project
- Expense
- Category
- Subcategory

Additional supporting entities may be introduced if necessary.

## Data conventions (decided)
- All entity IDs are UUID strings.
- Money is stored as Long minor units; decimal places come from the project's currency.
- Expense date is a date-only value (epoch day); createdAt/updatedAt are epoch millis UTC.
- Project deletion cascades to its expenses. Categories/subcategories are archived, not hard-deleted.
- Room: exportSchema = true, explicit migrations, no destructive fallback. Use KSP.
- Schema changes are additive only (new nullable columns, columns with defaults, or new tables), so
  existing rows never need rewriting. Current schema: v5.
- Inserts use ABORT plus explicit @Upsert. Never REPLACE on `projects`: SQLite implements
  REPLACE as delete + insert, which would cascade-delete the project's expenses.

## Project

A project represents an independent collection of expenses.

A project should contain information such as:

- Unique ID
- Name
- Optional description
- Currency
- Creation timestamp
- Last modified timestamp

Projects must be independently manageable.

## Expense

An expense belongs to exactly one project.

An expense should contain:

- Unique ID
- Project ID
- Amount
- Expense date
- Category ID
- Optional subcategory ID
- Optional note
- Creation timestamp
- Last modified timestamp

The date of the expense must be independent from the date on which the
expense was entered.

For example, a user may enter an expense on September 24 but set the
expense date to September 20.

Both concepts must remain distinct.

## Category

A category represents a broad type of expense.

A category should contain:

- Unique ID
- Name
- Icon identifier
- Icon color
- Creation timestamp
- Last modified timestamp

Categories must be stored as data rather than hard-coded into the UI.

## Subcategory

A subcategory belongs to a category.

It should contain:

- Unique ID
- Category ID
- Name
- Icon identifier
- Icon color
- Creation timestamp
- Last modified timestamp

A subcategory is optional for an expense.

An expense can have a category without having a subcategory.

---

# 6. Money Handling

Money must not be stored using floating-point types such as Double.

Use an exact representation suitable for monetary values.

The implementation should avoid floating-point rounding problems.

Each project should have a currency.

The initial implementation may primarily target common currencies such as
USD, but the architecture must not assume that every project uses the same
currency.

Currency conversion is NOT part of the initial application.

Expenses within a project are assumed to use that project's currency.

---

# 7. Project Management

Users must be able to:

- Create a project
- View projects
- Open a project
- Edit a project
- Delete a project

## Empty application

If there are no projects, show a simple empty state encouraging the user
to create the first project.

Example:

    Project Tracker

    No projects yet

    + Create Project

## One project

If the user has exactly one project, opening the application should
preferably open that project directly.

This avoids unnecessary navigation for the common single-project use case.

## Multiple projects

If multiple projects exist, show a project selection/list screen.

The project list should show enough information to distinguish projects,
including at least the project name and useful spending information when
appropriate.

---

# 8. Project Screen

The project screen is the primary screen of the application.

It should prioritize expenses.

The user should be able to quickly see:

- Project name
- Total spent
- Expense list
- Expense dates
- Categories
- Amounts

There should be an obvious action for adding a new expense.

The expense list should use efficient lazy rendering so the UI remains
responsive with many expenses.

Expenses should normally be grouped or visually organized by date where
appropriate.

The exact visual design can be refined during implementation.

---

# 9. Expense Creation

Adding an expense should be fast and simple.

An expense should support:

### Required

- Amount
- Date
- Category

### Optional

- Subcategory
- Note

The amount should receive strong visual emphasis.

The UI should use an appropriate numeric keyboard/input experience.

The default date should normally be the current date, while allowing the
user to change it.

The user must be able to save the expense quickly without navigating
through unnecessary screens.

---

# 10. Expense Editing

Every important expense property must be editable.

Users must be able to modify:

- Amount
- Expense date
- Category
- Subcategory
- Note

Category and subcategory appearance must also be editable through their
respective management interfaces.

Users must be able to delete expenses.

Deletion should use an appropriate confirmation mechanism when there is a
meaningful risk of accidental deletion.

---

# 11. Categories

Categories must be user-configurable.

The initial application may provide a set of default categories to make
the application immediately useful.

Possible defaults include:

- Materials
- Tools
- Labor
- Transportation
- Accommodation
- Food
- Utilities
- Equipment
- Services
- Other

These are examples, not permanent categories.

Users must eventually be able to:

- Create categories
- Rename categories
- Delete categories
- Change category icons
- Change category icon colors

The application must not assume these example categories will always exist.

---

# 12. Subcategories

Categories may contain subcategories.

Example:

    Materials
      - Cement
      - Wood
      - Metal
      - Paint

or:

    Transportation
      - Fuel
      - Taxi
      - Delivery

Subcategories are optional.

Users must be able to:

- Create subcategories
- Rename subcategories
- Delete subcategories
- Change their icons
- Change their icon colors

The exact behavior when deleting a category or subcategory must be
designed carefully so existing expenses are not silently corrupted.

Existing expense history must remain understandable.

---

# 13. Icons

Use Google Material Symbols / Material Icons as the initial icon source.

Reference:

https://fonts.google.com/icons

Material icon resources:

https://github.com/google/material-design-icons

The application should store an icon identifier/name rather than storing
individual image files for every category.

The icon selector should eventually allow users to browse/select available
icons.

A search/filter mechanism may be added if necessary.

The initial implementation should avoid unnecessarily building a huge
custom icon browser before it is needed.

---

# 14. Icon Colors

Categories and subcategories should support a configurable icon color.

The initial implementation can provide a predefined palette of sensible
colors.

A fully custom color picker is optional and can be introduced later if it
provides meaningful value.

The color should be stored as data rather than hard-coded.

The UI should maintain good contrast and readability in both light and
dark themes.

---

# 15. Expense Notes

Every expense should support an optional free-form note.

Examples:

    Cement for foundation

    Taxi from Beirut to Tripoli

    Paid contractor for electrical work

Notes should not be required.

The application should not impose an artificial character limit unless
there is a technical reason.

---

# 16. Backup and Restore

Because the application is local-first, backup and restore are important.

Users must eventually be able to export their data to a file and restore
it later.

The preferred initial format is JSON.

The backup format should include a format version.

Example conceptual structure:

    {
      "formatVersion": 1,
      "projects": [],
      "categories": [],
      "subcategories": [],
      "expenses": []
    }

The exact schema should be defined during implementation.

## Export

Eventually support:

- Export one project
- Export all projects

## Import

Eventually support importing a project or backup file.

Imported data must be validated before it is written to the database.

The application should not corrupt existing data because of an invalid or
incompatible backup.

The first implementation may import a project as a new project instead of
attempting complicated merge logic.

Advanced merge/conflict handling is a future feature.

---

# 17. Offline / Local Behavior

The application must remain fully functional without internet access.

Do not make network requests for:

- Adding expenses
- Viewing projects
- Viewing expenses
- Editing data
- Categories
- Statistics
- Backup/restore

No online account is required.

---

# 18. Themes

Support:

- Light mode
- Dark mode
- System default

System default should be the normal initial preference.

The UI must be designed so that dark mode is not an afterthought.

Avoid hard-coded colors that look correct only in light mode.

Use Material 3 theming appropriately.

---

# 19. Navigation Philosophy

Keep navigation simple.

The application should not have a large number of permanent navigation
destinations.

The main project experience should focus on expenses.

A future project may have:

    Expenses
    Statistics

Additional settings and management functionality can be reached through
appropriate menus or screens.

Do not create a large bottom navigation bar simply to expose every feature.

---

# 20. Statistics

Statistics are an important future feature, but they are NOT part of the
initial MVP.

The database and architecture should make them easy to add later.

Future statistics may include:

## Summary

- Total spent
- Number of transactions
- Average expense
- Largest expense

## Spending by category

For example:

    Materials       $2,100
    Labor             $900
    Transportation    $500
    Tools             $430

Potentially visualized with a pie/donut chart.

## Spending over time

Show spending by:

- Day
- Week
- Month
- Year

A future chart may show how spending changes over time.

## Filtering

Potential future filters:

- Date range
- Category
- Subcategory

Statistics should be calculated from transaction data rather than
maintaining redundant manually-updated totals.

---

# 21. Features Explicitly Deferred

The following features are intentionally NOT part of the MVP.

Do not implement them unless a later phase explicitly requests them.

- Scheduled transactions
- Recurring transactions
- Cloud synchronization
- User accounts
- Authentication
- Multi-user projects
- Project sharing
- Notifications
- Receipt OCR
- Receipt image storage
- PDF reports
- Advanced budgeting
- Income tracking
- Debt tracking
- Currency conversion
- Automatic exchange rates
- AI categorization
- Home screen widgets
- Wear OS
- iOS application
- Web application
- Online backend

These may be considered in the future.

---

# 22. UX Guidelines

The application should feel like a modern personal utility.

Avoid an administrative/accounting appearance.

Prefer:

- Clear typography
- Large readable amounts
- Simple cards/list items where appropriate
- Meaningful icons
- Subtle use of color
- Comfortable touch targets
- Clear empty states
- Minimal dialogs
- Fast interactions
- Appropriate animations

Avoid:

- Dense tables
- Excessive borders
- Unnecessary form fields
- Excessive buttons
- Complex dashboards
- Desktop-style layouts
- Unnecessary confirmation dialogs
- Long multi-step workflows

The user should be able to record an expense in seconds.

---

# 23. Performance

The application should remain responsive with a large number of expenses.

Use appropriate Compose lazy components for lists.

Use database queries efficiently.

Avoid loading the entire database into memory when it is unnecessary.

Do not introduce premature optimization.

The expected application size is small, but the architecture should not
assume that a project will only contain a few dozen expenses.

---

# 24. Error Handling

Errors should be understandable to a normal user.

Avoid exposing raw exceptions or technical database errors.

Examples of situations requiring handling:

- Invalid amount
- Missing required fields
- Invalid backup file
- Incompatible backup version
- Database errors
- Attempting to delete data that has dependencies

Use appropriate UI feedback such as:

- Inline validation
- Snackbar
- Dialog
- Empty state

depending on the situation.

---

# 25. Accessibility

The application should follow standard Android accessibility practices.

Important areas include:

- Sufficient touch target sizes
- Content descriptions for meaningful icons
- Readable text
- Good contrast
- Support for system font scaling where practical
- Do not communicate important information using color alone

---

# 26. Development Strategy

Development must happen incrementally.

Do not attempt to implement the entire application at once.

Each phase should:

1. Implement only the functionality belonging to that phase.
2. Build successfully.
3. Fix compilation errors.
4. Verify the implemented functionality.
5. Review the architecture.
6. Keep the code clean.
7. Avoid adding unrelated future features.

A later phase should not be started until the current phase is working.

---

# 27. Development Phases

## Phase 0 — Foundation

Status: COMPLETE

Implement:

- Android project
- Kotlin
- Jetpack Compose
- Material 3
- Theme
- Light mode
- Dark mode
- System theme
- Basic package structure
- Basic architecture
- Minimal temporary home screen

Do NOT implement application functionality.

---

## Phase 1 — Projects

Status: COMPLETE

Implement:

- Room database foundation
- Project entity
- Project repository
- Project ViewModel
- Create project
- Project list
- Open project
- Edit project
- Delete project
- Project name
- Optional project description
- Project currency
- Empty project state
- Automatic opening of the only project
- Multiple-project selection

At the end of Phase 1, the user should be able to create and manage
projects, but expenses do not need to exist yet.

---

## Phase 2 — Expenses

Status: COMPLETE

Implement:

- Expense entity
- Expense DAO/repository
- Expense ViewModel
- Add expense
- Edit expense
- Delete expense
- Amount
- Date
- Note
- Project association
- Expense list
- Date grouping
- Project total spending
- Category entity
- Subcategory entity
- Default categories

At the end of Phase 2, the application should already be practically
usable as a basic project expense tracker.

---

## Phase 3 — Categories and Subcategories

Status: COMPLETE

Implement:

- Category management
- Subcategory management
- Category selection
- Subcategory selection
- Material icon selection
- Icon colors
- Editing category appearance

---

## Phase 4 — Backup and Restore

Status: COMPLETE

Implement:

- JSON export
- Export project
- Export all projects
- Import project
- Import validation
- Backup format versioning
- Android file picker integration
- Appropriate error handling

---

## Phase 5 — UX Polish

Status: COMPLETE

Review the entire application.

Improve:

- Empty states
- Error handling
- Animations
- Spacing
- Typography
- Touch targets
- Dark mode
- Accessibility
- Keyboard behavior
- Date input
- Amount input
- General interaction flow

This phase should focus on making the application feel finished.


## Phase 5 additions (noted during earlier phases)

- Expense list rows show both a pencil and a trash icon on every row. Consider
  tap-to-edit with delete moved into the edit screen, or a swipe action, so
  each row has fewer buttons.
- Project detail screen shows the project name twice (top app bar and the
  summary card). Consider removing one.
- Review the Material 3 date picker's look and feel in the expense form —
  confirm it fits the app's overall style once the app has a real visual
  identity pass.
- Category chip in the expense list currently shows text only; once icons
  and colors are wired in (Phase 3), confirm sizing and contrast look right
  in both light and dark themes.

---

## Phase 6 — Statistics

Status: COMPLETE

Implement:

- Statistics screen
- Total spending
- Spending by category
- Spending by subcategory
- Spending over time
- Monthly totals
- Average expense
- Largest expense
- Date filtering
- Category filtering
- Appropriate charts

Do not begin this phase until the core expense tracker is stable.


## Phase 7 — Refinements

Status: DONE

This phase holds smaller improvements identified after the original six
phases were completed. Unlike Phases 1-6, this phase is not implemented
in one pass — each item below is its own prompt/session, and items may be
added here over time as new ideas come up.

### 7.1 — Icon picker search and grid

The icon picker (used when creating/editing a category or subcategory)
currently shows icons in a single scrollable row, which is hard to browse.

- Change it to a multi-column grid so many icons are visible at once.
- Add a search field above the grid that filters icons by name/keyword
  (e.g. typing "electrical" shows the bolt/plug/wire icons).
- Each icon in the registry needs one or more searchable keywords, not
  just its identifier (e.g. the bolt icon: "electrical", "bolt", "power").
- No new icons are being added — same curated set from Phase 3, just a
  better way to find them.

Status: DONE

### 7.2 — Expanded icon set for construction and trades

- Add a meaningful set of new icons (27 icons) covering general construction/labor, specific trades (electrical, plumbing, carpentry, roofing), and renovation elements (foundation, flooring, fencing, landscaping, painting).
- Tag each new icon with lowercase search keywords.
- Update unit tests for icon registry and keyword search.

Status: DONE

### 7.3 — Recently-used categories in the category picker

The category picker in the expense form always shows the full category
grid/list in a fixed order, even though most usage is dominated by a
handful of categories for the project's current work.

- Show a small "Recent" row/section at the top of the category picker,
  based on the categories most recently used in expenses for the current
  project, before the full alphabetical/default list.
- Recency is derived from existing expense data (most recent expenseDate
  or createdAt per category for this project) — no new database table or
  schema change needed.
- If the project has no expenses yet, or fewer than a few, skip the
  Recent section entirely rather than showing an empty or sparse one.
- Selecting a category from Recent behaves identically to selecting it
  from the full list.
- Archived categories are never shown in Recent, even if they were
  recently used, since they're already excluded from new selection
  elsewhere.

Status: DONE

### 7.4 — Custom app launcher icon

The app currently uses the default Android launcher icon. Replace it with
a custom icon matching the app's identity.

- Icon concept: a Material Symbol (e.g. Payments / Receipt Long /
  Construction) in white, on a solid background using the app's primary
  theme color.
- Generated via Android Studio's Image Asset wizard (adaptive + legacy),
  not hand-written XML, to guarantee correct output at every density.

Status: DONE (manual step via Android Studio Image Asset wizard)

### 7.5 — Duplicate expense

A quick way to create a new expense pre-filled from an existing one, for
recurring-ish costs (same contractor, similar amount) without typing the
whole form again.

- Add a "Duplicate" action for an expense (e.g. in the edit expense
  form, alongside Delete), reachable without extra navigation.
- Duplicating opens the add-expense form pre-filled with the same
  amount, category, subcategory, note, and date as the original expense.
- The user can change any pre-filled value before saving, exactly like
  a normal new expense. Nothing is saved until they confirm/save.
- This creates a new expense with its own new id; it does not modify or
  reference the original expense in any way.
- No new database fields or schema changes. This is not related to the
  deferred "recurring/scheduled transactions" feature — nothing is
  automatic, the user reviews and saves each duplicate manually.

Status: DONE

### 7.6 — Subcategory breakdown in Spending by Category

The Statistics "Spending by Category" list only shows totals per category
(e.g. Plumbing: $7,000), with no way to see how that splits across its
subcategories (e.g. Plumbing Labor vs. Plumbing Materials).

- Tapping a category row in the "Spending by Category" list expands it
  in place to show a subtotal per subcategory used within that category
  for this project (respecting whatever date/category filters are
  currently applied on the Statistics screen).
- Expenses under that category with no subcategory are grouped into a
  single "No subcategory" line, shown alongside the named subcategories.
- Subtotals are calculated from expense data via aggregate queries, same
  as the existing category totals — never loaded into memory and summed
  manually.
- Only one category expanded at a time is fine, or multiple — whichever
  is simpler to implement well; tapping an expanded row again collapses
  it.
- Archived subcategories that still have expenses in this project must
  still appear correctly (name/icon), consistent with how archived
  categories are already handled elsewhere in Statistics.

Status: DONE

---

## Phase 8 — Overhaul (v2.0)

Status: DONE

A full design, UX and feature pass. Database stays backward compatible (v3 → v4
migration is additive), and backups from every earlier version still restore.

### Data
- Schema v4: optional project `budget`, `iconIdentifier`, `color`, `isArchived`;
  optional expense `payee`; index on (projectId, expenseDate).
- Backup format v2 (adds the fields above plus `exportedAt`/`appVersion`). Format 1
  files (including ones without a `formatVersion` key) are still accepted.
- Restore is an idempotent merge instead of "import as copy": records matched by id are
  updated only if the backup copy is newer; categories/subcategories missing by id are
  matched by name, so restoring onto a fresh install reuses the seeded defaults; an unused
  local category adopts the backup's icon, color and archived state. One transaction.
- CSV export (per project or all), RFC 4180, UTF-8 with BOM.

### Features
- Project budgets: progress on home and project screens, warning near/over budget,
  burn-up chart and pace-based forecast in Statistics.
- Project look (color + icon), archiving with undo, archived section on home.
- Expense editor as a bottom sheet: big amount field that accepts arithmetic
  (`120+35`, `3*45`), Today/Yesterday/date chips, category chip grid with recent
  categories first, subcategory chips, payee with suggestions, "Save & add another".
- Expense list grouped by month (sticky) and day with totals; search (note, payee,
  category, amount); category filter chips; swipe to delete with undo.
- Statistics: period chips (incl. custom range), category filter, zero-filled time
  series with tap-to-inspect, donut + ranked list with subcategory breakdown, top payees,
  largest expenses.
- Categories: usage counts, merge one category into another, archived section.
- Settings: theme (system/light/dark), wallpaper colors (Android 12+), backup, restore,
  CSV export, last-backup date.
- Launcher shortcut "Add expense" (opens the last used project with the editor).

### Architecture
- `AppContainer` (manual DI) created by `ProjectTrackerApp`; ViewModels use
  `viewModelFactory` + `SavedStateHandle` for navigation arguments.
- `DataTransfer` wraps export/import with user-facing messages.
- Settings stored in SharedPreferences (no new dependency).
- Tests: shared in-memory `FakeDatabase` for JVM tests; instrumented tests cover the
  real SQL and every migration (1→4).

## Phase 9 — Estimates (v2.1)

Status: DONE

Per project, the user can estimate what a category costs as a whole and/or per
subcategory, then compare with actual spending ("Estimates vs actual" screen).

- Schema v5: new `estimates` table (projectId, categoryId, nullable subcategoryId, amount,
  createdAt, updatedAt). The id is `projectId/categoryId/subcategoryId-or-*`, so there is one
  row per line without a UNIQUE index (SQLite treats NULLs as distinct). Cascades with its
  project, category and subcategory.
- A category's effective estimate is its own estimate, else the sum of its subcategory
  estimates. Spending not covered by subcategory estimates is called out on the card.
- Backup format v3 adds `estimates` (remapped with categories matched by name on restore).
- Merging categories adds the source's effective estimate to the target's own estimate.
- Expense rows are titled by category (or note); subcategory and payee go underneath.

## Phase 10 — Estimates everywhere (v2.2)

Status: DONE. No schema change (still v5), no backup format change (still v3).

- Expense editor: under the category/subcategory chips, a card shows the subcategory's and the
  category's estimate with the typed amount included ("Labor estimate 3.4K / 5K", bar, "1.6K left
  after this expense" or "This expense takes it 400 over the estimate" in the warning/error
  colour). When editing, the saved amount is taken out first; a duplicate counts as new. The
  category line is skipped when it would only repeat a single subcategory estimate.
- Statistics: "Estimates vs actual" card after Budget (all time; hidden while a period or
  category filter is active, like Budget): total spent vs estimated, categories over their
  estimate called out, per-category rows with bars, and a link to the Estimates screen.
- CSV export: two columns appended at the end, `Category estimate` (own, else sum of
  subcategory estimates) and `Subcategory estimate`, per the expense's project; empty when none.

---

# 28. Current Development Rule

The current phase is explicitly defined by the developer/user prompt
provided to the coding agent.

The coding agent must not assume that because a future feature is
documented in this file, it should implement it now.

This document describes the entire product and its future roadmap.

The active phase determines what may currently be changed.

When a phase is complete, update its status and proceed only when
explicitly instructed.

---

# 29. Definition of Done

A phase is not complete merely because the code was written.

A phase is complete when:

- The project builds successfully.
- There are no known compilation errors.
- The implemented functionality works.
- The UI is usable.
- Data persists correctly where applicable.
- Existing functionality has not been unnecessarily broken.
- The implementation follows the architecture described in this document.
- No unrelated future functionality was introduced.

---

# 30. Product Direction

Project Tracker should remain a small, focused application.

When considering a new feature, first ask:

> Does this make recording, organizing, understanding, or protecting project
> expenses significantly better?

If not, it should probably not be added to the core application.

The application should prioritize reliability and simplicity over having a
large number of features.
