#!/bin/sh
# ----------------------------------------------------------------------------
# Licensed to the Apache Software Foundation (ASF) under one
# or more contributor license agreements.  See the NOTICE file
# distributed with this work for additional information
# regarding copyright ownership.  The ASF licenses this file
# to you under the Apache License, Version 2.0 (the
# "License"); you may not use this file except in compliance
# with the License.  You may obtain a copy of the License at
#
#    http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing,
# software distributed under the License is distributed on an
# "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
# KIND, either express or implied.  See the License for the
# specific language governing permissions and limitations
# under the License.
# ----------------------------------------------------------------------------

# ----------------------------------------------------------------------------
# Apache Maven Wrapper startup batch script, version 3.3.2
#
# Optional ENV vars:
# ------------------
#   JAVA_HOME - location of a JDK home dir, required when JAVA is not on the PATH
#   MAVEN_OPTS - parameters passed to the Java VM when running Maven
#     e.g., to debug Maven itself, use
#       set MAVEN_OPTS=-Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=y,address=8000
#   MAVEN_SKIP_RC - flag to disable loading of mavenrc files
# ----------------------------------------------------------------------------

if [ -z "$MAVEN_SKIP_RC" ]; then
  if [ -f /usr/local/etc/mavenrc ]; then
    . /usr/local/etc/mavenrc
  fi
  if [ -f /etc/mavenrc ]; then
    . /etc/mavenrc
  fi
  if [ -f "$HOME/.mavenrc" ]; then
    . "$HOME/.mavenrc"
  fi
fi

# OS specific support.  $var _must_ be set to either true or false.
cygwin=false
darwin=false
mingw=false
case "$(uname)" in
  CYGWIN*) cygwin=true ;;
  MINGW*) mingw=true ;;
  Darwin*) darwin=true ;;
esac

## Path to Maven properties file, currently ~/.m2/maven.config
MAVEN_PROJECTBASEDIR=${MAVEN_BASEDIR:-"$(pwd)"}

if [ -z "$MAVEN_PROJECTBASEDIR" ]; then
  MAVEN_PROJECTBASEDIR="$(pwd)"
fi

export MAVEN_PROJECTBASEDIR

wrapperJarPath="$MAVEN_PROJECTBASEDIR/.mvn/wrapper/maven-wrapper.jar"
if [ -r "$wrapperJarPath" ]; then
  wrapperExecutable="$JAVA_HOME/bin/java"
  if [ -z "$JAVA_HOME" ]; then
    wrapperExecutable="java"
  fi
fi

MAVEN_WRAPPER_PROPERTIES="$MAVEN_PROJECTBASEDIR/.mvn/wrapper/maven-wrapper.properties"

if [ -r "$MAVEN_WRAPPER_PROPERTIES" ]; then
  . "$MAVEN_WRAPPER_PROPERTIES" 2>/dev/null
fi

WRAPPER_LAUNCHER="org.apache.maven.wrapper.MavenWrapperMain"

# shellcheck disable=SC2154
distributionUrl="${distributionUrl:-https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.9/apache-maven-3.9.9-bin.zip}"

MAVEN_USER_HOME="${MAVEN_USER_HOME:-${HOME}/.m2}"
MAVEN_WRAPPER_DIR="$MAVEN_USER_HOME/wrapper/dists"

distributionUrlName="${distributionUrl##*/}"
distributionUrlNameMain="${distributionUrlName%.*}"
distributionUrlZipFile="$MAVEN_WRAPPER_DIR/${distributionUrlNameMain}/${distributionUrlName}"

if [ ! -d "$MAVEN_WRAPPER_DIR/${distributionUrlNameMain}" ]; then
  mkdir -p "$MAVEN_WRAPPER_DIR/${distributionUrlNameMain}"
fi

if [ ! -f "$distributionUrlZipFile" ]; then
  echo "Downloading $distributionUrl to $distributionUrlZipFile"
  if command -v wget > /dev/null 2>&1; then
    wget -q "$distributionUrl" -O "$distributionUrlZipFile"
  elif command -v curl > /dev/null 2>&1; then
    curl -s -L "$distributionUrl" -o "$distributionUrlZipFile"
  else
    echo "ERROR: neither wget nor curl is available" >&2
    exit 1
  fi
fi

MAVEN_HOME="$MAVEN_WRAPPER_DIR/${distributionUrlNameMain}"

if [ ! -d "$MAVEN_HOME/${distributionUrlNameMain}/bin" ]; then
  unzip -qq "$distributionUrlZipFile" -d "$MAVEN_HOME"
fi

MAVEN_CMD="$MAVEN_HOME/${distributionUrlNameMain}/bin/mvn"

if [ ! -f "$MAVEN_CMD" ]; then
  # Fallback: look for the unzipped folder inside
  MAVEN_CMD=$(find "$MAVEN_HOME" -name "mvn" -type f | head -1)
fi

if [ -z "$MAVEN_CMD" ]; then
  echo "ERROR: Maven binary not found in $MAVEN_HOME" >&2
  exit 1
fi

exec "$MAVEN_CMD" "$@"
