#!/bin/bash
aws ecs create-service \
  --cluster criticast-cluster \
  --service-name criticast-backend \
  --task-definition criticast-backend:2 \
  --desired-count 1 \
  --launch-type FARGATE \
  --network-configuration "awsvpcConfiguration={subnets=[subnet-06f2b73d3e22a18e5,subnet-0ee07303552fde000,subnet-0cbe944020077a0e8],securityGroups=[sg-0507f685d7a6a8648],assignPublicIp=ENABLED}" \
  --load-balancers "targetGroupArn=arn:aws:elasticloadbalancing:ap-south-1:471112903118:targetgroup/criticast-tg/5967bf89b191f6cd,containerName=criticast-backend,containerPort=8080" \
  --region ap-south-1
