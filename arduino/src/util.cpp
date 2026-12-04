#include <Arduino.h>

bool wrap_increment(int* v, int bound) {
  if (++*v >= bound) {
    *v = 0;
    return true;
  }
  return false;
}

int split_space(char *str, char **buf, int buf_n) {
  int n = 0;
  char *ptr = strtok(str, " ");
  while (ptr != NULL) {
    if (n < buf_n)
      buf[n] = ptr;
    n++;
    ptr = strtok(NULL, " ");
  }
  return n;
}