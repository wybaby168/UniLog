#!/usr/bin/env sh
set -eu
if command -v mvn >/dev/null 2>&1; then
  exec mvn "$@"
fi
cat >&2 <<'EOF'
Maven was not found on PATH.
Install Maven 3.8.6+ from the company artifact repository, or run this project in the supplied CI container/toolchain.
This launcher deliberately does not download unsigned build tools from the Internet.
EOF
exit 127
