# CineTrack — Codebase Notes

A complete walkthrough of what this Android app is, how every screen and every method works, which concepts it uses, and what should be fixed or improved next.

---

## 1. What the app does

CineTrack is a small offline movie tracker. A user can:

1. See every saved movie on the **All Movies** screen.
2. Add a movie with a name, genre, release year, watch status (Watchlist / Watched) and a favourite flag.
3. Filter the list into **Watchlist**, **Watched** and **Favourites** screens.
4. Live-search the full list by movie name.
5. Toggle favourite, toggle status, and delete a movie directly from any list.

Everything is stored locally in SQLite. There is no login, no network call, and no background work.

```
                 +--------------------+
                 |    MainActivity    |  All Movies + search
                 +---------+----------+
                           |
     +---------------------+---------------------+
     |                     |                     |
+----v-----------+  +------v--------+  +---------v--------+
| WatchlistActivity | | WatchedActivity | | FavouriteActivity |
+----------------+  +---------------+  +------------------+
     |                     |                     |
     +---------- AddMovieActivity (Save) --------+
                           |
                    DatabaseHelper
                           |
                     SQLite: CineTrack.db
```

All four list screens are separate Activities with identical structure. They all use `MovieAdapter` and the same `DatabaseHelper`.

---

## 2. Project structure

```
Cinetrack/
├── build.gradle.kts              Root build file (plugin declarations)
├── settings.gradle.kts           Repositories, modules, root project name
├── gradle.properties             JVM args, configuration cache flag
├── gradle/
│   ├── libs.versions.toml        Version catalog (all dependency versions)
│   └── wrapper/                  Gradle 9.6.0 wrapper
├── app/
│   ├── build.gradle.kts          App module config + dependencies
│   ├── proguard-rules.pro        R8 rules (referenced by the build; must exist)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/example/cinetrack/
│       │   │   ├── MainActivity.java
│       │   │   ├── AddMovieActivity.java
│       │   │   ├── WatchlistActivity.java
│       │   │   ├── WatchedActivity.java
│       │   │   ├── FavouriteActivity.java
│       │   │   ├── Movie.java
│       │   │   ├── MovieAdapter.java
│       │   │   └── DatabaseHelper.java
│       │   └── res/
│       │       ├── layout/       activity_*.xml + item_movie.xml
│       │       ├── values/       colors.xml, strings.xml, themes.xml
│       │       ├── drawable/     launcher icon vectors
│       │       ├── mipmap-*/     launcher icon bitmaps
│       │       └── xml/          backup_rules.xml, data_extraction_rules.xml
│       ├── test/                 ExampleUnitTest (stub)
│       └── androidTest/          ExampleInstrumentedTest (stub)
└── notes.md                      This file
```

Package: `com.example.cinetrack`. You can see this prefix in every Java file and in `namespace`/`applicationId`.

---

## 3. Build configuration

### `settings.gradle.kts`
- `pluginManagement.repositories` restricts Google's Maven repo to Android/AndroidX/Google groups, then falls back to Maven Central and the Gradle plugin portal. This speeds up resolution and avoids pulling random artifacts from Google.
- Declares the JetBrains toolchain resolver plugin, which lets Gradle auto-download the JDK it needs.
- `dependencyResolutionManagement.repositoriesMode = FAIL_ON_PROJECT_REPOS` forces all dependencies to come from the repositories declared here (no per-module `repositories {}` blocks).
- `include(":app")` registers the app module.
- `rootProject.name = "Cinetrack"`.

### Root `build.gradle.kts`
Only declares the Android application plugin with `apply false`. `apply false` means "make this plugin version available to sub-projects, but don't apply it to the root project itself". The app module applies it.

### `gradle/libs.versions.toml` (version catalog)
A central TOML file holding versions, libraries and plugin IDs. Generated Android Studio projects use this so versions live in one place. This project's catalog is bloated: it contains Compose, Kotlin, Firebase AI and Google Services entries that the app does not use (see the audit).

### `app/build.gradle.kts`
```kotlin
namespace = "com.example.cinetrack"   // R class + manifest package
compileSdk = 35                        // compile against Android 15
minSdk = 24                            // runs on Android 7.0+
targetSdk = 35                         // behaviour targets Android 15
versionCode = 1
versionName = "1.0"
```
- `buildTypes.release` disables minification (`isMinifyEnabled = false`) and points to `proguard-rules.pro`. Because minification is off, R8 mostly just shrinks/optimises nothing; the rules file still has to exist.
- Java 11 source/target compatibility.
- Dependencies: AppCompat, Material Components, RecyclerView, CardView. Test dependencies: JUnit 4, AndroidX Test, Espresso.

### `gradle.properties`
- `org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8` — heap size + forces UTF-8 so the emoji in Java string literals compile consistently.
- `org.gradle.configuration-cache=true` — Gradle reuses configuration between builds.
- Kotlin code style is set but the project is pure Java.

---

## 4. Manifest (`AndroidManifest.xml`)

- No `<uses-permission>` at all: the app never touches the network, storage or other sensitive APIs. That is why it works fully offline.
- `<application>` sets the app icon, round icon, label, backup rules, RTL support and the `Theme.Cinetrack` theme.
- `MainActivity` is the only **exported** activity and has the `MAIN` / `LAUNCHER` intent filter, i.e. it is the entry point shown in the launcher.
- `AddMovieActivity`, `WatchlistActivity`, `WatchedActivity`, `FavouriteActivity` are `exported="false"`, so only this app can launch them. This is required on Android 12+ for activities with intent filters and is good security practice in general.
- Every activity shares `@style/Theme.Cinetrack`; per-activity labels come from `strings.xml` (used by the recent-apps screen).

---

## 5. Data layer

### 5.1 `Movie.java` — the model (POJO)

A plain Java class with private fields that mirror database columns:

| Field | Type | Meaning |
|---|---|---|
| `id` | `int` | Primary key (`movie_id`) |
| `name` | `String` | Movie title |
| `genre` | `String` | Free-text genre |
| `releaseYear` | `int` | Four-digit year |
| `status` | `String` | `"Watchlist"` or `"Watched"` |
| `favourite` | `int` | `1` = favourite, `0` = not |
| `type` | `String` | `"Movie"` or `"Series"` (v1.0.3) |
| `industry` | `String` | Hollywood / Bollywood / Korean / Other (v1.0.3) |
| `rating` | `float` | 0 = not rated, 0.0–10.0 (v1.0.7) |

**Constructors**
- `Movie(name, genre, releaseYear, status, favourite, type, industry)` — used when creating a *new* entry, before SQLite assigns an id.
- `Movie(id, name, genre, releaseYear, status, favourite, type, industry)` — used when reading an *existing* row from SQLite.

**Methods**
- `getId()`, `setId(int)` — read/write the primary key.
- `getName()`, `setName(String)` — read/write the title.
- `getGenre()`, `setGenre(String)` — read/write the genre.
- `getReleaseYear()`, `setReleaseYear(int)` — read/write the year.
- `getStatus()`, `setStatus(String)` — read/write `"Watchlist"`/`"Watched"`.
- `getFavourite()`, `setFavourite(int)` — read/write the 0/1 flag.
- `isFavourite()` — convenience boolean used by the UI (`favourite == 1`).

Concept: **encapsulation** — the rest of the app never touches the fields directly; it goes through getters/setters. The class is a DTO (data transfer object) between SQLite and the UI.

### 5.2 `DatabaseHelper.java` — SQLite access

Extends `SQLiteOpenHelper`, Android's helper that creates and versions a SQLite database.

**Constants**
- `DATABASE_NAME = "CineTrack.db"`
- `DATABASE_VERSION = 3` (v2 added `type`/`industry`, v3 added `rating`)
- `TABLE_MOVIES = "Movies"`
- Column names: `movie_id`, `movie_name`, `genre`, `release_year`, `status`, `favourite`.

**`DatabaseHelper(Context)`** — passes the name, a `null` cursor factory and the version to `super()`. The database is created lazily on first access, not in the constructor.

**`onCreate(SQLiteDatabase db)`** — runs once, the first time the database is opened. Executes:
```sql
CREATE TABLE Movies (
  movie_id INTEGER PRIMARY KEY AUTOINCREMENT,
  movie_name TEXT,
  genre TEXT,
  release_year INTEGER,
  status TEXT,
  favourite INTEGER
)
```
`AUTOINCREMENT` makes SQLite hand out strictly increasing ids.

**`onUpgrade(db, oldVersion, newVersion)`** — runs when `DATABASE_VERSION` is increased. Version 2 adds the `type` and `industry` columns with `ALTER TABLE`, so existing rows are kept (they default to Movie / Hollywood). Earlier prototypes dropped the table; that destructive behaviour is gone.

**`insertMovie(Movie movie)`** — opens a writable DB, copies the movie's fields into `ContentValues` (a key→value map that SQLite binds safely), calls `db.insert(...)`, closes the DB, and returns `result != -1` (SQLite returns `-1` on failure). Concept: **parameterised insert / C in CRUD**.

**`getAllMovies()`** — `SELECT * FROM Movies ORDER BY movie_id DESC`, iterates the `Cursor`, builds a `Movie` per row (with id) into an `ArrayList`, closes cursor and DB. Newest first. Concept: **Cursor iteration** (`moveToFirst` / `do…while moveToNext`), `getColumnIndexOrThrow`.

**`getWatchlistMovies()`** — same query with `WHERE status = ?` bound to `"Watchlist"`. Using `?` placeholders prevents SQL injection.

**`getWatchedMovies()`** — identical but binds `"Watched"`.

**`getFavouriteMovies()`** — `WHERE favourite = 1`, no bind args.

**`updateMovieStatus(int movieId, String newStatus)`** — `ContentValues` with the new status, `db.update(..., "movie_id = ?", [id])`; returns `rowsAffected > 0`. Concept: **U in CRUD**.

**`updateFavourite(int movieId, int isFavourite)`** — same pattern for the favourite flag.

**`deleteMovie(int movieId)`** — `db.delete(...)`; returns whether any row was removed. Concept: **D in CRUD**.

**`searchMovies(String searchQuery)`** — `WHERE movie_name LIKE ?` with `"%" + query + "%"`, newest first. Case-insensitive for ASCII because SQLite's `LIKE` is case-insensitive by default. Note: `%` and `_` in the user's query are treated as wildcards (not escaped).

Patterns used throughout:
- `getWritableDatabase()` for writes, `getReadableDatabase()` for reads.
- Every method opens and closes the DB.
- `getColumnIndexOrThrow` fails loudly if a column is renamed rather than silently returning -1.
- `ArrayList<Movie>` is the in-memory collection handed to the adapter.

---

## 6. UI layer

### 6.1 `MovieAdapter.java` — RecyclerView adapter

Bridges `ArrayList<Movie>` to `item_movie.xml` rows.

**Interface `OnMovieActionListener`** — a custom callback contract with three methods:
- `onToggleFavourite(Movie movie)`
- `onChangeStatus(Movie movie)`
- `onDeleteMovie(Movie movie)`

Each Activity implements this interface and passes `this` into the adapter. The adapter therefore never talks to the database; it only reports "the user tapped X on this movie". This is the **listener / observer pattern** and keeps UI logic in the Activity.

**Fields** — `Context context` (to inflate layouts and read colours), `ArrayList<Movie> movieList`, `OnMovieActionListener actionListener`.

**`MovieAdapter(Context, ArrayList<Movie>, OnMovieActionListener)`** — stores the three references.

**`onCreateViewHolder(ViewGroup parent, int viewType)`** — called only when RecyclerView needs a *new* row view. Inflates `R.layout.item_movie` with `LayoutInflater.from(context).inflate(layout, parent, false)` and wraps it in a `MovieViewHolder`. `false` means "don't attach to parent yet", because RecyclerView attaches it itself.

**`onBindViewHolder(MovieViewHolder holder, int position)`** — called every time a row is (re)used. It:
1. Gets `movieList.get(position)`.
2. Sets name, `"genre • year"` info, and status text.
3. If status is `"Watched"`, colours the status green and labels the button "Move to Watchlist"; otherwise blue and "Mark Watched".
4. Swaps the star between `android.R.drawable.btn_star_big_on` / `_off` based on `isFavourite()`.
5. Attaches click listeners to the star, status button and delete button; each delegates to the matching interface method via `actionListener`.

**`getItemCount()`** — returns `movieList.size()`, telling RecyclerView how many rows exist.

**`updateList(ArrayList<Movie> newList)`** — replaces the backing list and calls `notifyDataSetChanged()`. Simple but redraws everything and loses item animations; `DiffUtil`/`ListAdapter` is the modern alternative.

**`static class MovieViewHolder extends RecyclerView.ViewHolder`** — caches view lookups (`tvMovieName`, `tvMovieInfo`, `tvMovieStatus`, `btnFavourite`, `btnChangeStatus`, `btnDelete`). Caching is the whole point of the **ViewHolder pattern**: `findViewById` runs once per row, not on every scroll frame. `static` prevents it holding an implicit reference to the adapter.

### 6.2 `MainActivity.java` — All Movies

Implements `MovieAdapter.OnMovieActionListener`.

**Fields** — RecyclerView, empty-state TextView, search EditText, FAB; four navigation Buttons; `DatabaseHelper`, `MovieAdapter`, `ArrayList<Movie> movieList`.

**`onCreate(Bundle savedInstanceState)`**
1. `setContentView(R.layout.activity_main)` inflates the screen.
2. Creates `DatabaseHelper`.
3. `findViewById` binds every view (concept: view lookup by id).
4. `rvMovies.setLayoutManager(new LinearLayoutManager(this))` — vertical list. Without a LayoutManager, RecyclerView shows nothing.
5. `loadMoviesFromDatabase()` — first load.
6. FAB click → explicit `Intent` to `AddMovieActivity`, then `startActivity`.
7. Attaches a `TextWatcher` to the search field.
8. Wires the three nav buttons to their Activities.

**`onResume()`** — Android lifecycle callback that runs every time the screen becomes visible again (including after returning from Add/Delete). Calls `refreshMovies()` so new data appears without manual refresh. This is the app's "refresh" mechanism.

**`refreshMovies()`** — re-runs `searchMovies()` with the current text in the search box, so toggling/deleting while a filter is active keeps that filter applied instead of snapping back to the full list.

**`loadMoviesFromDatabase()`** — `databaseHelper.getAllMovies()`, sets the empty-state message, then `displayMovies(movieList)`.

**`searchMovies(String query)`** — called on every keystroke. Empty query → reload everything; otherwise `databaseHelper.searchMovies(query)`, display results, and set a "No movies found matching …" empty state if nothing matched.

**`displayMovies(ArrayList<Movie> list)`** — lazily creates the adapter on first call (`movieAdapter == null`) and sets it on the RecyclerView; afterwards calls `updateList`. Toggles the empty-state TextView visible/gone depending on `list.isEmpty()`. Toggling via `View.VISIBLE` / `View.GONE` is the **empty-state pattern**.

**`onToggleFavourite(Movie movie)`** — flips 0↔1, persists with `updateFavourite`, shows a Toast, refreshes (keeping the filter).

**`onChangeStatus(Movie movie)`** — flips `"Watched"` ↔ `"Watchlist"` (case-insensitive check), persists, Toasts, refreshes (keeping the filter).

**`onDeleteMovie(Movie movie)`** — deletes by id, Toasts, refreshes (keeping the filter). No confirmation dialog yet.

### 6.3 `AddMovieActivity.java` — Add New Movie

**Fields** — three `EditText`s (`etMovieName`, `etGenre`, `etReleaseYear`), a `RadioGroup` + two `RadioButton`s (`rbWatchlist`, `rbWatched`), a `CheckBox` (`cbFavourite`), Save `Button`, back `ImageView`, and `DatabaseHelper`.

**`onCreate`** — binds views, sets `btnBack` to `finish()` (close screen, return to caller), sets Save to call `saveMovieToDatabase()`.

**`saveMovieToDatabase()`** — the validation + insert pipeline:
1. Read and `trim()` all three text fields.
2. Empty name → `setError(...)` + `requestFocus()` + abort.
3. Empty genre → same.
4. Empty year → same.
5. `Integer.parseInt(yearStr)` inside `try/catch (NumberFormatException)`; range check 1888–2100. 1888 is the year of the first film, a nice touch.
6. Status = `"Watched"` if `rbWatched` checked, else `"Watchlist"`.
7. Favourite = `cbFavourite.isChecked() ? 1 : 0`.
8. Build `Movie` (no-id constructor), call `insertMovie`.
9. Success → Toast + `finish()`; failure → Toast, stay on screen.

Concepts: **form validation**, **RadioGroup/RadioButton single choice**, **CheckBox boolean**, **Toast feedback**, **Activity result-by-side-effect** (the previous screen refreshes in `onResume`, so no `startActivityForResult` is needed).

### 6.4 `WatchlistActivity.java`, `WatchedActivity.java`, `FavouriteActivity.java`

These three are near-copies of each other and of `MainActivity`:

| Class | Query | Calls |
|---|---|---|
| `WatchlistActivity` | `getWatchlistMovies()` | `loadWatchlistMovies()` |
| `WatchedActivity` | `getWatchedMovies()` | `loadWatchedMovies()` |
| `FavouriteActivity` | `getFavouriteMovies()` | `loadFavouriteMovies()` |

Each:

**`onCreate`** — same boilerplate: DB helper, `findViewById`, `LinearLayoutManager`, initial load, FAB → AddMovie, nav buttons → `startActivity` + `finish()`.

**`onResume`** — reloads its list, so changes made on other screens show up.

**`load<X>Movies()`** — queries the DB, creates/updates the adapter, toggles its empty-state TextView.

**`onToggleFavourite`** — flip + `updateFavourite` + Toast + reload. In `FavouriteActivity`, un-starring a movie makes it disappear from the list, which is the expected behaviour.

**`onChangeStatus`** — `WatchlistActivity` always moves to `"Watched"`; `WatchedActivity` always moves back to `"Watchlist"`; `FavouriteActivity` toggles. Reloads afterwards.

**`onDeleteMovie`** — deletes, Toasts, reloads.

Difference in navigation: `MainActivity` does **not** call `finish()` when navigating (it is the home screen), while the three sub-screens call `finish()` so the back stack does not grow without limit.

---

## 7. Layouts

| File | Root | Purpose |
|---|---|---|
| `activity_main.xml` | `RelativeLayout` | Header (title + search), 4-button nav bar, `rvMovies`, empty state, FAB |
| `activity_add_movie.xml` | `ScrollView` → `LinearLayout` | Back arrow + title, 3 labelled inputs, status radio group, favourite checkbox, Save button |
| `activity_watchlist.xml` | `RelativeLayout` | Same shell as main, list `rvWatchlist`, empty state `tvEmptyWatchlist` |
| `activity_watched.xml` | `RelativeLayout` | Same shell, list `rvWatched`, empty state `tvEmptyWatched` |
| `activity_favourite.xml` | `RelativeLayout` | Same shell, list `rvFavourites`, empty state `tvEmptyFavourites` |
| `item_movie.xml` | `CardView` → `LinearLayout` | One movie row: title + star, genre • year, status chip, divider, action buttons |

Layout concepts used:
- **`RelativeLayout`** positions children relative to parent/other views (`layout_alignParentTop`, `layout_below`, `layout_centerInParent`).
- **`LinearLayout` + `layout_weight`** splits the nav bar evenly across four buttons (`width=0dp`, `weight=1`).
- **`ScrollView` + `fillViewport=true`** lets the add form scroll on small screens while still filling tall ones.
- **`CardView`** gives each row rounded corners, elevation and a dark card colour.
- **`RecyclerView`** is the scrolling list container (it recycles row views).
- **`FloatingActionButton`** is the Material add button.
- **`TextButton` / `OutlinedButton`** styles come from Material Components.
- **`drawableStart`** on the search field puts the magnifier icon inside the input.
- **`contentDescription`** on icon-only views (star, FAB, back arrow) gives TalkBack something to read.
- **`?attr/selectableItemBackgroundBorderless`** gives the icon views a ripple on tap.

---

## 8. Resources

### `colors.xml`
Dark palette: `dark_background #121212`, `card_background #1E1E1E`, `surface_dark #252525`, gold accent `#FFD700` (+ darker variant), white/grey text, plus semantic `watched_green`, `watchlist_blue`, `delete_red`.

### `themes.xml`
`Theme.Cinetrack` inherits `Theme.MaterialComponents.DayNight.NoActionBar`.
- `colorPrimary`/`colorSecondary` = gold, with black text on them.
- Window background = near-black, surface = card grey.
- Status bar = dark background.
- `NoActionBar` because every screen draws its own custom header.

### `strings.xml`
Only app name + the five screen titles. Every other string is hard-coded in Java or XML (a localisation/accessibility issue, see audit).

### `xml/backup_rules.xml` and `data_extraction_rules.xml`
Default templates referenced from the manifest. They control what Android's Auto Backup includes/excludes and what device-to-device transfer copies.

---

## 9. Concepts implemented (checklist)

**Android fundamentals**
- Activity + lifecycle (`onCreate`, `onResume`), task/back stack, `finish()`.
- Explicit `Intent` navigation between activities.
- `setContentView`, `findViewById`, `R` resource ids.
- `Toast` for transient feedback.
- `Bundle savedInstanceState` parameter (unused, standard signature).
- `Context` and why the adapter needs it.

**UI / Material**
- RecyclerView + `LinearLayoutManager` + Adapter + ViewHolder.
- Custom callback interface (`OnMovieActionListener`).
- `TextWatcher` for live search (`beforeTextChanged`, `onTextChanged`, `afterTextChanged`).
- Material Components: FAB, CardView, TextButton, OutlinedButton, RadioButton, CheckBox.
- View visibility as state (`VISIBLE` / `GONE`), empty-state messaging.
- `setError` + `requestFocus` for inline form validation.
- `ContextCompat.getColor` for theme-aware colours.

**Data**
- SQLite + `SQLiteOpenHelper` (create/upgrade/versioning).
- SQL: `CREATE TABLE`, `SELECT`, `INSERT`, `UPDATE`, `DELETE`, `WHERE`, `LIKE`, `ORDER BY`, `AUTOINCREMENT`, primary key.
- `ContentValues`, `Cursor`, `rawQuery`, `insert/update/delete`, `getColumnIndexOrThrow`.
- Parameterised queries (`?`) to avoid SQL injection.
- POJO/DTO model with two constructors (with/without id).
- CRUD mapping to six `DatabaseHelper` methods.
- `ArrayList` as the UI-facing collection.

**Build**
- Gradle Kotlin DSL, version catalog, AGP, Gradle wrapper.
- `compileSdk` / `minSdk` / `targetSdk`, `versionCode` / `versionName`.
- Debug vs release build types, ProGuard/R8 configuration.
- Manifest component declarations and `android:exported`.

**Architecture patterns present**
- Separation: model (`Movie`) / data access (`DatabaseHelper`) / view binding (`MovieAdapter`, Activities).
- Listener/observer callbacks between adapter and activity.
- MVC-ish: Activities act as both Controller and View.
- Single source of truth is the SQLite table; every UI refresh re-queries it.

**What is *not* used (but usually expected)**
- No ViewModel/LiveData/Flow, no repository layer, no Room, no coroutines/background threads.
- No ViewBinding/DataBinding.
- No dependency injection (Hilt/Koin).
- No fragments, no navigation component, no bottom navigation view (a custom button bar is used).
- No unit/instrumentation tests beyond the generated stubs.

---

## 10. Audit — quick fixes and improvements

### Severity legend
- **P0** — crash / build failure / data loss
- **P1** — user-visible bug
- **P2** — quality, performance, accessibility
- **P3** — nice-to-have / structure

### P0
1. **`onUpgrade` drops the entire table.** One version bump = all saved movies gone. **(Fixed in v1.0.3: migration now uses `ALTER TABLE` to add columns while keeping rows.)**
2. **Delete is irreversible** (see P1 #4) — data loss from a single accidental tap deserves P0-level attention even though it is a UX issue.

### P1
3. **Search filter is lost on refresh.** `MainActivity.onResume()` and the three action callbacks call `loadMoviesFromDatabase()`, which shows all movies, while the search box still contains the query. Result: the text says "Inception" but every movie is listed. Fix: remember the current query and re-run `searchMovies(currentQuery)` for refreshes; applied.
4. **Deleting a movie is instant and irreversible.** A mis-tap permanently loses a row. Fix: `AlertDialog` confirmation, or a Snackbar with Undo.
5. **Delete in a filtered list has the same mismatch** as #3 (covered by the refresh fix).
6. **`notifyDataSetChanged()`** redraws everything and kills animations; also, the `Movie` objects are recreated on every refresh. Fix: `DiffUtil.ItemCallback` + `ListAdapter`, or at least `notifyItemChanged/Removed` with stable ids.
7. **Duplicate movies are allowed** (same name/year can be added repeatedly). Fix: `UNIQUE(name, release_year)` + `insertWithOnConflict(..., CONFLICT_IGNORE)`, and tell the user.

### P2
8. **Hard-coded strings everywhere** (all `android:text`, Toasts, error messages, `contentDescription`). Blocks translation and triggers lint `HardcodedText`. Fix: move to `strings.xml` with format args (`getString(R.string.x, arg)`).
9. **Icon touch targets are 32dp** (star, back arrow), below the 48dp Material minimum. Fix: 48dp clickable container with a 24–32dp icon inside. **(Applied.)**
10. **Status is a free-text string in the DB.** One typo breaks filtering. Fix: constants or an enum, plus a `CHECK` constraint.
11. **Database work runs on the main thread.** Fine for tens of rows, janky for thousands. Fix: Room + coroutines (or at least a background executor).
12. **Opening/closing the DB in every method** is wasteful and `db.close()` on a helper-managed database is fragile. Fix: keep the helper as a singleton and don't close per call; `SQLiteOpenHelper` caches the connection.
13. **No index on `status` or `favourite`.** Every filtered screen does a full table scan. Fix: `CREATE INDEX idx_status ON Movies(status)` etc. (Only matters once the table grows.)
14. **No `try/finally` around `Cursor`.** An exception leaks the cursor. Fix: try-with-resources (`Cursor implements Closeable` on API 16+).
15. **`android:paddingVertical` / `layout_marginHorizontal` require API 26** but `minSdk` is 24; on 7.x the padding is silently ignored. Fix: use `paddingTop` + `paddingBottom`. **(Applied to all occurrences.)**
16. **DayNight theme with hard-coded dark colours** means light mode still shows the dark palette (and Material dialogs can end up light-on-light). Fix: use `values-night` and a light palette, or force `Theme.MaterialComponents.NoActionBar`.
17. **No `windowLightStatusBar` / navigation-bar handling**, so system bars may not match the theme on some devices/edge-to-edge.
18. **FAB overlaps the last list row** because the RecyclerView has no bottom padding. Fix: `android:paddingBottom="88dp"` + `clipToPadding=false`. **(Applied.)**
19. **Search field has no `imeOptions`/`inputType` finishing action** and the keyboard stays open; also search is not debounced (a DB query per keystroke). Fix: `imeOptions="actionSearch"` and a 200–300 ms debounce.
20. **`LIKE` wildcards are not escaped**: a query of `%` matches everything. Fix: escape `%`/`_` or use `LIKE ? ESCAPE '\'`.
21. **Unused fields**: `rgStatus` and `rbWatchlist` were bound but never read in `AddMovieActivity`. **(Removed, along with the unused `RadioGroup` import.)**
22. **Unused/dead gradle setup**: Compose BOM, Kotlin plugin, Firebase AI and Google Services entries in `libs.versions.toml` are not applied anywhere; `androidx.cardview` is used, `coreKtx` is not. Prune the catalog; it speeds up sync and avoids confusion.
23. **Minification is disabled** (`isMinifyEnabled = false`), so the release APK is larger and unobfuscated. The rules file now exists; once the app is tested against R8, consider `isMinifyEnabled = true` and `isShrinkResources = true`.
24. **`targetSdk` 35**: Play's target-API requirements move yearly; plan the bump to 36 and test edge-to-edge/behaviour changes.
25. **`proguard-rules.pro` was referenced but missing.** AGP currently tolerates this and the release build succeeds, so it is not a build blocker — but the file should exist so rules can be added when minification is enabled. (Created during this audit with baseline keep rules.)

### P3
26. **Massive duplication**: `WatchlistActivity`, `WatchedActivity`, `FavouriteActivity` share ~90% of their code, and nav wiring is repeated in all four screens. Fix: one `MovieListActivity` driven by an extra (`EXTRA_FILTER`), or a single Activity + Fragments + `BottomNavigationView`.
27. **Activities create duplicate instances.** Navigating `Watchlist → All` calls `startActivity(MainActivity)` instead of returning to the existing one. Fix: `FLAG_ACTIVITY_CLEAR_TOP | FLAG_ACTIVITY_SINGLE_TOP`, or proper up-navigation (`NavUtils`).
28. **No ViewBinding.** `findViewById` is verbose and prone to `NullPointerException` if an id is renamed. Enable `buildFeatures { viewBinding = true }`.
29. **No tests.** `ExampleUnitTest` only asserts `2 + 2 == 4`. Add DB tests with Robolectric/instrumentation and a couple of Espresso flows.
30. **The `.idea/` folder is committed.** IDE state churns the repo and causes merge conflicts. Add `.idea/` to `.gitignore` and `git rm -r --cached .idea`.
31. **README absent.** Add one with screenshots, features, build instructions, and a link to the APK release.
32. **No app-specific launcher icon** — the default Android robot icons were used. **(Fixed: custom gold play-mark icon generated for all densities + adaptive/monochrome variants.)**
33. **No CI.** A GitHub Actions workflow running `./gradlew assembleDebug lintDebug` on push would catch breakage.
34. **Release is a debug APK.** Configure a signing config (or use Play App Signing) and publish a signed `release` APK/AAB.

### Quick wins worth doing first
1. Add delete confirmation (P1).
2. Move hard-coded strings to `strings.xml` (P2).
3. Prune the version catalog and remove dead gradle entries (P2).
4. Add `.idea/` to `.gitignore` and a README (P3).
5. Add a CI workflow (P3).

### Lint baseline (December 2026)

`.\gradlew.bat :app:lintDebug` reports **0 errors, 93 warnings**:

| Count | Issue | Category |
|---:|---|---|
| 52 | `HardcodedText` | Localisation |
| 12 | `GradleDependency` | Outdated dependencies |
| 5 | `SetTextI18n` | Localisation |
| 5 | `Overdraw` | Performance |
| 4 | `Autofill` | Usability |
| 4 | `UseTomlInstead` | Build hygiene |
| 4 | `RtlHardcoded` | RTL layout |
| 2 | `UnusedResources` | Hygiene |
| 1 each | `RedundantLabel`, `OldTargetApi`, `AndroidGradlePluginVersion`, `NotifyDataSetChanged`, `NewerVersionAvailable` | Mixed |

The lint report lives at `app/build/reports/lint-results-debug.html` (also `.txt`, `.xml`, `.sarif`).

### Fixes applied during this audit

| File | Change |
|---|---|
| `app/proguard-rules.pro` (new) | Added the referenced rules file with baseline keep/attribute rules. `assembleRelease` still succeeds. |
| `MainActivity.java` | Added `refreshMovies()`; `onResume` and all three callbacks now refresh through `searchMovies(currentQuery)` so an active search filter is preserved. |
| `AddMovieActivity.java` | Removed unused `rgStatus` / `rbWatchlist` fields and the `RadioGroup` import. |
| `item_movie.xml` | Star touch target 32dp → 48dp (icon stays 32dp via padding); replaced API-26-only `paddingHorizontal/Vertical` and `layout_marginHorizontal/Vertical`. |
| `activity_add_movie.xml` | Back arrow touch target 32dp → 48dp. |
| `activity_{main,watchlist,watched,favourite}.xml` | Nav bar `paddingVertical` → `paddingTop`/`paddingBottom`; RecyclerView bottom padding 88dp so the FAB no longer covers the last row. |
| `mipmap-*/ic_launcher*.webp` | Replaced the default robot icon with a custom red **CineTrack** wordmark on black (48/72/96/144/192 px, square + round). |
| `drawable/ic_launcher_foreground.xml`, `values/ic_launcher_background.xml`, `mipmap-anydpi-v26/*` | Adaptive icon (Android 8+) built from the wordmark foreground and black background; `monochrome` reuses the foreground for Android 13+ themed icons. |
| `app/src/main/ic_launcher-playstore.png` | 512×512 source image kept in the module for future Play Store uploads. |

Verification after the changes:
- `.\gradlew.bat :app:assembleDebug` — **BUILD SUCCESSFUL**
- `.\gradlew.bat :app:lintDebug` — **BUILD SUCCESSFUL** (0 errors)
- `.\gradlew.bat :app:assembleRelease` — **BUILD SUCCESSFUL**

Still recommended but **not** applied (need product/UX decisions): delete confirmation/undo, string extraction, duplicate prevention, DiffUtil, Room/migrations, activity consolidation, signing config.

---

## 11. Series support (added in v1.0.3)

The library now tracks **movies and series** in the same `Movies` table, separated by a `type` column. This avoids a second table and lets the existing status/favourite logic work for both.

### Schema changes (database version 2)
| Column | Type | Default | Meaning |
|---|---|---|---|
| `type` | TEXT | `'Movie'` | `Movie` or `Series` |
| `industry` | TEXT | `'Hollywood'` | Hollywood / Bollywood / Korean / Japanese / Anime / German / Other |
| `rating` | REAL | `0` | 0 = not rated, otherwise 0.0–10.0 (v1.0.7) |

`onUpgrade` now **migrates** instead of dropping:
```sql
ALTER TABLE Movies ADD COLUMN type TEXT NOT NULL DEFAULT 'Movie';
ALTER TABLE Movies ADD COLUMN industry TEXT NOT NULL DEFAULT 'Hollywood';
ALTER TABLE Movies ADD COLUMN rating REAL NOT NULL DEFAULT 0;   -- v3
```
Existing rows become movies with a Hollywood industry, so nothing is lost.

### Add screen
- New **Type** radio group: Movie (default) / Series.
- New **Industry** dropdown populated from `res/values/arrays.xml` (`industries`): Bollywood, Hollywood, Korean, Japanese, Anime, German, Other.
- Selecting **Other** reveals a free-text `etCustomIndustry` field; the custom value is validated and saved as the entry's industry.
- Release year is now **optional**: an empty field is stored as `0` and the year is simply omitted from the card. If entered, it must still be 1888–2100.
- **Rating** is optional (0–10, decimals allowed). Empty is stored as `0` ("not rated"); invalid or out-of-range values are blocked. Cards show a gold `★ 8.5/10` badge next to the status chip when rated.
- Choosing **Series** changes the field label to "Series Name", its hint to a series example, and the screen title to "Add New Series".
- `AddMovieActivity.EXTRA_TYPE` lets another screen preselect the type; `SeriesActivity` passes `"Series"` so the FAB on the Series tab opens the form already set to Series.

### New Series section
- `SeriesActivity` + `activity_series.xml` mirror the All Movies screen: live search, empty state, RecyclerView, FAB, and the same three item actions.
- `btnNavSeries` was added to all five list screens so the Series tab is reachable everywhere.
- Navigation bar buttons now use `Widget.Cinetrack.NavButton` (0 min-width, no insets, 11sp, no all-caps, single line) so five labels fit on narrow screens without wrapping.
- The **Movies** tab (`MainActivity`) lists only `type = 'Movie'` (`getAllMovies()` / `searchMovies()`), mirroring the Series tab. The nav label for it changed from "All" to "Movies".
- **Watchlist / Watched / Favourites** intentionally include both movies and series, because they are status views across the whole library.
- Empty states in Movies read "No movies found" and the search empty state "No movies found matching …".
- `MovieAdapter` renders `Genre • Year • Industry` for movies (year omitted when unset) and `Genre • Industry` for series, plus a gold rating badge when rated.
- Tapping anywhere on a card opens the same form in **edit mode** (`AddMovieActivity.EXTRA_ID`): every field is prefilled, the title becomes "Edit Movie"/"Edit Series", and saving calls `updateMovie()` instead of inserting. This works from every list screen (Movies, Series, Watchlist, Watched, Favourites).

### New database methods
- `getAllEntries()` — every row, movies and series (kept for future "everything" views)
- `getAllMovies()` — `WHERE type = 'Movie'` (used by the Movies tab)
- `getAllSeries()` — `WHERE type = 'Series'` (used by the Series tab)
- `searchAll(query)` — name search across movies and series
- `searchMovies(query)` / `searchSeries(query)` — name search scoped to one type
- `getEntryById(id)` — one entry, used to prefill the edit form
- `updateMovie(movie)` — updates every editable field of an existing row
- `queryList(selection, args)` — shared SELECT + cursor mapping helper
- `cursorToMovie(cursor)` — maps a row (including type/industry) to a `Movie`

Everything else (insert/update/delete, watchlist/watched/favourite queries) is unchanged and works for both types.

---

## 12. How to build and run

```powershell
cd C:\Users\Aashi\AndroidStudioProjects\Cinetrack

# Debug APK
.\gradlew.bat assembleDebug
# -> app/build/outputs/apk/debug/app-debug.apk

# Install on a connected device/emulator
.\gradlew.bat installDebug

# Unit tests
.\gradlew.bat testDebugUnitTest

# Lint
.\gradlew.bat lintDebug
```

Or open the folder in Android Studio and press **Run ▶**.

The debug APK is attached to the GitHub releases:
- Latest: `v1.0.1` — https://github.com/palaashika26-bot/Cinetrack/releases/tag/v1.0.1
- Initial: `v1.0.0` — https://github.com/palaashika26-bot/Cinetrack/releases/tag/v1.0.0

---

## 13. One-paragraph summary

CineTrack is a Java/XML Android app whose four screens are thin controllers over one SQLite table. `Movie` is the row model, `DatabaseHelper` owns schema + CRUD (insert, four filtered reads, status/favourite updates, delete, search), `MovieAdapter` recycles card views and reports taps through a three-method listener interface, and each Activity implements that interface, re-queries the database in `onResume`, and refreshes the RecyclerView. It is a clean, readable example of classic Android (pre-Jetpack) architecture; the biggest gaps are the missing `proguard-rules.pro`, destructive `onUpgrade`, duplicated activities, hard-coded strings, and the lack of confirmation/undo on delete.
