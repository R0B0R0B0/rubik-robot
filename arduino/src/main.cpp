#include <Arduino.h>
#include "macros.h"
#include "instructions.h"
#include "killswitch.h"
#include "messaging.h"
#include "scan.h"

Instructions ins;
Messaging messaging;

void process_message(char *msg) {
  byte kind = msg[0] - '0';
  if (kind == MSG_KIND_RUBIKS) {
    Messaging::send_log(msg + 1);
    ins.from_rubiks(msg + 1);
    Serial.write(MSG_START);
    Serial.write(MSG_KIND_LOG);
    Serial.write(String(ins.moves_n).c_str());
    ins.print_moves();
    Serial.write(MSG_END);
  }
  else if (kind == MSG_KIND_SCAN) {
    scan_start(&ins);
    Serial.write(MSG_START);
    ins.print_moves();
    Serial.write(MSG_END);
  }
  else
    Messaging::send_log(msg);
}

void setup_pins() {
  pinMode(DIR_PIN, OUTPUT);
  pinMode(MOTOR_D, OUTPUT);
  pinMode(MOTOR_R, OUTPUT);
  pinMode(MOTOR_L, OUTPUT);
  pinMode(MOTOR_F, OUTPUT);
  pinMode(MOTOR_B, OUTPUT);
  pinMode(MOTOR_D_EN, OUTPUT);
  pinMode(MOTOR_R_EN, OUTPUT);
  pinMode(MOTOR_L_EN, OUTPUT);
  pinMode(MOTOR_F_EN, OUTPUT);
  pinMode(MOTOR_B_EN, OUTPUT);
}

void setup() {
  setup_pins();
  connect_kill_switch(KILL_PIN);
  Serial.begin(115200);
  delay(1000);
  ins.reset();
}

void loop() {
  if (killed) return;

  int code = messaging.read_messages(&Serial, process_message);
  if (code == 1)
    Messaging::send_log("Message too long.");

  if (!ins.done)
    ins.tick();

  if (ins.step_done && scan_active) {
    scan_update();
    if (!scan_active) {
      char buf[56] = {[0] = '0' + MSG_KIND_SCAN};
      scan_out(buf + 1);
      // just send_log because results have too much error
      Messaging::send_log(buf);
    }
  }
}