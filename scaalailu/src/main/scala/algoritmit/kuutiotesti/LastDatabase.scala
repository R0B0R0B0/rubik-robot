package algoritmit.kuutiotesti

import scala.collection.mutable.Buffer

/**
 * Exact solver for the HTR subgroup using only five half turns.
 *
 * The database enumerates the complete subgroup (663,552 states) once.
 * Each state is identified by a Lehmer rank of the corner permutation
 * and a Lehmer rank of the edge permutation. No Cube objects are created
 * in the BFS itself; the move permutations are extracted from Cube once.
 */
private[kuutiotesti] object LastDatabase:

  // B, B', and B2 are intentionally absent.
  // Each move is an involution, so the same move leads back to the parent.
  val allowedMoves: Vector[String] =
    Vector("R2", "L2", "U2", "D2", "F2")

  val StateCount: Int = 663552

  private val HashCapacity = 1 << 20
  private val HashMask = HashCapacity - 1

  // Factorials 0! through 12!. All Lehmer ranks fit in a signed Int.
  private val factorials = Array(
    1, 1, 2, 6, 24, 120, 720,
    5040, 40320, 362880, 3628800,
    39916800, 479001600
  )

  private final case class Table(
      parent: Array[Int],
      moveToParent: Array[Byte],
      hashKeys: Array[Long],
      hashValues: Array[Int],
      maxDepth: Int
  )

  // SplitMix-inspired integer hash. The value arrays use zero as the
  // empty-slot marker; stored node indexes are therefore index + 1.
  private def hashSlot(key: Long): Int =
    var x = (key ^ (key >>> 32)).toInt
    x = ((x >>> 16) ^ x) * 0x45d9f3b
    x = ((x >>> 16) ^ x) * 0x45d9f3b
    x = (x >>> 16) ^ x
    x & HashMask

  private def findIndex(
      key: Long,
      hashKeys: Array[Long],
      hashValues: Array[Int]
  ): Int =
    var slot = hashSlot(key)
    while hashValues(slot) != 0 do
      if hashKeys(slot) == key then
        return hashValues(slot) - 1
      slot = (slot + 1) & HashMask
    -1

  private def insert(
      key: Long,
      index: Int,
      hashKeys: Array[Long],
      hashValues: Array[Int]
  ): Unit =
    var slot = hashSlot(key)
    while hashValues(slot) != 0 do
      if hashKeys(slot) == key then
        throw new IllegalStateException(s"Duplicate last-layer state: $key")
      slot = (slot + 1) & HashMask
    hashKeys(slot) = key
    hashValues(slot) = index + 1

  private def rankPermutation(values: Array[Int], size: Int): Int =
    var rank = 0
    var i = 0
    while i < size do
      var smaller = 0
      var j = i + 1
      while j < size do
        if values(j) < values(i) then smaller += 1
        j += 1
      rank += smaller * factorials(size - 1 - i)
      i += 1
    rank

  private def unrankPermutation(
      rankValue: Int,
      size: Int,
      output: Array[Int],
      available: Array[Int]
  ): Unit =
    var i = 0
    while i < size do
      available(i) = i
      i += 1

    var remainder = rankValue
    i = 0
    while i < size do
      val factor = factorials(size - 1 - i)
      val digit = remainder / factor
      remainder %= factor

      output(i) = available(digit)

      var j = digit
      while j < size - i - 1 do
        available(j) = available(j + 1)
        j += 1

      i += 1

  private def validPermutation(values: Array[Int], size: Int): Boolean =
    val seen = new Array[Boolean](size)
    var i = 0
    while i < size do
      val value = values(i)
      if value < 0 || value >= size || seen(value) then return false
      seen(value) = true
      i += 1
    true

  /**
   * Encode one Cube state. EO/DR/HTR preconditions are checked by Cube.doLast;
   * here we also reject malformed piece IDs and nonzero corner orientations.
   */
  private def encodeCube(cube: Cube): Option[Long] =
    if cube.edges.length != 12 || cube.corners.length != 8 then
      return None

    val edges = new Array[Int](12)
    val corners = new Array[Int](8)

    var i = 0
    while i < 12 do
      val id = cube.edges(i)
      // EO must be complete: a negative edge value means flipped.
      if id < 1 || id > 12 then return None
      edges(i) = id - 1
      i += 1

    i = 0
    while i < 8 do
      val corner = cube.corners(i)
      if corner.id < 1 || corner.id > 8 || corner.ori != 0 then
        return None
      corners(i) = corner.id - 1
      i += 1

    if !validPermutation(edges, 12) || !validPermutation(corners, 8) then
      return None

    val cornerRank = rankPermutation(corners, 8)
    val edgeRank = rankPermutation(edges, 12)
    Some((edgeRank.toLong << 16) | cornerRank.toLong)

  private def buildMoveSources(): (Array[Array[Int]], Array[Array[Int]]) =
    val probe = new Cube(
      Buffer.from(1 to 12),
      Buffer.from((1 to 8).map(i => Corner(i, 0)))
    )

    val edgeSources = Array.ofDim[Int](allowedMoves.length, 12)
    val cornerSources = Array.ofDim[Int](allowedMoves.length, 8)

    var moveIndex = 0
    while moveIndex < allowedMoves.length do
      val move = allowedMoves(moveIndex)
      probe.move(move)

      var i = 0
      while i < 12 do
        edgeSources(moveIndex)(i) = probe.edges(i) - 1
        i += 1

      i = 0
      while i < 8 do
        cornerSources(moveIndex)(i) = probe.corners(i).id - 1
        i += 1

      // All five allowed moves are half turns and must be self-inverse.
      probe.move(move)

      i = 0
      while i < 12 do
        require(probe.edges(i) == i + 1, s"$move is not an edge involution")
        i += 1

      i = 0
      while i < 8 do
        require(
          probe.corners(i) == Corner(i + 1, 0),
          s"$move is not a corner involution"
        )
        i += 1

      moveIndex += 1

    (edgeSources, cornerSources)

  private lazy val table: Table = buildTable()

  private def buildTable(): Table =
    println("Rakennetaan viimeisen vaiheen tietokantaa (663 552 tilaa)...")

    val (edgeSources, cornerSources) = buildMoveSources()

    // BFS queue: queue index is also the node index in parent/moveToParent.
    val queue = new Array[Long](StateCount)
    val parent = Array.fill[Int](StateCount)(-1)
    val moveToParent = Array.fill[Byte](StateCount)((-1).toByte)

    // Open-addressed primitive Long -> Int map.
    // Load factor is about 0.633 at completion.
    val hashKeys = new Array[Long](HashCapacity)
    val hashValues = new Array[Int](HashCapacity)

    queue(0) = 0L // solved corner and edge permutation ranks are both zero
    parent(0) = 0
    insert(0L, 0, hashKeys, hashValues)

    // Reused scratch arrays. No per-node or per-move array allocations.
    val cornerPermutation = new Array[Int](8)
    val edgePermutation = new Array[Int](12)
    val movedCorners = new Array[Int](8)
    val movedEdges = new Array[Int](12)
    val availableCorners = new Array[Int](8)
    val availableEdges = new Array[Int](12)

    var head = 0
    var tail = 1
    var maxDepth = 0
    val depth = new Array[Byte](StateCount)

    while head < tail do
      val currentKey = queue(head)
      val currentDepth = depth(head).toInt

      unrankPermutation(
        (currentKey & 0xFFFFL).toInt,
        8,
        cornerPermutation,
        availableCorners
      )
      unrankPermutation(
        (currentKey >>> 16).toInt,
        12,
        edgePermutation,
        availableEdges
      )

      var moveIndex = 0
      while moveIndex < allowedMoves.length do
        var i = 0
        while i < 8 do
          movedCorners(i) = cornerPermutation(cornerSources(moveIndex)(i))
          i += 1

        i = 0
        while i < 12 do
          movedEdges(i) = edgePermutation(edgeSources(moveIndex)(i))
          i += 1

        val cornerRank = rankPermutation(movedCorners, 8)
        val edgeRank = rankPermutation(movedEdges, 12)
        val nextKey = (edgeRank.toLong << 16) | cornerRank.toLong

        if findIndex(nextKey, hashKeys, hashValues) < 0 then
          if tail >= StateCount then
            throw new IllegalStateException(
              s"Last-layer group exceeded expected size $StateCount"
            )

          queue(tail) = nextKey
          parent(tail) = head
          // Every allowed move is its own inverse: child -> parent uses same move.
          moveToParent(tail) = moveIndex.toByte
          depth(tail) = (currentDepth + 1).toByte
          if currentDepth + 1 > maxDepth then maxDepth = currentDepth + 1

          insert(nextKey, tail, hashKeys, hashValues)
          tail += 1

        moveIndex += 1

      head += 1

    require(
      tail == StateCount,
      s"Five non-B half turns reached $tail states; expected $StateCount"
    )

    println(
      s"Viimeisen vaiheen tietokanta valmis: $tail tilaa, halkaisija BFS-puussa $maxDepth."
    )

    Table(parent, moveToParent, hashKeys, hashValues, maxDepth)

  /** Returns the shortest solution using only R2, L2, U2, D2, F2. */
  def solution(cube: Cube): Option[Vector[String]] =
    val key = encodeCube(cube)
    if key.isEmpty then return None

    val data = table
    val nodeIndex = findIndex(key.get, data.hashKeys, data.hashValues)
    if nodeIndex < 0 then return None

    val builder = Vector.newBuilder[String]
    var node = nodeIndex
    var steps = 0

    while node != 0 do
      val moveIndex = data.moveToParent(node).toInt
      if moveIndex < 0 || moveIndex >= allowedMoves.length then
        return None

      builder += allowedMoves(moveIndex)
      node = data.parent(node)
      steps += 1

      if steps > data.maxDepth then
        return None

    Some(builder.result())
