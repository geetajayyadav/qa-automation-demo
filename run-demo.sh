#!/bin/bash
# ═══════════════════════════════════════════════════════════
#  QA Automation Demo — One-click runner for Mac/Linux
#  Project: JSR | beyou.atlassian.net
#  Run: chmod +x run-demo.sh && ./run-demo.sh
# ═══════════════════════════════════════════════════════════

set -e

echo ""
echo "═══════════════════════════════════════════════════════════"
echo "  JSR QA Automation Demo — Starting..."
echo "═══════════════════════════════════════════════════════════"
echo ""

# ── Check prerequisites ────────────────────────────────────
if ! command -v java &> /dev/null; then
    echo "❌ Java not found. Install JDK 11+: https://adoptium.net"
    exit 1
fi

if ! command -v mvn &> /dev/null; then
    echo "❌ Maven not found. Install: https://maven.apache.org/download.cgi"
    exit 1
fi

echo "✅ Java: $(java -version 2>&1 | head -1)"
echo "✅ Maven: $(mvn -version 2>&1 | head -1)"
echo ""

# ── Choose mode ────────────────────────────────────────────
echo "Choose execution mode:"
echo "  [1] LambdaTest cloud (recommended for demo)"
echo "  [2] Local headless Chrome"
echo ""
read -p "Enter 1 or 2: " MODE
echo ""

if [ "$MODE" == "1" ]; then
    echo "🚀 Running on LambdaTest..."
    echo "   Dashboard → https://automation.lambdatest.com/timeline"
    echo ""
    mvn clean verify
else
    echo "🖥️  Running locally with headless Chrome..."
    echo ""
    mvn clean verify -DLT_USERNAME=""
fi

echo ""
echo "═══════════════════════════════════════════════════════════"
echo "  Run complete!"
echo "═══════════════════════════════════════════════════════════"
echo ""

# ── Open HTML report ───────────────────────────────────────
REPORT="target/cucumber-reports/report.html"
if [ -f "$REPORT" ]; then
    echo "📊 Opening report..."
    if [[ "$OSTYPE" == "darwin"* ]]; then
        open "$REPORT"
    else
        xdg-open "$REPORT" 2>/dev/null || echo "   Report: $REPORT"
    fi
else
    echo "⚠️  Report not found: $REPORT"
fi

echo ""
echo "── Jira Xray Execution ─────────────────────────────────────"
echo "   https://beyou.atlassian.net/browse/JSR-43"
echo ""
