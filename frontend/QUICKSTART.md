# Quick Start Guide

## Default Build Behavior

⚡ **Tests are SKIPPED by default** for faster builds!

## Common Commands

### Build Without Tests (Default)
```bash
# Any of these work:
mvn clean package
./build.sh
./build.sh quick
```
**Time:** ~6 seconds
**Output:** `target/lemmanet-frontend-1.0.0-SNAPSHOT.war`

### Build WITH Tests
```bash
# Explicitly enable tests:
mvn clean package -Pwith-tests
./build.sh test
```
**Time:** ~2-5 minutes
**Runs:** All test suites with 5-minute timeout

### Production Build
```bash
mvn clean package -Pproduction
./build.sh production
```
**Features:** Minified JS, no debug info, advanced optimization

### Run Development Server
```bash
mvn clean compile jetty:run
./build.sh run
```
**URL:** http://localhost:8080
**Hot Reload:** Enabled

## Override Test Skipping

If you want to run tests for a single build:
```bash
mvn clean package -DskipTests=false
```

Or use the profile:
```bash
mvn clean package -Pwith-tests
```

## Test Only
```bash
# Run tests without building
mvn test -Pwith-tests

# Run specific test
mvn test -Pwith-tests -Dtest=NoteTest
```

## Summary

| Command | Tests | Time | Use Case |
|---------|-------|------|----------|
| `mvn clean package` | ❌ Skipped | ~6s | Default - fast builds |
| `mvn clean package -Pwith-tests` | ✅ Run | ~5m | Before commit |
| `mvn clean package -Pproduction` | ❌ Skipped | ~10s | Production deploy |
| `mvn clean compile` | ❌ N/A | ~1s | Syntax check |
| `mvn jetty:run` | ❌ N/A | ∞ | Development |

## Key Points

✅ **Default is FAST** - tests skipped by default
✅ **Opt-in testing** - use `-Pwith-tests` when needed
✅ **No hanging** - 5-minute timeout prevents infinite loops
✅ **Flexible** - override with `-DskipTests=false` if needed

---

For more details, see [BUILD.md](BUILD.md)
