#include <Arduino.h>
#include "instructions.h"
#include "macros.h"
#include "messaging.h"
#include "colorScan.h"

typedef struct {
    int row;
    int col;
} coord_t;

typedef int color_t;

static char color_to_letter(color_t clr);

static color_t read_sensor();

static void instructions_for_scan(Instructions *ins);

static void add_45_rotations(Instructions *ins);

static void motor_front(int deg, Instructions *ins);

static void motor_back(int deg, Instructions *ins);

static void motor_right(int deg, Instructions *ins);

static void motor_left(int deg, Instructions *ins);

void scan_update();

/** maps the i-th scanned sticker to its position on the cube */
coord_t scan_positions[] = {
    //eka kerta
    {4, 4}, {4, 3}, {4, 2}, {4, 1}, {4, 8}, {4, 7}, {4, 6}, {4, 5},
    //toka kerta
    {3, 2}, {3, 1}, {2, 8}, {3, 7}, {3, 6}, {3, 5}, {2, 4}, {3, 3},
    //kolmas kerta
    {6, 6}, {6, 5}, {5, 4}, {6, 3}, {6, 2}, {6, 1}, {5, 8}, {6, 7},
    //neljäs kerta
    {3, 4}, {5, 3}, {5, 2}, {5, 1}, {3, 8}, {5, 7}, {5, 6}, {5, 5},
    //viides kerta
    {6, 8}, {2, 7}, {2, 6}, {2, 5}, {6, 4}, {2, 3}, {2, 2}, {2, 1},
    //kuudes kerta
    {1, 8}, {1, 7}, {1, 6}, {1, 5}, {1, 4}, {1, 3}, {1, 2}, {1, 1}
};

// lengths of non-scanning segments
uint8_t gaps[] = {4, 6, 8, 6, 4, 6};

bool scan_active;
uint8_t scan_round;
uint8_t scan_i;
uint8_t scans_n;
uint8_t gaps_n;
color_t grid[6][8];

void scan_reset() {
    scan_active = false;
    scan_round = 0;
    scan_i = 0;
    scans_n = 8;
    gaps_n = 0;
}

void scan_start(Instructions *ins) {
    ins->reset();
    ins->done = false;
    instructions_for_scan(ins);
    scan_reset();
    scan_active = true;
    scan_update();
    Messaging::send_message("start");
}

/*
int color(int values[4]) {
    int bounds[6][4][2]; // placeholder
    int best_score = 0;
    int best_score_i = -1;
    for (int i = 0; i < 6; i++) {
        int score = 0;
        for (int j = 0; j < 4; j++) {
            if (values[j] > bounds[i][j][0] && values[j] < bounds[i][j][1])
                score++;
        }
        if (score > best_score) {
            best_score = score;
            best_score_i = i;
        }
    }
    return best_score_i;
}*/

/** called each time a motor move finishes (and at start) */
void scan_update() {
    if (!scan_active)
        return;
    
    if (gaps_n > 0) {
        gaps_n--;
        if (gaps_n == 0) {
            if (scan_round < 6)
                scans_n = 8;
            else {
                scan_active = false;
                Messaging::send_message("done");
            }
        }
    }
    else if (scans_n > 0) {
        coord_t pos = scan_positions[scan_i++];
        grid[pos.row - 1][pos.col - 1] = read_sensor();
        scans_n--;
        if (scans_n == 0)
            gaps_n = gaps[scan_round++];
    }
}

void scan_out(char *buf) {
    for (int r = 0; r < 6; r++) {
        for (int c = 0; c < 8; c++) {
            if (c == 4)
                *buf++ = "URFDLB"[r];
            *buf++ = color_to_letter(grid[r][c]);
        }
    }
    *buf++ = '\0';
}

static char color_to_letter(color_t clr) {
    return "URFDLB"[clr];
}

//Reads the sensor
static color_t read_sensor() {
    return scanColor().value;
}

//All the moves done to scan the cube
static void instructions_for_scan(Instructions *ins) {
    add_45_rotations(ins);
    
    motor_front(90, ins);
    motor_back(-90, ins);
    motor_right(-90, ins);
    motor_left(90, ins);

    add_45_rotations(ins);

    motor_right(90, ins);
    motor_left(-90, ins);
    motor_front(180, ins);
    motor_back(180, ins);
    motor_right(90, ins);
    motor_left(-90, ins);

    add_45_rotations(ins);

    motor_right(-90, ins);
    motor_left(90, ins);
    motor_front(90, ins);
    motor_back(-90, ins);
    motor_left(90, ins);
    motor_right(-90, ins);
    motor_front(-90, ins);
    motor_back(90, ins);

    add_45_rotations(ins);

    motor_front(90, ins);
    motor_back(-90, ins);
    motor_right(180, ins);
    motor_left(180, ins);
    motor_front(90, ins);
    motor_back(-90, ins);

    add_45_rotations(ins);

    motor_front(90, ins);
    motor_back(-90, ins);
    motor_left(-90, ins);
    motor_right(90, ins);

    add_45_rotations(ins);

    motor_right(90, ins);
    motor_left(-90, ins);
    motor_back(180, ins);
    motor_front(180, ins);
    motor_right(90, ins);
    motor_left(-90, ins);
}

static void add_45_rotations(Instructions *ins) {
    for (int i = 0; i < 8; i++)
        ins->add_move(MOTOR_D, 1);
}

static void motor_front(int deg, Instructions *ins) {
    ins->add_move(MOTOR_F, deg / 45);
}

static void motor_back(int deg, Instructions *ins) {
    ins->add_move(MOTOR_B, deg / 45);
}

static void motor_right(int deg, Instructions *ins) {
    ins->add_move(MOTOR_R, deg / 45);
}

static void motor_left(int deg, Instructions *ins) {
    ins->add_move(MOTOR_L, deg / 45);
}
