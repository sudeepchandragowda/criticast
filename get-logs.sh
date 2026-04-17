#!/bin/bash
STREAM=$(aws logs describe-log-streams \
  --log-group-name /ecs/criticast-backend \
  --order-by LastEventTime \
  --descending \
  --max-items 1 \
  --region ap-south-1 \
  --output json | python3 -c "import sys,json; print(json.load(sys.stdin)['logStreams'][0]['logStreamName'])")

echo "Stream: $STREAM"

aws logs get-log-events \
  --log-group-name /ecs/criticast-backend \
  --log-stream-name "$STREAM" \
  --limit 20 \
  --output text \
  --region ap-south-1
