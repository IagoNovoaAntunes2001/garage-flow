#!/usr/bin/env bash
set -euo pipefail

: "${AWS_REGION:?}" "${CLUSTER:?}" "${DB_INSTANCE:?}" "${NAMESPACE:?}" "${IMAGE_REF:?}" "${IMAGE_TAG:?}"
NOTIFICATIONS_ENABLED="${NOTIFICATIONS_ENABLED:-false}"
NOTIFICATION_SQS_QUEUE_URL="${NOTIFICATION_SQS_QUEUE_URL:-not-configured}"
REPLICAS="${REPLICAS:-1}"

aws rds wait db-instance-available --region "$AWS_REGION" --db-instance-identifier "$DB_INSTANCE"
aws eks update-kubeconfig --name "$CLUSTER" --region "$AWS_REGION"
database_host=$(aws rds describe-db-instances --region "$AWS_REGION" --db-instance-identifier "$DB_INSTANCE" --query 'DBInstances[0].Endpoint.Address' --output text)
test -n "$database_host"

render() {
  sed -e "s/homologacao/$NAMESPACE/g" \
    -e "s/replace-with-image-tag/$IMAGE_TAG/g" \
    -e "s/replace-with-rds-host.invalid/$database_host/" \
    -e "s|replace-with-notification-queue-url|$NOTIFICATION_SQS_QUEUE_URL|" \
    -e "s|NOTIFICATIONS_ENABLED: \"false\"|NOTIFICATIONS_ENABLED: \"$NOTIFICATIONS_ENABLED\"|" "$1"
}

render k8s/configmap.yaml | kubectl apply -f -
render k8s/runtime-config.yaml | kubectl apply -f -

if [ "$NAMESPACE" = "homologacao" ]; then
  render k8s/service.yaml | kubectl apply -f -
  render k8s/hpa.yaml | kubectl apply -f -
  render k8s/pdb.yaml | kubectl apply -f -
  render k8s/deployment.yaml > /tmp/deployment.yaml
else
  render k8s/service.yaml | sed -e 's/type: NodePort/type: ClusterIP/' -e '/nodePort:/d' | kubectl apply -f -
  render k8s/deployment.yaml | sed -e "s/replicas: 2/replicas: $REPLICAS/" > /tmp/deployment.yaml
fi
kubectl set image --local -f /tmp/deployment.yaml backend="$IMAGE_REF" -o yaml | kubectl apply -f -

if ! kubectl rollout status deployment/garage-flow -n "$NAMESPACE" --timeout=5m; then
  kubectl rollout undo deployment/garage-flow -n "$NAMESPACE"
  kubectl rollout status deployment/garage-flow -n "$NAMESPACE" --timeout=5m
  exit 1
fi
