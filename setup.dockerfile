FROM ubuntu:24.04
RUN apt-get update && apt-get install -y --no-install-recommends \
      build-essential cmake git ca-certificates \
      gdb strace iproute2 netcat-openbsd curl \
      openjdk-21-jdk \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /work
