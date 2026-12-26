FROM ubuntu:24.04
RUN apt-get update && apt-get install -y --no-install-recommends \
      build-essential cmake git ca-certificates \
      gdb strace iproute2 netcat-openbsd curl \
      openjdk-21-jdk \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /work
# JVM이 한글 로그를 UTF-8로 출력하게 (없으면 ??로 깨진다)
ENV LANG=C.UTF-8
