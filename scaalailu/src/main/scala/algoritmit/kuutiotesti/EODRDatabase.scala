package algoritmit.kuutiotesti

import scala.collection.mutable
import scala.collection.mutable.Buffer

/**
 * Joint EO-DR search for the project's custom Cube model.
 *
 * It searches the complete B-free face-turn set, but accepts an EO endpoint
 * only when its DR coordinate belongs to the component solved by
 * DRDatabase's EO-preserving move set. The actual DR path is then read from
 * DRDatabase.
 *
 * Search state = (12-bit edge-orientation mask, DR coordinate, last two faces).
 * This is sufficient for all future EO/DR-coordinate transitions and move
 * pruning; no full Cube clone is needed inside the search.
 */
private[kuutiotesti] final case class EODRPlan(
    eoMoves: Vector[String],
    drMoves: Vector[String]
)

private[kuutiotesti] object EODRDatabase:

  private val moves = DRDatabase.coordinateMoves
  private val MoveCount = moves.length
  private val EOStateCount = 1 << 12

  // Face IDs: R=0, L=1, U=2, D=3, F=4.
  private val faceOfMove: Array[Int] =
    moves.map { move =>
      move.head match
        case 'R' => 0
        case 'L' => 1
        case 'U' => 2
        case 'D' => 3
        case 'F' => 4
        case other => throw new IllegalStateException(s"Unexpected face: $other")
    }.toArray

  private def areOpposite(a: Int, b: Int): Boolean =
    (a == 0 && b == 1) || (a == 1 && b == 0) ||
    (a == 2 && b == 3) || (a == 3 && b == 2)

  /**
   * Canonical move pruning:
   *  - never turn the same face twice in a row;
   *  - never return to a face immediately after turning its opposite;
   *  - use L before R, and D before U, for commuting opposite-face pairs.
   *
   * This preserves reachability because opposite faces commute and
   * consecutive turns of one face can be combined into one move.
   */
  private def canFollow(
      previousFace: Int,
      lastFace: Int,
      nextFace: Int
  ): Boolean =
    if nextFace == lastFace then
      false
    else if previousFace == nextFace && areOpposite(previousFace, lastFace) then
      false
    else if (lastFace == 0 && nextFace == 1) || // R before L is non-canonical
            (lastFace == 2 && nextFace == 3) then // U before D is non-canonical
      false
    else
      true

  private final case class EOMoveData(
      transitions: Array[Array[Int]],
      distances: Array[Int]
  )

  private lazy val eoData: EOMoveData = buildEOData()

  /** Build EO transitions by probing the real Cube move methods. */
  private def buildEOData(): EOMoveData =
    val sourceAtDestination = Array.ofDim[Int](MoveCount, 12)
    val flipAtDestination = Array.ofDim[Int](MoveCount)

    var moveIndex = 0
    while moveIndex < MoveCount do
      val probe = new Cube(
        Buffer.from(1 to 12),
        Buffer.from((1 to 8).map(id => Corner(id, 0)))
      )
      probe.move(moves(moveIndex))

      var destination = 0
      var flipMask = 0
      while destination < 12 do
        val signedPiece = probe.edges(destination)
        val source = math.abs(signedPiece) - 1
        require(source >= 0 && source < 12,
          s"Invalid edge permutation for ${moves(moveIndex)}")
        sourceAtDestination(moveIndex)(destination) = source
        if signedPiece < 0 then flipMask |= (1 << destination)
        destination += 1

      flipAtDestination(moveIndex) = flipMask
      moveIndex += 1

    // For each move and each 12-bit EO mask, compute the destination mask.
    val transitions = Array.ofDim[Int](MoveCount, EOStateCount)
    moveIndex = 0
    while moveIndex < MoveCount do
      var mask = 0
      while mask < EOStateCount do
        var movedMask = 0
        var destination = 0
        while destination < 12 do
          val source = sourceAtDestination(moveIndex)(destination)
          if (mask & (1 << source)) != 0 then
            movedMask |= (1 << destination)
          destination += 1

        transitions(moveIndex)(mask) = movedMask ^ flipAtDestination(moveIndex)
        mask += 1
      moveIndex += 1

    // Exact distance in the EO-only projection. This remains an admissible
    // lower bound for the joint EO-DR search.
    val distances = Array.fill[Int](EOStateCount)(-1)
    val queue = new Array[Int](EOStateCount)
    var head = 0
    var tail = 0
    distances(0) = 0
    queue(tail) = 0
    tail += 1

    while head < tail do
      val current = queue(head)
      head += 1
      val nextDistance = distances(current) + 1
      var m = 0
      while m < MoveCount do
        val next = transitions(m)(current)
        if distances(next) == -1 then
          distances(next) = nextDistance
          queue(tail) = next
          tail += 1
        m += 1

    EOMoveData(transitions, distances)


  // Exact projected distance from every DR coordinate to the set which can
  // be completed by DRDatabase's B-free EO-preserving moves. This is a second
  // admissible heuristic for the joint search. Multi-source BFS starts from
  // every coordinate already present in the DR database.
  private lazy val drCompatibilityDistance: Array[Short] =
    println("Rakennetaan EO-DR-yhteishaun DR-yhteensopivuustaulukkoa...")

    val distance = Array.fill[Short](DRDatabase.StateCount)((-1).toShort)
    val queue = new Array[Int](DRDatabase.StateCount)
    var head = 0
    var tail = 0
    var key = 0

    while key < DRDatabase.StateCount do
      if DRDatabase.isReachableKey(key) then
        distance(key) = 0
        queue(tail) = key
        tail += 1
      key += 1

    while head < tail do
      val current = queue(head)
      head += 1
      val nextDistance = distance(current).toInt + 1

      var moveIndex = 0
      while moveIndex < MoveCount do
        val next = DRDatabase.transitionCoordinate(current, moveIndex)
        if distance(next) == (-1).toShort then
          distance(next) = nextDistance.toShort
          queue(tail) = next
          tail += 1
        moveIndex += 1

    println(
      s"EO-DR-yhteensopivuustaulukko valmis: $tail / ${DRDatabase.StateCount} koordinaattia."
    )
    distance

  private def edgeOrientationMask(cube: Cube): Int =
    var mask = 0
    var i = 0
    while i < 12 do
      if cube.edges(i) < 0 then mask |= (1 << i)
      i += 1
    mask

  private def packState(
      eoMask: Int,
      drKey: Int,
      previousFace: Int,
      lastFace: Int
  ): Long =
    val coordinate = eoMask.toLong * DRDatabase.StateCount.toLong + drKey.toLong
    val context = ((previousFace & 7) << 3) | (lastFace & 7)
    (coordinate << 6) | context.toLong

  /**
   * Find a shortest B-free EO prefix which ends in the DR database's
   * reachable component, then append the shortest DR path from that state.
   * maxDepth limits only the joint EO-DR prefix, not the later phases.
   */
  def findPath(cube: Cube, maxDepth: Int = 24): Option[EODRPlan] =
    require(maxDepth >= 0, "maxDepth must be non-negative")

    val startEO = edgeOrientationMask(cube)
    val startDR = DRDatabase.coordinate(cube) match
      case Some(key) => key
      case None => return None

    val data = eoData
    val eoHeuristic = data.distances(startEO)
    if eoHeuristic < 0 then return None

    // Build both compact pattern databases once before the recursive search.
    DRDatabase.isReachableKey(startDR)
    val drDistance = drCompatibilityDistance
    val startDRHeuristic = drDistance(startDR).toInt
    if startDRHeuristic < 0 then return None

    val initialHeuristic = math.max(eoHeuristic, startDRHeuristic)
    if initialHeuristic > maxDepth then return None

    val path = new Array[Int](maxDepth + 1)
    val transposition = mutable.LongMap.empty[Int]

    var foundPlan: Option[EODRPlan] = None
    val Found = -1

    def search(
        eoMask: Int,
        drKey: Int,
        previousFace: Int,
        lastFace: Int,
        depth: Int,
        bound: Int
    ): Int =
      val eoHeuristic = data.distances(eoMask)
      val drHeuristic = drDistance(drKey).toInt
      if eoHeuristic < 0 || drHeuristic < 0 then return Int.MaxValue

      // Both coordinates must reach their goal sets. max() is admissible:
      // one move may improve both coordinates, so the bounds are not summed.
      val h = math.max(eoHeuristic, drHeuristic)
      val estimate = depth + h
      if estimate > bound then return estimate

      // The joint goal: EO is complete and the DR coordinate can be solved
      // by the B-free EO-preserving DR move set.
      if eoMask == 0 && DRDatabase.isReachableKey(drKey) then
        DRDatabase.solutionFromKey(drKey) match
          case Some(drPath) =>
            val eoPath = Vector.tabulate(depth)(i => moves(path(i)))
            foundPlan = Some(EODRPlan(eoPath, drPath))
            return Found
          case None => ()

      if depth >= bound then return depth + 1

      val stateKey = packState(eoMask, drKey, previousFace, lastFace)
      transposition.get(stateKey) match
        case Some(bestDepth) if bestDepth <= depth =>
          return Int.MaxValue
        case _ =>
          transposition.update(stateKey, depth)

      var minimumExceeded = Int.MaxValue
      var moveIndex = 0

      while moveIndex < MoveCount do
        val nextFace = faceOfMove(moveIndex)
        if canFollow(previousFace, lastFace, nextFace) then
          val nextEO = data.transitions(moveIndex)(eoMask)
          val nextDR = DRDatabase.transitionCoordinate(drKey, moveIndex)

          path(depth) = moveIndex
          val result = search(
            nextEO,
            nextDR,
            lastFace,
            nextFace,
            depth + 1,
            bound
          )

          if result == Found then return Found
          if result < minimumExceeded then minimumExceeded = result

        moveIndex += 1

      minimumExceeded

    var bound = initialHeuristic
    while bound <= maxDepth do
      transposition.clear()
      val result = search(
        startEO,
        startDR,
        previousFace = 7,
        lastFace = 7,
        depth = 0,
        bound = bound
      )

      if result == Found then return foundPlan
      if result == Int.MaxValue then return None
      bound = math.max(bound + 1, result)

    None
