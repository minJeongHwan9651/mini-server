/* 1-1단계 (3): 연결마다 스레드 하나 (pthread) */
#include "net.h"

#include <pthread.h>
#include <signal.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#include <sys/socket.h>
#include <unistd.h>

/* 스레드가 실행할 함수. pthread는 void* 하나만 받고 void*를 돌려준다. */
static void *handle_client(void *arg)
{
    int conn_fd = (int)(intptr_t)arg;         /* 포인터 자리에 담아 온 fd 값을 꺼낸다 */

    fprintf(stderr, "[스레드 %lu] fd=%d 담당 시작\n", (unsigned long)pthread_self(), conn_fd);
    echo_loop(conn_fd);
    close(conn_fd);
    fprintf(stderr, "[스레드 %lu] fd=%d 종료\n", (unsigned long)pthread_self(), conn_fd);
    return NULL;
}

int main(int argc, char *argv[])
{
    signal(SIGPIPE, SIG_IGN);   /* 손님 하나 때문에 모든 손님의 서버가 종료되지 않게 */

    int port = port_from_args(argc, argv);
    int listen_fd = make_listen_socket(port);
    fprintf(stderr, "[pthread] 대기 중: 0.0.0.0:%d\n", port);

    for (;;) {
        int conn_fd = accept(listen_fd, NULL, NULL);
        if (conn_fd < 0) {
            perror("accept");
            continue;
        }

        /* &conn_fd(변수의 주소)를 넘기면 안 된다: 새 스레드가 읽기 전에
           다음 accept가 같은 변수를 덮어쓸 수 있다(경쟁 조건). 값 자체를 넘긴다. */
        pthread_t tid;
        int rc = pthread_create(&tid, NULL, handle_client, (void *)(intptr_t)conn_fd);
        if (rc != 0) {
            fprintf(stderr, "pthread_create: %s\n", strerror(rc));
            close(conn_fd);
            continue;
        }
        pthread_detach(tid);                  /* 끝나면 알아서 정리되게 (join 안 함) */
    }
}
