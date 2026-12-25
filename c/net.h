#ifndef NET_H
#define NET_H

#define DEFAULT_PORT 8080

/* 포트 번호를 받아 listen 상태의 소켓 fd를 돌려준다. 실패하면 프로그램을 끝낸다. */
int make_listen_socket(int port);

/* conn_fd로 받은 바이트를 그대로 돌려준다. 상대가 닫거나 오류가 나면 돌아온다. */
void echo_loop(int conn_fd);

/* 명령줄 인자에서 포트 번호를 읽는다. 없으면 DEFAULT_PORT. */
int port_from_args(int argc, char *argv[]);

#endif
