#!/bin/bash
aws elbv2 create-listener \
  --load-balancer-arn arn:aws:elasticloadbalancing:ap-south-1:471112903118:loadbalancer/app/criticast-alb/af20b60bd89fd021 \
  --protocol HTTP \
  --port 80 \
  --default-actions Type=forward,TargetGroupArn=arn:aws:elasticloadbalancing:ap-south-1:471112903118:targetgroup/criticast-tg/5967bf89b191f6cd \
  --region ap-south-1
