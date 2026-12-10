#pragma once

#include <Arduino.h>

class Messaging {
    private:
    static const int MAX_LENGTH = 300;
    char buffer[MAX_LENGTH];
    char *head;
    bool msg_open;

    public:
    Messaging();
    static void send_message(const char *msg);
    static void send_log(const char *msg);
    int read_messages(Stream *stream, void (*message_consumer)(char*));
};