// instructions.h
#pragma once

typedef struct {
    int motor;
    int dir; // LOW|HIGH
    int steps;
} motor_move_t;

class Instructions {
private:
    void stepper_tick(int dir, int step_pin);

public:
    static const int MAX_MOVES = 100;
    motor_move_t moves[MAX_MOVES];
    int move_i;
    int moves_n;
    int step_i;
    bool done;
    static Instructions* from_rubiks(char *rubiks_str);
    Instructions();
    void add_move(int motor, int dir);
    void tick();
    void print_moves();
};