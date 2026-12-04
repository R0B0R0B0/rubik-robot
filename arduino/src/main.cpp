#include <Arduino.h>
#include "macros.h"
#include "instructions.h"
#include "killswitch.h"

const int RUBIKS_STR_MAX = 500;
char rubiks_str[RUBIKS_STR_MAX] = {[0] = 0};
Instructions *ins = NULL;

int read_from_serial(char* buf, int max) {
  if (Serial.available()) {
    String message = Serial.readStringUntil(END);
    //message.trim();
    //message.remove(message.length() - 1);
    const char* as_c_str = message.c_str();
    strncpy(buf, as_c_str, max);
    buf[strnlen(buf, max)] = 0; // remove end marker
    Serial.write("Arduino received: ");
    Serial.write(buf);
    Serial.write(END);
    return strnlen(buf, max);
  }
  return 0;
}

void setup_pins() {
  pinMode(DIR_PIN, OUTPUT);
  pinMode(MOTOR_D, OUTPUT);
  pinMode(MOTOR_R, OUTPUT);
  pinMode(MOTOR_L, OUTPUT);
  pinMode(MOTOR_F, OUTPUT);
  pinMode(MOTOR_B, OUTPUT);
}

void setup() {
  setup_pins();
  connect_kill_switch(KILL_PIN);
  Serial.begin(115200);
  delay(1000);
  
  
  //strncpy(rubiks_str, "R B R2 L Fi", RUBIKS_STR_MAX);
  //strncpy(rubiks_str, "R L L Ri", RUBIKS_STR_MAX);

  //if (ins != NULL)
  //  delete ins;
  //ins = Instructions::from_rubiks(rubiks_str);
  //ins->print_moves();
}

void loop() {
  if (killed) return;

  if (ins == NULL) {
    int len = read_from_serial(rubiks_str, RUBIKS_STR_MAX);
    if (len > 0) {
      ins = Instructions::from_rubiks(rubiks_str);
      Serial.write(ins->moves_n);
      Serial.write(END);
      ins->print_moves();
    }
  }

  if (ins != NULL) {
    ins->tick();
    if (ins->done) {
      delete ins;
      ins = NULL;
    }
  }
}