#!/bin/bash

set -e

export VERSION=$1
export USER_NAME=$2
export USER_PASSWORD=$3
export IMAGE_REPOSITORY_URL=$4
export IMAGE_NAME=$5
export SIGNER_SECRET=$6
export APP_NAME=$7
export APP_DOMAIN=$8
export AUTH_SERVER="https://auth.$APP_NAME.$APP_DOMAIN/auth"

mkdir -p /tmp/app-images

#if ! tar -tf /tmp/app-images/app-$VERSION.tar &> /dev/null; then
#  rm /tmp/app-images/app-$VERSION.tar
#fi

if [[ ! -f "/tmp/app-images/app-$VERSION.tar" ]]; then
    DL_URL=$IMAGE_REPOSITORY_URL/$IMAGE_NAME-docker/$VERSION/$IMAGE_NAME-docker-$VERSION-amd64.tar
    echo "Downloading from: $DL_URL"
    curl -u $USER_NAME:$USER_PASSWORD $DL_URL -o /tmp/app-images/app-$VERSION.tar
fi

# Test if running instance is present
INSTANCE_RUNNING=$(docker ps | grep $IMAGE_NAME | sed -e 's/^[[:space:]]*//')
INSTANCE_EXIST=$(docker ps -a | grep $IMAGE_NAME | sed -e 's/^[[:space:]]*//')
if [ ! -z "$INSTANCE_RUNNING" ]; then
  echo "Instance is running, stopping..."
  docker stop $IMAGE_NAME
fi
if [ ! -z "$INSTANCE_EXIST" ]; then
  echo "Instance exists, remove..."
  docker rm $IMAGE_NAME
fi
docker load --input /tmp/app-images/app-$VERSION.tar
docker run --restart=always \
  -d --name $IMAGE_NAME \
  -p 8181:8181 \
  -e JUDO_PLATFORM_KEYCLOAK_AUTH_SERVER_URL=$AUTH_SERVER \
  -e JUDO_PLATFORM_KEYCLOAK_DEFAULT_PASSWORD_POLICY=SAME_EMAIL \
  -e JUDO_PLATFORM_FILESTORE=filesystem \
  -e JUDO_PLATFORM_IDENTIFIER_SIGNER_SECRET=$SIGNER_SECRET \
  $IMAGE_NAME \
  --entrypoint "/${APP_NAME}/bin/karaf run clean"
