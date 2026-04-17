#!/bin/bash
TASK_ARN=$(aws ecs list-tasks --cluster criticast-cluster --query 'taskArns[0]' --output text --region ap-south-1)
echo "Task: $TASK_ARN"

ENI=$(aws ecs describe-tasks --cluster criticast-cluster --tasks "$TASK_ARN" \
  --query 'tasks[0].attachments[0].details[?name==`networkInterfaceId`].value' \
  --output text --region ap-south-1)
echo "ENI: $ENI"

aws ec2 describe-network-interfaces \
  --network-interface-ids "$ENI" \
  --query 'NetworkInterfaces[0].{publicIp:Association.PublicIp,privateIp:PrivateIpAddress,groups:Groups[*].GroupId}' \
  --region ap-south-1
