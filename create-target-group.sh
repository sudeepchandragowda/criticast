#!/bin/bash
aws elbv2 create-target-group \
  --name criticast-tg \
  --protocol HTTP \
  --port 8080 \
  --vpc-id vpc-0f72fd0955399891f \
  --target-type ip \
  --health-check-protocol HTTP \
  --health-check-path /actuator/health \
  --health-check-interval-seconds 30 \
  --healthy-threshold-count 2 \
  --unhealthy-threshold-count 3 \
  --region ap-south-1
