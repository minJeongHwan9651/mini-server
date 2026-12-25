CC      = gcc
CFLAGS  = -Wall -Wextra -O2 -g
LDLIBS  = -pthread

TARGETS = echo_block echo_fork echo_thread bench_create client_flood

all: $(TARGETS)

echo_block: echo_block.o net.o
echo_fork: echo_fork.o net.o
echo_thread: echo_thread.o net.o
bench_create: bench_create.o
client_flood: client_flood.o

%.o: %.c net.h
	$(CC) $(CFLAGS) -c $<

clean:
	rm -f *.o $(TARGETS)

.PHONY: all clean
