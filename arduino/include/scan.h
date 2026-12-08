#pragma once

#include "instructions.h"

extern bool scan_active;

void scan_reset();
void scan_start(Instructions *ins);
void scan_update();
void scan_out(char *buf);