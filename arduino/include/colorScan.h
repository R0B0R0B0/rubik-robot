#pragma once

#include <Arduino.h>

struct Color {
  int value; //red, orange, yellow, blue, green, white
  const char* name;

  Color(int v, const char* n);

  static const Color RED;
  static const Color ORANGE;
  static const Color YELLOW;
  static const Color BLUE;
  static const Color GREEN;
  static const Color WHITE;
};

struct rgbValue {
  float red;
  float green;
  float blue;
};

struct colorRange {
  float redMin;
  float redMax;
  float greenMin;
  float greenMax;
  float blueMin;
  float blueMax;
  float clearMin;
  float clearMax;
};

void setupColorSensor();

Color scanColor();