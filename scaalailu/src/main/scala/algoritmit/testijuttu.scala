package algoritmit

import scala.collection.mutable.Buffer
import algoritmit.kuutiotesti.*
import rubik.makeCubeFile2
import rubik.Move.*

val edges = Buffer(3, 5, 6, 1, 9, 11, 10, 7, 8, -12, 4, -2)
val corners = Buffer(
  Corner(8, 2), Corner(3, 1), Corner(7, 1), Corner(5, 2),
  Corner(2, 2), Corner(1, 1), Corner(4, 2), Corner(6, 0))

private val moves = Map(
  "U" -> U, "D" -> D,
  "R" -> R, "L" -> L,
  "F" -> F, "B" -> B
)

//muuntaa sekoituksen "R U L' D2 " -> List(R, U, Li, D, D)
def parse(s: String) =
  s.trim.split("\\s+").toList.filter(_.nonEmpty).flatMap { token =>
    val m = moves(token.take(1))
    token.drop(1) match
      case ""        => List(m)
      case "'" | "P" => List(m.inverse)
      case "2"       => List(m, m)
      case _         => throw new IllegalArgumentException(s"Invalid move: $token")
  }

// kääntää sekoituksen takaperin
def reverse(s: String): String =
  s.trim.split("\\s+").toList.filter(_.nonEmpty).reverse.map { token =>
    token.take(1) + (token.drop(1) match
      case ""        => "'"
      case "'" | "P" => ""
      case "2"       => "2"
      case _ => throw new IllegalArgumentException(s"Invalid move: $token")
    )
  }.mkString(" ")

@main def main() =

  val kuutio = Cube(solvedEdges, solvedCorners)
  val sekoitus = kuutio.scramble(20)
  val ratkaisu = kuutio.solve(24)

  /*
  val kuutio = Cube(edges, corners)

  val ratkaisu = kuutio.solve(24)
  val sekoitus = reverse(ratkaisu)
  */

  rubik.makeCubeFile2(parse(sekoitus), parse(ratkaisu))