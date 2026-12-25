#include "net.h"

#include <arpa/inet.h>
#include <netinet/in.h>
#include <stdio.h>
#include <stdlib.h>
#include <sys/socket.h>
#include <unistd.h>

int make_listen_socket(int port)
{
    /* 1. 소켓 만들기: IPv4 + TCP */
    int listen_fd = socket(AF_INET, SOCK_STREAM, 0);
    if (listen_fd < 0) {
        perror("socket");
        exit(1);
    }

    /* 서버를 껐다 바로 켜도 "Address already in use"가 나지 않게 */
    int opt = 1;
    if (setsockopt(listen_fd, SOL_SOCKET, SO_REUSEADDR, &opt, sizeof(opt)) < 0)
        perror("setsockopt");

    /* 2. 주소 붙이기: 모든 인터페이스(0.0.0.0)의 port번 */
    struct sockaddr_in addr = {0};
    addr.sin_family = AF_INET;
    addr.sin_addr.s_addr = htonl(INADDR_ANY);
    addr.sin_port = htons(port);
    if (bind(listen_fd, (struct sockaddr *)&addr, sizeof(addr)) < 0) {
        perror("bind");
        exit(1);
    }

    /* 3. 연결 요청을 받을 준비 (accept 대기열 길이 16) */
    if (listen(listen_fd, 16) < 0) {
        perror("listen");
        exit(1);
    }
    return listen_fd;
}

void echo_loop(int conn_fd)
{
    char buf[1024];
    for (;;) {
        ssize_t n = read(conn_fd, buf, sizeof(buf));
        if (n <= 0)                  /* 0: 상대가 닫음, -1: 오류 */
            return;

        ssize_t sent = 0;
        while (sent < n) {           /* write는 일부만 보낼 수도 있다 */
            ssize_t w = write(conn_fd, buf + sent, n - sent);
            if (w < 0) {
                perror("write");
                return;              /* 연결이 망가졌으면 이 손님은 끝 */
            }
            sent += w;
        }
    }
}

int port_from_args(int argc, char *argv[])
{
    if (argc < 2)
        return DEFAULT_PORT;
    int port = atoi(argv[1]);
    if (port <= 0 || port > 65535) {
        fprintf(stderr, "포트 번호가 올바르지 않습니다: %s\n", argv[1]);
        exit(1);
    }
    return port;
}
