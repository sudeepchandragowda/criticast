#!/bin/bash
aws elbv2 create-load-balancer \
  --name criticast-alb \
  --subnets subnet-06f2b73d3e22a18e5 subnet-0ee07303552fde000 subnet-0cbe944020077a0e8 \
  --security-groups sg-0e2142f73d003a618 \
  --scheme internet-facing \
  --type application \
  --ip-address-type ipv4 \
  --region ap-south-1
