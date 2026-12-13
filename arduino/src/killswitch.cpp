#include <Arduino.h>

volatile bool killed = false;

/**
 * Callback for a signal on the kill switch pin. Sets `killed`, which can be used by the program in whichever way to halt the program or sections of it.
 */
void kill() {
    static volatile unsigned long lastTime = 0;
    const int wait = 500;
    if (lastTime + wait <= millis()) {
        killed = !killed;
        if (killed)
            Serial.println("arduino has been kill");
        else
            Serial.println("arduino has been killn't");
    }
    lastTime = millis();
}

void connect_kill_switch(int pin) {
    pinMode(pin, INPUT_PULLUP);
    attachInterrupt(digitalPinToInterrupt(pin), kill, FALLING);
}