#include <Arduino.h>

#include "instructions.h"
#include "messaging.h"
#include "macros.h"

const int Instructions::MAX_MOVES;

// microstep setting constant. relative to a default of 1/16 microstep setting (now 1/4)
static const int MICROSTEP_FACTOR = 4;

static int parse_rubiks_move(char* rubiks_move, uint8_t len, Instructions *ins);

static void parse_rubiks_str(char* rubiks_str, Instructions *ins);

void Instructions::stepper_tick(int dir, int step_pin) {
    digitalWrite(DIR_PIN, dir);
    digitalWrite(step_pin, HIGH);
    delayMicroseconds(500 / MICROSTEP_FACTOR);
    digitalWrite(step_pin, LOW);
    delayMicroseconds(500 / MICROSTEP_FACTOR);
}

/** Enables the motor of the given `step_pin` and disables others. Disables all if called with no valid step pin. */
void Instructions::set_enabled_motor(int step_pin) {
    digitalWrite(MOTOR_D_EN, HIGH);
    digitalWrite(MOTOR_R_EN, HIGH);
    digitalWrite(MOTOR_L_EN, HIGH);
    digitalWrite(MOTOR_F_EN, HIGH);
    digitalWrite(MOTOR_B_EN, HIGH);
    switch (step_pin) {
        case MOTOR_D: digitalWrite(MOTOR_D_EN, LOW); break;
        case MOTOR_R: digitalWrite(MOTOR_R_EN, LOW); break;
        case MOTOR_L: digitalWrite(MOTOR_L_EN, LOW); break;
        case MOTOR_F: digitalWrite(MOTOR_F_EN, LOW); break;
        case MOTOR_B: digitalWrite(MOTOR_B_EN, LOW); break;
        default: break;
    }
}

/** Takes a string of rubik's cube moves and turns it into motor move instructions. */
void Instructions::from_rubiks(char* rubiks_str) {
    this->reset();
    parse_rubiks_str(rubiks_str, this);
    this->done = false;
}

Instructions::Instructions() {
    this->reset();
}

void Instructions::reset() {
    this->move_i = 0;
    this->moves_n = 0;
    this->step_i = 0;
    this->step_done = false;
    this->done = true;
    this->set_enabled_motor(-1);
}

/** Adds a motor move. Assumes that buffer overflow has already been checked against to simplify propagating errors. */
void Instructions::add_move(int motor, int multiplier) {
    motor_move_t* m = &this->moves[this->moves_n++];
    m->motor = motor;
    m->multiplier = multiplier;
}

void Instructions::tick() {
    this->step_done = false;

    if (this->moves_n == 0) {
        this->done = true;
        return;
    }

    motor_move_t cur_move = this->moves[this->move_i];
    int step_pin = cur_move.motor;
    int dir = cur_move.multiplier < 0 ? 0 : 1;
    int steps = DEG45 * abs(cur_move.multiplier) * MICROSTEP_FACTOR;
    
    // temporary
    if (step_pin == MOTOR_B)
        steps += 4;
    else if (step_pin == MOTOR_F)
        steps += 4;
    else if (step_pin == MOTOR_L)
        steps += 2;
    else if (step_pin == MOTOR_R)
        steps += 4;
    
    // temporary direction flip
    if (step_pin == MOTOR_R || step_pin == MOTOR_L || step_pin == MOTOR_D)
        dir = 1 - dir;
    
    this->set_enabled_motor(step_pin);
    
    this->stepper_tick(dir, step_pin);

    if (++this->step_i >= steps) {
        // one motor move done
        //Messaging::send_log((String(move_i) + " done").c_str());
        this->step_i = 0;
        this->step_done = true;
        if (++this->move_i >= moves_n) {
            // all motor moves done
            this->move_i = 0;
            this->done = true;
            this->set_enabled_motor(-1);
        }
    }
}

void Instructions::print_moves() {
    Serial.println("[");
    for (int i = 0; i < moves_n; i++) {
        Serial.print("\t{ motor: ");
        Serial.print(moves[i].motor);
        Serial.print(", multiplier: ");
        Serial.print(moves[i].multiplier);
        Serial.println(" },");
    }
    Serial.println("]");
}

/**
 * Parses a rubiks move (like R2) given by a character pointer and a length. Adds the corresponding motor move to `moves`.  
 * Returns 1 instead if the move couldn't be parsed.
 */
static int parse_rubiks_move(char* rubiks_move, uint8_t len, Instructions *ins) {
    int motor;
    bool invert = false;
    bool twice = false;
    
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

    int8_t mult = 2 * (invert ? -1 : 1) * (twice ? 2 : 1); // multiplier to 45 degree rotation
    ins->add_move(motor, mult);
    
    return 0;
}

/**
 * Parses a string of rubiks cube moves (like R L F2 B2 R' L' D R L F2 B2 R' L'). Adds each successfully parsed move to `moves`.  
 * Processes the string as segments separated by spaces without modifying the original string.
 */
static void parse_rubiks_str(char *rubiks_str, Instructions *ins) {
    // finds word starts (where char isn't space or null) and then finds where it ends, passing the string slice to parse_rubiks_move. repeats until null.
    char *word_begin = NULL;
    for (char *p = rubiks_str; ; p++) {
        if (*p == ' ' || *p == '\0') {
            if (word_begin != NULL) {
                // word found

                if (ins->moves_n >= Instructions::MAX_MOVES)
                    break; // todo better handling
                int code = parse_rubiks_move(word_begin, p - word_begin, ins);
                if (code != 0) {
                    // parse error
                }
                word_begin = NULL;
            }
            if (*p == '\0')
                break;
        }
        else if (word_begin == NULL)
            word_begin = p;
    }
}