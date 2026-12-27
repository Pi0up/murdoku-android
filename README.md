# Murdoku — Jeu Android (Moteur Rust + Kotlin / Jetpack Compose)

Implémentation Android complète du jeu de déduction logique **Murdoku** (en français), avec génération procédurale à **solution unique garantie** et **4 niveaux de difficulté**.

## Architecture hybride

- **`rust/murdoku-core/`** : Moteur logique pur Rust (testable indépendamment sur ordinateur)
  - Générateur de plans de crime (`floorplan.rs`) : pièces connexes, mobilier occupable vs bloquant, exactement **2 personnes** dans la pièce de la victime (Victor + le coupable).
  - Solveur exact bitmask `u64` (`solver.rs`) : propagation à 3 niveaux (indices unaires & singletons nus, singletons cachés & consistance d'arc binaire, cardinalité de pièces `AloneInRoom` / `RoomPersonCount`) + backtracking MRV borné par un budget de nœuds (`60 000`).
  - Générateur par difficulté (`generator.rs`) : sélection gloutonne d'indices maximisant la réduction de domaines + élagage de redondance + contrôle d'unicité stricte.
  - Textes et grammaire française (`french.rs`) : accords de genre, articles contractés, libellés d'indices non ambigus.
  - Tests (`tests/engine_tests.rs`) : 20 grilles par difficulté, déterminisme par graine, guidage complet par indices, détection de conflits.
- **`rust/murdoku-jni/`** : Pont JNI (`cdylib`) exposant `engineVersion`, `generatePuzzle`, `getHint`, `validateState`, protégé par `catch_unwind`.
- **`android/`** : Application native Kotlin + Jetpack Compose (Material 3), thème *Enquête & Parchemin*
  - Écran d'accueil : *Enquête du Jour*, 4 cartes de difficulté, statistiques locales (`SharedPreferences`), graine personnalisée, règles du jeu.
  - Plateau interactif (`CrimeSceneBoard.kt`) : murs épais dessinés sur `Canvas`, meubles vectoriels distincts (bloquants hachurés vs occupables), boussole `N/S/E/O`, modes *Placer / Notes / Barrer / Gomme*, appui long pour barrer rapidement, auto-barrage des lignes/colonnes, annulation (Undo), chronomètre, indices pas à pas et accusation finale.

## Niveaux de difficulté

| Niveau | Grille | Personnes | Pièces | Particularités |
| :--- | :---: | :---: | :---: | :--- |
| **Facile** | 5×5 | 4 suspects + Victor | 4 | Logique directe (tier ≤ 2), repères clairs |
| **Moyen** | 6×6 | 5 suspects + Victor | 5 | Sans indices ligne/colonne directs, négations & relations |
| **Difficile** | 7×7 | 6 suspects + Victor | 6 | Aucun `InRoom` direct sur la victime, chaînes relationnelles |
| **Expert** | 8×8 | 7 suspects + Victor | 7 | Victime cachée, ensemble d'indices minimal, déduction avancée |

## Compiler l'APK

### Option 1 — En local (macOS / Linux, connexion rapide recommandée)

Le script tout-en-un installe les outils manquants (`rustup`, cibles Android, `cargo-ndk`, SDK/NDK minimal), exécute les tests Rust, compile les `.so` (`arm64-v8a` & `x86_64`), génère le wrapper Gradle si absent et produit l'APK :

```bash
chmod +x scripts/setup-and-build.sh scripts/build-rust-android.sh
./scripts/setup-and-build.sh
```

> Note : la génération du wrapper local (`gradlew`) utilise `gradle` si présent (`brew install gradle`), ou l'ouverture du dossier `android/` dans Android Studio.

### Option 2 — Via GitHub Actions (recommandé si connexion locale lente)

1. Créez un dépôt GitHub et poussez ce dossier (`git init && git add . && git commit -m "Initial Murdoku" && git push`).
2. Le workflow [build-apk.yml](.github/workflows/build-apk.yml) compile automatiquement les tests Rust, les bibliothèques natives Android et l'APK debug dans le cloud.
3. Téléchargez l'artifact **`murdoku-debug-apk`** depuis l'onglet **Actions**.

## Installer sur un téléphone Android

```bash
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
```

## Tester uniquement le moteur Rust

```bash
cd rust
cargo test --release -p murdoku-core -- --nocapture
```
