package algoritmit

import rubik.makeCubeFile

import rubik.Move.*


@main def main() =
  rubik.makeCubeFile(a => List(Di, U, Di, Ri, Di, Ri, B, Ri, U, R, Li, Fi, Fi, Ri, D, Ui, Ri, L, Ui))