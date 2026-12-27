# mini-server

Spring Boot 안의 **Tomcat이 대신해 주던 일**을 밑바닥부터 직접 만들어 보는 프로젝트입니다.
C로 소켓과 프로세스·스레드를 먼저 확인하고, Java로 HTTP 서버를 만듭니다. 웹 프레임워크는 쓰지 않습니다.

과정은 모두 블로그에 정리합니다: [[Server ①] 설계: C로 밑바닥을 보고 Java로 서버를 만든다](https://bblloog.tistory.com/126)

## 직접 확인한 것

- **블로킹 서버는 왜 한 명만 받는가**: 첫 손님의 `read`에서 멈춰 다음 `accept`로 돌아가지 못합니다. C와 Java 모두 결과가 같았습니다.
- **JVM 아래에서 일어나는 일**: `strace`로 보면 `new ServerSocket()` 한 줄이 C와 똑같이 `socket → bind → listen`을 부릅니다.
- **손님 하나 때문에 서버가 끝나는 경우**: 응답을 읽지 않고 끊는 클라이언트로 재현하고 고쳤습니다.
- **버퍼의 효과**: 요청 하나(82바이트)를 읽는 `read` 시스템 콜이 82번에서 1번으로 줄었습니다.

## 진행 상황

| 편 | 내용 | 글 |
|---|---|---|
| ① | 설계와 개발 환경 | [글](https://bblloog.tistory.com/126) |
| ② | C: 블로킹 에코 서버 → fork → pthread | [글](https://bblloog.tistory.com/125) |
| ③ | Java 에코 서버, `strace`로 C와 비교 | [글](https://bblloog.tistory.com/127) |
| ④ | HTTP 파서 | [글](https://bblloog.tistory.com/129) |
| ⑤ | 응답 만들기와 라우팅 | [글](https://bblloog.tistory.com/130) |
| ⑤-2 | 본문 읽기: POST, PUT, DELETE | 진행 중 |
| ⑥ | 정적 파일 서빙, 폼과 리다이렉션 | 예정 |
| ⑦ | DB의 정보를 JSON으로 넘겨주기, 검색 | 예정 |
| ⑧ | 스레드 풀 | 예정 |
| ⑨ | keep-alive와 요청 제한 | 예정 |

글이 코드보다 먼저 올라가기도 합니다. ④편부터의 코드는 글을 따라 `practice/`에 직접 작성한 뒤 `java/`로 정리합니다.

## 폴더 구조

```
c/          운영체제 바로 위의 실험 (에코 서버 세 가지, 생성 비용 측정)
java/       서버 본체 (Gradle, JUnit 5)
practice/   글을 따라 한 단계씩 직접 작성한 코드
```

단계가 끝날 때마다 태그를 답니다: `v0.0` 환경, `v0.1` C 에코 서버, `v0.2` Java 에코 서버

## 실행하기

Docker(Ubuntu 24.04, gcc, JDK 21) 안에서 빌드하고 실행합니다.

```bash
docker build -t mini-server-dev -f setup.dockerfile .
docker run -it --rm -v "$PWD":/work -v gradle-cache:/root/.gradle -p 8080:8080 \
  --cap-add=SYS_PTRACE --security-opt seccomp=unconfined mini-server-dev bash
```

마지막 두 옵션은 `strace`와 `gdb`를 쓰기 위한 개발용 설정입니다.

**HTTP 서버**

```bash
cd /work/practice && java Http.java
```

```bash
curl -i http://localhost:8080/hello     # 다른 터미널에서. 브라우저로 열어도 됩니다
```

**Java 에코 서버와 테스트**

```bash
cd /work/java && ./gradlew test
java -cp build/classes/java/main server.EchoServer
```

**C 에코 서버**

```bash
cd /work/c && make
./echo_block 8080      # 또는 echo_fork, echo_thread
```

에코 서버는 `nc localhost 8080`으로 접속해서 확인합니다.
