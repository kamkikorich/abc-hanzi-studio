package my.abchanzi.studio.tracing

sealed interface SvgCommand {
    data class MoveTo(val point: Point2D) : SvgCommand
    data class LineTo(val point: Point2D) : SvgCommand
    data class QuadTo(val control: Point2D, val end: Point2D) : SvgCommand
    data class CubicTo(val control1: Point2D, val control2: Point2D, val end: Point2D) : SvgCommand
    data object Close : SvgCommand
}

/**
 * Pure Kotlin SVG path parser tailored for Make Me a Hanzi / hanzi-writer-data outlines.
 * Supports M/m, L/l, H/h, V/v, Q/q, C/c, Z/z and optionally maps coordinates into the 1000x1000 grid.
 */
object SvgPathData {
    private val tokenRegex = Regex("[MmLlHhVvQqCcZz]|-?\\d*\\.?\\d+(?:[eE][-+]?\\d+)?")

    fun parse(
        pathData: String,
        transformPoint: (Float, Float) -> Point2D = StrokeResampler::convertHanziPoint
    ): List<SvgCommand> {
        val tokens = tokenRegex.findAll(pathData).map { it.value }.toList()
        if (tokens.isEmpty()) return emptyList()

        val commands = ArrayList<SvgCommand>(tokens.size / 2)
        var i = 0
        var currentCmd = ' '
        var curX = 0f
        var curY = 0f
        var startX = 0f
        var startY = 0f

        fun isCommand(token: String): Boolean =
            token.length == 1 && token[0].isLetter()

        fun nextFloat(): Float {
            require(i < tokens.size) { "Unexpected end of SVG path: $pathData" }
            return tokens[i++].toFloat()
        }

        while (i < tokens.size) {
            if (isCommand(tokens[i])) {
                currentCmd = tokens[i][0]
                i++
            }
            when (currentCmd) {
                'M', 'm' -> {
                    val rawX = nextFloat()
                    val rawY = nextFloat()
                    val x = if (currentCmd == 'm') curX + rawX else rawX
                    val y = if (currentCmd == 'm') curY + rawY else rawY
                    commands.add(SvgCommand.MoveTo(transformPoint(x, y)))
                    curX = x
                    curY = y
                    startX = x
                    startY = y
                    // Implicit subsequent coordinates after M/m are L/l
                    currentCmd = if (currentCmd == 'm') 'l' else 'L'
                }

                'L', 'l' -> {
                    val rawX = nextFloat()
                    val rawY = nextFloat()
                    val x = if (currentCmd == 'l') curX + rawX else rawX
                    val y = if (currentCmd == 'l') curY + rawY else rawY
                    commands.add(SvgCommand.LineTo(transformPoint(x, y)))
                    curX = x
                    curY = y
                }

                'H', 'h' -> {
                    val rawX = nextFloat()
                    val x = if (currentCmd == 'h') curX + rawX else rawX
                    commands.add(SvgCommand.LineTo(transformPoint(x, curY)))
                    curX = x
                }

                'V', 'v' -> {
                    val rawY = nextFloat()
                    val y = if (currentCmd == 'v') curY + rawY else rawY
                    commands.add(SvgCommand.LineTo(transformPoint(curX, y)))
                    curY = y
                }

                'Q', 'q' -> {
                    val rawCx = nextFloat()
                    val rawCy = nextFloat()
                    val rawX = nextFloat()
                    val rawY = nextFloat()
                    val cx = if (currentCmd == 'q') curX + rawCx else rawCx
                    val cy = if (currentCmd == 'q') curY + rawCy else rawCy
                    val x = if (currentCmd == 'q') curX + rawX else rawX
                    val y = if (currentCmd == 'q') curY + rawY else rawY
                    commands.add(
                        SvgCommand.QuadTo(
                            control = transformPoint(cx, cy),
                            end = transformPoint(x, y)
                        )
                    )
                    curX = x
                    curY = y
                }

                'C', 'c' -> {
                    val rawC1x = nextFloat()
                    val rawC1y = nextFloat()
                    val rawC2x = nextFloat()
                    val rawC2y = nextFloat()
                    val rawX = nextFloat()
                    val rawY = nextFloat()
                    val c1x = if (currentCmd == 'c') curX + rawC1x else rawC1x
                    val c1y = if (currentCmd == 'c') curY + rawC1y else rawC1y
                    val c2x = if (currentCmd == 'c') curX + rawC2x else rawC2x
                    val c2y = if (currentCmd == 'c') curY + rawC2y else rawC2y
                    val x = if (currentCmd == 'c') curX + rawX else rawX
                    val y = if (currentCmd == 'c') curY + rawY else rawY
                    commands.add(
                        SvgCommand.CubicTo(
                            control1 = transformPoint(c1x, c1y),
                            control2 = transformPoint(c2x, c2y),
                            end = transformPoint(x, y)
                        )
                    )
                    curX = x
                    curY = y
                }

                'Z', 'z' -> {
                    commands.add(SvgCommand.Close)
                    curX = startX
                    curY = startY
                }

                else -> throw IllegalArgumentException("Unsupported SVG command '$currentCmd' in path")
            }
        }
        return commands
    }
}
