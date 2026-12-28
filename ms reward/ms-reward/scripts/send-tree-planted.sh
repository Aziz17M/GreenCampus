#!/usr/bin/env bash
# Simule un evenement TreePlanted (normalement publie par ms-campaign) dans le Kafka du docker-compose local.
# Usage : ./scripts/send-tree-planted.sh [volunteerId] [campaignId] [treesPlanted]
set -euo pipefail

VOLUNTEER_ID="${1:-1}"
CAMPAIGN_ID="${2:-1}"
TREES="${3:-5}"

PAYLOAD=$(printf '{"volunteerId":%s,"campaignId":%s,"treesPlanted":%s}' "$VOLUNTEER_ID" "$CAMPAIGN_ID" "$TREES")
echo "Envoi de TreePlanted sur le topic tree-planted : $PAYLOAD"
printf '%s\n' "$PAYLOAD" | docker compose exec -T kafka \
  /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic tree-planted
