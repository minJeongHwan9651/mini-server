/* fork와 pthread_create를 각각 N번 해서 하나 만드는 데 걸리는 평균 시간을 잰다. */
#include <pthread.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/wait.h>
#include <time.h>
#include <unistd.h>

#define N 1000

static double now_us(void)
{
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return ts.tv_sec * 1e6 + ts.tv_nsec / 1e3;
}

static void *nothing(void *arg) { return arg; }

int main(int argc, char *argv[])
{
    /* 부모 메모리 크기에 따라 fork 비용이 어떻게 변하는지 보기 위해 MB 단위로 메모리를 잡아 둘 수 있다 */
    size_t mb = argc > 1 ? (size_t)atoi(argv[1]) : 0;
    char *big = NULL;
    if (mb > 0) {
        big = malloc(mb << 20);
        memset(big, 1, mb << 20);             /* 실제로 써서 페이지를 만들어 둔다 */
    }

    double t0 = now_us();
    for (int i = 0; i < N; i++) {
        pid_t pid = fork();
        if (pid == 0) _exit(0);               /* 자식은 바로 끝 */
        waitpid(pid, NULL, 0);
    }
    double t1 = now_us();
    for (int i = 0; i < N; i++) {
        pthread_t tid;
        pthread_create(&tid, NULL, nothing, NULL);
        pthread_join(tid, NULL);
    }
    double t2 = now_us();

    printf("부모 메모리 %zuMB 기준, %d번 평균\n", mb, N);
    printf("  fork + 종료 대기          : %7.1f us\n", (t1 - t0) / N);
    printf("  pthread_create + join     : %7.1f us\n", (t2 - t1) / N);
    printf("  → fork가 약 %.0f배 느림\n", (t1 - t0) / (t2 - t1));
    free(big);
    return 0;
}
