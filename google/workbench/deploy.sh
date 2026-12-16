#!/bin/bash
set -eo pipefail

# Deploys the BoxLang function to Google Cloud Functions (Gen 2).
#
# Usage:
#   FUNCTION_NAME=my-boxlang-function ./workbench/deploy.sh
#
# Optional environment variables:
#   GCP_REGION      Region to deploy to (default: us-central1)
#   DEPLOY_ZIP      Deploy a specific ZIP instead of the one the build produced
#
# The ZIP is whichever one the build produced:
#   BRANCH=main ./gradlew clean shadowJar buildLambdaZip -> boxlang-google-function-project-<version>.zip           (release)
#   ./gradlew clean shadowJar buildLambdaZip             -> boxlang-google-function-project-<version>-snapshot.zip  (development)
# A release ZIP wins if both exist.

FUNCTION_NAME=${FUNCTION_NAME:-}
GCP_REGION=${GCP_REGION:-us-central1}
DIST=build/distributions

if [ -z "$FUNCTION_NAME" ]; then
    echo "❌ Error: FUNCTION_NAME is required, e.g. FUNCTION_NAME=my-boxlang-function ./workbench/deploy.sh"
    exit 1
fi

# Run from the project root, wherever the script is called from
cd "$(dirname "$0")/.."

if [ -n "$DEPLOY_ZIP" ]; then
    ZIP_FILE="$DEPLOY_ZIP"
else
    ZIP_FILE=$(ls $DIST/boxlang-google-function-project-*.zip 2>/dev/null | grep -v -- '-snapshot\.zip$' | head -n 1 || true)
    if [ -z "$ZIP_FILE" ]; then
        ZIP_FILE=$(ls $DIST/boxlang-google-function-project-*-snapshot.zip 2>/dev/null | head -n 1 || true)
    fi
fi

if [ -z "$ZIP_FILE" ] || [ ! -f "$ZIP_FILE" ]; then
    echo "❌ Error: No deployment ZIP found in $DIST."
    echo "   Run './gradlew clean shadowJar buildLambdaZip' (development) or"
    echo "   'BRANCH=main ./gradlew clean shadowJar buildLambdaZip' (release) first."
    exit 1
fi

case "$ZIP_FILE" in
    *-snapshot.zip) echo "🧪 Deploying development build: $(basename "$ZIP_FILE")" ;;
    *)              echo "🏷️  Deploying release build: $(basename "$ZIP_FILE")" ;;
esac

echo "🚀 Deploying $FUNCTION_NAME to $GCP_REGION"

gcloud functions deploy "$FUNCTION_NAME" \
    --gen2 \
    --runtime=java21 \
    --region="$GCP_REGION" \
    --entry-point=ortus.boxlang.runtime.gcp.FunctionRunner \
    --trigger-http \
    --allow-unauthenticated \
    --source="$ZIP_FILE"
