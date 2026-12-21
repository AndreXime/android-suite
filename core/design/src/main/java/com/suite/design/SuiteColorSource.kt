package com.suite.design

enum class SuiteColorSource {
    Light,
    Dark,
}

fun selectSuiteColorSource(darkTheme: Boolean): SuiteColorSource {
    return if (darkTheme) SuiteColorSource.Dark else SuiteColorSource.Light
}
