package io.github.arukoufx.vidalipe.core

/** Perfiles inventados. No corresponden a ninguna persona real. */
object Fixtures {
    val ana = Person(40, Sex.FEMALE, 160.0, 70.0, ActivityLevel.LIGHT, emptySet())
    val bruno = Person(30, Sex.MALE, 175.0, 75.0, ActivityLevel.ACTIVE, emptySet())
    val target = (ResultsEngine.evaluate(ana) as Results.Ready).target
}

fun Results.ready(): Results.Ready = this as Results.Ready
