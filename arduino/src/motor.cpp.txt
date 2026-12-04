#include <Arduino.h>

#define DIR_PIN 6

// step pins
#define MOTOR_D 7
#define MOTOR_R 8
#define MOTOR_L 9
#define MOTOR_F 10
#define MOTOR_B 11

void setup_pins() {
  pinMode(DIR_PIN, OUTPUT);
  pinMode(MOTOR_D, OUTPUT);
  pinMode(MOTOR_R, OUTPUT);
  pinMode(MOTOR_L, OUTPUT);
  pinMode(MOTOR_F, OUTPUT);
  pinMode(MOTOR_B, OUTPUT);
}

#define DEG360 200*8
#define DEG180 200*4
#define DEG90 200*2


typedef struct {
  // todo
  int motor;
  int dir; // LOW|HIGH
  int steps;
} move_t;


int move_i = 0;
int moves_n = 0;
move_t moves[100];
int step_i = 0;


void add_move(int motor, int dir) {
  move_t* m = &moves[moves_n++];
  m->motor = motor;
  m->dir = dir;
  m->steps = DEG90;
}

void setup() {
  setup_pins();
  Serial.begin(115200);
  delay(1000);
  
  char* rubiks_str = "R B R2 L Fi";
  int max_moves_n = 100;
  char* rubiks_moves[max_moves_n];
  int rubiks_moves_n = split_space(rubiks_str, rubiks_moves, max_moves_n);
  if (rubiks_moves_n > max_moves_n) {
    Serial.println("Too many moves for buffer, some omitted");
    rubiks_moves_n = max_moves_n;
  }

  parse_rubiks_moves(rubiks_moves, rubiks_moves_n);
  
  /*add_move(MOTOR_D, LOW);
  add_move(MOTOR_R, LOW);
  add_move(MOTOR_L, LOW);
  add_move(MOTOR_F, LOW);
  add_move(MOTOR_B, LOW);*/
  
  print_moves();
}

void print_moves() {
  Serial.println("[");
  for (int i = 0; i < moves_n; i++) {
    Serial.print("\t{ motor: ");
    Serial.print(moves[i].motor);
    Serial.print(", dir: ");
    Serial.print(moves[i].dir);
    Serial.print(", steps: ");
    Serial.print(moves[i].steps);
    Serial.println(" },");
  }
  Serial.println("]");
}

void loop() {
  if (moves_n == 0)
    return;

  move_t cur_move = moves[move_i];
  int dir = cur_move.dir;
  int step_pin = cur_move.motor;
  int steps = cur_move.steps;
  
  stepper_tick(dir, step_pin);

  //if (wrap_increment(&step_i, steps))
  //  wrap_increment(&move_i, moves_n);
  
  // wrap_increment(&step_1, steps) && wrap_increment(&move_i, moves_n);

  if (++step_i >= DEG90) {
    step_i = 0;
    if (++move_i >= moves_n) {
      move_i = 0;
    }
  }
}

bool wrap_increment(int* v, int bound) {
  if (++*v >= bound) {
    *v = 0;
    return true;
  }
  return false;
}

void stepper_tick(int dir, int step_pin) {
  digitalWrite(DIR_PIN, dir);
  digitalWrite(step_pin, HIGH);
  delayMicroseconds(1000);
  digitalWrite(step_pin, LOW);
  delayMicroseconds(1000);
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

void parse_rubiks_moves(char* rubiks_moves[], int rubiks_moves_n) {
  moves_n = 0;
  for (int i = 0; i < rubiks_moves_n; i++) {
    int result = parse_rubiks_move(rubiks_moves[i]);
    if (result != 0) {
      // parse error
    }
  }
}

int parse_rubiks_move(char* rubiks_move) {
  int motor;
  bool invert = false;
  bool twice = false;
  
  int len = strlen(rubiks_move);
  if (len == 0 || len > 2)
    return 1; // wrong length
  else if (len == 2) {
    char second = rubiks_move[1];
    if (second == '\'' || second == 'i')
      invert = true;
    else if (second == '2')
      twice = true;
    else
      return 1; // unknown second char
  }

  switch (rubiks_move[0]) {
    //case 'U': motor = 0; break;
    case 'D': motor = MOTOR_D; break;
    case 'R': motor = MOTOR_R; break;
    case 'L': motor = MOTOR_L; break;
    case 'F': motor = MOTOR_F; break;
    case 'B': motor = MOTOR_B; break;
    default:
      return 1; // unknown first char
  }

  for (int i = 0; i < twice ? 2 : 1; i++)
    add_move(motor, invert ? HIGH : LOW);
  
  return 0;
}