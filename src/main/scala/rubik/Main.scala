package rubik

import rubik.Move.*

@main def main() =
  makeCubeFile()


def makeCubeFile() =
    // 1. Luodaan ratkaistu Rubiikinkuutio alkutilaksi
  val sekoitus = RubiksCube.generateScramble(20)
  val SUPERFLIP = List(
    U, R, R, F, B, R, B, B, R, U, U, L, B, B, R, Ui, Di, R, R, F, Ri, L, B, B, U, U, F, F
  )
  val startCube = RubiksCube.solved()
  println("Sekoitus on: " + sekoitus)

  // 2. Määritellään lista siirroista
  val moves = List(
    Move.R, Move.U, Move.Ri, Move.Ui,
    Move.R, Move.U, Move.Ri, Move.Ui,
    Move.R, Move.U, Move.Ri, Move.Ui,
    Move.R, Move.U, Move.Ri, Move.Ui,
    Move.R, Move.U, Move.Ri, Move.Ui,
    Move.R, Move.U, Move.Ri, Move.Ui
  )

  // 3. Generoidaan sivu. Kaikki hoituu tällä yhdellä rivillä!
  HtmlVisualizer.writeToFile(startCube, moves, "rubik_animoitu.html")
