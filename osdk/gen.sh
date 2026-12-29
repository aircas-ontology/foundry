#!/usr/bin/env bash
# 从 osdk/openapi.json 重新生成 Java / Python SDK。
# 依赖: node（归一 tag）、java 11+（跑 openapi-generator 7.19.0，首次会自动下载 jar 到 osdk/.tools/）。
# 手写的薄封装 osdk/java/.../osdk/client/ 与 osdk/python/foundry_osdk/client.py 在重新生成时会被保留。
set -euo pipefail

cd "$(dirname "$0")"

GEN_VERSION="7.19.0"
GEN_JAR=".tools/openapi-generator-cli-${GEN_VERSION}.jar"
GEN_URL="https://repo1.maven.org/maven2/org/openapitools/openapi-generator-cli/${GEN_VERSION}/openapi-generator-cli-${GEN_VERSION}.jar"

JAVA_BIN="java"
if [ -n "${JAVA_HOME:-}" ] && [ -x "${JAVA_HOME}/bin/java" ]; then
  JAVA_BIN="${JAVA_HOME}/bin/java"
fi

if [ ! -f "${GEN_JAR}" ]; then
  echo "downloading ${GEN_URL}"
  mkdir -p .tools
  curl -fL -o "${GEN_JAR}" "${GEN_URL}"
fi

rm -rf .build
mkdir -p .build
node prepare-spec.cjs openapi.json .build/sdk-spec.json

# ---- Java SDK ----
"${JAVA_BIN}" -jar "${GEN_JAR}" generate \
  -i .build/sdk-spec.json \
  -g java \
  -o .build/java \
  --skip-validate-spec \
  --global-property apiTests=false,modelTests=false,apiDocs=false,modelDocs=false \
  --additional-properties=library=okhttp-gson,useJakartaEe=true,java8=true,serializationLibrary=gson,groupId=com.aircas.ptr.foundry,artifactId=foundry-osdk,artifactVersion=1.0.0,invokerPackage=com.aircas.ptr.foundry.osdk,apiPackage=com.aircas.ptr.foundry.osdk.api,modelPackage=com.aircas.ptr.foundry.osdk.model,hideGenerationTimestamp=true
# 去掉生成器附带的 CI / gradle / 元数据样板，只保留 Maven 工程
rm -rf .build/java/.github .build/java/.travis.yml .build/java/.openapi-generator .build/java/.openapi-generator-ignore \
  .build/java/api .build/java/build.gradle .build/java/build.sbt .build/java/git_push.sh .build/java/gradle \
  .build/java/gradle.properties .build/java/gradlew .build/java/gradlew.bat .build/java/settings.gradle \
  .build/java/src/main/AndroidManifest.xml .build/java/README.md
CLIENT_SRC="java/src/main/java/com/aircas/ptr/foundry/osdk/client"
if [ -d "${CLIENT_SRC}" ]; then
  mkdir -p .build/keep && cp -r "${CLIENT_SRC}" .build/keep/client
fi
rm -rf java && mv .build/java java
if [ -d .build/keep/client ]; then
  mkdir -p java/src/main/java/com/aircas/ptr/foundry/osdk
  cp -r .build/keep/client "${CLIENT_SRC}"
fi

# ---- Python SDK ----
"${JAVA_BIN}" -jar "${GEN_JAR}" generate \
  -i .build/sdk-spec.json \
  -g python \
  -o .build/python \
  --skip-validate-spec \
  --global-property apiTests=false,modelTests=false,apiDocs=false,modelDocs=false \
  --additional-properties=packageName=foundry_osdk,projectName=foundry-osdk,packageVersion=1.0.0,hideGenerationTimestamp=true
rm -rf .build/python/.github .build/python/.gitlab-ci.yml .build/python/.travis.yml .build/python/.openapi-generator \
  .build/python/.openapi-generator-ignore .build/python/git_push.sh .build/python/test-requirements.txt \
  .build/python/tox.ini .build/python/README.md
if [ -f python/foundry_osdk/client.py ]; then
  mkdir -p .build/keep && cp python/foundry_osdk/client.py .build/keep/client.py
fi
rm -rf python && mv .build/python python
# 保留手写薄封装（openapi-generator 的 FILES 里没有 client.py，重建后需补回）
if [ -f .build/keep/client.py ]; then
  cp .build/keep/client.py python/foundry_osdk/client.py
fi

rm -rf .build
echo "done: osdk/java, osdk/python"
