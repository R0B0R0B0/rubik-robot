#include <Arduino.h>

#include "instructions.h"
#include "util.h"
#include "macros.h"

const int Instructions::MAX_MOVES;

static int parse_rubiks_move(char* rubiks_move, Instructions *ins);

static void parse_rubiks_str(char* rubiks_str, Instructions *ins);

void Instructions::stepper_tick(int dir, int step_pin) {
    digitalWrite(DIR_PIN, dir);
    digitalWrite(step_pin, HIGH);
    delayMicroseconds(1000);
    digitalWrite(step_pin, LOW);
    delayMicroseconds(1000);
}

Instructions* Instructions::from_rubiks(char* rubiks_str) {
    Instructions *ins = new Instructions();
    parse_rubiks_str(rubiks_str, ins);
    return ins;
}

Instructions::Instructions() {
    this->move_i = 0;
    this->moves_n = 0;
    this->step_i = 0;
    this->done = false;
}

void Instructions::add_move(int motor, int dir) {
    motor_move_t* m = &this->moves[this->moves_n++];
    m->motor = motor;
    m->dir = dir;
    m->steps = DEG90;
}

void Instructions::tick() {
    if (this->moves_n == 0)
        return;

    motor_move_t cur_move = this->moves[this->move_i];
    int dir = cur_move.dir;
    int step_pin = cur_move.motor;
    int steps = cur_move.steps;
    
    this->stepper_tick(dir, step_pin);

    //if (wrap_increment(&step_i, steps))
    //    wrap_increment(&move_i, moves_n);
    
    // wrap_increment(&step_1, steps) && wrap_increment(&move_i, moves_n);

    if (++this->step_i >= steps) {
        this->step_i = 0;
        if (++this->move_i >= moves_n) {
            this->move_i = 0;
            this->done = true;
        }
    }
}

void Instructions::print_moves() {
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
    Serial.write(END);
}

static int parse_rubiks_move(char* rubiks_move, Instructions *ins) {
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

    for (int i = 0; i < (twice ? 2 : 1); i++)
        ins->add_move(motor, invert ? HIGH : LOW);
    
    return 0;
}

static void parse_rubiks_str(char* rubiks_str, Instructions *ins) {
    int max = Instructions::MAX_MOVES;
    char* rubiks_moves[max];
    int rubiks_moves_n = split_space(rubiks_str, rubiks_moves, max);
    if (rubiks_moves_n > max) {
        Serial.println("Too many moves for buffer, some omitted");
        rubiks_moves_n = max;
    }

    ins->moves_n = 0;
    for (int i = 0; i < rubiks_moves_n; i++) {
        int result = parse_rubiks_move(rubiks_moves[i], ins);
        if (result != 0) {
            // parse error
        }
    }
}