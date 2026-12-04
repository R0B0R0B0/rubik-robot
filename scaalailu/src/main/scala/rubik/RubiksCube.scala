// EI TARVITSE TIETÄÄ MITEN TÄMÄ TOIMII

package rubik

import scala.util.Random

case class RubiksCube(cubies: Map[Point3D, Cubie]) {

  // Muuntaa kuution JSONiksi selaimelle
  def toJson: String = {
    val jsonElements = cubies.map { case (pos, cubie) =>
      val facesJson = Direction.all.map { d =>
        s""""${d.jsonKey}": "${cubie.getFaceColor(d).hex}""""
      }.mkString(", ")
      s"""{"x": ${pos.x}, "y": ${pos.y}, "z": ${pos.z}, "faces": {$facesJson}}"""
    }
    jsonElements.mkString("[", ",\n", "]")
  }

  // Ottaa vastaan listan liikkeitä ja soveltaa ne peräkkäin kuution dataan
  def applyMoves(moves: Seq[Move]): RubiksCube = {
    moves.foldLeft(this)((cube, move) => cube.applyMove(move))
  }

  // Apufunktio yhden siirron tekemiseen
  def applyMove(move: Move): RubiksCube = {
    import Direction._

    // Määritellään miten sivujen värit siirtyvät 90 asteen pyörityksessä kunkin akselin ympäri
    val rotX = Map[Direction, Direction](Up -> Back, Back -> Down, Down -> Front, Front -> Up, Right -> Right, Left -> Left)
    val rotY = Map[Direction, Direction](Front -> Left, Left -> Back, Back -> Right, Right -> Front, Up -> Up, Down -> Down)
    val rotZ = Map[Direction, Direction](Up -> Right, Right -> Down, Down -> Left, Left -> Up, Front -> Front, Back -> Back)

    // Valitaan oikea taso (filsu), koordinaattikierto ja värikierto siirron mukaan
    val (filter, coordRot, faceRot) = move match {
      case Move.R  => ((p: Point3D) => p.x == 1,  (p: Point3D) => Point3D(p.x, p.z, -p.y), rotX)
      case Move.Ri => ((p: Point3D) => p.x == 1,  (p: Point3D) => Point3D(p.x, -p.z, p.y), rotX.map(_.swap))
      case Move.L  => ((p: Point3D) => p.x == -1, (p: Point3D) => Point3D(p.x, -p.z, p.y), rotX.map(_.swap))
      case Move.Li => ((p: Point3D) => p.x == -1, (p: Point3D) => Point3D(p.x, p.z, -p.y), rotX)

      case Move.U  => ((p: Point3D) => p.y == 1,  (p: Point3D) => Point3D(-p.z, p.y, p.x), rotY)
      case Move.Ui => ((p: Point3D) => p.y == 1,  (p: Point3D) => Point3D(p.z, p.y, -p.x), rotY.map(_.swap))
      case Move.D  => ((p: Point3D) => p.y == -1, (p: Point3D) => Point3D(p.z, p.y, -p.x), rotY.map(_.swap))
      case Move.Di => ((p: Point3D) => p.y == -1, (p: Point3D) => Point3D(-p.z, p.y, p.x), rotY)

      case Move.F  => ((p: Point3D) => p.z == 1,  (p: Point3D) => Point3D(p.y, -p.x, p.z), rotZ)
      case Move.Fi => ((p: Point3D) => p.z == 1,  (p: Point3D) => Point3D(-p.y, p.x, p.z), rotZ.map(_.swap))
      case Move.B  => ((p: Point3D) => p.z == -1, (p: Point3D) => Point3D(-p.y, p.x, p.z), rotZ.map(_.swap))
      case Move.Bi => ((p: Point3D) => p.z == -1, (p: Point3D) => Point3D(p.y, -p.x, p.z), rotZ)
    }

    // Pyöritetään valitun tason palikat ja jätetään muut ennalleen
    val updatedCubies = cubies.map { case (pos, cubie) =>
      if (filter(pos)) {
        val newPos = coordRot(pos)
        val newCubie = cubie.rotateFaces(faceRot)
        newPos -> newCubie
      } else {
        pos -> cubie
      }
    }

    RubiksCube(updatedCubies)
  }
  
  def currentArrangement = ???
    //kulmat, 
}

object RubiksCube {
  def solved(): RubiksCube = {
    val range = -1 to 1
    val cubies = for {
      x <- range; y <- range; z <- range
      if !(x == 0 && y == 0 && z == 0)
    } yield {
      val pos = Point3D(x, y, z)
      var faces = Map.empty[Direction, Color]

      if (y == 1)  faces += (Direction.Up    -> Color.White)
      if (y == -1) faces += (Direction.Down  -> Color.Yellow)
      if (x == 1)  faces += (Direction.Right -> Color.Red)
      if (x == -1) faces += (Direction.Left  -> Color.Orange)
      if (z == 1)  faces += (Direction.Front -> Color.Green)
      if (z == -1) faces += (Direction.Back  -> Color.Blue)

      pos -> Cubie(faces)
    }
    RubiksCube(cubies.toMap)
  }

  def generateScramble(length: Int = 20): List[Move] = {
    val allMoves = List(
      Move.U, Move.Ui, Move.D, Move.Di,
      Move.R, Move.Ri, Move.L, Move.Li,
      Move.F, Move.Fi, Move.B, Move.Bi
    )

    def generate(acc: List[Move], remaining: Int): List[Move] = {
      if (remaining <= 0) acc.reverse
      else {
        val nextMove = allMoves(Random.nextInt(allMoves.size))
        acc match {
          // Jos uusi siirto on edellisen käänteissiirto, arvotaan uudestaan
          case lastMove :: _ if nextMove == lastMove.inverse =>
            generate(acc, remaining)
          case _ =>
            generate(nextMove :: acc, remaining - 1)
        }
      }
    }

    generate(Nil, length)
  }
}
