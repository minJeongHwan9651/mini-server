/* 1-1단계 (1): 블로킹 에코 서버. 한 번에 손님 한 명만 상대한다. */
#include "net.h"

#include <arpa/inet.h>
#include <netinet/in.h>
#include <stdio.h>
#include <sys/socket.h>
#include <unistd.h>

int main(int argc, char *argv[])
{
    int port = port_from_args(argc, argv);
    int listen_fd = make_listen_socket(port);
    fprintf(stderr, "[블로킹] 대기 중: 0.0.0.0:%d\n", port);

    for (;;) {
        /* 4. 연결 하나를 꺼낸다. 올 때까지 여기서 멈춘다(블로킹). */
        struct sockaddr_in client;
        socklen_t len = sizeof(client);
        int conn_fd = accept(listen_fd, (struct sockaddr *)&client, &len);
        if (conn_fd < 0) {
            perror("accept");
            continue;
        }

        char ip[INET_ADDRSTRLEN];
        inet_ntop(AF_INET, &client.sin_addr, ip, sizeof(ip));
        fprintf(stderr, "접속: %s:%d (fd=%d)\n", ip, ntohs(client.sin_port), conn_fd);

        /* 5. 이 손님이 끝날 때까지 다른 손님은 accept 대기열에서 기다린다 */
        echo_loop(conn_fd);

        /* 6. 연결 닫기 */
        close(conn_fd);
        fprintf(stderr, "종료: %s:%d\n", ip, ntohs(client.sin_port));
    }
}
