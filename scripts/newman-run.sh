#!/usr/bin/env bash
set -euo pipefail

COLL="docs/Health-FHIR-API.postman_collection.json"
ENV="docs/Local-Dev.postman_environment.json"

if ! command -v newman >/dev/null 2>&1; then
  echo "newman not found. Install with: npm i -g newman" >&2
  exit 1
fi

# Get token first (collection handles setting env var via test script)
echo "Running Postman collection with Newman..."
newman run "$COLL" -e "$ENV" --insecure
