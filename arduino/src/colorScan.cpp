#include <Arduino.h>
#include <Wire.h>
#include "Adafruit_TCS34725.h"

#include "colorScan.h"

Adafruit_TCS34725 tcs = Adafruit_TCS34725(TCS34725_INTEGRATIONTIME_50MS, TCS34725_GAIN_4X);

bool isCorner = true; //tähän tulee arvo kuution pyöritysohjelmalta

Color::Color(int v,const char* n) : value(v), name(n) {}

const Color Color::RED(0,"RED");
const Color Color::ORANGE(1,"ORANGE");
const Color Color::YELLOW(2, "YELLOW");
const Color Color::BLUE(3, "BLUE");
const Color Color::GREEN(4,"GREEN");
const Color Color::WHITE(5,"WHITE");

//red green(keskel) blue
//0.36
//0.40
//0.24

//white green yellow
//0.35
//0.42
//0.23

//white green white
//0.35
//0.40
//0.25

// avg
// 0.3533
// 0.40677
// 0.24


//white blue white
// 0.35
// 0.36
// 0.29

//yellow blue green
// 0.36
// 0.37
// 0.27

//red blue red
// 0.39
// 0.32
// 0.28

// green blue blue
// 0.35
// 0.36
// 0.29

// avg
// 0.3625
// 0.3405
// 0.2825

const colorRange redBounds = {0.46, 0.51, 0.25, 0.32, 0.19, 1, 0, 3000}; //esimerkkimittaus: 0.52, 0.27, 0.21 JA 0.50, 0.28, 0.21
const colorRange orangeBounds = {0.51, 1, 0.24, 0.32, 0.17, 0.22, 0, 6000}; //0.57, 0.25, 0.18
const colorRange yellowBounds = {0.40, 1, 0.36, 1, 0.19, 0.3, 0, 6000}; //0.42, 0.39, 0.28
const colorRange blueBounds = {0.36, 0.43, 0.31, 0.38, 0.25, 0.29, 0, 3600}; // 0.37, 0.37, 0.26 JA 0.38, 0.33, 0.28
const colorRange greenBounds = {0.35, 0.4, 0.37, 0.44, 0.21, 0.27, 0, 6000}; //0.36, 0.40, 0.23 JA 0.35, 0.40, 0.25
//valkoinen 0.37, 0.35, 0.28
//JOS EI TOIMI, kokeile clear-arvoja ja toki uusia mittauksia eka
//float red, green, blue, clear;
//tcs.getRawData(&red, &green, &blue, &clear);

const colorRange redBoundsC = {0.47, 0.57, 0.24, 0.32, 0.19, 0.23, 0, 2000};
const colorRange orangeBoundsC = {0.48, 1, 0.24, 0.32, 0.16, 0.23, 0, 6000}; 
const colorRange yellowBoundsC = {0.38, 0.48, 0.33, 0.42, 0.17, 0.22, 1900, 6000}; 
const colorRange blueBoundsC = {0.33, 0.47, 0.29, 0.39, 0.23, 0.32, 0, 1800}; 
const colorRange greenBoundsC = {0.335, 0.47, 0.33, 0.44, 0.19, 0.27, 0, 2000};

const Color colorIndexes[] = {Color::RED, Color::ORANGE, Color::YELLOW, Color::BLUE, Color::GREEN, Color::WHITE};

const colorRange colorRanges[] = {redBounds, orangeBounds, yellowBounds, blueBounds, greenBounds};
const colorRange cornerColorRanges[] = {redBoundsC, orangeBoundsC, yellowBoundsC, blueBoundsC, greenBoundsC};

//TÄmä täytynee fiksata
void setupColorSensor() {
  if (tcs.begin()) {
    Serial.println("Found sensor");
  } else {
    Serial.println("No TCS34725 found ... check your connections");
    while (1); // halt!
  }

}

Color chooseColor(const colorRange colorRanges[], int rangeLenght, rgbValue measured, float clear) {
  for (int i = 0; i<rangeLenght; i++) {
    if (colorRanges[i].redMin <= measured.red && colorRanges[i].redMax >= measured.red
    && colorRanges[i].greenMin <= measured.green && colorRanges[i].greenMax >= measured.green 
    && colorRanges[i].blueMin <= measured.blue && colorRanges[i].blueMax >= measured.blue
    && colorRanges[i].clearMin <= clear && colorRanges[i].clearMax >= clear) {
      
      return colorIndexes[i];
    }
  
  }
  return colorIndexes[5];
}

Color cornerChooseColor(int rangeLenght, rgbValue measured, float clear) {
  return chooseColor(cornerColorRanges, rangeLenght, measured, clear);
}

Color sideChooseColor(int rangeLenght, rgbValue measured, float clear) {
  return chooseColor(colorRanges, rangeLenght, measured, clear);
}

Color scanColor() {
  uint16_t red1, green1, blue1, red2, green2, blue2, red3, green3, blue3, clear1, clear2, clear3;

  tcs.getRawData(&red1, &green1, &blue1, &clear1);
  delay(10);
  tcs.getRawData(&red2, &green2, &blue2, &clear2);
  delay(10);
  tcs.getRawData(&red3, &green3, &blue3, &clear3);

  rgbValue measured = {
  static_cast<float>((red1 + red2 + red3) / 3.0f),
  static_cast<float>((green1 + green2 + green3) / 3.0f),
  static_cast<float>((blue1 + blue2 + blue3) / 3.0f)
  };

  float sum = measured.red + measured.green + measured.blue;
  float avgClear = (clear1 + clear2 + clear3) / 3.0;
 
  float redShare   = measured.red / sum;
  float greenShare = measured.green / sum;
  float blueShare  = measured.blue / sum;
  
  rgbValue colorShares = {redShare, greenShare, blueShare};
  Serial.println(redShare);
  Serial.println(greenShare);
  Serial.println(blueShare);
  Serial.println(avgClear);

  Color currentColor = Color::WHITE;
  if (isCorner) {
    currentColor = cornerChooseColor(5, colorShares, avgClear);
  }
  else {
    currentColor = sideChooseColor(5, colorShares, avgClear);
  }

  Serial.print("R:\t"); Serial.print(measured.red); 
  Serial.print("\tG:\t"); Serial.print(measured.green); 
  Serial.print("\tB:\t"); Serial.print(measured.blue);
  Serial.print(":\t"); Serial.print(currentColor.name);
  Serial.print("\n");

  return currentColor;
}

