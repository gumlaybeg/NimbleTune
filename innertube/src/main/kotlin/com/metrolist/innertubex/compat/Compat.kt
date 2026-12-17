package com.metrolist.innertubex.compat

import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference as JavaAtomicReference
import kotlin.time.Duration
import kotlin.time.DurationUnit
import kotlin.time.toDuration

class AtomicInt(initial: Int) {
    private val delegate = AtomicInteger(initial)
    fun load(): Int = delegate.get()
    fun store(value: Int) { delegate.set(value) }
    fun compareAndSet(expected: Int, new: Int): Boolean = delegate.compareAndSet(expected, new)
    fun getAndIncrement(): Int = delegate.getAndIncrement()
    fun getAndDecrement(): Int = delegate.getAndDecrement()
    fun incrementAndGet(): Int = delegate.incrementAndGet()
    fun decrementAndGet(): Int = delegate.decrementAndGet()
    override fun toString(): String = delegate.toString()
}

class AtomicReference<T>(initial: T) {
    private val delegate = JavaAtomicReference(initial)
    fun load(): T = delegate.get()
    fun store(value: T) { delegate.set(value) }
    fun compareAndSet(expected: T, new: T): Boolean = delegate.compareAndSet(expected, new)
    fun get(): T = delegate.get()
    fun set(value: T) { delegate.set(value) }
    override fun toString(): String = delegate.toString()
}

interface Clock {
    fun now(): Instant

    object System : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(java.lang.System.currentTimeMillis())
    }
}

class Instant private constructor(val epochMilliseconds: Long) : Comparable<Instant> {
    fun toEpochMilliseconds(): Long = epochMilliseconds
    val epochSeconds: Long get() = epochMilliseconds / 1000L
    override fun compareTo(other: Instant): Int = epochMilliseconds.compareTo(other.epochMilliseconds)
    override fun equals(other: Any?): Boolean = other is Instant && epochMilliseconds == other.epochMilliseconds
    override fun hashCode(): Int = epochMilliseconds.hashCode()
    override fun toString(): String = "Instant($epochMilliseconds)"

    operator fun plus(duration: Duration): Instant =
        Instant(epochMilliseconds + duration.inWholeMilliseconds)
    operator fun minus(duration: Duration): Instant =
        Instant(epochMilliseconds - duration.inWholeMilliseconds)
    operator fun minus(other: Instant): Duration =
        (epochMilliseconds - other.epochMilliseconds).toDuration(DurationUnit.MILLISECONDS)

    companion object {
        val DISTINCT_PAST: Instant = Instant(0L)
        fun fromEpochMilliseconds(epochMilliseconds: Long): Instant = Instant(epochMilliseconds)
        fun fromEpochSeconds(epochSeconds: Long): Instant = Instant(epochSeconds * 1000L)
    }
}

fun ByteArray.toHexString(): String = joinToString("") { "%02x".format(it) }

fun sha256(bytes: ByteArray): ByteArray = java.security.MessageDigest.getInstance("SHA-256").digest(bytes)
