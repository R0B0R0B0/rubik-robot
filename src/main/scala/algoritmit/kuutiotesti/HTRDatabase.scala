package algoritmit.kuutiotesti

import scala.collection.mutable.Buffer

/**
 * Shared exact HTR coordinate table for the Cube model in Cube.scala.
 * This file must be in the same package as Cube and Corner.
 */
private[kuutiotesti] final case class HTRDatabaseData(
    distance: Array[Byte],
    nextMove: Array[Byte],
    nextKey: Array[Short],
    maxDepth: Int
)

private[kuutiotesti] object HTRDatabase:

  // HTR reduction moves in the user's Cube notation.
  // B, B', and B2 are deliberately excluded.
  // U/D quarter turns are needed to leave DR and reach the half-turn subgroup.
  val allowedMoves: Vector[String] = Vector(
    "U", "UP", "U2",
    "D", "DP", "D2",
    "R2", "L2", "F2"
  )

  private val inverseMoves: Vector[String] = Vector(
    "UP", "U", "U2",
    "DP", "D", "D2",
    "R2", "L2", "F2"
  )

  // The five half turns which are allowed after HTR.
  // In this Cube permutation model, they generate the same square subgroup
  // as all six face half turns; B2 is therefore not needed.
  val doubleMoves: Vector[String] = Vector("R2", "L2", "U2", "D2", "F2")

  val StateCount = 29400

  // Convert the user's internal position/piece numbering to the reference
  // coordinate numbering used by the 70 x 6 x 70 HTR coordinate.
  // These maps were derived from the face-turn permutations in Cube.
  private val cornerToSource = Array(3, 4, 1, 6, 7, 0, 5, 2)
  private val edgeToSource = Array(6, 8, 4, 10, 3, 1, 0, 2, 7, 9, 5, 11)

  private def inverseMap(map: Array[Int]): Array[Int] =
    val inverse = Array.ofDim[Int](map.length)
    var i = 0
    while i < map.length do
      inverse(map(i)) = i
      i += 1
    inverse

  private val sourceToCorner = inverseMap(cornerToSource)
  private val sourceToEdge = inverseMap(edgeToSource)

  // The source coordinate uses C(8,4) = 70 combinations.
  // The eighth bit is implicit: if the first seven bits contain three ones,
  // bit 7 is one; otherwise the first seven contain four ones and bit 7 is 0.
  private val chooseData: (Array[Int], Array[Int]) =
    val rank = Array.fill[Int](128)(-1)
    val masks = Array.ofDim[Int](70)
    var count = 0

    var bit1 = 3
    while bit1 < 8 do
      val mask1 = (1 << bit1) & 127
      var bit2 = 2
      while bit2 < bit1 do
        val mask2 = mask1 | (1 << bit2)
        var bit3 = 1
        while bit3 < bit2 do
          val mask3 = mask2 | (1 << bit3)
          var bit4 = 0
          while bit4 < bit3 do
            val mask4 = mask3 | (1 << bit4)
            rank(mask4) = count
            masks(count) = mask4
            count += 1
            bit4 += 1
          bit3 += 1
        bit2 += 1
      bit1 += 1

    require(count == 70, s"Invalid HTR combination table: $count")
    (rank, masks)

  private val chooseRank = chooseData._1
  private val chooseMasks = chooseData._2

  private def fullMask(mask7: Int): Int =
    if Integer.bitCount(mask7) == 3 then mask7 | 128 else mask7

  private def buildPermutations4(
      remaining: Vector[Int]
  ): Vector[Vector[Int]] =
    if remaining.isEmpty then
      Vector(Vector.empty[Int])
    else
      remaining.indices.toVector.flatMap { i =>
        val head = remaining(i)
        val tail = remaining.patch(i, Nil, 1)
        buildPermutations4(tail).map(rest => head +: rest)
      }

  private val permutations4 = buildPermutations4(Vector(0, 1, 2, 3))

  // part23b: the six possible relative corner-tetrad orbits.
  // The implementation follows the exact 6-state tetrad-orbit coordinate.
  private def cornerOrbit(sourceCorners: Array[Int]): Int =
    val ghost = Array.ofDim[Int](8)
    var first = 0
    var second = 4
    var i = 0

    while i < 8 do
      val occupant = sourceCorners(i)
      if occupant < 4 then
        ghost(first) = occupant
        first += 1
      else
        ghost(second) = occupant
        second += 1
      i += 1

    val g4 = ghost(0) + 4
    val g5 = ghost(1) + 4
    val g6 = ghost(2) + 4
    val g7 = ghost(3) + 4

    var expected0 = 0
    var expected1 = 0
    var expected2 = 0

    if ghost(4) == g4 then
      expected0 = g5
      expected1 = g6
      expected2 = g7
    else if ghost(4) == g5 then
      expected0 = g4
      expected1 = g7
      expected2 = g6
    else if ghost(4) == g6 then
      expected0 = g7
      expected1 = g4
      expected2 = g5
    else
      expected0 = g6
      expected1 = g5
      expected2 = g4

    if ghost(5) == expected0 then
      if ghost(6) == expected1 then 0 else 1
    else if ghost(5) == expected1 then
      if ghost(6) == expected2 then 2 else 3
    else
      if ghost(6) == expected0 then 4 else 5

  // Exact 29400-state HTR coordinate:
  //   70 corner tetrad placements x 6 corner tetrad orbits x 70 edge placements.
  private def keyFromSource(
      sourceCorners: Array[Int],
      sourceEdges: Array[Int]
  ): Int =
    var cornerMask = 0
    var i = 0
    while i < 7 do
      if sourceCorners(i) < 4 then cornerMask |= (1 << i)
      i += 1

    val partA = chooseRank(cornerMask)
    val partB = cornerOrbit(sourceCorners)

    var edgeMask = 0
    i = 4
    while i < 11 do
      if sourceEdges(i) < 8 then edgeMask |= (1 << (i - 4))
      i += 1

    val partC = chooseRank(edgeMask)

    if partA < 0 || partC < 0 then
      throw new IllegalStateException("Cube is outside the DR/HTR coordinate domain")

    partA + 70 * (partB + 6 * partC)

  // Read the current Cube state and convert it to the HTR reference numbering.
  def key(cube: Cube): Int =
    val sourceCorners = Array.ofDim[Int](8)
    val sourceEdges = Array.ofDim[Int](12)

    var i = 0
    while i < 8 do
      val userPiece = cube.corners(i).id - 1
      sourceCorners(cornerToSource(i)) = cornerToSource(userPiece)
      i += 1

    i = 0
    while i < 12 do
      val userPiece = math.abs(cube.edges(i)) - 1
      sourceEdges(edgeToSource(i)) = edgeToSource(userPiece)
      i += 1

    keyFromSource(sourceCorners, sourceEdges)

  private def permutationParity(values: Array[Int]): Int =
    var parity = 0
    var i = 0
    while i < values.length do
      var j = i + 1
      while j < values.length do
        if values(i) > values(j) then parity ^= 1
        j += 1
      i += 1
    parity

  // Build one representative for each of the 70 x 6 corner coordinates.
  // It is shared by all 70 edge coordinates, avoiding repeated 24 x 24 searches.
  private def buildCornerRepresentatives(): Array[Array[Int]] =
    val result = new Array[Array[Int]](70 * 6)
    var combination = 0

    while combination < 70 do
      val mask = fullMask(chooseMasks(combination))
      val aPositions = Array.ofDim[Int](4)
      val bPositions = Array.ofDim[Int](4)
      var aCount = 0
      var bCount = 0
      var position = 0

      while position < 8 do
        if (mask & (1 << position)) != 0 then
          aPositions(aCount) = position
          aCount += 1
        else
          bPositions(bCount) = position
          bCount += 1
        position += 1

      var orbit = 0
      while orbit < 6 do
        var found: Array[Int] = null
        var p = 0

        while p < permutations4.length && found == null do
          var q = 0
          while q < permutations4.length && found == null do
            val candidate = Array.ofDim[Int](8)
            var i = 0
            while i < 4 do
              candidate(aPositions(i)) = permutations4(p)(i)
              candidate(bPositions(i)) = 4 + permutations4(q)(i)
              i += 1

            if cornerOrbit(candidate) == orbit then
              found = candidate

            q += 1
          p += 1

        require(found != null, s"No corner representative for ($combination,$orbit)")
        result(combination * 6 + orbit) = found
        orbit += 1

      combination += 1

    result

  private def makeRepresentative(
      keyValue: Int,
      cornerRepresentatives: Array[Array[Int]]
  ): Cube =
    val cornerCombination = keyValue % 70
    val cornerTetradOrbit = (keyValue / 70) % 6
    val edgeCombination = keyValue / (70 * 6)

    val sourceCorners = cornerRepresentatives(
      cornerCombination * 6 + cornerTetradOrbit
    ).clone()

    val edgeMask = fullMask(chooseMasks(edgeCombination))
    val sourceEdges = Array.ofDim[Int](12)

    // The first source edge tetrad is already fixed by DR.
    var i = 0
    while i < 4 do
      sourceEdges(i) = i
      i += 1

    var firstTetrad = 0
    var secondTetrad = 0
    var position = 0

    while position < 8 do
      if (edgeMask & (1 << position)) != 0 then
        sourceEdges(4 + position) = 4 + firstTetrad
        firstTetrad += 1
      else
        sourceEdges(4 + position) = 8 + secondTetrad
        secondTetrad += 1
      position += 1

    // A legal cube has equal corner and edge permutation parity.
    // Swapping two edges inside the already-fixed DR slice changes only parity,
    // not the HTR coordinate.
    if permutationParity(sourceCorners) != permutationParity(sourceEdges) then
      val temp = sourceEdges(0)
      sourceEdges(0) = sourceEdges(1)
      sourceEdges(1) = temp

    val userCorners = Array.ofDim[Int](8)
    val userEdges = Array.ofDim[Int](12)

    i = 0
    while i < 8 do
      val sourcePosition = cornerToSource(i)
      userCorners(i) = sourceToCorner(sourceCorners(sourcePosition)) + 1
      i += 1

    i = 0
    while i < 12 do
      val sourcePosition = edgeToSource(i)
      userEdges(i) = sourceToEdge(sourceEdges(sourcePosition)) + 1
      i += 1

    val cube = new Cube(
      Buffer.from(userEdges),
      Buffer.from(userCorners.iterator.map(id => Corner(id, 0)))
    )

    require(
      cube.isEODone && cube.isDRDone,
      s"Internal HTR representative $keyValue is not a valid DR state"
    )

    cube

  lazy val data: HTRDatabaseData = buildDatabase()

  private def buildDatabase(): HTRDatabaseData =
    val cornerRepresentatives = buildCornerRepresentatives()
    val transitions = Array.ofDim[Int](StateCount, allowedMoves.length)

    // Build all coordinate transitions using the real Cube move methods.
    // Each move is undone immediately, so only one Cube instance per key is needed.
    var state = 0
    while state < StateCount do
      val probe = makeRepresentative(state, cornerRepresentatives)
      var moveIndex = 0

      while moveIndex < allowedMoves.length do
        probe.move(allowedMoves(moveIndex))
        transitions(state)(moveIndex) = key(probe)
        probe.move(inverseMoves(moveIndex))
        moveIndex += 1

      state += 1

    // Exact BFS in the 29400-state coordinate graph.
    val distance = Array.fill[Byte](StateCount)((-1).toByte)
    val queue = new Array[Int](StateCount)
    var head = 0
    var tail = 0
    distance(0) = 0
    queue(tail) = 0
    tail += 1

    while head < tail do
      val current = queue(head)
      head += 1
      val nextDistance = distance(current).toInt + 1
      var moveIndex = 0

      while moveIndex < allowedMoves.length do
        val next = transitions(current)(moveIndex)
        if distance(next) == (-1).toByte then
          distance(next) = nextDistance.toByte
          queue(tail) = next
          tail += 1
        moveIndex += 1

    require(
      tail == StateCount,
      s"HTR table reached only $tail of $StateCount coordinates; check move model"
    )

    // Store one optimal move and its destination for every non-goal coordinate.
    val nextMove = Array.fill[Byte](StateCount)((-1).toByte)
    val nextKey = Array.fill[Short](StateCount)((-1).toShort)
    var maximumDepth = 0
    state = 0

    while state < StateCount do
      val d = distance(state).toInt
      if d > maximumDepth then maximumDepth = d

      if state != 0 then
        var moveIndex = 0
        var found = false
        while moveIndex < allowedMoves.length && !found do
          val next = transitions(state)(moveIndex)
          if distance(next).toInt == d - 1 then
            nextMove(state) = moveIndex.toByte
            nextKey(state) = next.toShort
            found = true
          moveIndex += 1
        require(found, s"No descending HTR move for coordinate $state")

      state += 1

    println(
      s"HTR pruning table ready: $tail coordinates, maximum distance $maximumDepth"
    )

    HTRDatabaseData(distance, nextMove, nextKey, maximumDepth)
