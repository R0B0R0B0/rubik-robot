#pragma once

typedef struct {
    uint8_t motor;
    int8_t multiplier;
} motor_move_t;

class Instructions {
private:
    void set_enabled_motor(int step_pin);
    void stepper_tick(int dir, int step_pin);

public:
    static const int MAX_MOVES = 150;
    motor_move_t moves[MAX_MOVES];
    int move_i;
    int moves_n;
    int step_i;
    bool step_done;
    bool done;
    void from_rubiks(char *rubiks_str);
    Instructions();
    void reset();
    void add_move(int motor, int multiplier);
    void tick();
    void print_moves();
};