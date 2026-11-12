package algoritmit

import algoritmit.kuutiotesti.Cube
import rubik.{Move, RubiksCube, makeCubeFile}
import rubik.Move.*


@main def main() =
  //rubik.makeCubeFile(a => List(Di, U, Di, Ri, Di, Ri, B, Ri, U, R, Li, Fi, Fi, Ri, D, Ui, Ri, L, Ui))

  rubik.makeCubeFile(esimerkkiRatkaisu)

private def esimerkkiRatkaisu(rubiksCube: RubiksCube) : List[Move] =
  val nykyinenTilanne = rubiksCube.currentArrangement
  List(U,U,U,U)

private def kuutioAlgoritmiRatkaisu(rubiksCube: RubiksCube) : List[Move] =
  val nykyinenTilanne = rubiksCube.currentArrangement
  //Cube(*alkutila*).solve(24) -> muuta List[Move muotoon].
  ???
