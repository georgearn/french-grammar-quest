# French Grammar Quest

An Android app for learning French grammar, one rule at a time. It is built with Kotlin and Jetpack Compose (Material 3).

The interface is in French. An **EN** button in the top bar switches the interface and the rule explanations to English whenever something is unclear. Tap it again to go back to French. The app always starts in French.

## Features

The app has three tabs, *Comprendre*, *Créer* and *Carte*, in a floating navigation bar. Settings open from the gear in the top bar.

**Comprendre (Learn)**
- Pick a rule from a searchable list with CEFR level filters, or step through rules in order.
- Each rule has an overview, its trigger phrase and a contrasting rule when one exists.
- Collapsible sections:
  - sentence structure (formula, decision steps, comparison table);
  - worked examples: gap sentences shown solved, the right form highlighted, with why;
  - common mistakes: the faulty word struck through, the fix and the reason;
  - examples by register;
  - an annotated text you can listen to. The word being read by the device voice is highlighted.
- "Règles liées" lists related rules and links to the grammar map. A button on the overview card writes a text or podcast on the rule.

**Créer (Create)**
- Gemini writes a French text (about one page) or a two-voice podcast script, built around a chosen rule, CEFR level and theme.
- Text streams in as Gemini writes it, so long podcast scripts don't hit a read timeout.
- Podcast scripts can be turned into audio with two natural voices, then exported to *Downloads/FrenchGrammarQuest*. The audio is synthesized in chunks of a few turns, each retried on its own.
- While a podcast plays, the transcript follows along: the current line is tinted and the current word highlighted. Tap a line to play from there. Gemini's TTS returns no timestamps, so word timing is estimated from the pauses in the audio and the length of each word.
- Overloaded (503) and rate-limited (429) calls are retried automatically with backoff, moving down a list of models. Errors that remain are shown as plain messages, such as "Gemini's servers are experiencing high demand".
- Results can be listened to, saved, copied, shared or regenerated. Saved items are listed under "Mes créations".

**Carte (Map)**
- A mind map of the rules you have covered, inspired by the WikiLinks app.
- Explored rules are filled nodes, coloured by family.
- Rules linked to the ones you explored appear as dashed "ghost" nodes you can open next.
- The **+** button adds any rule, even one that no link leads to.
- Tap a node for its details, pinch to zoom, and long-press to move a node.
- The *List* view shows the same rules as a searchable index.

**Settings**
- Theme: System, Light or Dark. The light theme ("Cahier") is violet school ink on lilac-ruled paper. The dark theme ("Ardoise") is a neutral slate.
- Pure black (OLED) for dark mode, and Material You colours from the wallpaper.
- Navigation bar: glass effect on/off, blur, opacity and labels, with a live preview. Content scrolls under the blurred top bar and floating bar ([Haze](https://chrisbanes.github.io/haze/)).
- Your Gemini API key.

## Run locally

**Prerequisites:** [Android Studio](https://developer.android.com/studio) with JDK 17 or newer. The app targets Android 12 (API 31) and later.

1. In Android Studio, select **Open** and choose this directory. Let Android Studio sync Gradle.
2. Run the `app` configuration on an emulator or a device.
3. To use the **Créer** tab, get a free key at [aistudio.google.com/apikey](https://aistudio.google.com/apikey) and paste it in **Settings → Clé API Gemini** inside the app.

The key is stored only on the device, in SharedPreferences. It is sent only to `generativelanguage.googleapis.com`, and no key is bundled with the app. The `.env` / `GEMINI_API_KEY` setup from the original AI Studio template is not needed.

Release builds are signed with `my-upload-key.jks` at the repository root, or with the file set in `KEYSTORE_PATH`. Pass the passwords in `STORE_PASSWORD` and `KEY_PASSWORD`.

## Tests

```
./gradlew test
```

The unit tests cover the grammar map builder and layout and the worked examples (`core/model`: `GrammarMapTest`, `WorkedExampleTest`), and podcast script parsing, audio alignment and Gemini retries (`core/data`: `PodcastTimelineTest`).

## Project structure

Gradle modules. Feature modules never depend on each other; they share state through `core:data` (`LearningSession`), and `:app` wires navigation between them.

```
build-logic/                     Convention plugins: android.application / library / compose / feature, jvm.library
app/                             MainActivity, Application (builds AppGraph), glass top bar + floating nav, NavHost
core/
├── model/                       Pure Kotlin (no Android): rules and their content, RuleGraph, grammar map
│                                builder and layout, RuleCatalog, Appearance, generation types
├── data/                        Room (saved creations, map), preferences, Gemini text and TTS clients,
│                                podcast timeline and files, AudioController, LearningSession, SettingsStore,
│                                AppGraph (hand-wired dependencies)
├── designsystem/                Theme (Cahier / Ardoise / OLED / Material You), shapes, type, glass bar, callouts
└── ui/                          Model-aware shared UI: rule picker, level filters, FR/EN switch, shared strings
feature/
├── explore/                     Comprendre       ExploreScreen + ExploreViewModel
├── create/                      Créer            CreateScreen + CreateViewModel, podcast player
├── map/                         Carte            MapScreen, IndexScreen + MapViewModel
└── settings/                    Réglages         SettingsScreen + SettingsViewModel
```

Each feature exposes one public composable; its ViewModel and UI state stay `internal`. ViewModels get their dependencies from `AppGraph` through a `viewModelFactory`.

Interface text lives in each module's `res/values/strings.xml` (French, the default) and `res/values-en/strings.xml` (English). Strings used by more than one module live in `core/ui`.

### Gemini API

- Text: `models/{model}:streamGenerateContent?alt=sse`, trying `gemini-3.8-flash`, then `gemini-3.6-flash`, then `gemini-3.5-flash-lite`. Thinking level `low`. No `temperature`, which is deprecated for Gemini 3.
- Speech: Interactions API (`v1beta/interactions`), `gemini-3.8-flash-tts`, then `gemini-3.8-flash-lite-tts`. Each turn is a text part with a `speech_metadata` speaker annotation.
- The key is sent in the `x-goog-api-key` header, never in the URL.

### Database

Room database `french_grammar_quest.db`, version 6. Explicit migrations keep user data:
- 3 → 4 drops the tables of the old quest, quiz and speed-drill flow.
- 4 → 5 adds `rule_visit` and `map_node_position` for the grammar map.
- 5 → 6 removes the Training path. Rules practised there stay on the map, then `rule_training_progress` is dropped.
