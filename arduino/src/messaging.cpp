#include <Arduino.h>
#include "macros.h"
#include "messaging.h"

Messaging::Messaging() {
    buffer[0] = '\0';
    head = buffer;
    msg_open = false;
}

/**
 * Reads one byte from the stream at a time, starting to collect a message when MSG_START is encountered and ending it at MSG_END.  
 * The messages are passed to the `message_consumer` callback as they're collected.  
 * Returns 1 if a message was longer than the buffer.
 */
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

/**
 * Sends a message to serial wrapped in message start and end markers.  
 * Assumed that the message includes a valid kind byte as its first byte. If not, the receiver of the message may interpret the message in unintended ways.
 */
void Messaging::send_message(const char *msg) {
    Serial.write(MSG_START);
    Serial.write(msg);
    Serial.write(MSG_END);
}

/** Sends a message to serial wrapped in message start and end markers. Also prepends the MSG_KIND_LOG kind byte. */
void Messaging::send_log(const char *msg) {
    Serial.write(MSG_START);
    Serial.write(MSG_KIND_LOG);
    Serial.write(msg);
    Serial.write(MSG_END);
}