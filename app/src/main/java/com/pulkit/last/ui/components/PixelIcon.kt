package com.pulkit.last.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser

// Original monochrome sprites. The adjacent name or parent control supplies the label.
private enum class Sprite(vararg val rows: String) {
    Shower(
        ".....#.....",
        ".....#.....",
        "...#####...",
        "..#.....#..",
        ".#.......#.",
        "###########",
        "...........",
        "..#..#..#..",
        "...........",
        ".#...#...#.",
        "..........."
    ),
    Capsule(
        "......###..",
        ".....#...#.",
        "....#.....#",
        "...#......#",
        "..#.#.....#",
        ".#...#...#.",
        "#.....#.#..",
        "#......#...",
        "#.....#....",
        ".#...#.....",
        "..###......"
    ),
    Book(
        "...........",
        "####...####",
        "#...#.#...#",
        "#....#....#",
        "#....#....#",
        "#....#....#",
        "#....#....#",
        "#....#....#",
        "####.#.####",
        "....###....",
        "..........."
    ),
    Weights(
        "...........",
        "..##...##..",
        "..##...##..",
        "####...####",
        "#.##...##.#",
        "#.#######.#",
        "#.##...##.#",
        "####...####",
        "..##...##..",
        "..##...##..",
        "..........."
    ),
    Scissors(
        ".#.......#.",
        "..#.....#..",
        "...#...#...",
        "....#.#....",
        ".....#.....",
        "....#.#....",
        ".###...###.",
        "#...#.#...#",
        "#...#.#...#",
        "#...#.#...#",
        ".###...###."
    ),
    Washer(
        ".#########.",
        ".#.......#.",
        ".#.##..#.#.",
        ".#########.",
        ".#.......#.",
        ".#..###..#.",
        ".#.#...#.#.",
        ".#.#...#.#.",
        ".#..###..#.",
        ".#.......#.",
        ".#########."
    ),
    Grid("###.###", "###.###", "###.###", ".......", "###.###", "###.###", "###.###"),
    List("#.#####", ".......", ".......", "#.#####", ".......", ".......", "#.#####"),
    Plus("...#...", "...#...", "...#...", "#######", "...#...", "...#...", "...#...")
}

@Composable
internal fun PixelGlyph(key: String) {
    val resolved = IconRegistry.resolve(key)
    val sprite = originals[resolved]
    if (sprite != null) {
        SpriteGlyph(sprite)
        return
    }
    val path = remember(resolved) { PathParser().parsePathString(paths.getValue(resolved)).toPath() }
    val ink = LocalContentColor.current
    Canvas(Modifier.size(22.dp)) {
        scale(size.width / 24f, pivot = Offset.Zero) { drawPath(path, ink) }
    }
}

private val originals = mapOf(
    "shower" to Sprite.Shower, "capsule" to Sprite.Capsule, "book" to Sprite.Book,
    "weights" to Sprite.Weights, "scissors" to Sprite.Scissors, "washer" to Sprite.Washer,
    "grid" to Sprite.Grid, "list" to Sprite.List, "plus" to Sprite.Plus
)
private val paths = pixelPaths.values.flatMap { it.entries }.associate { it.toPair() }

internal object IconRegistry {
    val categories = mapOf("Essentials" to (setOf("circle") + originals.keys - setOf("grid", "list", "plus"))) +
        pixelPaths.mapValues { it.value.keys - "circle" }

    private val choices = categories.values.flatten().toSet()
    fun spriteRows(key: String): List<String>? = originals[key]?.rows?.toList()
    fun vectorPath(key: String) = paths.getValue(resolve(key))

    fun activityKey(key: String) = if (key in choices) key else "circle"

    fun resolve(key: String): String = if (key in originals || key in paths) key else "circle"
}

@Composable
private fun SpriteGlyph(icon: Sprite) {
    val ink = LocalContentColor.current
    Canvas(Modifier.size(22.dp)) {
        val unit = size.width / icon.rows.size
        icon.rows.forEachIndexed { y, row ->
            row.forEachIndexed { x, pixel ->
                if (pixel == '#') drawRect(ink, Offset(x * unit, y * unit), Size(unit, unit))
            }
        }
    }
}
