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
    Messaging::send_message(msg + 1);
    ins.from_rubiks(msg + 1);
    Serial.write(MSG_START);
    Serial.write(String(ins.moves_n).c_str());
    ins.print_moves();
    Serial.write(MSG_END);
  }
  else if (kind == 2) {
    scan_start(&ins);
    Serial.write(MSG_START);
    ins.print_moves();
    Serial.write(MSG_END);
  }
  else
    Messaging::send_message(msg);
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
}

void loop() {
  if (killed) return;

  if (!ins.done)
    ins.tick();
  else {
    int code = messaging.read_messages(&Serial, process_message);
    if (code == 1)
      Messaging::send_message("Message too long.");
  }

  if (ins.step_done && scan_active) {
    scan_update();
    if (!scan_active) {
      char buf[55];
      scan_out(buf);
      Messaging::send_message(buf);
    }
  }
}