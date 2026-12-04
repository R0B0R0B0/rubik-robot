package algoritmit.kuutiotesti

import scala.collection.mutable.Buffer

/**
 * Exact coordinate database for the user's DR predicate.
 *
 * DR coordinate:
 *   - 8 corner orientation values (0..2), encoded in base 3: 3^8 = 6561
 *   - positions occupied by the four middle-slice edges, encoded as C(12,4) = 495
 *
 * The coordinate is sufficient for the current Cube.isDRDone predicate:
 * all corner ori values are zero and edge positions 4..7 contain IDs 5..8.
 *
 * Only EO-preserving moves are used. B, B', and B2 are excluded.
 * The database is built once by reverse BFS from the DR goal coordinate.
 */
private[kuutiotesti] object DRDatabase:

  // This is the same move set as the original doDR implementation,
  // with all B-axis moves removed.
  val allowedMoves: Vector[String] = Vector(
    "R", "RP", "R2",
    "L", "LP", "L2",
    "U", "UP", "U2",
    "D", "DP", "D2",
    "F2"
  )

  private val inverseMoveIndices: Array[Int] = Array(
    1, 0, 2,
    4, 3, 5,
    7, 6, 8,
    10, 9, 11,
    12
  )

  // Full B-free face-turn set used by the joint EO-DR coordinate search.
  // DR itself still uses only allowedMoves (the EO-preserving subset).
  val coordinateMoves: Vector[String] = Vector(
    "R", "RP", "R2",
    "L", "LP", "L2",
    "U", "UP", "U2",
    "D", "DP", "D2",
    "F", "FP", "F2"
  )

  private val coordinateMoveIndex = coordinateMoves.zipWithIndex.toMap
  private val drCoordinateMoveIndices = allowedMoves.map(m => coordinateMoveIndex(m))
  private val MoveCount = coordinateMoves.length
  private val CornerOriCount = 6561 // 3^8
  private val EdgeCombinationCount = 495 // C(12,4)
  val StateCount: Int = CornerOriCount * EdgeCombinationCount

  private val powersOfThree: Array[Int] = {
    val result = Array.ofDim[Int](8)
    result(0) = 1
    var i = 1
    while i < 8 do
      result(i) = result(i - 1) * 3
      i += 1
    result
  }

  private final case class MoveData(
      edgeSourceAtDestination: Array[Array[Int]],
      cornerSourceAtDestination: Array[Array[Int]],
      cornerOutputOrientation: Array[Array[Array[Int]]],
      edgeTransitions: Array[Array[Int]],
      orientationTransitions: Array[Array[Int]]
  )

  private final case class DatabaseData(
      nextMove: Array[Byte],
      reachableStates: Int,
      maxDepth: Int
  )

  private final case class EdgeCombinationData(
      masks: Array[Int],
      rankOfMask: Array[Int]
  )

  private val edgeCombinationData: EdgeCombinationData = {
    val rankOfMask = Array.fill[Int](1 << 12)(-1)
    val masks = Array.ofDim[Int](EdgeCombinationCount)
    var count = 0
    var mask = 0

    while mask < (1 << 12) do
      if Integer.bitCount(mask) == 4 then
        rankOfMask(mask) = count
        masks(count) = mask
        count += 1
      mask += 1

    require(
      count == EdgeCombinationCount,
      s"Invalid edge combination count: $count"
    )

    EdgeCombinationData(masks, rankOfMask)
  }

  private val edgeMasks = edgeCombinationData.masks
  private val edgeMaskRank = edgeCombinationData.rankOfMask

  // DR goal: all four middle-slice edges occupy positions 4,5,6,7;
  // every corner has orientation 0.
  private val goalEdgeMask = (1 << 4) | (1 << 5) | (1 << 6) | (1 << 7)
  private val goalEdgeRank = edgeMaskRank(goalEdgeMask)
  private val goalKey = goalEdgeRank * CornerOriCount

  /**
   * Build the permutations and orientation transformations by executing
   * the actual Cube methods. This keeps the database aligned with the
   * project's own corner-orientation convention.
   */
  private lazy val moveData: MoveData = buildMoveData()

  private def solvedCubeWithCornerOrientation(orientation: Int): Cube =
    new Cube(
      Buffer.from(1 to 12),
      Buffer.from((1 to 8).map(id => Corner(id, orientation)))
    )

  private def buildMoveData(): MoveData =
    val edgeSourceAtDestination =
      Array.ofDim[Int](MoveCount, 12)

    val cornerSourceAtDestination =
      Array.ofDim[Int](MoveCount, 8)

    // [move][destination position][input orientation]
    val cornerOutputOrientation =
      Array.ofDim[Int](MoveCount, 8, 3)

    var moveIndex = 0
    while moveIndex < MoveCount do
      val move = coordinateMoves(moveIndex)

      val permutationProbe = solvedCubeWithCornerOrientation(0)
      permutationProbe.move(move)

      // The DR coordinate tracks edge identities by absolute ID. F/FP
      // are included here for the joint EO-DR search and may flip signs.
      var i = 0
      while i < 12 do
        val edgeId = math.abs(permutationProbe.edges(i))
        require(
          edgeId >= 1 && edgeId <= 12,
          s"Invalid edge ID after $move at position $i"
        )
        edgeSourceAtDestination(moveIndex)(i) = edgeId - 1
        i += 1

      i = 0
      while i < 8 do
        val cornerId = permutationProbe.corners(i).id
        require(
          cornerId >= 1 && cornerId <= 8,
          s"Invalid corner ID after DR move $move"
        )
        cornerSourceAtDestination(moveIndex)(i) = cornerId - 1
        i += 1

      // Probe all three possible input orientations. The output is stored
      // per destination because the user's move methods rotate only the
      // four corners belonging to the turned face.
      var inputOrientation = 0
      while inputOrientation < 3 do
        val orientationProbe =
          solvedCubeWithCornerOrientation(inputOrientation)
        orientationProbe.move(move)

        i = 0
        while i < 8 do
          val outputOrientation = orientationProbe.corners(i).ori
          require(
            outputOrientation >= 0 && outputOrientation <= 2,
            s"Invalid corner orientation after $move"
          )
          cornerOutputOrientation(moveIndex)(i)(inputOrientation) =
            outputOrientation
          i += 1

        inputOrientation += 1

      moveIndex += 1

    // Precompute every possible edge-slice-mask transition.
    val edgeTransitions =
      Array.ofDim[Int](MoveCount, EdgeCombinationCount)

    moveIndex = 0
    while moveIndex < MoveCount do
      var rank = 0
      while rank < EdgeCombinationCount do
        val oldMask = edgeMasks(rank)
        var newMask = 0
        var destination = 0

        while destination < 12 do
          val source = edgeSourceAtDestination(moveIndex)(destination)
          if (oldMask & (1 << source)) != 0 then
            newMask |= (1 << destination)
          destination += 1

        val newRank = edgeMaskRank(newMask)
        require(newRank >= 0, s"Invalid edge-mask transition for ${coordinateMoves(moveIndex)}")
        edgeTransitions(moveIndex)(rank) = newRank
        rank += 1

      moveIndex += 1

    // Precompute every possible corner-orientation transition.
    // The state is encoded with one base-3 digit per corner position.
    val orientationTransitions =
      Array.ofDim[Int](MoveCount, CornerOriCount)

    moveIndex = 0
    while moveIndex < MoveCount do
      var code = 0
      while code < CornerOriCount do
        var newCode = 0
        var destination = 0

        while destination < 8 do
          val source = cornerSourceAtDestination(moveIndex)(destination)
          val oldOrientation =
            (code / powersOfThree(source)) % 3
          val newOrientation =
            cornerOutputOrientation(moveIndex)(destination)(oldOrientation)

          newCode += newOrientation * powersOfThree(destination)
          destination += 1

        orientationTransitions(moveIndex)(code) = newCode
        code += 1

      moveIndex += 1

    MoveData(
      edgeSourceAtDestination,
      cornerSourceAtDestination,
      cornerOutputOrientation,
      edgeTransitions,
      orientationTransitions
    )

  /** Encode the DR coordinate. requireEO=true is used by the DR solver;
    * requireEO=false is used while the joint EO-DR search is still orienting edges.
    */
  private def encode(cube: Cube, requireEO: Boolean): Option[Int] =
    if cube.edges.length != 12 || cube.corners.length != 8 then
      return None

    // EO must already be complete. Also reject malformed edge permutations.
    var seenEdges = 0
    var edgeMask = 0
    var i = 0
    while i < 12 do
      val signedId = cube.edges(i)
      if signedId == 0 || (requireEO && signedId < 0) then return None
      val id = math.abs(signedId)
      if id < 1 || id > 12 then return None
      val bit = 1 << (id - 1)
      if (seenEdges & bit) != 0 then return None
      seenEdges |= bit

      if id >= 5 && id <= 8 then
        edgeMask |= (1 << i)

      i += 1

    if seenEdges != (1 << 12) - 1 then return None

    // Corner piece IDs are validated even though the DR goal depends on
    // the orientation values rather than the corner permutation.
    var seenCorners = 0
    var orientationCode = 0
    i = 0
    while i < 8 do
      val corner = cube.corners(i)
      if corner.id < 1 || corner.id > 8 then return None
      val bit = 1 << (corner.id - 1)
      if (seenCorners & bit) != 0 then return None
      seenCorners |= bit

      if corner.ori < 0 || corner.ori > 2 then return None
      orientationCode += corner.ori * powersOfThree(i)
      i += 1

    if seenCorners != (1 << 8) - 1 then return None
    if Integer.bitCount(edgeMask) != 4 then return None

    val edgeRank = edgeMaskRank(edgeMask)
    if edgeRank < 0 then None
    else Some(edgeRank * CornerOriCount + orientationCode)

  private def nextKey(key: Int, moveIndex: Int): Int =
    val edgeRank = key / CornerOriCount
    val orientationCode = key - edgeRank * CornerOriCount
    val transitions = moveData

    val nextEdgeRank = transitions.edgeTransitions(moveIndex)(edgeRank)
    val nextOrientationCode =
      transitions.orientationTransitions(moveIndex)(orientationCode)

    nextEdgeRank * CornerOriCount + nextOrientationCode

  private lazy val database: DatabaseData = buildDatabase()

  private def buildDatabase(): DatabaseData =
    println(
      s"Rakennetaan DR pruning tablea (${StateCount} mahdollista koordinaattia)..."
    )

    // -1 = not reached; -2 = goal; 0..12 = move leading toward the goal.
    val nextMove = Array.fill[Byte](StateCount)((-1).toByte)
    val queue = new Array[Int](StateCount)

    nextMove(goalKey) = (-2).toByte
    queue(0) = goalKey

    var head = 0
    var tail = 1
    var depth = 0
    var maxDepth = 0

    // Reverse BFS. When parent --move--> child is discovered, store the
    // inverse move at child so that following nextMove always goes to a
    // state one BFS layer closer to the goal.
    while head < tail do
      val currentLayerEnd = tail

      while head < currentLayerEnd do
        val currentKey = queue(head)
        head += 1

        var moveIndex = 0
        while moveIndex < allowedMoves.length do
          val childKey = nextKey(currentKey, drCoordinateMoveIndices(moveIndex))

          if nextMove(childKey) == (-1).toByte then
            nextMove(childKey) = inverseMoveIndices(moveIndex).toByte

            if tail >= StateCount then
              throw new IllegalStateException(
                "DR coordinate queue exceeded its theoretical size"
              )

            queue(tail) = childKey
            tail += 1

          moveIndex += 1

      if head < tail then
        depth += 1
        maxDepth = depth

    println(
      s"DR pruning table valmis: $tail saavutettavaa tilaa / $StateCount, " +
      s"suurin etäisyys $maxDepth siirtoa."
    )

    DatabaseData(nextMove, tail, maxDepth)

  /** Coordinate key, also available before EO is complete. */
  def coordinate(cube: Cube): Option[Int] = encode(cube, requireEO = false)

  /** True when this DR coordinate belongs to the B-free DR component. */
  def isReachableKey(key: Int): Boolean =
    key >= 0 && key < StateCount && database.nextMove(key) != (-1).toByte

  /** Apply one of coordinateMoves to a DR coordinate (edge slice + corner orientation). */
  def transitionCoordinate(key: Int, coordinateMove: Int): Int =
    require(key >= 0 && key < StateCount, s"Invalid DR coordinate: $key")
    require(coordinateMove >= 0 && coordinateMove < MoveCount,
      s"Invalid coordinate move index: $coordinateMove")
    nextKey(key, coordinateMove)

  /** Returns a shortest DR solution from a previously encoded coordinate. */
  def solutionFromKey(start: Int): Option[Vector[String]] =
    if start < 0 || start >= StateCount then return None

    val data = database
    if data.nextMove(start) == (-1).toByte then return None
    if start == goalKey then return Some(Vector.empty[String])

    val result = Vector.newBuilder[String]
    var currentKey = start
    var steps = 0

    while currentKey != goalKey do
      val moveIndex = data.nextMove(currentKey).toInt

      if moveIndex < 0 || moveIndex >= allowedMoves.length then
        return None

      result += allowedMoves(moveIndex)
      currentKey = nextKey(currentKey, drCoordinateMoveIndices(moveIndex))
      steps += 1

      if steps > data.maxDepth then return None

    Some(result.result())

  /** Returns a shortest DR solution using only allowedMoves. */
  def solution(cube: Cube): Option[Vector[String]] =
    encode(cube, requireEO = true).flatMap(solutionFromKey)

  def reachableStateCount: Int = database.reachableStates
  def maximumDepth: Int = database.maxDepth
