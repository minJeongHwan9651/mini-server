/* 실험용 클라이언트: 데이터를 많이 보내고, 응답은 읽지 않은 채 바로 끊는다.
   SIGPIPE를 무시하지 않은 서버(echo_block)가 어떻게 되는지 확인한다. */
#include <arpa/inet.h>
#include <netinet/in.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/socket.h>
#include <unistd.h>

int main(int argc, char *argv[])
{
    int port = argc > 1 ? atoi(argv[1]) : 8080;
    int fd = socket(AF_INET, SOCK_STREAM, 0);
    struct sockaddr_in addr = {0};
    addr.sin_family = AF_INET;
    addr.sin_port = htons(port);
    inet_pton(AF_INET, "127.0.0.1", &addr.sin_addr);
    if (connect(fd, (struct sockaddr *)&addr, sizeof(addr)) < 0) {
        perror("connect");
        return 1;
    }

    static char buf[2 * 1024 * 1024];
    memset(buf, 'x', sizeof(buf));
    ssize_t n = write(fd, buf, sizeof(buf));  /* 2MB 보내기 */
    printf("보낸 바이트: %zd, 응답은 읽지 않고 끊음\n", n);
    close(fd);
    return 0;
}
