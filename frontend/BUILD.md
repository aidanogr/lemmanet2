# LEMMA NET Build Guide

## Quick Start

### Using the Build Script (Recommended)

```bash
# Quick build without tests (default) - ~6 seconds
./build.sh

# Or explicitly
./build.sh quick
```

### Using Maven Directly

```bash
# Quick build without tests
mvn clean package -Pquick

# Build with tests
mvn clean package

# Skip tests using Maven flag
mvn clean package -DskipTests

# Compile only (no packaging)
mvn clean compile
```

## Build Options

### 1. Quick Build (No Tests)
**Fastest option for development builds**

```bash
./build.sh quick
# or
./build.sh q
# or
mvn clean package -Pquick
```

- **Time**: ~6 seconds
- **Tests**: Skipped
- **Output**: `target/lemmanet-frontend-1.0.0-SNAPSHOT.war`
- **Use case**: Regular development, quick iterations

### 2. Full Build (With Tests)
**Runs all tests before packaging**

```bash
./build.sh test
# or
./build.sh t
# or
mvn clean package
```

- **Time**: ~2-5 minutes (depending on test suite)
- **Tests**: All tests run
- **Test timeout**: 5 minutes per test (configurable in pom.xml)
- **Use case**: Pre-commit verification, CI/CD

### 3. Production Build
**Optimized build for production deployment**

```bash
./build.sh production
# or
./build.sh prod
# or
./build.sh p
# or
mvn clean package -Pproduction
```

- **Time**: ~10-15 seconds
- **Tests**: Skipped
- **Optimizations**:
  - JavaScript minification enabled
  - Debug info disabled
  - Source maps disabled
  - Advanced optimization level
- **Use case**: Production deployments

### 4. Compile Only
**Just compile Java to bytecode, no JavaScript generation**

```bash
./build.sh compile
# or
./build.sh c
# or
mvn clean compile
```

- **Time**: ~1-2 seconds
- **Output**: `target/classes/`
- **Use case**: Quick syntax checking

### 5. Development Server
**Compile and run Jetty development server**

```bash
./build.sh run
# or
./build.sh r
# or
mvn clean compile jetty:run
```

- **Time**: Continuous
- **URL**: http://localhost:8080
- **Hot reload**: Enabled (1 second scan interval)
- **Use case**: Active development with live reload

## Build Configuration

### Test Configuration (pom.xml)

```xml
<properties>
    <skipTests>false</skipTests>              <!-- Skip tests by default? -->
    <test.timeout>300</test.timeout>          <!-- Test timeout in seconds -->
</properties>
```

### Test Timeouts

To prevent tests from hanging indefinitely:
- **Per-test timeout**: 5 minutes (configurable via `test.timeout` property)
- **Process exit timeout**: 30 seconds
- **Forked process**: Will be killed if it hangs

Override timeout:
```bash
mvn clean package -Dtest.timeout=600  # 10 minutes
```

## Output Files

After a successful build:

```
target/
├── lemmanet-frontend-1.0.0-SNAPSHOT.war   # Deployable WAR file
├── generated/
│   └── js/
│       ├── classes.js                      # Compiled JavaScript
│       ├── classes.js.map                  # Source maps (dev builds)
│       └── src/                            # Source files (dev builds)
└── classes/                                # Compiled Java classes
```

## Troubleshooting

### Tests Hanging

If tests hang during build:

1. **Use quick build**: `./build.sh quick`
2. **Set timeout**: `mvn clean package -Dtest.timeout=60`
3. **Skip specific test**: `mvn clean package -Dtest=!PerformanceTest`

### Out of Memory

If TeaVM compilation fails with OOM:

```bash
export MAVEN_OPTS="-Xmx2g"
./build.sh quick
```

### Port Already in Use

If Jetty fails to start:

```bash
# Check what's using port 8080
lsof -i :8080

# Kill the process or use a different port
mvn jetty:run -Djetty.http.port=8081
```

## CI/CD Integration

### GitHub Actions Example

```yaml
- name: Build without tests
  run: mvn clean package -Pquick

- name: Run tests separately
  run: mvn test
  continue-on-error: true
```

### GitLab CI Example

```yaml
build:
  script:
    - mvn clean package -Pquick
  artifacts:
    paths:
      - target/*.war
```

## Performance Tips

1. **Development**: Use `./build.sh quick` for fastest builds
2. **Testing**: Run tests separately with `mvn test`
3. **Production**: Use `./build.sh production` for optimized output
4. **Incremental**: Use `mvn compile` for quick syntax checks

## Getting Help

```bash
# Show all available commands
./build.sh help
```

For more information, see the [main README](../README.md).
