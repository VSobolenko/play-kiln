# BarStock: Cut Planner

**Slug:** `barstock`  
**applicationId:** `com.gexetr.barstock`  
**Idea:** Offline cut planner and stock ledger for small fabrication shops: plan cuts against the bars and offcuts actually on the rack, run a numbered cut ticket at the saw, reconcile what was cut, and reuse labelled remnants in the next job. One-time unlock, no account, no ads.

PlayKiln slot — isolated Android attempt. Factory harness lives at the repo root.

## Build

```bash
# from this directory (JDK 17+ and Android SDK required)
./gradlew assembleDebug
./gradlew bundleRelease
```

Windows: `.\gradlew.bat assembleDebug`

If the Gradle wrapper JAR is missing, from a machine with Gradle installed:

```bash
gradle wrapper --gradle-version 8.11.1
```

## Store pack

See `store/` for Play listing drafts.
