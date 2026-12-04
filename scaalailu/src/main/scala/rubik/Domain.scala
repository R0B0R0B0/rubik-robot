// EI TARVITSE TIETÄÄ MITEN TÄMÄ TOIMII

package rubik

// Ilmansuunnat 3D-avaruudessa
sealed trait Direction { def jsonKey: String }
object Direction {
  case object Right extends Direction { val jsonKey = "right" }
  case object Left  extends Direction { val jsonKey = "left"  }
  case object Up    extends Direction { val jsonKey = "up"    }
  case object Down  extends Direction { val jsonKey = "down"  }
  case object Front extends Direction { val jsonKey = "front" }
  case object Back  extends Direction { val jsonKey = "back"  }

  val all = List(Right, Left, Up, Down, Front, Back)
}

// Rubiikinkuution siirrot (standardi-notaatio)
sealed trait Move {
  def name: String
  def inverse: Move // Määritellään, että jokaisella siirrolla täytyy olla vastakohta
}
object Move {
  case object U  extends Move { val name = "U";  def inverse = Ui }
  case object Ui extends Move { val name = "U'"; def inverse = U  }
  case object D  extends Move { val name = "D";  def inverse = Di }
  case object Di extends Move { val name = "D'"; def inverse = D  }
  case object R  extends Move { val name = "R";  def inverse = Ri }
  case object Ri extends Move { val name = "R'"; def inverse = R  }
  case object L  extends Move { val name = "L";  def inverse = Li }
  case object Li extends Move { val name = "L'"; def inverse = L  }
  case object F  extends Move { val name = "F";  def inverse = Fi }
  case object Fi extends Move { val name = "F'"; def inverse = F  }
  case object B  extends Move { val name = "B";  def inverse = Bi }
  case object Bi extends Move { val name = "B'"; def inverse = B  }
}


case class Point3D(x: Int, y: Int, z: Int)
case class Color(hex: String)

object Color {
  val White  = Color("#FFFFFF")
  val Yellow = Color("#FFFF00")
  val Red    = Color("#FF0000")
  val Orange = Color("#FF8C00")
  val Green  = Color("#009B48")
  val Blue   = Color("#0046AD")
  val Black  = Color("#111111")
}

case class Cubie(faces: Map[Direction, Color]) {
  def getFaceColor(dir: Direction): Color = faces.getOrElse(dir, Color.Black)

  def rotateFaces(mapping: Map[Direction, Direction]): Cubie = {
  val newFaces = faces.map { case (dir, color) => mapping(dir) -> color }
  Cubie(newFaces)
}
}



