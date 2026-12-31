#!/usr/bin/env bash
set -euo pipefail

# Prints real ReelSeries download counts and 14-day GitHub traffic stats
# with zero in-app tracking. Requires GitHub CLI (gh).

REPO="${GITHUB_REPO:-ash-negee/reelseries-android}"

if ! command -v gh >/dev/null 2>&1; then
  echo "Error: gh CLI not found. Install https://cli.github.com/" >&2
  exit 1
fi

echo "=== ReelSeries Stats ($REPO) ==="
echo

gh repo view "$REPO" --json stargazerCount,forkCount,issues,pushedAt \
  --template 'Stars: {{.stargazerCount}} | Forks: {{.forkCount}} | Last push: {{.pushedAt}}
'

echo
echo "--- Release APK Downloads ---"
gh api "repos/$REPO/releases" --paginate --jq '
  .[] | select(.draft == false) |
  .tag_name as $t |
  (.assets[] | select(.name | endswith(".apk")) | "\($t)\t\(.download_count)\t\(.name)")
' | awk -F'\t' '
  BEGIN { printf "%-10s %10s  %s\n", "VERSION", "DOWNLOADS", "ASSET" }
  { printf "%-10s %10d  %s\n", $1, $2, $3; total += $2 }
  END { printf "%-10s %10d\n", "TOTAL", total }
'

echo
echo "--- GitHub Traffic (Last 14 Days, requires push access) ---"
gh api "repos/$REPO/traffic/views" --jq '"Views:  \(.count) total (\(.uniques) unique)"' 2>/dev/null || echo "Views:  (unavailable — needs repo push permission)"
gh api "repos/$REPO/traffic/clones" --jq '"Clones: \(.count) total (\(.uniques) unique)"' 2>/dev/null || echo "Clones: (unavailable — needs repo push permission)"
