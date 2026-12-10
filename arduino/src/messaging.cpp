#include <Arduino.h>
#include "macros.h"
#include "messaging.h"

Messaging::Messaging() {
    buffer[0] = '\0';
    head = buffer;
    msg_open = false;
}

int Messaging::read_messages(Stream *stream, void (*message_consumer)(char*)) {
    while (stream->available()) {
        char byte = stream->read();
        
        if (byte == MSG_START) {
            head = buffer;
            msg_open = true;
        }
        else if (byte == MSG_END) {
            if (msg_open) {
                *head = '\0';
                message_consumer(buffer);
            }
            head = buffer;
            msg_open = false;
        }
        else {
            if (msg_open)
                *head++ = byte;
        }

        if (head >= buffer + MAX_LENGTH) {
            // too long
            head = buffer;
            msg_open = false;
            return 1;
        }
    }
    return 0;
}

void Messaging::send_message(const char *msg) {
    Serial.write(MSG_START);
    Serial.write(msg);
    Serial.write(MSG_END);
}

void Messaging::send_log(const char *msg) {
    Serial.write(MSG_START);
    Serial.write(MSG_KIND_LOG);
    Serial.write(msg);
    Serial.write(MSG_END);
}