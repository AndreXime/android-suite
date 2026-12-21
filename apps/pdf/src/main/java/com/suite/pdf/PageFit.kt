package com.suite.pdf

fun fittedPageHeight(pageWidth: Int, pageHeight: Int, targetWidth: Int): Int {
    if (pageWidth <= 0 || pageHeight <= 0 || targetWidth <= 0) return 0
    return ((pageHeight.toLong() * targetWidth) / pageWidth).toInt().coerceIn(1, 4096)
}
