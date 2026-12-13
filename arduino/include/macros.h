#pragma once

#define TEST_BTN_PIN -1 //DONT USE
#define KILL_PIN 4

#define DIR_PIN 32

// step pins
/*#define MOTOR_D 7
#define MOTOR_R 8
#define MOTOR_L 9
#define MOTOR_F 10
#define MOTOR_B 11*/
#define MOTOR_D 26
#define MOTOR_R 25
#define MOTOR_L 27
#define MOTOR_F 14
#define MOTOR_B 33
#define MOTOR_D_EN 18
#define MOTOR_R_EN 17
#define MOTOR_L_EN 23
#define MOTOR_F_EN 19
#define MOTOR_B_EN 16

#define DEG360 (200*8)
#define DEG180 (200*4)
#define DEG90 (200*2)
#define DEG45 (200)

#define MSG_START '<'
#define MSG_END '>'

#define MSG_KIND_RUBIKS 1
#define MSG_KIND_SCAN 2
#define MSG_KIND_LOG 3