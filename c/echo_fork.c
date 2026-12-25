/* 1-1단계 (2): 연결마다 프로세스 하나 (fork) */
#include "net.h"

#include <signal.h>
#include <stdio.h>
#include <sys/socket.h>
#include <unistd.h>

int main(int argc, char *argv[])
{
    signal(SIGPIPE, SIG_IGN);   /* 끊긴 상대에게 써도 서버가 종료되지 않게 (write가 -1을 돌려준다) */
    signal(SIGCHLD, SIG_IGN);   /* 끝난 자식을 커널이 바로 거둬 가게 (좀비 방지) */

    int port = port_from_args(argc, argv);
    int listen_fd = make_listen_socket(port);
    fprintf(stderr, "[fork] 부모 %d 대기 중: 0.0.0.0:%d\n", getpid(), port);

    for (;;) {
        int conn_fd = accept(listen_fd, NULL, NULL);
        if (conn_fd < 0) {
            perror("accept");
            continue;
        }

        pid_t pid = fork();
        if (pid < 0) {
            perror("fork");
            close(conn_fd);
            continue;
        }

        if (pid == 0) {                       /* ---- 자식 프로세스 ---- */
            close(listen_fd);                 /* 자식은 새 손님을 받지 않는다 */
            fprintf(stderr, "[자식 %d] fd=%d 담당 시작\n", getpid(), conn_fd);
            echo_loop(conn_fd);
            close(conn_fd);
            fprintf(stderr, "[자식 %d] 종료\n", getpid());
            _exit(0);                         /* 부모에게서 복사한 출력 버퍼를 비우지 않고 끝낸다 */
        }

        /* ---- 부모 프로세스 ---- */
        close(conn_fd);                       /* 손님은 자식이 맡았으니 부모 쪽 사본은 닫는다 */
    }
}
