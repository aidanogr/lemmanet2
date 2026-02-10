#!/bin/bash

# LEMMA NET - Phase 3 Test Runner
# This script runs all unit tests and prepares integration tests

set -e

echo "========================================="
echo "LEMMA NET - Phase 3 Test Suite"
echo "========================================="
echo ""

# Colors
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Track results
TESTS_PASSED=0
TESTS_FAILED=0
START_TIME=$(date +%s)

echo -e "${BLUE}[INFO]${NC} Starting test execution..."
echo ""

# ===== STEP 1: Compile the project =====
echo -e "${BLUE}[STEP 1/4]${NC} Compiling project..."
if mvn clean compile -q; then
    echo -e "${GREEN}✓${NC} Compilation successful"
    TESTS_PASSED=$((TESTS_PASSED + 1))
else
    echo -e "${RED}✗${NC} Compilation failed"
    TESTS_FAILED=$((TESTS_FAILED + 1))
    exit 1
fi
echo ""

# ===== STEP 2: Run unit tests =====
echo -e "${BLUE}[STEP 2/4]${NC} Running unit tests..."
if mvn test -q 2>&1 | tee test-output.log; then
    # Parse test results
    if grep -q "BUILD SUCCESS" test-output.log; then
        echo -e "${GREEN}✓${NC} All unit tests passed"
        TESTS_PASSED=$((TESTS_PASSED + 1))

        # Extract test counts if available
        if grep -q "Tests run:" test-output.log; then
            TEST_SUMMARY=$(grep "Tests run:" test-output.log | tail -1)
            echo -e "${BLUE}   ${TEST_SUMMARY}${NC}"
        fi
    else
        echo -e "${RED}✗${NC} Some unit tests failed"
        TESTS_FAILED=$((TESTS_FAILED + 1))

        # Show failures
        if grep -q "FAILURE!" test-output.log; then
            echo -e "${RED}   Failed tests:${NC}"
            grep "FAILURE!" test-output.log | sed 's/^/   /'
        fi
    fi
else
    echo -e "${RED}✗${NC} Unit tests failed to run"
    TESTS_FAILED=$((TESTS_FAILED + 1))
fi
echo ""

# ===== STEP 3: Build project =====
echo -e "${BLUE}[STEP 3/4]${NC} Building project with TeaVM..."
if mvn package -DskipTests -q; then
    echo -e "${GREEN}✓${NC} Build successful"
    TESTS_PASSED=$((TESTS_PASSED + 1))

    # Check for generated JavaScript
    if [ -f "target/lemmanet-frontend-1.0.0-SNAPSHOT/js/classes.js" ]; then
        SIZE=$(du -h "target/lemmanet-frontend-1.0.0-SNAPSHOT/js/classes.js" | cut -f1)
        echo -e "${GREEN}   Generated JavaScript: ${SIZE}${NC}"
    fi
else
    echo -e "${RED}✗${NC} Build failed"
    TESTS_FAILED=$((TESTS_FAILED + 1))
fi
echo ""

# ===== STEP 4: Prepare integration tests =====
echo -e "${BLUE}[STEP 4/4]${NC} Preparing integration tests..."

# Copy test.html to target directory
if [ -f "src/test/resources/test.html" ]; then
    mkdir -p target/test-integration
    cp src/test/resources/test.html target/test-integration/
    echo -e "${GREEN}✓${NC} Integration test page prepared"
    echo -e "${YELLOW}   Integration tests available at: target/test-integration/test.html${NC}"
    TESTS_PASSED=$((TESTS_PASSED + 1))
else
    echo -e "${YELLOW}!${NC} Integration test page not found"
fi
echo ""

# ===== GENERATE TEST REPORT =====
END_TIME=$(date +%s)
DURATION=$((END_TIME - START_TIME))

echo "========================================="
echo "Test Summary"
echo "========================================="
echo -e "Total Steps:    $((TESTS_PASSED + TESTS_FAILED))"
echo -e "${GREEN}Passed:${NC}         ${TESTS_PASSED}"
echo -e "${RED}Failed:${NC}         ${TESTS_FAILED}"
echo -e "Duration:       ${DURATION}s"
echo ""

# Detailed test breakdown
echo "========================================="
echo "Detailed Results"
echo "========================================="
echo ""

echo -e "${BLUE}Unit Tests:${NC}"
if [ -f "test-output.log" ]; then
    # Extract test class results
    echo "  Attachment Tests:"
    if grep -q "AttachmentTest" test-output.log; then
        grep "AttachmentTest" test-output.log | sed 's/^/    /'
    fi

    echo "  UndoNode Tests:"
    if grep -q "UndoNodeTest" test-output.log; then
        grep "UndoNodeTest" test-output.log | sed 's/^/    /'
    fi

    echo "  UndoTree Tests:"
    if grep -q "UndoTreeTest" test-output.log; then
        grep "UndoTreeTest" test-output.log | sed 's/^/    /'
    fi

    echo "  LaTeXShortcuts Tests:"
    if grep -q "LaTeXShortcutsTest" test-output.log; then
        grep "LaTeXShortcutsTest" test-output.log | sed 's/^/    /'
    fi

    echo "  CommandRegistry Tests:"
    if grep -q "CommandRegistryTest" test-output.log; then
        grep "CommandRegistryTest" test-output.log | sed 's/^/    /'
    fi
fi
echo ""

# ===== NEXT STEPS =====
echo "========================================="
echo "Next Steps"
echo "========================================="
echo ""
echo "1. Run integration tests in browser:"
echo "   - Start server: mvn jetty:run"
echo "   - Open: http://localhost:8080/../test-integration/test.html"
echo ""
echo "2. Or open the test page directly:"
echo "   - file://$(pwd)/target/test-integration/test.html"
echo ""
echo "3. Run manual tests:"
echo "   - Command Palette: Ctrl+P"
echo "   - Attachments: Upload files"
echo "   - LaTeX: Type \$x^2\$"
echo "   - Undo/Redo: Ctrl+Z, Ctrl+Shift+Z, Ctrl+T"
echo ""

# ===== FINAL STATUS =====
if [ $TESTS_FAILED -eq 0 ]; then
    echo -e "${GREEN}=========================================${NC}"
    echo -e "${GREEN}✓ ALL TESTS PASSED${NC}"
    echo -e "${GREEN}=========================================${NC}"
    exit 0
else
    echo -e "${RED}=========================================${NC}"
    echo -e "${RED}✗ SOME TESTS FAILED${NC}"
    echo -e "${RED}=========================================${NC}"
    exit 1
fi
