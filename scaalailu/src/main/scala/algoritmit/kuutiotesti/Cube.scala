package algoritmit.kuutiotesti

import scala.collection.mutable.Buffer
import scala.util.Random

// lyhyt selitys:
// Alku määrittää palojen käyttäytymisen; niiden seurannan ja miten eri sivujen kääntäminen vaikuttaa niiden tilaan
// välissä on kaksi metodia move ja scramble, jotka helpottavat kuution käsittelyä
// RATKAISIJAVAIHEET kohdan jälkeen on vaiheet 1.-4. (EO-DR-HTR-Solve). löytyy 'x. vaihe'
// lopussa on solve metodi, joka tällä hetkellä suorittaa siirrot mallinnukselle kuutiosta, mutta myös tulostaa ratkaisemiseen vaaditun siirtosarja.

// muutama sana:
// loppujen lopuksi aika vibe koodattu. alkuperäinen pohja oli miun, joten hahmotan missä on mitäkin ja about mitä mikäkin tekee.
// kuution mallinnus on hyvin epäselvää. se kuitenkin toimii. tähän sen toimintaa on kuitenkin haastava kirjata, joten selitän sen mieluummin kysyttäessä
// Databaset on tekoälyn tekemiä enkä ole tutkinut niitä sen enempää. perusperiaatteen kuitenkin ymmärrän.

// kaikkea saa muuttaa vapaasti (niin kauan kun mikään ei hajoa)




// Uusi selkeä rakenne kulmapalalle
case class Corner(id: Int, ori: Int):
  // U/D ja U'/D' muuttavat: 0->0, 1->2, 2->1
  def rotateUD: Corner =
    val newOri = ori match
      case 1 => 2
      case 2 => 1
      case _ => 0
    Corner(this.id, newOri)

  // R/L ja R'/L' muuttavat: 0->1, 1->0, 2->2
  def rotateRL: Corner =
    val newOri = ori match
      case 0 => 1
      case 1 => 0
      case _ => 2
    Corner(this.id, newOri)

  // F/B ja F'/B' muuttavat: 0->2, 1->1, 2->0
  def rotateFB: Corner =
    val newOri = ori match
      case 0 => 2
      case 2 => 0
      case _ => 1
    Corner(this.id, newOri)

//alustetaan ratkaistut kulmat
val solvedEdges = Buffer(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12)
val solvedCorners = Buffer(
  Corner(1, 0), Corner(2, 0), Corner(3, 0), Corner(4, 0),
  Corner(5, 0), Corner(6, 0), Corner(7, 0), Corner(8, 0)
)

val startingEdges = Buffer(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12)
val startingCorners = Buffer(
  Corner(1, 0), Corner(2, 0), Corner(3, 0), Corner(4, 0),
  Corner(5, 0), Corner(6, 0), Corner(7, 0), Corner(8, 0)
)

class Cube(initialEdges: Buffer[Int], initialCorners: Buffer[Corner]):
  var edges = initialEdges.clone()
  var corners = initialCorners.clone()

  val tperm = "R U R' U' R' F R2 U' R' U' R U R' F'".replace("'", "P")
  val superflip = "U R2 F B R B2 R U2 L B2 R U' D' R2 F R' L B2 U2 F2".replace("'", "P")

  // Copy constructor haun tilan seuraamiseen
  def this(other: Cube) =
    this(other.edges.clone(), other.corners.map(c => Corner(c.id, c.ori)))


  // --- R siirrot (RL-akseli) ---
  def R() =
    val tempEdges = edges(1)
    edges(1) = edges(6); edges(6) = edges(9); edges(9) = edges(5); edges(5) = tempEdges

    val tempCorners = corners(2)
    corners(2) = corners(6).rotateRL
    corners(6) = corners(5).rotateRL
    corners(5) = corners(1).rotateRL
    corners(1) = tempCorners.rotateRL

  def Rp() =
    val tempEdges = edges(1)
    edges(1) = edges(5); edges(5) = edges(9); edges(9) = edges(6); edges(6) = tempEdges

    val tempCorners = corners(2)
    corners(2) = corners(1).rotateRL
    corners(1) = corners(5).rotateRL
    corners(5) = corners(6).rotateRL
    corners(6) = tempCorners.rotateRL

  def R2() =
    val tempEdges = edges(1); edges(1) = edges(9); edges(9) = tempEdges
    val tempEdges2 = edges(5); edges(5) = edges(6); edges(6) = tempEdges2

    val tempC1 = corners(2); corners(2) = corners(5); corners(5) = tempC1
    val tempC2 = corners(1); corners(1) = corners(6); corners(6) = tempC2

  // --- L siirrot (RL-akseli) ---
  def L() =
    val tempEdges = edges(3)
    edges(3) = edges(4); edges(4) = edges(11); edges(11) = edges(7); edges(7) = tempEdges

    val tempCorners = corners(0)
    corners(0) = corners(4).rotateRL
    corners(4) = corners(7).rotateRL
    corners(7) = corners(3).rotateRL
    corners(3) = tempCorners.rotateRL

  def Lp() =
    val tempEdges = edges(3)
    edges(3) = edges(7); edges(7) = edges(11); edges(11) = edges(4); edges(4) = tempEdges

    val tempCorners = corners(0)
    corners(0) = corners(3).rotateRL
    corners(3) = corners(7).rotateRL
    corners(7) = corners(4).rotateRL
    corners(4) = tempCorners.rotateRL

  def L2() =
    val tempEdges = edges(3); edges(3) = edges(11); edges(11) = tempEdges
    val tempEdges2 = edges(4); edges(4) = edges(7); edges(7) = tempEdges2

    val tempC1 = corners(0); corners(0) = corners(7); corners(7) = tempC1
    val tempC2 = corners(3); corners(3) = corners(4); corners(4) = tempC2

  // --- U siirrot (UD-akseli) ---
  def U() =
    val tempEdges = edges(0)
    edges(0) = edges(3); edges(3) = edges(2); edges(2) = edges(1); edges(1) = tempEdges

    val tempCorners = corners(0)
    corners(0) = corners(3).rotateUD
    corners(3) = corners(2).rotateUD
    corners(2) = corners(1).rotateUD
    corners(1) = tempCorners.rotateUD

  def Up() =
    val tempEdges = edges(0)
    edges(0) = edges(1); edges(1) = edges(2); edges(2) = edges(3); edges(3) = tempEdges

    val tempCorners = corners(0)
    corners(0) = corners(1).rotateUD
    corners(1) = corners(2).rotateUD
    corners(2) = corners(3).rotateUD
    corners(3) = tempCorners.rotateUD

  def U2() =
    val tempEdges = edges(0); edges(0) = edges(2); edges(2) = tempEdges
    val tempEdges2 = edges(1); edges(1) = edges(3); edges(3) = tempEdges2

    val tempC1 = corners(0); corners(0) = corners(2); corners(2) = tempC1
    val tempC2 = corners(1); corners(1) = corners(3); corners(3) = tempC2

  // --- D siirrot (UD-akseli) ---
  def D() =
    val tempEdges = edges(8)
    edges(8) = edges(9); edges(9) = edges(10); edges(10) = edges(11); edges(11) = tempEdges

    val tempCorners = corners(4)
    corners(4) = corners(5).rotateUD
    corners(5) = corners(6).rotateUD
    corners(6) = corners(7).rotateUD
    corners(7) = tempCorners.rotateUD

  def Dp() =
    val tempEdges = edges(8)
    edges(8) = edges(11); edges(11) = edges(10); edges(10) = edges(9); edges(9) = tempEdges

    val tempCorners = corners(4)
    corners(4) = corners(7).rotateUD
    corners(7) = corners(6).rotateUD
    corners(6) = corners(5).rotateUD
    corners(5) = tempCorners.rotateUD

  def D2() =
    val tempEdges = edges(8); edges(8) = edges(10); edges(10) = tempEdges
    val tempEdges2 = edges(9); edges(9) = edges(11); edges(11) = tempEdges2

    val tempC1 = corners(4); corners(4) = corners(6); corners(6) = tempC1
    val tempC2 = corners(5); corners(5) = corners(7); corners(7) = tempC2

  // --- F siirrot (FB-akseli) ---
  def F() =
    val tempEdges = edges(2)
    edges(2) = -edges(7); edges(7) = -edges(10); edges(10) = -edges(6); edges(6) = -tempEdges

    val tempCorners = corners(3)
    corners(3) = corners(7).rotateFB
    corners(7) = corners(6).rotateFB
    corners(6) = corners(2).rotateFB
    corners(2) = tempCorners.rotateFB

  def Fp() =
    val tempEdges = edges(2)
    edges(2) = -edges(6); edges(6) = -edges(10); edges(10) = -edges(7); edges(7) = -tempEdges

    val tempCorners = corners(3)
    corners(3) = corners(2).rotateFB
    corners(2) = corners(6).rotateFB
    corners(6) = corners(7).rotateFB
    corners(7) = tempCorners.rotateFB

  def F2() =
    val tempEdges = edges(2); edges(2) = edges(10); edges(10) = tempEdges
    val tempEdges2 = edges(6); edges(6) = edges(7); edges(7) = tempEdges2

    val tempC1 = corners(3); corners(3) = corners(6); corners(6) = tempC1
    val tempC2 = corners(2); corners(2) = corners(7); corners(7) = tempC2

  // --- B siirrot (FB-akseli) ---
  def B() =
    val tempEdges = edges(0)
    edges(0) = -edges(5); edges(5) = -edges(8); edges(8) = -edges(4); edges(4) = -tempEdges

    val tempCorners = corners(0)
    corners(0) = corners(1).rotateFB
    corners(1) = corners(5).rotateFB
    corners(5) = corners(4).rotateFB
    corners(4) = tempCorners.rotateFB

  def Bp() =
    val tempEdges = edges(0)
    edges(0) = -edges(4); edges(4) = -edges(8); edges(8) = -edges(5); edges(5) = -tempEdges

    val tempCorners = corners(0)
    corners(0) = corners(4).rotateFB
    corners(4) = corners(5).rotateFB
    corners(5) = corners(1).rotateFB
    corners(1) = tempCorners.rotateFB

  def B2() =
    val tempEdges = edges(0); edges(0) = edges(8); edges(8) = tempEdges
    val tempEdges2 = edges(4); edges(4) = edges(5); edges(5) = tempEdges2

    val tempC1 = corners(0); corners(0) = corners(5); corners(5) = tempC1
    val tempC2 = corners(1); corners(1) = corners(4); corners(4) = tempC2



  //move metodille syötetään siirrot isoina kirjaimina eroteltuna välilyönneillä. R tarkoitaa 90 asteen kääntöä myötäpäivään ja RP tarkoittaa kääntöä vastapäivään. R2 tarkoittaa 180 asteen kääntöä.
  def move(moves: String): Unit =
    if moves.trim.isEmpty then return
    for current <- moves.trim.split("\\s+") do
      current.toUpperCase match
        case "R"  => R()  ; case "RP" | "R'" => Rp() ; case "R2" => R2()
        case "L"  => L()  ; case "LP" | "L'" => Lp() ; case "L2" => L2()
        case "F"  => F()  ; case "FP" | "F'" => Fp() ; case "F2" => F2()
        case "U"  => U()  ; case "UP" | "U'" => Up() ; case "U2" => U2()
        case "D"  => D()  ; case "DP" | "D'" => Dp() ; case "D2" => D2()
        case "B"  => B()  ; case "BP" | "B'" => Bp() ; case "B2" => B2()
        case _    => println(s"Invalid move: $current")


  //scramble metodi luo sekoituksen joka on sille syötetyn luvun pituinen. se muuttaa kuution tilan sekoitetuksi ja tulostaa sekoituksen.
  def scramble(depth: Int): String =

    val faces = Array("R", "L", "U", "D", "F", "B")
    val types = Array("", "P", "2")
  
    def areOpposite(a: String, b: String): Boolean =
      (a == "R" && b == "L") ||
      (a == "L" && b == "R") ||
      (a == "U" && b == "D") ||
      (a == "D" && b == "U") ||
      (a == "F" && b == "B") ||
      (a == "B" && b == "F")
  
    val sb = new StringBuilder
  
    var previousFace = ""
    var lastFace = ""
  
    for _ <- 1 to depth do
  
      var face = faces(Random.nextInt(faces.length))
  
      // Estetään:
      // 1. Saman sivun peräkkäiset käännökset.
      // 2. Vastakkaisen sivun jälkeen palaaminen
      //    kaksi siirtoa aiemmin käännetylle sivulle.
  
      while face == lastFace ||
            (previousFace.nonEmpty &&
             areOpposite(previousFace, lastFace) &&
             face == previousFace) do
  
        face = faces(Random.nextInt(faces.length))
  
      val moveType = types(Random.nextInt(types.length))
  
      if sb.length > 0 then sb.append(" ")
  
      sb.append(face).append(moveType)
  
      previousFace = lastFace
      lastFace = face
  
    val scrambleStr = sb.toString
  
    println(s"Scramble: $scrambleStr")

    move(scrambleStr)

    scrambleStr

  // ==================================================
  //      RATKAISIJAVAIHEET (EI B-SIIRTOJA MISSÄÄN)
  // ==================================================

  // --- 1. vaihe Edge Orientation (EO) ---
  def isEODone = this.edges.forall(_ > 0)

  def doEO(): String =
    EODRDatabase.findPath(this) match
      case None =>
        println("EO-DR-yhteishaussa ei löytynyt B-vapaata reittiä EO- ja DR-tilaan.")
        "No B-free EO-DR path found"
      case Some(plan) =>
        val result = plan.eoMoves.mkString(" ")
        val verificationCube = Cube(this)
        verificationCube.move(result)

        val drKey = DRDatabase.coordinate(verificationCube)
        if !verificationCube.isEODone ||
           drKey.isEmpty ||
           !DRDatabase.isReachableKey(drKey.get) then
          println("EO-polun varmennus epäonnistui; kuutiota ei muutettu.")
          return "EO-DR verification failed"

        this.move(result)
        println(s"EO valmis (${plan.eoMoves.size} siirtoa): $result")
        result





  // 2. vaihe Domino reduction (DR)
  def doDR(): String =
    if !isEODone then
      println("DR ei voi alkaa: EO ei ole valmis.")
      return "EO must be completed first"

    if isDRDone then return ""

    val solution = DRDatabase.solution(this) match
      case Some(path) => path
      case None =>
        println("DR-ratkaisua ei löytynyt ilman B-siirtoja tästä EO-tilasta.")
        return "No solution using the B-free DR move set"

    val result = solution.mkString(" ")
    val verificationCube = Cube(this)
    verificationCube.move(result)

    if !verificationCube.isEODone || !verificationCube.isDRDone then
      println("DR-ratkaisun varmennus epäonnistui; kuutiota ei muutettu.")
      return "DR verification failed"

    this.move(result)
    println(s"DR valmis (${solution.size} siirtoa): $result")
    result

  def isDRDone: Boolean =
    if !corners.forall(_.ori == 0) then return false

    var i = 4
    while i <= 7 do
      val p = edges(i).abs
      if p < 5 || p > 8 then return false
      i += 1
    true

  def getDRKey: String =
    val sb = new StringBuilder()
    var i = 0
    while i < 12 do
      val v = edges(i).abs
      sb.append(if v >= 5 && v <= 8 then '1' else '0')
      i += 1
    i = 0
    while i < 8 do
      sb.append(corners(i).ori)
      i += 1
    sb.toString()






  //3. vaihe Half turn reduction (HTR)

  // DR -> HTR -haun sallitut siirrot. B-siirtoja ei ole mukana.
  def allowedMoves: IndexedSeq[String] =
    HTRDatabase.allowedMoves

  // HTR-tilan sisällä ratkaisemiseen sallitut tuplasiirrot.
  def allowedDoubleMoves: IndexedSeq[String] =
    HTRDatabase.doubleMoves

  // Tarkka HTR-tarkistus, joka hylkää myös fake-HTR-tilat.
  def isHTRDone: Boolean =
    isEODone && isDRDone && HTRDatabase.key(this) == 0

  def doHTR(): String =

    if !isEODone then
      println("HTR ei voi alkaa: EO ei ole valmis.")
      return "EO must be completed first"

    if !isDRDone then
      println("HTR ei voi alkaa: DR ei ole valmis.")
      return "DR must be completed first"

    val startKey = HTRDatabase.key(this)

    if startKey == 0 then
      println("HTR on jo valmis.")
      return ""

    val table = HTRDatabase.data

    val solution = Buffer[String]()
    var currentKey = startKey
    var stepCount = 0

    // Jokainen taulukosta valittu siirto lyhentää
    // jäljellä olevaa etäisyyttä yhdellä.
    while currentKey != 0 do

      val moveIndex = table.nextMove(currentKey).toInt

      if moveIndex < 0 || moveIndex >= HTRDatabase.allowedMoves.length then
        println(s"HTR-taulukosta puuttuu siirto tilalle $currentKey.")
        return "HTR table lookup failed"

      val nextKey = table.nextKey(currentKey).toInt

      if nextKey < 0 || nextKey >= HTRDatabase.StateCount then
        println(s"HTR-taulukon seuraava tila on virheellinen: $nextKey.")
        return "HTR table contains invalid next state"

      if table.distance(nextKey).toInt != table.distance(currentKey).toInt - 1 then
        println("HTR-taulukon etäisyystarkistus epäonnistui.")
        return "HTR table distance check failed"

      solution += HTRDatabase.allowedMoves(moveIndex)

      currentKey = nextKey
      stepCount += 1

      if stepCount > table.maxDepth then
        println("HTR-taulukon polku ylitti maksimisyvyyden.")
        return "HTR path exceeded maximum depth"

    val result = solution.mkString(" ")

    // Varmistetaan ratkaisu kopiolla ennen alkuperäisen kuution muuttamista.
    val verificationCube = Cube(this)
    verificationCube.move(result)

    if !verificationCube.isEODone ||
       !verificationCube.isDRDone ||
       HTRDatabase.key(verificationCube) != 0 then

      println("HTR-polun varmennus epäonnistui. Kuutiota ei muutettu.")
      return "HTR verification failed"

    // Suoritetaan oikeat siirrot varsinaiselle kuutiolle.
    for move <- solution do
      this.move(move)

    if !isHTRDone then
      println("Virhe: kuutio ei päätynyt HTR-tilaan.")
      return "HTR final-state verification failed"

    println(s"HTR valmis (${solution.size} siirtoa): $result")

    result





  //4. vaihe (ja viimeinen vaihe) kuution ratkaiseminen vain tupla siirtoja käyttäen

  // Tarkistaa, että viimeinen vaihe on ratkaistu.
  def isLastDone: Boolean = isSolved

  // Ratkaisee HTR-vaiheen jälkeisen kuution pelkillä tuplasiirroilla.
  // B, B' ja B2 eivät esiinny ratkaisussa.
  def doLast(): String =
    if !isEODone then
      println("Viimeistä vaihetta ei voi aloittaa: EO ei ole valmis.")
      return "EO must be completed first"

    if !isDRDone then
      println("Viimeistä vaihetta ei voi aloittaa: DR ei ole valmis.")
      return "DR must be completed first"

    if !isHTRDone then
      println("Viimeistä vaihetta ei voi aloittaa: HTR ei ole valmis.")
      return "HTR must be completed first"

    if isSolved then
      println("Kuutio on jo ratkaistu.")
      return ""

    val solution = LastDatabase.solution(this) match
      case Some(path) => path
      case None =>
        println("Tälle kuution tilalle ei löytynyt ratkaisua ilman B-siirtoja.")
        return "No solution in the allowed half-turn subgroup"

    val result = solution.mkString(" ")

    // Varmennetaan ratkaisu kopiolla ennen alkuperäisen kuution muuttamista.
    val verificationCube = Cube(this)
    for move <- solution do
      verificationCube.move(move)

    if !verificationCube.isSolved then
      println("Viimeisen vaiheen ratkaisun varmennus epäonnistui; kuutiota ei muutettu.")
      return "Last-layer verification failed"

    // Suoritetaan oikeat siirrot varsinaiselle kuutiolle.
    for move <- solution do
      this.move(move)

    if !isSolved then
      println("Virhe: viimeinen vaihe ei päätynyt ratkaistuun kuutioon.")
      return "Last-layer final-state verification failed"

    println(s"Viimeinen vaihe valmis (${solution.size} tuplasiirtoa): $result")
    result


  private def normalizeSolutionMoves(input: Seq[String]): Vector[String] =
    final class AxisBlock(val axis: Int):
      // Axis 0: L/R, Axis 1: D/U, Axis 2: F/B.
      val turns: Array[Int] = Array(0, 0)

    val blocks = scala.collection.mutable.ArrayBuffer.empty[AxisBlock]

    def describe(token: String): (Int, Int) =
      val face = token.head
      face match
        case 'L' => (0, 0)
        case 'R' => (0, 1)
        case 'D' => (1, 0)
        case 'U' => (1, 1)
        case 'F' => (2, 0)
        case other =>
          throw new IllegalArgumentException(
            s"solve() sai kielletyn tai tuntemattoman siirron: $other"
          )

    def amount(token: String): Int =
      if token.endsWith("2") then 2
      else if token.endsWith("P") || token.endsWith("'") then 3
      else 1

    for token <- input do
      if token.nonEmpty then
        val (axis, slot) = describe(token)
        val block =
          if blocks.nonEmpty && blocks.last.axis == axis then
            blocks.last
          else
            val created = new AxisBlock(axis)
            blocks += created
            created

        block.turns(slot) = (block.turns(slot) + amount(token)) % 4

        // If this whole commuting-axis block cancels, remove it. A later
        // block on the same axis can then merge with the preceding block.
        if block.turns(0) == 0 && block.turns(1) == 0 then
          blocks.remove(blocks.length - 1)

    val result = Vector.newBuilder[String]

    def appendTurn(face: String, turns: Int): Unit =
      turns match
        case 1 => result += face
        case 2 => result += s"${face}2"
        case 3 => result += s"${face}P"
        case _ => ()

    for block <- blocks do
      block.axis match
        case 0 =>
          appendTurn("L", block.turns(0))
          appendTurn("R", block.turns(1))
        case 1 =>
          appendTurn("D", block.turns(0))
          appendTurn("U", block.turns(1))
        case 2 =>
          appendTurn("F", block.turns(0))
        case _ =>
          throw new IllegalStateException("Invalid move axis")

    result.result()





  // solve metodi, joka suorittaa 1.-4. vaiheet
  // se valitsee ensimmäisestä ja toisesta vaiheesta parhaan yhteisen vaihtoehdon.
  // esim 1. vaihe voitaisiin ratkaista vain kolmessa siirrossa, jolloin toiseen menee vähintään kuusi.
  // joskus voidaan kuitenkin valita ensimmäiseen vaiheeseen neljän siirron ratkaisu ja toinen saadaankin vain neljäss.
  // tämä vähentää yleensä siirtoja 1-2 koko ratkaisusta
  /**
   * Complete B-free solve pipeline:
   *   joint EO-DR -> HTR -> Last.
   *
   * maxDepth limits the joint EO-DR prefix search only. It is not a limit on
   * the total solution length. All phases are planned and verified on a copy;
   * the real Cube is changed only after the complete solution is validated.
   */
  def solve(maxDepth: Int = 24): String =
    if isSolved then
      println("Kuutio on jo ratkaistu.")
      return ""

    val eoDrPlan = EODRDatabase.findPath(this, maxDepth) match
      case Some(plan) => plan
      case None =>
        println(
          s"EO-DR-yhteishaku ei löytänyt B-vapaata ratkaisupolkua " +
          s"EO-DR-syvyysrajalla $maxDepth. Kuutiota ei muutettu."
        )
        return "No B-free EO-DR path found within the depth limit"

    val working = Cube(this)
    val allMoves = scala.collection.mutable.ArrayBuffer.empty[String]

    // Phase 1: the jointly selected EO prefix and its compatible DR path.
    allMoves ++= eoDrPlan.eoMoves
    allMoves ++= eoDrPlan.drMoves
    working.move((eoDrPlan.eoMoves ++ eoDrPlan.drMoves).mkString(" "))

    if !working.isEODone || !working.isDRDone then
      println("EO-DR-vaiheen varmennus epäonnistui; alkuperäistä kuutiota ei muutettu.")
      return "EO-DR verification failed"

    // Phase 2: follow the precomputed shortest path in the HTR coordinate.
    val htrData = HTRDatabase.data
    var htrKey = HTRDatabase.key(working)
    val htrMoves = scala.collection.mutable.ArrayBuffer.empty[String]
    var htrSteps = 0

    while htrKey != 0 do
      val moveIndex = htrData.nextMove(htrKey).toInt
      if moveIndex < 0 || moveIndex >= HTRDatabase.allowedMoves.length then
        println("HTR-taulukosta puuttuu siirto; alkuperäistä kuutiota ei muutettu.")
        return "HTR table lookup failed"

      val nextKey = htrData.nextKey(htrKey).toInt
      if nextKey < 0 || nextKey >= HTRDatabase.StateCount then
        println("HTR-taulukon seuraava tila on virheellinen.")
        return "HTR table contains invalid next state"

      if htrData.distance(nextKey).toInt != htrData.distance(htrKey).toInt - 1 then
        println("HTR-taulukon etäisyystarkistus epäonnistui.")
        return "HTR table distance check failed"

      htrMoves += HTRDatabase.allowedMoves(moveIndex)
      htrKey = nextKey
      htrSteps += 1

      if htrSteps > htrData.maxDepth then
        println("HTR-polun pituus ylitti tietokannan maksimisyvyyden.")
        return "HTR path exceeded maximum depth"

    allMoves ++= htrMoves
    working.move(htrMoves.mkString(" "))

    if !working.isHTRDone then
      println("HTR-vaiheen varmennus epäonnistui.")
      return "HTR verification failed"

    // Phase 3: exact solution inside the five-half-turn subgroup.
    val lastMoves = LastDatabase.solution(working) match
      case Some(path) => path
      case None =>
        println("Last-vaiheen ratkaisua ei löytynyt ilman B-siirtoja.")
        return "No solution in the allowed last-layer subgroup"

    allMoves ++= lastMoves
    working.move(lastMoves.mkString(" "))

    if !working.isSolved then
      println("Lopputarkistus epäonnistui; alkuperäistä kuutiota ei muutettu.")
      return "Final verification failed"

    // Merge adjacent same-axis turns across phase boundaries. Opposite faces
    // commute, so each maximal same-axis block can be combined and ordered.
    val normalizedMoves = normalizeSolutionMoves(allMoves.toVector)
    val result = normalizedMoves.mkString(" ")

    // Final independent check before mutating the user's original Cube.
    val verificationCube = Cube(this)
    verificationCube.move(result)

    if !verificationCube.isSolved then
      println("Yhdistetyn siirtosarjan varmennus epäonnistui; kuutiota ei muutettu.")
      return "Combined solution verification failed"

    this.move(result)

    if !isSolved then
      println("Virhe: alkuperäinen kuutio ei päätynyt ratkaistuksi.")
      return "Final cube verification failed"

    //tulostaa ratkaisun, mutta tämä halutaan todennäköisesti palauttaa koneelle suoritettavaksi
    println(s"Ratkaisu (${normalizedMoves.size} siirtoa): $result")
    result


  def isSolved = edges == solvedEdges && corners == solvedCorners

  override def toString = s"Edges\nTop: ${edges.take(4).mkString(" ")}\nMiddle: ${edges.drop(4).dropRight(4).mkString(" ")}\nBottom: ${edges.drop(8).mkString(" ")}\nCorners\n${corners.mkString(" ")}"

end Cube
