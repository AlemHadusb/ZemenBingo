package com.example.domain

/**
 * Self-contained, 100% offline ISO/IEC 18004 QR Code encoder (Byte mode, EC Level M, Versions 1..10).
 * Produces a square matrix of dark/light modules ready to draw directly onto a Jetpack Compose Canvas.
 */
object QrCodeEncoder {

  data class QrMatrix(val size: Int, private val modules: BooleanArray) {
    fun get(x: Int, y: Int): Boolean = modules[y * size + x]
  }

  private data class VersionSpec(
    val version: Int,
    val totalDataCodewords: Int,
    val ecCodewordsPerBlock: Int,
    val numBlocksGroup1: Int,
    val dataCodewordsGroup1: Int,
    val numBlocksGroup2: Int,
    val dataCodewordsGroup2: Int,
    val maxBytePayload: Int,
  )

  // EC Level M specifications for QR versions 1..10
  private val VERSION_SPECS = listOf(
    VersionSpec(1, 16, 10, 1, 16, 0, 0, 14),
    VersionSpec(2, 28, 16, 1, 28, 0, 0, 26),
    VersionSpec(3, 44, 26, 1, 44, 0, 0, 42),
    VersionSpec(4, 64, 18, 2, 32, 0, 0, 62),
    VersionSpec(5, 86, 24, 2, 43, 0, 0, 84),
    VersionSpec(6, 108, 16, 4, 27, 0, 0, 106),
    VersionSpec(7, 124, 18, 4, 31, 0, 0, 122),
    VersionSpec(8, 154, 22, 2, 38, 2, 39, 152),
    VersionSpec(9, 182, 22, 3, 36, 2, 37, 180),
    VersionSpec(10, 216, 26, 4, 43, 1, 44, 213),
  )

  private val ALIGNMENT_POSITIONS = mapOf(
    1 to emptyList(),
    2 to listOf(6, 18),
    3 to listOf(6, 22),
    4 to listOf(6, 26),
    5 to listOf(6, 30),
    6 to listOf(6, 34),
    7 to listOf(6, 22, 38),
    8 to listOf(6, 24, 42),
    9 to listOf(6, 26, 46),
    10 to listOf(6, 28, 50),
  )

  // GF(256) exp/log tables with primitive polynomial 0x11D
  private val gfExp = IntArray(512)
  private val gfLog = IntArray(256)

  init {
    var x = 1
    for (i in 0 until 255) {
      gfExp[i] = x
      gfLog[x] = i
      x = x shl 1
      if (x and 0x100 != 0) x = x xor 0x11D
    }
    for (i in 255 until 512) {
      gfExp[i] = gfExp[i - 255]
    }
  }

  private fun gfMul(a: Int, b: Int): Int {
    if (a == 0 || b == 0) return 0
    return gfExp[gfLog[a] + gfLog[b]]
  }

  private fun rsGeneratorPoly(degree: Int): IntArray {
    var poly = intArrayOf(1)
    for (i in 0 until degree) {
      val next = IntArray(poly.size + 1)
      val factor = gfExp[i]
      for (j in poly.indices) {
        next[j] = next[j] xor poly[j]
        next[j + 1] = next[j + 1] xor gfMul(poly[j], factor)
      }
      poly = next
    }
    return poly
  }

  private fun rsComputeEc(data: IntArray, ecLen: Int): IntArray {
    val gen = rsGeneratorPoly(ecLen)
    val result = IntArray(ecLen)
    for (b in data) {
      val factor = (b and 0xFF) xor result[0]
      System.arraycopy(result, 1, result, 0, ecLen - 1)
      result[ecLen - 1] = 0
      if (factor != 0) {
        for (i in 0 until ecLen) {
          result[i] = result[i] xor gfMul(gen[i + 1], factor)
        }
      }
    }
    return result
  }

  fun encode(text: String): QrMatrix {
    val rawBytes = text.toByteArray(Charsets.UTF_8)
    val spec = VERSION_SPECS.firstOrNull { rawBytes.size <= it.maxBytePayload } ?: VERSION_SPECS.last()
    val payload = if (rawBytes.size > spec.maxBytePayload) {
      rawBytes.copyOf(spec.maxBytePayload)
    } else {
      rawBytes
    }

    val bitStream = BitWriter()
    // Byte mode indicator = 0100
    bitStream.append(0b0100, 4)
    val countBits = if (spec.version <= 9) 8 else 16
    bitStream.append(payload.size, countBits)
    for (byte in payload) {
      bitStream.append(byte.toInt() and 0xFF, 8)
    }

    val totalDataBits = spec.totalDataCodewords * 8
    val terminatorLen = minOf(4, totalDataBits - bitStream.size)
    bitStream.append(0, terminatorLen)
    while (bitStream.size % 8 != 0) {
      bitStream.append(0, 1)
    }

    val dataCodewords = IntArray(spec.totalDataCodewords)
    val existingBytes = bitStream.toByteArray()
    for (i in existingBytes.indices) {
      dataCodewords[i] = existingBytes[i].toInt() and 0xFF
    }
    var padIdx = 0
    for (i in existingBytes.size until spec.totalDataCodewords) {
      dataCodewords[i] = if (padIdx % 2 == 0) 0xEC else 0x11
      padIdx++
    }

    // Split into blocks and compute RS error correction
    val dataBlocks = mutableListOf<IntArray>()
    val ecBlocks = mutableListOf<IntArray>()
    var offset = 0
    repeat(spec.numBlocksGroup1) {
      val block = dataCodewords.copyOfRange(offset, offset + spec.dataCodewordsGroup1)
      offset += spec.dataCodewordsGroup1
      dataBlocks.add(block)
      ecBlocks.add(rsComputeEc(block, spec.ecCodewordsPerBlock))
    }
    repeat(spec.numBlocksGroup2) {
      val block = dataCodewords.copyOfRange(offset, offset + spec.dataCodewordsGroup2)
      offset += spec.dataCodewordsGroup2
      dataBlocks.add(block)
      ecBlocks.add(rsComputeEc(block, spec.ecCodewordsPerBlock))
    }

    // Interleave data codewords then EC codewords
    val interleaved = mutableListOf<Int>()
    val maxDataLen = maxOf(spec.dataCodewordsGroup1, spec.dataCodewordsGroup2)
    for (i in 0 until maxDataLen) {
      for (block in dataBlocks) {
        if (i < block.size) interleaved.add(block[i])
      }
    }
    for (i in 0 until spec.ecCodewordsPerBlock) {
      for (ec in ecBlocks) {
        if (i < ec.size) interleaved.add(ec[i])
      }
    }

    val finalBits = BitWriter()
    for (cw in interleaved) {
      finalBits.append(cw, 8)
    }

    val size = 17 + spec.version * 4
    val baseModules = BooleanArray(size * size)
    val isFunction = BooleanArray(size * size)

    fun setFunction(x: Int, y: Int, dark: Boolean) {
      baseModules[y * size + x] = dark
      isFunction[y * size + x] = true
    }

    fun placeFinder(cx: Int, cy: Int) {
      for (dy in -4..4) {
        for (dx in -4..4) {
          val x = cx + dx
          val y = cy + dy
          if (x !in 0 until size || y !in 0 until size) continue
          val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
          setFunction(x, y, dist != 2 && dist != 4)
        }
      }
    }

    // 3 finder patterns
    placeFinder(3, 3)
    placeFinder(size - 4, 3)
    placeFinder(3, size - 4)

    // Timing patterns
    for (i in 0 until size) {
      if (!isFunction[6 * size + i]) setFunction(i, 6, i % 2 == 0)
      if (!isFunction[i * size + 6]) setFunction(6, i, i % 2 == 0)
    }

    // Alignment patterns
    val align = ALIGNMENT_POSITIONS[spec.version].orEmpty()
    for (ay in align) {
      for (ax in align) {
        if ((ax == 6 && ay == 6) || (ax == 6 && ay == size - 7) || (ax == size - 7 && ay == 6)) continue
        for (dy in -2..2) {
          for (dx in -2..2) {
            val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
            setFunction(ax + dx, ay + dy, dist != 1)
          }
        }
      }
    }

    // Reserve format info strips + dark module
    for (i in 0..8) {
      if (i != 6) {
        isFunction[8 * size + i] = true
        isFunction[i * size + 8] = true
      }
    }
    for (i in 0..7) {
      isFunction[8 * size + (size - 1 - i)] = true
      isFunction[(size - 1 - i) * size + 8] = true
    }
    setFunction(8, size - 8, true) // Dark module

    // Version info for v >= 7
    if (spec.version >= 7) {
      val vBits = computeVersionBits(spec.version)
      for (i in 0 until 18) {
        val dark = ((vBits shr i) and 1) == 1
        val a = size - 11 + (i % 3)
        val b = i / 3
        setFunction(a, b, dark)
        setFunction(b, a, dark)
      }
    }

    // Zigzag place data bits
    var bitIndex = 0
    val totalBits = finalBits.size
    var right = size - 1
    while (right >= 1) {
      if (right == 6) right--
      for (vert in 0 until size) {
        for (j in 0..1) {
          val x = right - j
          val upward = ((right + 1) and 2) == 0
          val y = if (upward) size - 1 - vert else vert
          if (!isFunction[y * size + x]) {
            val dark = if (bitIndex < totalBits) finalBits.get(bitIndex) else false
            baseModules[y * size + x] = dark
            bitIndex++
          }
        }
      }
      right -= 2
    }

    // Evaluate all 8 masks and pick lowest penalty
    var bestMask = 0
    var bestPenalty = Int.MAX_VALUE
    var bestModules = baseModules

    for (mask in 0..7) {
      val candidate = baseModules.copyOf()
      for (y in 0 until size) {
        for (x in 0 until size) {
          if (!isFunction[y * size + x] && shouldInvert(mask, x, y)) {
            candidate[y * size + x] = !candidate[y * size + x]
          }
        }
      }
      writeFormatInfo(candidate, size, mask)
      val penalty = computePenalty(candidate, size)
      if (penalty < bestPenalty) {
        bestPenalty = penalty
        bestMask = mask
        bestModules = candidate
      }
    }

    // Suppress unused warning
    if (bestMask < 0) return QrMatrix(size, baseModules)
    return QrMatrix(size, bestModules)
  }

  private fun shouldInvert(mask: Int, x: Int, y: Int): Boolean = when (mask) {
    0 -> (x + y) % 2 == 0
    1 -> y % 2 == 0
    2 -> x % 3 == 0
    3 -> (x + y) % 3 == 0
    4 -> (y / 2 + x / 3) % 2 == 0
    5 -> ((x * y) % 2) + ((x * y) % 3) == 0
    6 -> (((x * y) % 2) + ((x * y) % 3)) % 2 == 0
    else -> (((x + y) % 2) + ((x * y) % 3)) % 2 == 0
  }

  private fun writeFormatInfo(modules: BooleanArray, size: Int, mask: Int) {
    // EC level M = 00
    val data = (0b00 shl 3) or mask
    var rem = data
    repeat(10) {
      rem = (rem shl 1) xor (((rem shr 9) and 1) * 0x537)
    }
    val bits = ((data shl 10) or rem) xor 0x5412

    fun bit(i: Int): Boolean = ((bits shr i) and 1) == 1

    // Top-left vertical
    for (i in 0..5) modules[i * size + 8] = bit(i)
    modules[7 * size + 8] = bit(6)
    modules[8 * size + 8] = bit(7)
    modules[8 * size + 7] = bit(8)
    for (i in 9..14) modules[8 * size + (14 - i)] = bit(i)

    // Bottom-left & top-right
    for (i in 0..7) modules[8 * size + (size - 1 - i)] = bit(i)
    for (i in 8..14) modules[(size - 15 + i) * size + 8] = bit(i)
  }

  private fun computeVersionBits(version: Int): Int {
    var rem = version
    repeat(12) {
      rem = (rem shl 1) xor (((rem shr 11) and 1) * 0x1F25)
    }
    return (version shl 12) or rem
  }

  private fun computePenalty(m: BooleanArray, size: Int): Int {
    var penalty = 0
    // Runs of 5+ same color in rows and cols
    for (y in 0 until size) {
      var runColor = m[y * size]
      var runLen = 1
      for (x in 1 until size) {
        val c = m[y * size + x]
        if (c == runColor) {
          runLen++
        } else {
          if (runLen >= 5) penalty += 3 + (runLen - 5)
          runColor = c
          runLen = 1
        }
      }
      if (runLen >= 5) penalty += 3 + (runLen - 5)
    }
    for (x in 0 until size) {
      var runColor = m[x]
      var runLen = 1
      for (y in 1 until size) {
        val c = m[y * size + x]
        if (c == runColor) {
          runLen++
        } else {
          if (runLen >= 5) penalty += 3 + (runLen - 5)
          runColor = c
          runLen = 1
        }
      }
      if (runLen >= 5) penalty += 3 + (runLen - 5)
    }
    // 2x2 blocks
    for (y in 0 until size - 1) {
      for (x in 0 until size - 1) {
        val c = m[y * size + x]
        if (c == m[y * size + x + 1] && c == m[(y + 1) * size + x] && c == m[(y + 1) * size + x + 1]) {
          penalty += 3
        }
      }
    }
    return penalty
  }

  private class BitWriter {
    private val bits = BooleanArray(3200)
    var size: Int = 0
      private set

    fun append(value: Int, length: Int) {
      for (i in length - 1 downTo 0) {
        if (size < bits.size) {
          bits[size++] = ((value shr i) and 1) == 1
        }
      }
    }

    fun get(index: Int): Boolean = bits[index]

    fun toByteArray(): ByteArray {
      val len = (size + 7) / 8
      val out = ByteArray(len)
      for (i in 0 until size) {
        if (bits[i]) {
          out[i / 8] = (out[i / 8].toInt() or (1 shl (7 - (i % 8)))).toByte()
        }
      }
      return out
    }
  }
}
