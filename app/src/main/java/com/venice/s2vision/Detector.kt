package com.venice.s2vision

import android.graphics.Bitmap
import android.graphics.Rect
import kotlin.math.max

object Detector {
    private const val TARGET_W = 320

    fun detect(src: Bitmap): List<Rect> {
        val w = if (src.width > TARGET_W) TARGET_W else src.width
        val h = max(1, src.height * w / src.width)
        val small = Bitmap.createScaledBitmap(src, w, h, true)

        val pixels = IntArray(w * h)
        small.getPixels(pixels, 0, w, 0, 0, w, h)
        small.recycle()

        val mask = BooleanArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            // красный/оранжевый контур врага
            if (r >= 130 && r - g >= 45 && r - b >= 45) {
                mask[i] = true
            }
        }

        val visited = BooleanArray(w * h)
        val queue = IntArray(w * h)
        val boxes = ArrayList<Rect>()
        val sx = src.width.toFloat() / w
        val sy = src.height.toFloat() / h

        for (start in mask.indices) {
            if (!mask[start] || visited[start]) continue

            var qh = 0
            var qt = 0
            queue[qt++] = start
            visited[start] = true

            var minX = w
            var maxX = 0
            var minY = h
            var maxY = 0
            var count = 0

            while (qh < qt) {
                val idx = queue[qh++]
                val x = idx % w
                val y = idx / w
                count++

                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y

                if (x > 0) {
                    val n = idx - 1
                    if (mask[n] && !visited[n]) { visited[n] = true; queue[qt++] = n }
                }
                if (x + 1 < w) {
                    val n = idx + 1
                    if (mask[n] && !visited[n]) { visited[n] = true; queue[qt++] = n }
                }
                if (y > 0) {
                    val n = idx - w
                    if (mask[n] && !visited[n]) { visited[n] = true; queue[qt++] = n }
                }
                if (y + 1 < h) {
                    val n = idx + w
                    if (mask[n] && !visited[n]) { visited[n] = true; queue[qt++] = n }
                }
            }

            val bw = maxX - minX + 1
            val bh = maxY - minY + 1

            if (count >= 5 && bw >= 3 && bh >= 7 && bh > bw * 1.05f) {
                boxes.add(
                    Rect(
                        (minX * sx).toInt(),
                        (minY * sy).toInt(),
                        ((maxX + 1) * sx).toInt(),
                        ((maxY + 1) * sy).toInt()
                    )
                )
            }
        }
        return boxes
    }
}
