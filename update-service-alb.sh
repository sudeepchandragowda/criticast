#!/bin/bash
# Delete existing service first (scale to 0, then delete)
aws ecs update-service \
  --cluster criticast-cluster \
  --service criticast-backend \
  --desired-count 0 \
  --region ap-south-1 > /dev/null

echo "Waiting for tasks to stop..."
sleep 15

aws ecs delete-service \
  --cluster criticast-cluster \
  --service criticast-backend \
  --region ap-south-1 > /dev/null

echo "Waiting for service to delete..."
sleep 15

# Recreate with ALB
aws ecs create-service \
  --cluster criticast-cluster \
  --service-name criticast-backend \
  --task-definition criticast-backend:2 \
  --desired-count 1 \
  --launch-type FARGATE \
  --network-configuration "awsvpcConfiguration={subnets=[subnet-06f2b73d3e22a18e5,subnet-0ee07303552fde000,subnet-0cbe944020077a0e8],securityGroups=[sg-0507f685d7a6a8648],assignPublicIp=ENABLED}" \
  --load-balancers "targetGroupArn=arn:aws:elasticloadbalancing:ap-south-1:471112903118:targetgroup/criticast-tg/5967bf89b191f6cd,containerName=criticast-backend,containerPort=8080" \
  --region ap-south-1

echo "Done! Service recreated with ALB."
