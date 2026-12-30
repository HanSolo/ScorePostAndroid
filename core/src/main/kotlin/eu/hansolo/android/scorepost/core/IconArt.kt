package eu.hansolo.android.scorepost.core

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Own simple drawings for the symbols iOS takes from SF Symbols (which may only be used on Apple platforms).
 * Coordinates are 0...1; everything is drawn in one color.
 */
object IconArt {
    /** [points] as x0, y0, x1, y1 ...; [width] > 0 strokes a line (closed if [closed]), 0 fills the area. */
    class Stroke(val points: List<Double>, val width: Double, val closed: Boolean)

    class Group(val title: String, val choices: List<Pair<String, String>>)

    /** The symbols of the iOS catalog, in its order: iOS symbol name to label. */
    val groups: List<Group> = listOf(
        group("Basketball", "basketball.fill" to "Basketball", "basketball" to "Basketball outline", "figure.basketball" to "Basketball player"),
        group("Volleyball", "volleyball.fill" to "Volleyball", "volleyball" to "Volleyball outline", "figure.volleyball" to "Volleyball player"),
        group("Ice hockey", "hockey.puck.fill" to "Hockey puck", "hockey.puck" to "Puck outline", "figure.hockey" to "Hockey player",
              "figure.skating" to "Skater"),
        group("Soccer", "soccerball" to "Soccer", "soccerball.inverse" to "Soccer inverse", "figure.soccer" to "Soccer player"),
        group("Handball", "figure.handball" to "Handball player", "sportscourt.fill" to "Court"),
        group("Football", "football.fill" to "Football", "football" to "Football outline", "figure.american.football" to "Football player"),
        group("Rugby", "rugbyball.fill" to "Rugby ball", "figure.rugby" to "Rugby player"),
        group("Baseball", "baseball.fill" to "Baseball", "baseball" to "Baseball outline", "figure.baseball" to "Batter"),
        group("Tennis", "tennisball.fill" to "Tennis ball", "tennisball" to "Tennis outline", "figure.tennis" to "Tennis player"),
        group("Racket sports", "figure.badminton" to "Badminton", "figure.table.tennis" to "Table tennis",
              "figure.squash" to "Squash", "figure.pickleball" to "Pickleball"),
        group("Field sports", "figure.field.hockey" to "Field hockey", "figure.lacrosse" to "Lacrosse",
              "figure.cricket" to "Cricket", "cricket.ball.fill" to "Cricket ball", "figure.golf" to "Golf"),
        group("Water", "figure.waterpolo" to "Water polo", "figure.pool.swim" to "Swimming", "figure.rowing" to "Rowing",
              "figure.water.fitness" to "Water fitness"),
        group("Winter", "figure.skiing.downhill" to "Skiing", "figure.snowboarding" to "Snowboarding",
              "figure.curling" to "Curling", "snowflake" to "Snowflake"),
        group("Combat and other", "figure.boxing" to "Boxing", "figure.martial.arts" to "Martial arts",
              "figure.fencing" to "Fencing", "figure.archery" to "Archery", "figure.gymnastics" to "Gymnastics",
              "figure.climbing" to "Climbing", "figure.run" to "Running", "figure.outdoor.cycle" to "Cycling"),
        group("General", "trophy.fill" to "Trophy", "trophy" to "Trophy outline", "medal.fill" to "Medal", "crown.fill" to "Crown",
              "flag.checkered" to "Flag", "flame.fill" to "Flame", "bolt.fill" to "Bolt", "star.fill" to "Star",
              "sparkles" to "Sparkles", "shield.fill" to "Shield", "whistle.fill" to "Whistle", "stopwatch.fill" to "Stopwatch",
              "megaphone.fill" to "Megaphone", "ticket.fill" to "Ticket", "person.3.fill" to "Team", "heart.fill" to "Heart"),
        group("Date, time, place", "calendar" to "Calendar", "clock" to "Clock", "mappin.and.ellipse" to "Map pin",
              "mappin.circle.fill" to "Pin in circle", "location.fill" to "Location", "building.2.fill" to "Building")
    )

    val choices: List<Pair<String, String>> = groups.flatMap { it.choices }

    private fun group(title: String, vararg choices: Pair<String, String>) = Group(title, choices.toList())

    private fun line(vararg p: Double, width: Double = 0.08) = Stroke(p.toList(), width, false)
    private fun ring(vararg p: Double, width: Double = 0.08) = Stroke(p.toList(), width, true)
    private fun area(vararg p: Double) = Stroke(p.toList(), 0.0, true)

    private fun arc(cx: Double, cy: Double, r: Double, from: Double, to: Double, steps: Int = 24): DoubleArray =
        DoubleArray((steps + 1) * 2) { i ->
            val angle: Double = (from + (to - from) * (i / 2) / steps) * PI / 180
            if (i % 2 == 0) cx + r * cos(angle) else cy + r * sin(angle)
        }

    private fun circle(cx: Double = 0.5, cy: Double = 0.5, r: Double = 0.44, width: Double = 0.08) =
        ring(*arc(cx, cy, r, 0.0, 360.0, 36), width = width)

    private fun star(): Stroke = area(*DoubleArray(20) { i ->
        val k: Int = i / 2
        val r: Double = if (k % 2 == 0) 0.50 else 0.21
        val angle: Double = (-90 + k * 36) * PI / 180
        if (i % 2 == 0) 0.5 + r * cos(angle) else 0.52 + r * sin(angle)
    })

    private fun head(cx: Double, cy: Double, r: Double = 0.09) = area(*arc(cx, cy, r, 0.0, 360.0, 20))

    private fun dot(cx: Double, cy: Double, r: Double) = area(*arc(cx, cy, r, 0.0, 360.0, 20))

    private fun limb(vararg p: Double) = line(*p, width = 0.09)

    private fun thin(vararg p: Double) = line(*p, width = 0.055)

    private fun oval(cx: Double, cy: Double, rx: Double, ry: Double, filled: Boolean): Stroke {
        val points = DoubleArray(74) { i ->
            val angle: Double = (i / 2) * 10.0 * PI / 180
            if (i % 2 == 0) cx + rx * cos(angle) else cy + ry * sin(angle)
        }
        return if (filled) area(*points) else ring(*points, width = 0.07)
    }

    /** Stick figures for the "figure." symbols. */
    private fun figure(name: String): List<Stroke>? = when (name) {
        "figure.basketball" -> listOf(head(0.42, 0.18), limb(0.42, 0.30, 0.46, 0.58), limb(0.42, 0.36, 0.66, 0.34, 0.74, 0.22),
            limb(0.46, 0.58, 0.30, 0.74, 0.28, 0.94), limb(0.46, 0.58, 0.64, 0.74, 0.64, 0.94), dot(0.80, 0.12, 0.11))
        "figure.volleyball" -> listOf(head(0.44, 0.30), limb(0.46, 0.42, 0.52, 0.66), limb(0.46, 0.46, 0.62, 0.34, 0.66, 0.20),
            limb(0.46, 0.46, 0.34, 0.32, 0.40, 0.14), limb(0.52, 0.66, 0.38, 0.82, 0.22, 0.86), limb(0.52, 0.66, 0.68, 0.78, 0.66, 0.96),
            dot(0.68, 0.08, 0.08))
        "figure.hockey", "figure.field.hockey" -> listOf(head(0.38, 0.18), limb(0.40, 0.30, 0.50, 0.56),
            limb(0.42, 0.38, 0.60, 0.48), limb(0.50, 0.56, 0.34, 0.72, 0.28, 0.94), limb(0.50, 0.56, 0.62, 0.74, 0.58, 0.94),
            thin(0.54, 0.40, 0.80, 0.88, 0.92, 0.86), dot(0.90, 0.95, 0.045))
        "figure.skating" -> listOf(head(0.40, 0.16), limb(0.42, 0.28, 0.48, 0.54), limb(0.20, 0.36, 0.44, 0.36, 0.72, 0.26),
            limb(0.48, 0.54, 0.44, 0.86), limb(0.48, 0.54, 0.70, 0.60, 0.90, 0.50), thin(0.32, 0.94, 0.58, 0.94))
        "figure.soccer" -> listOf(head(0.38, 0.16), limb(0.40, 0.28, 0.46, 0.56), limb(0.20, 0.44, 0.42, 0.34, 0.66, 0.42),
            limb(0.46, 0.56, 0.36, 0.76, 0.38, 0.94), limb(0.46, 0.56, 0.66, 0.66, 0.74, 0.78), dot(0.84, 0.86, 0.10))
        "figure.handball" -> listOf(head(0.46, 0.26), limb(0.46, 0.38, 0.46, 0.62), limb(0.46, 0.42, 0.66, 0.34, 0.72, 0.18),
            limb(0.46, 0.42, 0.28, 0.48, 0.18, 0.40), limb(0.46, 0.62, 0.30, 0.76, 0.16, 0.74), limb(0.46, 0.62, 0.62, 0.76, 0.62, 0.96),
            dot(0.76, 0.08, 0.08))
        "figure.american.football", "figure.rugby" -> listOf(head(0.56, 0.16), limb(0.54, 0.28, 0.44, 0.54),
            limb(0.52, 0.34, 0.66, 0.46, 0.80, 0.42), limb(0.52, 0.34, 0.32, 0.36, 0.20, 0.26),
            limb(0.44, 0.54, 0.60, 0.70, 0.58, 0.92), limb(0.44, 0.54, 0.30, 0.72, 0.10, 0.74),
            oval(0.82, 0.36, 0.11, 0.07, filled = true))
        "figure.baseball", "figure.cricket" -> listOf(head(0.44, 0.18), limb(0.44, 0.30, 0.46, 0.58),
            limb(0.44, 0.36, 0.62, 0.40, 0.66, 0.30), limb(0.46, 0.58, 0.30, 0.74, 0.26, 0.94),
            limb(0.46, 0.58, 0.64, 0.74, 0.68, 0.94), line(0.64, 0.34, 0.90, 0.06, width = 0.07),
            dot(0.14, 0.30, if (name == "figure.cricket") 0.06 else 0.07))
        "figure.tennis", "figure.badminton", "figure.squash", "figure.pickleball", "figure.table.tennis" -> listOf(
            head(0.38, 0.18), limb(0.40, 0.30, 0.44, 0.58), limb(0.40, 0.38, 0.58, 0.44), limb(0.40, 0.38, 0.22, 0.48),
            limb(0.44, 0.58, 0.28, 0.74, 0.24, 0.94), limb(0.44, 0.58, 0.62, 0.72, 0.64, 0.94), thin(0.58, 0.44, 0.68, 0.34),
            when (name) {
                "figure.table.tennis" -> oval(0.74, 0.28, 0.09, 0.09, filled = true)
                "figure.pickleball"   -> oval(0.76, 0.26, 0.11, 0.14, filled = true)
                "figure.badminton"    -> oval(0.77, 0.24, 0.09, 0.14, filled = false)
                else                  -> oval(0.78, 0.24, 0.13, 0.15, filled = false)
            },
            if (name == "figure.badminton") area(0.88, 0.60, 0.98, 0.54, 0.96, 0.68) else dot(0.90, 0.56, 0.05))
        "figure.lacrosse" -> listOf(head(0.38, 0.20), limb(0.40, 0.32, 0.46, 0.58), limb(0.40, 0.40, 0.58, 0.46),
            limb(0.46, 0.58, 0.30, 0.74, 0.24, 0.94), limb(0.46, 0.58, 0.64, 0.72, 0.66, 0.94), thin(0.42, 0.62, 0.76, 0.22),
            oval(0.82, 0.14, 0.11, 0.11, filled = false))
        "figure.golf" -> listOf(head(0.46, 0.16), limb(0.46, 0.28, 0.40, 0.56), limb(0.46, 0.36, 0.60, 0.50),
            limb(0.40, 0.56, 0.30, 0.94), limb(0.40, 0.56, 0.52, 0.76, 0.52, 0.94), thin(0.60, 0.50, 0.78, 0.90, 0.88, 0.88),
            dot(0.90, 0.96, 0.04))
        "figure.waterpolo" -> listOf(head(0.44, 0.34), limb(0.44, 0.46, 0.46, 0.66), limb(0.44, 0.50, 0.66, 0.40, 0.70, 0.24),
            dot(0.74, 0.12, 0.10), wave(0.74), wave(0.90))
        "figure.pool.swim" -> listOf(head(0.70, 0.40, 0.10), limb(0.12, 0.62, 0.46, 0.46, 0.60, 0.56),
            limb(0.46, 0.46, 0.40, 0.22, 0.62, 0.14), wave(0.74), wave(0.90))
        "figure.rowing" -> listOf(head(0.36, 0.20), limb(0.34, 0.32, 0.30, 0.60, 0.54, 0.50, 0.66, 0.66),
            limb(0.34, 0.40, 0.56, 0.40), thin(0.44, 0.30, 0.90, 0.78), line(0.10, 0.70, 0.90, 0.70, width = 0.07), wave(0.90))
        "figure.water.fitness" -> listOf(head(0.50, 0.28), limb(0.50, 0.40, 0.50, 0.66), limb(0.18, 0.28, 0.32, 0.48, 0.50, 0.46),
            limb(0.82, 0.28, 0.68, 0.48, 0.50, 0.46), wave(0.74), wave(0.90))
        "figure.skiing.downhill" -> listOf(head(0.62, 0.18), limb(0.56, 0.30, 0.38, 0.50, 0.58, 0.62, 0.46, 0.80),
            limb(0.54, 0.36, 0.74, 0.46), thin(0.74, 0.44, 0.88, 0.70), line(0.14, 0.76, 0.90, 0.96, width = 0.06))
        "figure.snowboarding" -> listOf(head(0.52, 0.16), limb(0.50, 0.28, 0.44, 0.52), limb(0.18, 0.30, 0.48, 0.34, 0.80, 0.44),
            limb(0.44, 0.52, 0.28, 0.66, 0.32, 0.82), limb(0.44, 0.52, 0.64, 0.66, 0.68, 0.88),
            line(0.12, 0.80, 0.22, 0.86, 0.78, 0.94, 0.90, 0.90, width = 0.07))
        "figure.curling" -> listOf(head(0.26, 0.34), limb(0.30, 0.46, 0.46, 0.62), limb(0.34, 0.50, 0.58, 0.62, 0.66, 0.70),
            limb(0.46, 0.62, 0.34, 0.80, 0.10, 0.88), limb(0.46, 0.62, 0.62, 0.78, 0.52, 0.90),
            oval(0.80, 0.82, 0.14, 0.08, filled = true), thin(0.74, 0.70, 0.86, 0.70))
        "figure.boxing" -> listOf(head(0.38, 0.18), limb(0.40, 0.30, 0.44, 0.58), limb(0.40, 0.38, 0.58, 0.48, 0.72, 0.30),
            limb(0.40, 0.38, 0.30, 0.52, 0.52, 0.34), limb(0.44, 0.58, 0.28, 0.74, 0.20, 0.94),
            limb(0.44, 0.58, 0.62, 0.74, 0.66, 0.94), dot(0.76, 0.26, 0.09), dot(0.57, 0.31, 0.08))
        "figure.martial.arts" -> listOf(head(0.30, 0.20), limb(0.34, 0.32, 0.46, 0.56), limb(0.14, 0.44, 0.36, 0.38, 0.56, 0.30),
            limb(0.46, 0.56, 0.40, 0.94), limb(0.46, 0.56, 0.68, 0.46, 0.94, 0.28))
        "figure.fencing" -> listOf(head(0.34, 0.20), limb(0.36, 0.32, 0.40, 0.58), limb(0.36, 0.40, 0.56, 0.44),
            limb(0.36, 0.40, 0.18, 0.32, 0.14, 0.14), limb(0.40, 0.58, 0.22, 0.72, 0.10, 0.94),
            limb(0.40, 0.58, 0.66, 0.68, 0.66, 0.94), line(0.56, 0.44, 0.98, 0.34, width = 0.035))
        "figure.archery" -> listOf(head(0.34, 0.18), limb(0.36, 0.30, 0.36, 0.60), limb(0.36, 0.40, 0.70, 0.40),
            limb(0.36, 0.60, 0.24, 0.94), limb(0.36, 0.60, 0.50, 0.94), thin(*arc(0.56, 0.40, 0.30, -62.0, 62.0)),
            line(0.40, 0.40, 0.98, 0.40, width = 0.035))
        "figure.gymnastics" -> listOf(head(0.50, 0.62), limb(0.50, 0.50, 0.50, 0.28), limb(0.50, 0.50, 0.32, 0.72, 0.32, 0.94),
            limb(0.50, 0.50, 0.68, 0.72, 0.68, 0.94), limb(0.50, 0.28, 0.20, 0.20, 0.06, 0.30), limb(0.50, 0.28, 0.80, 0.20, 0.94, 0.08))
        "figure.climbing" -> listOf(head(0.44, 0.24), limb(0.46, 0.36, 0.52, 0.60), limb(0.46, 0.40, 0.66, 0.30, 0.68, 0.08),
            limb(0.46, 0.40, 0.26, 0.42, 0.22, 0.24), limb(0.52, 0.60, 0.72, 0.60, 0.74, 0.82), limb(0.52, 0.60, 0.40, 0.76, 0.42, 0.96),
            thin(0.92, 0.04, 0.84, 0.36, 0.94, 0.68, 0.88, 0.96))
        "figure.run" -> listOf(head(0.62, 0.14), limb(0.56, 0.28, 0.44, 0.54), limb(0.54, 0.32, 0.36, 0.30, 0.24, 0.46),
            limb(0.54, 0.32, 0.68, 0.48, 0.84, 0.42), limb(0.44, 0.54, 0.62, 0.70, 0.56, 0.94),
            limb(0.44, 0.54, 0.32, 0.74, 0.10, 0.76))
        "figure.outdoor.cycle" -> listOf(head(0.62, 0.14), limb(0.56, 0.26, 0.40, 0.44, 0.56, 0.56, 0.50, 0.72),
            limb(0.56, 0.30, 0.74, 0.44), ring(*arc(0.22, 0.74, 0.19, 0.0, 360.0, 30), width = 0.06),
            ring(*arc(0.78, 0.74, 0.19, 0.0, 360.0, 30), width = 0.06), thin(0.22, 0.74, 0.40, 0.54, 0.66, 0.54, 0.78, 0.74))
        else -> null
    }

    private fun wave(y: Double) = thin(0.04, y, 0.19, y - 0.05, 0.34, y, 0.50, y - 0.05, 0.66, y, 0.81, y - 0.05, 0.96, y)

    /** Symbols that the rules by name below do not tell apart. */
    private fun special(name: String): List<Stroke>? = when (name) {
        "sportscourt.fill" -> listOf(ring(0.04, 0.20, 0.96, 0.20, 0.96, 0.80, 0.04, 0.80, width = 0.07), thin(0.5, 0.2, 0.5, 0.8),
            circle(0.5, 0.5, 0.11, 0.055), thin(0.04, 0.36, 0.18, 0.36, 0.18, 0.64, 0.04, 0.64),
            thin(0.96, 0.36, 0.82, 0.36, 0.82, 0.64, 0.96, 0.64))
        "hockey.puck" -> listOf(oval(0.5, 0.38, 0.42, 0.17, filled = false), line(0.08, 0.38, 0.08, 0.62, width = 0.07),
            line(0.92, 0.38, 0.92, 0.62, width = 0.07), line(*arcOval(0.5, 0.62, 0.42, 0.17, 0.0, 180.0), width = 0.07))
        "hockey.puck.fill" -> listOf(oval(0.5, 0.34, 0.44, 0.16, filled = true),
            area(*(arcOval(0.5, 0.48, 0.44, 0.17, 0.0, 180.0) + arcOval(0.5, 0.64, 0.44, 0.17, 180.0, 0.0))))
        "soccerball.inverse" -> listOf(circle(), dot(0.5, 0.5, 0.17), dot(0.5, 0.14, 0.08), dot(0.84, 0.39, 0.08),
            dot(0.71, 0.79, 0.08), dot(0.29, 0.79, 0.08), dot(0.16, 0.39, 0.08))
        "baseball", "baseball.fill" -> listOf(circle(), thin(*arc(-0.02, 0.5, 0.36, -52.0, 52.0)),
            thin(*arc(1.02, 0.5, 0.36, 128.0, 232.0)), thin(0.26, 0.36, 0.34, 0.33), thin(0.29, 0.50, 0.38, 0.50),
            thin(0.26, 0.64, 0.34, 0.67), thin(0.74, 0.36, 0.66, 0.33), thin(0.71, 0.50, 0.62, 0.50), thin(0.74, 0.64, 0.66, 0.67))
        "cricket.ball.fill" -> listOf(circle(), thin(0.36, 0.09, 0.36, 0.91), thin(0.50, 0.06, 0.50, 0.94),
            thin(0.64, 0.09, 0.64, 0.91))
        "rugbyball.fill" -> listOf(line(*arc(0.5, 0.95, 0.67, 228.0, 312.0), *arc(0.5, 0.05, 0.67, 48.0, 132.0), width = 0.08),
            thin(0.14, 0.64, 0.86, 0.36), thin(0.30, 0.66, 0.24, 0.52), thin(0.76, 0.48, 0.70, 0.34))
        "medal.fill" -> listOf(line(0.30, 0.04, 0.46, 0.44, width = 0.10), line(0.70, 0.04, 0.54, 0.44, width = 0.10),
            dot(0.5, 0.68, 0.28))
        "crown.fill" -> listOf(area(0.08, 0.26, 0.30, 0.50, 0.50, 0.14, 0.70, 0.50, 0.92, 0.26, 0.82, 0.72, 0.18, 0.72),
            line(0.20, 0.86, 0.80, 0.86, width = 0.09))
        "sparkles" -> listOf(spark(0.40, 0.56, 0.38), spark(0.78, 0.22, 0.20), spark(0.80, 0.80, 0.14))
        "shield.fill" -> listOf(area(0.50, 0.03, 0.88, 0.17, 0.85, 0.55, 0.72, 0.78, 0.50, 0.97, 0.28, 0.78, 0.15, 0.55, 0.12, 0.17))
        "whistle.fill" -> listOf(dot(0.36, 0.60, 0.28), area(0.36, 0.32, 0.96, 0.32, 0.96, 0.52, 0.58, 0.56),
            thin(0.44, 0.14, 0.42, 0.26), thin(0.62, 0.08, 0.54, 0.22), thin(0.24, 0.16, 0.30, 0.26))
        "stopwatch.fill" -> listOf(circle(0.5, 0.57, 0.36), thin(0.5, 0.06, 0.5, 0.20), thin(0.38, 0.06, 0.62, 0.06),
            thin(0.76, 0.24, 0.84, 0.16), line(0.5, 0.57, 0.66, 0.42, width = 0.07))
        "megaphone.fill" -> listOf(area(0.12, 0.38, 0.34, 0.38, 0.82, 0.10, 0.82, 0.80, 0.34, 0.58, 0.12, 0.58),
            line(0.26, 0.60, 0.34, 0.90, width = 0.12), thin(0.92, 0.32, 0.92, 0.58))
        "ticket.fill" -> listOf(ring(0.04, 0.24, 0.96, 0.24, 0.96, 0.40, 0.88, 0.45, 0.88, 0.55, 0.96, 0.60, 0.96, 0.76,
            0.04, 0.76, 0.04, 0.60, 0.12, 0.55, 0.12, 0.45, 0.04, 0.40), thin(0.66, 0.32, 0.66, 0.40), thin(0.66, 0.47, 0.66, 0.55),
            thin(0.66, 0.62, 0.66, 0.68))
        "person.3.fill" -> listOf(head(0.50, 0.30, 0.13), head(0.17, 0.40, 0.09), head(0.83, 0.40, 0.09),
            area(*arc(0.50, 0.76, 0.21, 180.0, 360.0)), area(*arc(0.17, 0.76, 0.15, 180.0, 360.0)),
            area(*arc(0.83, 0.76, 0.15, 180.0, 360.0)))
        "mappin.circle.fill" -> listOf(circle(), dot(0.5, 0.36, 0.13), line(0.5, 0.46, 0.5, 0.76, width = 0.08))
        "snowflake" -> (0 until 6).flatMap { i: Int ->
            val angle: Double = i * 60.0 * PI / 180
            val x: Double = cos(angle)
            val y: Double = sin(angle)
            val side: Double = 40.0 * PI / 180
            listOf(thin(0.5, 0.5, 0.5 + 0.46 * x, 0.5 + 0.46 * y),
                thin(0.5 + 0.42 * x + 0.02 * cos(angle + side), 0.5 + 0.42 * y + 0.02 * sin(angle + side),
                    0.5 + 0.27 * x, 0.5 + 0.27 * y, 0.5 + 0.42 * x + 0.02 * cos(angle - side), 0.5 + 0.42 * y + 0.02 * sin(angle - side)))
        }
        "location.fill" -> listOf(area(0.92, 0.08, 0.56, 0.94, 0.45, 0.55, 0.06, 0.44))
        else -> null
    }

    private fun spark(cx: Double, cy: Double, r: Double): Stroke = area(cx, cy - r, cx + r * 0.22, cy - r * 0.22,
        cx + r, cy, cx + r * 0.22, cy + r * 0.22, cx, cy + r, cx - r * 0.22, cy + r * 0.22, cx - r, cy, cx - r * 0.22, cy - r * 0.22)

    private fun arcOval(cx: Double, cy: Double, rx: Double, ry: Double, from: Double, to: Double): DoubleArray =
        DoubleArray(50) { i ->
            val angle: Double = (from + (to - from) * (i / 2) / 24) * PI / 180
            if (i % 2 == 0) cx + rx * cos(angle) else cy + ry * sin(angle)
        }

    fun shapes(name: String): List<Stroke> = figure(name) ?: special(name) ?: byName(name)

    private fun byName(name: String): List<Stroke> = when {
        "calendar" in name   -> listOf(ring(0.1, 0.18, 0.9, 0.18, 0.9, 0.92, 0.1, 0.92), area(0.1, 0.18, 0.9, 0.18, 0.9, 0.38, 0.1, 0.38),
                                       line(0.3, 0.06, 0.3, 0.24), line(0.7, 0.06, 0.7, 0.24),
                                       line(0.28, 0.56, 0.4, 0.56), line(0.6, 0.56, 0.72, 0.56), line(0.28, 0.74, 0.4, 0.74))
        "clock" in name || "stopwatch" in name -> listOf(circle(), line(0.5, 0.24, 0.5, 0.5, 0.68, 0.62))
        "mappin" in name || "location" in name -> listOf(ring(*arc(0.5, 0.38, 0.32, 140.0, 400.0), 0.5, 0.94), circle(0.5, 0.38, 0.09))
        "basketball" in name -> listOf(circle(), line(0.5, 0.06, 0.5, 0.94, width = 0.06), line(0.06, 0.5, 0.94, 0.5, width = 0.06),
                                       line(*arc(0.02, 0.5, 0.33, -60.0, 60.0), width = 0.06),
                                       line(*arc(0.98, 0.5, 0.33, 120.0, 240.0), width = 0.06))
        "volleyball" in name -> listOf(circle(), line(*arc(0.95, 0.30, 0.46, 115.0, 205.0), width = 0.06),
                                       line(*arc(0.18, 0.12, 0.46, 5.0, 95.0), width = 0.06),
                                       line(*arc(0.36, 1.06, 0.46, 240.0, 325.0), width = 0.06))
        "soccer" in name     -> listOf(circle(), area(0.5, 0.33, 0.66, 0.45, 0.6, 0.64, 0.4, 0.64, 0.34, 0.45),
                                       line(0.5, 0.33, 0.5, 0.08, width = 0.05), line(0.66, 0.45, 0.91, 0.38, width = 0.05),
                                       line(0.6, 0.64, 0.76, 0.86, width = 0.05), line(0.4, 0.64, 0.24, 0.86, width = 0.05),
                                       line(0.34, 0.45, 0.09, 0.38, width = 0.05))
        "puck" in name || "hockey" in name -> listOf(ring(*DoubleArray(74) { i ->
                                           val a: Double = (i / 2) * 10 * PI / 180
                                           if (i % 2 == 0) 0.5 + 0.44 * cos(a) else 0.40 + 0.17 * sin(a)
                                       }), line(0.06, 0.4, 0.06, 0.64), line(0.94, 0.4, 0.94, 0.64),
                                       line(*DoubleArray(38) { i ->
                                           val a: Double = (i / 2) * 10 * PI / 180
                                           if (i % 2 == 0) 0.5 + 0.44 * cos(a) else 0.64 + 0.17 * sin(a)
                                       }))
        "football" in name || "rugby" in name -> listOf(ring(*arc(0.5, 0.95, 0.67, 228.0, 312.0), *arc(0.5, 0.05, 0.67, 48.0, 132.0)),
                                       line(0.34, 0.5, 0.66, 0.5, width = 0.05), line(0.42, 0.43, 0.42, 0.57, width = 0.05),
                                       line(0.5, 0.43, 0.5, 0.57, width = 0.05), line(0.58, 0.43, 0.58, 0.57, width = 0.05))
        "ball" in name       -> listOf(circle(), line(*arc(0.0, 0.5, 0.4, -55.0, 55.0), width = 0.06),
                                       line(*arc(1.0, 0.5, 0.4, 125.0, 235.0), width = 0.06))
        "trophy" in name || "medal" in name -> listOf(area(0.26, 0.08, 0.74, 0.08, 0.72, 0.42, 0.62, 0.56, 0.38, 0.56, 0.28, 0.42),
                                       line(0.28, 0.16, 0.1, 0.16, 0.14, 0.34, 0.32, 0.44), line(0.72, 0.16, 0.9, 0.16, 0.86, 0.34, 0.68, 0.44),
                                       line(0.5, 0.55, 0.5, 0.82, width = 0.1), area(0.28, 0.80, 0.72, 0.80, 0.76, 0.94, 0.24, 0.94))
        "flame" in name      -> listOf(area(0.52, 0.02, 0.66, 0.26, 0.74, 0.22, 0.86, 0.52, 0.82, 0.78, 0.66, 0.94, 0.42, 0.96,
                                            0.22, 0.84, 0.14, 0.62, 0.22, 0.40, 0.34, 0.52, 0.34, 0.30))
        "bolt" in name       -> listOf(area(0.58, 0.02, 0.18, 0.56, 0.44, 0.56, 0.38, 0.98, 0.82, 0.40, 0.54, 0.40))
        "flag" in name       -> listOf(line(0.16, 0.04, 0.16, 0.96), ring(0.16, 0.12, 0.88, 0.12, 0.88, 0.60, 0.16, 0.60),
                                       area(0.16, 0.12, 0.40, 0.12, 0.40, 0.36, 0.16, 0.36), area(0.64, 0.12, 0.88, 0.12, 0.88, 0.36, 0.64, 0.36),
                                       area(0.40, 0.36, 0.64, 0.36, 0.64, 0.60, 0.40, 0.60))
        "heart" in name      -> listOf(area(*arc(0.29, 0.34, 0.23, 135.0, 340.0), *arc(0.71, 0.34, 0.23, 200.0, 405.0), 0.5, 0.92))
        "building" in name   -> listOf(ring(0.12, 0.92, 0.12, 0.08, 0.58, 0.08, 0.58, 0.92), ring(0.58, 0.38, 0.9, 0.38, 0.9, 0.92, 0.58, 0.92),
                                       line(0.26, 0.26, 0.44, 0.26), line(0.26, 0.46, 0.44, 0.46), line(0.26, 0.66, 0.44, 0.66))
        else                 -> listOf(star())
    }
}
