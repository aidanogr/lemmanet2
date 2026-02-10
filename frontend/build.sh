#!/bin/bash
# LEMMA NET Build Script
# Provides convenient commands for building the application

set -e  # Exit on error

# Colors for output
GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

echo -e "${BLUE}╔════════════════════════════════════════╗${NC}"
echo -e "${BLUE}║       LEMMA NET Build Script          ║${NC}"
echo -e "${BLUE}╔════════════════════════════════════════╗${NC}"
echo ""

# Parse command line argument
BUILD_TYPE="${1:-quick}"

case "$BUILD_TYPE" in
  quick|q)
    echo -e "${GREEN}🚀 Quick Build (no tests - default)${NC}"
    echo -e "${YELLOW}Running: mvn clean package${NC}"
    echo ""
    mvn clean package
    ;;

  test|t)
    echo -e "${GREEN}🧪 Build with Tests${NC}"
    echo -e "${YELLOW}Running: mvn clean package -Pwith-tests${NC}"
    echo ""
    mvn clean package -Pwith-tests
    ;;

  production|prod|p)
    echo -e "${GREEN}🏭 Production Build (optimized, no tests)${NC}"
    echo -e "${YELLOW}Running: mvn clean package -Pproduction${NC}"
    echo ""
    mvn clean package -Pproduction
    ;;

  compile|c)
    echo -e "${GREEN}⚙️  Compile Only${NC}"
    echo -e "${YELLOW}Running: mvn clean compile${NC}"
    echo ""
    mvn clean compile
    ;;

  run|r)
    echo -e "${GREEN}🌐 Compile and Run Dev Server${NC}"
    echo -e "${YELLOW}Running: mvn clean compile jetty:run${NC}"
    echo ""
    mvn clean compile jetty:run
    ;;

  help|h|--help)
    echo "Usage: ./build.sh [command]"
    echo ""
    echo "Commands:"
    echo "  quick, q        - Quick build without tests (default)"
    echo "  test, t         - Full build with tests"
    echo "  production, p   - Production build with optimizations (no tests)"
    echo "  compile, c      - Compile only (no packaging)"
    echo "  run, r          - Compile and run development server"
    echo "  help, h         - Show this help message"
    echo ""
    echo "Examples:"
    echo "  ./build.sh              # Quick build (no tests)"
    echo "  ./build.sh test         # Build with tests"
    echo "  ./build.sh production   # Production build"
    echo "  ./build.sh run          # Run dev server"
    exit 0
    ;;

  *)
    echo -e "${YELLOW}⚠️  Unknown command: $BUILD_TYPE${NC}"
    echo "Run './build.sh help' for usage information"
    exit 1
    ;;
esac

echo ""
echo -e "${GREEN}✅ Build completed successfully!${NC}"
echo ""

# Show output location
if [ -f "target/lemmanet-frontend-1.0.0-SNAPSHOT.war" ]; then
    echo -e "${BLUE}📦 Output: target/lemmanet-frontend-1.0.0-SNAPSHOT.war${NC}"
    echo -e "${BLUE}📂 JS Files: target/generated/js/classes.js${NC}"
fi
